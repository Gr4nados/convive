package com.convive.app.convivencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.acceso.Rol;
import com.convive.app.acceso.Usuario;
import com.convive.app.acceso.UsuarioDetalle;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.cartera.CuotaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

@ExtendWith(MockitoExtension.class)
class ReservaControllerTest {

    // 25/11/2026 10:00 hora de Bogota
    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));

    @Mock ReservaRepository reservas;
    @Mock ZonaComunRepository zonas;
    @Mock VinculoRepository vinculos;
    @Mock CuotaRepository cuotas;
    @Mock RegistroAuditoriaRepository auditoria;

    ReservaController controlador;
    ZonaComun zona;
    Unidad unidad;
    UsuarioDetalle residente;

    @BeforeEach
    void preparar() {
        controlador = new ReservaController(reservas, zonas, vinculos, cuotas, auditoria, new Formato(reloj), reloj);
        zona = new ZonaComun();
        zona.setId(5L);
        zona.setNombre("Zona BBQ");
        zona.setHoraApertura(LocalTime.of(10, 0));
        zona.setHoraCierre(LocalTime.of(20, 0));
        zona.setAforo(20);
        zona.setDuracionMaximaMin(180);
        zona.setTarifa(new BigDecimal("50000.00"));
        unidad = new Unidad();
        unidad.setId(1L);
        unidad.setTorre("1");
        unidad.setNumero("101");
        Usuario u = new Usuario();
        u.setId(9L);
        u.setCorreo("residente@convive.test");
        u.setRol(Rol.RESIDENTE);
        u.setActivo(true);
        residente = new UsuarioDetalle(u, false);
        Vinculo v = new Vinculo();
        v.setUnidad(unidad);
        v.setUsuario(u);
        v.setTipo(TipoVinculo.RESIDENTE);
        v.setDesde(LocalDate.parse("2026-01-01"));
        lenient().when(vinculos.activosDeUsuario(any(), any())).thenReturn(List.of(v));
        lenient().when(zonas.findById(5L)).thenReturn(Optional.of(zona));
        lenient().when(reservas.siguienteCodigo()).thenReturn(3L);
        lenient().when(cuotas.contarVencidasDeUnidad(any(), any())).thenReturn(0L);
    }

    private ReservaForm form(String fecha, String inicio, String fin) {
        ReservaForm f = new ReservaForm();
        f.setZonaId(5L);
        f.setUnidadId(1L);
        f.setFecha(LocalDate.parse(fecha));
        f.setHoraInicio(LocalTime.parse(inicio));
        f.setHoraFin(LocalTime.parse(fin));
        return f;
    }

    // RF-20 y D-14
    @Test
    void confirmaLaReservaYCopiaLaTarifa() {
        Reserva r = controlador.crear(residente, form("2026-12-05", "15:00", "18:00"));

        assertThat(r.getCodigo()).isEqualTo("RV-000003");
        assertThat(r.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);
        assertThat(r.getTarifa()).isEqualByComparingTo("50000.00");
        verify(reservas).save(r);
    }

    @Test
    void rechazaHorarioFueraDelUsoDeLaZona() {
        assertThatThrownBy(() -> controlador.crear(residente, form("2026-12-05", "09:00", "11:00")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("10:00");
    }

    @Test
    void rechazaDuracionMayorALaMaxima() {
        assertThatThrownBy(() -> controlador.crear(residente, form("2026-12-05", "10:00", "13:01")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("180");
    }

    @Test
    void rechazaReservaEnElPasado() {
        assertThatThrownBy(() -> controlador.crear(residente, form("2026-11-25", "10:00", "12:00")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("futuro");
    }

    // RF-21
    @Test
    void rechazaCruceConOtraReserva() {
        when(reservas.cruzadas(5L, LocalDate.parse("2026-12-05"), LocalTime.of(15, 0), LocalTime.of(17, 0),
                EstadoReserva.CONFIRMADA)).thenReturn(List.of(new Reserva()));

        assertThatThrownBy(() -> controlador.crear(residente, form("2026-12-05", "15:00", "17:00")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("reservada");
    }

    // RF-22
    @Test
    void rechazaSiLaUnidadTieneCuotasVencidas() {
        when(cuotas.contarVencidasDeUnidad(1L, LocalDate.parse("2026-11-25"))).thenReturn(2L);

        assertThatThrownBy(() -> controlador.crear(residente, form("2026-12-05", "15:00", "17:00")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("2 cuotas vencidas");
    }

    @Test
    void noPermiteReservarParaUnaUnidadAjena() {
        ReservaForm f = form("2026-12-05", "15:00", "17:00");
        f.setUnidadId(99L);
        assertThatThrownBy(() -> controlador.crear(residente, f)).isInstanceOf(ReglaNegocioException.class);
    }

    // RF-21: horarios libres del dia
    @Test
    void calculaLosHorariosLibres() {
        Reserva a = new Reserva();
        a.setHoraInicio(LocalTime.of(12, 0));
        a.setHoraFin(LocalTime.of(14, 0));
        Reserva b = new Reserva();
        b.setHoraInicio(LocalTime.of(14, 0));
        b.setHoraFin(LocalTime.of(16, 0));
        when(reservas.findByZonaIdAndFechaAndEstadoOrderByHoraInicioAsc(5L, LocalDate.parse("2026-12-05"),
                EstadoReserva.CONFIRMADA)).thenReturn(List.of(a, b));

        List<ReservaController.Franja> libres = controlador.franjasLibres(zona, LocalDate.parse("2026-12-05"));

        assertThat(libres).containsExactly(
                new ReservaController.Franja(LocalTime.of(10, 0), LocalTime.of(12, 0)),
                new ReservaController.Franja(LocalTime.of(16, 0), LocalTime.of(20, 0)));
    }

    // RF-24 y RF-25 (D-15): 24 horas de anticipacion
    @Test
    void cancelaSoloConVeinticuatroHorasDeAnticipacion() {
        Reserva r = new Reserva();
        r.setFecha(LocalDate.parse("2026-11-26"));
        r.setHoraInicio(LocalTime.of(10, 0));
        assertThat(controlador.puedeCancelar(r)).isTrue();   // justo 24 h
        r.setHoraInicio(LocalTime.of(9, 59));
        assertThat(controlador.puedeCancelar(r)).isFalse();  // faltan 23 h 59 min
    }
}
