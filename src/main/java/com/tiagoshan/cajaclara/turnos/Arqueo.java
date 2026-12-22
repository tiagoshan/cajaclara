package com.tiagoshan.cajaclara.turnos;

import java.math.BigDecimal;

/** Las cuentas de un turno. Solo el efectivo pasa por el cajón; tarjeta y transferencia son informativas. */
public record Arqueo(BigDecimal base, BigDecimal ventasEfectivo, BigDecimal ventasTarjeta,
        BigDecimal ventasTransferencia, BigDecimal entradas, BigDecimal salidas) {

    public BigDecimal esperado() {
        return base.add(ventasEfectivo).add(entradas).subtract(salidas);
    }
}
