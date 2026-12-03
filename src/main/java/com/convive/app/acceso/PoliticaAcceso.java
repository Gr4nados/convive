package com.convive.app.acceso;

import java.time.Duration;
import java.util.regex.Pattern;

/** Decisiones D-04 y D-05 de la especificacion (opciones propuestas, pendientes del PO). */
public final class PoliticaAcceso {

    /** D-05: cinco intentos fallidos bloquean el ingreso. */
    public static final int MAX_INTENTOS = 5;

    /** D-05: el bloqueo dura 15 minutos. */
    public static final Duration DURACION_BLOQUEO = Duration.ofMinutes(15);

    /** D-04: minimo 8 caracteres, con letras y numeros. */
    public static final Pattern CONTRASENA_VALIDA = Pattern.compile("^(?=.*\\p{L})(?=.*\\d).{8,100}$");

    public static final String MENSAJE_CONTRASENA =
            "La contraseña debe tener mínimo 8 caracteres, con letras y números";

    private PoliticaAcceso() {
    }
}
