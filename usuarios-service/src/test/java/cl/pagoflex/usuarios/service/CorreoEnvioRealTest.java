
package cl.pagoflex.usuarios.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

class CorreoEnvioRealTest {

    @Test
    @EnabledIfSystemProperty(named = "pagoflex.smtp.test", matches = "true")
    void enviarCorreoDePrueba() throws IOException {

        Path archivo = Path.of("config", "pagoflex-mail.properties");

        if (Files.notExists(archivo)) {
            archivo = Path.of("usuarios-service", "config", "pagoflex-mail.properties");
        }

        Properties configuracion = new Properties();

        try (var lector = Files.newBufferedReader(archivo)) {
            configuracion.load(lector);
        }

        String usuario = configuracion.getProperty("spring.mail.username");
        String clave = configuracion.getProperty("spring.mail.password");
        String destinatario = configuracion.getProperty("pagoflex.mail.destinatario");

        if (usuario == null || usuario.isBlank()
                || clave == null || clave.isBlank()
                || destinatario == null || destinatario.isBlank()) {
            throw new IllegalStateException("Configuración de Gmail incompleta");
        }

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost("smtp.gmail.com");
        mailSender.setPort(587);
        mailSender.setUsername(usuario);
        mailSender.setPassword(clave);

        Properties propiedades = mailSender.getJavaMailProperties();

        propiedades.setProperty("mail.smtp.auth", "true");
        propiedades.setProperty("mail.smtp.starttls.enable", "true");
        propiedades.setProperty("mail.smtp.starttls.required", "true");
        propiedades.setProperty("mail.smtp.connectiontimeout", "5000");
        propiedades.setProperty("mail.smtp.timeout", "5000");
        propiedades.setProperty("mail.smtp.writetimeout", "5000");

        CorreoService servicio = new CorreoService(
                mailSender,
                usuario,
                destinatario
        );

        servicio.enviar(
                "PagoFlex - Prueba de correo",
                "El sistema de notificaciones de PagoFlex funciona correctamente."
        );
    }
}
