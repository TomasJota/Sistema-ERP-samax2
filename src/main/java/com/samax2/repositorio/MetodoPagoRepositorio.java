package com.samax2.repositorio;

import com.samax2.modelo.MetodoPago;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.util.List;

public class MetodoPagoRepositorio {

    public List<MetodoPago> obtenerTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<MetodoPago> lista = em.createQuery("SELECT m FROM MetodoPago m ORDER BY m.nombre ASC", MetodoPago.class)
                    .getResultList();
            if (lista.isEmpty()) {
                inicializarMetodosPorDefecto();
                return em.createQuery("SELECT m FROM MetodoPago m ORDER BY m.nombre ASC", MetodoPago.class)
                        .getResultList();
            }
            return lista;
        } finally {
            em.close();
        }
    }

    private void inicializarMetodosPorDefecto() {
        String[] defaults = new String[]{"Divisas ($)", "Punto De Venta", "Pago Móvil", "Efectivo (Bs)", "Biopago"};
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            for (String nombre : defaults) {
                MetodoPago m = new MetodoPago(nombre);
                em.persist(m);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
        } finally {
            em.close();
        }
    }

    public void guardar(MetodoPago metodoPago) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (metodoPago.getId() == null) {
                em.persist(metodoPago);
            } else {
                em.merge(metodoPago);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
