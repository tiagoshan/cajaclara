package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.ProductoPeticion;
import com.tiagoshan.cajaclara.productos.ProductoRespuesta;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Datos del formulario. En pantalla el código se llama SKU. */
public class ProductoForm {

    private Long id;
    @NotBlank @Size(max = 30)
    private String sku;
    @NotBlank @Size(max = 120)
    private String nombre;
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
    private BigDecimal precio;
    @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
    private BigDecimal costo;
    @NotNull @Min(0)
    private Integer stock;
    private boolean activo = true;
    @Size(max = 40)
    private String categoria = "General";

    static ProductoForm de(ProductoRespuesta p) {
        ProductoForm form = new ProductoForm();
        form.id = p.id();
        form.sku = p.codigo();
        form.nombre = p.nombre();
        form.precio = p.precio();
        form.stock = p.stock();
        form.costo = p.costo();
        form.activo = p.activo();
        form.categoria = p.categoria();
        return form;
    }

    ProductoPeticion aPeticion() {
        return new ProductoPeticion(sku.trim(), nombre.trim(), precio, stock, activo, categoria, costo);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public BigDecimal getCosto() { return costo; }
    public void setCosto(BigDecimal costo) { this.costo = costo; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
