package com.tiagoshan.cajaclara.ventas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiagoshan.cajaclara.PostgresDePrueba;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.usuarios.Rol;
import com.tiagoshan.cajaclara.usuarios.Usuario;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Las cuatro reglas de una venta. */
@SpringBootTest(properties = "app.pin-autorizacion=1111")
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class VentaTests {

    private static final String CAJERO = "cajera-de-prueba";

    @Autowired
    MockMvc mvc;
    @Autowired
    VentaService servicio;
    @Autowired
    VentaRepository ventas;
    @Autowired
    ProductoRepository productos;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    com.tiagoshan.cajaclara.productos.MovimientoRepository movimientos;

    @BeforeEach
    void preparar() {
        if (usuarios.findByNombre(CAJERO).isEmpty()) {
            usuarios.save(new Usuario(CAJERO, "sin-login", Rol.CAJERO));
        }
        limpiar();
    }

    @AfterEach
    void limpiar() {
        ventas.deleteAll();
        productos.deleteAll();
    }

    private Producto producto(String codigo, int stock) {
        return productos.save(new Producto(codigo, "Producto " + codigo, new BigDecimal("1000.00"), stock));
    }

    private int stockDe(Producto p) {
        return productos.findById(p.getId()).orElseThrow().getStock();
    }

    private static VentaPeticion.Linea linea(Producto p, int cantidad) {
        return new VentaPeticion.Linea(p.getId(), cantidad);
    }

    private ResultActions vender(Producto p, int cantidad) throws Exception {
        return mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("""
                {"lineas":[{"productoId":%d,"cantidad":%d}]}
                """.formatted(p.getId(), cantidad)));
    }

    @Test
    @WithMockUser(username = CAJERO, roles = "CAJERO")
    void vendeYDescuentaElStock() throws Exception {
        Producto p = producto("V1", 5);

        vender(p, 2).andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(2000.0))
                .andExpect(jsonPath("$.cajero").value(CAJERO));

        assertThat(stockDe(p)).isEqualTo(3);
    }

    @Test
    @WithMockUser(username = CAJERO, roles = "CAJERO")
    void noVendeMasDeLoQueHay() throws Exception {
        Producto p = producto("V1", 1);

        vender(p, 2).andExpect(status().isConflict());

        assertThat(stockDe(p)).isEqualTo(1);
    }

    @Test
    void siUnaLineaFallaNoSeDescuentaNinguna() {
        Producto hay = producto("V1", 5);
        Producto agotado = producto("V2", 0);
        var peticion = new VentaPeticion(List.of(linea(hay, 2), linea(agotado, 1)));

        assertThatThrownBy(() -> servicio.registrar(CAJERO, peticion)).isInstanceOf(ConflictoException.class);

        assertThat(stockDe(hay)).isEqualTo(5);
        assertThat(ventas.count()).isZero();
    }

    @Test
    void cambiarElPrecioNoAlteraVentasAnteriores() {
        Producto p = producto("V1", 5);
        Long id = servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 1)))).id();

        Producto actual = productos.findById(p.getId()).orElseThrow();
        actual.actualizar("V1", "Producto V1", new BigDecimal("9999.00"), 4);
        productos.save(actual);

        assertThat(servicio.obtener(id).lineas().get(0).precioUnitario()).isEqualByComparingTo("1000.00");
    }

    @Test
    void dosCajerosNoVendenLaMismaUltimaUnidad() throws Exception {
        for (int intento = 0; intento < 10; intento++) {
            Producto p = producto("C" + intento, 1);
            var peticion = new VentaPeticion(List.of(linea(p, 1)));
            Callable<Boolean> venta = () -> {
                try {
                    servicio.registrar(CAJERO, peticion);
                    return true;
                } catch (ConflictoException sinStock) {
                    return false;
                }
            };

            var resultados = new ArrayList<Boolean>();
            var hilos = Executors.newFixedThreadPool(2);
            try {
                for (Future<Boolean> f : hilos.invokeAll(List.of(venta, venta))) {
                    resultados.add(f.get());
                }
            } finally {
                hilos.shutdown();
            }

            assertThat(resultados).containsExactlyInAnyOrder(true, false);
            assertThat(stockDe(p)).isZero();
        }
    }

    @Test
    void aplicaElDescuentoYCalculaElCambio() {
        Producto p = producto("D-1", 5);
        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 2)),
                MetodoPago.EFECTIVO, 10, new BigDecimal("5000"), null, null, "1111"));

        assertThat(venta.subtotal()).isEqualByComparingTo("2000");
        assertThat(venta.total()).isEqualByComparingTo("1800");
        assertThat(venta.cambio()).isEqualByComparingTo("3200");
    }

    @Test
    void siElEfectivoNoAlcanzaNoSeDescuentaStock() {
        Producto p = producto("D-2", 5);
        VentaPeticion corta = new VentaPeticion(List.of(linea(p, 2)), MetodoPago.EFECTIVO, 0, new BigDecimal("1500"));

        assertThatThrownBy(() -> servicio.registrar(CAJERO, corta)).isInstanceOf(ConflictoException.class);
        assertThat(stockDe(p)).isEqualTo(5);
    }

    @Test
    void anularDevuelveElStockUnaSolaVez() {
        Producto p = producto("AN-1", 5);
        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 3))));

        assertThat(servicio.anular(venta.id(), "admin", "Devolución").anulada()).isTrue();
        assertThat(stockDe(p)).isEqualTo(5);
        assertThatThrownBy(() -> servicio.anular(venta.id(), "admin", "otra vez"))
                .isInstanceOf(ConflictoException.class);
        assertThat(stockDe(p)).isEqualTo(5);
    }

    @Test
    void cadaVentaYAnulacionQuedanEnElHistorial() {
        Producto p = producto("MOV-1", 5);
        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 2))));
        servicio.anular(venta.id(), "admin", "Devolución");

        assertThat(movimientos.findTop50ByProductoIdOrderByIdDesc(p.getId()))
                .extracting(m -> m.getCantidad() + " -> " + m.getStockResultante())
                .containsExactly("2 -> 5", "-2 -> 3");
    }

    @Test
    void unaVentaRechazadaNoDejaHuecoEnLaNumeracion() {
        Producto p = producto("1000", 2);

        long primera = numero(servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 1)))));
        assertThatThrownBy(() -> servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 5)))))
                .isInstanceOf(RuntimeException.class);
        long segunda = numero(servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 1)))));

        assertThat(segunda).isEqualTo(primera + 1);
    }

    private static long numero(VentaRespuesta venta) {
        return Long.parseLong(venta.factura().substring(4));
    }

    @Test
    void laVentaGuardaElCostoDelMomentoSinMostrarloEnElCobro() throws Exception {
        Producto p = producto("COSTO-1", 5);
        p.costear(new BigDecimal("600.00"));
        p = productos.save(p);

        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 2)), MetodoPago.TARJETA,
                10, null, null, null, "1111"));
        Producto despues = productos.findById(p.getId()).orElseThrow();
        despues.costear(new BigDecimal("900.00"));
        productos.save(despues);

        VentaRespuesta.Linea guardada = servicio.obtener(venta.id()).lineas().get(0);
        assertThat(guardada.costoUnitario()).isEqualByComparingTo("600.00");
        // 2 x 1000 con 10 % de descuento
        assertThat(guardada.neto(venta.descuento())).isEqualByComparingTo("1800.00");
        assertThat(new tools.jackson.databind.ObjectMapper().writeValueAsString(venta)).doesNotContain("costo");
    }

    @Test
    void conOtroNombreNoSeDescuentaNiSeDevuelveStock() {
        Producto p = producto("EDIT-1", 5);

        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(
                new VentaPeticion.Linea(p.getId(), 8, "Pegante Gallito", new BigDecimal("1500")), linea(p, 2)),
                null, null, null, null, null, "1111"));

        assertThat(stockDe(p)).isEqualTo(3);
        assertThat(venta.total()).isEqualByComparingTo("14000");
        assertThat(venta.lineas()).extracting(VentaRespuesta.Linea::producto)
                .containsExactlyInAnyOrder("Pegante Gallito", "Producto EDIT-1");

        servicio.anular(venta.id(), CAJERO, "Devolución");
        assertThat(stockDe(p)).isEqualTo(5);
    }

    @Test
    void cambiarSoloElPrecioSiDescuentaStock() {
        Producto p = producto("EDIT-2", 5);

        VentaRespuesta venta = servicio.registrar(CAJERO, new VentaPeticion(List.of(
                new VentaPeticion.Linea(p.getId(), 2, null, new BigDecimal("800"))),
                null, null, null, null, null, "1111"));

        assertThat(stockDe(p)).isEqualTo(3);
        assertThat(venta.total()).isEqualByComparingTo("1600");
        assertThat(venta.lineas().get(0).precioLista()).isEqualByComparingTo("1000");
    }

    @Test
    void cotizarNoGuardaNiDescuentaStock() {
        Producto p = producto("COT-1", 5);
        long antes = numero(servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 1)))));

        VentaRespuesta cotizacion = servicio.cotizar(CAJERO, new VentaPeticion(List.of(linea(p, 3))));

        assertThat(cotizacion.id()).isNull();
        assertThat(cotizacion.factura()).isNull();
        assertThat(cotizacion.total()).isEqualByComparingTo("3000");
        assertThat(stockDe(p)).isEqualTo(4);
        assertThat(numero(servicio.registrar(CAJERO, new VentaPeticion(List.of(linea(p, 1)))))).isEqualTo(antes + 1);
    }
}
