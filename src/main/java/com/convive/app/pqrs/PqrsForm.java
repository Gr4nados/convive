package com.convive.app.pqrs;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario para radicar una PQRS (HU-17). */
public class PqrsForm {

    @NotNull(message = "Elige el tipo")
    private TipoPqrs tipo;

    @NotBlank(message = "El asunto es obligatorio")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String asunto;

    @NotBlank(message = "Cuéntanos qué pasó o qué necesitas")
    @Size(min = 10, max = 2000, message = "La descripción debe tener entre 10 y 2000 caracteres")
    private String descripcion;

    public TipoPqrs getTipo() { return tipo; }
    public void setTipo(TipoPqrs tipo) { this.tipo = tipo; }

    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
