
package pe.maxstore.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ventas")
public class Venta {

    public enum MetodoPago {
        EFECTIVO,
        YAPE,
        PLIN,
        TARJETA,
        TRANSFERENCIA
    }

    public enum EstadoVenta {
        REGISTRADA,
        ANULADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    private Integer idVenta;

    @Column(name = "codigo_venta", nullable = false, unique = true, length = 30)
    private String codigoVenta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false)
    private MetodoPago metodoPago;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoVenta estado = EstadoVenta.REGISTRADA;

    @Column(name = "observacion", length = 255)
    private String observacion;

    @Column(name = "fecha_venta", nullable = false, updatable = false)
    private LocalDateTime fechaVenta;


    @Column(name = "tipo_comprobante", length = 20)
    private String tipoComprobante;
    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String valor) { this.tipoComprobante=valor; }

    @Column(name = "documento_comprobante", length = 20)
    private String documentoComprobante;
    public String getDocumentoComprobante() { return documentoComprobante; }
    public void setDocumentoComprobante(String valor) { this.documentoComprobante=valor; }

    @Column(name = "nombre_comprobante", length = 200)
    private String nombreComprobante;
    public String getNombreComprobante() { return nombreComprobante; }
    public void setNombreComprobante(String valor) { this.nombreComprobante=valor; }

    @Column(name = "base_comprobante", precision = 12, scale = 2)
    private BigDecimal baseComprobante;
    public BigDecimal getBaseComprobante() { return baseComprobante; }
    public void setBaseComprobante(BigDecimal valor) { this.baseComprobante=valor; }

    @Column(name = "igv_comprobante", precision = 12, scale = 2)
    private BigDecimal igvComprobante;
    public BigDecimal getIgvComprobante() { return igvComprobante; }
    public void setIgvComprobante(BigDecimal valor) { this.igvComprobante=valor; }

    public Venta() {
    }

    @PrePersist
    public void prePersist() {
        if (fechaVenta == null) {
            fechaVenta = LocalDateTime.now();
        }
    }

    public Integer getIdVenta() {
        return idVenta;
    }

    public void setIdVenta(Integer idVenta) {
        this.idVenta = idVenta;
    }

    public String getCodigoVenta() {
        return codigoVenta;
    }

    public void setCodigoVenta(String codigoVenta) {
        this.codigoVenta = codigoVenta;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public void setEstado(EstadoVenta estado) {
        this.estado = estado;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }

    public LocalDateTime getFechaVenta() {
        return fechaVenta;
    }

    public void setFechaVenta(LocalDateTime fechaVenta) {
        this.fechaVenta = fechaVenta;
    }
}
