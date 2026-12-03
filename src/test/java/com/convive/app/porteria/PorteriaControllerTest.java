package com.convive.app.porteria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;

@ExtendWith(MockitoExtension.class)
class PorteriaControllerTest {

    @Mock PaseRepository pases;
    @Mock RegistroAuditoriaRepository auditoria;

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    PorteriaController controlador;

    @BeforeEach
    void preparar() {
        controlador = new PorteriaController(pases, auditoria, new Formato(reloj), reloj);
    }

    private PaseVisitante pase(String fecha) {
        Unidad unidad = new Unidad();
        unidad.setTorre("1");
        unidad.setNumero("101");
        PaseVisitante p = new PaseVisitante();
        p.setCodigo("abc-123");
        p.setUnidad(unidad);
        p.setVisitante("Ana Pérez");
        p.setFechaVisita(LocalDate.parse(fecha));
        when(pases.findByCodigo("abc-123")).thenReturn(Optional.of(p));
        return p;
    }

    // RF-33
    @Test
    void unPaseDeHoyRegistraElIngreso() {
        PaseVisitante p = pase("2026-11-25");
        controlador.registrarIngreso(" abc-123 ", "vigilante@convive.test");
        assertThat(p.getIngresoEn()).isEqualTo(Instant.parse("2026-11-25T15:00:00Z"));
        verify(pases).save(p);
    }

    // Regla de negocio 32: un solo uso
    @Test
    void unPaseUsadoSeRechaza() {
        PaseVisitante p = pase("2026-11-25");
        p.setIngresoEn(Instant.parse("2026-11-25T14:00:00Z"));
        assertThatThrownBy(() -> controlador.registrarIngreso("abc-123", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("ya fue usado");
    }

    // Regla de negocio 33: solo en su fecha
    @Test
    void unPaseDeOtroDiaSeRechaza() {
        pase("2026-11-24");
        assertThatThrownBy(() -> controlador.registrarIngreso("abc-123", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("vencido");
    }

    @Test
    void unPaseFuturoSeRechaza() {
        pase("2026-11-26");
        assertThatThrownBy(() -> controlador.registrarIngreso("abc-123", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("todavía no es válido");
    }

    @Test
    void unCodigoDesconocidoSeRechaza() {
        when(pases.findByCodigo("nada")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controlador.registrarIngreso("nada", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("no reconocido");
    }

    @Test
    void elQrSeGeneraComoPng() {
        byte[] png = QrGenerador.png("abc-123", 120);
        assertThat(png).startsWith((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
    }
}
