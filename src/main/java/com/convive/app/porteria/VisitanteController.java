package com.convive.app.porteria;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import com.convive.app.acceso.UsuarioDetalle;
import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.ReglaNegocioException;
import com.convive.app.unidades.Unidad;
import com.convive.app.unidades.Vinculo;
import com.convive.app.unidades.VinculoRepository;

import jakarta.validation.Valid;

/** HU-14: propietarios y residentes autorizan visitantes y obtienen un pase con QR (RF-31, RF-32). */
@Controller
@RequestMapping("/visitantes")
@Transactional
public class VisitanteController {

    private final PaseRepository pases;
    private final VinculoRepository vinculos;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public VisitanteController(PaseRepository pases, VinculoRepository vinculos,
            RegistroAuditoriaRepository auditoria, Clock clock) {
        this.pases = pases;
        this.vinculos = vinculos;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @GetMapping
    public String lista(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        List<Long> ids = misUnidadIds(usuario);
        modelo.addAttribute("pases", ids.isEmpty() ? List.of()
                : pases.findByUnidadIdInOrderByFechaVisitaDescIdDesc(ids));
        modelo.addAttribute("hoy", LocalDate.now(clock));
        modelo.addAttribute("puedeAutorizar", !ids.isEmpty());
        return "visitantes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        PaseForm formulario = new PaseForm();
        formulario.setFechaVisita(LocalDate.now(clock));
        List<Unidad> mias = misUnidades(usuario);
        if (mias.size() == 1) {
            formulario.setUnidadId(mias.get(0).getId());
        }
        modelo.addAttribute("paseForm", formulario);
        modelo.addAttribute("unidades", mias);
        return "visitantes/form";
    }

    /** RF-31 y RF-32. */
    @PostMapping
    public String autorizar(@AuthenticationPrincipal UsuarioDetalle usuario,
            @Valid @ModelAttribute("paseForm") PaseForm formulario, BindingResult resultado, Model modelo,
            RedirectAttributes mensajes) {
        if (!resultado.hasErrors()) {
            try {
                PaseVisitante pase = crear(usuario, formulario);
                mensajes.addFlashAttribute("exito", "Visitante autorizado. Comparte el código QR del pase.");
                return "redirect:/visitantes/" + pase.getId();
            } catch (ReglaNegocioException e) {
                e.registrarEn(resultado);
            }
        }
        modelo.addAttribute("unidades", misUnidades(usuario));
        return "visitantes/form";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        modelo.addAttribute("pase", propio(id, usuario));
        modelo.addAttribute("hoy", LocalDate.now(clock));
        return "visitantes/detalle";
    }

    /** Imagen del codigo QR del pase. */
    @GetMapping(value = "/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario) {
        PaseVisitante pase = propio(id, usuario);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG).body(QrGenerador.png(pase.getCodigo(), 280));
    }

    PaseVisitante crear(UsuarioDetalle usuario, PaseForm formulario) {
        Unidad unidad = misUnidades(usuario).stream().filter(u -> u.getId().equals(formulario.getUnidadId()))
                .findFirst().orElseThrow(() -> new ReglaNegocioException("unidadId",
                        "Solo puedes autorizar visitantes para tus unidades"));
        LocalDate hoy = LocalDate.now(clock);
        if (formulario.getFechaVisita().isBefore(hoy)) {
            throw new ReglaNegocioException("fechaVisita", "La fecha de la visita no puede ser anterior a hoy");
        }
        PaseVisitante pase = new PaseVisitante();
        pase.setCodigo(UUID.randomUUID().toString());
        pase.setUnidad(unidad);
        pase.setVisitante(formulario.getVisitante().trim());
        pase.setFechaVisita(formulario.getFechaVisita());
        pase.setCreadoPor(usuario.getUsername());
        pase.setCreadoEn(Instant.now(clock));
        pases.save(pase);
        auditoria.save(RegistroAuditoria.de(usuario.getUsername(), RegistroAuditoria.VISITANTE_AUTORIZADO,
                pase.getVisitante() + " -> " + unidad.getTorre() + "-" + unidad.getNumero() + " el "
                        + pase.getFechaVisita(), Instant.now(clock)));
        return pase;
    }

    private PaseVisitante propio(Long id, UsuarioDetalle usuario) {
        PaseVisitante pase = pases.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!misUnidadIds(usuario).contains(pase.getUnidad().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return pase;
    }

    private List<Unidad> misUnidades(UsuarioDetalle usuario) {
        return vinculos.activosDeUsuario(usuario.getId(), LocalDate.now(clock)).stream().map(Vinculo::getUnidad)
                .distinct().toList();
    }

    private List<Long> misUnidadIds(UsuarioDetalle usuario) {
        return misUnidades(usuario).stream().map(Unidad::getId).toList();
    }
}
