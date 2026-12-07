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
@Table(name = "ventas_pagos")
public class VentaPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @Column(name = "metodo_pago", nullable = false)
    private String metodoPago;

    @Column(name = "monto_dolar", nullable = false)
    private Double montoDolar;

    @Column(name = "monto_bs", nullable = false)
    private Double montoBs;

    // Constructor vacío (Obligatorio para JPA)
    public VentaPago() {
    }

    public VentaPago(String metodoPago, Double montoDolar, Double montoBs) {
        this.metodoPago = metodoPago;
        this.montoDolar = montoDolar;
        this.montoBs = montoBs;
    }

    public VentaPago(Venta venta, String metodoPago, Double montoDolar, Double montoBs) {
        this.venta = venta;
        this.metodoPago = metodoPago;
        this.montoDolar = montoDolar;
        this.montoBs = montoBs;
    }

    public VentaPago(Long id, Venta venta, String metodoPago, Double montoDolar, Double montoBs) {
        this.id = id;
        this.venta = venta;
        this.metodoPago = metodoPago;
        this.montoDolar = montoDolar;
        this.montoBs = montoBs;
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

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public Double getMontoDolar() {
        return montoDolar;
    }

    public void setMontoDolar(Double montoDolar) {
        this.montoDolar = montoDolar;
    }

    public Double getMontoBs() {
        return montoBs;
    }

    public void setMontoBs(Double montoBs) {
        this.montoBs = montoBs;
    }
}
