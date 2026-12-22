package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.comun.Pagina;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.usuarios.Usuario;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import java.math.BigDecimal;
import java.time.Instant;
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

    public VentaService(VentaRepository ventas, ProductoRepository productos, UsuarioRepository usuarios) {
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
        return VentaRespuesta.de(ventas.save(venta));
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
