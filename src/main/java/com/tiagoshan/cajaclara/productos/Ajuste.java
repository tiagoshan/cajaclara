package com.tiagoshan.cajaclara.productos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cantidad positiva para una entrada, negativa para una salida. */
public record Ajuste(@NotNull @Min(-100000) @Max(100000) Integer cantidad, @NotBlank @Size(max = 200) String nota) {
}
