package cl.pagoflex.compromisos.service;

import cl.pagoflex.compromisos.client.EmpresasClient;
import cl.pagoflex.compromisos.client.UsuariosClient;
import cl.pagoflex.compromisos.client.PagosInternosClient;
import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.model.CuotaCompromiso;
import cl.pagoflex.compromisos.repository.CompromisoRepository;
import cl.pagoflex.compromisos.repository.CuotaCompromisoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;


class CompromisoCuotasServiceTest {

    private CompromisoRepository compromisos;
    private CuotaCompromisoRepository cuotas;
    private EmpresasClient empresas;
    private UsuariosClient usuarios;
    private CompromisoService servicio;
    private PagosInternosClient pagosInternos;

    @BeforeEach
    void preparar() {
        compromisos = mock(CompromisoRepository.class);
        cuotas = mock(CuotaCompromisoRepository.class);
        empresas = mock(EmpresasClient.class);
        usuarios = mock(UsuariosClient.class);
        pagosInternos = mock(PagosInternosClient.class);

        servicio = new CompromisoService(
                compromisos,
                cuotas,
                empresas,      
                usuarios,
                pagosInternos

        );

        when(usuarios.buscarPorId(3L))
                .thenReturn(new UsuariosClient.UsuarioResumen(3L, true));

        when(empresas.buscarPorId(1L))
                .thenReturn(new EmpresasClient.EmpresaResumen(1L, true));

        when(compromisos.save(any(Compromiso.class)))
                .thenAnswer(invocacion -> {
                    Compromiso guardado = invocacion.getArgument(0);
                    guardado.setIdCompromiso(21L);
                    return guardado;
                });
    }

    private Compromiso solicitud(int cantidad) {
        Compromiso compromiso = new Compromiso();
        compromiso.setIdUsuario(3L);
        compromiso.setIdEmpresa(1L);
        compromiso.setNombre("Compra de prueba");
        compromiso.setMonto(new BigDecimal("100000.00"));
        compromiso.setFechaVencimiento(LocalDate.of(2027, 1, 15));
        compromiso.setTotalCuotas(cantidad);
        return compromiso;
    }

    @Test
    void pagoUnicoNoGuardaCuotas() {
        Compromiso guardado = servicio.registrar(solicitud(1));

        assertEquals(1, guardado.getTotalCuotas());
        assertEquals(21L, guardado.getIdCompromiso());

        verify(compromisos).save(any(Compromiso.class));
        verify(cuotas, never()).saveAll(any());
    }

    @Test
    void cincoCuotasSeGuardanCorrectamente() {
        AtomicReference<List<CuotaCompromiso>> registradas =
                new AtomicReference<>();

        when(cuotas.saveAll(any())).thenAnswer(invocacion -> {
            Iterable<CuotaCompromiso> lote =
                    invocacion.getArgument(0);

            List<CuotaCompromiso> lista = StreamSupport.stream(
                    lote.spliterator(),
                    false
            ).toList();

            registradas.set(lista);
            return lista;
        });

        Compromiso guardado = servicio.registrar(solicitud(5));

        assertEquals(5, guardado.getTotalCuotas());
        assertNotNull(registradas.get());
        assertEquals(5, registradas.get().size());

        for (int i = 0; i < 5; i++) {
            CuotaCompromiso cuota = registradas.get().get(i);

            assertEquals(21L, cuota.getIdCompromiso());
            assertEquals(i + 1, cuota.getNumeroCuota());
            assertEquals(new BigDecimal("20000.00"), cuota.getMonto());
            assertEquals(
                    LocalDate.of(2027, 1, 15).plusMonths(i),
                    cuota.getFechaVencimiento()
            );
            assertEquals("PENDIENTE", cuota.getEstado());
        }

        verify(compromisos).save(any(Compromiso.class));
        verify(cuotas).saveAll(any());
    }

    @Test
    void rechazaCeroCuotas() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> servicio.registrar(solicitud(0))
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(compromisos, cuotas);
    }

    @Test
    void rechazaMasDeDoceCuotas() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> servicio.registrar(solicitud(13))
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(compromisos, cuotas);
    }


