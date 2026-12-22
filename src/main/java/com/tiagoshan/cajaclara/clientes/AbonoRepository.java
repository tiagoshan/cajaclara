package com.tiagoshan.cajaclara.clientes;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AbonoRepository extends JpaRepository<Abono, Long> {

    List<Abono> findByClienteIdOrderByFechaDesc(Long clienteId);

    @Query("select coalesce(sum(a.monto), 0) from Abono a where a.clienteId = :cliente")
    BigDecimal totalDe(@Param("cliente") Long cliente);
}
