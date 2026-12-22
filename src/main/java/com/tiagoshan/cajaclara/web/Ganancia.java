package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cuánto se ganó en unas ventas. Solo cuentan las líneas con costo conocido; {@code unidadesSinCosto}
 * dice cuántas quedaron por fuera.
 */
public record Ganancia(BigDecimal vendido, BigDecimal costo, int unidadesSinCosto) {

    static Ganancia de(List<VentaRespuesta> ventas) {
        BigDecimal vendido = BigDecimal.ZERO;
        BigDecimal costo = BigDecimal.ZERO;
        int sinCosto = 0;
        for (VentaRespuesta venta : ventas) {
            for (VentaRespuesta.Linea linea : venta.lineas()) {
                if (linea.costoUnitario() == null) {
                    sinCosto += linea.cantidadNeta();
                } else {
                    vendido = vendido.add(linea.neto(venta.descuento()));
                    costo = costo.add(linea.costoTotal());
                }
            }
        }
        return new Ganancia(vendido, costo, sinCosto);
    }

    public BigDecimal getValor() {
        return vendido.subtract(costo);
    }

    /** Falso cuando ninguna línea tenía costo: no hay nada que mostrar. */
    public boolean isConocida() {
        return vendido.signum() != 0 || costo.signum() != 0;
    }
}
