package com.convive.app.acceso;

import java.time.Clock;
import java.time.Instant;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** D-05: cuenta los intentos fallidos de ingreso, bloquea la cuenta y reinicia el conteo al ingresar. */
@Component
public class ControlIntentos {

    private final UsuarioRepository usuarios;
    private final Clock clock;

    public ControlIntentos(UsuarioRepository usuarios, Clock clock) {
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void alFallar(AuthenticationFailureBadCredentialsEvent evento) {
        registrarFallo(evento.getAuthentication().getName());
    }

    @EventListener
    @Transactional
    public void alIngresar(AuthenticationSuccessEvent evento) {
        registrarIngreso(evento.getAuthentication().getName());
    }

    /** Suma un intento fallido y bloquea la cuenta al llegar al maximo. */
    void registrarFallo(String correo) {
        usuarios.findByCorreoIgnoreCase(correo.trim()).ifPresent(usuario -> {
            int intentos = usuario.getIntentosFallidos() + 1;
            if (intentos >= PoliticaAcceso.MAX_INTENTOS) {
                usuario.setBloqueadoHasta(Instant.now(clock).plus(PoliticaAcceso.DURACION_BLOQUEO));
                usuario.setIntentosFallidos(0);
            } else {
                usuario.setIntentosFallidos(intentos);
            }
            usuarios.save(usuario);
        });
    }

    /** Un ingreso correcto reinicia el conteo. */
    void registrarIngreso(String correo) {
        usuarios.findByCorreoIgnoreCase(correo.trim()).ifPresent(usuario -> {
            if (usuario.getIntentosFallidos() != 0 || usuario.getBloqueadoHasta() != null) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(null);
                usuarios.save(usuario);
            }
        });
    }
}
