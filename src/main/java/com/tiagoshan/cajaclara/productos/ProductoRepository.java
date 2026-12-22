package com.tiagoshan.cajaclara.productos;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    @Query("""
            select p from Producto p
            where p.activo = true
              and (lower(p.nombre) like lower(concat('%', :q, '%'))
                   or lower(p.codigo) like lower(concat('%', :q, '%')))
            """)
    Page<Producto> buscarActivos(@Param("q") String q, Pageable pageable);

    /**
     * Bloquea los productos (SELECT ... FOR UPDATE) hasta que termine la transacción.
     * Se ordena por id para que dos ventas simultáneas no se bloqueen mutuamente.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids order by p.id")
    List<Producto> bloquearParaVenta(@Param("ids") Collection<Long> ids);
}
