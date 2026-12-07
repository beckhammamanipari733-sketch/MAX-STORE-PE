
package pe.maxstore.repository;

import pe.maxstore.model.HistorialPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HistorialPedidoRepository
        extends JpaRepository<HistorialPedido, Integer> {

    List<HistorialPedido>
    findByPedido_IdPedidoOrderByFechaCambioAsc(
            Integer idPedido
    );
}
