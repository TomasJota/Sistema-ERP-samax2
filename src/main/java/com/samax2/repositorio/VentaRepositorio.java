package com.samax2.repositorio;

import com.samax2.modelo.Producto;
import com.samax2.modelo.Venta;
import com.samax2.modelo.VentaDetalle;
import com.samax2.util.JPAUtil;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;

public class VentaRepositorio {

    public void guardarVenta(Venta venta) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            // 1. Guardar la venta con sus relaciones en cascada
            em.persist(venta);

            // 2. Descontar el stock de cada producto en la venta
            if (venta.getDetalles() != null) {
                for (VentaDetalle detalle : venta.getDetalles()) {
                    try {
                        Long productoId = Long.parseLong(detalle.getProductoCodigo());
                        Producto prod = em.find(Producto.class, productoId);
                        if (prod != null) {
                            int nuevoStock = Math.max(0, prod.getCantidad() - detalle.getCantidad());
                            prod.setCantidad(nuevoStock);
                            em.merge(prod);
                        }
                    } catch (NumberFormatException ignored) {
                        // Si el código no es un ID numérico, buscar por nombre
                        List<Producto> prods = em.createQuery("SELECT p FROM Producto p WHERE p.nombre = :nom", Producto.class)
                                .setParameter("nom", detalle.getProductoNombre())
                                .getResultList();
                        if (!prods.isEmpty()) {
                            Producto prod = prods.get(0);
                            int nuevoStock = Math.max(0, prod.getCantidad() - detalle.getCantidad());
                            prod.setCantidad(nuevoStock);
                            em.merge(prod);
                        }
                    }
                }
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

    public List<Venta> obtenerTodas() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT DISTINCT v FROM Venta v LEFT JOIN FETCH v.pagos ORDER BY v.id DESC", Venta.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Venta> buscarFiltradas(String vendedorFiltro, Integer dia, Integer mes, Integer anio) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT DISTINCT v FROM Venta v LEFT JOIN FETCH v.pagos WHERE 1=1 ");
            if (vendedorFiltro != null && !vendedorFiltro.trim().isEmpty()) {
                jpql.append(" AND (LOWER(v.usuario.nombre) LIKE LOWER(:vendedor) OR LOWER(v.usuario.usuario) LIKE LOWER(:vendedor)) ");
            }
            if (dia != null) {
                jpql.append(" AND v.dia = :dia ");
            }
            if (mes != null) {
                jpql.append(" AND v.mes = :mes ");
            }
            if (anio != null) {
                jpql.append(" AND v.anio = :anio ");
            }
            jpql.append(" ORDER BY v.id DESC");

            var query = em.createQuery(jpql.toString(), Venta.class);
            if (vendedorFiltro != null && !vendedorFiltro.trim().isEmpty()) {
                query.setParameter("vendedor", "%" + vendedorFiltro.trim() + "%");
            }
            if (dia != null) {
                query.setParameter("dia", dia);
            }
            if (mes != null) {
                query.setParameter("mes", mes);
            }
            if (anio != null) {
                query.setParameter("anio", anio);
            }
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public List<Integer> obtenerAniosDisponibles() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT DISTINCT v.anio FROM Venta v WHERE v.anio IS NOT NULL ORDER BY v.anio DESC", Integer.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<VentaDetalle> obtenerDetallesPorPeriodo(Integer dia, Integer mes, Integer anio) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT d FROM VentaDetalle d JOIN FETCH d.venta v WHERE 1=1 ");
            if (dia != null) {
                jpql.append(" AND v.dia = :dia ");
            }
            if (mes != null) {
                jpql.append(" AND v.mes = :mes ");
            }
            if (anio != null) {
                jpql.append(" AND v.anio = :anio ");
            }
            var query = em.createQuery(jpql.toString(), VentaDetalle.class);
            if (dia != null) {
                query.setParameter("dia", dia);
            }
            if (mes != null) {
                query.setParameter("mes", mes);
            }
            if (anio != null) {
                query.setParameter("anio", anio);
            }
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public long contarVentasHoy() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            LocalDate hoy = LocalDate.now();
            return em.createQuery(
                    "SELECT COUNT(v) FROM Venta v WHERE v.dia = :dia AND v.mes = :mes AND v.anio = :anio",
                    Long.class)
                    .setParameter("dia", hoy.getDayOfMonth())
                    .setParameter("mes", hoy.getMonthValue())
                    .setParameter("anio", hoy.getYear())
                    .getSingleResult();
        } catch (Exception e) {
            return 0;
        } finally {
            em.close();
        }
    }

    public Double sumarTotalVentasHoy() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            LocalDate hoy = LocalDate.now();
            Double total = em.createQuery(
                    "SELECT SUM(v.total) FROM Venta v WHERE v.dia = :dia AND v.mes = :mes AND v.anio = :anio",
                    Double.class)
                    .setParameter("dia", hoy.getDayOfMonth())
                    .setParameter("mes", hoy.getMonthValue())
                    .setParameter("anio", hoy.getYear())
                    .getSingleResult();
            return (total != null) ? total : 0.0;
        } catch (Exception e) {
            return 0.0;
        } finally {
            em.close();
        }
    }

    public void eliminar(Long id) {
        eliminar(id, false);
    }

    /**
     * Elimina una venta junto con todos sus detalles (productos vendidos) y pagos asociados.
     * Opcionalmente repone al inventario la cantidad de productos descontados en esa venta.
     */
    public void eliminar(Long id, boolean reponerStock) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Venta venta = em.find(Venta.class, id);
            if (venta != null) {
                if (reponerStock && venta.getDetalles() != null) {
                    for (VentaDetalle detalle : venta.getDetalles()) {
                        Producto prod = buscarProductoParaDetalle(em, detalle);
                        if (prod != null && detalle.getCantidad() != null) {
                            int stockActual = (prod.getCantidad() != null) ? prod.getCantidad() : 0;
                            prod.setCantidad(stockActual + detalle.getCantidad());
                            em.merge(prod);
                        }
                    }
                }
                // Eliminar detalles y pagos explícitamente antes de remover la venta (cascade + orphanRemoval)
                em.createQuery("DELETE FROM VentaDetalle d WHERE d.venta.id = :ventaId")
                        .setParameter("ventaId", id)
                        .executeUpdate();
                em.createQuery("DELETE FROM VentaPago p WHERE p.venta.id = :ventaId")
                        .setParameter("ventaId", id)
                        .executeUpdate();
                em.createQuery("DELETE FROM Venta v WHERE v.id = :ventaId")
                        .setParameter("ventaId", id)
                        .executeUpdate();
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

    private Producto buscarProductoParaDetalle(EntityManager em, VentaDetalle detalle) {
        if (detalle.getProductoCodigo() != null) {
            try {
                Long productoId = Long.parseLong(detalle.getProductoCodigo().trim());
                Producto prod = em.find(Producto.class, productoId);
                if (prod != null) {
                    return prod;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (detalle.getProductoNombre() != null) {
            List<Producto> prods = em.createQuery("SELECT p FROM Producto p WHERE p.nombre = :nom", Producto.class)
                    .setParameter("nom", detalle.getProductoNombre())
                    .getResultList();
            if (!prods.isEmpty()) {
                return prods.get(0);
            }
        }
        return null;
    }
}
