package com.convive.app.pqrs;

import java.time.Instant;

import com.convive.app.acceso.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Peticion, queja, reclamo o sugerencia de un propietario o residente (RF-37, RF-38). */
@Entity
@Table(name = "pqrs")
public class Pqrs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoPqrs tipo;

    @Column(nullable = false, length = 120)
    private String asunto;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoPqrs estado;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    @Column(length = 2000)
    private String respuesta;

    @Column(name = "respondida_por")
    private String respondidaPor;

    @Column(name = "respondida_en")
    private Instant respondidaEn;

    public boolean estaResuelta() {
        return estado == EstadoPqrs.RESUELTA;
    }

    /** Numero con ceros a la izquierda, por ejemplo PQRS-000004. */
    public String getNumeroTexto() {
        return String.format("PQRS-%06d", numero);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getNumero() { return numero; }
    public void setNumero(Long numero) { this.numero = numero; }

    public TipoPqrs getTipo() { return tipo; }
    public void setTipo(TipoPqrs tipo) { this.tipo = tipo; }

    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public EstadoPqrs getEstado() { return estado; }
    public void setEstado(EstadoPqrs estado) { this.estado = estado; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Instant getCreadaEn() { return creadaEn; }
    public void setCreadaEn(Instant creadaEn) { this.creadaEn = creadaEn; }

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }

    public String getRespondidaPor() { return respondidaPor; }
    public void setRespondidaPor(String respondidaPor) { this.respondidaPor = respondidaPor; }

    public Instant getRespondidaEn() { return respondidaEn; }
    public void setRespondidaEn(Instant respondidaEn) { this.respondidaEn = respondidaEn; }
}
