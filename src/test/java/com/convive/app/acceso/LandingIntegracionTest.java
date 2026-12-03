package com.convive.app.acceso;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** La raiz es publica: presentacion sin sesion e inicio con sesion. */
@SpringBootTest
@ActiveProfiles("test")
class LandingIntegracionTest {

    @Autowired
    WebApplicationContext contexto;
    @Autowired
    UserDetailsService detalles;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void sinSesionLaRaizMuestraLaPaginaDePresentacion() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("landing"));
    }

    @Test
    void conSesionLaRaizMuestraElInicio() throws Exception {
        mvc.perform(get("/").with(user(detalles.loadUserByUsername("admin@convive.test"))))
                .andExpect(status().isOk()).andExpect(view().name("inicio"));
    }
}
