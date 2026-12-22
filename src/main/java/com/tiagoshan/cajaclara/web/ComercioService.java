package com.tiagoshan.cajaclara.web;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Datos del comercio: los guardados en Configuración o, si aún no hay, los de las propiedades. */
@Service
@EnableConfigurationProperties(Negocio.class)
public class ComercioService {

    private final JdbcTemplate jdbc;
    private final Negocio porDefecto;

    public ComercioService(JdbcTemplate jdbc, Negocio porDefecto) {
        this.jdbc = jdbc;
        this.porDefecto = porDefecto;
    }

    public Negocio actual() {
        return jdbc.query("select nombre, nit, direccion, telefono from comercio",
                        (rs, n) -> new Negocio(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)))
                .stream().findFirst().orElse(porDefecto);
    }

    public void guardar(Negocio datos) {
        jdbc.update("insert into comercio (id, nombre, nit, direccion, telefono) values (1, ?, ?, ?, ?) "
                        + "on conflict (id) do update set nombre = excluded.nombre, nit = excluded.nit, "
                        + "direccion = excluded.direccion, telefono = excluded.telefono",
                campo("El nombre", datos.nombre(), 80), campo("El NIT", datos.nit(), 30),
                campo("La dirección", datos.direccion(), 120), campo("El teléfono", datos.telefono(), 40));
    }

    private static String campo(String etiqueta, String valor, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty() || limpio.length() > maximo) {
            throw new ConflictoException(etiqueta + " es obligatorio y admite hasta " + maximo + " caracteres");
        }
        return limpio;
    }
}