@Test
void permitePagarPrimeraCuotaSinCompletarCompromiso() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(GeneradorCuotas.generar(compromiso));

    when(cuotas.confirmarCuotaConPago(21L, 1, 101L))
        .thenReturn(1);

    
    CuotaCompromiso resultado = servicio.pagarCuota(21L, 1, 101L, 0L);


    assertEquals(1, resultado.getNumeroCuota());
    assertEquals("PAGADO", resultado.getEstado());
    assertEquals("PENDIENTE", compromiso.getEstado());

    
    verify(cuotas).confirmarCuotaConPago(21L, 1, 101L);

    verify(compromisos, never()).save(any(Compromiso.class));
}

@Test
void impidePagarSegundaCuotaAntesDePrimera() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(GeneradorCuotas.generar(compromiso));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            
            () -> servicio.pagarCuota(21L, 2, 102L, 0L)

    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

    
    verify(cuotas, never())
            .confirmarCuotaConPago(any(), any(), any());

}

@Test
void ultimaCuotaCompletaElCompromiso() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    List<CuotaCompromiso> plan =
            GeneradorCuotas.generar(compromiso);

    plan.get(0).setEstado("PAGADO");
    plan.get(1).setEstado("PAGADO");

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(plan);

    
    when(cuotas.confirmarCuotaConPago(21L, 3, 103L))
            .thenReturn(1);


    
    
    CuotaCompromiso resultado = servicio.pagarCuota(21L, 3, 103L, 0L);



    assertEquals(3, resultado.getNumeroCuota());
    assertEquals("PAGADO", resultado.getEstado());
    assertEquals("PAGADO", compromiso.getEstado());

    
    verify(cuotas).confirmarCuotaConPago(21L, 3, 103L);

    verify(compromisos).save(compromiso);
}


@Test
void rechazaPagoDeCuotaYaPagada() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    List<CuotaCompromiso> plan =
            GeneradorCuotas.generar(compromiso);

    plan.get(0).setEstado("PAGADO");

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(plan);

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.pagarCuota(21L, 1, 104L, 0L)
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

    verify(cuotas, never())
            .confirmarCuotaConPago(any(), any(), any());
}

@Test
void rechazaCuotaSiExisteCompromisoAnteriorPendiente() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(compromisos.existeCompromisoAnteriorPendiente(
            3L,
            1L,
            LocalDate.of(2027, 1, 15),
            21L
    )).thenReturn(true);

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.pagarCuota(21L, 1, 104L, 0L)
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

    verify(cuotas, never())
            .confirmarCuotaConPago(any(), any(), any());
}


@Test
void repetirPagoConfirmadoNoModificaLaCuota() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PAGADO");
    compromiso.setActivo(true);

    CuotaCompromiso cuota = new CuotaCompromiso();
    cuota.setIdCompromiso(21L);
    cuota.setNumeroCuota(3);
    cuota.setEstado("PAGADO");
    cuota.setIdPagoConfirmado(105L);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdPagoConfirmado(105L))
            .thenReturn(Optional.of(cuota));

    CuotaCompromiso resultado =
            servicio.pagarCuota(21L, 3, 105L, 0L);

    assertSame(cuota, resultado);
    assertEquals("PAGADO", resultado.getEstado());
    assertEquals(105L, resultado.getIdPagoConfirmado());

    verify(cuotas, never())
            .confirmarCuotaConPago(any(), any(), any());

    verify(compromisos, never())
            .save(any(Compromiso.class));
}


@Test
void rechazaUtilizarMismoPagoEnOtraCuota() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    CuotaCompromiso cuotaConfirmada = new CuotaCompromiso();
    cuotaConfirmada.setIdCompromiso(21L);
    cuotaConfirmada.setNumeroCuota(1);
    cuotaConfirmada.setEstado("PAGADO");
    cuotaConfirmada.setIdPagoConfirmado(105L);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    when(cuotas.findByIdPagoConfirmado(105L))
            .thenReturn(Optional.of(cuotaConfirmada));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.pagarCuota(21L, 2, 105L, 0L)
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

    verify(cuotas, never())
            .confirmarCuotaConPago(any(), any(), any());
}



