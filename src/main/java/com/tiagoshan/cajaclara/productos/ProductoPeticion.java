package com.tiagoshan.cajaclara.productos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Lo que el cliente envía al crear o editar. {@code activo} es opcional. */
public record ProductoPeticion(
        @NotBlank @Size(max = 30) String codigo,
        @NotBlank @Size(max = 120) String nombre,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal precio,
        @NotNull @Min(0) Integer stock,
        Boolean activo,
        @Size(max = 40) String categoria,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal costo) {

    /** Sin categoría indicada: queda en "General" al crear y no cambia al editar. */
    public ProductoPeticion(String codigo, String nombre, BigDecimal precio, Integer stock, Boolean activo) {
        this(codigo, nombre, precio, stock, activo, null, null);
    }
}
