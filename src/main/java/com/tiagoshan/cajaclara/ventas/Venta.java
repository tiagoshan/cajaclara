package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.usuarios.Usuario;
import java.math.RoundingMode;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
import java.util.Map;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant fecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cajero_id")
    private Usuario cajero;

    private Long numero;

    @Column(name = "cliente_nombre")
    private String clienteNombre;

    @Column(name = "cliente_documento")
    private String clienteDocumento;

    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "descuento_porcentaje")
    private int descuento;

    /** Efectivo que entregó el cliente; nulo si no se registró. */
    private BigDecimal recibido;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago")
    private MetodoPago metodoPago;

    @Column(name = "anulada_en")
    private Instant anuladaEn;

    @Column(name = "anulada_por")
    private String anuladaPor;

    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<DetalleVenta> detalles = new ArrayList<>();

    /** Lo ya reintegrado al cliente; el total conserva lo que se facturó. */
    private BigDecimal devuelto = BigDecimal.ZERO;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("fecha")
    private List<Devolucion> devoluciones = new ArrayList<>();

    protected Venta() {
    }

    public Venta(Usuario cajero, MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
        this.cajero = cajero;
        this.fecha = Instant.now();
    }

    public void facturar(long consecutivo, String nombre, String documento) {
        numero = consecutivo;
        paraCliente(nombre, documento);
    }

    void paraCliente(String nombre, String documento) {
        clienteNombre = nombre;
        clienteDocumento = documento;
    }

    public String factura() {
        // una cotización no gasta consecutivo
        return numero == null ? null : "FAC-%06d".formatted(numero);
    }

    public String getClienteNombre() { return clienteNombre; }
    public String getClienteDocumento() { return clienteDocumento; }

    /** Añade una línea con el precio vigente y actualiza el total. */
    public void agregar(Producto producto, int cantidad, String nombre, BigDecimal precio) {
        DetalleVenta detalle = new DetalleVenta(this, producto, cantidad, nombre, precio);
        detalles.add(detalle);
        total = total.add(detalle.subtotal());
    }

    /** Se llama después de añadir todas las líneas. */
    public void cerrar(int porcentaje, BigDecimal efectivo) {
        descuento = porcentaje;
        total = conDescuento(total);
        if (metodoPago == MetodoPago.EFECTIVO && efectivo != null) {
            if (efectivo.compareTo(total) < 0) {
                throw new ConflictoException("El efectivo recibido no alcanza para cubrir el total");
            }
            recibido = efectivo;
        }
    }

    /** La venta no se borra: queda marcada para que el historial cuadre. */
    public void anular(String usuario, String motivo) {
        if (isAnulada()) {
            throw new ConflictoException("La venta " + id + " ya estaba anulada");
        }
        if (devuelto.signum() > 0) {
            throw new ConflictoException("La venta ya tiene devoluciones: devuelve lo que falta en vez de anularla");
        }
        anuladaEn = Instant.now();
        anuladaPor = usuario;
        motivoAnulacion = motivo;
    }

    /** Devuelve unidades de algunas líneas; {@code cantidades} va por id de línea. */
    Devolucion devolver(Map<Long, Integer> cantidades, boolean reingresa, MetodoPago metodo, String usuario,
            String motivo) {
        if (isAnulada()) {
            throw new ConflictoException("La venta está anulada");
        }
        if (cantidades.isEmpty()) {
            throw new ConflictoException("Elige al menos un artículo para devolver");
        }
        List<String> resumen = new ArrayList<>();
        cantidades.forEach((id, cantidad) -> {
            DetalleVenta detalle = detalles.stream().filter(d -> d.getId().equals(id)).findFirst()
                    .orElseThrow(() -> new ConflictoException("Esa línea no es de esta venta"));
            detalle.devolver(cantidad, reingresa);
            resumen.add(cantidad + " x " + detalle.nombre() + (reingresa ? "" : " (no vuelve al inventario)"));
        });
        // se calcula sobre el acumulado para que devolverlo todo sume exactamente el total
        BigDecimal acumulado = conDescuento(detalles.stream()
                .map(d -> d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidadDevuelta())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        var devolucion = new Devolucion(this, usuario, motivo, String.join(", ", resumen),
                acumulado.subtract(devuelto), metodo);
        devuelto = acumulado;
        devoluciones.add(devolucion);
        return devolucion;
    }

    private BigDecimal conDescuento(BigDecimal valor) {
        return valor.multiply(BigDecimal.valueOf(100 - descuento))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getDevuelto() { return devuelto; }
    public List<Devolucion> getDevoluciones() { return devoluciones; }

    public boolean isAnulada() { return anuladaEn != null; }
    public Instant getAnuladaEn() { return anuladaEn; }
    public String getAnuladaPor() { return anuladaPor; }
    public String getMotivoAnulacion() { return motivoAnulacion; }

    public BigDecimal subtotal() {
        return detalles.stream().map(DetalleVenta::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal cambio() {
        return recibido == null ? null : recibido.subtract(total);
    }

    public int getDescuento() { return descuento; }
    public BigDecimal getRecibido() { return recibido; }
    public Long getId() { return id; }
    public Instant getFecha() { return fecha; }
    public Usuario getCajero() { return cajero; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public BigDecimal getTotal() { return total; }
    public List<DetalleVenta> getDetalles() { return detalles; }
}
