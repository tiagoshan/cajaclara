package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.compras.CompraService;
import com.tiagoshan.cajaclara.compras.Proveedor;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ComprasController {

    private final CompraService compras;
    private final ProductoRepository productos;

    public ComprasController(CompraService compras, ProductoRepository productos) {
        this.compras = compras;
        this.productos = productos;
    }

    public record Fila(Long id, String fecha, CompraService.Resumen compra) {
    }

    @GetMapping("/compras")
    public String lista(Model model) {
        model.addAttribute("compras", compras.recientes().stream()
                .map(c -> new Fila(c.id(), fecha(c.fecha()), c)).toList());
        model.addAttribute("proveedores", compras.proveedores().stream().filter(Proveedor::isActivo).toList());
        model.addAttribute("productos", productos.findAll(Sort.by("nombre")).stream()
                .filter(p -> p.isActivo()).map(ProductoVista::de).toList());
        return "compras/lista";
    }

    @GetMapping("/compras/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        var compra = compras.obtener(id);
        model.addAttribute("compra", compra);
        model.addAttribute("fecha", fecha(compra.fecha()));
        return "compras/detalle";
    }

    @PostMapping("/compras")
    public String registrar(@RequestParam(required = false) Long proveedorId,
            @RequestParam(required = false) String factura, HttpServletRequest peticion, Principal usuario,
            RedirectAttributes redireccion) {
        try {
            compras.registrar(usuario.getName(), proveedorId, factura, lineas(peticion));
            redireccion.addFlashAttribute("mensaje", "Compra registrada: se actualizaron el stock y el costo.");
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/compras";
    }

    @GetMapping("/proveedores")
    public String proveedores(Model model) {
        model.addAttribute("proveedores", compras.proveedores());
        return "compras/proveedores";
    }

    @PostMapping("/proveedores")
    public String crear(@RequestParam String nombre, @RequestParam(required = false) String nit,
            @RequestParam(required = false) String telefono, RedirectAttributes redireccion) {
        try {
            compras.crearProveedor(nombre, nit, telefono);
            redireccion.addFlashAttribute("mensaje", "Proveedor guardado.");
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/proveedores";
    }

    @PostMapping("/proveedores/{id}/estado")
    public String alternar(@PathVariable Long id) {
        compras.alternarProveedor(id);
        return "redirect:/proveedores";
    }

    /** Los renglones llegan como tres listas paralelas; los que están sin producto se ignoran. */
    private static List<CompraService.Linea> lineas(HttpServletRequest peticion) {
        String[] ids = peticion.getParameterValues("productoId");
        String[] cantidades = peticion.getParameterValues("cantidad");
        String[] costos = peticion.getParameterValues("costo");
        List<CompraService.Linea> lineas = new ArrayList<>();
        if (ids == null || cantidades == null || costos == null) {
            return lineas;
        }
        try {
            for (int i = 0; i < ids.length; i++) {
                if (!ids[i].isBlank()) {
                    lineas.add(new CompraService.Linea(Long.valueOf(ids[i]), Integer.parseInt(cantidades[i].trim()),
                            new BigDecimal(costos[i].trim())));
                }
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            throw new ConflictoException("Cada producto necesita cantidad y costo");
        }
        return lineas;
    }

    private static String fecha(Instant momento) {
        return DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VentaVista.ZONA).format(momento);
    }
}
