package cl.pagoflex.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActivarContrasenaRequest(
        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 8, max = 72)
        String contrasenaNueva
) {
}
