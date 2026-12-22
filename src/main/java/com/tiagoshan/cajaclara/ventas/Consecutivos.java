package com.tiagoshan.cajaclara.ventas;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Numeración sin huecos: la fila del contador queda bloqueada hasta que la venta termina,
 * y si la venta se deshace, el número también.
 */
@Component
class Consecutivos {

    private final JdbcTemplate jdbc;

    Consecutivos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long siguienteFactura() {
        return jdbc.queryForObject(
                "update consecutivos set ultimo = ultimo + 1 where nombre = 'factura' returning ultimo", Long.class);
    }
}
