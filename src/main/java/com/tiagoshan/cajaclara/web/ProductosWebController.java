package com.tiagoshan.cajaclara.web;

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
        model.addAttribute("productos",
                productos.findAll(Sort.by("nombre")).stream().map(ProductoVista::de).toList());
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
            }
        } catch (ConflictoException e) {
            model.addAttribute("error", e.getMessage());
            return FORMULARIO;
        }
        redireccion.addFlashAttribute("mensaje", "Producto guardado.");
        return "redirect:/productos";
    }
}
