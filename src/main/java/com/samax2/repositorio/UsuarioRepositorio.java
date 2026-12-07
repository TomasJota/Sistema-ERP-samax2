package com.samax2.repositorio;

import com.samax2.modelo.Usuario;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.util.List;

public class UsuarioRepositorio {
    
    // 1. Guardar o actualizar un usuario en la base de datos
    public void guardar (Usuario usuario){
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (usuario.getId() == null) {
                em.persist(usuario); // Nuevo registro
            } else {
                em.merge(usuario);   // Actualización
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
    
    // 2. Buscar un usuario por su nombre de usuario (username)
    // Esencial para validar duplicados y para el proceso de inicio de sesión (Login)
    public Usuario buscarPorUsuario(String username) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT u FROM Usuario u WHERE u.usuario = :user", Usuario.class)
                     .setParameter("user", username)
                     .getSingleResult();
        } catch (Exception e) {
            return null; // Retorna null si no existe un usuario con ese nombre
        } finally {
            em.close();
        }
    }

    // 3. Obtener la lista de todos los usuarios registrados
    public List<Usuario> obtenerTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT u FROM Usuario u", Usuario.class).getResultList();
        } finally {
            em.close();
        }
    }

    // 4. Eliminar un usuario por su ID
    public void eliminar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Usuario usuario = em.find(Usuario.class, id);
            if (usuario != null) {
                em.remove(usuario);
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
