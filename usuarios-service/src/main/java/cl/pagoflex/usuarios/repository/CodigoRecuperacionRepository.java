
package cl.pagoflex.usuarios.repository;

import cl.pagoflex.usuarios.model.CodigoRecuperacion;
import cl.pagoflex.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface CodigoRecuperacionRepository
        extends JpaRepository<CodigoRecuperacion, Long> {

    Optional<CodigoRecuperacion> findByUsuario(Usuario usuario);

    @Modifying
    @Query(
            "UPDATE CodigoRecuperacion c " +
            "SET c.utilizado = true " +
            "WHERE c.idRecuperacion = :id " +
            "AND c.codigoHash = :hash " +
            "AND c.utilizado = false " +
            "AND c.intentosFallidos < 5 " +
            "AND c.fechaExpiracion > :ahora"
    )
    int consumirCodigoDisponible(
            @Param("id") Long id,
            @Param("hash") String hash,
            @Param("ahora") LocalDateTime ahora
    );

    @Modifying
    @Query(
            "UPDATE CodigoRecuperacion c " +
            "SET c.intentosFallidos = c.intentosFallidos + 1 " +
            "WHERE c.idRecuperacion = :id " +
            "AND c.codigoHash = :hash " +
            "AND c.utilizado = false " +
            "AND c.intentosFallidos < 5 " +
            "AND c.fechaExpiracion > :ahora"
    )
    int registrarIntentoFallido(
            @Param("id") Long id,
            @Param("hash") String hash,
            @Param("ahora") LocalDateTime ahora
    );
}
