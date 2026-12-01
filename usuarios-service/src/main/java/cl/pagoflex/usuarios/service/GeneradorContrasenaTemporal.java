package cl.pagoflex.usuarios.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class GeneradorContrasenaTemporal {

    private static final String CARACTERES =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
            + "abcdefghijklmnopqrstuvwxyz"
            + "0123456789";

    private static final int LONGITUD = 20;

    private final SecureRandom random = new SecureRandom();

    public String generar() {

        StringBuilder contrasena = new StringBuilder(LONGITUD);

        for (int i = 0; i < LONGITUD; i++) {
            int indice = random.nextInt(CARACTERES.length());
            contrasena.append(CARACTERES.charAt(indice));
        }

        return contrasena.toString();
    }
}
