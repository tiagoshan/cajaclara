package com.tiagoshan.cajaclara.usuarios;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Permite que el formulario de login use los mismos usuarios que la API. */
@Service
public class DetallesDeUsuario implements UserDetailsService {

    private final UsuarioRepository usuarios;

    public DetallesDeUsuario(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String nombre) {
        return usuarios.findByNombre(nombre)
                .map(u -> User.withUsername(u.getNombre()).password(u.getPasswordHash())
                        .roles(u.getRol().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException(nombre));
    }
}
