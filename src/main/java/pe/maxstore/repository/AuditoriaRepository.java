
package pe.maxstore.repository;

import pe.maxstore.model.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditoriaRepository
        extends JpaRepository<Auditoria, Long> {

    List<Auditoria> findByUsuario_IdUsuario(Integer idUsuario);

    List<Auditoria> findByModulo(String modulo);

    List<Auditoria> findByAccion(String accion);

    List<Auditoria> findByFechaEventoBetween(
            LocalDateTime inicio,
            LocalDateTime fin
    );
}
