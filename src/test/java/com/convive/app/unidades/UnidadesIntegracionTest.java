package com.convive.app.unidades;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.convive.app.acceso.Rol;
import com.convive.app.acceso.Usuario;
import com.convive.app.acceso.UsuarioController;
import com.convive.app.acceso.UsuarioForm;
import com.convive.app.acceso.UsuarioRepository;
import com.convive.app.convivencia.ZonaComun;
import com.convive.app.convivencia.ZonaComunController;
import com.convive.app.convivencia.ZonaComunForm;
import com.convive.app.convivencia.ZonaComunRepository;

/** Pruebas contra PostgreSQL: comprueban que las consultas y las restricciones de las migraciones funcionan. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UnidadesIntegracionTest {

    @Autowired
    UnidadController unidadesControlador;
    @Autowired
    UsuarioController usuariosControlador;
    @Autowired
    ZonaComunController zonasControlador;
    @Autowired
    UnidadRepository unidades;
    @Autowired
    VinculoRepository vinculos;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    ZonaComunRepository zonas;

    private UnidadForm unidadForm(String torre, String numero, String coeficiente) {
        UnidadForm f = new UnidadForm();
        f.setTorre(torre);
        f.setNumero(numero);
        f.setCoeficiente(new BigDecimal(coeficiente));
        return f;
    }

    /** Registra la unidad por el controlador y devuelve el resultado de la validacion. */
    private BindingResult registrar(String torre, String numero, String coeficiente) {
        UnidadForm f = unidadForm(torre, numero, coeficiente);
        BindingResult resultado = new BeanPropertyBindingResult(f, "unidadForm");
        unidadesControlador.crear(f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());
        return resultado;
    }

    private Usuario usuario(String correo, Rol rol) {
        UsuarioForm f = new UsuarioForm();
        f.setNombre("Persona " + correo);
        f.setCorreo(correo);
        f.setRol(rol);
        f.setContrasena("clave1234");
        BindingResult resultado = new BeanPropertyBindingResult(f, "usuarioForm");
        usuariosControlador.crear(f, resultado, () -> "admin@convive.test", new ExtendedModelMap(),
                new RedirectAttributesModelMap());
        assertThat(resultado.hasErrors()).isFalse();
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
    }

    // RF-08 con la suma calculada por la base de datos
    @Test
    void laSumaDeCoeficientesNuncaSuperaElCienPorCiento() {
        assertThat(registrar("1", "101", "60.0000").hasErrors()).isFalse();
        assertThat(registrar("1", "102", "40.0000").hasErrors()).isFalse();

        BindingResult rechazo = registrar("1", "103", "0.0001");

        assertThat(rechazo.getFieldError("coeficiente").getDefaultMessage()).contains("100 %");
        assertThat(unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "103")).isEmpty();
    }

    @Test
    void alEditarUnaUnidadSuCoeficienteNoSeCuentaDosVeces() {
        registrar("1", "101", "60.0000");
        registrar("1", "102", "40.0000");
        Long id = unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("1", "101").orElseThrow().getId();

        UnidadForm f = unidadForm("1", "101", "60.0000");
        BindingResult resultado = new BeanPropertyBindingResult(f, "unidadForm");
        unidadesControlador.actualizar(id, f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(resultado.hasErrors()).isFalse();
    }

    // RF-09 y RF-10
    @Test
    void unaUnidadTienePropietarioActivoSoloDespuesDeAsociarlo() {
        registrar("2", "201", "1.5000");
        Unidad unidad = unidades.findByTorreIgnoreCaseAndNumeroIgnoreCase("2", "201").orElseThrow();
        ExtendedModelMap antes = new ExtendedModelMap();
        unidadesControlador.detalle(unidad.getId(), antes);
        assertThat(antes.get("tienePropietario")).isEqualTo(false);

        Usuario propietario = usuario("duenio@convive.test", Rol.PROPIETARIO);
        VinculoForm f = new VinculoForm();
        f.setUsuarioId(propietario.getId());
        f.setTipo(TipoVinculo.PROPIETARIO);
        f.setDesde(LocalDate.now());
        BindingResult resultado = new BeanPropertyBindingResult(f, "vinculoForm");
        unidadesControlador.asociar(unidad.getId(), f, resultado, new ExtendedModelMap(),
                new RedirectAttributesModelMap());
        assertThat(resultado.hasErrors()).isFalse();

        ExtendedModelMap despues = new ExtendedModelMap();
        unidadesControlador.detalle(unidad.getId(), despues);
        assertThat(despues.get("tienePropietario")).isEqualTo(true);
        assertThat(vinculos.activosDeUsuario(propietario.getId(), LocalDate.now())).hasSize(1);

        ExtendedModelMap listado = new ExtendedModelMap();
        unidadesControlador.lista(listado);
        @SuppressWarnings("unchecked")
        List<UnidadController.FilaUnidad> filas = (List<UnidadController.FilaUnidad>) listado.get("filas");
        assertThat(filas).anySatisfy(fila -> {
            assertThat(fila.unidad().getId()).isEqualTo(unidad.getId());
            assertThat(fila.propietarios()).containsExactly(propietario.getNombre());
        });

        Vinculo vinculo = vinculos.findByUnidadIdOrderByDesdeDesc(unidad.getId()).get(0);
        unidadesControlador.finalizar(unidad.getId(), vinculo.getId(), new RedirectAttributesModelMap());
        assertThat(vinculos.findByUnidadIdOrderByDesdeDesc(unidad.getId())).hasSize(1);
    }

    // RF-11 y RF-12
    @Test
    void laZonaComunGuardaSuTarifaOpcional() {
        ZonaComunForm f = new ZonaComunForm();
        f.setNombre("Zona de prueba");
        f.setHoraApertura(LocalTime.of(8, 0));
        f.setHoraCierre(LocalTime.of(22, 0));
        f.setAforo(30);
        f.setDuracionMaximaMin(180);
        f.setTarifa(new BigDecimal("75000.50"));
        BindingResult resultado = new BeanPropertyBindingResult(f, "zonaForm");

        zonasControlador.crear(f, resultado, new ExtendedModelMap(), new RedirectAttributesModelMap());

        assertThat(resultado.hasErrors()).isFalse();
        ZonaComun leida = zonas.findByNombreIgnoreCase("Zona de prueba").orElseThrow();
        assertThat(leida.getTarifa()).isEqualByComparingTo("75000.50");
        assertThat(leida.getHoraApertura()).isEqualTo(LocalTime.of(8, 0));
    }
}
