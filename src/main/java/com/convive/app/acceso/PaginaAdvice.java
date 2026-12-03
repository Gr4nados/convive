package com.convive.app.acceso;

import java.util.List;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.convive.app.comun.Formato;

import jakarta.servlet.http.HttpServletRequest;

/** Pone en todas las paginas el usuario actual y su menu segun el rol (RF-05). */
@ControllerAdvice
public class PaginaAdvice {

    private final Formato formato;

    public PaginaAdvice(Formato formato) {
        this.formato = formato;
    }

    /** Formato de pesos, fechas y horas para las plantillas (RNF-16). */
    @ModelAttribute("fmt")
    public Formato formato() {
        return formato;
    }

    @ModelAttribute("usuarioActual")
    public UsuarioDetalle usuarioActual() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && !(autenticacion instanceof AnonymousAuthenticationToken)
                && autenticacion.getPrincipal() instanceof UsuarioDetalle detalle) {
            return detalle;
        }
        return null;
    }

    /** Direccion actual, para resaltar la opcion activa del menu. */
    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest peticion) {
        return peticion.getRequestURI();
    }

    @ModelAttribute("menu")
    public List<OpcionMenu> menu() {
        UsuarioDetalle detalle = usuarioActual();
        return detalle == null ? List.of() : ReglasAcceso.menuPara(detalle.getRol());
    }
}
