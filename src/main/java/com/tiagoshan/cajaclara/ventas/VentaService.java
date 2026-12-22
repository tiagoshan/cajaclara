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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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

        // Si un producto viene en varias líneas, se suman las cantidades.
        Map<Long, Integer> cantidades = peticion.lineas().stream().collect(Collectors.toMap(
                VentaPeticion.Linea::productoId, VentaPeticion.Linea::cantidad, Integer::sum, TreeMap::new));

        Map<Long, Producto> bloqueados = productos.bloquearParaVenta(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        Venta venta = new Venta(cajero, peticion.metodoPago());
        cantidades.forEach((id, cantidad) -> {
            Producto producto = bloqueados.get(id);
            if (producto == null) {
                throw new NoEncontradoException("No existe el producto " + id);
            }
            if (!producto.isActivo()) {
                throw new ConflictoException("El producto " + producto.getNombre() + " está desactivado");
            }
            producto.descontar(cantidad);
            venta.agregar(producto, cantidad);
        });
        venta.cerrar(peticion.descuento(), peticion.recibido());
        venta.facturar(consecutivos.siguienteFactura(), peticion.clienteNombre(), peticion.clienteDocumento());
        ventas.save(venta);
        cantidades.forEach((id, cantidad) -> movimientos.save(new Movimiento(bloqueados.get(id),
                TipoMovimiento.VENTA, -cantidad, nombreCajero, "Venta " + venta.factura())));
        return VentaRespuesta.de(venta);
    }

    /** Anula la venta y devuelve las unidades al inventario, todo en una transacción. */
    public VentaRespuesta anular(Long id, String usuario, String motivo) {
        Venta venta = ventas.bloquear(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la venta " + id));
        venta.anular(usuario, motivo.trim());

        Map<Long, Producto> bloqueados = productos.bloquearParaVenta(
                        venta.getDetalles().stream().map(d -> d.getProducto().getId()).toList()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        venta.getDetalles().forEach(d -> {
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
