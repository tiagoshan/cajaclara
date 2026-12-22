package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.pos.Ajustes;
import com.tiagoshan.cajaclara.pos.PuntoDeVentaService;
import com.tiagoshan.cajaclara.pos.TicketEscPos;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import jakarta.validation.Valid;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/** Recibo para impresora térmica. El cajero solo puede abrir sus propias ventas. */
@Controller
public class ReciboController {

    private final VentaService ventas;
    private final ComercioService comercio;

    private final PuntoDeVentaService pos;
    private final Dinero dinero;

    public ReciboController(VentaService ventas, ComercioService comercio, PuntoDeVentaService pos, Dinero dinero) {
        this.pos = pos;
        this.dinero = dinero;
        this.ventas = ventas;
        this.comercio = comercio;
    }

    public record Resultado(boolean impreso, boolean sinImpresora, String mensaje) {
    }

    @GetMapping("/recibos/{id}")
    public String recibo(@PathVariable Long id, Authentication sesion, Model model) {
        VentaRespuesta venta = ventaVisible(id, sesion);
        model.addAttribute("venta", VentaVista.de(venta));
        model.addAttribute("negocio", comercio.actual());
        model.addAttribute("columnas", pos.ajustes().columnas());
        return "recibo";
    }

    /** Imprime directo en la térmica. Con {@code automatico} respeta los ajustes y no insiste si no hay impresora. */
    @PostMapping("/recibos/{id}/pos")
    @ResponseBody
    public Resultado imprimir(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean automatico,
            Authentication sesion) {
        VentaRespuesta venta = ventaVisible(id, sesion);
        Ajustes ajustes = pos.ajustes();
        boolean sinImpresora = pos.enUso().isEmpty();
        if (sinImpresora || (automatico && !ajustes.imprimirAlCobrar())) {
            return new Resultado(false, sinImpresora, null);
        }
        boolean cajon = automatico && ajustes.abrirCajon() && venta.pagos().containsKey(MetodoPago.EFECTIVO);
        try {
            pos.enviar(ticket(venta, ajustes.columnas(), cajon));
            return new Resultado(true, false, "Recibo enviado a la impresora.");
        } catch (ConflictoException e) {
            return new Resultado(false, false, e.getMessage());
        }
    }

    @PostMapping("/caja/cotizacion")
    public String cotizacion(@Valid @RequestBody VentaPeticion peticion, Authentication sesion, Model model) {
        model.addAttribute("venta", VentaVista.de(ventas.cotizar(sesion.getName(), peticion)));
        model.addAttribute("negocio", comercio.actual());
        model.addAttribute("columnas", pos.ajustes().columnas());
        return "recibo";
    }

    @PostMapping("/caja/cotizacion/pos")
    @ResponseBody
    public Resultado imprimirCotizacion(@Valid @RequestBody VentaPeticion peticion, Authentication sesion) {
        VentaRespuesta cotizacion = ventas.cotizar(sesion.getName(), peticion);
        if (pos.enUso().isEmpty()) {
            return new Resultado(false, true, null);
        }
        try {
            pos.enviar(ticket(cotizacion, pos.ajustes().columnas(), false));
            return new Resultado(true, false, "Cotización enviada a la impresora.");
        } catch (ConflictoException e) {
            return new Resultado(false, false, e.getMessage());
        }
    }

    private VentaRespuesta ventaVisible(Long id, Authentication sesion) {
        VentaRespuesta venta = ventas.obtener(id);
        boolean admin = sesion.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!admin && !venta.cajero().equals(sesion.getName())) {
            throw new AccessDeniedException("La venta es de otro cajero");
        }
        return venta;
    }

    private byte[] ticket(VentaRespuesta venta, int columnas, boolean cajon) {
        VentaVista v = VentaVista.de(venta);
        TicketEscPos t = new TicketEscPos(columnas);
        Negocio negocio = comercio.actual();
        if (cajon) {
            t.abrirCajon();
        }
        t.negrita(true).centrado(negocio.nombre()).negrita(false)
                .centrado("NIT " + negocio.nit()).centrado(negocio.direccion()).centrado("Tel. " + negocio.telefono())
                .separador()
                .linea(v.factura() == null ? "COTIZACIÓN" : "Factura " + v.factura()).linea(v.fecha())
                .linea("Cliente: " + (v.clienteNombre() == null ? "Consumidor final" : v.clienteNombre()));
        if (v.clienteDocumento() != null) {
            t.linea("Documento: " + v.clienteDocumento());
        }
        t.linea("Atendió: " + v.cajero());
        if (v.anulada()) {
            t.centrado("*** VENTA ANULADA ***");
        }
        t.separador();
        v.detalles().forEach(d -> t.linea(d.productoNombre())
                .fila(d.cantidad() + " x " + dinero.formato(d.precioUnitario()), dinero.formato(d.subtotal())));
        t.separador().fila("Subtotal", dinero.formato(v.subtotal()));
        if (v.descuento() > 0) {
            t.fila("Descuento " + v.descuento() + " %", "-" + dinero.formato(v.subtotal().subtract(v.total())));
        }
        t.negrita(true).fila("TOTAL", dinero.formato(v.total())).negrita(false);
        if (v.devuelto().signum() > 0) {
            t.fila("Devuelto", "-" + dinero.formato(v.devuelto()));
        }
        if (v.factura() == null) {
            return t.separador().centrado("Cotización, no es una factura")
                    .centrado("Precios sujetos a cambio").cortar().bytes();
        }
        t.fila("Pago", v.metodoPago().name());
        if (v.metodoPago() == MetodoPago.MIXTO) {
            v.pagos().forEach((metodo, monto) -> t.fila("  " + metodo.name(), dinero.formato(monto)));
        }
        if (v.recibido() != null) {
            t.fila("Recibido", dinero.formato(v.recibido())).fila("Cambio", dinero.formato(v.cambio()));
        }
        return t.separador().centrado("Gracias por su compra").centrado("No es factura electrónica")
                .cortar().bytes();
    }
}
