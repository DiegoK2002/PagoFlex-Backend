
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
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/v1/usuarios/agentes")
public class AgenteController {

    private final AgenteService agenteService;

    public AgenteController(AgenteService agenteService) {
        this.agenteService = agenteService;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crearAgente(
            @Valid @RequestBody CrearAgenteRequest request
    ) {
        UsuarioResponse agente = agenteService.crear(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(agente);
    }


    @PostMapping("/{idUsuario}/reenviar-credenciales")
    public ResponseEntity<Void> reenviarCredenciales(
            @PathVariable Long idUsuario
    ) {
        agenteService.reenviarCredenciales(idUsuario);

        return ResponseEntity.noContent().build();
    }

}
