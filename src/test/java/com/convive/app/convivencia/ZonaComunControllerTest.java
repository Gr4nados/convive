package com.convive.app.convivencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

@ExtendWith(MockitoExtension.class)
class ZonaComunControllerTest {

    @Mock
    ZonaComunRepository zonas;

    ZonaComunController controlador;

    @BeforeEach
    void preparar() {
        controlador = new ZonaComunController(zonas);
    }

    private ZonaComunForm formulario(String nombre, String apertura, String cierre, String tarifa) {
        ZonaComunForm f = new ZonaComunForm();
        f.setNombre(nombre);
        f.setHoraApertura(LocalTime.parse(apertura));
        f.setHoraCierre(LocalTime.parse(cierre));
        f.setAforo(40);
        f.setDuracionMaximaMin(240);
        f.setTarifa(tarifa == null ? null : new BigDecimal(tarifa));
        return f;
    }

    private BindingResult resultado(ZonaComunForm f) {
        return new BeanPropertyBindingResult(f, "zonaForm");
    }

    private ZonaComun registrar(ZonaComunForm f) {
        String vista = controlador.crear(f, resultado(f), new ExtendedModelMap(), new RedirectAttributesModelMap());
        assertThat(vista).isEqualTo("redirect:/zonas");
        ArgumentCaptor<ZonaComun> captor = ArgumentCaptor.forClass(ZonaComun.class);
        verify(zonas).save(captor.capture());
        return captor.getValue();
    }

    // RF-11
    @Test
    void guardaHorarioAforoYDuracionMaxima() {
        when(zonas.findByNombreIgnoreCase("Salón social")).thenReturn(Optional.empty());

        ZonaComun zona = registrar(formulario(" Salón social ", "08:00", "22:00", null));

        assertThat(zona.getNombre()).isEqualTo("Salón social");
        assertThat(zona.getHoraApertura()).isEqualTo(LocalTime.of(8, 0));
        assertThat(zona.getHoraCierre()).isEqualTo(LocalTime.of(22, 0));
        assertThat(zona.getAforo()).isEqualTo(40);
        assertThat(zona.getDuracionMaximaMin()).isEqualTo(240);
    }

    // RF-12
    @Test
    void guardaLaTarifaCuandoLaZonaLaTiene() {
        when(zonas.findByNombreIgnoreCase("Zona BBQ")).thenReturn(Optional.empty());

        ZonaComun conTarifa = registrar(formulario("Zona BBQ", "10:00", "20:00", "50000.00"));

        assertThat(conTarifa.getTarifa()).isEqualByComparingTo("50000");
    }

    @Test
    void laTarifaQuedaVaciaCuandoLaZonaNoTieneCosto() {
        when(zonas.findByNombreIgnoreCase("Gimnasio")).thenReturn(Optional.empty());

        ZonaComun sinTarifa = registrar(formulario("Gimnasio", "05:00", "21:00", null));

        assertThat(sinTarifa.getTarifa()).isNull();
    }

    // Regla de negocio 7
    @Test
    void laHoraDeCierreDebeSerPosteriorALaDeApertura() {
        when(zonas.findByNombreIgnoreCase("Gimnasio")).thenReturn(Optional.empty());

        ZonaComunForm tarde = formulario("Gimnasio", "21:00", "05:00", null);
        BindingResult r1 = resultado(tarde);
        String vista = controlador.crear(tarde, r1, new ExtendedModelMap(), new RedirectAttributesModelMap());
        assertThat(vista).isEqualTo("zonas/form");
        assertThat(r1.getFieldError("horaCierre").getDefaultMessage()).contains("posterior");

        ZonaComunForm igual = formulario("Gimnasio", "08:00", "08:00", null);
        BindingResult r2 = resultado(igual);
        controlador.crear(igual, r2, new ExtendedModelMap(), new RedirectAttributesModelMap());
        assertThat(r2.hasFieldErrors("horaCierre")).isTrue();

        verify(zonas, never()).save(any());
    }

    @Test
    void noPermiteDosZonasConElMismoNombre() {
        ZonaComun existente = new ZonaComun();
        existente.setId(1L);
        when(zonas.findByNombreIgnoreCase("Gimnasio")).thenReturn(Optional.of(existente));
        ZonaComunForm f = formulario("Gimnasio", "05:00", "21:00", null);
        BindingResult resultado = resultado(f);

        String vista = controlador.crear(f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("zonas/form");
        assertThat(resultado.getFieldError("nombre").getDefaultMessage()).contains("Ya existe");
    }
}
