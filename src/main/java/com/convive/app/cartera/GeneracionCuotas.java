package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una generacion mensual de cuotas ordinarias: guarda el presupuesto y quien la hizo (RF-13, RF-14). */
@Entity
@Table(name = "generacion_cuotas")
public class GeneracionCuotas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Primer dia del mes al que corresponden las cuotas. */
    @Column(nullable = false)
    private LocalDate periodo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal presupuesto;

    @Column(name = "generada_por", nullable = false)
    private String generadaPor;

    @Column(name = "generada_en", nullable = false)
    private Instant generadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getPeriodo() { return periodo; }
    public void setPeriodo(LocalDate periodo) { this.periodo = periodo; }

    public BigDecimal getPresupuesto() { return presupuesto; }
    public void setPresupuesto(BigDecimal presupuesto) { this.presupuesto = presupuesto; }

    public String getGeneradaPor() { return generadaPor; }
    public void setGeneradaPor(String generadaPor) { this.generadaPor = generadaPor; }

    public Instant getGeneradaEn() { return generadaEn; }
    public void setGeneradaEn(Instant generadaEn) { this.generadaEn = generadaEn; }
}
