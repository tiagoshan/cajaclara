package com.tiagoshan.cajaclara.seguridad;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.tiagoshan.cajaclara.PostgresDePrueba;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "app.usuarios.cajero-password=clave-de-prueba")
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class LoginTests {

    @Autowired
    MockMvc mvc;

    private ResultActions login(String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"usuario":"cajero","password":"%s"}
                        """.formatted(password)));
    }

    @Test
    void sinTokenNoSeEntra() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaUnaContrasenaIncorrecta() throws Exception {
        login("otra").andExpect(status().isUnauthorized());
    }

    @Test
    void elTokenDaAccesoSegunElRol() throws Exception {
        String cuerpo = login("clave-de-prueba").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String cabecera = "Bearer " + JsonPath.<String>read(cuerpo, "$.token");

        mvc.perform(get("/api/productos").header("Authorization", cabecera)).andExpect(status().isOk());
        mvc.perform(get("/api/ventas").header("Authorization", cabecera)).andExpect(status().isForbidden());
    }
}
