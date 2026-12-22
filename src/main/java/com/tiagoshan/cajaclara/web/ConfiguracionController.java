package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.auditoria.PinService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.pos.Ajustes;
import com.tiagoshan.cajaclara.pos.PuntoDeVentaService;
import com.tiagoshan.cajaclara.pos.TicketEscPos;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ConfiguracionController {

    private final PuntoDeVentaService pos;

    private final ComercioService comercio;

    private final PinService pines;

    public ConfiguracionController(PuntoDeVentaService pos, ComercioService comercio, PinService pines) {
        this.pines = pines;
        this.comercio = comercio;
        this.pos = pos;
    }

    @GetMapping("/configuracion")
    public String pantalla(Model model) {
        model.addAttribute("estado", pos.estado());
        model.addAttribute("comercio", comercio.actual());
        model.addAttribute("hayPin", pines.configurado());
        return "configuracion";
    }

    /** La pantalla lo consulta cada pocos segundos para notar lo que se conecta. */
    @GetMapping("/configuracion/estado")
    @ResponseBody
    public PuntoDeVentaService.Estado estado() {
        return pos.estado();
    }

    @PostMapping("/configuracion")
    public String guardar(@RequestParam(required = false) String impresora, @RequestParam int columnas,
            @RequestParam(defaultValue = "false") boolean imprimirAlCobrar,
            @RequestParam(defaultValue = "false") boolean abrirCajon, RedirectAttributes redireccion) {
        return hacer(redireccion, "Ajustes guardados.",
                () -> pos.guardar(new Ajustes(impresora, columnas, imprimirAlCobrar, abrirCajon)));
    }

    @PostMapping("/configuracion/comercio")
    public String guardarComercio(@RequestParam String nombre, @RequestParam String nit,
            @RequestParam String direccion, @RequestParam String telefono, RedirectAttributes redireccion) {
        return hacer(redireccion, "Datos del comercio guardados.",
                () -> comercio.guardar(new Negocio(nombre, nit, direccion, telefono)));
    }

    @PostMapping("/configuracion/pin")
    public String guardarPin(@RequestParam String pin, @RequestParam String repetido,
            RedirectAttributes redireccion) {
        return hacer(redireccion, "PIN de autorización guardado.", () -> pines.guardar(pin, repetido));
    }

    @PostMapping("/configuracion/prueba")
    public String prueba(RedirectAttributes redireccion) {
        return hacer(redireccion, "Página de prueba enviada.", () -> pos.enviar(
                new TicketEscPos(pos.ajustes().columnas()).centrado("CajaClara").centrado("Prueba de impresión")
                        .separador().fila("Tildes y eñe", "áéíóú ñ").separador().cortar().bytes()));
    }

    @PostMapping("/configuracion/cajon")
    public String cajon(RedirectAttributes redireccion) {
        return hacer(redireccion, "Orden de apertura enviada al cajón.",
                () -> pos.enviar(new TicketEscPos(48).abrirCajon().bytes()));
    }

    private String hacer(RedirectAttributes redireccion, String exito, Runnable accion) {
        try {
            accion.run();
            redireccion.addFlashAttribute("mensaje", exito);
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/configuracion";
    }
}
