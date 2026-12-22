package com.tiagoshan.cajaclara.ventas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** El cliente solo dice qué y cuánto: el precio y el total los pone el servidor. */
public record VentaPeticion(@NotEmpty @Size(max = 100) List<@NotNull @Valid Linea> lineas, MetodoPago metodoPago) {

    /** Si no se indica el método de pago, es efectivo. */
    public VentaPeticion {
        if (metodoPago == null) {
            metodoPago = MetodoPago.EFECTIVO;
        }
    }

    public VentaPeticion(List<Linea> lineas) {
        this(lineas, null);
    }

    public record Linea(@NotNull Long productoId, @NotNull @Min(1) @Max(10000) Integer cantidad) {
    }
}
