package com.convive.app.porteria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.convive.app.acceso.CargadorUsuarios;
import com.convive.app.acceso.Rol;
import com.convive.app.acceso.Usuario;
import com.convive.app.acceso.UsuarioController;
import com.convive.app.acceso.UsuarioForm;
import com.convive.app.acceso.UsuarioRepository;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

/** HU-14 contra PostgreSQL: pases de visitante con QR (RF-31) y rechazo de fechas pasadas (RF-32). */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VisitanteIntegracionTest {

    @Autowired WebApplicationContext contexto;
    @Autowired UsuarioController usuariosControlador;
    @Autowired CargadorUsuarios detalles;
    @Autowired UsuarioRepository usuarios;
    @Autowired UnidadRepository unidades;
    @Autowired VinculoRepository vinculos;
    @Autowired PaseRepository pases;
    @Autowired Clock clock;

    MockMvc mvc;
    LocalDate hoy;
    Usuario residente;
    Unidad propia;
    Unidad ajena;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        hoy = LocalDate.now(clock);
        residente = usuario("residente.pases@convive.test");
        propia = unidadDe(residente, "701");
        ajena = unidadDe(usuario("vecino.pases@convive.test"), "702");
    }

    private Usuario usuario(String correo) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("Persona " + correo);
        f.setCorreo(correo);
        f.setRol(Rol.RESIDENTE);
        f.setContrasena("clave1234");
        usuariosControlador.crear(f, new BeanPropertyBindingResult(f, "usuarioForm"), () -> "admin@convive.test",
                new ExtendedModelMap(), new RedirectAttributesModelMap());
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
    }

    private Unidad unidadDe(Usuario persona, String numero) {
        Unidad u = new Unidad();
        u.setTorre("7");
        u.setNumero(numero);
        u.setCoeficiente(new BigDecimal("5.0000"));
        u.setActiva(true);
        unidades.save(u);
        Vinculo v = new Vinculo();
        v.setUnidad(u);
        v.setUsuario(persona);
        v.setTipo(TipoVinculo.RESIDENTE);
        v.setDesde(hoy.minusMonths(1));
        vinculos.save(v);
        return u;
    }

    private RequestPostProcessor comoResidente() {
        return user(detalles.loadUserByUsername(residente.getCorreo()));
    }

    private List<PaseVisitante> pasesDe(Unidad unidad) {
        return pases.findByUnidadIdInOrderByFechaVisitaDescIdDesc(List.of(unidad.getId()));
    }

    // RF-31: el pase queda para la fecha y la unidad indicadas, con un codigo aleatorio que el QR contiene
    @Test
    void autorizarUnVisitanteGeneraUnPaseConQrParaEsaFechaYUnidad() throws Exception {
        LocalDate visita = hoy.plusDays(2);
        mvc.perform(post("/visitantes").param("unidadId", propia.getId().toString())
                .param("visitante", "Visitante de prueba").param("fechaVisita", visita.toString())
                .with(csrf()).with(comoResidente()))
                .andExpect(status().is3xxRedirection());

        List<PaseVisitante> creados = pasesDe(propia);
        assertThat(creados).hasSize(1);
        PaseVisitante pase = creados.get(0);
        assertThat(pase.getFechaVisita()).isEqualTo(visita);
        assertThat(pase.getUnidad().getId()).isEqualTo(propia.getId());
        assertThat(pase.getIngresoEn()).isNull();
        assertThat(UUID.fromString(pase.getCodigo())).isNotNull(); // RNF-19

        byte[] png = mvc.perform(get("/visitantes/" + pase.getId() + "/qr.png").with(comoResidente()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(png));
        String leido = new MultiFormatReader().decode(
                new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();
        assertThat(leido).isEqualTo(pase.getCodigo());
    }

    @Test
    void noSeAutorizaUnVisitanteParaUnaUnidadAjena() throws Exception {
        mvc.perform(post("/visitantes").param("unidadId", ajena.getId().toString())
                .param("visitante", "Visitante de prueba").param("fechaVisita", hoy.toString())
                .with(csrf()).with(comoResidente()))
                .andExpect(status().isOk())
                .andExpect(view().name("visitantes/form"))
                .andExpect(model().attributeHasFieldErrors("paseForm", "unidadId"));
        assertThat(pasesDe(ajena)).isEmpty();
    }

    // RF-32: una fecha de visita anterior a hoy se rechaza; hoy si se acepta
    @Test
    void unaFechaDeVisitaPasadaSeRechaza() throws Exception {
        mvc.perform(post("/visitantes").param("unidadId", propia.getId().toString())
                .param("visitante", "Visitante de ayer").param("fechaVisita", hoy.minusDays(1).toString())
                .with(csrf()).with(comoResidente()))
                .andExpect(status().isOk())
                .andExpect(view().name("visitantes/form"))
                .andExpect(model().attributeHasFieldErrors("paseForm", "fechaVisita"));
        assertThat(pasesDe(propia)).isEmpty();

        mvc.perform(post("/visitantes").param("unidadId", propia.getId().toString())
                .param("visitante", "Visitante de hoy").param("fechaVisita", hoy.toString())
                .with(csrf()).with(comoResidente()))
                .andExpect(status().is3xxRedirection());
        assertThat(pasesDe(propia)).hasSize(1);
    }
}
