package com.tiagoshan.cajaclara.auditoria;

/** La operación necesita el PIN del administrador, o el que se escribió no sirve. */
public class AutorizacionRequeridaException extends RuntimeException {

    public AutorizacionRequeridaException(String mensaje) {
        super(mensaje);
    }
}
