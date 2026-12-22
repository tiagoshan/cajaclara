package com.tiagoshan.cajaclara.compras;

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
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    @Column(name = "numero_factura")
    private String numeroFactura;

    private Instant fecha;
    private String usuario;
    private BigDecimal total = BigDecimal.ZERO;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "compra_id", nullable = false)
    @OrderBy("id")
    private List<CompraDetalle> detalles = new ArrayList<>();

    protected Compra() {
    }

    Compra(Proveedor proveedor, String numeroFactura, String usuario) {
        this.proveedor = proveedor;
        this.numeroFactura = numeroFactura;
        this.usuario = usuario;
        this.fecha = Instant.now();
    }

    void agregar(CompraDetalle detalle) {
        detalles.add(detalle);
        total = total.add(detalle.subtotal());
    }

    public Long getId() { return id; }
    public Proveedor getProveedor() { return proveedor; }
    public String getNumeroFactura() { return numeroFactura; }
    public Instant getFecha() { return fecha; }
    public String getUsuario() { return usuario; }
    public BigDecimal getTotal() { return total; }
    public List<CompraDetalle> getDetalles() { return detalles; }
}
