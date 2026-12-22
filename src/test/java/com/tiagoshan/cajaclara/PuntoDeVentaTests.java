package com.tiagoshan.cajaclara;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.tiagoshan.cajaclara.pos.Ajustes;
import com.tiagoshan.cajaclara.pos.Impresoras;
import com.tiagoshan.cajaclara.pos.PuntoDeVentaService;
import com.tiagoshan.cajaclara.pos.TicketEscPos;
import java.nio.charset.Charset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@Import(PostgresDePrueba.class)
class PuntoDeVentaTests {

    @MockitoBean
    Impresoras impresoras;

    @Autowired
    PuntoDeVentaService pos;

    @Autowired
    com.tiagoshan.cajaclara.web.ComercioService comercio;

    @Test
    void losDatosDelComercioSeGuardan() {
        comercio.guardar(new com.tiagoshan.cajaclara.web.Negocio(" Tienda Uno ", "1-1", "Calle 1", "111"));

        assertThat(comercio.actual().nombre()).isEqualTo("Tienda Uno");
    }

    @Test
    void soloEligeSolaUnaImpresoraDeRecibos() {
        String laser = "HPF80DACEC0BD1(HP Laser MFP 131)";
        when(impresoras.nombres()).thenReturn(List.of(laser, "Microsoft Print to PDF"));
        assertThat(pos.estado().enUso()).isNull();

        when(impresoras.nombres()).thenReturn(List.of(laser, "POS-80 Printer"));
        assertThat(pos.estado().enUso()).isEqualTo("POS-80 Printer");

        pos.guardar(new Ajustes(laser, 32, false, false));
        assertThat(pos.estado().enUso()).isEqualTo(laser);
        pos.guardar(new Ajustes(null, 48, true, true));
    }

    @Test
    void unNombreNoPuedeColarOrdenesALaImpresora() {
        String texto = new String(new TicketEscPos(32).linea("a\u001Bp\u0000b").bytes(), Charset.forName("IBM850"));

        assertThat(texto).contains("a p b").doesNotContain("\u001Bp");
    }
}
