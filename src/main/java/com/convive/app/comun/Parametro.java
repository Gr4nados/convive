package com.convive.app.comun;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Valor de configuracion del sistema (por ejemplo, la tasa de mora). */
@Entity
@Table(name = "parametro")
public class Parametro {

    public static final String TASA_MORA_MENSUAL = "tasa_mora_mensual";

    @Id
    @Column(length = 60)
    private String clave;

    @Column(nullable = false, length = 200)
    private String valor;

    public Parametro() {
    }

    public Parametro(String clave, String valor) {
        this.clave = clave;
        this.valor = valor;
    }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public String getValor() { return valor; }
    public void setValor(String valor) { this.valor = valor; }
}
