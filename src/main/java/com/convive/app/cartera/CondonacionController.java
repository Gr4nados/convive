package com.convive.app.cartera;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;

import jakarta.validation.Valid;

/** HU-13: el Consejo aprueba la condonacion de intereses de mora (RF-29, RF-30, CR-001). */
@Controller
@RequestMapping("/condonaciones")
@Transactional
public class CondonacionController {

    private final CondonacionRepository condonaciones;
    private final InteresMoraRepository intereses;
    private final UnidadRepository unidades;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public CondonacionController(CondonacionRepository condonaciones, InteresMoraRepository intereses,
            UnidadRepository unidades, RegistroAuditoriaRepository auditoria, Formato formato, Clock clock) {
        this.condonaciones = condonaciones;
        this.intereses = intereses;
        this.unidades = unidades;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    /** Unidad con intereses pendientes y cuanto suman. */
    public record Pendiente(Unidad unidad, BigDecimal valor) {
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("condonacionForm", new CondonacionForm());
        cargar(modelo);
        return "condonaciones/lista";
    }

    @PostMapping
    public String condonar(@Valid @ModelAttribute("condonacionForm") CondonacionForm formulario,
            BindingResult resultado, Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                BigDecimal valor = condonarIntereses(formulario.getUnidadId(), formulario.getMotivo().trim(),
                        principal.getName());
                mensajes.addFlashAttribute("exito", "Condonación aprobada por " + formato.pesos(valor));
                return "redirect:/condonaciones";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        cargar(modelo);
        return "condonaciones/lista";
    }

    /** RF-29 y regla de negocio 31: pone en cero todos los intereses pendientes de la unidad. */
    BigDecimal condonarIntereses(Long unidadId, String motivo, String aprobador) {
        Unidad unidad = unidades.findById(unidadId)
                .orElseThrow(() -> new ReglaNegocioException("unidadId", "La unidad elegida no existe"));
        List<InteresMora> pendientes = intereses.pendientesDeUnidad(unidadId);
        BigDecimal total = BigDecimal.ZERO;
        for (InteresMora interes : pendientes) {
            total = total.add(interes.getSaldo());
        }
        if (total.signum() == 0) {
            throw new ReglaNegocioException("unidadId", "Esta unidad no tiene intereses de mora pendientes");
        }
        for (InteresMora interes : pendientes) {
            interes.setSaldo(BigDecimal.ZERO.setScale(2));
            intereses.save(interes);
        }
        Condonacion condonacion = new Condonacion();
        condonacion.setUnidad(unidad);
        condonacion.setValor(total);
        condonacion.setMotivo(motivo);
        condonacion.setAprobadaPor(aprobador);
        condonacion.setFecha(Instant.now(clock));
        condonaciones.save(condonacion);
        auditoria.save(RegistroAuditoria.de(aprobador, RegistroAuditoria.INTERESES_CONDONADOS,
                "Unidad " + unidad.getTorre() + "-" + unidad.getNumero() + ", valor " + total.toPlainString(),
                Instant.now(clock)));
        return total;
    }

    private void cargar(Model modelo) {
        Map<Long, Pendiente> porUnidad = new LinkedHashMap<>();
        for (InteresMora interes : intereses.pendientes()) {
            Unidad unidad = interes.getCuota().getUnidad();
            Pendiente actual = porUnidad.get(unidad.getId());
            porUnidad.put(unidad.getId(), new Pendiente(unidad,
                    (actual == null ? BigDecimal.ZERO : actual.valor()).add(interes.getSaldo())));
        }
        modelo.addAttribute("pendientes", List.copyOf(porUnidad.values()));
        modelo.addAttribute("historial", condonaciones.findTop20ByOrderByFechaDesc());
    }
}
