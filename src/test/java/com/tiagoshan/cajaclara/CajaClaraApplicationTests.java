package com.tiagoshan.cajaclara;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Arranca la aplicación contra un PostgreSQL real y desechable (requiere Docker). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresDePrueba.class)
class CajaClaraApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void laAplicacionRespondeQueEstaSana() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
