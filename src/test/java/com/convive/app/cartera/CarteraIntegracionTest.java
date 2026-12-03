package com.convive.app.cartera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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
import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.PdfTexto;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

/**
 * Cartera contra PostgreSQL (convive_test): generacion de cuotas, pagos con recibo, estado de cuenta, mora y
 * condonacion. Cubre RF-10, RF-14, RF-16, RF-17, RF-18, RF-19, RF-28 y RF-30. Cada prueba se revierte al terminar.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CarteraIntegracionTest {

    @Autowired WebApplicationContext contexto;
    @Autowired UsuarioController usuariosControlador;
    @Autowired CargadorUsuarios detalles;
    @Autowired UsuarioRepository usuarios;
    @Autowired UnidadRepository unidades;
    @Autowired VinculoRepository vinculos;
    @Autowired GeneracionCuotasRepository generaciones;
    @Autowired CuotaRepository cuotas;
    @Autowired InteresMoraRepository intereses;
    @Autowired PagoRepository pagos;
    @Autowired PagoController pagosControlador;
    @Autowired MoraProceso mora;
    @Autowired RegistroAuditoriaRepository auditoria;
    @Autowired Formato formato;
    @Autowired Clock clock;

    MockMvc mvc;
    LocalDate hoy;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        hoy = LocalDate.now(clock);
    }

    // ------------------------------------------------------------------ datos de prueba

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

    private Unidad unidad(String torre, String numero) {
        Unidad u = new Unidad();
        u.setTorre(torre);
        u.setNumero(numero);
        u.setCoeficiente(new BigDecimal("10.0000"));
        u.setActiva(true);
        return unidades.save(u);
    }

    private void vincular(Unidad unidad, Usuario usuario, TipoVinculo tipo) {
        Vinculo v = new Vinculo();
        v.setUnidad(unidad);
        v.setUsuario(usuario);
        v.setTipo(tipo);
        v.setDesde(hoy.minusMonths(1));
        vinculos.save(v);
    }

    /** Cuota del mes pasado, vencida hace unos dias, con el saldo indicado. */
    private Cuota cuota(Unidad unidad, String saldo) {
        LocalDate periodo = hoy.minusMonths(1).withDayOfMonth(1);
        GeneracionCuotas generacion = generaciones.findAllByOrderByPeriodoDesc().stream()
                .filter(g -> g.getPeriodo().equals(periodo)).findFirst().orElseGet(() -> {
                    GeneracionCuotas g = new GeneracionCuotas();
                    g.setPeriodo(periodo);
                    g.setPresupuesto(new BigDecimal("1000000.00"));
                    g.setGeneradaPor("contador@convive.test");
                    g.setGeneradaEn(Instant.now(clock));
                    return generaciones.save(g);
                });
        Cuota c = new Cuota();
        c.setGeneracion(generacion);
        c.setUnidad(unidad);
        c.setPeriodo(periodo);
        c.setValor(new BigDecimal("100000.00"));
        c.setSaldo(new BigDecimal(saldo));
        c.setVence(hoy.minusDays(5));
        return cuotas.save(c);
    }

    // ------------------------------------------------------------------ HU-07

    // RF-14: una segunda generacion del mismo mes se rechaza. RF-10: la unidad sin propietario no recibe cuota
    @Test
    void elMismoMesNoSeGeneraDosVecesYLaUnidadSinPropietarioSeOmite() throws Exception {
        Usuario contador = usuario("contador.cartera@convive.test", Rol.CONTADOR);
        Unidad conDuenio = unidad("9", "901");
        Unidad sinDuenio = unidad("9", "902");
        vincular(conDuenio, usuario("duenio.cartera@convive.test", Rol.PROPIETARIO), TipoVinculo.PROPIETARIO);

        mvc.perform(post("/cuotas").param("periodo", "2030-01").param("presupuesto", "10000000")
                .with(csrf()).with(como(contador)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("aviso", containsString("Torre 9 · 902 (sin propietario)")));

        assertThat(cuotas.findByUnidadIdOrderByPeriodoDesc(conDuenio.getId())).hasSize(1);
        assertThat(cuotas.findByUnidadIdOrderByPeriodoDesc(sinDuenio.getId())).isEmpty();

        mvc.perform(post("/cuotas").param("periodo", "2030-01").param("presupuesto", "20000000")
                .with(csrf()).with(como(contador)))
                .andExpect(status().isOk())
                .andExpect(view().name("cuotas/lista"))
                .andExpect(model().attributeHasFieldErrors("generarForm", "periodo"));

        assertThat(cuotas.findByUnidadIdOrderByPeriodoDesc(conDuenio.getId())).hasSize(1);
        assertThat(cuotas.findByUnidadIdOrderByPeriodoDesc(conDuenio.getId()).get(0).getValor())
                .isEqualByComparingTo("1000000.00");
    }

    // ------------------------------------------------------------------ HU-08

    // RF-16 y RNF-10: cada pago tiene un recibo PDF con numero consecutivo, fecha y saldo restante
    @Test
    void cadaPagoGeneraUnReciboPdfConNumeroConsecutivoYSaldo() throws Exception {
        Usuario contador = usuario("contador.recibo@convive.test", Rol.CONTADOR);
        Unidad u = unidad("9", "903");
        cuota(u, "100000.00");

        mvc.perform(post("/pagos").param("unidadId", u.getId().toString()).param("valor", "40000")
                .with(csrf()).with(como(contador))).andExpect(status().is3xxRedirection());
        mvc.perform(post("/pagos").param("unidadId", u.getId().toString()).param("valor", "10000")
                .with(csrf()).with(como(contador))).andExpect(status().is3xxRedirection());

        List<Pago> lista = pagos.findByUnidadIdOrderByFechaDesc(u.getId());
        assertThat(lista).hasSize(2);
        Pago primero = lista.stream().filter(p -> p.getValor().compareTo(new BigDecimal("40000")) == 0).findFirst().orElseThrow();
        Pago segundo = lista.stream().filter(p -> p.getValor().compareTo(new BigDecimal("10000")) == 0).findFirst().orElseThrow();
        assertThat(segundo.getReciboNumero()).isEqualTo(primero.getReciboNumero() + 1);

        byte[] pdf = mvc.perform(get("/pagos/" + segundo.getId() + "/recibo").with(como(contador)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();

        String texto = PdfTexto.compacto(pdf);
        assertThat(texto).contains(PdfTexto.sinEspacios("Recibo de pago No. " + segundo.getReciboTexto()));
        assertThat(texto).contains(PdfTexto.sinEspacios(formato.fechaHora(segundo.getFecha())));
        assertThat(texto).contains(PdfTexto.sinEspacios(formato.pesos(new BigDecimal("50000.00"))));
    }

    // RF-17: un pago en cero o negativo se rechaza y no se guarda
    @Test
    void unPagoEnCeroONegativoSeRechaza() throws Exception {
        Usuario contador = usuario("contador.cero@convive.test", Rol.CONTADOR);
        Unidad u = unidad("9", "904");
        cuota(u, "100000.00");

        for (String valor : List.of("0", "-5000")) {
            mvc.perform(post("/pagos").param("unidadId", u.getId().toString()).param("valor", valor)
                    .with(csrf()).with(como(contador)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("pagos/form"))
                    .andExpect(model().attributeHasFieldErrors("pagoForm", "valor"));
        }
        assertThat(pagos.findByUnidadIdOrderByFechaDesc(u.getId())).isEmpty();
        assertThat(cuotas.pendientesDeUnidad(u.getId()).get(0).getSaldo()).isEqualByComparingTo("100000.00");
    }

    // ------------------------------------------------------------------ HU-09

    // RF-18: el estado de cuenta muestra solo las unidades de las que la persona es propietaria
    @Test
    void elEstadoDeCuentaMuestraSoloLasUnidadesPropias() throws Exception {
        Usuario propietario = usuario("propietario.cuenta@convive.test", Rol.PROPIETARIO);
        Unidad propia = unidad("9", "905");
        Unidad dondeSoloVive = unidad("9", "906");
        Unidad ajena = unidad("9", "907");
        vincular(propia, propietario, TipoVinculo.PROPIETARIO);
        vincular(dondeSoloVive, propietario, TipoVinculo.RESIDENTE);
        vincular(ajena, usuario("otro.cuenta@convive.test", Rol.PROPIETARIO), TipoVinculo.PROPIETARIO);
        cuota(propia, "100000.00");
        cuota(ajena, "80000.00");

        ExtendedModelMap capturado = new ExtendedModelMap();
        mvc.perform(get("/mi-cuenta").with(como(propietario)))
                .andExpect(status().isOk())
                .andExpect(view().name("cuenta/estado"))
                .andDo(resultado -> capturado.addAllAttributes(resultado.getModelAndView().getModel()));

        @SuppressWarnings("unchecked")
        List<EstadoCuentaController.CuentaUnidad> cuentas =
                (List<EstadoCuentaController.CuentaUnidad>) capturado.get("cuentas");
        assertThat(cuentas).hasSize(1);
        assertThat(cuentas.get(0).unidad().getId()).isEqualTo(propia.getId());
        assertThat(cuentas.get(0).saldo()).isEqualByComparingTo("100000.00");
    }

    // RF-19: el propietario descarga sus recibos, pero no los de otras unidades
    @Test
    void elPropietarioSoloDescargaLosRecibosDeSusUnidades() throws Exception {
        Usuario propietario = usuario("propietario.recibos@convive.test", Rol.PROPIETARIO);
        Unidad propia = unidad("9", "908");
        Unidad ajena = unidad("9", "909");
        vincular(propia, propietario, TipoVinculo.PROPIETARIO);
        vincular(ajena, usuario("otro.recibos@convive.test", Rol.PROPIETARIO), TipoVinculo.PROPIETARIO);
        cuota(propia, "100000.00");
        cuota(ajena, "100000.00");
        Pago pagoPropio = pagosControlador.aplicarPago(propia.getId(), new BigDecimal("20000"), "contador@convive.test");
        Pago pagoAjeno = pagosControlador.aplicarPago(ajena.getId(), new BigDecimal("20000"), "contador@convive.test");

        mvc.perform(get("/mi-cuenta/recibos/" + pagoPropio.getId()).with(como(propietario)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(get("/mi-cuenta/recibos/" + pagoAjeno.getId()).with(como(propietario)))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ HU-12 y HU-13

    // RF-28: una cuota pagada por completo no genera intereses, aunque este vencida
    @Test
    void unaCuotaPagadaNoGeneraIntereses() {
        Unidad u = unidad("9", "910");
        Cuota pagada = cuota(u, "0.00");
        Cuota debida = cuota(unidad("9", "911"), "100000.00");

        mora.causarHastaHoy();

        assertThat(intereses.deUnidad(u.getId())).isEmpty();
        assertThat(intereses.pendientesDeUnidad(debida.getUnidad().getId()))
                .isNotEmpty()
                .allSatisfy(i -> assertThat(i.getCuota().getId()).isEqualTo(debida.getId()));
        assertThat(pagada.getSaldo()).isEqualByComparingTo("0");
    }

    // RF-30: quien no es del Consejo no puede condonar; el intento se rechaza y queda en la auditoria
    @Test
    void quienNoEsDelConsejoNoPuedeCondonarYQuedaAuditado() throws Exception {
        Unidad u = unidad("9", "912");
        cuota(u, "100000.00");
        mora.causarHastaHoy();
        BigDecimal interesesAntes = intereses.pendientesDeUnidad(u.getId()).stream()
                .map(InteresMora::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(interesesAntes).isPositive();

        for (Usuario intruso : List.of(usuario("contador.condona@convive.test", Rol.CONTADOR),
                usuario("admin2.condona@convive.test", Rol.ADMINISTRADOR))) {
            mvc.perform(post("/condonaciones").param("unidadId", u.getId().toString())
                    .param("motivo", "Intento de condonar sin ser del Consejo").with(csrf()).with(como(intruso)))
                    .andExpect(status().isForbidden());
            assertThat(auditoria.findByAccionOrderByFechaDesc(RegistroAuditoria.ACCESO_DENEGADO))
                    .anySatisfy(r -> {
                        assertThat(r.getUsuarioCorreo()).isEqualTo(intruso.getCorreo());
                        assertThat(r.getDetalle()).isEqualTo("POST /condonaciones");
                    });
        }

        BigDecimal interesesDespues = intereses.pendientesDeUnidad(u.getId()).stream()
                .map(InteresMora::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(interesesDespues).isEqualByComparingTo(interesesAntes);
    }
}
