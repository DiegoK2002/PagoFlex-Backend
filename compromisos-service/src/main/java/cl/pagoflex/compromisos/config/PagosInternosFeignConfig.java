
package cl.pagoflex.compromisos.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class PagosInternosFeignConfig {

    @Bean
    public RequestInterceptor autenticacionPagosInternos(
            @Value("${PAGOFLEX_INTERNAL_SECRET:}") String secretoInterno
    ) {
        return solicitud -> {
            if (secretoInterno.length() >= 32) {
                solicitud.header(
                        "X-PagoFlex-Internal-Secret",
                        secretoInterno
                );
            }
        };
    }
}
