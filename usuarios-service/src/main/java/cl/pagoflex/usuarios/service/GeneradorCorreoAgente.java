package cl.pagoflex.usuarios.service;

import cl.pagoflex.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;

@Service
public class GeneradorCorreoAgente {

    private final UsuarioRepository usuarioRepository;

    public GeneradorCorreoAgente(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public String generar(String nombres, String apellidos) {

        String nombre = normalizar(nombres.trim().split("\\s+")[0]);
        String apellido = normalizar(apellidos.trim().split("\\s+")[0]);

        if (nombre.isEmpty() || apellido.isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre y el apellido deben contener letras válidas"
            );
        }

        String base = nombre.substring(0, 1) + apellido;
        String correo = base + "@correo.ejemplo";

        int numero = 2;

        while (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            correo = base + numero + "@correo.ejemplo";
            numero++;
        }

        return correo;
    }

    private String normalizar(String texto) {

        String sinTildes = Normalizer.normalize(
                texto,
                Normalizer.Form.NFD
        ).replaceAll("\\p{M}", "");

        return sinTildes
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z]", "");
    }
}
