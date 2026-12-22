package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import com.tiagoshan.cajaclara.auditoria.PinService;
import com.tiagoshan.cajaclara.clientes.Cliente;
import com.tiagoshan.cajaclara.clientes.ClienteService;
import com.tiagoshan.cajaclara.usuarios.Rol;
import com.tiagoshan.cajaclara.productos.Movimiento;
import com.tiagoshan.cajaclara.productos.MovimientoRepository;
import com.tiagoshan.cajaclara.productos.TipoMovimiento;
import com.tiagoshan.cajaclara.turnos.TurnoService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.comun.Pagina;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.usuarios.Usuario;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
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
    private final TurnoService turnos;
    private final PinService pines;
    private final AuditoriaService auditoria;
    private final int descuentoSinPin;
    private final ClienteService clientes;

    public VentaService(VentaRepository ventas, ProductoRepository productos, UsuarioRepository usuarios,
            MovimientoRepository movimientos, Consecutivos consecutivos, TurnoService turnos,
            PinService pines, AuditoriaService auditoria, ClienteService clientes, @Value("${app.descuento-sin-pin:5}") int descuentoSinPin) {
        this.clientes = clientes;
        this.pines = pines;
        this.auditoria = auditoria;
        this.descuentoSinPin = descuentoSinPin;
        this.turnos = turnos;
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

        Map<Long, Producto> bloqueados = porId(productos.bloquearParaVenta(
                new TreeSet<>(peticion.lineas().stream().map(VentaPeticion.Linea::productoId).toList())));
        Map<Renglon, Integer> renglones = renglones(peticion, bloqueados);
        String cambios = cambiosSensibles(renglones, bloqueados, peticion.descuento());
        if (cambios != null && cajero.getRol() != Rol.ADMIN) {
            pines.exigir(nombreCajero, peticion.pin(), cambios);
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
        venta.cerrar(peticion.descuento(), peticion.recibido(), peticion.tarjeta(), peticion.transferencia());
        String nombre = peticion.clienteNombre();
        String documento = peticion.clienteDocumento();
        if (peticion.metodoPago() == MetodoPago.FIADO) {
            // los datos salen del cliente registrado, no de lo que mande la pantalla
            Cliente cliente = clientes.fiar(peticion.clienteId(), venta.getTotal());
            venta.fiarA(cliente.getId());
            nombre = cliente.getNombre();
            documento = cliente.getDocumento();
        }
        venta.facturar(consecutivos.siguienteFactura(), nombre, documento);
        ventas.save(venta);
        if (cambios != null) {
            auditoria.anotar(nombreCajero, Accion.CAMBIO_EN_CAJA, "Venta " + venta.factura() + ": " + cambios
                    + (cajero.getRol() == Rol.ADMIN ? "" : " (autorizado con PIN)"));
        }
        salidas.forEach((id, cantidad) -> movimientos.save(new Movimiento(bloqueados.get(id),
                TipoMovimiento.VENTA, -cantidad, nombreCajero, "Venta " + venta.factura())));
        return VentaRespuesta.de(venta);
    }

    /** Describe lo que se aparta del catálogo, o devuelve nulo si nada necesita autorización. */
    private String cambiosSensibles(Map<Renglon, Integer> renglones, Map<Long, Producto> catalogo, int descuento) {
        List<String> cambios = new ArrayList<>();
        renglones.forEach((r, cantidad) -> {
            Producto p = catalogo.get(r.productoId());
            if (r.nombre() != null) {
                cambios.add(cantidad + " × " + p.getNombre() + " vendido como «" + r.nombre() + "»");
            }
            if (r.precio() != null) {
                cambios.add(cantidad + " × " + p.getNombre() + " de " + AuditoriaService.pesos(p.getPrecio())
                        + " a " + AuditoriaService.pesos(r.precio()));
            }
        });
        if (descuento > descuentoSinPin) {
            cambios.add("descuento del " + descuento + " %");
        }
        return cambios.isEmpty() ? null : String.join("; ", cambios);
    }

    /** Los mismos precios y totales de una venta, pero no se guarda nada ni se mueve el stock. */
    @Transactional(readOnly = true)
    public VentaRespuesta cotizar(String nombreCajero, VentaPeticion peticion) {
        Usuario cajero = usuarios.findByNombre(nombreCajero)
                .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + nombreCajero));
        Map<Long, Producto> disponibles = porId(productos.findAllById(
                peticion.lineas().stream().map(VentaPeticion.Linea::productoId).toList()));

        // la cotización no lleva pago: así no se exige repartirlo
        Venta cotizacion = new Venta(cajero, MetodoPago.EFECTIVO);
        renglones(peticion, disponibles).forEach((renglon, cantidad) -> cotizacion.agregar(
                disponibles.get(renglon.productoId()), cantidad, renglon.nombre(), renglon.precio()));
        cotizacion.cerrar(peticion.descuento(), null);
        cotizacion.paraCliente(peticion.clienteNombre(), peticion.clienteDocumento());
        return VentaRespuesta.de(cotizacion);
    }

    private static Map<Long, Producto> porId(List<Producto> lista) {
        return lista.stream().collect(Collectors.toMap(Producto::getId, Function.identity()));
    }

    /** Las líneas iguales se juntan; un nombre o precio distinto las mantiene aparte. */
    private static Map<Renglon, Integer> renglones(VentaPeticion peticion, Map<Long, Producto> disponibles) {
        Map<Renglon, Integer> renglones = new LinkedHashMap<>();
        for (VentaPeticion.Linea linea : peticion.lineas()) {
            Producto producto = disponibles.get(linea.productoId());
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
        return renglones;
    }

    private record Renglon(Long productoId, String nombre, BigDecimal precio) {
    }

    /** Anula la venta y devuelve las unidades al inventario, todo en una transacción. */
    public VentaRespuesta anular(Long id, String usuario, String motivo) {
        Venta venta = ventas.bloquear(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la venta " + id));
        venta.anular(usuario, motivo.trim());
        auditoria.anotar(usuario, Accion.ANULACION, "Venta " + venta.factura() + " por "
                + AuditoriaService.pesos(venta.getTotal()) + ". Motivo: " + motivo.trim());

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

    /** Resultado de una devolución; {@code sinTurno} avisa que el efectivo no quedó anotado en ninguna caja. */
    public record Reintegro(BigDecimal monto, MetodoPago metodo, boolean sinTurno) {
    }

    /** Devuelve parte de una venta: stock, dinero y constancia, todo en una transacción. */
    public Reintegro devolver(Long id, Map<Long, Integer> cantidades, boolean reingresa, MetodoPago metodo,
            String usuario, String motivo) {
        Venta venta = ventas.bloquear(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la venta " + id));
        Devolucion devolucion = venta.devolver(cantidades, reingresa, metodo, usuario, motivo.strip());
        if (reingresa) {
            var lineas = venta.getDetalles().stream()
                    .filter(d -> cantidades.containsKey(d.getId()) && !d.esOtroArticulo()).toList();
            Map<Long, Producto> bloqueados = porId(productos.bloquearParaVenta(
                    lineas.stream().map(d -> d.getProducto().getId()).toList()));
            lineas.forEach(d -> {
                Producto producto = bloqueados.get(d.getProducto().getId());
                producto.reponer(cantidades.get(d.getId()));
                movimientos.save(new Movimiento(producto, TipoMovimiento.DEVOLUCION, cantidades.get(d.getId()),
                        usuario, "Devolución de la venta " + venta.factura()));
            });
        }
        // en una venta fiada el método lo decide la venta, no lo que se pidió
        metodo = devolucion.getMetodo();
        boolean sinTurno = metodo == MetodoPago.EFECTIVO && !turnos.sacarPorDevolucion(
                venta.getCajero().getNombre(), usuario, devolucion.getMonto(), "Devolución " + venta.factura());
        auditoria.anotar(usuario, Accion.DEVOLUCION, "Venta " + venta.factura() + ": se devolvieron "
                + AuditoriaService.pesos(devolucion.getMonto()) + " en " + metodo.name().toLowerCase()
                + (reingresa ? "" : " (no volvió al inventario)") + ". Motivo: " + motivo.strip());
        return new Reintegro(devolucion.getMonto(), metodo, sinTurno);
    }

    @Transactional(readOnly = true)
    public List<VentaRespuesta> deCliente(Long clienteId) {
        return ventas.findByClienteIdOrderByFechaDesc(clienteId).stream().map(VentaRespuesta::de).toList();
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
