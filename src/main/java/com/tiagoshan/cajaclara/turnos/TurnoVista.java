package com.tiagoshan.cajaclara.turnos;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Lo que muestran las pantallas de un turno, abierto o cerrado. */
public record TurnoVista(Long id, String cajero, String abierto, String cerrado, String cerradoPor, Arqueo arqueo,
        BigDecimal contado, String nota, List<Movimiento> movimientos) {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Bogota"));

    public record Movimiento(String fecha, BigDecimal monto, String motivo) {
    }

    static TurnoVista de(Turno t, Arqueo arqueo) {
        return new TurnoVista(t.getId(), t.getCajero().getNombre(), FORMATO.format(t.getAbiertoEn()),
                t.getCerradoEn() == null ? null : FORMATO.format(t.getCerradoEn()), t.getCerradoPor(), arqueo,
                t.getContado(), t.getNota(), t.getMovimientos().stream()
                        .map(m -> new Movimiento(FORMATO.format(m.getFecha()), m.getMonto(), m.getMotivo()))
                        .toList());
    }

    public boolean abiertoTodavia() {
        return cerrado == null;
    }

    /** Positiva si sobra plata, negativa si falta; nula mientras no se cuente. */
    public BigDecimal diferencia() {
        return contado == null ? null : contado.subtract(arqueo.esperado());
    }

    public String resultado() {
        if (contado == null) {
            return "Abierto";
        }
        int signo = diferencia().signum();
        return signo == 0 ? "Cuadra" : signo > 0 ? "Sobra" : "Falta";
    }
}
