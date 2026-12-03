package com.convive.app.acceso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;

/**
 * Pruebas de punta a punta contra PostgreSQL (base convive_test).
 * Cada prueba se revierte al terminar, asi que la base queda con solo el administrador inicial.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccesoIntegracionTest {

    @Autowired
    WebApplicationContext contexto;
    @Autowired
    UsuarioController usuariosControlador;
    @Autowired
    CargadorUsuarios detalles;
    @Autowired
    RegistroAuditoriaRepository auditoria;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private void crear(String correo, Rol rol) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("Persona de prueba");
        f.setCorreo(correo);
        f.setRol(rol);
        f.setContrasena("clave1234");
        BindingResult resultado = new BeanPropertyBindingResult(f, "usuarioForm");
        String vista = usuariosControlador.crear(f, resultado, () -> "admin@convive.test",
                new ExtendedModelMap(), new RedirectAttributesModelMap());
        assertThat(vista).as("%s", resultado.getAllErrors()).isEqualTo("redirect:/usuarios");
    }

    // RF-01 y RNF-06 (la migracion crea al administrador inicial)
    @Test
    void elAdministradorInicialPuedeIniciarSesion() throws Exception {
        mvc.perform(formLogin("/login").user("admin@convive.test").password("Admin1234"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("admin@convive.test"));
    }

    // RF-02
    @Test
    void unaContrasenaIncorrectaSeRechazaSinDecirQueDatoFallo() throws Exception {
        mvc.perform(formLogin("/login").user("admin@convive.test").password("incorrecta1"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/login").user("no.existe@convive.test").password("incorrecta1"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    // RF-04
    @Test
    void unaCuentaDesactivadaNoPuedeIniciarSesion() throws Exception {
        crear("inactivo@convive.test", Rol.RESIDENTE);
        Long id = detalles.loadUserByUsername("inactivo@convive.test") instanceof UsuarioDetalle d ? d.getId() : null;
        usuariosControlador.cambiarEstado(id, false, () -> "admin@convive.test", new RedirectAttributesModelMap());

        mvc.perform(formLogin("/login").user("inactivo@convive.test").password("clave1234"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    // D-05
    @Test
    void cincoFallosBloqueanElIngresoAunConLaContrasenaCorrecta() throws Exception {
        crear("bloqueo@convive.test", Rol.CONTADOR);
        for (int i = 1; i < PoliticaAcceso.MAX_INTENTOS; i++) {
            mvc.perform(formLogin("/login").user("bloqueo@convive.test").password("incorrecta1"))
                    .andExpect(redirectedUrl("/login?error"));
        }
        // el quinto intento ya muestra el aviso de bloqueo, no "contrasena incorrecta"
        mvc.perform(formLogin("/login").user("bloqueo@convive.test").password("incorrecta1"))
                .andExpect(redirectedUrl("/login?bloqueado"));
        mvc.perform(formLogin("/login").user("bloqueo@convive.test").password("clave1234"))
                .andExpect(redirectedUrl("/login?bloqueado"))
                .andExpect(unauthenticated());
    }

    // RF-05
    @Test
    void elMenuDependeDelRol() throws Exception {
        crear("propietario@convive.test", Rol.PROPIETARIO);

        mvc.perform(get("/").with(user(detalles.loadUserByUsername("admin@convive.test"))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("menu", hasSize(5)));
        mvc.perform(get("/").with(user(detalles.loadUserByUsername("propietario@convive.test"))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("menu", hasSize(5)));
    }

    // RF-06 y RNF-02
    @Test
    void unaPaginaQueElRolNoPermiteSeRechazaYQuedaAuditada() throws Exception {
        mvc.perform(get("/usuarios").with(user("residente@convive.test").roles("RESIDENTE")))
                .andExpect(status().isForbidden());

        var registros = auditoria.findByAccionOrderByFechaDesc(RegistroAuditoria.ACCESO_DENEGADO);
        assertThat(registros).extracting(RegistroAuditoria::getUsuarioCorreo).contains("residente@convive.test");
        assertThat(registros.get(0).getDetalle()).isEqualTo("GET /usuarios");
    }

    @Test
    void elAdministradorSiPuedeVerLosUsuarios() throws Exception {
        mvc.perform(get("/usuarios").with(user("admin@convive.test").roles("ADMINISTRADOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios/lista"));
    }

    @Test
    void sinSesionSeRedirigeAlLogin() throws Exception {
        mvc.perform(get("/unidades"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    // RNF-05
    @Test
    void crearUnUsuarioQuedaEnLaAuditoria() {
        crear("nuevo@convive.test", Rol.VIGILANTE);

        var registros = auditoria.findByAccionOrderByFechaDesc(RegistroAuditoria.USUARIO_CREADO);
        assertThat(registros).anyMatch(r -> "admin@convive.test".equals(r.getUsuarioCorreo())
                && r.getDetalle().contains("nuevo@convive.test"));
    }
}
