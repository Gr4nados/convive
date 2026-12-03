package com.convive.app.cartera;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Formulario para generar las cuotas de un mes (HU-07). */
public class GenerarCuotasForm {

    /** Mes en formato aaaa-MM, como lo envia el campo de tipo "month". */
    @NotBlank(message = "Elige el mes")
    @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Elige un mes válido")
    private String periodo;

    @NotNull(message = "El presupuesto mensual es obligatorio")
    @DecimalMin(value = "0.01", message = "El presupuesto debe ser mayor que 0")
    @Digits(integer = 12, fraction = 2, message = "Usa máximo 2 decimales")
    private BigDecimal presupuesto;

    public String getPeriodo() { return periodo; }
    public void setPeriodo(String periodo) { this.periodo = periodo; }

    public BigDecimal getPresupuesto() { return presupuesto; }
    public void setPresupuesto(BigDecimal presupuesto) { this.presupuesto = presupuesto; }
}
