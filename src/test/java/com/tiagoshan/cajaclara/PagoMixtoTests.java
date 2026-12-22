package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import com.tiagoshan.cajaclara.productos.Producto;
import com.tiagoshan.cajaclara.productos.ProductoRepository;
import com.tiagoshan.cajaclara.turnos.TurnoService;
import com.tiagoshan.cajaclara.ventas.MetodoPago;
import com.tiagoshan.cajaclara.ventas.VentaPeticion;
import com.tiagoshan.cajaclara.ventas.VentaService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// base propia: deja ventas y turnos que estorbarían a las demás pruebas
@SpringBootTest(properties = {"app.usuarios.admin-password=clave-de-prueba", "app.prueba=mixto"})
@Import(PostgresDePrueba.class)
class PagoMixtoTests {

    @Autowired VentaService ventas;
    @Autowired TurnoService turnos;
    @Autowired ProductoRepository productos;

    private Producto producto() {
        return productos.save(new Producto("MIX-" + System.nanoTime(), "Taladro",
                new BigDecimal("10000"), 20));
    }

    private VentaPeticion mixta(Producto p, String recibido, String tarjeta, String transferencia) {
        return new VentaPeticion(List.of(new VentaPeticion.Linea(p.getId(), 3)), MetodoPago.MIXTO, 0,
                recibido == null ? null : new BigDecimal(recibido), null, null, null,
                new BigDecimal(tarjeta), new BigDecimal(transferencia));
    }

    @Test
    void reparteElTotalYElCierreSumaCadaParte() {
        turnos.abrir("admin", BigDecimal.ZERO);
        var venta = ventas.registrar("admin", mixta(producto(), "20000", "12000", "3000"));

        assertThat(venta.pagos().get(MetodoPago.EFECTIVO)).isEqualByComparingTo("15000");
        assertThat(venta.cambio()).isEqualByComparingTo("5000");
        var arqueo = turnos.abiertoDe("admin").orElseThrow().arqueo();
        assertThat(arqueo.ventasEfectivo()).isEqualByComparingTo("15000");
        assertThat(arqueo.ventasTarjeta()).isEqualByComparingTo("12000");
        assertThat(arqueo.ventasTransferencia()).isEqualByComparingTo("3000");

        var linea = venta.lineas().get(0).detalleId();
        ventas.devolver(venta.id(), Map.of(linea, 1), true, MetodoPago.EFECTIVO, "admin", "No sirvió");
        var netos = ventas.obtener(venta.id()).pagosNetos();
        assertThat(netos.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("20000");
    }

    @Test
    void rechazaRepartosQueNoCuadran() {
        Producto p = producto();
        assertThatThrownBy(() -> ventas.registrar("admin", mixta(p, null, "25000", "10000")))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("más que el total");
        assertThatThrownBy(() -> ventas.registrar("admin", mixta(p, null, "30000", "0")))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("dos métodos");
        assertThatThrownBy(() -> ventas.registrar("admin", mixta(p, "1000", "10000", "0")))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("parte en efectivo");
    }
}
