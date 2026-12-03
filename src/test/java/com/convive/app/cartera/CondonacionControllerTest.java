package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;

@ExtendWith(MockitoExtension.class)
class CondonacionControllerTest {

    @Mock CondonacionRepository condonaciones;
    @Mock InteresMoraRepository intereses;
    @Mock UnidadRepository unidades;
    @Mock RegistroAuditoriaRepository auditoria;

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    CondonacionController controlador;
    Unidad unidad;

    @BeforeEach
    void preparar() {
        controlador = new CondonacionController(condonaciones, intereses, unidades, auditoria, new Formato(reloj), reloj);
        unidad = new Unidad();
        unidad.setId(1L);
        unidad.setTorre("1");
        unidad.setNumero("101");
    }

    private InteresMora interes(String saldo) {
        InteresMora i = new InteresMora();
        i.setValor(new BigDecimal(saldo));
        i.setSaldo(new BigDecimal(saldo));
        return i;
    }

    // RF-29 y regla de negocio 31
    @Test
    void condonaPonenEnCeroTodosLosInteresesDeLaUnidad() {
        InteresMora a = interes("200.00");
        InteresMora b = interes("150.50");
        when(unidades.findById(1L)).thenReturn(Optional.of(unidad));
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of(a, b));

        BigDecimal total = controlador.condonarIntereses(1L, "Acuerdo del Consejo en acta 12", "consejo@convive.test");

        assertThat(total).isEqualByComparingTo("350.50");
        assertThat(a.getSaldo()).isEqualByComparingTo("0");
        assertThat(b.getSaldo()).isEqualByComparingTo("0");
        verify(condonaciones).save(any(Condonacion.class));
        verify(auditoria).save(any(RegistroAuditoria.class));
    }

    @Test
    void noSePuedeCondonarUnaUnidadSinIntereses() {
        when(unidades.findById(1L)).thenReturn(Optional.of(unidad));
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> controlador.condonarIntereses(1L, "Acuerdo del Consejo en acta 12", "c@x.co"))
                .isInstanceOf(ReglaNegocioException.class);
        verify(condonaciones, never()).save(any());
    }
}
