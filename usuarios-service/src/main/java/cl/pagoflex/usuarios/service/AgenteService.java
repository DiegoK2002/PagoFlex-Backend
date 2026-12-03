package cl.pagoflex.usuarios.service;

import cl.pagoflex.usuarios.dto.CrearAgenteRequest;
import cl.pagoflex.usuarios.dto.UsuarioResponse;
import cl.pagoflex.usuarios.model.Rol;
import cl.pagoflex.usuarios.model.Usuario;
import cl.pagoflex.usuarios.repository.RolRepository;
import cl.pagoflex.usuarios.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AgenteService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final GeneradorCorreoAgente generadorCorreo;
    private final GeneradorContrasenaTemporal generadorContrasena;
    private final CorreoService correoService;

    public AgenteService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            GeneradorCorreoAgente generadorCorreo,
            GeneradorContrasenaTemporal generadorContrasena,
            CorreoService correoService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.generadorCorreo = generadorCorreo;
        this.generadorContrasena = generadorContrasena;
        this.correoService = correoService;
    }

    
        public UsuarioResponse crear(CrearAgenteRequest request) {
        return crearConRol(request, "AGENTE");
        }

        public UsuarioResponse crearAdministrador(CrearAgenteRequest request) {
        return crearConRol(request, "ADMINISTRADOR");
        }

        private UsuarioResponse crearConRol(
                CrearAgenteRequest request,
                String nombreRol
        ) {


        String nombres = request.nombres().trim();
        String apellidos = request.apellidos().trim();

        String correo = generadorCorreo.generar(
                nombres,
                apellidos
        );

        String contrasenaTemporal = generadorContrasena.generar();

        
        Rol rol = rolRepository.findByNombreRol(nombreRol)
        .orElseThrow(() ->
                new IllegalStateException(
                        "El rol " + nombreRol + " no existe"
                )
        );


        Usuario usuario = new Usuario();

        usuario.setNombres(nombres);
        usuario.setApellidos(apellidos);
        usuario.setCorreo(correo);
        usuario.setContrasenaHash(
                passwordEncoder.encode(contrasenaTemporal)
        );
        usuario.setRol(rol);
        usuario.setActivo(false);
        usuario.setRequiereCambioContrasena(true);

        Usuario guardado = usuarioRepository.saveAndFlush(usuario);

        
String tipoCuenta = "ADMINISTRADOR".equals(nombreRol)
        ? "administrador"
        : "agente";

        String mensaje = "Bienvenido, " + nombres + " " + apellidos
                + "\n\nTu cuenta de " + tipoCuenta
                + " PagoFlex ha sido creada."
                + "\n\nCorreo: " + correo
                + "\nContraseña temporal: " + contrasenaTemporal
                + "\n\nDebes cambiar tu contraseña al iniciar sesión.";

        correoService.enviar(
                "PagoFlex - Credenciales de " + tipoCuenta,
                mensaje
        );


        guardado.setActivo(true);
        usuarioRepository.saveAndFlush(guardado);

        return new UsuarioResponse(
                guardado.getIdUsuario(),
                guardado.getRut(),
                guardado.getNombres(),
                guardado.getApellidos(),
                guardado.getCorreo(),
                guardado.getComuna(),
                guardado.getRol().getNombreRol(),
                guardado.getFotoArchivoId(),
                guardado.getActivo(),
                guardado.getRequiereCambioContrasena()
        );
    }


    public void reenviarCredenciales(Long idUsuario) {

        Usuario agente = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Agente no encontrado"
                ));

        Rol rolAgente = rolRepository.findByNombreRol("AGENTE")
                .orElseThrow(() -> new IllegalStateException(
                        "El rol AGENTE no existe"
                ));

        if (!rolAgente.getIdRol().equals(agente.getRol().getIdRol())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La cuenta no pertenece a un agente"
            );
        }

        if (Boolean.TRUE.equals(agente.getActivo())
                || !Boolean.TRUE.equals(agente.getRequiereCambioContrasena())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El agente no tiene credenciales pendientes"
            );
        }

        String contrasenaTemporal = generadorContrasena.generar();

        agente.setContrasenaHash(
                passwordEncoder.encode(contrasenaTemporal)
        );

        usuarioRepository.saveAndFlush(agente);

        String mensaje = "Bienvenido, "
                + agente.getNombres() + " " + agente.getApellidos()
                + "\n\nEstas son tus credenciales de acceso a PagoFlex."
                + "\n\nCorreo: " + agente.getCorreo()
                + "\nContraseña temporal: " + contrasenaTemporal
                + "\n\nDebes cambiar tu contraseña al iniciar sesión.";

        correoService.enviar(
                "PagoFlex - Credenciales de agente",
                mensaje
        );

        agente.setActivo(true);
        usuarioRepository.saveAndFlush(agente);
    }

}
