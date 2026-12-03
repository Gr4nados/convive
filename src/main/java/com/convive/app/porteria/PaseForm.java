package com.convive.app.porteria;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario para autorizar un visitante (HU-14). */
public class PaseForm {

    @NotNull(message = "Elige la unidad")
    private Long unidadId;

    @NotBlank(message = "El nombre del visitante es obligatorio")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String visitante;

    @NotNull(message = "La fecha de la visita es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaVisita;

    public Long getUnidadId() { return unidadId; }
    public void setUnidadId(Long unidadId) { this.unidadId = unidadId; }

    public String getVisitante() { return visitante; }
    public void setVisitante(String visitante) { this.visitante = visitante; }

    public LocalDate getFechaVisita() { return fechaVisita; }
    public void setFechaVisita(LocalDate fechaVisita) { this.fechaVisita = fechaVisita; }
}
