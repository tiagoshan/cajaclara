package com.tiagoshan.cajaclara.compras;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "compra_detalles")
public class CompraDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "producto_id")
    private Long productoId;

    private String nombre;
    private int cantidad;

    @Column(name = "costo_unitario")
    private BigDecimal costoUnitario;

    protected CompraDetalle() {
    }

    CompraDetalle(Long productoId, String nombre, int cantidad, BigDecimal costoUnitario) {
        this.productoId = productoId;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
    }

    public BigDecimal subtotal() {
        return costoUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public Long getProductoId() { return productoId; }
    public String getNombre() { return nombre; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
}
