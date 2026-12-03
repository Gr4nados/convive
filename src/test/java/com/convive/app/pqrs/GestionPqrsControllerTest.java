package com.convive.app.pqrs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.acceso.Usuario;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Notificador;
import com.convive.app.comun.ReglaNegocioException;

@ExtendWith(MockitoExtension.class)
class GestionPqrsControllerTest {

    @Mock PqrsRepository pqrs;
    @Mock Notificador notificador;
    @Mock RegistroAuditoriaRepository auditoria;

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    GestionPqrsController controlador;
    Pqrs solicitud;

    @BeforeEach
    void preparar() {
        controlador = new GestionPqrsController(pqrs, notificador, auditoria, reloj);
        Usuario autor = new Usuario();
        autor.setCorreo("res@x.co");
        solicitud = new Pqrs();
        solicitud.setId(1L);
        solicitud.setNumero(4L);
        solicitud.setAsunto("Ruido");
        solicitud.setUsuario(autor);
        solicitud.setEstado(EstadoPqrs.RADICADA);
        org.mockito.Mockito.lenient().when(pqrs.findById(1L)).thenReturn(Optional.of(solicitud));
    }

    @Test
    void elNumeroTieneCerosALaIzquierda() {
        assertThat(solicitud.getNumeroTexto()).isEqualTo("PQRS-000004");
    }

    // RF-38
    @Test
    void responderLaDejaResueltaYAvisaAlSolicitante() {
        controlador.responderSolicitud(1L, "Hablamos con el vecino", "admin@convive.test");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoPqrs.RESUELTA);
        assertThat(solicitud.getRespondidaPor()).isEqualTo("admin@convive.test");
        verify(notificador).enviar(java.util.List.of("res@x.co"), "Respuesta a tu solicitud PQRS-000004",
                "Hola, la administración respondió tu solicitud \"Ruido\":\n\nHablamos con el vecino\n\nConvive");
    }

    // Regla de negocio 37: una sola respuesta
    @Test
    void noSeRespondeDosVeces() {
        solicitud.setEstado(EstadoPqrs.RESUELTA);
        assertThatThrownBy(() -> controlador.responderSolicitud(1L, "Otra respuesta", "a@x.co"))
                .isInstanceOf(ReglaNegocioException.class);
        verify(notificador, never()).enviar(anyCollection(), anyString(), anyString());
    }

    @Test
    void laRespuestaNoPuedeEstarVacia() {
        assertThatThrownBy(() -> controlador.responderSolicitud(1L, "  ", "a@x.co"))
                .isInstanceOf(ReglaNegocioException.class);
    }
}
