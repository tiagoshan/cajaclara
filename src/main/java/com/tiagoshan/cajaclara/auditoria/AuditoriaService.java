package com.tiagoshan.cajaclara.auditoria;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Deja constancia de quién hizo qué. No ofrece forma de editar ni borrar. */
@Service
public class AuditoriaService {

    private final JdbcTemplate jdbc;

    public AuditoriaService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Registro(Instant fecha, String usuario, Accion accion, String detalle) {
    }

    /** Se guarda junto con la operación: si esta se deshace, el registro también. */
    @Transactional
    public void anotar(String usuario, Accion accion, String detalle) {
        jdbc.update("insert into auditoria (usuario, accion, detalle) values (?, ?, ?)",
                usuario, accion.name(), detalle.length() > 1000 ? detalle.substring(0, 999) + "…" : detalle);
    }

    /** Para lo que debe quedar aunque la operación se rechace. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void anotarAparte(String usuario, Accion accion, String detalle) {
        jdbc.update("insert into auditoria (usuario, accion, detalle) values (?, ?, ?)",
                usuario, accion.name(), detalle);
    }

    /** Las 200 más recientes, de una sola clase o de todas. */
    public List<Registro> recientes(Accion accion) {
        String sql = "select fecha, usuario, accion, detalle from auditoria"
                + (accion == null ? "" : " where accion = ?") + " order by id desc limit 200";
        return jdbc.query(sql, (rs, n) -> {
            Timestamp fecha = rs.getTimestamp(1);
            return new Registro(fecha.toInstant(), rs.getString(2), Accion.valueOf(rs.getString(3)), rs.getString(4));
        }, accion == null ? new Object[0] : new Object[] {accion.name()});
    }

    /** Quien tiene la sesión abierta, para lo que no recibe el nombre por parámetro. */
    public static String usuarioActual() {
        var sesion = SecurityContextHolder.getContext().getAuthentication();
        return sesion == null ? "sistema" : sesion.getName();
    }

    public static String pesos(BigDecimal valor) {
        if (valor == null) {
            return "sin dato";
        }
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        formato.setMaximumFractionDigits(2);
        return "$" + formato.format(valor);
    }
}
