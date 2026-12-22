package com.tiagoshan.cajaclara;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.usuarios.admin-password=clave-de-prueba")
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class VistasTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    ProductoRepository productos;

    // con datos, para que las filas de las tablas también se dibujen
    @BeforeEach
    void preparar() {
        productos.save(new Producto("VISTA-1", "Producto de prueba", new BigDecimal("1000"), 3));
    }

    @AfterEach
    void limpiar() {
        productos.deleteAll();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void ajustarElStockApareceEnElHistorial() throws Exception {
        Long id = productos.findAll().get(0).getId();
        mvc.perform(post("/productos/" + id + "/ajuste").with(csrf()).param("cantidad", "4").param("nota", "Compra"))
                .andExpect(redirectedUrl("/productos/" + id + "/historial"));
        mvc.perform(get("/productos/" + id + "/historial"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("+4")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void elPanelEntregaUnPuntoPorDia() throws Exception {
        mvc.perform(get("/panel/datos?dias=7")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.dias.length()").value(7));
    }

    @Test
    @WithMockUser(roles = "CAJERO")
    void elCajeroNoVeElCosto() throws Exception {
        Producto producto = productos.findAll().get(0);
        producto.costear(new BigDecimal("777.77"));
        productos.save(producto);
        for (String ruta : new String[] {"/caja", "/productos", "/api/productos", "/api/productos/" + producto.getId()}) {
            mvc.perform(get(ruta)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("777,77"))))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("777.77"))))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Margen"))));
        }
    }

    @Test
    void sinSesionVaAlLogin() throws Exception {
        mvc.perform(get("/caja")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Bienvenido")));
    }

    @Test
    void elFormularioIniciaSesion() throws Exception {
        mvc.perform(formLogin().user("admin").password("clave-de-prueba")).andExpect(redirectedUrl("/caja"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void elAdministradorVeTodasLasPantallas() throws Exception {
        for (String ruta : new String[] {"/caja", "/productos", "/productos/nuevo", "/ventas",
                "/ventas?estado=anuladas&metodo=TARJETA", "/panel"}) {
            mvc.perform(get(ruta)).andExpect(status().isOk()).andExpect(content().string(containsString("CajaClara")));
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void exportaLasVentasEnCsv() throws Exception {
        mvc.perform(get("/ventas/exportar.csv")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Factura")));
    }

    @Test
    @WithMockUser(roles = "CAJERO")
    void elCajeroNoAdministra() throws Exception {
        mvc.perform(get("/caja")).andExpect(status().isOk());
        mvc.perform(get("/ventas")).andExpect(status().isForbidden());
        mvc.perform(get("/panel/datos")).andExpect(status().isForbidden());
        mvc.perform(get("/productos/nuevo")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CAJERO")
    void cobrarExigeElTokenCsrf() throws Exception {
        mvc.perform(post("/caja/ventas").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/caja/ventas").with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void laCotizacionSaleComoTalYNoComoFactura() throws Exception {
        String cuerpo = "{\"lineas\":[{\"productoId\":" + productos.findAll().get(0).getId() + ",\"cantidad\":2}]}";
        mvc.perform(post("/caja/cotizacion").with(csrf()).contentType("application/json").content(cuerpo))
                .andExpect(status().isOk()).andExpect(content().string(containsString("COTIZACIÓN")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Factura FAC"))));
    }
}
