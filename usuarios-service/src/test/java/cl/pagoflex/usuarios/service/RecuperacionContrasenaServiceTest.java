
package cl.pagoflex.usuarios.service;

import cl.pagoflex.usuarios.dto.ConfirmarRecuperacionRequest;
import cl.pagoflex.usuarios.dto.SolicitarCodigoRecuperacionRequest;
import cl.pagoflex.usuarios.model.CodigoRecuperacion;
import cl.pagoflex.usuarios.model.Usuario;
import cl.pagoflex.usuarios.repository.CodigoRecuperacionRepository;
import cl.pagoflex.usuarios.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class RecuperacionContrasenaServiceTest {

    private UsuarioRepository usuarios;
    private CodigoRecuperacionRepository codigos;
    private CorreoService correo;
    private PasswordEncoder encoder;
    private RecuperacionContrasenaService servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        codigos = mock(CodigoRecuperacionRepository.class);
        correo = mock(CorreoService.class);
        encoder = mock(PasswordEncoder.class);

        servicio = new RecuperacionContrasenaService(
                usuarios,
                codigos,
                correo,
                encoder
        );
    }

    private Usuario usuarioActivo() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(7L);
        usuario.setCorreo("ana@example.com");
        usuario.setRut("11111111-1");
        usuario.setActivo(true);
        usuario.setContrasenaHash("hash-original");
        return usuario;
    }

    private CodigoRecuperacion codigoVigente(Usuario usuario) {
        CodigoRecuperacion codigo = new CodigoRecuperacion();
        codigo.setUsuario(usuario);
        codigo.setCodigoHash("hash-codigo");
        codigo.setFechaSolicitud(LocalDateTime.now());
        codigo.setFechaExpiracion(LocalDateTime.now().plusMinutes(10));
        codigo.setIntentosFallidos(0);
        codigo.setUtilizado(false);
        return codigo;
    }

    @Test
    void correoInexistenteNoGeneraCodigo() {
        servicio.solicitarCodigo(
                new SolicitarCodigoRecuperacionRequest(
                        "desconocido@example.com",
                        "11.111.111-1"
                )
        );

        verify(codigos, never()).save(any());
        verifyNoInteractions(correo);
    }

    @Test
    void rutIncorrectoNoGeneraCodigo() {
        Usuario usuario = usuarioActivo();

        when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
                .thenReturn(Optional.of(usuario));

        servicio.solicitarCodigo(
                new SolicitarCodigoRecuperacionRequest(
                        "ana@example.com",
                        "22.222.222-2"
                )
        );

        verify(codigos, never()).save(any());
        verifyNoInteractions(correo);
    }

    @Test
    void cuentaInactivaNoRecibeCodigo() {
        Usuario usuario = usuarioActivo();
        usuario.setActivo(false);

        when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
                .thenReturn(Optional.of(usuario));

        servicio.solicitarCodigo(
                new SolicitarCodigoRecuperacionRequest(
                        "ana@example.com",
                        "11.111.111-1"
                )
        );

        verify(codigos, never()).save(any());
        verifyNoInteractions(correo);
    }

    @Test
    void generaCodigoYEnviaCorreoConfigurado() {
        Usuario usuario = usuarioActivo();

        when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
                .thenReturn(Optional.of(usuario));

        when(codigos.findByUsuario(usuario))
                .thenReturn(Optional.empty());

        when(encoder.encode(anyString()))
                .thenReturn("hash-codigo");

        servicio.solicitarCodigo(
                new SolicitarCodigoRecuperacionRequest(
                        " ANA@EXAMPLE.COM ",
                        "11.111.111-1"
                )
        );

        ArgumentCaptor<CodigoRecuperacion> captura =
                ArgumentCaptor.forClass(CodigoRecuperacion.class);

        verify(codigos).save(captura.capture());

        CodigoRecuperacion generado = captura.getValue();

        assertEquals(usuario, generado.getUsuario());
        assertEquals("hash-codigo", generado.getCodigoHash());
        assertEquals(0, generado.getIntentosFallidos());
        assertFalse(generado.isUtilizado());
        assertEquals(
                generado.getFechaSolicitud().plusMinutes(10),
                generado.getFechaExpiracion()
        );

        verify(correo).enviar(
                eq("PagoFlex - Código de recuperación"),
                contains("Tu código de recuperación es:")
        );

        verify(correo, never()).enviarA(
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void impideSolicitarOtroCodigoAntesDeUnMinuto() {
        Usuario usuario = usuarioActivo();
        CodigoRecuperacion codigo = codigoVigente(usuario);

        when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
                .thenReturn(Optional.of(usuario));

        when(codigos.findByUsuario(usuario))
                .thenReturn(Optional.of(codigo));

        servicio.solicitarCodigo(
                new SolicitarCodigoRecuperacionRequest(
                        "ana@example.com",
                        "11.111.111-1"
                )
        );

        verify(codigos, never()).save(any());
        verifyNoInteractions(correo);
    }

    
@Test
void codigoIncorrectoIncrementaIntentos() {
    Usuario usuario = usuarioActivo();
    CodigoRecuperacion codigo = codigoVigente(usuario);

    org.springframework.test.util.ReflectionTestUtils.setField(
            codigo,
            "idRecuperacion",
            11L
    );

    when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
            .thenReturn(Optional.of(usuario));

    when(codigos.findByUsuario(usuario))
            .thenReturn(Optional.of(codigo));

    when(codigos.registrarIntentoFallido(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    )).thenReturn(1);

    boolean resultado = servicio.confirmarRecuperacion(
            new ConfirmarRecuperacionRequest(
                    "ana@example.com",
                    "11.111.111-1",
                    "000000",
                    "NuevaClave123!"
            )
    );

    assertFalse(resultado);

    verify(codigos).registrarIntentoFallido(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    );

    verify(codigos, never()).save(any());
    verify(usuarios, never()).save(any());
}


    
@Test
void cincoIntentosFallidosInvalidanCodigo() {
    Usuario usuario = usuarioActivo();
    CodigoRecuperacion codigo = codigoVigente(usuario);

    org.springframework.test.util.ReflectionTestUtils.setField(
            codigo,
            "idRecuperacion",
            11L
    );

    codigo.setIntentosFallidos(4);

    when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
            .thenReturn(Optional.of(usuario));

    when(codigos.findByUsuario(usuario))
            .thenReturn(Optional.of(codigo));

    when(codigos.registrarIntentoFallido(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    )).thenReturn(1);

    ConfirmarRecuperacionRequest solicitudIncorrecta =
            new ConfirmarRecuperacionRequest(
                    "ana@example.com",
                    "11.111.111-1",
                    "000000",
                    "NuevaClave123!"
            );

    assertFalse(servicio.confirmarRecuperacion(solicitudIncorrecta));

    verify(codigos, times(1)).registrarIntentoFallido(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    );

    codigo.setIntentosFallidos(5);

    ConfirmarRecuperacionRequest solicitudCorrecta =
            new ConfirmarRecuperacionRequest(
                    "ana@example.com",
                    "11.111.111-1",
                    "123456",
                    "NuevaClave123!"
            );

    assertFalse(servicio.confirmarRecuperacion(solicitudCorrecta));

    verify(codigos, never()).consumirCodigoDisponible(
            any(),
            any(),
            any()
    );

    verify(usuarios, never()).save(any());
}


    @Test
    void codigoVencidoNoCambiaContrasena() {
        Usuario usuario = usuarioActivo();
        CodigoRecuperacion codigo = codigoVigente(usuario);

        codigo.setFechaExpiracion(
                LocalDateTime.now().minusMinutes(1)
        );

        when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
                .thenReturn(Optional.of(usuario));

        
when(codigos.findByUsuario(usuario))
        .thenReturn(Optional.of(codigo));


        boolean resultado = servicio.confirmarRecuperacion(
                new ConfirmarRecuperacionRequest(
                        "ana@example.com",
                        "11.111.111-1",
                        "123456",
                        "NuevaClave123!"
                )
        );

        assertFalse(resultado);
        assertEquals("hash-original", usuario.getContrasenaHash());

        verify(usuarios, never()).save(any());
    }

    
@Test
void codigoCorrectoCambiaContrasenaUnaSolaVez() {
    Usuario usuario = usuarioActivo();
    CodigoRecuperacion codigo = codigoVigente(usuario);

    org.springframework.test.util.ReflectionTestUtils.setField(
            codigo,
            "idRecuperacion",
            11L
    );

    when(usuarios.findByCorreoIgnoreCase("ana@example.com"))
            .thenReturn(Optional.of(usuario));

    when(codigos.findByUsuario(usuario))
            .thenReturn(Optional.of(codigo));

    when(encoder.matches("123456", "hash-codigo"))
            .thenReturn(true);

    when(encoder.encode("NuevaClave123!"))
            .thenReturn("hash-nuevo");

    when(codigos.consumirCodigoDisponible(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    )).thenReturn(1, 0);

    ConfirmarRecuperacionRequest solicitud =
            new ConfirmarRecuperacionRequest(
                    "ana@example.com",
                    "11.111.111-1",
                    "123456",
                    "NuevaClave123!"
            );

    assertTrue(servicio.confirmarRecuperacion(solicitud));

    assertEquals(
            "hash-nuevo",
            usuario.getContrasenaHash()
    );

    assertFalse(servicio.confirmarRecuperacion(solicitud));

    verify(usuarios, times(1)).save(usuario);

    verify(codigos, times(2)).consumirCodigoDisponible(
            eq(11L),
            eq("hash-codigo"),
            any(LocalDateTime.class)
    );
}

}

