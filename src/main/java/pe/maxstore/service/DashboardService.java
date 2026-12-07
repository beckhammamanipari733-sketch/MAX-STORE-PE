
package pe.maxstore.service;

import pe.maxstore.model.Pedido;
import pe.maxstore.model.Venta;
import pe.maxstore.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;
    private final VentaRepository ventaRepository;
    private final PedidoRepository pedidoRepository;

    public DashboardService(
            ProductoRepository productoRepository,
            ClienteRepository clienteRepository,
            VentaRepository ventaRepository,
            PedidoRepository pedidoRepository) {

        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
        this.ventaRepository = ventaRepository;
        this.pedidoRepository = pedidoRepository;
    }

    public Map<String, Object> obtenerResumen() {

        LocalDate hoy = LocalDate.now(
                ZoneId.of("America/Lima")
        );

        LocalDateTime inicio = hoy.atStartOfDay();

        LocalDateTime fin = hoy.plusDays(1).atStartOfDay();

        var ventasHoy = ventaRepository
                .findByFechaVentaBetween(inicio, fin)
                .stream()
                .filter(v -> v.getFechaVenta().isBefore(fin))
                .filter(v ->
                        v.getEstado() == Venta.EstadoVenta.REGISTRADA
                )
                .toList();

        BigDecimal ingresosHoy = ventasHoy.stream()
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> resumen = new LinkedHashMap<>();

        resumen.put(
                "productosActivos",
                productoRepository.findByActivoTrue().size()
        );

        resumen.put(
                "clientesActivos",
                clienteRepository.findByActivoTrue().size()
        );

        resumen.put(
                "productosStockBajo",
                productoRepository
                        .findProductosConStockBajo().size()
        );

        resumen.put(
                "pedidosPendientes",
                pedidoRepository.countByEstado(
                        Pedido.EstadoPedido.PENDIENTE
                )
        );

        resumen.put("ventasHoy", ventasHoy.size());

        resumen.put("ingresosHoy", ingresosHoy);

        return resumen;
    }
}
