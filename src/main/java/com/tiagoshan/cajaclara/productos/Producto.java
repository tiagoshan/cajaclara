package com.tiagoshan.cajaclara.productos;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nombre;
    private BigDecimal precio;
    private BigDecimal costo;
    private int stock;
    private String categoria = "General";
    private boolean activo = true;

    /** Control de concurrencia: impide guardar sobre una fila que otro ya cambió. */
    @Version
    private long version;

    protected Producto() {
    }

    public Producto(String codigo, String nombre, BigDecimal precio, int stock) {
        actualizar(codigo, nombre, precio, stock);
    }

    public void actualizar(String codigo, String nombre, BigDecimal precio, int stock) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.precio = precio;
        this.stock = stock;
    }

    public void categorizar(String categoria) {
        this.categoria = categoria == null || categoria.isBlank() ? "General" : categoria.trim();
    }

    public void costear(BigDecimal costo) {
        this.costo = costo;
    }

    public void descontar(int cantidad) {
        if (cantidad > stock) {
            throw new ConflictoException("Stock insuficiente de " + nombre + ": quedan " + stock);
        }
        stock -= cantidad;
    }

    public void reponer(int cantidad) {
        stock += cantidad;
    }

    /** Entra mercancía: el costo queda como el promedio entre lo que había y lo que llega. */
    public void recibir(int cantidad, BigDecimal costoUnitario) {
        costo = costo == null || stock == 0 ? costoUnitario
                : costo.multiply(BigDecimal.valueOf(stock))
                        .add(costoUnitario.multiply(BigDecimal.valueOf(cantidad)))
                        .divide(BigDecimal.valueOf((long) stock + cantidad), 2, RoundingMode.HALF_UP);
        stock += cantidad;
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public BigDecimal getPrecio() { return precio; }
    public BigDecimal getCosto() { return costo; }
    public int getStock() { return stock; }
    public String getCategoria() { return categoria; }
    public boolean isActivo() { return activo; }
}
