package com.tiagoshan.cajaclara.web;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Datos del negocio que encabezan el recibo; se cambian sin tocar el código. */
@ConfigurationProperties("app.negocio")
public record Negocio(
        @DefaultValue("Ferretería de ejemplo") String nombre,
        @DefaultValue("000000000-0") String nit,
        @DefaultValue("Calle 0 # 0-00") String direccion,
        @DefaultValue("000 000 0000") String telefono) {
}
