package com.tiagoshan.cajaclara.clientes;

import com.tiagoshan.cajaclara.ventas.MetodoPago;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Lo que un cliente paga de su deuda. */
@Entity
@Table(name = "abonos")
public class Abono {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "cliente_id")
    private Long clienteId;
    private Instant fecha;
    private String usuario;
    private BigDecimal monto;
    @Enumerated(EnumType.STRING)
    private MetodoPago metodo;

    protected Abono() {
    }

    Abono(Long clienteId, String usuario, BigDecimal monto, MetodoPago metodo) {
        this.clienteId = clienteId;
        this.usuario = usuario;
        this.monto = monto;
        this.metodo = metodo;
        this.fecha = Instant.now();
    }

    public Instant getFecha() { return fecha; }
    public String getUsuario() { return usuario; }
    public BigDecimal getMonto() { return monto; }
    public MetodoPago getMetodo() { return metodo; }
}
