package com.tiagoshan.cajaclara.ventas;

public enum MetodoPago {
    EFECTIVO,
    TARJETA,
    TRANSFERENCIA,
    /** La venta se pagó repartida entre varios de los anteriores. */
    MIXTO
}
