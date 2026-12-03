package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import com.convive.app.comun.Formato;

class CuotaControllerTest {

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    CuotaController controlador = new CuotaController(null, null, null, null, null, new Formato(reloj), reloj);

    // RF-13 y D-09: presupuesto x coeficiente / 100, a pesos enteros, mitad hacia arriba
    @Test
    void calculaLaCuotaSegunElCoeficiente() {
        assertThat(controlador.calcularCuota(new BigDecimal("10000000"), new BigDecimal("1.2500")))
                .isEqualByComparingTo("125000");
    }

    @Test
    void redondeaAPesosEnterosMitadHaciaArriba() {
        // 1.000.050 x 1 % = 10.000,50 -> 10.001; 1.000.049 x 1 % = 10.000,49 -> 10.000
        assertThat(controlador.calcularCuota(new BigDecimal("1000050"), new BigDecimal("1.0000")))
                .isEqualByComparingTo("10001");
        assertThat(controlador.calcularCuota(new BigDecimal("1000049"), new BigDecimal("1.0000")))
                .isEqualByComparingTo("10000");
    }

    @Test
    void cuotaPagadaYVencida() {
        Cuota c = new Cuota();
        c.setValor(new BigDecimal("100.00"));
        c.setSaldo(new BigDecimal("100.00"));
        c.setVence(LocalDate.parse("2026-11-10"));
        assertThat(c.estaVencida(LocalDate.parse("2026-11-10"))).isFalse();
        assertThat(c.estaVencida(LocalDate.parse("2026-11-11"))).isTrue();
        c.setSaldo(BigDecimal.ZERO.setScale(2));
        assertThat(c.estaPagada()).isTrue();
        assertThat(c.estaVencida(LocalDate.parse("2026-12-01"))).isFalse();
    }
}
