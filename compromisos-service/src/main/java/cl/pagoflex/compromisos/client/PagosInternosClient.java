
package cl.pagoflex.compromisos.client;

import cl.pagoflex.compromisos.config.PagosInternosFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "pagos-service",
        configuration = PagosInternosFeignConfig.class
)
public interface PagosInternosClient {

    @GetMapping("/internal/pagos/compromisos/{idCompromiso}/bloqueo-edicion")
    boolean existenPagosQueBloqueanEdicion(
            @PathVariable("idCompromiso") Long idCompromiso
    );
}
