package com.convive.app.acceso;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;

import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * D-05: cuando la cuenta esta bloqueada por intentos fallidos (o se bloquea con este mismo intento), el login
 * muestra un aviso propio de bloqueo en lugar de "correo o contrasena incorrectos".
 */
@Component
public class ManejadorFalloLogin implements AuthenticationFailureHandler {

    private final UsuarioRepository usuarios;
    private final Clock clock;
    private final RedirectStrategy redireccion = new DefaultRedirectStrategy();

    public ManejadorFalloLogin(UsuarioRepository usuarios, Clock clock) {
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public void onAuthenticationFailure(HttpServletRequest peticion, HttpServletResponse respuesta,
            AuthenticationException excepcion) throws IOException {
        String destino = estaBloqueada(peticion.getParameter("username"), excepcion) ? "/login?bloqueado"
                : "/login?error";
        redireccion.sendRedirect(peticion, respuesta, destino);
    }

    boolean estaBloqueada(String correo, AuthenticationException excepcion) {
        if (excepcion instanceof LockedException) {
            return true;
        }
        if (correo == null || correo.isBlank()) {
            return false;
        }
        return usuarios.findByCorreoIgnoreCase(correo.trim())
                .map(u -> u.estaBloqueado(Instant.now(clock))).orElse(false);
    }
}
