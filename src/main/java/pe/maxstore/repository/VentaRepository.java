
package pe.maxstore.repository;

import pe.maxstore.model.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Integer> {

    @org.springframework.data.jpa.repository.Query("select v from Venta v join fetch v.usuario left join fetch v.cliente")
    List<Venta> findAll();

    @org.springframework.data.jpa.repository.Query("select v from Venta v join fetch v.usuario left join fetch v.cliente where v.idVenta = :id")
    Optional<Venta> findById(@org.springframework.data.repository.query.Param("id") Integer id);

    Optional<Venta> findByCodigoVenta(String codigoVenta);

    List<Venta> findByEstado(Venta.EstadoVenta estado);

    List<Venta> findByFechaVentaBetween(
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Venta> findByCliente_IdCliente(Integer idCliente);

    List<Venta> findByUsuario_IdUsuario(Integer idUsuario);
}
