package com.tiagoshan.cajaclara.ventas;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record VentaRespuesta(Long id, Instant fecha, String cajero, BigDecimal total, List<Linea> lineas,
        MetodoPago metodoPago, BigDecimal subtotal, int descuento, BigDecimal recibido, BigDecimal cambio,
        boolean anulada, String motivoAnulacion, String anuladaPor, String factura, String clienteNombre, String clienteDocumento, BigDecimal devuelto, List<Reembolso> devoluciones, Map<MetodoPago, BigDecimal> pagos) {

    public record Reembolso(Instant fecha, String usuario, String motivo, String resumen, BigDecimal monto,
            MetodoPago metodo) {
    }

    /** Lo que de verdad queda cobrado después de las devoluciones. */
    public BigDecimal neto() {
        return total.subtract(devuelto);
    }

    /** Lo cobrado por método tras las devoluciones, que se reparten en proporción. */
    public Map<MetodoPago, BigDecimal> pagosNetos() {
        if (devuelto.signum() == 0) {
            return pagos;
        }
        Map<MetodoPago, BigDecimal> netos = new LinkedHashMap<>();
        BigDecimal resta = neto();
        int faltan = pagos.size();
        for (var pago : pagos.entrySet()) {
            // el último se lleva lo que quede, para que la suma sea exacta
            BigDecimal parte = --faltan == 0 ? resta
                    : pago.getValue().multiply(neto()).divide(total, 2, RoundingMode.HALF_UP);
            netos.put(pago.getKey(), parte);
            resta = resta.subtract(parte);
        }
        return netos;
    }

    private static Map<MetodoPago, BigDecimal> pagos(Venta venta) {
        Map<MetodoPago, BigDecimal> partes = new LinkedHashMap<>();
        for (MetodoPago m : MetodoPago.values()) {
            if (venta.pagado(m).signum() > 0) {
                partes.put(m, venta.pagado(m));
            }
        }
        return partes;
    }

    /** El costo no se publica en el JSON: la respuesta del cobro también la recibe el cajero. */
    public record Linea(Long productoId, String producto, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal,
            @JsonIgnore BigDecimal costoUnitario, String productoBase, BigDecimal precioLista, Long detalleId, int devuelta, int perdida) {

        public int cantidadNeta() {
            return cantidad - devuelta;
        }

        /** Lo que de verdad se cobró por la línea, ya con el descuento de la venta. */
        public BigDecimal neto(int descuento) {
            return precioUnitario.multiply(BigDecimal.valueOf(cantidadNeta())).multiply(BigDecimal.valueOf(100 - descuento))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        public BigDecimal costoTotal() {
            return costoUnitario == null ? null : costoUnitario.multiply(BigDecimal.valueOf(cantidadNeta() + perdida));
        }
    }

    static VentaRespuesta de(Venta venta) {
        return new VentaRespuesta(venta.getId(), venta.getFecha(), venta.getCajero().getNombre(), venta.getTotal(),
                venta.getDetalles().stream()
                        .map(d -> new Linea(d.getProducto().getId(), d.nombre(), d.getCantidad(),
                                d.getPrecioUnitario(), d.subtotal(), d.getCostoUnitario(),
                                d.getPrecioLista() == null ? null : d.getProducto().getNombre(), d.getPrecioLista(),
                                d.getId(), d.getCantidadDevuelta(), d.getCantidadPerdida()))
                        .toList(), venta.getMetodoPago(), venta.subtotal(), venta.getDescuento(), venta.getRecibido(),
                venta.cambio(), venta.isAnulada(), venta.getMotivoAnulacion(), venta.getAnuladaPor(),
                venta.factura(), venta.getClienteNombre(), venta.getClienteDocumento(),
                venta.getDevuelto(), venta.getDevoluciones().stream()
                        .map(d -> new Reembolso(d.getFecha(), d.getUsuario(), d.getMotivo(), d.getResumen(),
                                d.getMonto(), d.getMetodo()))
                        .toList(), pagos(venta));
    }
}
