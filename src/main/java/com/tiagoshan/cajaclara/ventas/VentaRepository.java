package com.tiagoshan.cajaclara.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.fecha >= :desde")
    BigDecimal totalDesde(@Param("desde") Instant desde);
}
