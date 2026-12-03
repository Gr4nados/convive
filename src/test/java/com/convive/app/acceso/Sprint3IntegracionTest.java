package com.convive.app.acceso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.convive.app.pqrs.PqrsRepository;

/** Sprint 3: las rutas nuevas responden segun el rol y las consultas funcionan contra PostgreSQL. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class Sprint3IntegracionTest {

    @Autowired WebApplicationContext contexto;
    @Autowired UsuarioController usuariosControlador;
    @Autowired CargadorUsuarios detalles;
    @Autowired PqrsRepository pqrs;
    @Autowired UsuarioRepository usuarios;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor como(String correo, Rol rol) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("Persona de prueba");
        f.setCorreo(correo);
        f.setRol(rol);
        f.setContrasena("clave1234");
        usuariosControlador.crear(f, new BeanPropertyBindingResult(f, "usuarioForm"), () -> "admin@convive.test",
                new ExtendedModelMap(), new RedirectAttributesModelMap());
        return user(detalles.loadUserByUsername(correo));
    }

    @Test
    void elAdministradorVeLaTasaDeMoraYLaGestionDePqrs() throws Exception {
        var admin = user(detalles.loadUserByUsername("admin@convive.test"));
        mvc.perform(get("/configuracion").with(admin)).andExpect(status().isOk()).andExpect(view().name("configuracion/tasa"));
        mvc.perform(get("/gestion-pqrs").with(admin)).andExpect(status().isOk());
    }

    @Test
    void elContadorVeLaMoraYLaCartera() throws Exception {
        var contador = como("contador@convive.test", Rol.CONTADOR);
        mvc.perform(get("/mora").with(contador)).andExpect(status().isOk()).andExpect(view().name("mora/lista"));
        mvc.perform(get("/cartera").with(contador)).andExpect(status().isOk()).andExpect(view().name("cartera/reporte"));
        mvc.perform(get("/condonaciones").with(contador)).andExpect(status().isForbidden());
    }

    @Test
    void elConsejoVeCondonacionesYSoloConsultaLasPqrs() throws Exception {
        var consejo = como("consejo@convive.test", Rol.CONSEJO);
        mvc.perform(get("/condonaciones").with(consejo)).andExpect(status().isOk());
        mvc.perform(get("/gestion-pqrs").with(consejo)).andExpect(status().isOk());
        mvc.perform(post("/gestion-pqrs/1/responder").param("respuesta", "Hola, gracias").with(csrf()).with(consejo))
                .andExpect(status().isForbidden());
        mvc.perform(get("/configuracion").with(consejo)).andExpect(status().isForbidden());
    }

    // RF-39
    @Test
    void elRevisorConsultaLaAuditoriaConYSinFiltros() throws Exception {
        var revisor = como("revisor@convive.test", Rol.REVISOR_FISCAL);
        mvc.perform(get("/auditoria").with(revisor)).andExpect(status().isOk()).andExpect(view().name("auditoria/lista"));
        mvc.perform(get("/auditoria").param("usuario", "admin").param("accion", "USUARIO")
                .param("desde", "2026-01-01").param("hasta", "2026-12-31").with(revisor)).andExpect(status().isOk());
        mvc.perform(get("/auditoria").with(como("residente@convive.test", Rol.RESIDENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elVigilanteVePorteriaYPaquetesPeroNoLosDemas() throws Exception {
        var vigilante = como("vigilante@convive.test", Rol.VIGILANTE);
        mvc.perform(get("/porteria").with(vigilante)).andExpect(status().isOk());
        mvc.perform(get("/paquetes").with(vigilante)).andExpect(status().isOk());
        mvc.perform(get("/visitantes").with(vigilante)).andExpect(status().isForbidden());
        mvc.perform(get("/pqrs").with(vigilante)).andExpect(status().isForbidden());
    }

    @Test
    void elPropietarioVeVisitantesYPqrsPeroNoLaPorteria() throws Exception {
        var propietario = como("propietario@convive.test", Rol.PROPIETARIO);
        mvc.perform(get("/visitantes").with(propietario)).andExpect(status().isOk());
        mvc.perform(get("/visitantes/nuevo").with(propietario)).andExpect(status().isOk());
        mvc.perform(get("/pqrs").with(propietario)).andExpect(status().isOk());
        mvc.perform(get("/pqrs/nueva").with(propietario)).andExpect(status().isOk());
        mvc.perform(get("/porteria").with(propietario)).andExpect(status().isForbidden());
        mvc.perform(get("/auditoria").with(propietario)).andExpect(status().isForbidden());
    }

    // RNF-10: el numero consecutivo de las PQRS sale de una secuencia
    @Test
    void elNumeroDePqrsEsConsecutivo() {
        Long primero = pqrs.siguienteNumero();
        assertThat(pqrs.siguienteNumero()).isEqualTo(primero + 1);
    }

    // HU-19: el administrador ve la lista (con estado de bloqueo) y el formulario de contraseña
    @Test
    void elAdministradorRestableceContrasenas() throws Exception {
        var admin = user(detalles.loadUserByUsername("admin@convive.test"));
        como("contador@convive.test", Rol.CONTADOR);
        Long id = usuarios.findByCorreoIgnoreCase("contador@convive.test").orElseThrow().getId();
        mvc.perform(get("/usuarios").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/usuarios/{id}/contrasena", id).with(admin)).andExpect(status().isOk())
                .andExpect(view().name("usuarios/contrasena"));
        mvc.perform(post("/usuarios/{id}/contrasena", id).param("contrasena", "nueva1234").with(csrf()).with(admin))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/usuarios/{id}/contrasena", id).with(como("vigilante@convive.test", Rol.VIGILANTE)))
                .andExpect(status().isForbidden());
    }
}
