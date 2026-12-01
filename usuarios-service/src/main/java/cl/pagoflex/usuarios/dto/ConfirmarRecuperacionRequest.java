
package cl.pagoflex.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfirmarRecuperacionRequest(

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    String correo,

    @NotBlank(message = "El RUT es obligatorio")
    @Size(max = 20)
    String rut,

    @NotBlank(message = "El código es obligatorio")
    @Pattern(
        regexp = "\\d{6}",
        message = "El código debe contener 6 dígitos"
    )
    String codigo,

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, max = 72)
    String contrasenaNueva

) {
}
