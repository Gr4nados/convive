package com.convive.app.unidades;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario para registrar o editar una unidad (HU-04). */
public class UnidadForm {

    @NotBlank(message = "La torre es obligatoria")
    @Size(max = 20, message = "La torre no puede pasar de 20 caracteres")
    private String torre;

    @NotBlank(message = "El número es obligatorio")
    @Size(max = 20, message = "El número no puede pasar de 20 caracteres")
    private String numero;

    @NotNull(message = "El coeficiente es obligatorio")
    @DecimalMin(value = "0.0001", message = "El coeficiente debe ser mayor que 0")
    @DecimalMax(value = "100", message = "El coeficiente no puede superar el 100 %")
    @Digits(integer = 3, fraction = 4, message = "Usa máximo 4 decimales")
    private BigDecimal coeficiente;

    public String getTorre() { return torre; }
    public void setTorre(String torre) { this.torre = torre; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public BigDecimal getCoeficiente() { return coeficiente; }
    public void setCoeficiente(BigDecimal coeficiente) { this.coeficiente = coeficiente; }
}
