
package pe.maxstore.repository;

import pe.maxstore.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByUsername(String username);

    boolean existsByCorreo(String correo);

    List<Usuario> findByActivoTrue();
}
