package co.portafolio.citas.service;

import co.portafolio.citas.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EnviadorCorreo {

    private static final Logger log = LoggerFactory.getLogger(EnviadorCorreo.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;

    public EnviadorCorreo(ObjectProvider<JavaMailSender> mailSender, AppProperties props) {
        this.mailSender = mailSender;
        this.remitente = props.correoRemitente();
    }

    public boolean enviar(String para, String asunto, String cuerpo) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("[CORREO SIMULADO] Para: {} | Asunto: {}\n{}", para, asunto, cuerpo);
            return true;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(remitente);
            m.setTo(para);
            m.setSubject(asunto);
            m.setText(cuerpo);
            sender.send(m);
            return true;
        } catch (MailException e) {
            log.warn("No se pudo enviar el correo a {}: {}", para, e.getMessage());
            return false;
        }
    }
}
