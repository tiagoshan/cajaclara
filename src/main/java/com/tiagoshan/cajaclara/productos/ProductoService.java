package com.tiagoshan.cajaclara.productos;

import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import java.math.BigDecimal;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.comun.Pagina;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductoService {

    private final ProductoRepository productos;

    private final MovimientoRepository movimientos;

    private final AuditoriaService auditoria;

    public ProductoService(ProductoRepository productos, MovimientoRepository movimientos,
            AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.productos = productos;
        this.movimientos = movimientos;
    }

    /** Suma o resta unidades dejando constancia de quién y por qué. */
    public ProductoRespuesta ajustar(Long id, Ajuste ajuste) {
        Producto producto = productos.bloquearParaVenta(List.of(id)).stream().findFirst()
                .orElseThrow(() -> new NoEncontradoException("No existe el producto " + id));
        int cantidad = ajuste.cantidad();
        if (cantidad == 0) {
            throw new ConflictoException("El ajuste no puede ser cero");
        }
        if (cantidad > 0) {
            producto.reponer(cantidad);
        } else {
            producto.descontar(-cantidad);
        }
        anotar(producto, TipoMovimiento.AJUSTE, cantidad, ajuste.nota().trim());
        return ProductoRespuesta.de(producto);
    }

    @Transactional(readOnly = true)
    public List<Movimiento> movimientos(Long id) {
        buscar(id);
        return movimientos.findTop50ByProductoIdOrderByIdDesc(id);
    }

    private void anotar(Producto producto, TipoMovimiento tipo, int cantidad, String nota) {
        var sesion = SecurityContextHolder.getContext().getAuthentication();
        movimientos.save(new Movimiento(producto, tipo, cantidad,
                sesion == null ? "sistema" : sesion.getName(), nota));
    }

    @Transactional(readOnly = true)
    public Pagina<ProductoRespuesta> listar(String q, Pageable pageable) {
        return Pagina.de(productos.buscarActivos(q, pageable).map(ProductoRespuesta::de));
    }

    @Transactional(readOnly = true)
    public ProductoRespuesta obtener(Long id) {
        return ProductoRespuesta.de(buscar(id));
    }

    public ProductoRespuesta crear(ProductoPeticion datos) {
        if (productos.existsByCodigo(datos.codigo())) {
            throw codigoRepetido(datos.codigo());
        }
        Producto producto = new Producto(datos.codigo(), datos.nombre(), datos.precio(), datos.stock());
        producto.categorizar(datos.categoria());
        producto.costear(datos.costo());
        productos.save(producto);
        anotar(producto, TipoMovimiento.INICIAL, producto.getStock(), "Producto creado");
        return ProductoRespuesta.de(producto);
    }

    public ProductoRespuesta editar(Long id, ProductoPeticion datos) {
        Producto producto = buscar(id);
        if (productos.existsByCodigoAndIdNot(datos.codigo(), id)) {
            throw codigoRepetido(datos.codigo());
        }
        int antes = producto.getStock();
        BigDecimal precioAntes = producto.getPrecio();
        BigDecimal costoAntes = producto.getCosto();
        boolean activoAntes = producto.isActivo();
        producto.actualizar(datos.codigo(), datos.nombre(), datos.precio(), datos.stock());
        if (datos.categoria() != null) {
            producto.categorizar(datos.categoria());
        }
        // como la categoría: si no se envía, se conserva
        if (datos.costo() != null) {
            producto.costear(datos.costo());
        }
        if (Boolean.TRUE.equals(datos.activo())) {
            producto.activar();
        } else if (Boolean.FALSE.equals(datos.activo())) {
            producto.desactivar();
        }
        if (producto.getStock() != antes) {
            anotar(producto, TipoMovimiento.AJUSTE, producto.getStock() - antes, "Edición del producto");
        }
        auditarCambio(producto, "precio", precioAntes, producto.getPrecio());
        auditarCambio(producto, "costo", costoAntes, producto.getCosto());
        if (activoAntes != producto.isActivo()) {
            auditar(producto, producto.isActivo() ? "reactivado" : "desactivado");
        }
        return ProductoRespuesta.de(producto);
    }

    public void quitarCosto(Long id) {
        Producto producto = buscar(id);
        BigDecimal antes = producto.getCosto();
        producto.costear(null);
        auditarCambio(producto, "costo", antes, null);
    }

    /** No se borra: se desactiva para conservar el historial de ventas. */
    public void desactivar(Long id) {
        Producto producto = buscar(id);
        if (producto.isActivo()) {
            producto.desactivar();
            auditar(producto, "desactivado");
        }
    }

    private void auditarCambio(Producto producto, String campo, BigDecimal antes, BigDecimal ahora) {
        boolean igual = antes == null || ahora == null ? antes == ahora : antes.compareTo(ahora) == 0;
        if (!igual) {
            auditar(producto, campo + " de " + AuditoriaService.pesos(antes) + " a " + AuditoriaService.pesos(ahora));
        }
    }

    private void auditar(Producto producto, String cambio) {
        auditoria.anotar(AuditoriaService.usuarioActual(), Accion.PRODUCTO, producto.getNombre() + ": " + cambio);
    }

    private Producto buscar(Long id) {
        return productos.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe el producto " + id));
    }

    private static ConflictoException codigoRepetido(String codigo) {
        return new ConflictoException("Ya existe un producto con el código " + codigo);
    }
}
