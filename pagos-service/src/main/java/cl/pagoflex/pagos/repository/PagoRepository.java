package cl.pagoflex.pagos.repository;

import cl.pagoflex.pagos.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByIdUsuario(Long idUsuario);

    List<Pago> findByIdCompromiso(Long idCompromiso);

    boolean existsByIdCompromisoAndActivoTrue(
            Long idCompromiso
    );


        boolean existsByIdCompromisoAndNumeroCuotaAndActivoTrue(
                Long idCompromiso,
                Integer numeroCuota
        );


    List<Pago> findByEstadoSincronizacionAndActivoTrue(
            String estadoSincronizacion
    );


        @Query("""
                SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
                FROM Pago p
                WHERE p.idCompromiso = :idCompromiso
                AND p.estadoSincronizacion IN ('PENDIENTE', 'CONFIRMADO')
                """)
        boolean existenPagosQueBloqueanEdicion(
                @Param("idCompromiso") Long idCompromiso
        );

}
