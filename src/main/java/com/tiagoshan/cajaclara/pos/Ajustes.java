package com.tiagoshan.cajaclara.pos;

/** {@code impresora} nula significa elegirla automáticamente. */
public record Ajustes(String impresora, int columnas, boolean imprimirAlCobrar, boolean abrirCajon) {
}
