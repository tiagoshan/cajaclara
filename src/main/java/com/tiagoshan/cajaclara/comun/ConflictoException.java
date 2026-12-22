package com.tiagoshan.cajaclara.comun;

/** La petición es válida, pero choca con el estado actual (código repetido, falta de stock). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
