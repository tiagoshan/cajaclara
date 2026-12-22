package com.tiagoshan.cajaclara.auditoria;

/** Lo que queda registrado. La etiqueta es la que se ve en pantalla. */
public enum Accion {
    CAMBIO_EN_CAJA("Cambio en caja"),
    PIN_FALLIDO("PIN incorrecto"),
    ANULACION("Venta anulada"),
    DEVOLUCION("Devolución"),
    CIERRE_DE_TURNO("Cierre de turno"),
    PRODUCTO("Producto"),
    COMPRA("Compra"),
    CLIENTE("Cliente"),
    ABONO("Abono"),
    PIN_CAMBIADO("PIN cambiado");

    private final String etiqueta;

    Accion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
