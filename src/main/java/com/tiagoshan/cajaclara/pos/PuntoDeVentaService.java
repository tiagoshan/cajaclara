package com.tiagoshan.cajaclara.pos;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Detecta la impresora térmica del equipo y guarda cómo se usa. */
@Service
public class PuntoDeVentaService {

    /** Nombres habituales de impresoras de recibos. Ante la duda no se elige sola. */
    private static final Pattern TERMICA = Pattern.compile(
            "\\bpos\\b|pos[-_ ]?(58|80)|thermal|t[eé]rmic|receipt|ticket|\\btm-|\\bxp-\\d|\\bsrp-|generic / text only|\\b(58|80) ?mm",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern VIRTUAL = Pattern.compile("pdf|xps|onenote|fax", Pattern.CASE_INSENSITIVE);

    private final Impresoras impresoras;
    private final JdbcTemplate jdbc;

    public PuntoDeVentaService(Impresoras impresoras, JdbcTemplate jdbc) {
        this.impresoras = impresoras;
        this.jdbc = jdbc;
    }

    public record Impresora(String nombre, boolean termica) {
    }

    /** Lo que hay conectado y cuál se va a usar; {@code enUso} es nulo si ninguna sirve. */
    public record Estado(List<Impresora> impresoras, String enUso, Ajustes ajustes) {
    }

    public Estado estado() {
        Ajustes ajustes = ajustes();
        List<Impresora> lista = impresoras.nombres().stream()
                .filter(n -> !VIRTUAL.matcher(n).find())
                .map(n -> new Impresora(n, TERMICA.matcher(n).find()))
                .toList();
        String enUso = lista.stream()
                .filter(i -> ajustes.impresora() == null ? i.termica() : i.nombre().equals(ajustes.impresora()))
                .map(Impresora::nombre).findFirst().orElse(null);
        return new Estado(lista, enUso, ajustes);
    }

    public Ajustes ajustes() {
        return jdbc.queryForObject("select impresora, columnas, imprimir_al_cobrar, abrir_cajon from ajustes_pos",
                (rs, n) -> new Ajustes(rs.getString(1), rs.getInt(2), rs.getBoolean(3), rs.getBoolean(4)));
    }

    public void guardar(Ajustes a) {
        String impresora = a.impresora() == null || a.impresora().isBlank() ? null : a.impresora();
        if (impresora != null && !impresoras.nombres().contains(impresora)) {
            throw new ConflictoException("Esa impresora ya no está conectada");
        }
        jdbc.update("update ajustes_pos set impresora = ?, columnas = ?, imprimir_al_cobrar = ?, abrir_cajon = ?",
                impresora, a.columnas() == 32 ? 32 : 48, a.imprimirAlCobrar(), a.abrirCajon());
    }

    public Optional<String> enUso() {
        return Optional.ofNullable(estado().enUso());
    }

    public void enviar(byte[] datos) {
        impresoras.enviar(enUso().orElseThrow(() -> new ConflictoException(
                "No se detectó una impresora de recibos. Conéctala o elígela en Dispositivos.")), datos);
    }
}
