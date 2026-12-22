package com.tiagoshan.cajaclara.productos;

import java.math.BigDecimal;

public record ProductoRespuesta(Long id, String codigo, String nombre, BigDecimal precio, int stock, boolean activo,
        String categoria, BigDecimal costo) {

    static ProductoRespuesta de(Producto p) {
        return new ProductoRespuesta(p.getId(), p.getCodigo(), p.getNombre(), p.getPrecio(), p.getStock(), p.isActivo(),
                p.getCategoria(), p.getCosto());
    }

    /** El precio de compra es solo para el administrador. */
    ProductoRespuesta sinCosto() {
        return new ProductoRespuesta(id, codigo, nombre, precio, stock, activo, categoria, null);
    }
}
