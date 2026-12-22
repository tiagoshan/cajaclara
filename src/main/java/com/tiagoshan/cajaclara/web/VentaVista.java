package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record VentaVista(Long id, String fecha, MetodoPago metodoPago, BigDecimal total, List<Detalle> detalles) {

    static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONA);

    public record Detalle(String productoNombre, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    static VentaVista de(VentaRespuesta v) {
        return new VentaVista(v.id(), FORMATO.format(v.fecha()), v.metodoPago(), v.total(), v.lineas().stream()
                .map(l -> new Detalle(l.producto(), l.cantidad(), l.precioUnitario(), l.subtotal()))
                .toList());
    }
}
