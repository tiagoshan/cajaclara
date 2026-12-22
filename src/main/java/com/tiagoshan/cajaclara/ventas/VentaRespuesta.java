package com.tiagoshan.cajaclara.ventas;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

public record VentaRespuesta(Long id, Instant fecha, String cajero, BigDecimal total, List<Linea> lineas,
        MetodoPago metodoPago, BigDecimal subtotal, int descuento, BigDecimal recibido, BigDecimal cambio,
        boolean anulada, String motivoAnulacion, String anuladaPor, String factura, String clienteNombre, String clienteDocumento) {

    /** El costo no se publica en el JSON: la respuesta del cobro también la recibe el cajero. */
    public record Linea(Long productoId, String producto, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal,
            @JsonIgnore BigDecimal costoUnitario, String productoBase, BigDecimal precioLista) {

        /** Lo que de verdad se cobró por la línea, ya con el descuento de la venta. */
        public BigDecimal neto(int descuento) {
            return subtotal.multiply(BigDecimal.valueOf(100 - descuento))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        public BigDecimal costoTotal() {
            return costoUnitario == null ? null : costoUnitario.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    static VentaRespuesta de(Venta venta) {
        return new VentaRespuesta(venta.getId(), venta.getFecha(), venta.getCajero().getNombre(), venta.getTotal(),
                venta.getDetalles().stream()
                        .map(d -> new Linea(d.getProducto().getId(), d.nombre(), d.getCantidad(),
                                d.getPrecioUnitario(), d.subtotal(), d.getCostoUnitario(),
                                d.getPrecioLista() == null ? null : d.getProducto().getNombre(), d.getPrecioLista()))
                        .toList(), venta.getMetodoPago(), venta.subtotal(), venta.getDescuento(), venta.getRecibido(),
                venta.cambio(), venta.isAnulada(), venta.getMotivoAnulacion(), venta.getAnuladaPor(),
                venta.factura(), venta.getClienteNombre(), venta.getClienteDocumento());
    }
}
