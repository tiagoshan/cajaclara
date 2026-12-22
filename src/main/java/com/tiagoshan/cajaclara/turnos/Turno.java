package com.tiagoshan.cajaclara.turnos;

import com.tiagoshan.cajaclara.usuarios.Usuario;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "turnos")
public class Turno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cajero_id")
    private Usuario cajero;

    @Column(name = "abierto_en")
    private Instant abiertoEn;
    private BigDecimal base;

    @Column(name = "cerrado_en")
    private Instant cerradoEn;
    @Column(name = "cerrado_por")
    private String cerradoPor;

    @Column(name = "ventas_efectivo")
    private BigDecimal ventasEfectivo;
    @Column(name = "ventas_tarjeta")
    private BigDecimal ventasTarjeta;
    @Column(name = "ventas_transferencia")
    private BigDecimal ventasTransferencia;
    private BigDecimal entradas;
    private BigDecimal salidas;
    private BigDecimal contado;
    private String nota;

    @OneToMany(mappedBy = "turno", cascade = CascadeType.ALL)
    @OrderBy("fecha")
    private List<MovimientoCaja> movimientos = new ArrayList<>();

    protected Turno() {
    }

    Turno(Usuario cajero, BigDecimal base) {
        this.cajero = cajero;
        this.base = base;
        this.abiertoEn = Instant.now();
    }

    void mover(BigDecimal monto, String motivo) {
        movimientos.add(new MovimientoCaja(this, monto, motivo));
    }

    void cerrar(Arqueo arqueo, BigDecimal contado, String nota, String por) {
        this.cerradoEn = Instant.now();
        this.cerradoPor = por;
        this.ventasEfectivo = arqueo.ventasEfectivo();
        this.ventasTarjeta = arqueo.ventasTarjeta();
        this.ventasTransferencia = arqueo.ventasTransferencia();
        this.entradas = arqueo.entradas();
        this.salidas = arqueo.salidas();
        this.contado = contado;
        this.nota = nota;
    }

    /** El arqueo guardado al cerrar; solo existe en turnos cerrados. */
    Arqueo arqueoGuardado() {
        return new Arqueo(base, ventasEfectivo, ventasTarjeta, ventasTransferencia, entradas, salidas);
    }

    public Long getId() { return id; }
    public Usuario getCajero() { return cajero; }
    public Instant getAbiertoEn() { return abiertoEn; }
    public BigDecimal getBase() { return base; }
    public Instant getCerradoEn() { return cerradoEn; }
    public String getCerradoPor() { return cerradoPor; }
    public BigDecimal getContado() { return contado; }
    public String getNota() { return nota; }
    public List<MovimientoCaja> getMovimientos() { return movimientos; }
}
