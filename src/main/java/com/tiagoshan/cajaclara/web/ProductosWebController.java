package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.Ajuste;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.productos.ProductoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/productos")
public class ProductosWebController {

    private static final String FORMULARIO = "productos/formulario";

    private final ProductoService servicio;
    private final ProductoRepository productos;

    public ProductosWebController(ProductoService servicio, ProductoRepository productos) {
        this.servicio = servicio;
        this.productos = productos;
    }

    /** Incluye los inactivos para poder volver a activarlos. */
    @GetMapping
    public String lista(Model model) {
        var todos = productos.findAll(Sort.by("nombre")).stream().map(ProductoVista::de).toList();
        var activos = todos.stream().filter(ProductoVista::activo).toList();
        model.addAttribute("productos", todos);
        model.addAttribute("categorias", todos.stream().map(ProductoVista::categoria).distinct().sorted().toList());
        model.addAttribute("activos", activos.size());
        model.addAttribute("bajos", activos.stream().filter(p -> p.stock() > 0 && p.stock() <= 5).count());
        model.addAttribute("agotados", activos.stream().filter(p -> p.stock() == 0).count());
        model.addAttribute("valor", activos.stream()
                .map(p -> p.precio().multiply(BigDecimal.valueOf(p.stock())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "productos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("producto", new ProductoForm());
        return FORMULARIO;
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("producto", ProductoForm.de(servicio.obtener(id)));
        return FORMULARIO;
    }

    @GetMapping("/{id}/historial")
    public String historial(@PathVariable Long id, Model model) {
        var fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VentaVista.ZONA);
        model.addAttribute("producto", servicio.obtener(id));
        model.addAttribute("movimientos", servicio.movimientos(id).stream()
                .map(m -> new Fila(fecha.format(m.getFecha()), m.getTipo().name(), m.getCantidad(),
                        m.getStockResultante(), m.getUsuario(), m.getNota()))
                .toList());
        return "productos/historial";
    }

    public record Fila(String fecha, String tipo, int cantidad, int stock, String usuario, String nota) {
    }

    @PostMapping("/{id}/ajuste")
    public String ajustar(@PathVariable Long id, @Valid Ajuste ajuste, BindingResult errores,
            RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("error", "Indica una cantidad y el motivo.");
        } else {
            try {
                servicio.ajustar(id, ajuste);
                redireccion.addFlashAttribute("mensaje", "Stock actualizado.");
            } catch (ConflictoException e) {
                redireccion.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/productos/" + id + "/historial";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("producto") ProductoForm form, BindingResult errores,
            Model model, RedirectAttributes redireccion) {
        form.setId(null);
        return guardar(form, errores, model, redireccion);
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("producto") ProductoForm form,
            BindingResult errores, Model model, RedirectAttributes redireccion) {
        form.setId(id);
        // el stock no se edita aquí: una venta hecha mientras el formulario estaba abierto se perdería
        form.setStock(servicio.obtener(id).stock());
        return guardar(form, errores, model, redireccion);
    }

    private String guardar(ProductoForm form, BindingResult errores, Model model, RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            model.addAttribute("error", "Revisa los datos: hay campos vacíos o con valores no válidos.");
            return FORMULARIO;
        }
        try {
            if (form.getId() == null) {
                var creado = servicio.crear(form.aPeticion());
                if (!form.isActivo()) {
                    servicio.desactivar(creado.id());
                }
            } else {
                servicio.editar(form.getId(), form.aPeticion());
                if (form.getCosto() == null) {
                    servicio.quitarCosto(form.getId()); // en el formulario, vaciar el campo lo borra
                }
            }
        } catch (ConflictoException e) {
            model.addAttribute("error", e.getMessage());
            return FORMULARIO;
        }
        redireccion.addFlashAttribute("mensaje", "Producto guardado.");
        return "redirect:/productos";
    }
}
