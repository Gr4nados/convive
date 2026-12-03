package com.convive.app.convivencia;

import java.math.BigDecimal;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario para registrar o editar una zona comun (HU-06). */
public class ZonaComunForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80, message = "El nombre no puede pasar de 80 caracteres")
    private String nombre;

    @NotNull(message = "La hora de apertura es obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaApertura;

    @NotNull(message = "La hora de cierre es obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaCierre;

    @NotNull(message = "El aforo es obligatorio")
    @Min(value = 1, message = "El aforo debe ser de al menos 1 persona")
    private Integer aforo;

    @NotNull(message = "La duración máxima es obligatoria")
    @Min(value = 1, message = "La duración máxima debe ser de al menos 1 minuto")
    private Integer duracionMaximaMin;

    @DecimalMin(value = "0", message = "La tarifa no puede ser negativa")
    @Digits(integer = 10, fraction = 2, message = "Usa máximo 2 decimales")
    private BigDecimal tarifa;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public LocalTime getHoraApertura() { return horaApertura; }
    public void setHoraApertura(LocalTime horaApertura) { this.horaApertura = horaApertura; }

    public LocalTime getHoraCierre() { return horaCierre; }
    public void setHoraCierre(LocalTime horaCierre) { this.horaCierre = horaCierre; }

    public Integer getAforo() { return aforo; }
    public void setAforo(Integer aforo) { this.aforo = aforo; }

    public Integer getDuracionMaximaMin() { return duracionMaximaMin; }
    public void setDuracionMaximaMin(Integer duracionMaximaMin) { this.duracionMaximaMin = duracionMaximaMin; }

    public BigDecimal getTarifa() { return tarifa; }
    public void setTarifa(BigDecimal tarifa) { this.tarifa = tarifa; }
}
