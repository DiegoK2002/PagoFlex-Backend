
package cl.pagoflex.usuarios.service;

import cl.pagoflex.usuarios.dto.ConfirmarRecuperacionRequest;
import cl.pagoflex.usuarios.dto.SolicitarCodigoRecuperacionRequest;
import cl.pagoflex.usuarios.model.CodigoRecuperacion;
import cl.pagoflex.usuarios.model.Usuario;
import cl.pagoflex.usuarios.repository.CodigoRecuperacionRepository;
import cl.pagoflex.usuarios.repository.UsuarioRepository;
import cl.pagoflex.usuarios.util.RutValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class RecuperacionContrasenaService {

    private static final SecureRandom GENERADOR = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final CodigoRecuperacionRepository codigoRepository;
    private final CorreoService correoService;
    private final PasswordEncoder passwordEncoder;

    public RecuperacionContrasenaService(
            UsuarioRepository usuarioRepository,
            CodigoRecuperacionRepository codigoRepository,
            CorreoService correoService,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.codigoRepository = codigoRepository;
        this.correoService = correoService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void solicitarCodigo(
            SolicitarCodigoRecuperacionRequest request
    ) {
        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        String rut = RutValidator.normalizarYValidar(
                request.rut()
        );

        Optional<Usuario> resultado =
                usuarioRepository.findByCorreoIgnoreCase(correo);

        if (resultado.isEmpty()) {
            return;
        }

        Usuario usuario = resultado.get();

        if (!rut.equals(usuario.getRut()) ||
                !Boolean.TRUE.equals(usuario.getActivo())) {
            return;
        }

        LocalDateTime ahora = LocalDateTime.now();

        CodigoRecuperacion recuperacion = codigoRepository
                .findByUsuario(usuario)
                .orElseGet(CodigoRecuperacion::new);

        if (recuperacion.getFechaSolicitud() != null &&
                recuperacion.getFechaSolicitud()
                        .plusMinutes(1)
                        .isAfter(ahora)) {
            return;
        }

        String codigo = String.format(
                Locale.ROOT,
                "%06d",
                GENERADOR.nextInt(1_000_000)
        );

        recuperacion.setUsuario(usuario);
        recuperacion.setCodigoHash(
                passwordEncoder.encode(codigo)
        );
        recuperacion.setFechaSolicitud(ahora);
        recuperacion.setFechaExpiracion(
                ahora.plusMinutes(10)
        );
        recuperacion.setIntentosFallidos(0);
        recuperacion.setUtilizado(false);

        codigoRepository.save(recuperacion);

        correoService.enviar(
                "PagoFlex - Código de recuperación",
                "Tu código de recuperación es: " + codigo
                        + "\n\nEste código vence en 10 minutos."
                        + "\nSi no solicitaste recuperar tu contraseña, ignora este mensaje."
        );
    }

    @Transactional
    public boolean confirmarRecuperacion(
            ConfirmarRecuperacionRequest request
    ) {
        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        String rut = RutValidator.normalizarYValidar(
                request.rut()
        );

        Optional<Usuario> resultado =
                usuarioRepository.findByCorreoIgnoreCase(correo);

        if (resultado.isEmpty()) {
            return false;
        }

        Usuario usuario = resultado.get();

        if (!rut.equals(usuario.getRut()) ||
                !Boolean.TRUE.equals(usuario.getActivo())) {
            return false;
        }

        Optional<CodigoRecuperacion> resultadoCodigo =
                codigoRepository.findByUsuario(usuario);

        if (resultadoCodigo.isEmpty()) {
            return false;
        }

        CodigoRecuperacion recuperacion =
                resultadoCodigo.get();

        if (recuperacion.isUtilizado() ||
                recuperacion.getIntentosFallidos() >= 5 ||
                !recuperacion.getFechaExpiracion()
                        .isAfter(LocalDateTime.now())) {
            return false;
        }

        if (!passwordEncoder.matches(
                request.codigo(),
                recuperacion.getCodigoHash()
        )) {
            recuperacion.setIntentosFallidos(
                    recuperacion.getIntentosFallidos() + 1
            );

            if (recuperacion.getIntentosFallidos() >= 5) {
                recuperacion.setUtilizado(true);
            }

            codigoRepository.save(recuperacion);
            return false;
        }

        String nuevaContrasena = request.contrasenaNueva();

        if (nuevaContrasena.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }

        usuario.setContrasenaHash(
                passwordEncoder.encode(nuevaContrasena)
        );

        recuperacion.setUtilizado(true);

        usuarioRepository.save(usuario);
        codigoRepository.save(recuperacion);

        return true;
    }
}
