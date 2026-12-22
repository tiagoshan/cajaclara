package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.ventas.VentaRespuesta;
import com.tiagoshan.cajaclara.ventas.VentaService;
import io.swagger.v3.oas.annotations.Hidden;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/** Resumen del negocio. Las ventas anuladas no cuentan. */
@Hidden
@Controller
public class PanelController {

    private final VentaService ventas;
    private final ProductoRepository productos;

    public PanelController(VentaService ventas, ProductoRepository productos) {
        this.ventas = ventas;
        this.productos = productos;
    }

    public record Punto(String etiqueta, BigDecimal total, int cantidad) {
    }

    public record Resumen(BigDecimal total, int ventas, int unidades, BigDecimal totalAnterior,
            List<Punto> dias, List<Punto> productos, List<Punto> metodos, Ganancia ganancia) {
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        model.addAttribute("porReponer", productos.findAll(Sort.by("stock", "nombre")).stream()
                .filter(p -> p.isActivo() && p.getStock() <= 5).map(ProductoVista::de).toList());
        return "panel";
    }

    @ResponseBody
    @GetMapping("/panel/datos")
    public Resumen datos(@RequestParam(defaultValue = "30") int dias) {
        int rango = Math.max(1, Math.min(dias, 90));
        LocalDate hoy = LocalDate.now(VentaVista.ZONA);
        LocalDate desde = hoy.minusDays(rango - 1L);
        var actuales = validas(desde, hoy.plusDays(1));
        var anteriores = validas(desde.minusDays(rango), desde);

        Map<LocalDate, List<VentaRespuesta>> porDia = new LinkedHashMap<>();
        for (LocalDate d = desde; !d.isAfter(hoy); d = d.plusDays(1)) {
            porDia.put(d, new ArrayList<>());
        }
        actuales.forEach(v -> porDia.get(LocalDate.ofInstant(v.fecha(), VentaVista.ZONA)).add(v));
        List<Punto> serie = porDia.entrySet().stream()
                .map(e -> new Punto(e.getKey().toString(), suma(e.getValue()), e.getValue().size()))
                .toList();

        Map<String, Punto> porProducto = new LinkedHashMap<>();
        actuales.forEach(v -> v.lineas().stream().filter(l -> l.cantidadNeta() > 0)
                .forEach(l -> porProducto.merge(l.producto(), new Punto(l.producto(),
                        l.precioUnitario().multiply(BigDecimal.valueOf(l.cantidadNeta())), l.cantidadNeta()),
                        PanelController::unir)));
        Map<String, Punto> porMetodo = new LinkedHashMap<>();
        actuales.forEach(v -> v.pagosNetos().forEach((metodo, monto) -> porMetodo.merge(metodo.name(),
                new Punto(metodo.name(), monto, 1), PanelController::unir)));

        return new Resumen(suma(actuales), actuales.size(),
                actuales.stream().flatMap(v -> v.lineas().stream()).mapToInt(VentaRespuesta.Linea::cantidadNeta).sum(),
                suma(anteriores), serie,
                porProducto.values().stream().sorted(Comparator.comparingInt(Punto::cantidad).reversed()).limit(6).toList(),
                porMetodo.values().stream().sorted(Comparator.comparing(Punto::total).reversed()).toList(),
                Ganancia.de(actuales));
    }

    private List<VentaRespuesta> validas(LocalDate desde, LocalDate hasta) {
        return ventas.entre(desde.atStartOfDay(VentaVista.ZONA).toInstant(),
                        hasta.atStartOfDay(VentaVista.ZONA).toInstant()).stream()
                // una venta devuelta por completo tampoco cuenta
                .filter(v -> !v.anulada() && v.neto().signum() > 0).toList();
    }

    private static BigDecimal suma(List<VentaRespuesta> lista) {
        return lista.stream().map(VentaRespuesta::neto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Punto unir(Punto a, Punto b) {
        return new Punto(a.etiqueta(), a.total().add(b.total()), a.cantidad() + b.cantidad());
    }
}
