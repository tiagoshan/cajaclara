package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.clientes.ClienteService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.time.LocalDate;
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
    private final ClienteService clientes;

    public VistasController(ProductoRepository productos, VentaService ventas, Dinero dinero,
            ClienteService clientes) {
        this.clientes = clientes;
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
        model.addAttribute("fiables", clientes.cuentas().stream()
                .filter(c -> c.cliente().isActivo() && c.cliente().getCupo().signum() > 0).toList());
        return "caja";
    }

    @GetMapping("/ventas")
    public String ventas(FiltroVentas filtro, Model model) {
        var lista = filtro.aplicar(ventas);
        var validas = lista.stream().filter(v -> !v.anulada() && v.neto().signum() > 0).toList();
        BigDecimal total = validas.stream().map(VentaRespuesta::neto).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("filtro", filtro);
        model.addAttribute("ventas", lista.stream().map(VentaVista::de).toList());
        model.addAttribute("total", total);
        model.addAttribute("cantidad", validas.size());
        model.addAttribute("promedio", validas.isEmpty() ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(validas.size()), 0, RoundingMode.HALF_UP));
        model.addAttribute("anuladas", lista.stream().filter(VentaRespuesta::anulada).count());
        return "ventas/lista";
    }

    @GetMapping(value = "/ventas/exportar.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<String> exportar(FiltroVentas filtro) {
        StringBuilder csv = new StringBuilder("\uFEFF")
                .append(Csv.fila("Factura", "Fecha", "Cliente", "Documento", "Cajero", "Pago", "Efectivo", "Tarjeta", "Transferencia", "Fiado", "Subtotal", "Descuento %", "Total", "Devuelto", "Neto", "Estado"));
        filtro.aplicar(ventas).stream().map(VentaVista::de).forEach(v -> csv.append(Csv.fila(v.factura(), v.fecha(),
                v.clienteNombre(), v.clienteDocumento(), v.cajero(), v.metodoPago(), parte(v, MetodoPago.EFECTIVO), parte(v, MetodoPago.TARJETA),
                parte(v, MetodoPago.TRANSFERENCIA), parte(v, MetodoPago.FIADO), v.subtotal().toPlainString(), v.descuento(), v.total().toPlainString(),
                v.devuelto().toPlainString(), v.neto().toPlainString(), v.anulada() ? "Anulada" : "Válida")));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ventas_%s_a_%s.csv\"".formatted(filtro.desde(), filtro.hasta()))
                .body(csv.toString());
    }

    private static String parte(VentaVista venta, MetodoPago metodo) {
        return venta.pagos().getOrDefault(metodo, BigDecimal.ZERO).toPlainString();
    }

    @PostMapping("/ventas/{id}/anular")
    public String anular(@PathVariable Long id, @RequestParam String motivo, Principal usuario,
            RedirectAttributes redireccion) {
        if (motivo.isBlank() || motivo.length() > 200) {
            redireccion.addFlashAttribute("error", "Escribe el motivo (máximo 200 caracteres).");
        } else {
            try {
                ventas.anular(id, usuario.getName(), motivo);
                redireccion.addFlashAttribute("mensaje", "Venta anulada y stock devuelto al inventario.");
            } catch (ConflictoException e) {
                redireccion.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/ventas/" + id;
    }

    /** Las cantidades llegan como {@code cant_<id de línea>}. */
    @PostMapping("/ventas/{id}/devolver")
    public String devolver(@PathVariable Long id, @RequestParam Map<String, String> campos,
            @RequestParam String motivo, @RequestParam MetodoPago metodo,
            @RequestParam(defaultValue = "false") boolean reingresa, Principal usuario,
            RedirectAttributes redireccion) {
        try {
            Map<Long, Integer> cantidades = new LinkedHashMap<>();
            campos.forEach((nombre, valor) -> {
                if (nombre.startsWith("cant_") && !valor.isBlank() && !valor.equals("0")) {
                    cantidades.put(Long.valueOf(nombre.substring(5)), Integer.valueOf(valor));
                }
            });
            if (motivo.isBlank() || motivo.length() > 200) {
                throw new ConflictoException("Escribe el motivo (máximo 200 caracteres).");
            }
            var reintegro = ventas.devolver(id, cantidades, reingresa, metodo, usuario.getName(), motivo);
            redireccion.addFlashAttribute("mensaje", "Devolución registrada. " + (reintegro.metodo() == MetodoPago.FIADO
                    ? "Se descontaron " + dinero.formato(reintegro.monto()) + " de la deuda del cliente."
                    : "Entrega al cliente " + dinero.formato(reintegro.monto()) + " ("
                            + reintegro.metodo().name().toLowerCase() + ").")
                    + (reintegro.sinTurno() ? " No hay turno abierto: la salida no quedó anotada en caja." : ""));
        } catch (ConflictoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        } catch (NumberFormatException e) {
            redireccion.addFlashAttribute("error", "Escribe cantidades válidas.");
        }
        return "redirect:/ventas/" + id;
    }

    @GetMapping("/ventas/{id}")
    public String venta(@PathVariable Long id, Model model) {
        model.addAttribute("venta", VentaVista.de(ventas.obtener(id)));
        return "ventas/detalle";
    }
}
