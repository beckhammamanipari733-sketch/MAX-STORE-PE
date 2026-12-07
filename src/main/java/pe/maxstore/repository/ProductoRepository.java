
package pe.maxstore.repository;

import pe.maxstore.model.Producto;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository
        extends JpaRepository<Producto, Integer> {

    /* =====================================
       CONSULTAS BASICAS
       ===================================== */

    Optional<Producto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Producto> findByActivoTrue();

    List<Producto> findByNombreContainingIgnoreCaseAndActivoTrue(
            String nombre
    );

    List<Producto> findByCategoria_IdCategoriaAndActivoTrue(
            Integer idCategoria
    );

    /* =====================================
       VALIDACION DE CATEGORIAS
       ===================================== */

    boolean existsByCategoria_IdCategoriaAndActivoTrue(
            Integer idCategoria
    );

    /* =====================================
       INDICADORES
       ===================================== */

    long countByActivoTrue();

    long countByActivoFalse();

    @Query("""
            SELECT COUNT(p)
            FROM Producto p
            WHERE p.activo = true
            AND p.stock <= p.stockMinimo
            """)
    long contarProductosConStockBajo();

    @Query("""
            SELECT COUNT(p)
            FROM Producto p
            WHERE p.activo = true
            AND p.stock = 0
            """)
    long contarProductosSinStock();

    /* =====================================
       CONSULTA CON CATEGORIA
       ===================================== */

    @Query("""
            SELECT p FROM Producto p
            JOIN FETCH p.categoria
            WHERE p.idProducto = :idProducto
            """)
    Optional<Producto> buscarConCategoria(
            @Param("idProducto") Integer idProducto
    );

    /* =====================================
       BUSQUEDA Y PAGINACION
       ===================================== */

    @Query(
            value = """
                    SELECT p FROM Producto p
                    JOIN FETCH p.categoria c
                    WHERE (
                        :busqueda IS NULL
                        OR LOWER(p.codigo) LIKE
                            LOWER(CONCAT('%', :busqueda, '%'))
                        OR LOWER(p.nombre) LIKE
                            LOWER(CONCAT('%', :busqueda, '%'))
                    )
                    AND (
                        :idCategoria IS NULL
                        OR c.idCategoria = :idCategoria
                    )
                    AND (
                        :activo IS NULL
                        OR p.activo = :activo
                    )
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM Producto p
                    JOIN p.categoria c
                    WHERE (
                        :busqueda IS NULL
                        OR LOWER(p.codigo) LIKE
                            LOWER(CONCAT('%', :busqueda, '%'))
                        OR LOWER(p.nombre) LIKE
                            LOWER(CONCAT('%', :busqueda, '%'))
                    )
                    AND (
                        :idCategoria IS NULL
                        OR c.idCategoria = :idCategoria
                    )
                    AND (
                        :activo IS NULL
                        OR p.activo = :activo
                    )
                    """
    )
    Page<Producto> buscarProductos(
            @Param("busqueda") String busqueda,
            @Param("idCategoria") Integer idCategoria,
            @Param("activo") Boolean activo,
            Pageable pageable
    );

    /* =====================================
       CONTROL DE STOCK
       ===================================== */

    @Query("""
            SELECT p FROM Producto p
            WHERE p.activo = true
            AND p.stock <= p.stockMinimo
            """)
    List<Producto> findProductosConStockBajo();

    /* =====================================
       BLOQUEO PARA OPERACIONES CONCURRENTES
       ===================================== */

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Producto p
            WHERE p.idProducto = :idProducto
            """)
    Optional<Producto> buscarConBloqueo(
            @Param("idProducto") Integer idProducto
    );
}
