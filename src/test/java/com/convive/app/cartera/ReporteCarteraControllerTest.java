package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ReporteCarteraControllerTest {

    private Cuota vence(String fecha) {
        Cuota c = new Cuota();
        c.setVence(LocalDate.parse(fecha));
        return c;
    }

    // Regla de negocio 38 y D-25
    @Test
    void laAntiguedadSeCuentaEnDiasDesdeElVencimiento() {
        LocalDate hoy = LocalDate.parse("2026-11-25");
        assertThat(ReporteCarteraController.antiguedad(vence("2026-11-05"), hoy)).isEqualTo(20);
        assertThat(ReporteCarteraController.antiguedad(vence("2026-09-25"), hoy)).isEqualTo(61);
    }

    @Test
    void unaCuotaQueNoHaVencidoCuentaCeroDias() {
        assertThat(ReporteCarteraController.antiguedad(vence("2026-12-05"), LocalDate.parse("2026-11-25"))).isZero();
    }

    @Test
    void lasFilasSeReparteEnLosTresTramos() {
        ReporteCarteraController.FilaCartera fila = new ReporteCarteraController.FilaCartera(null);
        fila.sumar(0, new java.math.BigDecimal("10"));
        fila.sumar(30, new java.math.BigDecimal("20"));
        fila.sumar(31, new java.math.BigDecimal("30"));
        fila.sumar(60, new java.math.BigDecimal("40"));
        fila.sumar(61, new java.math.BigDecimal("50"));
        assertThat(fila.getHasta30()).isEqualByComparingTo("30");
        assertThat(fila.getDe31a60()).isEqualByComparingTo("70");
        assertThat(fila.getMasDe60()).isEqualByComparingTo("50");
        assertThat(fila.getTotal()).isEqualByComparingTo("150");
    }
}
