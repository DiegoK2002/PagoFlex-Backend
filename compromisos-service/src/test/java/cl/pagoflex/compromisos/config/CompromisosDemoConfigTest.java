package cl.pagoflex.compromisos.config;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.repository.CompromisoRepository;
import cl.pagoflex.compromisos.service.CompromisoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

class CompromisosDemoConfigTest {

    private final CompromisoRepository repository = mock(CompromisoRepository.class);
    private final CompromisoService servicio = mock(CompromisoService.class);
    private CompromisosDemoConfig config;
    private MockRestServiceServer servidor;

    private static final String USUARIOS = "http://localhost:8081/api/v1/usuarios";
    private static final String EMPRESAS = "http://localhost:8082/api/v1/empresas";
    private static final String USUARIO_JSON = """
            [{"idUsuario":9,"correo":"otro@ejemplo.cl"},
             {"idUsuario":41,"correo":"crojas@correo.ejemplo"}]
            """;
    private static final String EMPRESAS_JSON = """
            [{"idEmpresa":1,"nombre":"Aguas Cordillera"},
             {"idEmpresa":2,"nombre":"Energía Metropolitana"},
             {"idEmpresa":3,"nombre":"Conecta Hogar Fibra"},
             {"idEmpresa":4,"nombre":"Comercial Los Robles"},
             {"idEmpresa":5,"nombre":"Servicios Residenciales Los Aromos"}]
            """;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        config = new CompromisosDemoConfig(repository, servicio);
        ReflectionTestUtils.setField(config, "http", builder.build());
    }

    private void responder(String url, String json) {
        servidor.expect(requestTo(url)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void responderDatos() {
        responder(USUARIOS, USUARIO_JSON);
        responder(EMPRESAS, EMPRESAS_JSON);
    }

    @Test
    void creaVeinticincoCompromisosYGeneraCincoPlanesSinDuplicarlos() {
        when(repository.count()).thenReturn(0L);
        when(repository.findByIdUsuario(41L)).thenReturn(List.of());
        responderDatos();
        responderDatos();

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<Compromiso>> lote =
                ArgumentCaptor.forClass((Class<Iterable<Compromiso>>) (Class<?>) Iterable.class);
        verify(repository).saveAll(lote.capture());
        List<Compromiso> datos = new ArrayList<>();
        lote.getValue().forEach(datos::add);
        assertEquals(25, datos.size());
        assertEquals("PAGADO", datos.get(0).getEstado());
        assertEquals("PENDIENTE", datos.get(5).getEstado());
        assertEquals("EN_REVISION", datos.get(15).getEstado());
        assertEquals("ANULADO", datos.get(20).getEstado());
        assertEquals("Boleta de agua potable - domicilio", datos.get(0).getNombre());
        assertEquals(0, new BigDecimal("27250").compareTo(datos.get(0).getMonto()));
        assertTrue(datos.get(0).getFechaVencimiento().isBefore(LocalDate.now()));
        assertTrue(datos.get(10).getFechaVencimiento().isAfter(LocalDate.now()));

        ArgumentCaptor<Compromiso> planes = ArgumentCaptor.forClass(Compromiso.class);
        verify(servicio, times(5)).registrar(planes.capture());
        assertEquals(List.of(2, 3, 4, 6, 12),
                planes.getAllValues().stream().map(Compromiso::getTotalCuotas).toList());
        assertEquals("Agua potable en cuotas", planes.getAllValues().get(0).getNombre());
        assertEquals("Servicios residenciales en cuotas", planes.getAllValues().get(4).getNombre());
        verify(repository, times(1)).count();
        servidor.verify();
    }

    @Test
    void migraTitulosYConservaPlanesQueYaExisten() {
        when(repository.count()).thenReturn(1L);
        Compromiso antiguo = new Compromiso();
        antiguo.setNombre("DEMO - PAGADO 1");
        antiguo.setEstado("PAGADO");
        Compromiso anulado = new Compromiso();
        anulado.setNombre("DEMO - ANULADO 1");
        anulado.setEstado("ANULADO");
        anulado.setActivo(true);
        Compromiso sinNombre = new Compromiso();
        Compromiso normal = new Compromiso();
        normal.setNombre("Compromiso particular");
        Compromiso plan = new Compromiso();
        plan.setNombre("Agua potable en cuotas");
        when(repository.findAll()).thenReturn(List.of(antiguo, anulado, sinNombre, normal));
        when(repository.findByIdUsuario(41L)).thenReturn(List.of(plan));
        responderDatos();

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        assertEquals("Boleta de agua potable - domicilio", antiguo.getNombre());
        assertEquals("Gastos comunes - departamento", anulado.getNombre());
        assertEquals(Boolean.FALSE, ReflectionTestUtils.getField(anulado, "activo"));
        verify(repository).save(antiguo);
        verify(repository).save(anulado);
        verify(repository, never()).save(normal);
        verify(repository, never()).save(sinNombre);
        verify(repository, never()).saveAll(any());
        ArgumentCaptor<Compromiso> planes = ArgumentCaptor.forClass(Compromiso.class);
        verify(servicio, times(4)).registrar(planes.capture());
        assertFalse(planes.getAllValues().stream().anyMatch(c -> plan.getNombre().equals(c.getNombre())));
        servidor.verify();
    }

    @Test
    void noCreaDatosSiFaltaUsuarioYPermiteReintentar() {
        when(repository.count()).thenReturn(0L);
        responder(USUARIOS, "[]");
        responder(USUARIOS, USUARIO_JSON);
        responder(EMPRESAS, "[]");

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        verify(repository, times(2)).count();
        verify(repository, never()).saveAll(any());
        verifyNoInteractions(servicio);
        servidor.verify();
    }

    @Test
    void noCompletaInicializacionSiFaltanEmpresasParaLosPlanes() {
        when(repository.count()).thenReturn(1L);
        when(repository.findAll()).thenReturn(List.of());
        responder(USUARIOS, USUARIO_JSON);
        responder(EMPRESAS, "[]");
        responder(USUARIOS, "[]");

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        verify(repository, times(2)).count();
        verifyNoInteractions(servicio);
        servidor.verify();
    }

    @Test
    void toleraErrorHttpSinGuardarDatos() {
        when(repository.count()).thenReturn(0L);
        servidor.expect(requestTo(USUARIOS)).andRespond(withServerError());

        assertDoesNotThrow(config::cargarDatosDeDemostracion);

        verify(repository, never()).saveAll(any());
        verifyNoInteractions(servicio);
        servidor.verify();
    }
}
