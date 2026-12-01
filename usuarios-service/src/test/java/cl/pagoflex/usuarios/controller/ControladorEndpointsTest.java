
package cl.pagoflex.usuarios.controller;

import cl.pagoflex.usuarios.dto.ConfirmarRecuperacionRequest;
import cl.pagoflex.usuarios.model.Usuario;
import cl.pagoflex.usuarios.service.RecuperacionContrasenaService;
import cl.pagoflex.usuarios.service.UsuarioService;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ControladorEndpointsTest {

    @Test
    void todosLosEndpointsDeleganSinLevantarServidor() throws Exception {
        UsuarioService mockService = mock(UsuarioService.class);
        RecuperacionContrasenaService mockRecuperacion =
                mock(RecuperacionContrasenaService.class);

        when(mockRecuperacion.confirmarRecuperacion(
                any(ConfirmarRecuperacionRequest.class)
        )).thenReturn(true);

        UsuarioController controlador = new UsuarioController(
                mockService,
                mockRecuperacion
        );

        int encontrados = 0;

        for (Method endpoint : UsuarioController.class.getDeclaredMethods()) {
            if (!ResponseEntity.class.isAssignableFrom(endpoint.getReturnType())) {
                continue;
            }

            Object[] argumentos = Arrays.stream(endpoint.getParameterTypes())
                    .map(this::argumentoDePrueba)
                    .toArray();

            ResponseEntity<?> respuesta;

            try {
                respuesta = (ResponseEntity<?>) endpoint.invoke(
                        controlador,
                        argumentos
                );
            } catch (InvocationTargetException e) {
                throw new AssertionError(
                        "Fallo en " + endpoint.getName(),
                        e.getCause()
                );
            }

            assertTrue(
                    respuesta.getStatusCode().is2xxSuccessful(),
                    endpoint.getName()
            );

            encontrados++;
        }

        assertTrue(encontrados >= 2);

        int invocaciones =
                mockingDetails(mockService).getInvocations().size()
                + mockingDetails(mockRecuperacion).getInvocations().size();

        assertTrue(invocaciones >= encontrados);
    }

    private Object argumentoDePrueba(Class<?> tipo) {
        if (tipo == String.class) {
            return "Basic YTpi";
        }

        
if (tipo == Long.class || tipo == long.class) {
    return 7L;
}

if (tipo == org.springframework.security.core.Authentication.class) {
    org.springframework.security.core.Authentication autenticacion =
            mock(org.springframework.security.core.Authentication.class);

    when(autenticacion.getName()).thenReturn("admin@correo.ejemplo");

    return autenticacion;
}

if (tipo.getName().equals(
        "org.springframework.web.multipart.MultipartFile"
)) {
    return mock(org.springframework.web.multipart.MultipartFile.class);
}


        try {
            if (tipo.isRecord()) {
                var componentes = tipo.getRecordComponents();

                Class<?>[] tipos = Arrays.stream(componentes)
                        .map(c -> c.getType())
                        .toArray(Class<?>[]::new);

                Object[] valores = Arrays.stream(tipos)
                        .map(this::valorSimple)
                        .toArray();

                return tipo.getDeclaredConstructor(tipos)
                        .newInstance(valores);
            }

            return tipo.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(
                    "Tipo no contemplado: " + tipo,
                    e
            );
        }
    }

    private Object valorSimple(Class<?> tipo) {
        if (tipo == String.class) {
            return "Valor";
        }

        if (tipo == Long.class) {
            return 7L;
        }

        if (tipo == Boolean.class) {
            return true;
        }

        throw new IllegalArgumentException(
                "Tipo record no contemplado: " + tipo
        );
    }
}
