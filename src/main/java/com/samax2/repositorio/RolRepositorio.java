package com.samax2.repositorio;

import com.samax2.modelo.Rol;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.util.List;

public class RolRepositorio {
    // Guardar o actualizar un rol
    public void guardar(Rol rol) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (rol.getId() == null) {
                em.persist(rol);
            } else {
                em.merge(rol);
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

    // Buscar rol directamente por su nombre (ej: "ADMINISTRADOR")
    public Rol buscarPorNombre(String nombre) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT r FROM Rol r WHERE r.nombre = :nombre", Rol.class)
                     .setParameter("nombre", nombre)
                     .getSingleResult();
        } catch (Exception e) {
            return null; // Si no existe el rol con ese nombre
        } finally {
            em.close();
        }
    }

    // Obtener los 2 o 3 roles para cargarlos en los desplegables de JavaFX
    public List<Rol> obtenerTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT r FROM Rol r", Rol.class).getResultList();
        } finally {
            em.close();
        }
    }
}
