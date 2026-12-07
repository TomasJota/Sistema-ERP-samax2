package com.samax2.repositorio;

import com.samax2.modelo.Producto;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ProductoRepositorio {

    public void guardar(Producto producto) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (producto.getId() == null) {
                em.persist(producto);
            } else {
                em.merge(producto);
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

    public Producto buscarPorId(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Producto.class, id);
        } finally {
            em.close();
        }
    }

    public List<Producto> obtenerTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Producto p ORDER BY p.nombre ASC", Producto.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Producto> buscarPorNombre(String filtro) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Producto p WHERE LOWER(p.nombre) LIKE LOWER(:filtro) ORDER BY p.nombre ASC", Producto.class)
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
            Producto producto = em.find(Producto.class, id);
            if (producto != null) {
                em.remove(producto);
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

    public long contarBajoStock(int limite) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(p) FROM Producto p WHERE p.cantidad <= :limite", Long.class)
                    .setParameter("limite", limite)
                    .getSingleResult();
        } catch (Exception e) {
            return 0;
        } finally {
            em.close();
        }
    }

    public List<Producto> obtenerBajoStock(int limite) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM Producto p WHERE p.cantidad <= :limite ORDER BY p.cantidad ASC, p.nombre ASC",
                    Producto.class)
                    .setParameter("limite", limite)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public long contarProximosVencer(int dias) {
        return obtenerProximosVencer(dias).size();
    }

    public List<Producto> obtenerProximosVencer(int dias) {
        List<Producto> todos = obtenerTodos();
        List<Producto> resultado = new ArrayList<>();
        if (todos == null) {
            return resultado;
        }

        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(dias);

        for (Producto p : todos) {
            LocalDate fechaVenc = parsearFechaProducto(p.getFechaVencimiento());
            if (fechaVenc != null && (fechaVenc.isBefore(limite) || fechaVenc.isEqual(limite))) {
                resultado.add(p);
            }
        }

        resultado.sort(Comparator.comparing(
                p -> parsearFechaProducto(p.getFechaVencimiento()),
                Comparator.nullsLast(Comparator.naturalOrder())));
        return resultado;
    }

    public LocalDate parsearFechaProducto(String fechaStr) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) {
            return null;
        }
        DateTimeFormatter[] formatters = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd")
        };
        String limpio = fechaStr.trim();
        for (DateTimeFormatter fmt : formatters) {
            try {
                return LocalDate.parse(limpio, fmt);
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
