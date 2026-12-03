package com.convive.app.acceso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** D-05: bloqueo por intentos fallidos. */
@ExtendWith(MockitoExtension.class)
class ControlIntentosTest {

    private static final Instant AHORA = Instant.parse("2026-11-19T15:00:00Z");

    @Mock
    UsuarioRepository usuarios;

    Clock clock = Clock.fixed(AHORA, ZoneId.of("America/Bogota"));

    @Test
    void cincoFallosBloqueanLaCuentaQuinceMinutos() {
        ControlIntentos control = new ControlIntentos(usuarios, clock);
        Usuario usuario = new Usuario();
        usuario.setCorreo("ana@convive.test");
        when(usuarios.findByCorreoIgnoreCase("ana@convive.test")).thenReturn(Optional.of(usuario));

        for (int i = 0; i < 4; i++) {
            control.registrarFallo("ana@convive.test");
        }
        assertThat(usuario.getBloqueadoHasta()).isNull();
        assertThat(usuario.getIntentosFallidos()).isEqualTo(4);

        control.registrarFallo("ana@convive.test");
        assertThat(usuario.getBloqueadoHasta()).isEqualTo(AHORA.plus(PoliticaAcceso.DURACION_BLOQUEO));
        assertThat(usuario.getIntentosFallidos()).isZero();
    }

    @Test
    void unIngresoCorrectoReiniciaElConteo() {
        ControlIntentos control = new ControlIntentos(usuarios, clock);
        Usuario usuario = new Usuario();
        usuario.setCorreo("ana@convive.test");
        usuario.setIntentosFallidos(3);
        when(usuarios.findByCorreoIgnoreCase("ana@convive.test")).thenReturn(Optional.of(usuario));

        control.registrarIngreso("ana@convive.test");

        assertThat(usuario.getIntentosFallidos()).isZero();
        assertThat(usuario.getBloqueadoHasta()).isNull();
    }
}
