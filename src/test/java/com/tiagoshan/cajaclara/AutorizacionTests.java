package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import com.tiagoshan.cajaclara.auditoria.AutorizacionRequeridaException;
import com.tiagoshan.cajaclara.auditoria.PinService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// base propia: cambia el PIN y deja ventas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba",
        "app.usuarios.cajero-password=clave-de-prueba", "app.prueba=autorizacion"})
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class AutorizacionTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    VentaService ventas;
    @Autowired
    ProductoRepository productos;
    @Autowired
    PinService pines;
    @Autowired
    AuditoriaService auditoria;

    @Test
    void elCajeroNecesitaElPinParaCambiarPreciosYQuedaRegistrado() throws Exception {
        Producto p = productos.save(new Producto("PIN-1", "Producto con PIN", new BigDecimal("1000"), 20));
        var barato = List.of(new VentaPeticion.Linea(p.getId(), 1, null, new BigDecimal("100")));

        // sin PIN creado no se puede autorizar
        assertThatThrownBy(() -> ventas.registrar("cajero", new VentaPeticion(barato)))
                .isInstanceOf(ConflictoException.class);
        pines.guardar("2468", "2468");

        mvc.perform(post("/caja/ventas").with(csrf()).with(user("cajero").roles("CAJERO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lineas\":[{\"productoId\":" + p.getId() + ",\"cantidad\":1,\"precio\":100}]}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.pinRequerido").value(true));
        assertThat(productos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(20);

        // hasta 5 % de descuento no pide nada
        ventas.registrar("cajero", new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 1)),
                null, 5, null));
        ventas.registrar("cajero", new VentaPeticion(barato, null, null, null, null, null, "2468"));
        // el administrador no necesita PIN
        ventas.registrar("admin", new VentaPeticion(barato));

        assertThat(auditoria.recientes(Accion.CAMBIO_EN_CAJA)).hasSize(2);
        assertThat(auditoria.recientes(Accion.CAMBIO_EN_CAJA).get(1).detalle())
                .contains("Producto con PIN de $1.000 a $100", "autorizado con PIN");

        // cinco fallos bloquean, incluso con el PIN correcto
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> ventas.registrar("cajero",
                    new VentaPeticion(barato, null, null, null, null, null, "0000")))
                    .isInstanceOf(AutorizacionRequeridaException.class);
        }
        assertThatThrownBy(() -> ventas.registrar("cajero",
                new VentaPeticion(barato, null, null, null, null, null, "2468")))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("intentos");
        assertThat(auditoria.recientes(Accion.PIN_FALLIDO)).hasSize(5);

        mvc.perform(get("/auditoria").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/auditoria?accion=PIN_FALLIDO").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(get("/auditoria").with(user("cajero").roles("CAJERO"))).andExpect(status().isForbidden());
        mvc.perform(get("/configuracion").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }
}
