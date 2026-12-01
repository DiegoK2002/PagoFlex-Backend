package cl.pagoflex.usuarios.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class CorreoService {

    private final JavaMailSender mailSender;
    private final String remitente;
    private final String destinatario;

    public CorreoService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String remitente,
            @Value("${pagoflex.mail.destinatario}") String destinatario
    ) {
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.destinatario = destinatario;
    }

    public void enviar(String asunto, String mensaje) {

        if (remitente.isBlank() || destinatario.isBlank()) {
            throw new IllegalStateException(
                    "La configuración de correo está incompleta"
            );
        }

        SimpleMailMessage correo = new SimpleMailMessage();

        correo.setFrom(remitente);
        correo.setTo(destinatario);
        correo.setSubject(asunto);
        correo.setText(mensaje);

        mailSender.send(correo);
    }
}
