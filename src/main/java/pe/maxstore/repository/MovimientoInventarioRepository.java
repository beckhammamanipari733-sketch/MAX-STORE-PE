
package pe.maxstore.repository;

import pe.maxstore.model.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Integer> {

    @org.springframework.data.jpa.repository.Query("SELECT m FROM MovimientoInventario m JOIN FETCH m.producto JOIN FETCH m.usuario ORDER BY m.fechaMovimiento DESC, m.idMovimiento DESC")
    List<MovimientoInventario> listarConDatos(org.springframework.data.domain.Pageable pagina);

    @org.springframework.data.jpa.repository.Query("SELECT m FROM MovimientoInventario m JOIN FETCH m.producto JOIN FETCH m.usuario WHERE (:id IS NULL OR m.producto.idProducto = :id) AND m.fechaMovimiento >= :inicio AND m.fechaMovimiento < :fin ORDER BY m.fechaMovimiento DESC, m.idMovimiento DESC")
    List<MovimientoInventario> kardex(@org.springframework.data.repository.query.Param("id") Integer id, @org.springframework.data.repository.query.Param("inicio") LocalDateTime inicio, @org.springframework.data.repository.query.Param("fin") LocalDateTime fin, org.springframework.data.domain.Pageable pagina);

    List<MovimientoInventario>
    findByProducto_IdProductoOrderByFechaMovimientoDesc(
            Integer idProducto
    );

    List<MovimientoInventario> findByTipo(
            MovimientoInventario.TipoMovimiento tipo
    );

    List<MovimientoInventario> findByFechaMovimientoBetween(
            LocalDateTime inicio,
            LocalDateTime fin
    );
}
