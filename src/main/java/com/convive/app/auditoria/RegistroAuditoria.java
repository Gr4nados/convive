package com.convive.app.auditoria;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "auditoria")
public class RegistroAuditoria {

    public static final String ACCESO_DENEGADO = "ACCESO_DENEGADO";
    public static final String USUARIO_CREADO = "USUARIO_CREADO";
    public static final String USUARIO_EDITADO = "USUARIO_EDITADO";
    public static final String USUARIO_ACTIVADO = "USUARIO_ACTIVADO";
    public static final String USUARIO_DESACTIVADO = "USUARIO_DESACTIVADO";
    public static final String USUARIO_DESBLOQUEADO = "USUARIO_DESBLOQUEADO";
    public static final String CONTRASENA_RESTABLECIDA = "CONTRASENA_RESTABLECIDA";
    public static final String CUOTAS_GENERADAS = "CUOTAS_GENERADAS";
    public static final String PAGO_REGISTRADO = "PAGO_REGISTRADO";
    public static final String RESERVA_CREADA = "RESERVA_CREADA";
    public static final String RESERVA_CANCELADA = "RESERVA_CANCELADA";
    public static final String TASA_MORA_CAMBIADA = "TASA_MORA_CAMBIADA";
    public static final String MORA_CALCULADA = "MORA_CALCULADA";
    public static final String INTERESES_CONDONADOS = "INTERESES_CONDONADOS";
    public static final String VISITANTE_AUTORIZADO = "VISITANTE_AUTORIZADO";
    public static final String VISITANTE_INGRESO = "VISITANTE_INGRESO";
    public static final String PAQUETE_REGISTRADO = "PAQUETE_REGISTRADO";
    public static final String PAQUETE_ENTREGADO = "PAQUETE_ENTREGADO";
    public static final String PQRS_RADICADA = "PQRS_RADICADA";
    public static final String PQRS_RESPONDIDA = "PQRS_RESPONDIDA";
    public static final String CORREO_FALLIDO = "CORREO_FALLIDO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_correo")
    private String usuarioCorreo;

    @Column(nullable = false)
    private String accion;

    private String detalle;

    @Column(nullable = false)
    private Instant fecha;

    /** Arma un registro listo para guardar (RF-06, RNF-05). */
    public static RegistroAuditoria de(String usuarioCorreo, String accion, String detalle, Instant fecha) {
        RegistroAuditoria registro = new RegistroAuditoria();
        registro.setUsuarioCorreo(usuarioCorreo);
        registro.setAccion(accion);
        registro.setDetalle(detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle);
        registro.setFecha(fecha);
        return registro;
    }

    public Long getId() { return id; }

    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }

    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }
}
