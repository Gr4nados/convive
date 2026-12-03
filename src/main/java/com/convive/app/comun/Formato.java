package com.convive.app.comun;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Formato de Colombia para valores, fechas y horas (RNF-16): pesos como $ 1.234.567,00,
 * fechas dd/MM/yyyy y horas de 24 horas. Las plantillas lo usan como ${fmt.pesos(valor)}.
 */
@Component
public class Formato {

    private static final Locale COLOMBIA = Locale.of("es", "CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", COLOMBIA);

    private final Clock clock;

    public Formato(Clock clock) {
        this.clock = clock;
    }

    public String pesos(BigDecimal valor) {
        if (valor == null) {
            return "-";
        }
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(COLOMBIA);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        return "$ " + new DecimalFormat("#,##0.00", simbolos).format(valor);
    }

    public String fecha(LocalDate fecha) {
        return fecha == null ? "-" : FECHA.format(fecha);
    }

    public String hora(LocalTime hora) {
        return hora == null ? "-" : HORA.format(hora);
    }

    /** Fecha y hora de un instante, en la zona del reloj de la aplicacion (America/Bogota). */
    public String fechaHora(Instant instante) {
        if (instante == null) {
            return "-";
        }
        return DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(clock.getZone()).format(instante);
    }

    /** Mes de una cuota, por ejemplo "Noviembre de 2026". */
    public String mes(LocalDate periodo) {
        if (periodo == null) {
            return "-";
        }
        String texto = MES.format(periodo);
        return texto.substring(0, 1).toUpperCase(COLOMBIA) + texto.substring(1);
    }
}
