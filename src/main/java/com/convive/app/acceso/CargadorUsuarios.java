package com.convive.app.acceso;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** RF-01: busca al usuario por su correo para que Spring Security valide la contrasena. */
@Component
public class CargadorUsuarios implements UserDetailsService {

    private final UsuarioRepository usuarios;
    private final Clock clock;

    public CargadorUsuarios(UsuarioRepository usuarios, Clock clock) {
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        Instant ahora = Instant.now(clock);
        boolean bloqueado = usuario.getBloqueadoHasta() != null && ahora.isBefore(usuario.getBloqueadoHasta());
        return new UsuarioDetalle(usuario, bloqueado);
    }
}
