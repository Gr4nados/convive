package com.convive.app.convivencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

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
import com.convive.app.comun.Formato;
import com.convive.app.comun.PdfTexto;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

/** RF-23 contra PostgreSQL: una reserva confirmada produce su comprobante en PDF, solo para su unidad. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReservaIntegracionTest {

    @Autowired WebApplicationContext contexto;
    @Autowired UsuarioController usuariosControlador;
    @Autowired CargadorUsuarios detalles;
    @Autowired UsuarioRepository usuarios;
    @Autowired UnidadRepository unidades;
    @Autowired VinculoRepository vinculos;
    @Autowired ZonaComunRepository zonas;
    @Autowired ReservaRepository reservas;
    @Autowired Formato formato;
    @Autowired Clock clock;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private Usuario usuario(String correo, Rol rol) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("Persona " + correo);
        f.setCorreo(correo);
        f.setRol(rol);
        f.setContrasena("clave1234");
        usuariosControlador.crear(f, new BeanPropertyBindingResult(f, "usuarioForm"), () -> "admin@convive.test",
                new ExtendedModelMap(), new RedirectAttributesModelMap());
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
    }

    private RequestPostProcessor como(Usuario usuario) {
        return user(detalles.loadUserByUsername(usuario.getCorreo()));
    }

    private Unidad unidadDe(Usuario residente, String numero) {
        Unidad u = new Unidad();
        u.setTorre("8");
        u.setNumero(numero);
        u.setCoeficiente(new BigDecimal("5.0000"));
        u.setActiva(true);
        unidades.save(u);
        Vinculo v = new Vinculo();
        v.setUnidad(u);
        v.setUsuario(residente);
        v.setTipo(TipoVinculo.RESIDENTE);
        v.setDesde(LocalDate.now(clock).minusMonths(1));
        vinculos.save(v);
        return u;
    }

    // RF-23: el comprobante PDF trae el codigo, la zona, la fecha y el horario de la reserva
    @Test
    void laReservaConfirmadaGeneraSuComprobantePdf() throws Exception {
        Usuario residente = usuario("residente.reserva@convive.test", Rol.RESIDENTE);
        Unidad unidad = unidadDe(residente, "801");
        ZonaComun zona = new ZonaComun();
        zona.setNombre("Salón de pruebas RF-23");
        zona.setHoraApertura(LocalTime.of(8, 0));
        zona.setHoraCierre(LocalTime.of(20, 0));
        zona.setAforo(30);
        zona.setDuracionMaximaMin(240);
        zona.setTarifa(new BigDecimal("50000.00"));
        zonas.save(zona);
        LocalDate fecha = LocalDate.now(clock).plusDays(3);

        mvc.perform(post("/reservas").param("zonaId", zona.getId().toString())
                .param("unidadId", unidad.getId().toString()).param("fecha", fecha.toString())
                .param("horaInicio", "10:00").param("horaFin", "12:00")
                .with(csrf()).with(como(residente)))
                .andExpect(status().is3xxRedirection());

        List<Reserva> hechas = reservas.findByUnidadIdInOrderByFechaDescHoraInicioDesc(List.of(unidad.getId()));
        assertThat(hechas).hasSize(1);
        Reserva reserva = hechas.get(0);

        byte[] pdf = mvc.perform(get("/reservas/" + reserva.getId() + "/comprobante").with(como(residente)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();

        String texto = PdfTexto.compacto(pdf);
        assertThat(texto).contains(PdfTexto.sinEspacios("Comprobante de reserva"));
        assertThat(texto).contains(reserva.getCodigo());
        assertThat(texto).contains(PdfTexto.sinEspacios(zona.getNombre()));
        assertThat(texto).contains(PdfTexto.sinEspacios(formato.fecha(fecha)));
        assertThat(texto).contains(PdfTexto.sinEspacios(
                formato.hora(LocalTime.of(10, 0)) + " a " + formato.hora(LocalTime.of(12, 0))));
        assertThat(texto).contains(PdfTexto.sinEspacios(formato.pesos(new BigDecimal("50000.00"))));

        // Otra persona sin vinculo con la unidad no puede descargarlo
        Usuario ajeno = usuario("ajeno.reserva@convive.test", Rol.RESIDENTE);
        unidadDe(ajeno, "802");
        mvc.perform(get("/reservas/" + reserva.getId() + "/comprobante").with(como(ajeno)))
                .andExpect(status().isForbidden());
    }
}
