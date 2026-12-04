package com.reservaya.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envía correos con SMTP si spring.mail.host está configurado.
 * Si no hay SMTP (desarrollo), escribe el mensaje en el log para poder probar el flujo.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String host;
    private final String remitente;

    public CorreoService(ObjectProvider<JavaMailSender> mailSender,
                         @Value("${spring.mail.host:}") String host,
                         @Value("${app.mail.from:no-reply@reservaya.com}") String remitente) {
        this.mailSender = mailSender;
        this.host = host;
        this.remitente = remitente;
    }

    public void enviar(String para, String asunto, String cuerpo) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (host.isBlank() || sender == null) {
            log.warn("SMTP no configurado. Correo para {} | {}\n{}", para, asunto, cuerpo);
            return;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(para);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            sender.send(mensaje);
        } catch (RuntimeException e) {
            // No se revela al cliente si el envío falló, para no filtrar qué correos existen.
            log.error("No se pudo enviar el correo a {}: {}", para, e.getMessage());
        }
    }
}
