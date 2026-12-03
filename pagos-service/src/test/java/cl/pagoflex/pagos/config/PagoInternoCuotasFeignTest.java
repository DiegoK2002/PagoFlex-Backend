
package cl.pagoflex.pagos.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PagoInternoCuotasFeignTest {

    private static final String CLAVE = "a".repeat(32);

    private RequestTemplate prepararSolicitud(
            String metodo,
            String ruta,
            String clave
    ) {
        RequestInterceptor interceptor =
                new PagoInternoFeignConfig()
                        .autenticacionInternaFeign(clave);

        RequestTemplate solicitud = new RequestTemplate();
        solicitud.method(metodo);
        solicitud.uri(ruta);

        interceptor.apply(solicitud);

        return solicitud;
    }

    @Test
    void enviaClaveAlConsultarCuota() {
        RequestTemplate solicitud = prepararSolicitud(
                "GET",
                "/internal/compromisos/21/cuotas/1",
                CLAVE
        );

        assertTrue(
                solicitud.headers()
                        .get("X-PagoFlex-Internal-Secret")
                        .contains(CLAVE)
        );
    }

    @Test
    void enviaClaveAlConfirmarCuota() {
        RequestTemplate solicitud = prepararSolicitud(
                "POST",
                "/internal/compromisos/21/cuotas/1/pagos/301/confirmar",
                CLAVE
        );

        assertTrue(
                solicitud.headers()
                        .get("X-PagoFlex-Internal-Secret")
                        .contains(CLAVE)
        );
    }

    @Test
    void noEnviaClaveEnEndpointsPublicos() {
        RequestTemplate solicitud = prepararSolicitud(
                "GET",
                "/api/v1/compromisos/21",
                CLAVE
        );

        assertFalse(
                solicitud.headers()
                        .containsKey("X-PagoFlex-Internal-Secret")
        );
    }

    @Test
    void noEnviaClaveSiNoEstaConfigurada() {
        RequestTemplate solicitud = prepararSolicitud(
                "GET",
                "/internal/compromisos/21/cuotas/1",
                ""
        );

        assertFalse(
                solicitud.headers()
                        .containsKey("X-PagoFlex-Internal-Secret")
        );
    }
}
