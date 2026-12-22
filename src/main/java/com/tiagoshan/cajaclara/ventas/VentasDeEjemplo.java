package com.tiagoshan.cajaclara.ventas;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Historial inventado para que el panel se vea con datos. Solo con el perfil "demo" y si aún no hay
 * ventas de días anteriores. No descuenta stock. Usa SQL porque la aplicación no permite fechar ventas atrás.
 */
@Component
@Profile("demo")
class VentasDeEjemplo {

    private final JdbcTemplate jdbc;

    VentasDeEjemplo(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record Item(long id, BigDecimal precio, BigDecimal costo) {
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void crear() {
        Instant ayer = Instant.now().minus(Duration.ofDays(1));
        Integer antiguas = jdbc.queryForObject("select count(*) from ventas where fecha < ?", Integer.class,
                Timestamp.from(ayer));
        List<Item> items = jdbc.query("select id, precio, costo from productos where activo",
                (rs, n) -> new Item(rs.getLong(1), rs.getBigDecimal(2), rs.getBigDecimal(3)));
        List<Long> cajeros = jdbc.queryForList("select id from usuarios order by id desc limit 1", Long.class);
        if (antiguas == null || antiguas > 0 || items.isEmpty() || cajeros.isEmpty()) {
            return;
        }
        Random azar = new Random(7);
        String[] metodos = {"EFECTIVO", "EFECTIVO", "EFECTIVO", "TARJETA", "TARJETA", "TRANSFERENCIA"};
        for (int dia = 45; dia >= 1; dia--) {
            for (int v = 1 + azar.nextInt(6); v > 0; v--) {
                Instant fecha = Instant.now().minus(Duration.ofDays(dia)).minusSeconds(azar.nextInt(14_000));
                Item item = items.get(azar.nextInt(items.size()));
                int cantidad = 1 + azar.nextInt(3);
                BigDecimal total = item.precio().multiply(BigDecimal.valueOf(cantidad));
                Long venta = jdbc.queryForObject(
                        "with n as (update consecutivos set ultimo = ultimo + 1 where nombre = 'factura' returning ultimo) "
                                + "insert into ventas (fecha, cajero_id, total, metodo_pago, numero) "
                                + "select ?, ?, ?, ?, ultimo from n returning id",
                        Long.class, Timestamp.from(fecha), cajeros.get(0), total, metodos[azar.nextInt(metodos.length)]);
                jdbc.update("insert into detalles_venta (venta_id, producto_id, cantidad, precio_unitario, costo_unitario) "
                        + "values (?, ?, ?, ?, ?)", venta, item.id(), cantidad, item.precio(),
                        item.costo());
            }
        }
    }
}
