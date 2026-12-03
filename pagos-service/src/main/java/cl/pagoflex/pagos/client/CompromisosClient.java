package cl.pagoflex.pagos.client;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "compromisos-service")
public interface CompromisosClient {

    @GetMapping("/api/v1/compromisos/{id}")
    CompromisoResumen buscarPorId(
            @PathVariable("id") Long id
    );

    @GetMapping("/api/v1/compromisos/{id}")
    CompromisoResumen buscarPorIdAutenticado(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String autorizacion
    );

    @PostMapping("/internal/compromisos/{id}/marcar-pagado")
        CompromisoResumen marcarComoPagado(
                @PathVariable("id") Long id,
                @RequestHeader("X-PagoFlex-Plan-Version") Long versionPlan
        );


    @PostMapping("/internal/compromisos/{id}/cuotas/{numeroCuota}/pagos/{idPago}/confirmar")
        CuotaResumen confirmarPagoCuota(
                @PathVariable("id") Long id,
                @PathVariable("numeroCuota") Integer numeroCuota,
                @PathVariable("idPago") Long idPago,
                @RequestHeader("X-PagoFlex-Plan-Version") Long versionPlan
        );


    
record CompromisoResumen(
        Long idCompromiso,
        Long idUsuario,
        BigDecimal monto,
        String estado,
        Boolean activo,
        Integer totalCuotas,
        Long versionPlan
) {
    public CompromisoResumen(
            Long idCompromiso,
            Long idUsuario,
            BigDecimal monto,
            String estado,
            Boolean activo,
            Integer totalCuotas
    ) {
        this(
                idCompromiso,
                idUsuario,
                monto,
                estado,
                activo,
                totalCuotas,
                0L
        );
    }

    public CompromisoResumen(
            Long idCompromiso,
            Long idUsuario,
            BigDecimal monto,
            String estado,
            Boolean activo
    ) {
        this(
                idCompromiso,
                idUsuario,
                monto,
                estado,
                activo,
                1,
                0L
        );
    }
}



        @GetMapping("/internal/compromisos/{id}/cuotas/{numeroCuota}")
        CuotaResumen consultarCuota(
                @PathVariable("id") Long id,
                @PathVariable("numeroCuota") Integer numeroCuota
        );


    record CuotaResumen(
            Long idCuota,
            Long idCompromiso,
            Integer numeroCuota,
            BigDecimal monto,
            LocalDate fechaVencimiento,
            String estado,
            Long idPagoConfirmado
    ) {
    }
}
