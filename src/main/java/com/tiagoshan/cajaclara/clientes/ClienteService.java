package com.tiagoshan.cajaclara.clientes;

import com.tiagoshan.cajaclara.auditoria.Accion;
import com.tiagoshan.cajaclara.auditoria.AuditoriaService;
import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.comun.NoEncontradoException;
import com.tiagoshan.cajaclara.turnos.TurnoService;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Clientes y fiado. La deuda se calcula: ventas fiadas, menos devoluciones y abonos. */
@Service
@Transactional
public class ClienteService {

    private static final BigDecimal MAXIMO = new BigDecimal("999999999");

    private final ClienteRepository clientes;
    private final AbonoRepository abonos;
    private final VentaRepository ventas;
    private final TurnoService turnos;
    private final AuditoriaService auditoria;

    public ClienteService(ClienteRepository clientes, AbonoRepository abonos, VentaRepository ventas,
            TurnoService turnos, AuditoriaService auditoria) {
        this.clientes = clientes;
        this.abonos = abonos;
        this.ventas = ventas;
        this.turnos = turnos;
        this.auditoria = auditoria;
    }

    /** Un saldo negativo es plata a favor del cliente. */
    public record Cuenta(Cliente cliente, BigDecimal saldo) {

        public BigDecimal disponible() {
            return cliente.getCupo().subtract(saldo).max(BigDecimal.ZERO);
        }
    }

    @Transactional(readOnly = true)
    public List<Cuenta> cuentas() {
        return clientes.findAllByOrderByNombre().stream().map(c -> new Cuenta(c, saldo(c.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public Cuenta cuenta(Long id) {
        Cliente cliente = clientes.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe el cliente " + id));
        return new Cuenta(cliente, saldo(id));
    }

    @Transactional(readOnly = true)
    public List<Abono> abonosDe(Long id) {
        return abonos.findByClienteIdOrderByFechaDesc(id);
    }

    public Long crear(String usuario, String nombre, String documento, String telefono, BigDecimal cupo) {
        String limpio = texto(nombre, 120);
        if (limpio == null) {
            throw new ConflictoException("Escribe el nombre del cliente");
        }
        String doc = texto(documento, 30);
        if (doc != null && clientes.existsByDocumentoIgnoreCase(doc)) {
            throw new ConflictoException("Ya hay un cliente con ese documento");
        }
        Cliente cliente = clientes.save(new Cliente(limpio, doc, texto(telefono, 30), valor(cupo)));
        auditoria.anotar(usuario, Accion.CLIENTE, limpio + ": creado con cupo de "
                + AuditoriaService.pesos(cliente.getCupo()));
        return cliente.getId();
    }

    public void editar(String usuario, Long id, String telefono, BigDecimal cupo) {
        Cliente cliente = bloquear(id);
        BigDecimal nuevo = valor(cupo);
        if (nuevo.compareTo(cliente.getCupo()) != 0) {
            auditoria.anotar(usuario, Accion.CLIENTE, cliente.getNombre() + ": cupo de "
                    + AuditoriaService.pesos(cliente.getCupo()) + " a " + AuditoriaService.pesos(nuevo));
        }
        cliente.editar(texto(telefono, 30), nuevo);
    }

    public void alternar(Long id) {
        bloquear(id).alternar();
    }

    /** Comprueba que la venta fiada quepa en el cupo y deja al cliente bloqueado hasta guardarla. */
    public Cliente fiar(Long id, BigDecimal total) {
        if (id == null) {
            throw new ConflictoException("Elige a qué cliente se le fía");
        }
        Cliente cliente = bloquear(id);
        if (!cliente.isActivo()) {
            throw new ConflictoException("El cliente " + cliente.getNombre() + " está desactivado");
        }
        BigDecimal disponible = new Cuenta(cliente, saldo(id)).disponible();
        if (total.compareTo(disponible) > 0) {
            throw new ConflictoException("Supera el cupo de " + cliente.getNombre() + ": puede llevar fiado hasta "
                    + AuditoriaService.pesos(disponible));
        }
        return cliente;
    }

    /** Devuelve falso si el abono fue en efectivo y no había turno abierto donde anotarlo. */
    public boolean abonar(String usuario, Long id, BigDecimal monto, MetodoPago metodo) {
        if (metodo != MetodoPago.EFECTIVO && metodo != MetodoPago.TARJETA && metodo != MetodoPago.TRANSFERENCIA) {
            throw new ConflictoException("Elige cómo paga el abono");
        }
        Cliente cliente = bloquear(id);
        BigDecimal valor = valor(monto);
        if (valor.signum() == 0) {
            throw new ConflictoException("El abono debe ser mayor que cero");
        }
        if (valor.compareTo(saldo(id)) > 0) {
            throw new ConflictoException("El abono es mayor que la deuda");
        }
        abonos.save(new Abono(id, usuario, valor, metodo));
        auditoria.anotar(usuario, Accion.ABONO, cliente.getNombre() + " abonó " + AuditoriaService.pesos(valor)
                + " en " + metodo.name().toLowerCase());
        if (metodo != MetodoPago.EFECTIVO) {
            return true;
        }
        String motivo = "Abono de " + cliente.getNombre();
        return turnos.entrarPorAbono(usuario, valor, motivo.substring(0, Math.min(motivo.length(), 120)));
    }

    private BigDecimal saldo(Long id) {
        return ventas.fiadoA(id).subtract(abonos.totalDe(id));
    }

    private Cliente bloquear(Long id) {
        return clientes.bloquear(id).orElseThrow(() -> new NoEncontradoException("No existe el cliente " + id));
    }

    private static String texto(String valor, int maximo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.strip();
        if (limpio.length() > maximo) {
            throw new ConflictoException("Hay un dato demasiado largo");
        }
        return limpio;
    }

    private static BigDecimal valor(BigDecimal monto) {
        if (monto == null || monto.signum() < 0 || monto.compareTo(MAXIMO) > 0) {
            throw new ConflictoException("Escribe un valor válido");
        }
        return monto.setScale(2, RoundingMode.HALF_UP);
    }
}
