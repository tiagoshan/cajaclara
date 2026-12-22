package com.tiagoshan.cajaclara.auditoria;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** PIN de autorización. Un PIN corto se adivina probando, así que tras 5 fallos se bloquea un rato. */
@Service
public class PinService {

    private static final int INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(5);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final AuditoriaService auditoria;
    private final String inicial;
    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();

    public PinService(JdbcTemplate jdbc, PasswordEncoder encoder, AuditoriaService auditoria,
            @Value("${app.pin-autorizacion:}") String inicial) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.auditoria = auditoria;
        this.inicial = inicial;
    }

    private record Fallos(int cuantos, Instant hasta) {
    }

    public boolean configurado() {
        return guardado() != null || !inicial.isBlank();
    }

    public void guardar(String pin, String repetido) {
        if (pin == null || !pin.matches("\\d{4,8}")) {
            throw new ConflictoException("El PIN debe tener entre 4 y 8 números");
        }
        if (!pin.equals(repetido)) {
            throw new ConflictoException("Los dos PIN no coinciden");
        }
        jdbc.update("insert into pin_autorizacion (id, hash) values (1, ?) "
                + "on conflict (id) do update set hash = excluded.hash", encoder.encode(pin));
        fallos.clear();
        auditoria.anotar(AuditoriaService.usuarioActual(), Accion.PIN_CAMBIADO, "Se cambió el PIN de autorización");
    }

    /** No hace nada si el PIN es correcto; si no, lanza la excepción que la caja convierte en pregunta. */
    public void exigir(String usuario, String pin, String motivo) {
        if (!configurado()) {
            throw new ConflictoException("Esto necesita autorización y aún no hay PIN: créalo en Configuración");
        }
        Fallos previos = fallos.get(usuario);
        if (previos != null && previos.hasta() != null) {
            if (Instant.now().isBefore(previos.hasta())) {
                throw new ConflictoException("Demasiados intentos. Espera unos minutos");
            }
            fallos.remove(usuario);
        }
        if (pin == null || pin.isBlank()) {
            throw new AutorizacionRequeridaException("Pide al administrador su PIN para autorizar: " + motivo);
        }
        String hash = guardado();
        if (hash != null ? encoder.matches(pin, hash) : pin.equals(inicial)) {
            fallos.remove(usuario);
            return;
        }
        fallos.merge(usuario, new Fallos(1, null), (antes, uno) -> new Fallos(antes.cuantos() + 1,
                antes.cuantos() + 1 >= INTENTOS ? Instant.now().plus(BLOQUEO) : null));
        auditoria.anotarAparte(usuario, Accion.PIN_FALLIDO, "Al intentar: " + motivo);
        throw new AutorizacionRequeridaException("PIN incorrecto");
    }

    private String guardado() {
        return jdbc.queryForList("select hash from pin_autorizacion", String.class)
                .stream().findFirst().orElse(null);
    }
}
