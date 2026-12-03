package cl.pagoflex.compromisos.repository;

import cl.pagoflex.compromisos.model.Compromiso;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;


public interface CompromisoRepository extends JpaRepository<Compromiso, Long> {

    List<Compromiso> findByIdUsuario(Long idUsuario);


    @Query("""
            SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END
            FROM Compromiso c
            WHERE c.idUsuario = :idUsuario
              AND c.idEmpresa = :idEmpresa
              AND c.fechaVencimiento < :fechaVencimiento
              AND c.estado = 'PENDIENTE'
              AND c.activo = true
              AND c.idCompromiso <> :idActual
            """)
    boolean existeCompromisoAnteriorPendiente(
            @Param("idUsuario") Long idUsuario,
            @Param("idEmpresa") Long idEmpresa,
            @Param("fechaVencimiento") LocalDate fechaVencimiento,
            @Param("idActual") Long idActual
    );


    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    
    @Query("""
            UPDATE Compromiso c
            SET c.estado = 'PAGADO'
            WHERE c.idCompromiso = :id
              AND c.estado = 'PENDIENTE'
              AND c.activo = true
              AND (c.totalCuotas IS NULL OR c.totalCuotas = 1)
            """)

    int marcarComoPagadoSiPendiente(@Param("id") Long id);


   
  @Query(
          value = """
                  SELECT *
                  FROM compromisos
                  WHERE id_compromiso = :id
                  FOR UPDATE
                  """,
          nativeQuery = true
  )
  Optional<Compromiso> buscarParaPagoDeCuota(
          @Param("id") Long id
  );


  
@Query(
        value = """
                SELECT *
                FROM compromisos
                WHERE id_compromiso = :id
                FOR UPDATE
                """,
        nativeQuery = true
)
Optional<Compromiso> buscarParaEdicion(
        @Param("id") Long id
);




}
