package com.samax2;

import com.samax2.util.JPAUtil;
import com.samax2.util.Navegador;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Samax2 extends Application {

    public static final double LOGIN_ANCHO = 520;
    public static final double LOGIN_ALTO = 520;

    @Override
    public void start(Stage stage) {
        try {
            // Asegurar que al pulsar la 'X' se detenga por completo la aplicación y la JVM
            stage.setOnCloseRequest(event -> cerrarAplicacion());
            Navegador.aplicarIcono(stage);

            Parent root = FXMLLoader.load(getClass().getResource("/vistas/Inicio.fxml"));
            Scene scene = new Scene(root, LOGIN_ANCHO, LOGIN_ALTO);

            stage.setTitle("SANTIMAX MARKET - Inicio de Sesión");
            stage.setScene(scene);
            stage.setWidth(LOGIN_ANCHO);
            stage.setHeight(LOGIN_ALTO);
            stage.setMinWidth(480);
            stage.setMinHeight(480);
            stage.setResizable(true);
            stage.centerOnScreen();
            stage.show();

        } catch (Exception e) {
            System.err.println("Error al cargar la interfaz visual:");
            e.printStackTrace();
        }
    }

    @Override
    public void stop() {
        cerrarAplicacion();
    }

    public static void cerrarAplicacion() {
        Thread shutdownThread = new Thread(() -> {
            try {
                JPAUtil.shutdown();
            } catch (Throwable ignored) {
            }
        });
        shutdownThread.setDaemon(true);
        shutdownThread.start();

        try {
            Platform.exit();
        } catch (Throwable ignored) {
        }
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
