package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.productos.Producto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "detalles_venta")
public class DetalleVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    private int cantidad;

    @Column(name = "cantidad_devuelta")
    private int cantidadDevuelta;

    @Column(name = "cantidad_perdida")
    private int cantidadPerdida;

    /** Copia del precio al vender: cambiar el producto no altera ventas pasadas. */
    @Column(name = "precio_unitario")
    private BigDecimal precioUnitario;

    @Column(name = "costo_unitario")
    private BigDecimal costoUnitario;

    @Column(name = "nombre_editado")
    private String nombreEditado;

    @Column(name = "precio_lista")
    private BigDecimal precioLista;

    protected DetalleVenta() {
    }

    DetalleVenta(Venta venta, Producto producto, int cantidad, String nombre, BigDecimal precio) {
        this.venta = venta;
        this.producto = producto;
        this.cantidad = cantidad;
        this.nombreEditado = nombre;
        this.precioUnitario = precio == null ? producto.getPrecio() : precio;
        this.precioLista = nombre == null && precio == null ? null : producto.getPrecio();
        // de otro artículo no se sabe el costo
        this.costoUnitario = nombre == null ? producto.getCosto() : null;
    }

    void devolver(int unidades, boolean reingresa) {
        if (unidades <= 0 || unidades > cantidad - cantidadDevuelta) {
            throw new com.tiagoshan.cajaclara.comun.ConflictoException(
                    "De " + nombre() + " solo se pueden devolver " + (cantidad - cantidadDevuelta));
        }
        cantidadDevuelta += unidades;
        if (!reingresa) {
            cantidadPerdida += unidades;
        }
    }

    public Long getId() { return id; }
    public int getCantidadDevuelta() { return cantidadDevuelta; }
    public int getCantidadPerdida() { return cantidadPerdida; }

    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    /** Con nombre propio es un artículo distinto: el del inventario no salió de la tienda. */
    public boolean esOtroArticulo() { return nombreEditado != null; }
    public String nombre() { return esOtroArticulo() ? nombreEditado : producto.getNombre(); }
    public BigDecimal getPrecioLista() { return precioLista; }
    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
}
