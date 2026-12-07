package com.samax2.modelo;

/**
 *
 * @author Tomas Jota
 */

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name="tasaDolar")
public class TasaDolar implements Serializable {
    @Id
    @Column(name = "id")
    private Long id = 1L;
    
    @Column(name = "valor", nullable = false)
    private Double valor;

    @Column(name = "fecha_actualizacion")
    private String fechaActualizacion;
    
    // Constructores
    public TasaDolar() {
    }

    public TasaDolar(Double valor, String fechaActualizacion) {
        this.id = 1L;
        this.valor = valor;
        this.fechaActualizacion = fechaActualizacion;
    }

    // Getters y Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = 1L; // Forzamos siempre que sea 1
    }

    public Double getValor() {
        return valor;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }

    public String getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(String fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
    
}
