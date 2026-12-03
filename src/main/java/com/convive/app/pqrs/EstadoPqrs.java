package com.convive.app.pqrs;

public enum EstadoPqrs {
    RADICADA("Radicada"),
    RESUELTA("Resuelta");

    private final String etiqueta;

    EstadoPqrs(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
