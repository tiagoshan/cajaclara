package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Recibe el cobro desde la pantalla de caja (usa la sesión y CSRF, no el token de la API). */
@Hidden
@RestController
public class CajaController {

    private final VentaService ventas;

    public CajaController(VentaService ventas) {
        this.ventas = ventas;
    }

    @PostMapping("/caja/ventas")
    @ResponseStatus(HttpStatus.CREATED)
    public VentaRespuesta cobrar(@Valid @RequestBody VentaPeticion peticion, Principal cajero) {
        return ventas.registrar(cajero.getName(), peticion);
    }
}
