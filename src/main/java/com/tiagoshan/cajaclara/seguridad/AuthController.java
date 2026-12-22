package com.tiagoshan.cajaclara.seguridad;

import com.tiagoshan.cajaclara.usuarios.Rol;
import com.tiagoshan.cajaclara.usuarios.UsuarioRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Duration VIGENCIA = Duration.ofHours(8);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder passwords, JwtEncoder jwt) {
        this.usuarios = usuarios;
        this.passwords = passwords;
        this.jwt = jwt;
    }

    public record Credenciales(@NotBlank @Size(max = 50) String usuario, @NotBlank @Size(max = 72) String password) {
    }

    public record Token(String token, Rol rol, long expiraEnSegundos) {
    }

    @PostMapping("/login")
    @SecurityRequirements
    public Token login(@Valid @RequestBody Credenciales datos) {
        // El mismo mensaje si falla el usuario o la contraseña, para no revelar qué usuarios existen.
        var usuario = usuarios.findByNombre(datos.usuario())
                .filter(u -> passwords.matches(datos.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Usuario o contraseña incorrectos"));

        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getNombre())
                .claim("rol", usuario.getRol().name())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(VIGENCIA))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Token(token, usuario.getRol(), VIGENCIA.toSeconds());
    }
}
