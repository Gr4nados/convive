package com.convive.app.cartera;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A que cuota o interes se aplico una parte de un pago (RF-15). Tiene cuota o interes, nunca los dos. */
@Entity
@Table(name = "aplicacion_pago")
public class AplicacionPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "pago_id", nullable = false)
    private Pago pago;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cuota_id")
    private Cuota cuota;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "interes_id")
    private InteresMora interes;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    public boolean esInteres() {
        return interes != null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Pago getPago() { return pago; }
    public void setPago(Pago pago) { this.pago = pago; }

    public Cuota getCuota() { return cuota; }
    public void setCuota(Cuota cuota) { this.cuota = cuota; }

    public InteresMora getInteres() { return interes; }
    public void setInteres(InteresMora interes) { this.interes = interes; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
}
