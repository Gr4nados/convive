package com.convive.app.comun;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.convive.app.auditoria.RegistroAuditoria;
import com.convive.app.auditoria.RegistroAuditoriaRepository;

/**
 * Envia los avisos por correo (RF-35, RF-38). Si no hay servidor SMTP configurado, el correo se escribe en el
 * registro de la aplicacion (D-26). Un fallo nunca deshace la operacion que lo pidio (RNF-18).
 */
@Component
public class Notificador {

    private static final Logger REGISTRO = LoggerFactory.getLogger(Notificador.class);

    private final ObjectProvider<JavaMailSender> correo;
    private final String servidor;
    private final String remitente;
    private final RegistroAuditoriaRepository auditoria;
    private final Clock clock;

    public Notificador(ObjectProvider<JavaMailSender> correo,
            @Value("${spring.mail.host:}") String servidor,
            @Value("${convive.correo.remitente:convive@localhost}") String remitente,
            RegistroAuditoriaRepository auditoria, Clock clock) {
        this.correo = correo;
        this.servidor = servidor;
        this.remitente = remitente;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /** Envia (o registra) un correo a cada destinatario. Devuelve cuantos se enviaron sin error. */
    public int enviar(Collection<String> destinatarios, String asunto, String texto) {
        int enviados = 0;
        for (String destino : destinatarios) {
            try {
                JavaMailSender emisor = correo.getIfAvailable();
                if (servidor.isBlank() || emisor == null) {
                    REGISTRO.info("Correo simulado para {} | {} | {}", destino, asunto, texto);
                } else {
                    SimpleMailMessage mensaje = new SimpleMailMessage();
                    mensaje.setFrom(remitente);
                    mensaje.setTo(destino);
                    mensaje.setSubject(asunto);
                    mensaje.setText(texto);
                    emisor.send(mensaje);
                }
                enviados++;
            } catch (RuntimeException e) {
                REGISTRO.warn("No se pudo enviar el correo a {}: {}", destino, e.getMessage());
                auditoria.save(RegistroAuditoria.de("sistema", RegistroAuditoria.CORREO_FALLIDO,
                        destino + ": " + asunto, Instant.now(clock)));
            }
        }
        return enviados;
    }
}
