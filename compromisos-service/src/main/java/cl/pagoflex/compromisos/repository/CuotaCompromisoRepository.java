
package cl.pagoflex.compromisos.repository;

import cl.pagoflex.compromisos.model.CuotaCompromiso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;



public interface CuotaCompromisoRepository
        extends JpaRepository<CuotaCompromiso, Long> {

    List<CuotaCompromiso> findByIdCompromisoOrderByNumeroCuotaAsc(
            Long idCompromiso
    );

    boolean existsByIdCompromiso(Long idCompromiso);


    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE CuotaCompromiso c
            SET c.estado = 'PAGADO'
            WHERE c.idCompromiso = :idCompromiso
            AND c.numeroCuota = :numeroCuota
            AND c.estado = 'PENDIENTE'
            """)
    int marcarCuotaComoPagadaSiPendiente(
            @Param("idCompromiso") Long idCompromiso,
            @Param("numeroCuota") Integer numeroCuota
    );


    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE CuotaCompromiso c
            SET c.estado = 'PAGADO',
                c.idPagoConfirmado = :idPago
            WHERE c.idCompromiso = :idCompromiso
            AND c.numeroCuota = :numeroCuota
            AND c.estado = 'PENDIENTE'
            AND c.idPagoConfirmado IS NULL
            """)
    int confirmarCuotaConPago(
            @Param("idCompromiso") Long idCompromiso,
            @Param("numeroCuota") Integer numeroCuota,
            @Param("idPago") Long idPago
    );


    Optional<CuotaCompromiso> findByIdPagoConfirmado(
            Long idPagoConfirmado
    );





    @Query("""
            SELECT cuota FROM CuotaCompromiso cuota
            WHERE EXISTS (
                SELECT c.idCompromiso FROM Compromiso c
                WHERE c.idCompromiso = cuota.idCompromiso
                AND c.idUsuario = :idUsuario
                AND c.activo = true
                AND c.totalCuotas > 1
            )
            ORDER BY cuota.idCompromiso, cuota.numeroCuota
            """)
    List<CuotaCompromiso> listarCuotasPorUsuario(
            @Param("idUsuario") Long idUsuario
    );

}