private Compromiso compromisoExistenteParaEdicion() {
    Compromiso existente = solicitud(3);
    existente.setIdCompromiso(21L);
    existente.setActivo(true);
    existente.setEstado("PENDIENTE");

    when(compromisos.buscarParaEdicion(21L))
            .thenReturn(Optional.of(existente));

    return existente;
}

@Test
void editarSinPagosRecalculaCuotas() {
    Compromiso existente = compromisoExistenteParaEdicion();
    existente.setVersionPlan(7L);

    List<CuotaCompromiso> anteriores =
            GeneradorCuotas.generar(existente);

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(anteriores);

    AtomicReference<List<CuotaCompromiso>> nuevas =
            new AtomicReference<>();

    when(cuotas.saveAll(any())).thenAnswer(invocacion -> {
        Iterable<CuotaCompromiso> lote =
                invocacion.getArgument(0);

        List<CuotaCompromiso> lista =
                StreamSupport.stream(
                        lote.spliterator(),
                        false
                ).toList();

        nuevas.set(lista);
        return lista;
    });

    Compromiso resultado =
            servicio.actualizar(21L, solicitud(5));

    assertEquals(5, resultado.getTotalCuotas());
    assertNotNull(nuevas.get());
    assertEquals(5, nuevas.get().size());
    assertEquals(
            new BigDecimal("20000.00"),
            nuevas.get().get(0).getMonto()
    );

    verify(cuotas).deleteAllInBatch(anteriores);
    verify(pagosInternos)
            .existenPagosQueBloqueanEdicion(21L);
}

@Test
void cuotaPagadaImpideModificarMonto() {
    Compromiso existente = compromisoExistenteParaEdicion();

    CuotaCompromiso pagada =
            GeneradorCuotas.generar(existente).get(0);

    pagada.setEstado("PAGADO");
    pagada.setIdPagoConfirmado(501L);

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(List.of(pagada));

    Compromiso cambios = solicitud(3);
    cambios.setMonto(new BigDecimal("150000.00"));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.actualizar(21L, cambios)
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    assertEquals(
            new BigDecimal("100000.00"),
            existente.getMonto()
    );

    verifyNoInteractions(pagosInternos);
    verify(cuotas, never()).deleteAllInBatch(any());
    verify(compromisos, never()).save(any());
}

@Test
void pagoPendienteImpideRecalcularCuotas() {
    Compromiso existente = compromisoExistenteParaEdicion();

    when(cuotas.findByIdCompromisoOrderByNumeroCuotaAsc(21L))
            .thenReturn(GeneradorCuotas.generar(existente));

    when(pagosInternos.existenPagosQueBloqueanEdicion(21L))
            .thenReturn(true);

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.actualizar(21L, solicitud(6))
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    assertEquals(3, existente.getTotalCuotas());

    verify(cuotas, never()).deleteAllInBatch(any());
    verify(compromisos, never()).save(any());
}

@Test
void permiteCambiarNombreConCuotaPagada() {
    
    Compromiso existente = compromisoExistenteParaEdicion();
    existente.setVersionPlan(7L);

    Compromiso cambios = solicitud(3);

    cambios.setNombre("  Nombre actualizado  ");

    Compromiso resultado =
            servicio.actualizar(21L, cambios);

    assertEquals("Nombre actualizado", resultado.getNombre());
    assertEquals(7L, resultado.getVersionPlan());
    assertEquals(3, resultado.getTotalCuotas());
    assertEquals(
            new BigDecimal("100000.00"),
            resultado.getMonto()
    );

    verify(compromisos).save(existente);
    verifyNoInteractions(pagosInternos);
    verify(cuotas, never()).deleteAllInBatch(any());
}




@Test
void rechazaPagoConVersionAnterior() {
    Compromiso compromiso = solicitud(3);
    compromiso.setIdCompromiso(21L);
    compromiso.setActivo(true);
    compromiso.setEstado("PENDIENTE");
    compromiso.setVersionPlan(2L);

    when(compromisos.buscarParaPagoDeCuota(21L))
            .thenReturn(Optional.of(compromiso));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> servicio.pagarCuota(21L, 1, 701L, 1L)
    );

    assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    verifyNoInteractions(cuotas);
    verify(compromisos, never()).save(any(Compromiso.class));
}

}
