package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.Producto;
import java.math.BigDecimal;

public record ProductoVista(Long id, String sku, String nombre, BigDecimal precio, int stock, boolean activo,
        String categoria) {

    static ProductoVista de(Producto p) {
        return new ProductoVista(p.getId(), p.getCodigo(), p.getNombre(), p.getPrecio(), p.getStock(), p.isActivo(),
                p.getCategoria());
    }
}
