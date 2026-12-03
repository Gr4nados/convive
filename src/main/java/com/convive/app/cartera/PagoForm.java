package com.convive.app.cartera;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/** Formulario para registrar un pago (HU-08). */
public class PagoForm {

    @NotNull(message = "Elige la unidad")
    private Long unidadId;

    // RF-17: un valor en cero o negativo se rechaza
    @NotNull(message = "El valor del pago es obligatorio")
    @DecimalMin(value = "0.01", message = "El valor del pago debe ser mayor que 0")
    @Digits(integer = 12, fraction = 2, message = "Usa máximo 2 decimales")
    private BigDecimal valor;

    public Long getUnidadId() { return unidadId; }
    public void setUnidadId(Long unidadId) { this.unidadId = unidadId; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
}
