package com.tiagoshan.cajaclara.comun;

import java.util.List;
import java.util.function.UnaryOperator;
import org.springframework.data.domain.Page;

/** Respuesta paginada con un formato estable. */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total) {

    public Pagina<T> cambiar(UnaryOperator<T> cambio) {
        return new Pagina<>(contenido.stream().map(cambio).toList(), pagina, tamano, total);
    }

    public static <T> Pagina<T> de(Page<T> page) {
        return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
