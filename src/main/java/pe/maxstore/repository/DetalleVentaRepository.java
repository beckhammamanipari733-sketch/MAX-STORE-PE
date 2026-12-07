
package pe.maxstore.repository;

import pe.maxstore.model.DetalleVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DetalleVentaRepository
        extends JpaRepository<DetalleVenta, Integer> {

    @org.springframework.data.jpa.repository.Query("select d from DetalleVenta d join fetch d.producto where d.venta.idVenta = :idVenta")
    List<DetalleVenta> findByVenta_IdVenta(@org.springframework.data.repository.query.Param("idVenta") Integer idVenta);

    List<DetalleVenta> findByProducto_IdProducto(Integer idProducto);
}
