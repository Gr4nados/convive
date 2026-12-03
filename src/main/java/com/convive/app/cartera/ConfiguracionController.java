package com.convive.app.cartera;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Clock;
import java.time.Instant;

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
import com.convive.app.comun.Parametro;
import com.convive.app.comun.ParametroRepository;
import com.convive.app.comun.ReglaNegocioException;

import jakarta.validation.Valid;

/** El Administrador configura la tasa de mora mensual (RF-26, regla de negocio 26, D-18). */
@Controller
@RequestMapping("/configuracion")
@Transactional
public class ConfiguracionController {

    static final BigDecimal TASA_MAXIMA = new BigDecimal("10");

    private final ParametroRepository parametros;
    private final MoraProceso mora;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public ConfiguracionController(ParametroRepository parametros, MoraProceso mora,
            RegistroAuditoriaRepository auditoria, Clock clock) {
        this.parametros = parametros;
        this.mora = mora;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @GetMapping
    public String ver(Model modelo) {
        TasaForm formulario = new TasaForm();
        formulario.setTasa(mora.tasaActual());
        modelo.addAttribute("tasaForm", formulario);
        return "configuracion/tasa";
    }

    @PostMapping
    public String guardar(@Valid @ModelAttribute("tasaForm") TasaForm formulario, BindingResult resultado,
            Principal principal, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                BigDecimal tasa = formulario.getTasa();
                if (tasa.compareTo(BigDecimal.ZERO) <= 0 || tasa.compareTo(TASA_MAXIMA) > 0) {
                    throw new ReglaNegocioException("tasa", "La tasa debe ser mayor que 0 y no superar 10 %");
                }
                BigDecimal anterior = mora.tasaActual();
                parametros.save(new Parametro(Parametro.TASA_MORA_MENSUAL, tasa.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()));
                auditoria.save(RegistroAuditoria.de(principal.getName(), RegistroAuditoria.TASA_MORA_CAMBIADA,
                        anterior.toPlainString() + " -> " + tasa.toPlainString(), Instant.now(clock)));
                mensajes.addFlashAttribute("exito", "Tasa de mora actualizada");
                return "redirect:/configuracion";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        return "configuracion/tasa";
    }

    /** Formulario de la tasa. */
    public static class TasaForm {

        @jakarta.validation.constraints.NotNull(message = "La tasa es obligatoria")
        @jakarta.validation.constraints.Digits(integer = 2, fraction = 2, message = "Usa máximo 2 decimales")
        private BigDecimal tasa;

        public BigDecimal getTasa() { return tasa; }
        public void setTasa(BigDecimal tasa) { this.tasa = tasa; }
    }
}
