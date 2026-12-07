
package pe.maxstore.service;

import pe.maxstore.dto.DetalleVentaDTO;
import pe.maxstore.model.*;
import pe.maxstore.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final HistorialPedidoRepository historialRepository;
    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public PedidoService(
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detalleRepository,
            HistorialPedidoRepository historialRepository,
            ProductoRepository productoRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService) {

        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.historialRepository = historialRepository;
        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public Pedido registrarPedido(
            Integer idCliente,
            Integer idUsuario,
            List<DetalleVentaDTO> detalles,
            String observacion) {

        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException(
                    "El pedido debe contener productos"
            );
        }

        if (observacion != null
                && observacion.length() > 500) {

            throw new IllegalArgumentException(
                    "Observacion demasiado larga"
            );
        }

        Cliente cliente = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado"
                ));

        Usuario usuario = idUsuario == null ? null : usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));

        if (!cliente.isActivo() || (usuario != null && !usuario.isActivo())) {
            throw new IllegalArgumentException(
                    "Cliente o usuario desactivado"
            );
        }

        Map<Integer, Integer> cantidades = new TreeMap<>();

        for (DetalleVentaDTO item : detalles) {

            if (item == null
                    || item.getIdProducto() == null
                    || item.getCantidad() == null
                    || item.getCantidad() <= 0) {

                throw new IllegalArgumentException(
                        "Detalle de pedido no valido"
                );
            }

            cantidades.merge(
                    item.getIdProducto(),
                    item.getCantidad(),
                    Math::addExact
            );
        }

        Pedido pedido = new Pedido();

        pedido.setCodigoPedido(generarCodigo());
        pedido.setCliente(cliente);
        pedido.setUsuario(usuario);
        pedido.setEstado(Pedido.EstadoPedido.PENDIENTE);
        pedido.setObservacion(observacion);
        pedido.setTotal(BigDecimal.ZERO);

        pedido = pedidoRepository.save(pedido);

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> item
                : cantidades.entrySet()) {

            Producto producto = productoRepository
                    .findById(item.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado"
                    ));

            if (!producto.isActivo()
                    || !producto.getCategoria().isActivo()) {

                throw new IllegalArgumentException(
                        "Producto no disponible"
                );
            }

            if (idUsuario == null && item.getValue() > producto.getStock()) throw new IllegalArgumentException("Stock insuficiente");
            BigDecimal precio = producto.precioParaCantidad(item.getValue());

            BigDecimal subtotal = precio.multiply(
                    BigDecimal.valueOf(item.getValue())
            );

            total = total.add(subtotal);

            if (total.compareTo(
                    new BigDecimal("9999999999.99")) > 0) {

                throw new IllegalArgumentException(
                        "El importe supera el limite permitido"
                );
            }

            DetallePedido detalle = new DetallePedido();

            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getValue());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);

            detalleRepository.save(detalle);
        }

        pedido.setTotal(total);

        pedidoRepository.save(pedido);

        HistorialPedido historial = new HistorialPedido();

        historial.setPedido(pedido);
        historial.setUsuario(usuario);
        historial.setEstadoAnterior(null);
        historial.setEstadoNuevo(Pedido.EstadoPedido.PENDIENTE);
        historial.setObservacion("Pedido registrado");

        historialRepository.save(historial);

        auditoriaService.registrar(
                idUsuario,
                "REGISTRAR",
                "PEDIDOS",
                pedido.getIdPedido(),
                "Pedido registrado: " + pedido.getCodigoPedido()
        );

        return pedido;
    }

    public List<Pedido> listarTodos() {
        return pedidoRepository.findAll();
    }

    public Pedido buscarPorId(Integer idPedido) {

        return pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Pedido no encontrado"
                ));
    }

    public List<Pedido> listarPorEstado(
            Pedido.EstadoPedido estado) {

        return pedidoRepository
                .findByEstadoOrderByFechaPedidoDesc(estado);
    }

    public List<DetallePedido> listarDetalles(
            Integer idPedido) {

        return detalleRepository.findByPedido_IdPedido(idPedido);
    }

    public List<HistorialPedido> listarHistorial(
            Integer idPedido) {

        return historialRepository
                .findByPedido_IdPedidoOrderByFechaCambioAsc(
                        idPedido
                );
    }

    @org.springframework.beans.factory.annotation.Autowired private InventarioService inventario;
    @org.springframework.beans.factory.annotation.Autowired private VentaRepository ventas;
    @org.springframework.beans.factory.annotation.Autowired private DetalleVentaRepository detallesVenta;

    @Transactional
    public void cambiarEstado(Integer id, Integer usuarioId, Pedido.EstadoPedido destino, String motivo, Venta.MetodoPago pago) {
        Pedido p = pedidoRepository.bloquear(id).orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        var anterior = p.getEstado();
        boolean reservado = anterior == Pedido.EstadoPedido.CONFIRMADO || anterior == Pedido.EstadoPedido.EN_PREPARACION || anterior == Pedido.EstadoPedido.LISTO_PARA_RECOJO;
        boolean valido = switch(anterior) {
            case PENDIENTE -> destino == Pedido.EstadoPedido.CONFIRMADO || destino == Pedido.EstadoPedido.CANCELADO;
            case CONFIRMADO -> destino == Pedido.EstadoPedido.EN_PREPARACION || destino == Pedido.EstadoPedido.CANCELADO;
            case EN_PREPARACION -> destino == Pedido.EstadoPedido.LISTO_PARA_RECOJO || destino == Pedido.EstadoPedido.CANCELADO;
            case LISTO_PARA_RECOJO -> destino == Pedido.EstadoPedido.ENTREGADO || destino == Pedido.EstadoPedido.CANCELADO;
            default -> false;
        };
        if (!valido) throw new IllegalArgumentException("Cambio de estado no permitido");
        Usuario u = usuarioRepository.findById(usuarioId).orElseThrow();
        if (!u.isActivo()) throw new IllegalArgumentException("Usuario inactivo");
        var items = detalleRepository.findByPedido_IdPedido(id).stream().sorted(java.util.Comparator.comparing(d -> d.getProducto().getIdProducto())).toList();
        if (destino == Pedido.EstadoPedido.CONFIRMADO) {
            for (var d : items) { var producto = productoRepository.buscarConBloqueo(d.getProducto().getIdProducto()).orElseThrow(); if (!producto.isActivo() || !producto.getCategoria().isActivo()) throw new IllegalArgumentException("Producto no disponible"); inventario.registrarSalida(producto.getIdProducto(), usuarioId, d.getCantidad(), "Reserva " + p.getCodigoPedido()); }
        }
        if (destino == Pedido.EstadoPedido.CANCELADO) {
            if (motivo == null || motivo.isBlank() || motivo.length()>255) throw new IllegalArgumentException("Indique motivo de cancelación (máximo 255 caracteres)");
            if (reservado) for (var d : items) inventario.registrarEntrada(d.getProducto().getIdProducto(), usuarioId, d.getCantidad(), "Liberación " + p.getCodigoPedido());
            p.setMotivoCancelacion(motivo);
        }
        if (destino == Pedido.EstadoPedido.ENTREGADO) {
            if (pago != Venta.MetodoPago.EFECTIVO && pago != Venta.MetodoPago.YAPE) throw new IllegalArgumentException("Seleccione Efectivo o Yape");
            Venta v = new Venta(); v.setCodigoVenta("V-"+UUID.randomUUID().toString().replace("-", "").substring(0,24)); v.setCliente(p.getCliente()); v.setUsuario(u); v.setMetodoPago(pago); v.setEstado(Venta.EstadoVenta.REGISTRADA); v.setTotal(p.getTotal()); v.setObservacion("Pedido " + p.getCodigoPedido());
            v = ventas.save(v);
            for (var d : items) { DetalleVenta dv = new DetalleVenta(); dv.setVenta(v); dv.setProducto(d.getProducto()); dv.setCantidad(d.getCantidad()); dv.setPrecioUnitario(d.getPrecioUnitario()); dv.setSubtotal(d.getSubtotal()); dv.setCostoUnitarioHistorico(d.getProducto().getPrecioCompra()); detallesVenta.save(dv); }
            p.setVenta(v); auditoriaService.registrar(usuarioId,"REGISTRAR","VENTAS",v.getIdVenta(),"Venta de pedido " + p.getCodigoPedido());
        }
        p.setEstado(destino); pedidoRepository.save(p);
        HistorialPedido h = new HistorialPedido(); h.setPedido(p); h.setUsuario(u); h.setEstadoAnterior(anterior); h.setEstadoNuevo(destino); h.setObservacion(destino == Pedido.EstadoPedido.CANCELADO ? motivo : "Cambio de estado"); historialRepository.save(h);
        auditoriaService.registrar(usuarioId,"ESTADO","PEDIDOS",id,anterior + " -> " + destino);
    }

    @Transactional(readOnly=true)
    public java.util.List<java.util.Map<String,Object>> detalleVisible(Integer id) {
        return detalleRepository.findByPedido_IdPedido(id).stream().map(d -> java.util.Map.<String,Object>of("nombre",d.getProducto().getNombre(),"cantidad",d.getCantidad(),"precio",d.getPrecioUnitario(),"subtotal",d.getSubtotal())).toList();
    }

    private String generarCodigo() {

        return "P-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 24)
                .toUpperCase();
    }
}
