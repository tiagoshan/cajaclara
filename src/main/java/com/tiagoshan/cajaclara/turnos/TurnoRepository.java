package com.tiagoshan.cajaclara.turnos;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    Optional<Turno> findByCajeroNombreAndCerradoEnIsNull(String nombre);

    /** Bloquea el turno para que no se cierre dos veces a la vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Turno t where t.id = :id")
    Optional<Turno> bloquear(@Param("id") Long id);

    List<Turno> findTop30ByOrderByAbiertoEnDesc();

    List<Turno> findTop30ByCajeroNombreOrderByAbiertoEnDesc(String nombre);
}
