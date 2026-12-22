package com.tiagoshan.cajaclara.pos;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;

/** Arma un ticket en ESC/POS, el lenguaje que entienden la mayoría de impresoras térmicas. */
public class TicketEscPos {

    private static final Charset PAGINA = Charset.forName("IBM850");

    private final ByteArrayOutputStream datos = new ByteArrayOutputStream();
    private final int columnas;

    public TicketEscPos(int columnas) {
        this.columnas = columnas;
        orden(0x1B, '@');     // reiniciar
        orden(0x1B, 't', 2);  // página de códigos PC850, con tildes y eñe
    }

    public TicketEscPos centrado(String texto) {
        orden(0x1B, 'a', 1);
        linea(texto);
        orden(0x1B, 'a', 0);
        return this;
    }

    public TicketEscPos linea(String texto) {
        // sin caracteres de control: un nombre no puede colar órdenes a la impresora
        byte[] bytes = (texto.replaceAll("\\p{Cntrl}", " ") + "\n").getBytes(PAGINA);
        datos.writeBytes(bytes);
        return this;
    }

    /** Texto a la izquierda y valor pegado a la derecha. */
    public TicketEscPos fila(String izquierda, String derecha) {
        int espacios = columnas - izquierda.length() - derecha.length();
        if (espacios >= 1) {
            return linea(izquierda + " ".repeat(espacios) + derecha);
        }
        linea(izquierda);
        return linea(" ".repeat(Math.max(0, columnas - derecha.length())) + derecha);
    }

    public TicketEscPos separador() {
        return linea("-".repeat(columnas));
    }

    public TicketEscPos negrita(boolean activa) {
        orden(0x1B, 'E', activa ? 1 : 0);
        return this;
    }

    public TicketEscPos abrirCajon() {
        orden(0x1B, 'p', 0, 25, 250);
        return this;
    }

    public TicketEscPos cortar() {
        orden(0x1D, 'V', 66, 0);
        return this;
    }

    public byte[] bytes() {
        return datos.toByteArray();
    }

    private void orden(int... bytes) {
        for (int b : bytes) {
            datos.write(b);
        }
    }
}
