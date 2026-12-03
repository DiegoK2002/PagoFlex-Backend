
package cl.pagoflex.compromisos.controller;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.model.CuotaCompromiso;
import cl.pagoflex.compromisos.service.CompromisoService;
import cl.pagoflex.compromisos.service.AutorizacionInternaService;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequestMapping("/internal/compromisos")
public class PagoInternoController {

    private final CompromisoService compromisoService;
    private final AutorizacionInternaService autorizacionInternaService;

    public PagoInternoController(
            CompromisoService compromisoService,
            AutorizacionInternaService autorizacionInternaService
    ) {
        this.compromisoService = compromisoService;
        this.autorizacionInternaService = autorizacionInternaService;
    }

    
@PostMapping("/{id}/marcar-pagado")
public ResponseEntity<Compromiso> marcarComoPagado(
        @PathVariable("id") Long id,
        @RequestHeader(
                value = "X-PagoFlex-Internal-Secret",
                required = false
        ) String claveInterna,
        @RequestHeader("X-PagoFlex-Plan-Version") Long versionPlan
) {
    autorizacionInternaService.verificar(claveInterna);

    return ResponseEntity.ok(
            compromisoService.marcarComoPagado(id, versionPlan)
    );
}


    @GetMapping("/{id}/cuotas/{numeroCuota}")
    public ResponseEntity<CuotaCompromiso> consultarCuota(
            @PathVariable("id") Long id,
            @PathVariable("numeroCuota") Integer numeroCuota,
            @RequestHeader(
                    value = "X-PagoFlex-Internal-Secret",
                    required = false
            ) String claveInterna
    ) {
        autorizacionInternaService.verificar(claveInterna);

        return ResponseEntity.ok(
                compromisoService.consultarCuota(id, numeroCuota)
        );
    }

    
@PostMapping("/{id}/cuotas/{numeroCuota}/pagos/{idPago}/confirmar")
public ResponseEntity<CuotaCompromiso> confirmarPagoCuota(
        @PathVariable("id") Long id,
        @PathVariable("numeroCuota") Integer numeroCuota,
        @PathVariable("idPago") Long idPago,
        @RequestHeader(
                value = "X-PagoFlex-Internal-Secret",
                required = false
        ) String claveInterna,
        @RequestHeader("X-PagoFlex-Plan-Version") Long versionPlan
) {
    autorizacionInternaService.verificar(claveInterna);

    return ResponseEntity.ok(
            compromisoService.pagarCuota(
                    id,
                    numeroCuota,
                    idPago,
                    versionPlan
            )
    );
}

}
