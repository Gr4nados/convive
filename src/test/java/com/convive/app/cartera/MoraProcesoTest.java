package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.comun.Parametro;
import com.convive.app.comun.ParametroRepository;

@ExtendWith(MockitoExtension.class)
class MoraProcesoTest {

    @Mock CuotaRepository cuotas;
    @Mock InteresMoraRepository intereses;
    @Mock ParametroRepository parametros;

    // 2026-11-25 10:00 en Bogota
    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    MoraProceso mora;

    @BeforeEach
    void preparar() {
        mora = new MoraProceso(cuotas, intereses, parametros, reloj);
        lenient().when(parametros.findById(Parametro.TASA_MORA_MENSUAL)).thenReturn(Optional.empty());
        lenient().when(intereses.existsByCuotaIdAndCausadoEn(anyLong(), any())).thenReturn(false);
    }

    private Cuota cuota(long id, String vence, String saldo) {
        Cuota c = new Cuota();
        c.setId(id);
        c.setVence(LocalDate.parse(vence));
        c.setSaldo(new BigDecimal(saldo));
        return c;
    }

    // Regla de negocio 27: saldo x tasa / 100 / 30
    @Test
    void elInteresDiarioEsSaldoPorTasaEntreCienEntreTreinta() {
        assertThat(mora.interesDelDia(new BigDecimal("300000.00"), new BigDecimal("2.00")))
                .isEqualByComparingTo("200.00");
        assertThat(mora.interesDelDia(new BigDecimal("100000.00"), new BigDecimal("2.00")))
                .isEqualByComparingTo("66.67");
    }

    @Test
    void sinParametroUsaLaTasaInicial() {
        assertThat(mora.tasaActual()).isEqualByComparingTo("2.00");
    }

    @Test
    void usaLaTasaConfigurada() {
        when(parametros.findById(Parametro.TASA_MORA_MENSUAL))
                .thenReturn(Optional.of(new Parametro(Parametro.TASA_MORA_MENSUAL, "3.50")));
        assertThat(mora.tasaActual()).isEqualByComparingTo("3.50");
    }

    // RF-26: un interes por cada dia vencido, desde el dia siguiente al vencimiento hasta hoy
    @Test
    void causaUnInteresPorDiaVencido() {
        when(cuotas.pendientes()).thenReturn(List.of(cuota(1, "2026-11-22", "300000.00")));
        assertThat(mora.causarHastaHoy()).isEqualTo(3); // 23, 24 y 25
        verify(intereses, org.mockito.Mockito.times(3)).save(any(InteresMora.class));
    }

    @Test
    void unaCuotaQueAunNoVenceNoGeneraInteres() {
        when(cuotas.pendientes()).thenReturn(List.of(cuota(1, "2026-11-25", "300000.00")));
        assertThat(mora.causarHastaHoy()).isZero();
        verify(intereses, never()).save(any());
    }

    // RF-27 y RNF-17: repetir el calculo no duplica
    @Test
    void noRepiteDiasYaCausados() {
        when(cuotas.pendientes()).thenReturn(List.of(cuota(1, "2026-11-22", "300000.00")));
        when(intereses.existsByCuotaIdAndCausadoEn(1L, LocalDate.parse("2026-11-23"))).thenReturn(true);
        when(intereses.existsByCuotaIdAndCausadoEn(1L, LocalDate.parse("2026-11-24"))).thenReturn(true);
        assertThat(mora.causarHastaHoy()).isEqualTo(1);
    }

    // Regla de negocio 28: no hay interes sobre interes; solo cuenta el saldo de la cuota
    @Test
    void elInteresSeCalculaSobreElSaldoDeLaCuota() {
        when(cuotas.pendientes()).thenReturn(List.of(cuota(1, "2026-11-24", "300000.00")));
        mora.causarHastaHoy();
        org.mockito.ArgumentCaptor<InteresMora> captura = org.mockito.ArgumentCaptor.forClass(InteresMora.class);
        verify(intereses).save(captura.capture());
        assertThat(captura.getValue().getValor()).isEqualByComparingTo("200.00");
        assertThat(captura.getValue().getSaldo()).isEqualByComparingTo("200.00");
        assertThat(captura.getValue().getCausadoEn()).isEqualTo(LocalDate.parse("2026-11-25"));
    }
}
