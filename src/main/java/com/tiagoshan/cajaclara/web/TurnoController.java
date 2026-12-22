package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.pos.PuntoDeVentaService;
import com.tiagoshan.cajaclara.pos.TicketEscPos;
import com.tiagoshan.cajaclara.turnos.TurnoService;
import com.tiagoshan.cajaclara.turnos.TurnoVista;
import java.math.BigDecimal;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TurnoController {

    private final TurnoService turnos;
    private final ComercioService comercio;
    private final PuntoDeVentaService pos;
    private final Dinero dinero;

    public TurnoController(TurnoService turnos, ComercioService comercio, PuntoDeVentaService pos, Dinero dinero) {
        this.turnos = turnos;
        this.comercio = comercio;
        this.pos = pos;
        this.dinero = dinero;
    }

    @GetMapping("/turnos")
    public String miTurno(Authentication sesion, Model model) {
        model.addAttribute("turno", turnos.abiertoDe(sesion.getName()).orElse(null));
        model.addAttribute("recientes", turnos.recientes(sesion.getName(), esAdmin(sesion)));
        return "turnos/turno";
    }

    @GetMapping("/turnos/{id}")
    public String ver(@PathVariable Long id, Authentication sesion, Model model) {
        TurnoVista turno = turnos.ver(id, sesion.getName(), esAdmin(sesion));
        model.addAttribute("turno", turno);
        if (turno.abiertoTodavia()) {
            return "turnos/turno";
        }
        model.addAttribute("negocio", comercio.actual());
        model.addAttribute("columnas", pos.ajustes().columnas());
        model.addAttribute("hayImpresora", pos.enUso().isPresent());
        return "turnos/cierre";
    }

    @PostMapping("/turnos")
    public String abrir(@RequestParam BigDecimal base, Authentication sesion, RedirectAttributes redireccion) {
        intentar(redireccion, "Turno abierto. ¡Buenas ventas!", () -> turnos.abrir(sesion.getName(), base));
        return "redirect:/turnos";
    }

    @PostMapping("/turnos/{id}/movimientos")
    public String mover(@PathVariable Long id, @RequestParam BigDecimal monto, @RequestParam String tipo,
            @RequestParam String motivo, Authentication sesion, RedirectAttributes redireccion) {
        intentar(redireccion, "Movimiento anotado.", () -> turnos.mover(id, sesion.getName(), esAdmin(sesion),
                monto, "salida".equals(tipo), motivo));
        return "redirect:/turnos/" + id;
    }

    @PostMapping("/turnos/{id}/cerrar")
    public String cerrar(@PathVariable Long id, @RequestParam BigDecimal contado,
            @RequestParam(required = false) String nota, Authentication sesion, RedirectAttributes redireccion) {
        intentar(redireccion, "Turno cerrado.",
                () -> turnos.cerrar(id, sesion.getName(), esAdmin(sesion), contado, nota));
        return "redirect:/turnos/" + id;
    }

    @PostMapping("/turnos/{id}/pos")
    public String imprimir(@PathVariable Long id, Authentication sesion, RedirectAttributes redireccion) {
        TurnoVista turno = turnos.ver(id, sesion.getName(), esAdmin(sesion));
        intentar(redireccion, "Cierre enviado a la impresora.",
                () -> pos.enviar(ticket(turno, pos.ajustes().columnas())));
        return "redirect:/turnos/" + id;
    }

    private byte[] ticket(TurnoVista v, int columnas) {
        var a = v.arqueo();
        TicketEscPos t = new TicketEscPos(columnas);
        t.negrita(true).centrado(comercio.actual().nombre()).centrado("CIERRE DE CAJA").negrita(false).separador()
                .linea("Cajero: " + v.cajero()).linea("Abrió:  " + v.abierto()).linea("Cerró:  " + v.cerrado())
                .separador()
                .fila("Base", dinero.formato(a.base()))
                .fila("Ventas en efectivo", dinero.formato(a.ventasEfectivo()))
                .fila("Entradas", dinero.formato(a.entradas()))
                .fila("Salidas", "-" + dinero.formato(a.salidas()))
                .negrita(true).fila("Debe haber", dinero.formato(a.esperado()))
                .fila("Contado", dinero.formato(v.contado()))
                .fila(v.resultado(), dinero.formato(v.diferencia().abs())).negrita(false).separador()
                .fila("Tarjeta", dinero.formato(a.ventasTarjeta()))
                .fila("Transferencia", dinero.formato(a.ventasTransferencia()));
        v.movimientos().forEach(m -> t.fila(m.motivo(), dinero.formato(m.monto())));
        if (v.nota() != null) {
            t.linea("Nota: " + v.nota());
        }
        return t.linea("").linea("Firma: ______________________").cortar().bytes();
    }

    private static boolean esAdmin(Authentication sesion) {
        return sesion.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private static void intentar(RedirectAttributes redireccion, String exito, Runnable accion) {
        try {
            accion.run();
            redireccion.addFlashAttribute("mensaje", exito);
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
    }
}
