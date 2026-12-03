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

/** Perdon de los intereses de mora de una unidad, aprobado por el Consejo (RF-29, CR-001). */
@Entity
@Table(name = "condonacion")
public class Condonacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private Unidad unidad;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, length = 500)
    private String motivo;

    @Column(name = "aprobada_por", nullable = false)
    private String aprobadaPor;

    @Column(nullable = false)
    private Instant fecha;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Unidad getUnidad() { return unidad; }
    public void setUnidad(Unidad unidad) { this.unidad = unidad; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getAprobadaPor() { return aprobadaPor; }
    public void setAprobadaPor(String aprobadaPor) { this.aprobadaPor = aprobadaPor; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }
}
