package com.convive.app.unidades;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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

import com.convive.app.acceso.Rol;
import com.convive.app.acceso.Usuario;
import com.convive.app.acceso.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UnidadControllerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 19);

    @Mock
    UnidadRepository unidades;
    @Mock
    VinculoRepository vinculos;
    @Mock
    UsuarioRepository usuarios;

    Clock clock = Clock.fixed(Instant.parse("2026-11-19T15:00:00Z"), ZoneId.of("America/Bogota"));
    UnidadController controlador;

    @BeforeEach
    void preparar() {
        controlador = new UnidadController(unidades, vinculos, usuarios, clock);
    }

    private UnidadForm formulario(String torre, String numero, String coeficiente) {
        UnidadForm f = new UnidadForm();
        f.setTorre(torre);
        f.setNumero(numero);
        f.setCoeficiente(new BigDecimal(coeficiente));
        return f;
    }

    private Usuario usuario(Long id, Rol rol, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Persona " + id);
        u.setRol(rol);
        u.setActivo(activo);
        return u;
    }

    private BindingResult resultadoUnidad(UnidadForm f) {
        return new BeanPropertyBindingResult(f, "unidadForm");
    }

    private VinculoForm vinculoForm(Long usuarioId, TipoVinculo tipo, LocalDate desde) {
        VinculoForm f = new VinculoForm();
        f.setUsuarioId(usuarioId);
        f.setTipo(tipo);
        f.setDesde(desde);
        return f;
    }

    private String asociar(Long unidadId, VinculoForm f, BindingResult resultado) {
        return controlador.asociar(unidadId, f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());
    }

    // RF-07
    @Test
    void registraLaUnidadConTorreNumeroYCoeficiente() {
        when(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101")).thenReturn(Optional.empty());
        when(unidades.sumaCoeficientes()).thenReturn(null);
        when(unidades.save(any(Unidad.class))).thenAnswer(i -> {
            Unidad u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
        UnidadForm f = formulario(" 1 ", " 101 ", "1.2500");

        String vista = controlador.crear(f, resultadoUnidad(f), new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/unidades/1");
        ArgumentCaptor<Unidad> captor = ArgumentCaptor.forClass(Unidad.class);
        verify(unidades).save(captor.capture());
        Unidad unidad = captor.getValue();
        assertThat(unidad.getTorre()).isEqualTo("1");
        assertThat(unidad.getNumero()).isEqualTo("101");
        assertThat(unidad.getCoeficiente()).isEqualByComparingTo("1.2500");
        assertThat(unidad.isActiva()).isTrue();
    }

    // RF-08
    @Test
    void rechazaLaUnidadSiLaSumaSuperaElCienPorCiento() {
        when(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101")).thenReturn(Optional.empty());
        when(unidades.sumaCoeficientes()).thenReturn(new BigDecimal("99.5000"));
        UnidadForm f = formulario("1", "101", "1.0000");
        BindingResult resultado = resultadoUnidad(f);

        String vista = controlador.crear(f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("unidades/form");
        assertThat(resultado.getFieldError("coeficiente").getDefaultMessage())
                .contains("100 %").contains("0.5");
        verify(unidades, never()).save(any());
    }

    @Test
    void aceptaLaUnidadQueCompletaExactamenteElCienPorCiento() {
        when(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101")).thenReturn(Optional.empty());
        when(unidades.sumaCoeficientes()).thenReturn(new BigDecimal("99.0000"));
        when(unidades.save(any(Unidad.class))).thenAnswer(i -> {
            Unidad u = i.getArgument(0);
            u.setId(2L);
            return u;
        });
        UnidadForm f = formulario("1", "101", "1.0000");

        String vista = controlador.crear(f, resultadoUnidad(f), new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/unidades/2");
    }

    @Test
    void alEditarNoCuentaElCoeficienteDeLaMismaUnidad() {
        Unidad existente = new Unidad();
        existente.setId(5L);
        existente.setTorre("1");
        existente.setNumero("101");
        existente.setCoeficiente(new BigDecimal("1.2500"));
        when(unidades.findById(5L)).thenReturn(Optional.of(existente));
        when(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101")).thenReturn(Optional.of(existente));
        when(unidades.sumaCoeficientesExcepto(5L)).thenReturn(new BigDecimal("98.7500"));
        UnidadForm f = formulario("1", "101", "1.2500");

        String vista = controlador.actualizar(5L, f, resultadoUnidad(f), new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/unidades/5");
        verify(unidades).save(existente);
    }

    // Regla de negocio 4
    @Test
    void rechazaUnaTorreYNumeroRepetidos() {
        Unidad otra = new Unidad();
        otra.setId(9L);
        when(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101")).thenReturn(Optional.of(otra));
        UnidadForm f = formulario("1", "101", "1.0000");
        BindingResult resultado = resultadoUnidad(f);

        String vista = controlador.crear(f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("unidades/form");
        assertThat(resultado.getFieldError("numero").getDefaultMessage()).contains("Ya existe");
    }

    // RF-09
    @Test
    void asociaUnPropietarioConSuFechaDeInicio() {
        Unidad unidad = new Unidad();
        unidad.setId(1L);
        when(unidades.findById(1L)).thenReturn(Optional.of(unidad));
        when(usuarios.findById(2L)).thenReturn(Optional.of(usuario(2L, Rol.PROPIETARIO, true)));
        when(vinculos.contarActivosDeUsuario(1L, 2L, TipoVinculo.PROPIETARIO, HOY)).thenReturn(0L);
        VinculoForm f = vinculoForm(2L, TipoVinculo.PROPIETARIO, LocalDate.of(2026, 11, 1));

        String vista = asociar(1L, f, new BeanPropertyBindingResult(f, "vinculoForm"));

        assertThat(vista).isEqualTo("redirect:/unidades/1");
        ArgumentCaptor<Vinculo> captor = ArgumentCaptor.forClass(Vinculo.class);
        verify(vinculos).save(captor.capture());
        assertThat(captor.getValue().getTipo()).isEqualTo(TipoVinculo.PROPIETARIO);
        assertThat(captor.getValue().getDesde()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(captor.getValue().getHasta()).isNull();
    }

    @Test
    void soloUnUsuarioConRolPropietarioPuedeSerPropietarioDeUnaUnidad() {
        when(unidades.findById(1L)).thenReturn(Optional.of(new Unidad()));
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L, Rol.RESIDENTE, true)));
        VinculoForm f = vinculoForm(3L, TipoVinculo.PROPIETARIO, HOY);
        BindingResult resultado = new BeanPropertyBindingResult(f, "vinculoForm");

        String vista = asociar(1L, f, resultado);

        assertThat(vista).isEqualTo("unidades/detalle");
        assertThat(resultado.getFieldError("usuarioId").getDefaultMessage()).contains("rol Propietario");
        verify(vinculos, never()).save(any());
    }

    @Test
    void noAsociaCuentasDesactivadas() {
        when(unidades.findById(1L)).thenReturn(Optional.of(new Unidad()));
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L, Rol.RESIDENTE, false)));
        VinculoForm f = vinculoForm(3L, TipoVinculo.RESIDENTE, HOY);
        BindingResult resultado = new BeanPropertyBindingResult(f, "vinculoForm");

        asociar(1L, f, resultado);

        assertThat(resultado.hasFieldErrors("usuarioId")).isTrue();
        verify(vinculos, never()).save(any());
    }

    @Test
    void noRepiteUnVinculoActivoDeLaMismaPersonaConLaUnidad() {
        when(unidades.findById(1L)).thenReturn(Optional.of(new Unidad()));
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L, Rol.RESIDENTE, true)));
        when(vinculos.contarActivosDeUsuario(1L, 3L, TipoVinculo.RESIDENTE, HOY)).thenReturn(1L);
        VinculoForm f = vinculoForm(3L, TipoVinculo.RESIDENTE, HOY);
        BindingResult resultado = new BeanPropertyBindingResult(f, "vinculoForm");

        asociar(1L, f, resultado);

        assertThat(resultado.getFieldError("usuarioId").getDefaultMessage()).contains("ya tiene");
    }

    // RF-10
    @Test
    void elDetalleIndicaSiLaUnidadTienePropietarioActivo() {
        when(unidades.findById(1L)).thenReturn(Optional.of(new Unidad()));
        when(unidades.findById(2L)).thenReturn(Optional.of(new Unidad()));
        when(vinculos.contarActivos(1L, TipoVinculo.PROPIETARIO, HOY)).thenReturn(1L);
        when(vinculos.contarActivos(2L, TipoVinculo.PROPIETARIO, HOY)).thenReturn(0L);
        ExtendedModelMap con = new ExtendedModelMap();
        ExtendedModelMap sin = new ExtendedModelMap();

        controlador.detalle(1L, con);
        controlador.detalle(2L, sin);

        assertThat(con.get("tienePropietario")).isEqualTo(true);
        assertThat(sin.get("tienePropietario")).isEqualTo(false);
    }

    @Test
    void finalizarUnVinculoLeFijaLaFechaDeHoy() {
        Unidad unidad = new Unidad();
        unidad.setId(1L);
        Vinculo vinculo = new Vinculo();
        vinculo.setId(10L);
        vinculo.setUnidad(unidad);
        vinculo.setDesde(LocalDate.of(2026, 1, 1));
        when(vinculos.findById(10L)).thenReturn(Optional.of(vinculo));

        String vista = controlador.finalizar(1L, 10L, new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/unidades/1");
        assertThat(vinculo.getHasta()).isEqualTo(HOY);
        assertThat(vinculo.estaActivo(HOY)).isTrue();
        assertThat(vinculo.estaActivo(HOY.plusDays(1))).isFalse();
    }
}
