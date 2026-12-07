package com.samax2.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Tomas Jota
 */
public class JPAUtil {

    private static final EntityManagerFactory emf;
    private static final DateTimeFormatter[] FORMATOS_FECHA = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy")
    };

    // Bloque estático: se ejecuta UNA sola vez al iniciar la clase
    static {
        try {
            // 1. Revisa y crea la carpeta 'datos' si no existe
            File carpeta = new File("datos");
            if (!carpeta.exists()) {
                carpeta.mkdirs();
            }

            // 2. Migrar tabla ventas si aún conserva el esquema antiguo con columna 'fecha'
            migrarTablaVentasSiEsNecesario();

            // 3. Inicia la fábrica leyendo 'SamaxPU' del persistence.xml
            emf = Persistence.createEntityManagerFactory("SamaxPU");
        } catch (Throwable ex) {
            System.err.println("Error al inicializar EntityManagerFactory: " + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static void migrarTablaVentasSiEsNecesario() {
        File dbFile = new File("datos/samax.db");
        if (!dbFile.exists()) {
            return;
        }

        try (Connection con = DriverManager.getConnection("jdbc:sqlite:datos/samax.db");
             Statement st = con.createStatement()) {

            ResultSet rsTabla = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='ventas'");
            if (!rsTabla.next()) {
                return;
            }

            boolean tieneColumnaFecha = false;
            ResultSet rsCols = st.executeQuery("PRAGMA table_info(ventas)");
            while (rsCols.next()) {
                if ("fecha".equalsIgnoreCase(rsCols.getString("name"))) {
                    tieneColumnaFecha = true;
                    break;
                }
            }
            if (!tieneColumnaFecha) {
                return;
            }

            List<Object[]> filas = new ArrayList<>();
            try (ResultSet rsDatos = st.executeQuery("SELECT id, fecha, total, usuario_id FROM ventas")) {
                while (rsDatos.next()) {
                    long id = rsDatos.getLong("id");
                    String fechaStr = rsDatos.getString("fecha");
                    double total = rsDatos.getDouble("total");
                    long usuarioId = rsDatos.getLong("usuario_id");

                    LocalDate fecha = parsearFecha(fechaStr);
                    String hora = parsearHora(fechaStr);
                    filas.add(new Object[]{id, fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear(), hora, total, usuarioId});
                }
            }

            st.execute("PRAGMA foreign_keys = OFF");
            con.setAutoCommit(false);
            try {
                st.execute("DROP TABLE IF EXISTS ventas_migracion");
                st.execute("CREATE TABLE ventas_migracion ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "dia INTEGER NOT NULL, "
                        + "mes INTEGER NOT NULL, "
                        + "anio INTEGER NOT NULL, "
                        + "hora VARCHAR(255) NOT NULL, "
                        + "total FLOAT NOT NULL, "
                        + "usuario_id BIGINT NOT NULL)");

                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO ventas_migracion (id, dia, mes, anio, hora, total, usuario_id) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    for (Object[] fila : filas) {
                        ps.setLong(1, (Long) fila[0]);
                        ps.setInt(2, (Integer) fila[1]);
                        ps.setInt(3, (Integer) fila[2]);
                        ps.setInt(4, (Integer) fila[3]);
                        ps.setString(5, (String) fila[4]);
                        ps.setDouble(6, (Double) fila[5]);
                        ps.setLong(7, (Long) fila[6]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                st.execute("DROP TABLE ventas");
                st.execute("ALTER TABLE ventas_migracion RENAME TO ventas");
                con.commit();
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
                st.execute("PRAGMA foreign_keys = ON");
            }
        } catch (Exception e) {
            System.err.println("Error durante la migración de tabla ventas: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static LocalDate parsearFecha(String fechaStr) {
        if (fechaStr != null && !fechaStr.trim().isEmpty()) {
            String soloFecha = fechaStr.trim().split("\\s+")[0];
            for (DateTimeFormatter fmt : FORMATOS_FECHA) {
                try {
                    return LocalDate.parse(soloFecha, fmt);
                } catch (DateTimeParseException ignored) {
                }
            }
        }
        return LocalDate.now();
    }

    private static String parsearHora(String fechaStr) {
        if (fechaStr != null && !fechaStr.trim().isEmpty()) {
            String[] partes = fechaStr.trim().split("\\s+");
            if (partes.length > 1 && partes[1].length() >= 5) {
                return partes[1].substring(0, 5);
            }
        }
        return "00:00";
    }

    // Método para obtener una conexión (EntityManager)
    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    // Método para cerrar la fábrica al apagar la aplicación
    public static void shutdown() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}
