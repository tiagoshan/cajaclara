package com.tiagoshan.cajaclara.productos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Una entrada o salida de inventario. Solo se añaden: nunca se editan. */
@Entity
@Table(name = "movimientos_stock")
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "producto_id")
    private Long productoId;

    private Instant fecha;

    @Enumerated(EnumType.STRING)
    private TipoMovimiento tipo;

    private int cantidad;

    @Column(name = "stock_resultante")
    private int stockResultante;

    private String usuario;
    private String nota;

    protected Movimiento() {
    }

    /** Se crea después de cambiar el stock del producto. */
    public Movimiento(Producto producto, TipoMovimiento tipo, int cantidad, String usuario, String nota) {
        this.productoId = producto.getId();
        this.fecha = Instant.now();
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.stockResultante = producto.getStock();
        this.usuario = usuario;
        this.nota = nota;
    }

    public Long getId() { return id; }
    public Instant getFecha() { return fecha; }
    public TipoMovimiento getTipo() { return tipo; }
    public int getCantidad() { return cantidad; }
    public int getStockResultante() { return stockResultante; }
    public String getUsuario() { return usuario; }
    public String getNota() { return nota; }
}
