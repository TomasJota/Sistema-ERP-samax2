package com.samax2.repositorio;

import com.samax2.modelo.PagoPendienteProveedor;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PagoProveedorRepositorio {

    public void guardar(PagoPendienteProveedor pago) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (pago.getId() == null) {
                em.persist(pago);
            } else {
                em.merge(pago);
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

    public void marcarComoPagado(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            PagoPendienteProveedor pago = em.find(PagoPendienteProveedor.class, id);
            if (pago != null) {
                pago.setEstado(PagoPendienteProveedor.ESTADO_PAGADO);
                em.merge(pago);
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

    public void eliminar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            PagoPendienteProveedor pago = em.find(PagoPendienteProveedor.class, id);
            if (pago != null) {
                em.remove(pago);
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

    public List<PagoPendienteProveedor> obtenerPorProveedor(Long proveedorId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM PagoPendienteProveedor p WHERE p.proveedor.id = :provId "
                            + "ORDER BY CASE WHEN p.estado = 'PENDIENTE' THEN 0 ELSE 1 END, p.anio ASC, p.mes ASC, p.dia ASC",
                    PagoPendienteProveedor.class)
                    .setParameter("provId", proveedorId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<PagoPendienteProveedor> obtenerTodosPendientes() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM PagoPendienteProveedor p WHERE p.estado = :estado "
                            + "ORDER BY p.anio ASC, p.mes ASC, p.dia ASC",
                    PagoPendienteProveedor.class)
                    .setParameter("estado", PagoPendienteProveedor.ESTADO_PENDIENTE)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Devuelve los pagos pendientes que ya vencieron o vencen dentro de los próximos N días.
     */
    public List<PagoPendienteProveedor> obtenerUrgentes(int diasAnticipacion) {
        List<PagoPendienteProveedor> pendientes = obtenerTodosPendientes();
        List<PagoPendienteProveedor> urgentes = new ArrayList<>();
        for (PagoPendienteProveedor p : pendientes) {
            if (p.esUrgente(diasAnticipacion)) {
                urgentes.add(p);
            }
        }
        return urgentes;
    }

    /**
     * Retorna un mapa con el total pendiente ($) por cada ID de proveedor.
     */
    public Map<Long, Double> obtenerTotalesPendientesPorProveedor() {
        EntityManager em = JPAUtil.getEntityManager();
        Map<Long, Double> mapa = new HashMap<>();
        try {
            List<Object[]> filas = em.createQuery(
                    "SELECT p.proveedor.id, SUM(p.montoDolar) FROM PagoPendienteProveedor p "
                            + "WHERE p.estado = :estado GROUP BY p.proveedor.id",
                    Object[].class)
                    .setParameter("estado", PagoPendienteProveedor.ESTADO_PENDIENTE)
                    .getResultList();

            for (Object[] fila : filas) {
                Long provId = (Long) fila[0];
                Double suma = (Double) fila[1];
                if (provId != null && suma != null) {
                    mapa.put(provId, suma);
                }
            }
        } finally {
            em.close();
        }
        return mapa;
    }
}
