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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.unidades.Unidad;

/** El Contador consulta la mora y puede ejecutar el calculo del dia a mano (regla de negocio 29). */
@Controller
@RequestMapping("/mora")
@Transactional
public class MoraController {

    private final MoraProceso mora;
    private final InteresMoraRepository intereses;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public MoraController(MoraProceso mora, InteresMoraRepository intereses, RegistroAuditoriaRepository auditoria,
            Clock clock) {
        this.mora = mora;
        this.intereses = intereses;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /** Intereses pendientes de una unidad. */
    public record MoraUnidad(Unidad unidad, BigDecimal pendiente, int dias) {
    }

    @GetMapping
    public String ver(Model modelo) {
        Map<Long, MoraUnidad> porUnidad = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (InteresMora interes : intereses.pendientes()) {
            Unidad unidad = interes.getCuota().getUnidad();
            MoraUnidad actual = porUnidad.get(unidad.getId());
            BigDecimal suma = (actual == null ? BigDecimal.ZERO : actual.pendiente()).add(interes.getSaldo());
            porUnidad.put(unidad.getId(), new MoraUnidad(unidad, suma, (actual == null ? 0 : actual.dias()) + 1));
            total = total.add(interes.getSaldo());
        }
        List<MoraUnidad> filas = List.copyOf(porUnidad.values());
        modelo.addAttribute("filas", filas);
        modelo.addAttribute("total", total);
        modelo.addAttribute("tasa", mora.tasaActual());
        return "mora/lista";
    }

    /** RF-27: ejecutarlo varias veces el mismo dia no duplica intereses. */
    @PostMapping("/calcular")
    public String calcular(Principal principal, RedirectAttributes mensajes) {
        int nuevos = mora.causarHastaHoy();
        auditoria.save(RegistroAuditoria.de(principal.getName(), RegistroAuditoria.MORA_CALCULADA,
                nuevos + " intereses nuevos", Instant.now(clock)));
        mensajes.addFlashAttribute("exito", nuevos == 0
                ? "La mora de hoy ya estaba calculada"
                : "Se causaron " + nuevos + " intereses nuevos");
        return "redirect:/mora";
    }
}
