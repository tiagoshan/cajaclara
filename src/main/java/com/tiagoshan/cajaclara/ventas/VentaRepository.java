package com.tiagoshan.cajaclara.ventas;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("select coalesce(sum(v.total - v.devuelto), 0) from Venta v where v.fecha >= :desde and v.anuladaEn is null")
    BigDecimal totalDesde(@Param("desde") Instant desde);

    /** Ventas de un periodo, de la más reciente a la más antigua. */
    List<Venta> findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(Instant desde, Instant hasta);

    /** Lo que se le ha fiado a un cliente, sin contar anuladas ni devoluciones. */
    @Query("select coalesce(sum(v.total - v.devuelto), 0) from Venta v where v.clienteId = :cliente"
            + " and v.anuladaEn is null")
    BigDecimal fiadoA(@Param("cliente") Long cliente);

    List<Venta> findByClienteIdOrderByFechaDesc(Long clienteId);

    /** Para el arqueo de un turno. */
    @Query("select v from Venta v where v.cajero.id = :cajero and v.fecha >= :desde")
    List<Venta> delCajeroDesde(@Param("cajero") Long cajero, @Param("desde") Instant desde);

    /** Bloquea la venta para que no se anule dos veces a la vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> bloquear(@Param("id") Long id);
}
