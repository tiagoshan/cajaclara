package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.compras.CompraService;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// base propia: las compras impiden borrar productos en otras pruebas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.prueba=compras"})
@Import(PostgresDePrueba.class)
class CompraTests {

    @Autowired CompraService compras;
    @Autowired ProductoRepository productos;

    private Producto producto(int stock, String costo) {
        Producto p = new Producto("COM-" + System.nanoTime(), "Lija", new BigDecimal("3000"), stock);
        p.costear(costo == null ? null : new BigDecimal(costo));
        return productos.save(p);
    }

    private Long proveedor() {
        return compras.crearProveedor("Proveedor " + System.nanoTime(), null, null).getId();
    }

    private static CompraService.Linea linea(Producto p, int cantidad, String costo) {
        return new CompraService.Linea(p.getId(), cantidad, new BigDecimal(costo));
    }

    @Test
    void sumaStockYPromediaElCosto() {
        Producto conCosto = producto(10, "1000");
        Producto sinCosto = producto(5, null);

        Long id = compras.registrar("admin", proveedor(), "F-1",
                List.of(linea(conCosto, 30, "2000"), linea(sinCosto, 2, "500")));

        var primero = productos.findById(conCosto.getId()).orElseThrow();
        assertThat(primero.getStock()).isEqualTo(40);
        assertThat(primero.getCosto()).isEqualByComparingTo("1750"); // (10·1000 + 30·2000) / 40
        assertThat(productos.findById(sinCosto.getId()).orElseThrow().getCosto()).isEqualByComparingTo("500");
        assertThat(compras.obtener(id).total()).isEqualByComparingTo("61000");
    }

    @Test
    void noRepiteFacturaNiDejaCambiosAMedias() {
        Long proveedor = proveedor();
        Producto p = producto(1, "100");
        compras.registrar("admin", proveedor, "A-7", List.of(linea(p, 1, "100")));

        assertThatThrownBy(() -> compras.registrar("admin", proveedor, "a-7", List.of(linea(p, 1, "100"))))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("ya está registrada");
        assertThatThrownBy(() -> compras.registrar("admin", proveedor, "A-8",
                List.of(linea(p, 5, "100"), linea(p, 0, "100"))))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("cantidad");

        assertThat(productos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(2);
    }
}
