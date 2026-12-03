package com.convive.app.pqrs;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;
import com.convive.app.comun.Notificador;
import com.convive.app.comun.ReglaNegocioException;

/** RF-38: el Administrador responde las PQRS; el Consejo solo las consulta. */
@Controller
@RequestMapping("/gestion-pqrs")
@Transactional
public class GestionPqrsController {

    private final PqrsRepository pqrs;
    private final Notificador notificador;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public GestionPqrsController(PqrsRepository pqrs, Notificador notificador,
            RegistroAuditoriaRepository auditoria, Clock clock) {
        this.pqrs = pqrs;
        this.notificador = notificador;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @GetMapping
    public String lista(@org.springframework.security.core.annotation.AuthenticationPrincipal com.convive.app.acceso.UsuarioDetalle usuario, Model modelo) {
        List<Pqrs> todas = pqrs.findAllByOrderByCreadaEnDesc();
        modelo.addAttribute("solicitudes", todas);
        modelo.addAttribute("puedeResponder", usuario.getRol() == com.convive.app.acceso.Rol.ADMINISTRADOR);
        modelo.addAttribute("sinResponder", todas.stream().filter(p -> !p.estaResuelta()).count());
        return "pqrs/gestion";
    }

    @PostMapping("/{id}/responder")
    public String responder(@PathVariable Long id, @RequestParam String respuesta, Principal principal,
            RedirectAttributes mensajes) {
        try {
            Pqrs solicitud = responderSolicitud(id, respuesta, principal.getName());
            mensajes.addFlashAttribute("exito", solicitud.getNumeroTexto() + " resuelta; se avisó al solicitante");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/gestion-pqrs";
    }

    /** RF-38 y regla de negocio 37: se responde una sola vez y se avisa por correo. */
    Pqrs responderSolicitud(Long id, String respuesta, String administrador) {
        Pqrs solicitud = pqrs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (solicitud.estaResuelta()) {
            throw new ReglaNegocioException(solicitud.getNumeroTexto() + " ya fue respondida");
        }
        String texto = respuesta == null ? "" : respuesta.trim();
        if (texto.length() < 5 || texto.length() > 2000) {
            throw new ReglaNegocioException("La respuesta debe tener entre 5 y 2000 caracteres");
        }
        solicitud.setRespuesta(texto);
        solicitud.setRespondidaPor(administrador);
        solicitud.setRespondidaEn(Instant.now(clock));
        solicitud.setEstado(EstadoPqrs.RESUELTA);
        pqrs.save(solicitud);
        auditoria.save(RegistroAuditoria.de(administrador, RegistroAuditoria.PQRS_RESPONDIDA,
                solicitud.getNumeroTexto(), Instant.now(clock)));
        notificador.enviar(List.of(solicitud.getUsuario().getCorreo()),
                "Respuesta a tu solicitud " + solicitud.getNumeroTexto(),
                "Hola, la administración respondió tu solicitud \"" + solicitud.getAsunto() + "\":\n\n" + texto
                        + "\n\nConvive");
        return solicitud;
    }
}
