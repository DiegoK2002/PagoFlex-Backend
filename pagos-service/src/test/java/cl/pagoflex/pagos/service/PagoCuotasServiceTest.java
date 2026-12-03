
package cl.pagoflex.pagos.service;

import cl.pagoflex.pagos.client.CompromisosClient;
import cl.pagoflex.pagos.client.UsuariosClient;
import cl.pagoflex.pagos.model.Pago;
import cl.pagoflex.pagos.repository.PagoRepository;

import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PagoCuotasServiceTest {

    private PagoRepository repositorio;
    private CompromisosClient compromisos;
    private UsuariosClient usuarios;
    private AutorizacionPagoService autorizacion;
    private PagoService servicio;

    private static final String CREDENCIALES = "Basic dGVzdA==";

    @BeforeEach
    void preparar() {
        repositorio = mock(PagoRepository.class);
        compromisos = mock(CompromisosClient.class);
        usuarios = mock(UsuariosClient.class);
        autorizacion = mock(AutorizacionPagoService.class);

        servicio = new PagoService(
                repositorio,
                compromisos,
                usuarios,
                autorizacion
        );

        when(usuarios.buscarPorId(7L))
                .thenReturn(new UsuariosClient.UsuarioResumen(7L, true));

        when(compromisos.buscarPorIdAutenticado(21L, CREDENCIALES))
                .thenReturn(new CompromisosClient.CompromisoResumen(
                        21L,
                        7L,
                        new BigDecimal("100000.00"),
                        "PENDIENTE",
                        true,
                        3
                ));

        when(compromisos.consultarCuota(21L, 1))
                .thenReturn(new CompromisosClient.CuotaResumen(
                        101L,
                        21L,
                        1,
                        new BigDecimal("33333.34"),
                        LocalDate.of(2027, 1, 15),
                        "PENDIENTE",
                        null
                ));

        when(repositorio.save(any(Pago.class)))
                .thenAnswer(invocacion -> {
                    Pago pago = invocacion.getArgument(0);
                    if (pago.getIdPago() == null) {
                        pago.setIdPago(301L);
                    }
                    return pago;
                });
    }

    private Pago crearPago(String monto) {
        Pago pago = new Pago();
        pago.setIdUsuario(7L);
        pago.setIdCompromiso(21L);
        pago.setNumeroCuota(1);
        pago.setMonto(new BigDecimal(monto));
        pago.setFechaPago(LocalDate.of(2026, 12, 3));
        pago.setMetodoPago("TRANSFERENCIA");
        pago.setReferenciaComprobante("PRUEBA-301");
        return pago;
    }

    @Test
    void registraYConfirmaPrimeraCuota() {
        when(compromisos.confirmarPagoCuota(21L, 1, 301L, 0L))
                .thenReturn(new CompromisosClient.CuotaResumen(
                        101L,
                        21L,
                        1,
                        new BigDecimal("33333.34"),
                        LocalDate.of(2027, 1, 15),
                        "PAGADO",
                        301L
                ));

        Pago resultado = servicio.registrar(
                crearPago("33333.34"),
                CREDENCIALES
        );

        assertEquals(301L, resultado.getIdPago());

assertEquals(0L, resultado.getVersionPlan());

        assertEquals(1, resultado.getNumeroCuota());
        assertEquals("CONFIRMADO", resultado.getEstadoSincronizacion());
        assertTrue(resultado.getActivo());

        verify(compromisos).confirmarPagoCuota(21L, 1, 301L, 0L);
        verify(compromisos, never()).marcarComoPagado(anyLong(), anyLong());
        verify(repositorio, times(2)).save(any(Pago.class));
    }

    @Test
    void rechazaImporteIncorrectoDeCuota() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> servicio.registrar(
                        crearPago("33333.33"),
                        CREDENCIALES
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verify(repositorio, never()).save(any(Pago.class));
        verify(compromisos, never())
                .confirmarPagoCuota(anyLong(), anyInt(), anyLong(), anyLong());
    }

    @Test
    void rechazaCuotaConPagoYaRegistrado() {
        when(repositorio.existsByIdCompromisoAndNumeroCuotaAndActivoTrue(
                21L, 1
        )).thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> servicio.registrar(
                        crearPago("33333.34"),
                        CREDENCIALES
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repositorio, never()).save(any(Pago.class));
    }

    @Test
    void rechazaPagoSiCompromisosRechazaLaCuota() {
        when(compromisos.confirmarPagoCuota(21L, 1, 301L, 0L))
                .thenThrow(mock(FeignException.Conflict.class));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> servicio.registrar(
                        crearPago("33333.34"),
                        CREDENCIALES
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repositorio, times(2)).save(any(Pago.class));
    }
}
