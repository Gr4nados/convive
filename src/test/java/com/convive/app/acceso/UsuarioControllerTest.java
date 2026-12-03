package com.convive.app.acceso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.ReglaNegocioException;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    private static final Instant AHORA = Instant.parse("2026-11-19T15:00:00Z");

    @Mock
    UsuarioRepository usuarios;
    @Mock
    RegistroAuditoriaRepository auditoria;

    BCryptPasswordEncoder codificador = new BCryptPasswordEncoder();
    Clock clock = Clock.fixed(AHORA, ZoneId.of("America/Bogota"));
    Principal admin = () -> "admin@convive.test";
    UsuarioController controlador;

    @BeforeEach
    void preparar() {
        controlador = new UsuarioController(usuarios, auditoria, codificador, clock);
    }

    private UsuarioForm formulario(String correo, Rol rol, String contrasena) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("  Ana Torres ");
        f.setCorreo(correo);
        f.setRol(rol);
        f.setContrasena(contrasena);
        return f;
    }

    private BindingResult resultado(UsuarioForm f) {
        return new BeanPropertyBindingResult(f, "usuarioForm");
    }

    // RF-03 y RNF-01
    @Test
    void creaUsuarioConUnRolYContrasenaCifrada() {
        when(usuarios.existsByCorreoIgnoreCase("ana@convive.test")).thenReturn(false);
        UsuarioForm f = formulario(" Ana@Convive.test ", Rol.CONTADOR, "clave1234");
        BindingResult resultado = resultado(f);

        String vista = controlador.crear(f, resultado, admin, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/usuarios");
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        Usuario creado = captor.getValue();
        assertThat(creado.getRol()).isEqualTo(Rol.CONTADOR);
        assertThat(creado.getCorreo()).isEqualTo("ana@convive.test");
        assertThat(creado.getNombre()).isEqualTo("Ana Torres");
        assertThat(creado.getContrasenaHash()).isNotEqualTo("clave1234");
        assertThat(codificador.matches("clave1234", creado.getContrasenaHash())).isTrue();
        assertThat(creado.isActivo()).isTrue();
        assertThat(creado.getCreadoEn()).isEqualTo(AHORA);

        // RNF-05
        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).save(registro.capture());
        assertThat(registro.getValue().getUsuarioCorreo()).isEqualTo("admin@convive.test");
        assertThat(registro.getValue().getAccion()).isEqualTo(RegistroAuditoria.USUARIO_CREADO);
        assertThat(registro.getValue().getDetalle()).isEqualTo("ana@convive.test (CONTADOR)");
    }

    // Regla de negocio 1
    @Test
    void rechazaUnCorreoRepetido() {
        when(usuarios.existsByCorreoIgnoreCase("ana@convive.test")).thenReturn(true);
        UsuarioForm f = formulario("ana@convive.test", Rol.CONTADOR, "clave1234");
        BindingResult resultado = resultado(f);

        String vista = controlador.crear(f, resultado, admin, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("usuarios/form");
        assertThat(resultado.getFieldError("correo").getDefaultMessage()).contains("Ya existe");
        verify(usuarios, never()).save(any());
    }

    // D-04
    @Test
    void exigeContrasenaDeAlMenosOchoCaracteresConLetrasYNumeros() {
        assertThatThrownBy(() -> controlador.validarContrasena("abc123", true)).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> controlador.validarContrasena("sololetras", true)).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> controlador.validarContrasena("12345678", true)).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> controlador.validarContrasena("", true)).isInstanceOf(ReglaNegocioException.class);
        controlador.validarContrasena("clave1234", true);
        controlador.validarContrasena("", false);
    }

    // RF-04
    @Test
    void desactivaUnaCuentaYLoDejaEnLaAuditoria() {
        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setCorreo("ana@convive.test");
        usuario.setRol(Rol.RESIDENTE);
        usuario.setActivo(true);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));

        String vista = controlador.cambiarEstado(7L, false, admin, new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/usuarios");
        assertThat(usuario.isActivo()).isFalse();
        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).save(registro.capture());
        assertThat(registro.getValue().getAccion()).isEqualTo(RegistroAuditoria.USUARIO_DESACTIVADO);
        assertThat(registro.getValue().getDetalle()).isEqualTo("ana@convive.test");
    }

    @Test
    void nadiePuedeDesactivarSuPropiaCuenta() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setCorreo("admin@convive.test");
        usuario.setActivo(true);
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));
        RedirectAttributesModelMap mensajes = new RedirectAttributesModelMap();

        controlador.cambiarEstado(1L, false, () -> "ADMIN@convive.test", mensajes);

        assertThat(usuario.isActivo()).isTrue();
        assertThat(mensajes.getFlashAttributes()).containsKey("error");
        verify(usuarios, never()).save(any());
    }

    // HU-19 · RF-41 y regla de negocio 39
    @Test
    void desbloquearLevantaElBloqueoYAudita() {
        Usuario u = new Usuario();
        u.setId(9L);
        u.setNombre("Ana");
        u.setCorreo("ana@convive.test");
        u.setBloqueadoHasta(AHORA.plusSeconds(600));
        when(usuarios.findById(9L)).thenReturn(Optional.of(u));

        controlador.desbloquear(9L, admin, new RedirectAttributesModelMap());

        assertThat(u.getBloqueadoHasta()).isNull();
        assertThat(u.getIntentosFallidos()).isZero();
        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).save(registro.capture());
        assertThat(registro.getValue().getAccion()).isEqualTo(RegistroAuditoria.USUARIO_DESBLOQUEADO);
    }

    @Test
    void desbloquearUnaCuentaLibreNoHaceNada() {
        Usuario u = new Usuario();
        u.setId(9L);
        when(usuarios.findById(9L)).thenReturn(Optional.of(u));

        RedirectAttributesModelMap mensajes = new RedirectAttributesModelMap();
        controlador.desbloquear(9L, admin, mensajes);

        assertThat(mensajes.getFlashAttributes()).containsKey("error");
        verify(auditoria, never()).save(any());
    }

    // RF-42 y regla de negocio 40
    @Test
    void restablecerGuardaLaContrasenaCifradaYLevantaElBloqueo() {
        Usuario u = new Usuario();
        u.setId(9L);
        u.setNombre("Ana");
        u.setCorreo("ana@convive.test");
        u.setBloqueadoHasta(AHORA.plusSeconds(600));
        u.setIntentosFallidos(3);
        when(usuarios.findById(9L)).thenReturn(Optional.of(u));
        ContrasenaForm f = new ContrasenaForm();
        f.setContrasena("nueva1234");

        String vista = controlador.restablecerContrasena(9L, f, new BeanPropertyBindingResult(f, "contrasenaForm"),
                admin, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("redirect:/usuarios");
        assertThat(codificador.matches("nueva1234", u.getContrasenaHash())).isTrue();
        assertThat(u.getBloqueadoHasta()).isNull();
        assertThat(u.getIntentosFallidos()).isZero();
        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).save(registro.capture());
        assertThat(registro.getValue().getAccion()).isEqualTo(RegistroAuditoria.CONTRASENA_RESTABLECIDA);
        assertThat(registro.getValue().getDetalle()).doesNotContain("nueva1234");
    }

    @Test
    void restablecerRechazaUnaContrasenaDebil() {
        Usuario u = new Usuario();
        u.setId(9L);
        u.setContrasenaHash("hash-viejo");
        when(usuarios.findById(9L)).thenReturn(Optional.of(u));
        ContrasenaForm f = new ContrasenaForm();
        f.setContrasena("corta");
        BindingResult resultado = new BeanPropertyBindingResult(f, "contrasenaForm");

        String vista = controlador.restablecerContrasena(9L, f, resultado, admin, new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertThat(vista).isEqualTo("usuarios/contrasena");
        assertThat(resultado.hasFieldErrors("contrasena")).isTrue();
        assertThat(u.getContrasenaHash()).isEqualTo("hash-viejo");
    }
}
