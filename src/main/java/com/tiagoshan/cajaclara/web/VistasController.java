package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.time.LocalDate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class VistasController {

    private final ProductoRepository productos;
    private final VentaService ventas;
    private final Dinero dinero;

    public VistasController(ProductoRepository productos, VentaService ventas, Dinero dinero) {
        this.productos = productos;
        this.ventas = ventas;
        this.dinero = dinero;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/caja";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/caja")
    public String caja(Model model) {
        model.addAttribute("productos", productos.findAll(Sort.by("nombre")).stream()
                .filter(p -> p.isActivo()).map(ProductoVista::de).toList());
        var inicioDelDia = LocalDate.now(VentaVista.ZONA).atStartOfDay(VentaVista.ZONA).toInstant();
        model.addAttribute("totalDia", dinero.formato(ventas.totalDesde(inicioDelDia)));
        return "caja";
    }

    /** Las 100 ventas más recientes. */
    @GetMapping("/ventas")
    public String ventas(Model model) {
        var pagina = ventas.listar(PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "fecha")));
        model.addAttribute("ventas", pagina.contenido().stream().map(VentaVista::de).toList());
        return "ventas/lista";
    }

    @GetMapping("/ventas/{id}")
    public String venta(@PathVariable Long id, Model model) {
        model.addAttribute("venta", VentaVista.de(ventas.obtener(id)));
        return "ventas/detalle";
    }
}
