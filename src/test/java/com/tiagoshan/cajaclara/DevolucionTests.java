package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

// base propia: deja ventas que estorbarían la limpieza de otras pruebas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.prueba=devoluciones"})
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class DevolucionTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    TurnoService turnos;
    @Autowired
    VentaService ventas;
    @Autowired
    ProductoRepository productos;

    @Test
    void devolverParteRegresaStockDineroYEfectivoDeCaja() throws Exception {
        Producto p = productos.save(new Producto("DEV-1", "Producto devuelto", new BigDecimal("999"), 10));
        Long turno = turnos.abrir("admin", new BigDecimal("5000"));
        VentaRespuesta venta = ventas.registrar("admin",
                new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 3))));
        Long linea = venta.lineas().get(0).detalleId();

        mvc.perform(post("/ventas/" + venta.id() + "/devolver").with(csrf()).with(user("admin").roles("ADMIN"))
                .param("cant_" + linea, "1").param("motivo", "Defecto").param("metodo", "EFECTIVO")
                .param("reingresa", "true")).andExpect(status().is3xxRedirection());

        assertThat(productos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(8);
        assertThat(ventas.obtener(venta.id()).neto()).isEqualByComparingTo("1998");
        assertThat(turnos.ver(turno, "admin", true).arqueo().esperado()).isEqualByComparingTo("6998");
        assertThatThrownBy(() -> ventas.anular(venta.id(), "admin", "x")).isInstanceOf(ConflictoException.class);
        assertThatThrownBy(() -> ventas.devolver(venta.id(), Map.of(linea, 3), true, MetodoPago.EFECTIVO,
                "admin", "x")).isInstanceOf(ConflictoException.class);

        // lo dañado no vuelve al inventario
        ventas.devolver(venta.id(), Map.of(linea, 2), false, MetodoPago.TARJETA, "admin", "Roto");
        assertThat(productos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(8);
        assertThat(ventas.obtener(venta.id()).neto()).isEqualByComparingTo("0");

        for (String ruta : List.of("/ventas/" + venta.id(), "/ventas", "/recibos/" + venta.id())) {
            mvc.perform(get(ruta).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        }
        mvc.perform(get("/ventas/" + venta.id()).with(user("admin").roles("ADMIN")))
                .andExpect(content().string(containsString("Devoluciones")));
    }
}
