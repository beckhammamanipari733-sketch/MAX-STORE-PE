
package pe.maxstore.service;

import pe.maxstore.model.Producto;
import pe.maxstore.model.Usuario;
import pe.maxstore.model.MovimientoInventario;

import pe.maxstore.repository.ProductoRepository;
import pe.maxstore.repository.UsuarioRepository;
import pe.maxstore.repository.MovimientoInventarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InventarioService {

    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final AuditoriaService auditoriaService;

    public InventarioService(
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            MovimientoInventarioRepository movimientoRepository,
            AuditoriaService auditoriaService) {

        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientoRepository = movimientoRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public MovimientoInventario registrarEntrada(
            Integer idProducto,
            Integer idUsuario,
            Integer cantidad,
            String motivo) {

        return registrarMovimiento(
                idProducto,
                idUsuario,
                cantidad,
                motivo,
                MovimientoInventario.TipoMovimiento.ENTRADA
        );
    }

    @Transactional
    public MovimientoInventario registrarSalida(
            Integer idProducto,
            Integer idUsuario,
            Integer cantidad,
            String motivo) {

        return registrarMovimiento(
                idProducto,
                idUsuario,
                cantidad,
                motivo,
                MovimientoInventario.TipoMovimiento.SALIDA
        );
    }

    @Transactional
    public void ajustarConteo(Integer idProducto, Integer idUsuario, int esperado, int contado, String motivo) {
        if (contado < 0 || esperado < 0 || motivo == null || motivo.isBlank() || motivo.trim().length() > 220) {
            throw new IllegalArgumentException("Conteo o motivo invalido");
        }
        Producto p = productoRepository.buscarConBloqueo(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
        if (!p.isActivo() || p.getStock() != esperado) {
            throw new IllegalArgumentException("El stock cambio o el producto esta inactivo. Actualice y vuelva a contar.");
        }
        int diferencia = contado - esperado;
        if (diferencia == 0) throw new IllegalArgumentException("No existe diferencia para ajustar");
        registrarMovimiento(idProducto, idUsuario, Math.abs(diferencia), "AJUSTE CONTEO: " + motivo.trim(),
                diferencia > 0 ? MovimientoInventario.TipoMovimiento.ENTRADA : MovimientoInventario.TipoMovimiento.SALIDA);
    }

    private MovimientoInventario registrarMovimiento(
            Integer idProducto,
            Integer idUsuario,
            Integer cantidad,
            String motivo,
            MovimientoInventario.TipoMovimiento tipo) {

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero"
            );
        }

        if (motivo == null
                || motivo.isBlank()
                || motivo.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Motivo del movimiento no valido"
            );
        }

        Producto producto = productoRepository
                .buscarConBloqueo(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Producto no encontrado"
                ));

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));

        if (!usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario esta desactivado"
            );
        }

        if (tipo == MovimientoInventario.TipoMovimiento.SALIDA
                && !producto.isActivo()) {

            throw new IllegalArgumentException(
                    "El producto esta desactivado"
            );
        }

        int stockAnterior = producto.getStock();
        int stockNuevo;

        if (tipo == MovimientoInventario.TipoMovimiento.ENTRADA) {

            stockNuevo = Math.addExact(stockAnterior, cantidad);

        } else {

            if (stockAnterior < cantidad) {
                throw new IllegalArgumentException(
                        "Stock insuficiente para realizar la salida"
                );
            }

            stockNuevo = stockAnterior - cantidad;
        }

        producto.setStock(stockNuevo);

        productoRepository.save(producto);

        MovimientoInventario movimiento = new MovimientoInventario();

        movimiento.setProducto(producto);
        movimiento.setUsuario(usuario);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setMotivo(motivo.trim());

        movimiento = movimientoRepository.save(movimiento);

        auditoriaService.registrar(
                idUsuario,
                tipo.name(),
                "INVENTARIO",
                movimiento.getIdMovimiento(),
                "Movimiento del producto " + producto.getCodigo()
        );

        return movimiento;
    }

    public List<MovimientoInventario> listarTodos() {
        return movimientoRepository.findAll();
    }

    public List<MovimientoInventario> listarPorProducto(
            Integer idProducto) {

        return movimientoRepository
                .findByProducto_IdProductoOrderByFechaMovimientoDesc(
                        idProducto
                );
    }

    public List<MovimientoInventario> listarPorFechas(
            LocalDateTime inicio,
            LocalDateTime fin) {

        if (inicio == null || fin == null || inicio.isAfter(fin)) {
            throw new IllegalArgumentException(
                    "Rango de fechas no valido"
            );
        }

        return movimientoRepository.findByFechaMovimientoBetween(
                inicio, fin
        );
    }
}
