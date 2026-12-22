package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    public record Fila(String fecha, String usuario, String tipo, String accion, String detalle) {
    }

    @GetMapping("/auditoria")
    public String lista(@RequestParam(required = false) Accion accion, Model model) {
        var fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VentaVista.ZONA);
        model.addAttribute("acciones", Accion.values());
        model.addAttribute("elegida", accion);
        model.addAttribute("registros", auditoria.recientes(accion).stream()
                .map(r -> new Fila(fecha.format(r.fecha()), r.usuario(), r.accion().name(),
                        r.accion().etiqueta(), r.detalle()))
                .toList());
        return "auditoria";
    }
}
