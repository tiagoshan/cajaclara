package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.Producto;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record ProductoVista(Long id, String sku, String nombre, BigDecimal precio, int stock, boolean activo,
        String categoria, BigDecimal costo) {

    static ProductoVista de(Producto p) {
        return new ProductoVista(p.getId(), p.getCodigo(), p.getNombre(), p.getPrecio(), p.getStock(), p.isActivo(),
                p.getCategoria(), p.getCosto());
    }

    /** Porcentaje del precio de venta que es ganancia; nulo si no hay costo. */
    public Integer getMargen() {
        return costo == null ? null : precio.subtract(costo).multiply(BigDecimal.valueOf(100))
                .divide(precio, 0, RoundingMode.HALF_UP).intValue();
    }
}
