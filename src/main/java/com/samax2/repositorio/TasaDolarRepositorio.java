package com.samax2.repositorio;

/**
 *
 * @author Tomas Jota
 */

import com.samax2.modelo.TasaDolar;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;

public class TasaDolarRepositorio {
    // Obtener la tasa guardada (ID = 1)
    public TasaDolar obtenerTasaActual() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(TasaDolar.class, 1L);
        } finally {
            em.close();
        }
    }

    // Guardar o actualizar la tasa en SQLite
    public void guardarOActualizar(Double nuevoValor, String fecha) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            TasaDolar tasa = em.find(TasaDolar.class, 1L);

            if (tasa == null) {
                // Si aún no existe el registro con ID 1, lo crea
                tasa = new TasaDolar(nuevoValor, fecha);
                em.persist(tasa);
            } else {
                // Si ya existe, actualiza sus campos
                tasa.setValor(nuevoValor);
                tasa.setFechaActualizacion(fecha);
                em.merge(tasa);
            }

            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            e.printStackTrace();
        } finally {
            em.close();
        }
    }
}
