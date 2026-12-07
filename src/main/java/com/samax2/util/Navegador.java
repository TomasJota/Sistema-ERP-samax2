package com.samax2.util;

import com.samax2.controlador.MenuPrincipalControlador;
import com.samax2.modelo.Usuario;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.function.Consumer;

public class Navegador {

    private static Image iconoAplicacion;

    /**
     * Aplica el ícono institucional (/Imagenes/icon.png) al Stage indicado.
     */
    public static void aplicarIcono(Stage stage) {
        if (stage == null) {
            return;
        }
        try {
            if (iconoAplicacion == null) {
                try (InputStream is = Navegador.class.getResourceAsStream("/Imagenes/icon.png")) {
                    if (is != null) {
                        iconoAplicacion = new Image(is);
                    }
                }
            }
            if (iconoAplicacion != null && !stage.getIcons().contains(iconoAplicacion)) {
                stage.getIcons().add(iconoAplicacion);
            }
        } catch (Exception e) {
            System.err.println("No se pudo cargar el ícono de la aplicación: " + e.getMessage());
        }
    }

    // Dimensiones compactas estándar para monitores POS y laptops (800x480)
    public static final double ANCHO_VENTANA = 800;
    public static final double ALTO_VENTANA = 480;

    /**
     * Cambia la vista dentro de la MISMA ventana principal (Single Window).
     * Evita abrir múltiples ventanas o pestañas en la barra de tareas.
     */
    public static void cambiarVista(Node nodoOrigen, String rutaFxml, String titulo, Consumer<Object> setupControlador) {
        try {
            Stage stage = (Stage) nodoOrigen.getScene().getWindow();
            aplicarIcono(stage);
            // Asegurar que al pulsar la 'X' en cualquiera de las pantallas se cierre totalmente la aplicacion
            stage.setOnCloseRequest(event -> com.samax2.Samax2.cerrarAplicacion());

            FXMLLoader loader = new FXMLLoader(Navegador.class.getResource(rutaFxml));
            Parent root = loader.load();

            if (setupControlador != null) {
                setupControlador.accept(loader.getController());
            }

            Scene scene = new Scene(root);
            stage.setTitle(titulo);
            stage.setScene(scene);
            stage.setMinWidth(800);
            stage.setMinHeight(500);

            if (!stage.isMaximized()) {
                javafx.geometry.Rectangle2D bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
                stage.setX(bounds.getMinX());
                stage.setY(bounds.getMinY());
                stage.setWidth(bounds.getWidth());
                stage.setHeight(bounds.getHeight());
            }
            javafx.application.Platform.runLater(() -> {
                stage.setMaximized(true);
            });

        } catch (Exception e) {
            e.printStackTrace();
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle("Error de Navegación");
            alert.setHeaderText("No se pudo cargar la vista: " + titulo);
            alert.setContentText(e.getMessage() != null ? e.getMessage() : e.toString());
            alert.showAndWait();
        }
    }

    /**
     * Regresa directamente al Menú Principal dentro de la misma ventana.
     */
    public static void regresarAlMenu(Node nodoOrigen, Usuario usuarioLogueado) {
        cambiarVista(nodoOrigen, "/vistas/MenuPrincipal.fxml", "SAMAX ERP - Menú Principal", controlador -> {
            if (controlador instanceof MenuPrincipalControlador menuCtrl) {
                menuCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    /**
     * Abre un cuadro de diálogo emergente modal (para formularios emergentes o confirmaciones).
     * Solo permite una instancia activa bloqueando la ventana padre.
     */
    public static void abrirModal(Node nodoOrigen, String rutaFxml, String titulo, Consumer<Object> setupControlador) {
        try {
            Stage parentStage = (Stage) nodoOrigen.getScene().getWindow();

            FXMLLoader loader = new FXMLLoader(Navegador.class.getResource(rutaFxml));
            Parent root = loader.load();

            if (setupControlador != null) {
                setupControlador.accept(loader.getController());
            }

            Stage dialogStage = new Stage();
            aplicarIcono(dialogStage);
            dialogStage.setTitle(titulo);
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(parentStage);
            dialogStage.setScene(new Scene(root));
            dialogStage.setResizable(false);
            dialogStage.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle("Error de Navegación");
            alert.setHeaderText("No se pudo cargar la vista: " + titulo);
            alert.setContentText(e.getMessage() != null ? e.getMessage() : e.toString());
            alert.showAndWait();
        }
    }
}
