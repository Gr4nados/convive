package com.convive.app.acceso;

import java.util.Collection;
import java.util.Optional;

import org.springframework.security.core.GrantedAuthority;

/** Los 7 roles del sistema. Cada usuario tiene exactamente uno (regla de negocio 2). */
public enum Rol {
    ADMINISTRADOR("Administrador"),
    CONTADOR("Contador"),
    PROPIETARIO("Propietario"),
    RESIDENTE("Residente"),
    VIGILANTE("Vigilante"),
    CONSEJO("Miembro del Consejo"),
    REVISOR_FISCAL("Revisor fiscal");

    private static final String PREFIJO = "ROLE_";

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String autoridad() {
        return PREFIJO + name();
    }

    public static Optional<Rol> desde(Collection<? extends GrantedAuthority> autoridades) {
        for (GrantedAuthority autoridad : autoridades) {
            String texto = autoridad.getAuthority();
            if (texto != null && texto.startsWith(PREFIJO)) {
                try {
                    return Optional.of(Rol.valueOf(texto.substring(PREFIJO.length())));
                } catch (IllegalArgumentException e) {
                    // no es uno de nuestros roles: se ignora
                }
            }
        }
        return Optional.empty();
    }
}
