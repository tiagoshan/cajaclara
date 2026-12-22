package com.tiagoshan.cajaclara.turnos;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Efectivo que entra o sale del cajón sin ser una venta: un pago a un domiciliario, más sencillo. */
@Entity
@Table(name = "movimientos_caja")
public class MovimientoCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "turno_id")
    private Turno turno;

    private Instant fecha;
    private BigDecimal monto;
    private String motivo;

    protected MovimientoCaja() {
    }

    MovimientoCaja(Turno turno, BigDecimal monto, String motivo) {
        this.turno = turno;
        this.monto = monto;
        this.motivo = motivo;
        this.fecha = Instant.now();
    }

    public Instant getFecha() { return fecha; }
    public BigDecimal getMonto() { return monto; }
    public String getMotivo() { return motivo; }
}
