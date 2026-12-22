package com.tiagoshan.cajaclara.turnos;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Apertura, movimientos de efectivo y cierre de caja. Cada cajero cuadra sus propias ventas. */
@Service
@Transactional
public class TurnoService {

    private static final BigDecimal MAXIMO = new BigDecimal("999999999");

    private final TurnoRepository turnos;
    private final VentaRepository ventas;
    private final UsuarioRepository usuarios;
    private final AuditoriaService auditoria;

    public TurnoService(TurnoRepository turnos, VentaRepository ventas, UsuarioRepository usuarios,
            AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.turnos = turnos;
        this.ventas = ventas;
        this.usuarios = usuarios;
    }

    public Long abrir(String cajero, BigDecimal base) {
        if (turnos.findByCajeroNombreAndCerradoEnIsNull(cajero).isPresent()) {
            throw new ConflictoException("Ya tienes un turno abierto");
        }
        var usuario = usuarios.findByNombre(cajero)
                .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + cajero));
        return turnos.save(new Turno(usuario, valor(base))).getId();
    }

    /** {@code monto} siempre llega positivo; {@code salida} dice hacia dónde va. */
    public void mover(Long id, String usuario, boolean admin, BigDecimal monto, boolean salida, String motivo) {
        Turno turno = abiertoDe(id, usuario, admin);
        BigDecimal valor = valor(monto);
        if (valor.signum() == 0) {
            throw new ConflictoException("El valor debe ser mayor que cero");
        }
        if (motivo == null || motivo.isBlank() || motivo.strip().length() > 120) {
            throw new ConflictoException("Escribe el motivo (máximo 120 caracteres)");
        }
        if (salida && valor.compareTo(arqueo(turno).esperado()) > 0) {
            throw new ConflictoException("No hay tanto efectivo en la caja");
        }
        turno.mover(salida ? valor.negate() : valor, motivo.strip());
    }

    /**
     * Anota la salida del efectivo devuelto en el turno abierto de quien vendió o, si no tiene, en el de
     * quien hace la devolución. Devuelve falso si ninguno tiene turno.
     */
    public boolean sacarPorDevolucion(String vendedor, String quien, BigDecimal monto, String motivo) {
        var turno = turnos.findByCajeroNombreAndCerradoEnIsNull(vendedor)
                .or(() -> turnos.findByCajeroNombreAndCerradoEnIsNull(quien));
        turno.ifPresent(t -> t.mover(monto.negate(), motivo));
        return turno.isPresent();
    }

    /** Anota el efectivo de un abono en el turno abierto de quien lo recibe. Devuelve falso si no tiene. */
    public boolean entrarPorAbono(String quien, BigDecimal monto, String motivo) {
        var turno = turnos.findByCajeroNombreAndCerradoEnIsNull(quien);
        turno.ifPresent(t -> t.mover(monto, motivo));
        return turno.isPresent();
    }

    public void cerrar(Long id, String usuario, boolean admin, BigDecimal contado, String nota) {
        Turno turno = abiertoDe(id, usuario, admin);
        String limpia = nota == null || nota.isBlank() ? null : nota.strip();
        if (limpia != null && limpia.length() > 200) {
            throw new ConflictoException("La nota es demasiado larga");
        }
        Arqueo arqueo = arqueo(turno);
        BigDecimal real = valor(contado);
        turno.cerrar(arqueo, real, limpia, usuario);
        BigDecimal diferencia = real.subtract(arqueo.esperado());
        auditoria.anotar(usuario, Accion.CIERRE_DE_TURNO, "Turno de " + turno.getCajero().getNombre()
                + ": esperado " + AuditoriaService.pesos(arqueo.esperado()) + ", contado "
                + AuditoriaService.pesos(real) + (diferencia.signum() == 0 ? ", cuadrado"
                : (diferencia.signum() > 0 ? ", sobran " : ", faltan ") + AuditoriaService.pesos(diferencia.abs())));
    }

    @Transactional(readOnly = true)
    public Optional<TurnoVista> abiertoDe(String cajero) {
        return turnos.findByCajeroNombreAndCerradoEnIsNull(cajero).map(this::vista);
    }

    @Transactional(readOnly = true)
    public TurnoVista ver(Long id, String usuario, boolean admin) {
        Turno turno = turnos.findById(id).orElseThrow(() -> new NoEncontradoException("No existe el turno " + id));
        exigirPermiso(turno, usuario, admin);
        return vista(turno);
    }

    /** Los últimos turnos: todos para el administrador, los propios para el cajero. */
    @Transactional(readOnly = true)
    public List<TurnoVista> recientes(String usuario, boolean admin) {
        return (admin ? turnos.findTop30ByOrderByAbiertoEnDesc()
                : turnos.findTop30ByCajeroNombreOrderByAbiertoEnDesc(usuario)).stream().map(this::vista).toList();
    }

    private TurnoVista vista(Turno turno) {
        return TurnoVista.de(turno, turno.getCerradoEn() == null ? arqueo(turno) : turno.arqueoGuardado());
    }

    private Turno abiertoDe(Long id, String usuario, boolean admin) {
        Turno turno = turnos.bloquear(id).orElseThrow(() -> new NoEncontradoException("No existe el turno " + id));
        exigirPermiso(turno, usuario, admin);
        if (turno.getCerradoEn() != null) {
            throw new ConflictoException("Ese turno ya está cerrado");
        }
        return turno;
    }

    private static void exigirPermiso(Turno turno, String usuario, boolean admin) {
        if (!admin && !turno.getCajero().getNombre().equals(usuario)) {
            throw new AccessDeniedException("El turno es de otro cajero");
        }
    }

    private Arqueo arqueo(Turno turno) {
        var suyas = ventas.delCajeroDesde(turno.getCajero().getId(), turno.getAbiertoEn()).stream()
                .filter(v -> !v.isAnulada()).toList();
        BigDecimal[] porMetodo = new BigDecimal[MetodoPago.values().length];
        for (MetodoPago m : MetodoPago.values()) {
            porMetodo[m.ordinal()] = suyas.stream().map(v -> v.pagado(m)).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        BigDecimal entradas = turno.getMovimientos().stream().map(MovimientoCaja::getMonto)
                .filter(m -> m.signum() > 0).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal salidas = turno.getMovimientos().stream().map(MovimientoCaja::getMonto)
                .filter(m -> m.signum() < 0).reduce(BigDecimal.ZERO, BigDecimal::add).negate();
        return new Arqueo(turno.getBase(), porMetodo[MetodoPago.EFECTIVO.ordinal()],
                porMetodo[MetodoPago.TARJETA.ordinal()], porMetodo[MetodoPago.TRANSFERENCIA.ordinal()],
                entradas, salidas);
    }

    private static BigDecimal valor(BigDecimal monto) {
        if (monto == null || monto.signum() < 0 || monto.compareTo(MAXIMO) > 0) {
            throw new ConflictoException("Escribe un valor válido");
        }
        return monto.setScale(2, RoundingMode.HALF_UP);
    }
}
