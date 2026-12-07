
package pe.maxstore.service;

import pe.maxstore.model.Venta;
import pe.maxstore.model.Pedido;
import pe.maxstore.model.MovimientoInventario;

import pe.maxstore.repository.VentaRepository;
import pe.maxstore.repository.PedidoRepository;
import pe.maxstore.repository.MovimientoInventarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReporteService {

    private final VentaRepository ventaRepository;
    private final PedidoRepository pedidoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public ReporteService(
            VentaRepository ventaRepository,
            PedidoRepository pedidoRepository,
            MovimientoInventarioRepository movimientoRepository) {

        this.ventaRepository = ventaRepository;
        this.pedidoRepository = pedidoRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<Venta> reporteVentas(
            LocalDate inicio,
            LocalDate fin) {

        validarFechas(inicio, fin);

        LocalDateTime desde = inicio.atStartOfDay();

        LocalDateTime hasta = fin.plusDays(1).atStartOfDay();

        return ventaRepository
                .findByFechaVentaBetween(desde, hasta)
                .stream()
                .filter(v -> v.getFechaVenta().isBefore(hasta))
                .filter(v ->
                        v.getEstado() == Venta.EstadoVenta.REGISTRADA
                )
                .toList();
    }

    public List<Pedido> reportePedidos(
            LocalDate inicio,
            LocalDate fin) {

        validarFechas(inicio, fin);

        LocalDateTime hasta = fin.plusDays(1).atStartOfDay();

        return pedidoRepository
                .findByFechaPedidoBetween(
                        inicio.atStartOfDay(), hasta
                )
                .stream()
                .filter(p -> p.getFechaPedido().isBefore(hasta))
                .toList();
    }

    public List<MovimientoInventario> reporteInventario(
            LocalDate inicio,
            LocalDate fin) {

        validarFechas(inicio, fin);

        LocalDateTime hasta = fin.plusDays(1).atStartOfDay();

        return movimientoRepository
                .findByFechaMovimientoBetween(
                        inicio.atStartOfDay(), hasta
                )
                .stream()
                .filter(m ->
                        m.getFechaMovimiento().isBefore(hasta)
                )
                .toList();
    }

    public BigDecimal calcularTotalVentas(
            LocalDate inicio,
            LocalDate fin) {

        return reporteVentas(inicio, fin)
                .stream()
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String exportarVentasCSV(
            LocalDate inicio,
            LocalDate fin) {

        StringBuilder csv = new StringBuilder();

        csv.append(
                "Codigo,Fecha,Metodo de pago,Estado,Total\r\n"
        );

        for (Venta venta : reporteVentas(inicio, fin)) {

            csv.append(escaparCSV(venta.getCodigoVenta()))
                    .append(",");

            csv.append(escaparCSV(
                            venta.getFechaVenta().toString()))
                    .append(",");

            csv.append(escaparCSV(
                            venta.getMetodoPago().name()))
                    .append(",");

            csv.append(escaparCSV(
                            venta.getEstado().name()))
                    .append(",");

            csv.append(venta.getTotal().toPlainString())
                    .append("\r\n");
        }

        return csv.toString();
    }

    private String escaparCSV(String valor) {

        if (valor == null) {
            return "\"\"";
        }

        String limpio = valor.stripLeading();

        if (!limpio.isEmpty()
                && "=+-@\t\r\n".indexOf(
                limpio.charAt(0)) >= 0) {

            valor = "'" + valor;
        }

        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private void validarFechas(
            LocalDate inicio,
            LocalDate fin) {

        if (inicio == null
                || fin == null
                || inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "Rango de fechas no valido"
            );
        }
    }
}
