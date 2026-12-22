package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiagoshan.cajaclara.clientes.ClienteService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.turnos.TurnoService;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// base propia: deja ventas y turnos que estorbarían a las demás pruebas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.prueba=fiado"})
@Import(PostgresDePrueba.class)
class FiadoTests {

    @Autowired VentaService ventas;
    @Autowired ClienteService clientes;
    @Autowired TurnoService turnos;
    @Autowired ProductoRepository productos;

    private VentaRespuesta fiar(Long cliente, int unidades) {
        Producto p = productos.save(new Producto("FIA-" + System.nanoTime(), "Pintura",
                new BigDecimal("10000"), 20));
        return ventas.registrar("admin", new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), unidades)),
                MetodoPago.FIADO, 0, null, null, null, null, null, null, cliente));
    }

    private BigDecimal saldo(Long cliente) {
        return clientes.cuenta(cliente).saldo();
    }

    @Test
    void laDeudaSubeConElFiadoYBajaConAbonosYDevoluciones() {
        turnos.abrir("admin", BigDecimal.ZERO);
        Long id = clientes.crear("admin", "Ana Ruiz", "123", null, new BigDecimal("50000"));

        var venta = fiar(id, 4);
        assertThat(venta.clienteNombre()).isEqualTo("Ana Ruiz");
        assertThat(saldo(id)).isEqualByComparingTo("40000");

        assertThat(clientes.abonar("admin", id, new BigDecimal("15000"), MetodoPago.EFECTIVO)).isTrue();
        clientes.abonar("admin", id, new BigDecimal("5000"), MetodoPago.TARJETA);
        assertThat(saldo(id)).isEqualByComparingTo("20000");

        // en el cajón solo entra el abono en efectivo; el fiado no es plata recibida
        var arqueo = turnos.abiertoDe("admin").orElseThrow().arqueo();
        assertThat(arqueo.ventasEfectivo()).isEqualByComparingTo("0");
        assertThat(arqueo.entradas()).isEqualByComparingTo("15000");

        ventas.devolver(venta.id(), Map.of(venta.lineas().get(0).detalleId(), 1), true, MetodoPago.EFECTIVO,
                "admin", "Sobró");
        assertThat(saldo(id)).isEqualByComparingTo("10000");
        assertThat(turnos.abiertoDe("admin").orElseThrow().arqueo().salidas()).isEqualByComparingTo("0");
    }

    @Test
    void respetaElCupoYNoAceptaAbonarDeMas() {
        Long id = clientes.crear("admin", "Luis Peña", null, null, new BigDecimal("25000"));
        assertThatThrownBy(() -> fiar(id, 3)).isInstanceOf(ConflictoException.class).hasMessageContaining("cupo");
        assertThatThrownBy(() -> fiar(null, 1)).isInstanceOf(ConflictoException.class)
                .hasMessageContaining("qué cliente");

        var venta = fiar(id, 2);
        assertThatThrownBy(() -> fiar(id, 1)).isInstanceOf(ConflictoException.class);
        assertThatThrownBy(() -> clientes.abonar("admin", id, new BigDecimal("30000"), MetodoPago.EFECTIVO))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("mayor que la deuda");

        ventas.anular(venta.id(), "admin", "Se arrepintió");
        assertThat(saldo(id)).isEqualByComparingTo("0");
    }
}
