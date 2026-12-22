package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public record VentaVista(Long id, String fecha, String cajero, MetodoPago metodoPago, BigDecimal subtotal, int descuento,
        BigDecimal total, BigDecimal recibido, BigDecimal cambio, boolean anulada, String motivoAnulacion,
        String anuladaPor, int unidades, List<Detalle> detalles, String factura, String clienteNombre, String clienteDocumento,
        Ganancia ganancia, BigDecimal devuelto, BigDecimal neto, List<Devuelta> devoluciones, Map<MetodoPago, BigDecimal> pagos) {

    static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONA);

    public record Detalle(String productoNombre, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal,
            String productoBase, BigDecimal precioLista, Long id, int devuelta) {
    }

    public record Devuelta(String fecha, String usuario, String motivo, String resumen, BigDecimal monto,
            MetodoPago metodo) {
    }

    static VentaVista de(VentaRespuesta v) {
        return new VentaVista(v.id(), FORMATO.format(v.fecha()), v.cajero(), v.metodoPago(), v.subtotal(),
                v.descuento(), v.total(), v.recibido(), v.cambio(), v.anulada(), v.motivoAnulacion(), v.anuladaPor(),
                v.lineas().stream().mapToInt(VentaRespuesta.Linea::cantidadNeta).sum(),
                v.lineas().stream()
                        .map(l -> new Detalle(l.producto(), l.cantidad(), l.precioUnitario(), l.subtotal(),
                                l.productoBase(), l.precioLista(), l.detalleId(), l.devuelta()))
                        .toList(), v.factura(), v.clienteNombre(), v.clienteDocumento(),
                Ganancia.de(List.of(v)), v.devuelto(), v.neto(), v.devoluciones().stream()
                        .map(d -> new Devuelta(FORMATO.format(d.fecha()), d.usuario(), d.motivo(), d.resumen(),
                                d.monto(), d.metodo()))
                        .toList(), v.pagos());
    }
}
