package com.convive.app.porteria;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Formato;
import com.convive.app.comun.Notificador;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.TipoVinculo;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.UnidadRepository;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

import jakarta.validation.Valid;

/** HU-16: el Vigilante registra paquetes, avisa por correo y registra su entrega (RF-35, RF-36). */
@Controller
@RequestMapping("/paquetes")
@Transactional
public class PaqueteController {

    private final PaqueteRepository paquetes;
    private final UnidadRepository unidades;
    private final VinculoRepository vinculos;
    private final Notificador notificador;
    private final RegistroAuditoriaRepository auditoria;
    private final Formato formato;
    private final Clock clock;

    public PaqueteController(PaqueteRepository paquetes, UnidadRepository unidades, VinculoRepository vinculos,
            Notificador notificador, RegistroAuditoriaRepository auditoria, Formato formato, Clock clock) {
        this.paquetes = paquetes;
        this.unidades = unidades;
        this.vinculos = vinculos;
        this.notificador = notificador;
        this.auditoria = auditoria;
        this.formato = formato;
        this.clock = clock;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("paqueteForm", new PaqueteForm());
        cargar(modelo);
        return "paquetes/lista";
    }

    @PostMapping
    public String registrar(@Valid @ModelAttribute("paqueteForm") PaqueteForm formulario, BindingResult resultado,
            Principal principal, Model modelo, RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                int avisados = registrarPaquete(formulario, principal.getName());
                mensajes.addFlashAttribute("exito", "Paquete registrado. Se avisó a " + avisados
                        + (avisados == 1 ? " persona" : " personas") + " por correo.");
                return "redirect:/paquetes";
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        cargar(modelo);
        return "paquetes/lista";
    }

    /** RF-36: guarda fecha, hora y nombre de quien recibe. */
    @PostMapping("/{id}/entregar")
    public String entregar(@PathVariable Long id, @RequestParam String recibidoPor, Principal principal,
            RedirectAttributes mensajes) {
        try {
            entregarPaquete(id, recibidoPor, principal.getName());
            mensajes.addFlashAttribute("exito", "Entrega registrada");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/paquetes";
    }

    /** RF-35 y regla de negocio 34. Devuelve a cuantas personas se les aviso. */
    int registrarPaquete(PaqueteForm formulario, String vigilante) {
        Unidad unidad = unidades.findById(formulario.getUnidadId())
                .orElseThrow(() -> new ReglaNegocioException("unidadId", "La unidad elegida no existe"));
        Paquete paquete = new Paquete();
        paquete.setUnidad(unidad);
        paquete.setDescripcion(formulario.getDescripcion().trim());
        paquete.setRegistradoPor(vigilante);
        paquete.setRecibidoEn(Instant.now(clock));
        paquetes.save(paquete);
        auditoria.save(RegistroAuditoria.de(vigilante, RegistroAuditoria.PAQUETE_REGISTRADO,
                unidad.getTorre() + "-" + unidad.getNumero() + ": " + paquete.getDescripcion(), Instant.now(clock)));

        Set<String> correos = destinatarios(unidad);
        return notificador.enviar(correos, "Llegó un paquete para tu unidad",
                "Hola, llegó un paquete para la unidad " + unidad.getTorre() + " · " + unidad.getNumero() + " ("
                        + paquete.getDescripcion() + "). Recógelo en portería.\n\nConvive");
    }

    void entregarPaquete(Long id, String recibidoPor, String vigilante) {
        Paquete paquete = paquetes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (paquete.estaEntregado()) {
            throw new ReglaNegocioException("Este paquete ya fue entregado el " + formato.fechaHora(paquete.getEntregadoEn()));
        }
        if (recibidoPor == null || recibidoPor.isBlank()) {
            throw new ReglaNegocioException("Escribe el nombre de quien recibe el paquete");
        }
        paquete.setEntregadoEn(Instant.now(clock));
        paquete.setRecibidoPorNombre(recibidoPor.trim());
        paquetes.save(paquete);
        auditoria.save(RegistroAuditoria.de(vigilante, RegistroAuditoria.PAQUETE_ENTREGADO,
                "Paquete " + paquete.getId() + " recibido por " + paquete.getRecibidoPorNombre(), Instant.now(clock)));
    }

    /** Residentes activos de la unidad; si no hay ninguno, el propietario (D-24). */
    private Set<String> destinatarios(Unidad unidad) {
        LocalDate hoy = LocalDate.now(clock);
        List<Vinculo> activos = vinculos.findByUnidadIdOrderByDesdeDesc(unidad.getId()).stream()
                .filter(v -> v.estaActivo(hoy)).toList();
        Set<String> correos = new LinkedHashSet<>();
        activos.stream().filter(v -> v.getTipo() == TipoVinculo.RESIDENTE)
                .forEach(v -> correos.add(v.getUsuario().getCorreo()));
        if (correos.isEmpty()) {
            activos.stream().filter(v -> v.getTipo() == TipoVinculo.PROPIETARIO)
                    .forEach(v -> correos.add(v.getUsuario().getCorreo()));
        }
        return correos;
    }

    private void cargar(Model modelo) {
        modelo.addAttribute("unidades", unidades.findByActivaTrueOrderByTorreAscNumeroAsc());
        modelo.addAttribute("pendientes", paquetes.findByEntregadoEnIsNullOrderByRecibidoEnAsc());
        modelo.addAttribute("entregados", paquetes.findTop10ByEntregadoEnIsNotNullOrderByEntregadoEnDesc());
    }
}
