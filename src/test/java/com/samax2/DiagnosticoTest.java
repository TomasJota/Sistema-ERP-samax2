package com.samax2;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import java.util.concurrent.CountDownLatch;

public class DiagnosticoTest {
    public static void main(String[] args) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                System.out.println("JavaFX iniciado.");
                String[] vistas = {
                    "/vistas/Inventario.fxml",
                    "/vistas/Usuarios.fxml",
                    "/vistas/HistorialVentas.fxml",
                    "/vistas/PuntoVenta.fxml",
                    "/vistas/Proveedores.fxml",
                    "/vistas/Reportes.fxml"
                };
                for (String v : vistas) {
                    System.out.println(">>> PROBANDO: " + v);
                    try {
                        FXMLLoader loader = new FXMLLoader(DiagnosticoTest.class.getResource(v));
                        loader.load();
                        System.out.println("  [EXITO] " + v);
                    } catch (Throwable t) {
                        System.out.println("  [ERROR] " + v + " -> " + t.getClass().getName() + ": " + t.getMessage());
                        t.printStackTrace(System.out);
                    }
                }
                latch.countDown();
            });
        } catch (Throwable e) {
            e.printStackTrace();
            latch.countDown();
        }
        latch.await();
        System.exit(0);
    }
}
