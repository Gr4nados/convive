package com.convive.app.cartera;

import java.math.BigDecimal;
import java.time.LocalDate;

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

/** Cobro mensual de administracion de una unidad (RF-13). */
@Entity
@Table(name = "cuota")
public class Cuota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "generacion_id", nullable = false)
    private GeneracionCuotas generacion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private Unidad unidad;

    @Column(nullable = false)
    private LocalDate periodo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo;

    @Column(nullable = false)
    private LocalDate vence;

    /** Una cuota queda pagada cuando su saldo llega a 0 (regla de negocio 16). */
    public boolean estaPagada() {
        return saldo.signum() == 0;
    }

    /** Regla de negocio 19: saldo pendiente y fecha de vencimiento ya pasada. */
    public boolean estaVencida(LocalDate hoy) {
        return saldo.signum() > 0 && hoy.isAfter(vence);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public GeneracionCuotas getGeneracion() { return generacion; }
    public void setGeneracion(GeneracionCuotas generacion) { this.generacion = generacion; }

    public Unidad getUnidad() { return unidad; }
    public void setUnidad(Unidad unidad) { this.unidad = unidad; }

    public LocalDate getPeriodo() { return periodo; }
    public void setPeriodo(LocalDate periodo) { this.periodo = periodo; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }

    public LocalDate getVence() { return vence; }
    public void setVence(LocalDate vence) { this.vence = vence; }
}
