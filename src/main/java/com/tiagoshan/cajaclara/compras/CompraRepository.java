package com.tiagoshan.cajaclara.compras;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    List<Compra> findTop100ByOrderByIdDesc();

    boolean existsByProveedorIdAndNumeroFacturaIgnoreCase(Long proveedorId, String numeroFactura);
}
