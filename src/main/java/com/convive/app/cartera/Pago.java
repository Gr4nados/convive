package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.Instant;

import com.convive.app.unidades.Unidad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Pago registrado por el Contador para una unidad. No se edita ni se borra (regla de negocio 18). */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private Unidad unidad;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private Instant fecha;

    @Column(name = "registrado_por", nullable = false)
    private String registradoPor;

    /** Numero consecutivo del recibo, tomado de la secuencia recibo_seq (RNF-10). */
    @Column(name = "recibo_numero", nullable = false)
    private Long reciboNumero;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Unidad getUnidad() { return unidad; }
    public void setUnidad(Unidad unidad) { this.unidad = unidad; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }

    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }

    public Long getReciboNumero() { return reciboNumero; }
    public void setReciboNumero(Long reciboNumero) { this.reciboNumero = reciboNumero; }

    /** Numero del recibo con ceros a la izquierda, por ejemplo 000012. */
    public String getReciboTexto() {
        return String.format("%06d", reciboNumero);
    }
}
