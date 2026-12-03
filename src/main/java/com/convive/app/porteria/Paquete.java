package com.convive.app.porteria;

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

/** Paquete que llego a portería para una unidad (RF-35, RF-36). */
@Entity
@Table(name = "paquete")
public class Paquete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private Unidad unidad;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(name = "registrado_por", nullable = false)
    private String registradoPor;

    @Column(name = "recibido_en", nullable = false)
    private Instant recibidoEn;

    @Column(name = "entregado_en")
    private Instant entregadoEn;

    @Column(name = "recibido_por_nombre", length = 120)
    private String recibidoPorNombre;

    public boolean estaEntregado() {
        return entregadoEn != null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Unidad getUnidad() { return unidad; }
    public void setUnidad(Unidad unidad) { this.unidad = unidad; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(String registradoPor) { this.registradoPor = registradoPor; }

    public Instant getRecibidoEn() { return recibidoEn; }
    public void setRecibidoEn(Instant recibidoEn) { this.recibidoEn = recibidoEn; }

    public Instant getEntregadoEn() { return entregadoEn; }
    public void setEntregadoEn(Instant entregadoEn) { this.entregadoEn = entregadoEn; }

    public String getRecibidoPorNombre() { return recibidoPorNombre; }
    public void setRecibidoPorNombre(String recibidoPorNombre) { this.recibidoPorNombre = recibidoPorNombre; }
}
