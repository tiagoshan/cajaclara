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
import com.tiagoshan.cajaclara.turnos.TurnoVista;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;

// base propia: deja ventas que estorbarían la limpieza de otras pruebas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.prueba=turnos"})
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class TurnoTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    TurnoService turnos;
    @Autowired
    VentaService ventas;
    @Autowired
    ProductoRepository productos;

    @Test
    void elCierreCuadraSoloElEfectivoYNoCambiaDespues() throws Exception {
        Producto p = productos.save(new Producto("TURNO-1", "Producto de turno", new BigDecimal("1000"), 20));
        Long id = turnos.abrir("admin", new BigDecimal("50000"));
        assertThatThrownBy(() -> turnos.abrir("admin", BigDecimal.ZERO)).isInstanceOf(ConflictoException.class);

        var efectivo = ventas.registrar("admin",
                new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 3))));
        ventas.registrar("admin", new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 2)), MetodoPago.TARJETA));
        var anulada = ventas.registrar("admin",
                new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 5))));
        ventas.anular(anulada.id(), "admin", "Error");
        turnos.mover(id, "admin", true, new BigDecimal("10000"), true, "Domicilio");

        mvc.perform(get("/turnos").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Contar y cerrar")));
        assertThatThrownBy(() -> turnos.ver(id, "otro", false)).isInstanceOf(AccessDeniedException.class);

        mvc.perform(post("/turnos/" + id + "/cerrar").with(csrf()).with(user("admin").roles("ADMIN"))
                .param("contado", "42000")).andExpect(status().is3xxRedirection());
        ventas.anular(efectivo.id(), "admin", "Devolución tardía");

        TurnoVista cierre = turnos.ver(id, "admin", true);
        assertThat(cierre.arqueo().esperado()).isEqualByComparingTo("43000");
        assertThat(cierre.arqueo().ventasTarjeta()).isEqualByComparingTo("2000");
        assertThat(cierre.diferencia()).isEqualByComparingTo("-1000");
        mvc.perform(get("/turnos/" + id).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("FALTA")));
    }
}
