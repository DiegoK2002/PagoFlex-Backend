package cl.pagoflex.reportes.config;

import cl.pagoflex.reportes.model.Reporte;
import cl.pagoflex.reportes.repository.ReporteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

class ReportesDemoConfigTest {

    private final ReporteRepository repository = mock(ReporteRepository.class);
    private ReportesDemoConfig config;
    private MockRestServiceServer servidor;
    private static final String USUARIOS = "http://localhost:8081/api/v1/usuarios";
    private static final String USUARIO_JSON = """
            [{"idUsuario":41,"correo":"crojas@correo.ejemplo"},
             {"idUsuario":42,"correo":"alagos@correo.ejemplo"},
             {"idUsuario":43,"correo":"admin@correo.ejemplo"}]
            """;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        config = new ReportesDemoConfig(repository);
        ReflectionTestUtils.setField(config, "http", builder.build());
    }

    @Test
    void generaCincoReportesConLosEstadosYUsuariosEsperados() {
        when(repository.count()).thenReturn(0L);
        servidor.expect(requestTo(USUARIOS)).andRespond(withSuccess(USUARIO_JSON, MediaType.APPLICATION_JSON));

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<Reporte>> lote =
                ArgumentCaptor.forClass((Class<Iterable<Reporte>>) (Class<?>) Iterable.class);
        verify(repository).saveAll(lote.capture());
        List<Reporte> datos = new ArrayList<>();
        lote.getValue().forEach(datos::add);
        assertEquals(5, datos.size());
        assertEquals("Consulta por fecha de vencimiento", datos.get(0).getAsunto());
        assertEquals("PENDIENTE", datos.get(0).getEstado());
        assertEquals("EN_PROCESO", datos.get(1).getEstado());
        assertEquals("RESUELTO", datos.get(2).getEstado());
        assertEquals("SOPORTE", datos.get(3).getTipo());
        assertEquals("SOPORTE", datos.get(4).getTipo());
        assertEquals(41L, datos.get(0).getIdUsuario());
        assertEquals(42L, datos.get(0).getIdAgente());
        assertNull(datos.get(3).getIdAgente());
        assertEquals(43L, datos.get(4).getIdUsuario());
        assertNotNull(datos.get(2).getRespuesta());
        verify(repository, times(1)).count();
        servidor.verify();
    }

    private Reporte reporte(String asunto, String descripcion, String respuesta) {
        Reporte r = new Reporte();
        r.setAsunto(asunto);
        r.setDescripcion(descripcion);
        r.setRespuesta(respuesta);
        return r;
    }

    @Test
    void migraReportesAntiguosSinCambiarDescripcionesPersonalizadas() {
        when(repository.count()).thenReturn(1L);
        Reporte pendiente = reporte("DEMO - Consulta pendiente",
                "Consulta de demostracion sobre vencimientos.", null);
        Reporte gestion = reporte("DEMO - Caso en gestion",
                "Solicitud ficticia de revision de un compromiso.",
                "Caso asignado a agente de demostracion.");
        Reporte resuelto = reporte("DEMO - Solicitud resuelta",
                "Consulta de prueba solucionada.", "Gestion concluida correctamente.");
        Reporte soporte = reporte("DEMO - Caso de alagos@correo.ejemplo",
                "Caso ficticio para mostrar la consulta por rol.", null);
        Reporte admin = reporte("DEMO - Caso de admin@correo.ejemplo",
                "Descripcion personalizada", "Respuesta personalizada");
        Reporte normal = reporte("Reporte propio", "Sin cambios", null);
        when(repository.findAll()).thenReturn(List.of(pendiente, gestion, resuelto, soporte, admin, normal));

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        assertEquals("Consulta por fecha de vencimiento", pendiente.getAsunto());
        assertEquals("Quisiera confirmar la fecha de vencimiento de mi cuenta de electricidad.",
                pendiente.getDescripcion());
        assertEquals("Revisión de monto facturado", gestion.getAsunto());
        assertEquals("Solicitud recibida; estamos revisando los antecedentes.", gestion.getRespuesta());
        assertEquals("Confirmación de pago registrado", resuelto.getAsunto());
        assertEquals("El pago fue confirmado y el compromiso quedó actualizado.", resuelto.getRespuesta());
        assertEquals("Problema para consultar historial", soporte.getAsunto());
        assertEquals("Se solicita revisar información relacionada con la cuenta.", soporte.getDescripcion());
        assertEquals("Actualización de información comercial", admin.getAsunto());
        assertEquals("Descripcion personalizada", admin.getDescripcion());
        assertEquals("Respuesta personalizada", admin.getRespuesta());
        assertEquals("Reporte propio", normal.getAsunto());
        for (Reporte r : List.of(pendiente, gestion, resuelto, soporte, admin)) {
            verify(repository).save(r);
        }
        verify(repository, never()).save(normal);
        verify(repository, never()).saveAll(any());
        verify(repository, times(1)).count();
        servidor.verify();
    }

    @Test
    void esperaCuandoFaltanUsuariosYReintenta() {
        when(repository.count()).thenReturn(0L);
        servidor.expect(requestTo(USUARIOS)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(USUARIOS)).andRespond(withSuccess(
                "[{\"idUsuario\":41,\"correo\":\"crojas@correo.ejemplo\"}]", MediaType.APPLICATION_JSON));

        config.cargarDatosDeDemostracion();
        config.cargarDatosDeDemostracion();

        verify(repository, times(2)).count();
        verify(repository, never()).saveAll(any());
        servidor.verify();
    }

    @Test
    void toleraErrorHttpSinGuardarReportes() {
        when(repository.count()).thenReturn(0L);
        servidor.expect(requestTo(USUARIOS)).andRespond(withServerError());

        assertDoesNotThrow(config::cargarDatosDeDemostracion);

        verify(repository, never()).saveAll(any());
        servidor.verify();
    }
}
