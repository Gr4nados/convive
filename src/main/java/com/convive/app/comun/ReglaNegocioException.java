package com.convive.app.comun;

import org.springframework.validation.BindingResult;

/** Se lanza cuando una regla de negocio de la especificacion impide una operacion. */
public class ReglaNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String campo;

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public String getCampo() {
        return campo;
    }

    /** Muestra el error en el formulario: en el campo si lo hay, o como error general. */
    public void registrarEn(BindingResult resultado) {
        if (campo != null) {
            resultado.rejectValue(campo, "regla", getMessage());
        } else {
            resultado.reject("regla", getMessage());
        }
    }
}
