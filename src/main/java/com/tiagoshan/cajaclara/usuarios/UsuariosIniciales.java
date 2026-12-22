package com.tiagoshan.cajaclara.usuarios;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea los primeros usuarios a partir de la configuración. Si no se define una contraseña,
 * no se crea el usuario: no hay claves por defecto.
 */
@Component
public class UsuariosIniciales implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String passwordAdmin;
    private final String passwordCajero;

    public UsuariosIniciales(UsuarioRepository usuarios, PasswordEncoder encoder,
            @Value("${app.usuarios.admin-password:}") String passwordAdmin,
            @Value("${app.usuarios.cajero-password:}") String passwordCajero) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.passwordAdmin = passwordAdmin;
        this.passwordCajero = passwordCajero;
    }

    @Override
    public void run(ApplicationArguments args) {
        crear("admin", passwordAdmin, Rol.ADMIN);
        crear("cajero", passwordCajero, Rol.CAJERO);
    }

    private void crear(String nombre, String password, Rol rol) {
        if (!password.isBlank() && usuarios.findByNombre(nombre).isEmpty()) {
            usuarios.save(new Usuario(nombre, encoder.encode(password), rol));
        }
    }
}
