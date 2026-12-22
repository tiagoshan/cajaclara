package com.tiagoshan.cajaclara.productos;

import com.tiagoshan.cajaclara.comun.Pagina;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService servicio;

    public ProductoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Pagina<ProductoRespuesta> listar(@RequestParam(defaultValue = "") String q,
            @ParameterObject @PageableDefault(size = 20, sort = "nombre") Pageable pageable,
            HttpServletRequest sesion) {
        Pagina<ProductoRespuesta> pagina = servicio.listar(q, pageable);
        return sesion.isUserInRole("ADMIN") ? pagina : pagina.cambiar(ProductoRespuesta::sinCosto);
    }

    @GetMapping("/{id}")
    public ProductoRespuesta obtener(@PathVariable Long id, HttpServletRequest sesion) {
        ProductoRespuesta producto = servicio.obtener(id);
        return sesion.isUserInRole("ADMIN") ? producto : producto.sinCosto();
    }

    @PostMapping
    public ResponseEntity<ProductoRespuesta> crear(@Valid @RequestBody ProductoPeticion datos) {
        ProductoRespuesta creado = servicio.crear(datos);
        return ResponseEntity.created(URI.create("/api/productos/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    public ProductoRespuesta editar(@PathVariable Long id, @Valid @RequestBody ProductoPeticion datos) {
        return servicio.editar(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        servicio.desactivar(id);
    }

    @PostMapping("/{id}/ajustes")
    public ProductoRespuesta ajustar(@PathVariable Long id, @Valid @RequestBody Ajuste ajuste) {
        return servicio.ajustar(id, ajuste);
    }

    @GetMapping("/{id}/movimientos")
    public java.util.List<Movimiento> movimientos(@PathVariable Long id) {
        return servicio.movimientos(id);
    }
}
