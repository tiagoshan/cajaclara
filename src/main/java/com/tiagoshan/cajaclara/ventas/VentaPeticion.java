package com.tiagoshan.cajaclara.ventas;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** El cliente solo dice qué y cuánto: el precio y el total los pone el servidor. */
public record VentaPeticion(@NotEmpty @Size(max = 100) List<@NotNull @Valid Linea> lineas, MetodoPago metodoPago,
        @Min(0) @Max(50) Integer descuento, @DecimalMin("0") BigDecimal recibido,
        @Size(max = 120) String clienteNombre, @Size(max = 30) String clienteDocumento,
        @Size(max = 8) String pin,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal tarjeta,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal transferencia,
        Long clienteId) {

    /** Si no se indica el método de pago, es efectivo. */
    public VentaPeticion {
        if (metodoPago == null) {
            metodoPago = MetodoPago.EFECTIVO;
        }
        if (descuento == null) {
            descuento = 0;
        }
        clienteNombre = limpiar(clienteNombre);
        clienteDocumento = limpiar(clienteDocumento);
    }

    public VentaPeticion(List<Linea> lineas, MetodoPago metodoPago, Integer descuento, BigDecimal recibido,
            String clienteNombre, String clienteDocumento, String pin, BigDecimal tarjeta, BigDecimal transferencia) {
        this(lineas, metodoPago, descuento, recibido, clienteNombre, clienteDocumento, pin, tarjeta, transferencia,
                null);
    }

    public VentaPeticion(List<Linea> lineas, MetodoPago metodoPago, Integer descuento, BigDecimal recibido,
            String clienteNombre, String clienteDocumento, String pin) {
        this(lineas, metodoPago, descuento, recibido, clienteNombre, clienteDocumento, pin, null, null);
    }

    public VentaPeticion(List<Linea> lineas) {
        this(lineas, null, null, null, null, null, null);
    }

    public VentaPeticion(List<Linea> lineas, MetodoPago metodoPago) {
        this(lineas, metodoPago, null, null, null, null, null);
    }

    public VentaPeticion(List<Linea> lineas, MetodoPago metodoPago, Integer descuento, BigDecimal recibido) {
        this(lineas, metodoPago, descuento, recibido, null, null, null);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    /** {@code nombre} y {@code precio} solo se envían si el cajero los cambió para esta factura. */
    public record Linea(@NotNull Long productoId, @NotNull @Min(1) @Max(10000) Integer cantidad,
            @Size(max = 120) String nombre,
            @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal precio) {

        public Linea {
            nombre = limpiar(nombre);
        }

        public Linea(Long productoId, Integer cantidad) {
            this(productoId, cantidad, null, null);
        }
    }
}
