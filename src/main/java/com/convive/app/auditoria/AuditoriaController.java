package com.convive.app.auditoria;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** RF-39: el Revisor Fiscal consulta la bitacora, solo lectura (regla de negocio 38). */
@Controller
@Transactional(readOnly = true)
public class AuditoriaController {

    static final int LIMITE = 200;

    private final RegistroAuditoriaRepository registros;
    private final Clock clock;

    public AuditoriaController(RegistroAuditoriaRepository registros, Clock clock) {
        this.registros = registros;
        this.clock = clock;
    }

    @GetMapping("/auditoria")
    public String consultar(@RequestParam(defaultValue = "") String usuario,
            @RequestParam(defaultValue = "") String accion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model modelo) {
        ZoneId zona = clock.getZone();
        Instant inicio = desde == null ? Instant.EPOCH : desde.atStartOfDay(zona).toInstant();
        Instant fin = hasta == null ? Instant.parse("2999-01-01T00:00:00Z")
                : hasta.plusDays(1).atStartOfDay(zona).toInstant();
        List<RegistroAuditoria> lista = registros.buscar(usuario.trim(), accion.trim(), inicio, fin,
                PageRequest.of(0, LIMITE));
        modelo.addAttribute("registros", lista);
        modelo.addAttribute("limite", LIMITE);
        modelo.addAttribute("usuario", usuario);
        modelo.addAttribute("accion", accion);
        modelo.addAttribute("desde", desde);
        modelo.addAttribute("hasta", hasta);
        return "auditoria/lista";
    }
}
