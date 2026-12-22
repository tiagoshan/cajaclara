package com.tiagoshan.cajaclara.productos;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    List<Movimiento> findTop50ByProductoIdOrderByIdDesc(Long productoId);
}
