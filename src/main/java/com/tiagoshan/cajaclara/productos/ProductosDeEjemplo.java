package com.tiagoshan.cajaclara.productos;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Datos inventados para probar la API. Solo con el perfil "demo" y la tabla vacía. */
@Component
@Profile("demo")
class ProductosDeEjemplo implements ApplicationRunner {

    private final ProductoRepository productos;

    ProductosDeEjemplo(ProductoRepository productos) {
        this.productos = productos;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (productos.count() > 0) {
            return;
        }
        productos.saveAll(List.of(
                de("Herramientas", new Producto("MAR-001", "Martillo de uña 16 oz", new BigDecimal("28000"), 15)),
                de("Herramientas", new Producto("DES-002", "Destornillador de estrella", new BigDecimal("9500"), 30)),
                de("Herramientas", new Producto("CIN-003", "Cinta métrica 5 m", new BigDecimal("14000"), 20)),
                de("Pintura", new Producto("BRO-004", "Brocha de 3 pulgadas", new BigDecimal("7500"), 25)),
                de("Seguridad", new Producto("CAN-005", "Candado de 40 mm", new BigDecimal("18500"), 1))));
    }

    private static Producto de(String categoria, Producto producto) {
        producto.categorizar(categoria);
        return producto;
    }
}
