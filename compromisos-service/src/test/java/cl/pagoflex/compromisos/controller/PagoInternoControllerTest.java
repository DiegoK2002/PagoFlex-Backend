package cl.pagoflex.compromisos.controller;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.model.CuotaCompromiso;
import cl.pagoflex.compromisos.service.AutorizacionInternaService;
import cl.pagoflex.compromisos.service.CompromisoService;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PagoInternoControllerTest {

    @Test
    void delegaConfirmacionAlServicio() {
        CompromisoService servicio = mock(CompromisoService.class);
        AutorizacionInternaService seguridad =
                mock(AutorizacionInternaService.class);

        Compromiso compromiso = new Compromiso();
        compromiso.setEstado("PAGADO");

        when(servicio.marcarComoPagado(32L, 0L))
                .thenReturn(compromiso);

        PagoInternoController controlador =
                new PagoInternoController(servicio, seguridad);

        var respuesta = controlador.marcarComoPagado(
                32L,
                "clave-prueba",
                0L
        );

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(compromiso, respuesta.getBody());

        verify(seguridad).verificar("clave-prueba");
        verify(servicio).marcarComoPagado(32L, 0L);
    }

    @Test
    void permiteConsultarCuotaConAutorizacion() {
        CompromisoService servicio = mock(CompromisoService.class);
        AutorizacionInternaService seguridad =
                mock(AutorizacionInternaService.class);

        CuotaCompromiso cuota = new CuotaCompromiso();
        cuota.setNumeroCuota(1);
        cuota.setEstado("PENDIENTE");

        when(servicio.consultarCuota(32L, 1))
                .thenReturn(cuota);

        PagoInternoController controlador =
                new PagoInternoController(servicio, seguridad);

        var respuesta = controlador.consultarCuota(
                32L,
                1,
                "clave-prueba"
        );

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(cuota, respuesta.getBody());

        verify(seguridad).verificar("clave-prueba");
        verify(servicio).consultarCuota(32L, 1);
    }

    @Test
    void permiteConfirmarCuotaConAutorizacion() {
        CompromisoService servicio = mock(CompromisoService.class);
        AutorizacionInternaService seguridad =
                mock(AutorizacionInternaService.class);

        CuotaCompromiso cuota = new CuotaCompromiso();
        cuota.setNumeroCuota(1);
        cuota.setEstado("PAGADO");
        cuota.setIdPagoConfirmado(105L);

        when(servicio.pagarCuota(32L, 1, 105L, 0L))
                .thenReturn(cuota);

        PagoInternoController controlador =
                new PagoInternoController(servicio, seguridad);

        var respuesta = controlador.confirmarPagoCuota(
                32L,
                1,
                105L,
                "clave-prueba",
                0L
        );

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(cuota, respuesta.getBody());

        verify(seguridad).verificar("clave-prueba");
        verify(servicio).pagarCuota(32L, 1, 105L, 0L);
    }

    @Test
    void rechazaOperacionesSinAutorizacion() {
        CompromisoService servicio = mock(CompromisoService.class);
        AutorizacionInternaService seguridad =
                mock(AutorizacionInternaService.class);

        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .when(seguridad)
                .verificar(null);

        PagoInternoController controlador =
                new PagoInternoController(servicio, seguridad);

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                assertThrows(
                        ResponseStatusException.class,
                        () -> controlador.marcarComoPagado(
                                32L,
                                null,
                                0L
                        )
                ).getStatusCode()
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                assertThrows(
                        ResponseStatusException.class,
                        () -> controlador.consultarCuota(
                                32L,
                                1,
                                null
                        )
                ).getStatusCode()
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                assertThrows(
                        ResponseStatusException.class,
                        () -> controlador.confirmarPagoCuota(
                                32L,
                                1,
                                105L,
                                null,
                                0L
                        )
                ).getStatusCode()
        );

        verifyNoInteractions(servicio);
    }
}
