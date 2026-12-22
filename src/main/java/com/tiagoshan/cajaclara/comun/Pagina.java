package com.tiagoshan.cajaclara.comun;

import java.util.List;
import org.springframework.data.domain.Page;

/** Respuesta paginada con un formato estable. */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total) {

    public static <T> Pagina<T> de(Page<T> page) {
        return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
