package com.convive.app.porteria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario para registrar un paquete (HU-16). */
public class PaqueteForm {

    @NotNull(message = "Elige la unidad")
    private Long unidadId;

    @NotBlank(message = "Describe el paquete")
    @Size(max = 200, message = "Máximo 200 caracteres")
    private String descripcion;

    public Long getUnidadId() { return unidadId; }
    public void setUnidadId(Long unidadId) { this.unidadId = unidadId; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
