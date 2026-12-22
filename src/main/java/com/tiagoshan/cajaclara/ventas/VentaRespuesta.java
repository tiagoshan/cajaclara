package com.tiagoshan.cajaclara.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VentaRespuesta(Long id, Instant fecha, String cajero, BigDecimal total, List<Linea> lineas,
        MetodoPago metodoPago, BigDecimal subtotal, int descuento, BigDecimal recibido, BigDecimal cambio) {

    public record Linea(Long productoId, String producto, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    static VentaRespuesta de(Venta venta) {
        return new VentaRespuesta(venta.getId(), venta.getFecha(), venta.getCajero().getNombre(), venta.getTotal(),
                venta.getDetalles().stream()
                        .map(d -> new Linea(d.getProducto().getId(), d.getProducto().getNombre(), d.getCantidad(),
                                d.getPrecioUnitario(), d.subtotal()))
                        .toList(), venta.getMetodoPago(), venta.subtotal(), venta.getDescuento(), venta.getRecibido(),
                venta.cambio());
    }
}
