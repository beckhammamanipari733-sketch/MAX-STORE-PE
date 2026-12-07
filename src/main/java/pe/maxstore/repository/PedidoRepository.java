
package pe.maxstore.repository;

import pe.maxstore.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Pedido p where p.idPedido = :id")
    Optional<Pedido> bloquear(@org.springframework.data.repository.query.Param("id") Integer id);

    Optional<Pedido> findByCodigoPedido(String codigoPedido);

    List<Pedido> findByEstadoOrderByFechaPedidoDesc(
            Pedido.EstadoPedido estado
    );

    List<Pedido> findByCliente_IdCliente(Integer idCliente);

    List<Pedido> findByFechaPedidoBetween(
            LocalDateTime inicio,
            LocalDateTime fin
    );

    long countByEstado(Pedido.EstadoPedido estado);
}
