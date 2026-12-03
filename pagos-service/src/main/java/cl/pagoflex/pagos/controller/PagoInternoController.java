
package cl.pagoflex.pagos.controller;

import cl.pagoflex.pagos.repository.PagoRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/internal/pagos")
public class PagoInternoController {

    private final PagoRepository pagoRepository;
    private final byte[] claveInterna;

    public PagoInternoController(
            PagoRepository pagoRepository,
            @Value("${PAGOFLEX_INTERNAL_SECRET:}") String secreto
    ) {
        this.pagoRepository = pagoRepository;
        this.claveInterna = secreto.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping("/compromisos/{idCompromiso}/bloqueo-edicion")
    public boolean comprobarBloqueoEdicion(
            @PathVariable Long idCompromiso,
            @RequestHeader(
                    value = "X-PagoFlex-Internal-Secret",
                    required = false
            ) String claveRecibida
    ) {
        if (claveInterna.length < 32) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Autenticacion interna no configurada"
            );
        }

        if (claveRecibida == null ||
                !MessageDigest.isEqual(
                        claveInterna,
                        claveRecibida.getBytes(StandardCharsets.UTF_8)
                )) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Acceso interno no autorizado"
            );
        }

        if (idCompromiso == null || idCompromiso <= 0L) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de compromiso invalido"
            );
        }

        return pagoRepository.existenPagosQueBloqueanEdicion(
                idCompromiso
        );
    }
}
