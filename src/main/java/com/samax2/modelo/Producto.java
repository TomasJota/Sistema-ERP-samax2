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
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    @Column(name = "precio", nullable = false)
    private Double precio;

    @Column(name = "precio_costo")
    private Double precioCosto = 0.0;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad = 0;

    @Column(name = "fecha_entrada")
    private String fechaEntrada;

    @Column(name = "fecha_vencimiento")
    private String fechaVencimiento;

    // Constructor vacío (Obligatorio para JPA)
    public Producto() {
    }

    public Producto(String nombre, Proveedor proveedor, Double precio, Integer cantidad, String fechaEntrada, String fechaVencimiento) {
        this(nombre, proveedor, 0.0, precio, cantidad, fechaEntrada, fechaVencimiento);
    }

    public Producto(String nombre, Proveedor proveedor, Double precioCosto, Double precio, Integer cantidad, String fechaEntrada, String fechaVencimiento) {
        this.nombre = nombre;
        this.proveedor = proveedor;
        this.precioCosto = (precioCosto != null) ? precioCosto : 0.0;
        this.precio = precio;
        this.cantidad = (cantidad != null) ? cantidad : 0;
        this.fechaEntrada = fechaEntrada;
        this.fechaVencimiento = fechaVencimiento;
    }

    public Producto(Long id, String nombre, Proveedor proveedor, Double precio, Integer cantidad, String fechaEntrada, String fechaVencimiento) {
        this.id = id;
        this.nombre = nombre;
        this.proveedor = proveedor;
        this.precioCosto = 0.0;
        this.precio = precio;
        this.cantidad = (cantidad != null) ? cantidad : 0;
        this.fechaEntrada = fechaEntrada;
        this.fechaVencimiento = fechaVencimiento;
    }

    public double getGananciaUnitaria() {
        double pv = (precio != null) ? precio : 0.0;
        double pc = (precioCosto != null) ? precioCosto : 0.0;
        return pv - pc;
    }

    public double getPorcentajeSobreCosto() {
        double pc = (precioCosto != null) ? precioCosto : 0.0;
        if (pc <= 0.0) {
            return 0.0;
        }
        return (getGananciaUnitaria() / pc) * 100.0;
    }

    public double getPorcentajeSobreVenta() {
        double pv = (precio != null) ? precio : 0.0;
        if (pv <= 0.0) {
            return 0.0;
        }
        return (getGananciaUnitaria() / pv) * 100.0;
    }

    // Getters y Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Double getPrecio() {
        return precio;
    }

    public void setPrecio(Double precio) {
        this.precio = precio;
    }

    public Double getPrecioCosto() {
        return precioCosto != null ? precioCosto : 0.0;
    }

    public void setPrecioCosto(Double precioCosto) {
        this.precioCosto = (precioCosto != null) ? precioCosto : 0.0;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = (cantidad != null) ? cantidad : 0;
    }

    public String getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(String fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public String getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(String fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
