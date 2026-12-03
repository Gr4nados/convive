package com.convive.app.acceso;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** RF-06: rechaza la accion no permitida y la deja registrada en la auditoria. */
@Component
public class ManejadorAccesoDenegado implements AccessDeniedHandler {

    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public ManejadorAccesoDenegado(RegistroAuditoriaRepository auditoria, Clock clock) {
        this.auditoria = auditoria;
        this.clock = clock;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException excepcion) throws IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        String quien = autenticacion != null ? autenticacion.getName() : "anonimo";
        auditoria.save(RegistroAuditoria.de(quien, RegistroAuditoria.ACCESO_DENEGADO,
                request.getMethod() + " " + request.getRequestURI(), Instant.now(clock)));
        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}
