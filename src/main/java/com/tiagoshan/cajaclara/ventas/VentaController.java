package com.tiagoshan.cajaclara.ventas;

import com.tiagoshan.cajaclara.comun.Pagina;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService servicio;

    public VentaController(VentaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    public ResponseEntity<VentaRespuesta> registrar(@Valid @RequestBody VentaPeticion peticion, Principal cajero) {
        VentaRespuesta venta = servicio.registrar(cajero.getName(), peticion);
        return ResponseEntity.created(URI.create("/api/ventas/" + venta.id())).body(venta);
    }

    @GetMapping
    public Pagina<VentaRespuesta> listar(
            @ParameterObject @PageableDefault(size = 20, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable) {
        return servicio.listar(pageable);
    }

    @PostMapping("/{id}/anulacion")
    public VentaRespuesta anular(@PathVariable Long id, @Valid @RequestBody Anulacion datos, Principal usuario) {
        return servicio.anular(id, usuario.getName(), datos.motivo());
    }

    @GetMapping("/{id}")
    public VentaRespuesta obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }
}
