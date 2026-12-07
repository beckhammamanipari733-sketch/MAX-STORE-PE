
package pe.maxstore.service;

import pe.maxstore.dto.DetalleVentaDTO;
import pe.maxstore.model.*;
import pe.maxstore.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class VentaService {

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final InventarioService inventarioService;
    private final AuditoriaService auditoriaService;
    private final CajaService cajaService;

    public VentaService(
            VentaRepository ventaRepository,
            DetalleVentaRepository detalleRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            InventarioService inventarioService,
            AuditoriaService auditoriaService, CajaService cajaService) {
        this.cajaService = cajaService;

        this.ventaRepository = ventaRepository;
        this.detalleRepository = detalleRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.inventarioService = inventarioService;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public Venta registrarVentaCaja(Integer idUsuario,Integer idCliente,Venta.MetodoPago metodoPago,List<DetalleVentaDTO> detalles,BigDecimal recibido) {
        return registrarVentaCaja(idUsuario,idCliente,metodoPago,detalles,recibido,"NOTA",null,null);
    }

    @Transactional
    public Venta registrarVentaCaja(Integer idUsuario,Integer idCliente,Venta.MetodoPago metodoPago,List<DetalleVentaDTO> detalles,BigDecimal recibido,String tipo,String documento,String nombre) {
        if (!List.of("NOTA","BOLETA","FACTURA").contains(tipo)) throw new IllegalArgumentException("Tipo de comprobante inválido");
        documento=documento==null?"":documento.trim(); nombre=nombre==null?"":nombre.trim();
        if (nombre.length()>200 || documento.length()>20) throw new IllegalArgumentException("Datos de comprobante demasiado largos");
        if (tipo.equals("FACTURA") && (!documento.matches("[0-9]{11}") || nombre.isBlank())) throw new IllegalArgumentException("Factura: RUC de 11 dígitos y razón social obligatorios");
        if (tipo.equals("BOLETA") && !documento.isEmpty() && (!documento.matches("[0-9]{8}") || nombre.isBlank())) throw new IllegalArgumentException("Boleta: DNI de 8 dígitos y nombre obligatorios si se identifica al cliente");
        Venta venta=registrarVenta(idUsuario,idCliente,metodoPago,detalles);
        venta.setTipoComprobante(tipo);
        venta.setDocumentoComprobante(documento.isEmpty()?null:documento);
        venta.setNombreComprobante(nombre.isEmpty()?null:nombre);
        BigDecimal base=venta.getTotal().divide(new BigDecimal("1.18"),2,java.math.RoundingMode.HALF_UP);
        venta.setBaseComprobante(base);
        venta.setIgvComprobante(venta.getTotal().subtract(base));
        ventaRepository.save(venta);
        cajaService.cobrar(idUsuario,venta.getIdVenta(),metodoPago.name(),venta.getTotal(),recibido);
        return venta;
    }

    @Transactional
    public Venta registrarVenta(
            Integer idUsuario,
            Integer idCliente,
            Venta.MetodoPago metodoPago,
            List<DetalleVentaDTO> detalles) {

        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException(
                    "La venta debe contener productos"
            );
        }

        if (metodoPago != Venta.MetodoPago.EFECTIVO && metodoPago != Venta.MetodoPago.YAPE) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un metodo de pago"
            );
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));

        if (!usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "Usuario desactivado"
            );
        }

        Cliente cliente = null;

        if (idCliente != null) {

            cliente = clienteRepository.findById(idCliente)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Cliente no encontrado"
                    ));

            if (!cliente.isActivo()) {
                throw new IllegalArgumentException(
                        "Cliente desactivado"
                );
            }
        }

        Map<Integer, Integer> cantidades = new TreeMap<>();

        for (DetalleVentaDTO detalle : detalles) {

            if (detalle == null
                    || detalle.getIdProducto() == null
                    || detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {

                throw new IllegalArgumentException(
                        "Detalle de venta no valido"
                );
            }

            cantidades.merge(
                    detalle.getIdProducto(),
                    detalle.getCantidad(),
                    Math::addExact
            );
        }

        Venta venta = new Venta();

        venta.setCodigoVenta(generarCodigo());
        venta.setUsuario(usuario);
        venta.setCliente(cliente);
        venta.setMetodoPago(metodoPago);
        venta.setEstado(Venta.EstadoVenta.REGISTRADA);
        venta.setTotal(BigDecimal.ZERO);

        venta = ventaRepository.save(venta);

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> item
                : cantidades.entrySet()) {

            Producto producto = productoRepository
                    .buscarConBloqueo(item.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado"
                    ));

            if (!producto.isActivo()
                    || !producto.getCategoria().isActivo()) {

                throw new IllegalArgumentException(
                        "Producto no disponible: "
                                + producto.getNombre()
                );
            }

            int cantidad = item.getValue();

            BigDecimal precio = producto.precioParaCantidad(cantidad);

            BigDecimal subtotal = precio.multiply(
                    BigDecimal.valueOf(cantidad)
            );

            total = total.add(subtotal);

            if (total.compareTo(
                    new BigDecimal("9999999999.99")) > 0) {

                throw new IllegalArgumentException(
                        "El importe supera el limite permitido"
                );
            }

            inventarioService.registrarSalida(
                    producto.getIdProducto(),
                    idUsuario,
                    cantidad,
                    "Venta " + venta.getCodigoVenta()
            );

            DetalleVenta detalle = new DetalleVenta();

            detalle.setVenta(venta);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);
            detalle.setCostoUnitarioHistorico(producto.getPrecioCompra());

            detalleRepository.save(detalle);
        }

        venta.setTotal(total);

        ventaRepository.save(venta);

        auditoriaService.registrar(
                idUsuario,
                "REGISTRAR",
                "VENTAS",
                venta.getIdVenta(),
                "Venta registrada: " + venta.getCodigoVenta()
        );

        return venta;
    }

    public List<Venta> listarTodas() {
        return ventaRepository.findAll();
    }

    public Venta buscarPorId(Integer idVenta) {

        return ventaRepository.findById(idVenta)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Venta no encontrada"
                ));
    }

    public List<DetalleVenta> listarDetalles(Integer idVenta) {

        return detalleRepository.findByVenta_IdVenta(idVenta);
    }

    public List<Venta> listarPorFechas(
            LocalDateTime inicio,
            LocalDateTime fin) {

        if (inicio == null
                || fin == null
                || inicio.isAfter(fin)) {

            throw new IllegalArgumentException(
                    "Rango de fechas no valido"
            );
        }

        return ventaRepository.findByFechaVentaBetween(
                inicio, fin
        );
    }

    private String generarCodigo() {

        return "V-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 24)
                .toUpperCase();
    }
}
