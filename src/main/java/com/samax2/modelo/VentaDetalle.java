package com.samax2.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ventas_detalle")
public class VentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @Column(name = "producto_codigo", nullable = false)
    private String productoCodigo;

    @Column(name = "producto_nombre", nullable = false)
    private String productoNombre;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false)
    private Double precioUnitario;

    @Column(name = "costo_unitario")
    private Double costoUnitario = 0.0;

    @Column(name = "subtotal", nullable = false)
    private Double subtotal;

    @Column(name = "precio_unitario_bs", nullable = false)
    private Double precioUnitarioBs;

    @Column(name = "subtotal_bs", nullable = false)
    private Double subtotalBs;

    // Constructor vacío (Obligatorio para JPA)
    public VentaDetalle() {
    }

    public VentaDetalle(String productoCodigo, String productoNombre, Integer cantidad, 
                        Double precioUnitario, Double subtotal, 
                        Double precioUnitarioBs, Double subtotalBs) {
        this.productoCodigo = productoCodigo;
        this.productoNombre = productoNombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
        this.precioUnitarioBs = precioUnitarioBs;
        this.subtotalBs = subtotalBs;
    }

    public VentaDetalle(Venta venta, String productoCodigo, String productoNombre, Integer cantidad, 
                        Double precioUnitario, Double subtotal, 
                        Double precioUnitarioBs, Double subtotalBs) {
        this.venta = venta;
        this.productoCodigo = productoCodigo;
        this.productoNombre = productoNombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
        this.precioUnitarioBs = precioUnitarioBs;
        this.subtotalBs = subtotalBs;
    }

    public VentaDetalle(Long id, Venta venta, String productoCodigo, String productoNombre, Integer cantidad, 
                        Double precioUnitario, Double subtotal, 
                        Double precioUnitarioBs, Double subtotalBs) {
        this.id = id;
        this.venta = venta;
        this.productoCodigo = productoCodigo;
        this.productoNombre = productoNombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
        this.precioUnitarioBs = precioUnitarioBs;
        this.subtotalBs = subtotalBs;
    }

    // Getters y Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public String getProductoCodigo() {
        return productoCodigo;
    }

    public void setProductoCodigo(String productoCodigo) {
        this.productoCodigo = productoCodigo;
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public void setProductoNombre(String productoNombre) {
        this.productoNombre = productoNombre;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public Double getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(Double precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public Double getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(Double costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public Double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(Double subtotal) {
        this.subtotal = subtotal;
    }

    public Double getPrecioUnitarioBs() {
        return precioUnitarioBs;
    }

    public void setPrecioUnitarioBs(Double precioUnitarioBs) {
        this.precioUnitarioBs = precioUnitarioBs;
    }

    public Double getSubtotalBs() {
        return subtotalBs;
    }

    public void setSubtotalBs(Double subtotalBs) {
        this.subtotalBs = subtotalBs;
    }
}
