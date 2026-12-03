package com.convive.app.cartera;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

import jakarta.validation.Valid;

/** HU-07: el Contador genera las cuotas ordinarias de cada mes segun el coeficiente (RF-13, RF-14). */
@Controller
@RequestMapping("/cuotas")
@Transactional
public class CuotaController {

    private static final BigDecimal CIEN = new BigDecimal("100");
    /** Regla de negocio 15: la cuota vence el dia 10 del mes al que corresponde (D-10). */
    private static final int DIA_DE_VENCIMIENTO = 10;

    private final GeneracionCuotasRepository generaciones;
    private final CuotaRepository cuotas;
    private final UnidadRepository unidades;
    private final VinculoRepository vinculos;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public CuotaController(GeneracionCuotasRepository generaciones, CuotaRepository cuotas,
            UnidadRepository unidades, VinculoRepository vinculos, RegistroAuditoriaRepository auditoria,
            Formato formato, Clock clock) {
        this.generaciones = generaciones;
        this.cuotas = cuotas;
        this.unidades = unidades;
        this.vinculos = vinculos;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    /** Una fila del listado: la generacion con su numero de cuotas y el total que suman. */
    public record FilaGeneracion(GeneracionCuotas generacion, int cantidad, BigDecimal total) {
    }

    @GetMapping
    public String lista(Model modelo) {
        GenerarCuotasForm formulario = new GenerarCuotasForm();
        formulario.setPeriodo(YearMonth.now(clock).toString());
        modelo.addAttribute("generarForm", formulario);
        cargarListado(modelo);
        return "cuotas/lista";
    }

    /** RF-13 y RF-14. */
    @PostMapping
    public String generar(@Valid @ModelAttribute("generarForm") GenerarCuotasForm formulario,
            BindingResult resultado, Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                LocalDate periodo = YearMonth.parse(formulario.getPeriodo()).atDay(1);
                if (generaciones.existsByPeriodo(periodo)) {
                    throw new ReglaNegocioException("periodo", "Ya se generaron las cuotas de " + formato.mes(periodo));
                }
                LocalDate hoy = LocalDate.now(clock);

                // Regla de negocio 14: solo reciben cuota las unidades activas con propietario activo
                Set<Long> conPropietario = new HashSet<>();
                for (Vinculo vinculo : vinculos.activosPorTipo(TipoVinculo.PROPIETARIO, hoy)) {
                    conPropietario.add(vinculo.getUnidad().getId());
                }
                List<String> omitidas = new ArrayList<>();
                List<Cuota> nuevas = new ArrayList<>();
                GeneracionCuotas generacion = new GeneracionCuotas();
                generacion.setPeriodo(periodo);
                generacion.setPresupuesto(formulario.getPresupuesto());
                generacion.setGeneradaPor(principal.getName());
                generacion.setGeneradaEn(Instant.now(clock));

                for (Unidad unidad : unidades.findByActivaTrueOrderByTorreAscNumeroAsc()) {
                    String nombre = "Torre " + unidad.getTorre() + " · " + unidad.getNumero();
                    if (!conPropietario.contains(unidad.getId())) {
                        omitidas.add(nombre + " (sin propietario)");
                        continue;
                    }
                    BigDecimal valor = calcularCuota(formulario.getPresupuesto(), unidad.getCoeficiente());
                    if (valor.signum() <= 0) {
                        omitidas.add(nombre + " (la cuota daría menos de un peso)");
                        continue;
                    }
                    Cuota cuota = new Cuota();
                    cuota.setGeneracion(generacion);
                    cuota.setUnidad(unidad);
                    cuota.setPeriodo(periodo);
                    cuota.setValor(valor);
                    cuota.setSaldo(valor);
                    cuota.setVence(periodo.withDayOfMonth(DIA_DE_VENCIMIENTO));
                    nuevas.add(cuota);
                }
                if (nuevas.isEmpty()) {
                    throw new ReglaNegocioException(
                            "Ninguna unidad puede recibir cuota: necesitan estar activas y tener un propietario activo");
                }

                generaciones.save(generacion);
                cuotas.saveAll(nuevas);
                auditoria.save(RegistroAuditoria.de(principal.getName(), RegistroAuditoria.CUOTAS_GENERADAS,
                        periodo.toString().substring(0, 7) + ": " + nuevas.size() + " cuotas, presupuesto "
                                + formulario.getPresupuesto().toPlainString(),
                        Instant.now(clock)));

                mensajes.addFlashAttribute("exito",
                        "Se generaron " + nuevas.size() + " cuotas de " + formato.mes(periodo));
                if (!omitidas.isEmpty()) {
                    mensajes.addFlashAttribute("aviso", "No recibieron cuota: " + String.join("; ", omitidas));
                }
                return "redirect:/cuotas/" + generacion.getId();
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        cargarListado(modelo);
        return "cuotas/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model modelo) {
        GeneracionCuotas generacion = generaciones.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Cuota> lista = cuotas.findByGeneracionIdOrderByUnidadTorreAscUnidadNumeroAsc(id);
        modelo.addAttribute("generacion", generacion);
        modelo.addAttribute("cuotas", lista);
        modelo.addAttribute("total", sumarValores(lista));
        modelo.addAttribute("hoy", LocalDate.now(clock));
        return "cuotas/detalle";
    }

    /** RF-13: cuota = presupuesto x coeficiente / 100, a pesos enteros, mitad hacia arriba (D-09). */
    BigDecimal calcularCuota(BigDecimal presupuesto, BigDecimal coeficiente) {
        return presupuesto.multiply(coeficiente).divide(CIEN, 0, RoundingMode.HALF_UP).setScale(2);
    }

    private void cargarListado(Model modelo) {
        List<FilaGeneracion> filas = new ArrayList<>();
        for (GeneracionCuotas generacion : generaciones.findAllByOrderByPeriodoDesc()) {
            List<Cuota> lista = cuotas.findByGeneracionIdOrderByUnidadTorreAscUnidadNumeroAsc(generacion.getId());
            filas.add(new FilaGeneracion(generacion, lista.size(), sumarValores(lista)));
        }
        modelo.addAttribute("filas", filas);
    }

    private static BigDecimal sumarValores(List<Cuota> lista) {
        BigDecimal total = BigDecimal.ZERO;
        for (Cuota cuota : lista) {
            total = total.add(cuota.getValor());
        }
        return total;
    }
}
