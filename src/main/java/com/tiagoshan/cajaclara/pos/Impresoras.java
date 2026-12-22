package com.tiagoshan.cajaclara.pos;

import java.util.List;

/** Acceso a las impresoras del equipo donde corre la aplicación. */
public interface Impresoras {

    /** Nombres de las impresoras instaladas en el sistema operativo en este momento. */
    List<String> nombres();

    /** Envía bytes tal cual a la impresora, sin pasar por su controlador de páginas. */
    void enviar(String nombre, byte[] datos);
}
