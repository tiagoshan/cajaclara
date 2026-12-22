package com.tiagoshan.cajaclara.ventas;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Constancia de una devolución: qué volvió, cuánto se reintegró y quién la hizo. */
@Entity
@Table(name = "devoluciones")
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    private Instant fecha;
    private String usuario;
    private String motivo;
    private String resumen;
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    private MetodoPago metodo;

    protected Devolucion() {
    }

    Devolucion(Venta venta, String usuario, String motivo, String resumen, BigDecimal monto, MetodoPago metodo) {
        this.venta = venta;
        this.fecha = Instant.now();
        this.usuario = usuario;
        this.motivo = motivo;
        this.resumen = resumen;
        this.monto = monto;
        this.metodo = metodo;
    }

    public Instant getFecha() { return fecha; }
    public String getUsuario() { return usuario; }
    public String getMotivo() { return motivo; }
    public String getResumen() { return resumen; }
    public BigDecimal getMonto() { return monto; }
    public MetodoPago getMetodo() { return metodo; }
}
