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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "pagos_proveedores")
public class PagoPendienteProveedor {

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_PAGADO = "PAGADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @Column(name = "concepto", nullable = false)
    private String concepto;

    @Column(name = "monto_dolar", nullable = false)
    private Double montoDolar;

    @Column(name = "dia", nullable = false)
    private Integer dia;

    @Column(name = "mes", nullable = false)
    private Integer mes;

    @Column(name = "anio", nullable = false)
    private Integer anio;

    @Column(name = "nota", length = 1000)
    private String nota = "";

    @Column(name = "estado", nullable = false)
    private String estado = ESTADO_PENDIENTE;

    public PagoPendienteProveedor() {
    }

    public PagoPendienteProveedor(Proveedor proveedor, String concepto, Double montoDolar,
                                  Integer dia, Integer mes, Integer anio, String nota) {
        this.proveedor = proveedor;
        this.concepto = concepto;
        this.montoDolar = montoDolar;
        this.dia = dia;
        this.mes = mes;
        this.anio = anio;
        this.nota = (nota != null) ? nota : "";
        this.estado = ESTADO_PENDIENTE;
    }

    public LocalDate getFechaLimite() {
        if (anio == null || mes == null || dia == null) {
            return null;
        }
        try {
            return LocalDate.of(anio, mes, dia);
        } catch (Exception e) {
            return null;
        }
    }

    public String getFechaLimiteFormateada() {
        if (dia == null || mes == null || anio == null) {
            return "--/--/----";
        }
        return String.format("%02d/%02d/%04d", dia, mes, anio);
    }

    public boolean esPendiente() {
        return ESTADO_PENDIENTE.equalsIgnoreCase(estado);
    }

    public boolean esUrgente(int diasAnticipacion) {
        if (!esPendiente()) {
            return false;
        }
        LocalDate fechaLimite = getFechaLimite();
        if (fechaLimite == null) {
            return false;
        }
        return !fechaLimite.isAfter(LocalDate.now().plusDays(diasAnticipacion));
    }

    public String getEtiquetaEstado() {
        if (!esPendiente()) {
            return "PAGADO";
        }
        LocalDate fechaLimite = getFechaLimite();
        if (fechaLimite == null) {
            return "PENDIENTE";
        }
        long diasRestantes = ChronoUnit.DAYS.between(LocalDate.now(), fechaLimite);
        if (diasRestantes < 0) {
            return "VENCIDO (" + Math.abs(diasRestantes) + " d)";
        } else if (diasRestantes == 0) {
            return "VENCE HOY";
        } else if (diasRestantes <= 7) {
            return "PRÓXIMO (" + diasRestantes + " d)";
        }
        return "PENDIENTE";
    }

    // Getters y Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public String getConcepto() {
        return concepto;
    }

    public void setConcepto(String concepto) {
        this.concepto = concepto;
    }

    public Double getMontoDolar() {
        return montoDolar;
    }

    public void setMontoDolar(Double montoDolar) {
        this.montoDolar = montoDolar;
    }

    public Integer getDia() {
        return dia;
    }

    public void setDia(Integer dia) {
        this.dia = dia;
    }

    public Integer getMes() {
        return mes;
    }

    public void setMes(Integer mes) {
        this.mes = mes;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = (nota != null) ? nota : "";
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
