package com.convive.app.porteria;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.ReglaNegocioException;

/** HU-15: el Vigilante verifica el pase de un visitante y registra su ingreso (RF-33, RF-34). */
@Controller
@RequestMapping("/porteria")
@Transactional
public class PorteriaController {

    private final PaseRepository pases;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public PorteriaController(PaseRepository pases, RegistroAuditoriaRepository auditoria, Formato formato,
            Clock clock) {
        this.pases = pases;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    @GetMapping
    public String ver(Model modelo) {
        LocalDate hoy = LocalDate.now(clock);
        modelo.addAttribute("pases", pases.findByFechaVisitaOrderByIdDesc(hoy));
        modelo.addAttribute("hoy", hoy);
        return "porteria/pases";
    }

    @PostMapping("/verificar")
    public String verificar(@RequestParam String codigo, Principal principal, RedirectAttributes mensajes) {
        try {
            PaseVisitante pase = registrarIngreso(codigo, principal.getName());
            mensajes.addFlashAttribute("exito", "Ingreso registrado: " + pase.getVisitante() + " va a la unidad "
                    + pase.getUnidad().getTorre() + " · " + pase.getUnidad().getNumero());
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/porteria";
    }

    /** RF-33 y RF-34, reglas de negocio 32 y 33. */
    PaseVisitante registrarIngreso(String codigo, String vigilante) {
        String limpio = codigo == null ? "" : codigo.trim();
        PaseVisitante pase = pases.findByCodigo(limpio)
                .orElseThrow(() -> new ReglaNegocioException("Código no reconocido: el pase no existe"));
        LocalDate hoy = LocalDate.now(clock);
        if (pase.estaUsado()) {
            throw new ReglaNegocioException("El pase ya fue usado el " + formato.fechaHora(pase.getIngresoEn()));
        }
        if (pase.getFechaVisita().isBefore(hoy)) {
            throw new ReglaNegocioException("El pase está vencido: era para el " + formato.fecha(pase.getFechaVisita()));
        }
        if (pase.getFechaVisita().isAfter(hoy)) {
            throw new ReglaNegocioException("El pase todavía no es válido: es para el "
                    + formato.fecha(pase.getFechaVisita()));
        }
        pase.setIngresoEn(Instant.now(clock));
        pases.save(pase);
        auditoria.save(RegistroAuditoria.de(vigilante, RegistroAuditoria.VISITANTE_INGRESO,
                pase.getVisitante() + " -> " + pase.getUnidad().getTorre() + "-" + pase.getUnidad().getNumero(),
                Instant.now(clock)));
        return pase;
    }
}
