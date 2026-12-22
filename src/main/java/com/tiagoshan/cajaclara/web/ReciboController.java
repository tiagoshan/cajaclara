package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Recibo para impresora térmica. El cajero solo puede abrir sus propias ventas. */
@Controller
@EnableConfigurationProperties(Negocio.class)
public class ReciboController {

    private final VentaService ventas;
    private final Negocio negocio;

    public ReciboController(VentaService ventas, Negocio negocio) {
        this.ventas = ventas;
        this.negocio = negocio;
    }

    @GetMapping("/recibos/{id}")
    public String recibo(@PathVariable Long id, Authentication sesion, Model model) {
        VentaRespuesta venta = ventas.obtener(id);
        boolean admin = sesion.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!admin && !venta.cajero().equals(sesion.getName())) {
            throw new AccessDeniedException("La venta es de otro cajero");
        }
        model.addAttribute("venta", VentaVista.de(venta));
        model.addAttribute("negocio", negocio);
        return "recibo";
    }
}
