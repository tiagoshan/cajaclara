package com.tiagoshan.cajaclara;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.negocio.nombre=Tienda Prueba"})
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
@DirtiesContext
class ReciboTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    ProductoRepository productos;

    @Test
    void elReciboSoloLoVenElAdminYQuienVendio() throws Exception {
        Producto p = productos.save(new Producto("REC-" + UUID.randomUUID().toString().substring(0, 8),
                "Producto del recibo", new BigDecimal("1500"), 5));
        String venta = mvc.perform(post("/caja/ventas").with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metodoPago\":\"EFECTIVO\",\"clienteNombre\":\"Cliente de Prueba\",\"descuento\":0,\"recibido\":5000,"
                                + "\"lineas\":[{\"productoId\":" + p.getId() + ",\"cantidad\":2}]}"))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        String ruta = "/recibos/" + JsonPath.<Integer>read(venta, "$.id");

        mvc.perform(get(ruta).with(user("admin").roles("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Tienda Prueba")))
                .andExpect(content().string(containsString("no es una factura")))
                .andExpect(content().string(containsString("Cliente de Prueba")))
                .andExpect(content().string(containsString(JsonPath.<String>read(venta, "$.factura"))));
        mvc.perform(get(ruta).with(user("otro").roles("CAJERO"))).andExpect(status().isForbidden());
    }
}
