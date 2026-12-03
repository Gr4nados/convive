package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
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

import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;

@ExtendWith(MockitoExtension.class)
class PagoControllerTest {

    @Mock PagoRepository pagos;
    @Mock AplicacionPagoRepository aplicaciones;
    @Mock CuotaRepository cuotas;
    @Mock InteresMoraRepository intereses;
    @Mock UnidadRepository unidades;
    @Mock RegistroAuditoriaRepository auditoria;

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    PagoController controlador;
    Unidad unidad;

    @BeforeEach
    void preparar() {
        controlador = new PagoController(pagos, aplicaciones, cuotas, intereses, unidades, auditoria,
                new Formato(reloj), reloj);
        unidad = new Unidad();
        unidad.setId(1L);
        unidad.setTorre("1");
        unidad.setNumero("101");
        lenient().when(unidades.findById(1L)).thenReturn(Optional.of(unidad));
        lenient().when(pagos.siguienteRecibo()).thenReturn(7L);
    }

    private Cuota cuota(String mes, String saldo) {
        Cuota c = new Cuota();
        c.setUnidad(unidad);
        c.setPeriodo(LocalDate.parse(mes + "-01"));
        c.setValor(new BigDecimal("100000.00"));
        c.setSaldo(new BigDecimal(saldo));
        return c;
    }

    private InteresMora interes(Cuota cuota, String saldo) {
        InteresMora i = new InteresMora();
        i.setCuota(cuota);
        i.setValor(new BigDecimal(saldo));
        i.setSaldo(new BigDecimal(saldo));
        return i;
    }

    // RF-15 y regla de negocio 17: primero intereses, luego cuotas de la mas antigua a la mas reciente
    @Test
    void aplicaPrimeroInteresesYLuegoCuotasAntiguas() {
        Cuota octubre = cuota("2026-10", "100000.00");
        Cuota noviembre = cuota("2026-11", "100000.00");
        InteresMora mora = interes(octubre, "5000.00");
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of(mora));
        when(cuotas.pendientesDeUnidad(1L)).thenReturn(List.of(octubre, noviembre));

        Pago pago = controlador.aplicarPago(1L, new BigDecimal("120000.00"), "contador@convive.test");

        assertThat(mora.getSaldo()).isEqualByComparingTo("0");
        assertThat(octubre.getSaldo()).isEqualByComparingTo("0");
        assertThat(noviembre.getSaldo()).isEqualByComparingTo("85000.00");
        assertThat(pago.getReciboNumero()).isEqualTo(7L);
        assertThat(pago.getReciboTexto()).isEqualTo("000007");
    }

    // D-12 y RF-17: un pago mayor que la deuda se rechaza y no cambia nada
    @Test
    void rechazaPagoMayorQueLaDeuda() {
        Cuota octubre = cuota("2026-10", "50000.00");
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of());
        when(cuotas.pendientesDeUnidad(1L)).thenReturn(List.of(octubre));

        assertThatThrownBy(() -> controlador.aplicarPago(1L, new BigDecimal("50000.01"), "c"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("supera");
        assertThat(octubre.getSaldo()).isEqualByComparingTo("50000.00");
    }

    @Test
    void rechazaPagoSiLaUnidadNoDebeNada() {
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of());
        when(cuotas.pendientesDeUnidad(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> controlador.aplicarPago(1L, new BigDecimal("1000"), "c"))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void pagoParcialDejaLaCuotaConSaldo() {
        Cuota octubre = cuota("2026-10", "100000.00");
        when(intereses.pendientesDeUnidad(1L)).thenReturn(List.of());
        when(cuotas.pendientesDeUnidad(1L)).thenReturn(List.of(octubre));

        controlador.aplicarPago(1L, new BigDecimal("30000.00"), "c");

        assertThat(octubre.getSaldo()).isEqualByComparingTo("70000.00");
        assertThat(octubre.estaPagada()).isFalse();
    }
}
