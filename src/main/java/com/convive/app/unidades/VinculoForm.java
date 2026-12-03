package com.convive.app.unidades;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;

/** Formulario para asociar un propietario o residente a una unidad (HU-05). */
public class VinculoForm {

    @NotNull(message = "Elige una persona")
    private Long usuarioId;

    @NotNull(message = "Elige el tipo de vínculo")
    private TipoVinculo tipo;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public TipoVinculo getTipo() { return tipo; }
    public void setTipo(TipoVinculo tipo) { this.tipo = tipo; }

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
}
