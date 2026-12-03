
package cl.pagoflex.usuarios.controller;

import cl.pagoflex.usuarios.dto.CrearAgenteRequest;
import cl.pagoflex.usuarios.dto.UsuarioResponse;
import cl.pagoflex.usuarios.service.AgenteService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios/administradores")
public class AdministradorController {

    private final AgenteService agenteService;

    public AdministradorController(
            AgenteService agenteService
    ) {
        this.agenteService = agenteService;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crearAdministrador(
            @Valid @RequestBody CrearAgenteRequest request
    ) {
        UsuarioResponse administrador =
                agenteService.crearAdministrador(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(administrador);
    }
}
