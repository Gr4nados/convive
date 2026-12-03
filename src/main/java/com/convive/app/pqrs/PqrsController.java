package com.convive.app.pqrs;

import java.time.Clock;
import java.time.Instant;

import org.springframework.http.HttpStatus;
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
import com.convive.app.acceso.UsuarioRepository;
import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;

import jakarta.validation.Valid;

/** HU-17: propietarios y residentes radican PQRS y consultan las suyas (RF-37). */
@Controller
@RequestMapping("/pqrs")
@Transactional
public class PqrsController {

    private final PqrsRepository pqrs;
    private final UsuarioRepository usuarios;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public PqrsController(PqrsRepository pqrs, UsuarioRepository usuarios, RegistroAuditoriaRepository auditoria,
            Clock clock) {
        this.pqrs = pqrs;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @GetMapping
    public String lista(@AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        modelo.addAttribute("solicitudes", pqrs.findByUsuarioIdOrderByCreadaEnDesc(usuario.getId()));
        return "pqrs/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model modelo) {
        modelo.addAttribute("pqrsForm", new PqrsForm());
        modelo.addAttribute("tipos", TipoPqrs.values());
        return "pqrs/form";
    }

    @PostMapping
    public String radicar(@AuthenticationPrincipal UsuarioDetalle usuario,
            @Valid @ModelAttribute("pqrsForm") PqrsForm formulario, BindingResult resultado, Model modelo,
            RedirectAttributes mensajes) {
        if (resultado.hasErrors()) {
            modelo.addAttribute("tipos", TipoPqrs.values());
            return "pqrs/form";
        }
        Pqrs creada = crear(usuario.getId(), usuario.getUsername(), formulario);
        mensajes.addFlashAttribute("exito", "Solicitud radicada con el número " + creada.getNumeroTexto());
        return "redirect:/pqrs/" + creada.getId();
    }

    /** RF-37 y regla de negocio 36: el numero consecutivo sale de la secuencia de la base de datos. */
    Pqrs crear(Long usuarioId, String correo, PqrsForm formulario) {
        Pqrs solicitud = new Pqrs();
        solicitud.setNumero(pqrs.siguienteNumero());
        solicitud.setTipo(formulario.getTipo());
        solicitud.setAsunto(formulario.getAsunto().trim());
        solicitud.setDescripcion(formulario.getDescripcion().trim());
        solicitud.setEstado(EstadoPqrs.RADICADA);
        solicitud.setUsuario(usuarios.getReferenceById(usuarioId));
        solicitud.setCreadaEn(Instant.now(clock));
        pqrs.save(solicitud);
        auditoria.save(RegistroAuditoria.de(correo, RegistroAuditoria.PQRS_RADICADA,
                solicitud.getNumeroTexto() + " (" + solicitud.getTipo() + ")", Instant.now(clock)));
        return solicitud;
    }

    /** Regla de negocio 37: cada persona solo ve sus propias solicitudes. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, @AuthenticationPrincipal UsuarioDetalle usuario, Model modelo) {
        Pqrs solicitud = pqrs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!solicitud.getUsuario().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        modelo.addAttribute("solicitud", solicitud);
        return "pqrs/detalle";
    }
}
