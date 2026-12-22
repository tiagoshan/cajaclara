package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.productos.Movimiento;
import com.tiagoshan.cajaclara.productos.MovimientoRepository;
import com.tiagoshan.cajaclara.productos.TipoMovimiento;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.comun.Pagina;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.usuarios.Usuario;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VentaService {

    private final VentaRepository ventas;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    private final MovimientoRepository movimientos;
    private final Consecutivos consecutivos;

    public VentaService(VentaRepository ventas, ProductoRepository productos, UsuarioRepository usuarios,
            MovimientoRepository movimientos, Consecutivos consecutivos) {
        this.consecutivos = consecutivos;
        this.movimientos = movimientos;
        this.ventas = ventas;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    /**
     * Registra una venta en una sola transacción: si cualquier línea falla,
     * la excepción deshace todo, incluido el stock ya descontado.
     */
    public VentaRespuesta registrar(String nombreCajero, VentaPeticion peticion) {
        Usuario cajero = usuarios.findByNombre(nombreCajero)
                .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + nombreCajero));

        Map<Long, Producto> bloqueados = productos.bloquearParaVenta(
                        new TreeSet<>(peticion.lineas().stream().map(VentaPeticion.Linea::productoId).toList())).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        // Las líneas iguales se juntan; un nombre o precio distinto las mantiene aparte.
        Map<Renglon, Integer> renglones = new LinkedHashMap<>();
        for (VentaPeticion.Linea linea : peticion.lineas()) {
            Producto producto = bloqueados.get(linea.productoId());
            if (producto == null) {
                throw new NoEncontradoException("No existe el producto " + linea.productoId());
            }
            if (!producto.isActivo()) {
                throw new ConflictoException("El producto " + producto.getNombre() + " está desactivado");
            }
            String nombre = producto.getNombre().equalsIgnoreCase(linea.nombre()) ? null : linea.nombre();
            BigDecimal precio = linea.precio() == null || linea.precio().compareTo(producto.getPrecio()) == 0
                    ? null : linea.precio().setScale(2);
            renglones.merge(new Renglon(producto.getId(), nombre, precio), linea.cantidad(), Integer::sum);
        }

        Venta venta = new Venta(cajero, peticion.metodoPago());
        Map<Long, Integer> salidas = new TreeMap<>();
        renglones.forEach((renglon, cantidad) -> {
            Producto producto = bloqueados.get(renglon.productoId());
            if (renglon.nombre() == null) {
                producto.descontar(cantidad);
                salidas.merge(producto.getId(), cantidad, Integer::sum);
            }
            venta.agregar(producto, cantidad, renglon.nombre(), renglon.precio());
        });
        venta.cerrar(peticion.descuento(), peticion.recibido());
        venta.facturar(consecutivos.siguienteFactura(), peticion.clienteNombre(), peticion.clienteDocumento());
        ventas.save(venta);
        salidas.forEach((id, cantidad) -> movimientos.save(new Movimiento(bloqueados.get(id),
                TipoMovimiento.VENTA, -cantidad, nombreCajero, "Venta " + venta.factura())));
        return VentaRespuesta.de(venta);
    }

    private record Renglon(Long productoId, String nombre, BigDecimal precio) {
    }

    /** Anula la venta y devuelve las unidades al inventario, todo en una transacción. */
    public VentaRespuesta anular(Long id, String usuario, String motivo) {
        Venta venta = ventas.bloquear(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la venta " + id));
        venta.anular(usuario, motivo.trim());

        Map<Long, Producto> bloqueados = productos.bloquearParaVenta(
                        venta.getDetalles().stream().map(d -> d.getProducto().getId()).toList()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        venta.getDetalles().stream().filter(d -> !d.esOtroArticulo()).forEach(d -> {
            Producto producto = bloqueados.get(d.getProducto().getId());
            producto.reponer(d.getCantidad());
            movimientos.save(new Movimiento(producto, TipoMovimiento.ANULACION, d.getCantidad(), usuario,
                    "Anulación de la venta " + venta.factura()));
        });
        return VentaRespuesta.de(venta);
    }

    @Transactional(readOnly = true)
    public List<VentaRespuesta> entre(Instant desde, Instant hasta) {
        return ventas.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(desde, hasta).stream()
                .map(VentaRespuesta::de).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal totalDesde(Instant desde) {
        return ventas.totalDesde(desde);
    }

    @Transactional(readOnly = true)
    public Pagina<VentaRespuesta> listar(Pageable pageable) {
        return Pagina.de(ventas.findAll(pageable).map(VentaRespuesta::de));
    }

    @Transactional(readOnly = true)
    public VentaRespuesta obtener(Long id) {
        return ventas.findById(id).map(VentaRespuesta::de)
                .orElseThrow(() -> new NoEncontradoException("No existe la venta " + id));
    }
}
