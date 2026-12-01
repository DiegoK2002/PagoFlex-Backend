
package cl.pagoflex.usuarios.repository;

import cl.pagoflex.usuarios.model.CodigoRecuperacion;
import cl.pagoflex.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodigoRecuperacionRepository
        extends JpaRepository<CodigoRecuperacion, Long> {

    Optional<CodigoRecuperacion> findByUsuario(Usuario usuario);
}
