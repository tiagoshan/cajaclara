package com.tiagoshan.cajaclara.productos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tiagoshan.cajaclara.PostgresDePrueba;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
@WithMockUser(roles = "ADMIN")
class ProductoApiTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    ProductoRepository productos;

    @BeforeEach
    void limpiar() {
        productos.deleteAll();
    }

    private ResultActions crear(String codigo, String precio, int stock) throws Exception {
        return mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("""
                {"codigo":"%s","nombre":"Arroz 500 g","precio":%s,"stock":%d}
                """.formatted(codigo, precio, stock)));
    }

    @Test
    void creaYEncuentraUnProducto() throws Exception {
        crear("A1", "2500.00", 10).andExpect(status().isCreated());

        mvc.perform(get("/api/productos").param("q", "arroz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.contenido[0].codigo").value("A1"));
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        crear("A1", "0", -1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.stock").exists());
    }

    @Test
    void noPermiteCodigosRepetidos() throws Exception {
        crear("A1", "2500", 10).andExpect(status().isCreated());
        crear("A1", "3000", 5).andExpect(status().isConflict());
    }

    @Test
    void desactivarLoSacaDeLaListaSinBorrarlo() throws Exception {
        crear("A1", "2500", 10);
        Long id = productos.findAll().get(0).getId();

        mvc.perform(delete("/api/productos/" + id)).andExpect(status().isNoContent());

        mvc.perform(get("/api/productos")).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/productos/" + id)).andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void respondeNoEncontrado() throws Exception {
        mvc.perform(get("/api/productos/999999")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "CAJERO")
    void elCajeroConsultaPeroNoCrea() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
        crear("A1", "2500", 10).andExpect(status().isForbidden());
    }
}
