package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.clientes.ClienteService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** El cajero consulta y recibe abonos; crear clientes y dar cupo es del administrador. */
@Controller
public class ClientesController {

    private final ClienteService clientes;
    private final VentaService ventas;

    public ClientesController(ClienteService clientes, VentaService ventas) {
        this.clientes = clientes;
        this.ventas = ventas;
    }

    public record Abonado(String fecha, String usuario, BigDecimal monto, MetodoPago metodo) {
    }

    @GetMapping("/clientes")
    public String lista(Model model) {
        var cuentas = clientes.cuentas();
        model.addAttribute("cuentas", cuentas);
        model.addAttribute("porCobrar", cuentas.stream().map(ClienteService.Cuenta::saldo)
                .filter(s -> s.signum() > 0).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "clientes/lista";
    }

    @GetMapping("/clientes/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        var formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VentaVista.ZONA);
        model.addAttribute("cuenta", clientes.cuenta(id));
        model.addAttribute("ventas", ventas.deCliente(id).stream().map(VentaVista::de).toList());
        model.addAttribute("abonos", clientes.abonosDe(id).stream()
                .map(a -> new Abonado(formato.format(a.getFecha()), a.getUsuario(), a.getMonto(), a.getMetodo()))
                .toList());
        return "clientes/detalle";
    }

    @PostMapping("/clientes")
    public String crear(@RequestParam String nombre, @RequestParam(required = false) String documento,
            @RequestParam(required = false) String telefono, @RequestParam(defaultValue = "0") BigDecimal cupo,
            Principal usuario, RedirectAttributes redireccion) {
        try {
            clientes.crear(usuario.getName(), nombre, documento, telefono, cupo);
            redireccion.addFlashAttribute("mensaje", "Cliente guardado.");
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clientes";
    }

    @PostMapping("/clientes/{id}/editar")
    public String editar(@PathVariable Long id, @RequestParam(required = false) String telefono,
            @RequestParam BigDecimal cupo, Principal usuario, RedirectAttributes redireccion) {
        try {
            clientes.editar(usuario.getName(), id, telefono, cupo);
            redireccion.addFlashAttribute("mensaje", "Cliente actualizado.");
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clientes/" + id;
    }

    @PostMapping("/clientes/{id}/estado")
    public String alternar(@PathVariable Long id) {
        clientes.alternar(id);
        return "redirect:/clientes/" + id;
    }

    @PostMapping("/clientes/{id}/abonos")
    public String abonar(@PathVariable Long id, @RequestParam BigDecimal monto, @RequestParam MetodoPago metodo,
            Principal usuario, RedirectAttributes redireccion) {
        try {
            boolean anotado = clientes.abonar(usuario.getName(), id, monto, metodo);
            redireccion.addFlashAttribute("mensaje", "Abono registrado."
                    + (anotado ? "" : " No hay turno abierto: el efectivo no quedó anotado en caja."));
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clientes/" + id;
    }
}
