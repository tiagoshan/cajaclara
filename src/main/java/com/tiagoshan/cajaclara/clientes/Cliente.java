package com.tiagoshan.cajaclara.clientes;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String documento;
    private String telefono;
    /** Lo máximo que puede deber. */
    private BigDecimal cupo;
    private boolean activo = true;

    protected Cliente() {
    }

    Cliente(String nombre, String documento, String telefono, BigDecimal cupo) {
        this.nombre = nombre;
        this.documento = documento;
        this.telefono = telefono;
        this.cupo = cupo;
    }

    void editar(String telefono, BigDecimal cupo) {
        this.telefono = telefono;
        this.cupo = cupo;
    }

    void alternar() {
        activo = !activo;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDocumento() { return documento; }
    public String getTelefono() { return telefono; }
    public BigDecimal getCupo() { return cupo; }
    public boolean isActivo() { return activo; }
}
