package com.convive.app.porteria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.convive.app.acceso.Usuario;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.Notificador;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

@ExtendWith(MockitoExtension.class)
class PaqueteControllerTest {

    @Mock PaqueteRepository paquetes;
    @Mock UnidadRepository unidades;
    @Mock VinculoRepository vinculos;
    @Mock Notificador notificador;
    @Mock RegistroAuditoriaRepository auditoria;

    Clock reloj = Clock.fixed(Instant.parse("2026-11-25T15:00:00Z"), ZoneId.of("America/Bogota"));
    PaqueteController controlador;
    Unidad unidad;

    @BeforeEach
    void preparar() {
        controlador = new PaqueteController(paquetes, unidades, vinculos, notificador, auditoria,
                new Formato(reloj), reloj);
        unidad = new Unidad();
        unidad.setId(1L);
        unidad.setTorre("1");
        unidad.setNumero("101");
        org.mockito.Mockito.lenient().when(unidades.findById(1L)).thenReturn(Optional.of(unidad));
    }

    private Vinculo vinculo(TipoVinculo tipo, String correo) {
        Usuario u = new Usuario();
        u.setCorreo(correo);
        Vinculo v = new Vinculo();
        v.setUnidad(unidad);
        v.setUsuario(u);
        v.setTipo(tipo);
        v.setDesde(java.time.LocalDate.parse("2026-01-01"));
        return v;
    }

    private PaqueteForm formulario() {
        PaqueteForm f = new PaqueteForm();
        f.setUnidadId(1L);
        f.setDescripcion("Caja mediana");
        return f;
    }

    // RF-35 y D-24: se avisa a los residentes activos
    @Test
    void avisaALosResidentesActivos() {
        when(vinculos.findByUnidadIdOrderByDesdeDesc(1L)).thenReturn(List.of(
                vinculo(TipoVinculo.PROPIETARIO, "dueno@x.co"), vinculo(TipoVinculo.RESIDENTE, "res@x.co")));
        controlador.registrarPaquete(formulario(), "vigilante@convive.test");
        verify(notificador).enviar(org.mockito.ArgumentMatchers.argThat(
                (java.util.Collection<String> c) -> List.copyOf(c).equals(List.of("res@x.co"))), anyString(), anyString());
    }

    @Test
    void sinResidentesAvisaAlPropietario() {
        when(vinculos.findByUnidadIdOrderByDesdeDesc(1L)).thenReturn(List.of(
                vinculo(TipoVinculo.PROPIETARIO, "dueno@x.co")));
        controlador.registrarPaquete(formulario(), "vigilante@convive.test");
        verify(notificador).enviar(org.mockito.ArgumentMatchers.argThat(
                (java.util.Collection<String> c) -> List.copyOf(c).equals(List.of("dueno@x.co"))), anyString(), anyString());
    }

    // RF-36
    @Test
    void laEntregaGuardaQuienRecibe() {
        Paquete p = new Paquete();
        p.setId(5L);
        when(paquetes.findById(5L)).thenReturn(Optional.of(p));
        controlador.entregarPaquete(5L, "  María Gómez ", "v@x.co");
        assertThat(p.getRecibidoPorNombre()).isEqualTo("María Gómez");
        assertThat(p.getEntregadoEn()).isEqualTo(Instant.parse("2026-11-25T15:00:00Z"));
    }

    @Test
    void laEntregaExigeElNombre() {
        Paquete p = new Paquete();
        when(paquetes.findById(5L)).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> controlador.entregarPaquete(5L, "  ", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void unPaqueteEntregadoNoSeEntregaDeNuevo() {
        Paquete p = new Paquete();
        p.setEntregadoEn(Instant.parse("2026-11-24T15:00:00Z"));
        when(paquetes.findById(5L)).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> controlador.entregarPaquete(5L, "Ana", "v@x.co"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("ya fue entregado");
    }
}
