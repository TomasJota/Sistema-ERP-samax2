package com.samax2.repositorio;

import com.samax2.modelo.Proveedor;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.util.List;

public class ProveedorRepositorio {

    public void guardar(Proveedor proveedor) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (proveedor.getId() == null) {
                em.persist(proveedor);
            } else {
                em.merge(proveedor);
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

    public Proveedor buscarPorId(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Proveedor.class, id);
        } finally {
            em.close();
        }
    }

    public List<Proveedor> obtenerTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Proveedor p ORDER BY p.nombre ASC", Proveedor.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Proveedor> buscarPorNombre(String filtro) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Proveedor p WHERE LOWER(p.nombre) LIKE LOWER(:filtro) ORDER BY p.nombre ASC", Proveedor.class)
                    .setParameter("filtro", "%" + filtro + "%")
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public void eliminar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Proveedor proveedor = em.find(Proveedor.class, id);
            if (proveedor != null) {
                em.createQuery("DELETE FROM PagoPendienteProveedor p WHERE p.proveedor.id = :provId")
                        .setParameter("provId", id)
                        .executeUpdate();
                em.remove(proveedor);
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
