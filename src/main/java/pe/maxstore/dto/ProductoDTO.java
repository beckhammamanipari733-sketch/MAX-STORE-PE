
package pe.maxstore.dto;

import java.math.BigDecimal;

public class ProductoDTO {
    private BigDecimal precioMediaDocena;
    public BigDecimal getPrecioMediaDocena() { return precioMediaDocena; }
    public void setPrecioMediaDocena(BigDecimal valor) { this.precioMediaDocena=valor; }
    private BigDecimal precioDocena;
    public BigDecimal getPrecioDocena() { return precioDocena; }
    public void setPrecioDocena(BigDecimal valor) { this.precioDocena=valor; }
    private BigDecimal precioCaja;
    public BigDecimal getPrecioCaja() { return precioCaja; }
    public void setPrecioCaja(BigDecimal valor) { this.precioCaja=valor; }
    private Integer unidadesCaja;
    public Integer getUnidadesCaja() { return unidadesCaja; }
    public void setUnidadesCaja(Integer valor) { this.unidadesCaja=valor; }


    private String codigo;

    private String nombre;

    private String descripcion;

    private Integer idCategoria;

    private BigDecimal precioCompra;

    private BigDecimal precioVenta;

    private Integer stockMinimo = 5;

    public ProductoDTO() {
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(Integer idCategoria) {
        this.idCategoria = idCategoria;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }
}
