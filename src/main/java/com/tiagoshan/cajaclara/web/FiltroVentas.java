package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Lo que se elige en la pantalla de ventas. Las fechas son días completos en hora de Colombia. */
public record FiltroVentas(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        MetodoPago metodo,
        String estado) {

    /** Sin fechas, muestra los últimos 30 días. */
    public FiltroVentas {
        if (hasta == null) {
            hasta = LocalDate.now(VentaVista.ZONA);
        }
        if (desde == null) {
            desde = hasta.minusDays(29);
        }
    }

    java.util.List<VentaRespuesta> aplicar(VentaService ventas) {
        return ventas.entre(desde.atStartOfDay(VentaVista.ZONA).toInstant(),
                        hasta.plusDays(1).atStartOfDay(VentaVista.ZONA).toInstant()).stream()
                .filter(v -> metodo == null || v.metodoPago() == metodo)
                .filter(v -> !"validas".equals(estado) || !v.anulada())
                .filter(v -> !"anuladas".equals(estado) || v.anulada())
                .toList();
    }

    public LocalDate hoy() {
        return LocalDate.now(VentaVista.ZONA);
    }
}
