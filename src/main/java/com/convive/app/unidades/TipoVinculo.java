package com.convive.app.unidades;

public enum TipoVinculo {
    PROPIETARIO("Propietario"),
    RESIDENTE("Residente");

    private final String etiqueta;

    TipoVinculo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
