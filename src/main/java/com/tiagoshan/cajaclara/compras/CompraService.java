package com.tiagoshan.cajaclara.compras;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.productos.Movimiento;
import com.tiagoshan.cajaclara.productos.MovimientoRepository;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.productos.TipoMovimiento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CompraService {

    private static final BigDecimal MAXIMO = new BigDecimal("9999999999");

    /** Un renglón de la factura del proveedor. */
    public record Linea(Long productoId, int cantidad, BigDecimal costoUnitario) {
    }

    public record Renglon(String nombre, int cantidad, BigDecimal costoUnitario, BigDecimal subtotal) {
    }

    public record Resumen(Long id, Instant fecha, String proveedor, String factura, String usuario,
            BigDecimal total, List<Renglon> renglones) {
    }

    private final CompraRepository compras;
    private final ProveedorRepository proveedores;
    private final ProductoRepository productos;
    private final MovimientoRepository movimientos;
    private final AuditoriaService auditoria;

    public CompraService(CompraRepository compras, ProveedorRepository proveedores, ProductoRepository productos,
            MovimientoRepository movimientos, AuditoriaService auditoria) {
        this.compras = compras;
        this.proveedores = proveedores;
        this.productos = productos;
        this.movimientos = movimientos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<Proveedor> proveedores() {
        return proveedores.findAll(Sort.by("nombre"));
    }

    public Proveedor crearProveedor(String nombre, String nit, String telefono) {
        String limpio = recortar(nombre, 120);
        if (limpio == null) {
            throw new ConflictoException("Escribe el nombre del proveedor");
        }
        if (proveedores.existsByNombreIgnoreCase(limpio)) {
            throw new ConflictoException("Ya existe el proveedor " + limpio);
        }
        return proveedores.save(new Proveedor(limpio, recortar(nit, 30), recortar(telefono, 30)));
    }

    public void alternarProveedor(Long id) {
        proveedor(id).alternar();
    }

    /** Suma la mercancía al stock y recalcula el costo promedio de cada producto. */
    public Long registrar(String usuario, Long proveedorId, String numeroFactura, List<Linea> lineas) {
        if (proveedorId == null) {
            throw new ConflictoException("Elige el proveedor");
        }
        Proveedor proveedor = proveedor(proveedorId);
        if (lineas.isEmpty()) {
            throw new ConflictoException("Agrega al menos un producto a la compra");
        }
        String factura = recortar(numeroFactura, 40);
        if (factura != null && compras.existsByProveedorIdAndNumeroFacturaIgnoreCase(proveedorId, factura)) {
            throw new ConflictoException("La factura " + factura + " de " + proveedor.getNombre() + " ya está registrada");
        }
        var porId = productos.bloquearParaVenta(lineas.stream().map(Linea::productoId).distinct().toList())
                .stream().collect(Collectors.toMap(Producto::getId, Function.identity()));

        Compra compra = new Compra(proveedor, factura, usuario);
        String origen = "Compra a " + proveedor.getNombre() + (factura == null ? "" : ", factura " + factura);
        for (Linea linea : lineas) {
            Producto producto = porId.get(linea.productoId());
            if (producto == null) {
                throw new NoEncontradoException("No existe el producto " + linea.productoId());
            }
            if (linea.cantidad() <= 0 || linea.cantidad() > 1_000_000) {
                throw new ConflictoException("Revisa la cantidad de " + producto.getNombre());
            }
            BigDecimal costo = linea.costoUnitario();
            if (costo == null || costo.signum() < 0 || costo.compareTo(MAXIMO) > 0) {
                throw new ConflictoException("Revisa el costo de " + producto.getNombre());
            }
            costo = costo.setScale(2, RoundingMode.HALF_UP);
            producto.recibir(linea.cantidad(), costo);
            movimientos.save(new Movimiento(producto, TipoMovimiento.COMPRA, linea.cantidad(), usuario,
                    recortar(origen, 200)));
            compra.agregar(new CompraDetalle(producto.getId(), producto.getNombre(), linea.cantidad(), costo));
        }
        compras.save(compra);
        auditoria.anotar(usuario, Accion.COMPRA, recortar(origen, 900) + " por " + AuditoriaService.pesos(compra.getTotal()));
        return compra.getId();
    }

    @Transactional(readOnly = true)
    public List<Resumen> recientes() {
        return compras.findTop100ByOrderByIdDesc().stream().map(CompraService::resumen).toList();
    }

    @Transactional(readOnly = true)
    public Resumen obtener(Long id) {
        return compras.findById(id).map(CompraService::resumen)
                .orElseThrow(() -> new NoEncontradoException("No existe la compra " + id));
    }

    private Proveedor proveedor(Long id) {
        return proveedores.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe el proveedor " + id));
    }

    private static Resumen resumen(Compra c) {
        return new Resumen(c.getId(), c.getFecha(), c.getProveedor().getNombre(), c.getNumeroFactura(),
                c.getUsuario(), c.getTotal(), c.getDetalles().stream()
                        .map(d -> new Renglon(d.getNombre(), d.getCantidad(), d.getCostoUnitario(), d.subtotal()))
                        .toList());
    }

    private static String recortar(String texto, int largo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.length() > largo ? limpio.substring(0, largo) : limpio;
    }
}
