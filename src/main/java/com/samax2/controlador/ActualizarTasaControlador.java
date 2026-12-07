package com.samax2.controlador;

import com.samax2.modelo.TasaDolar;
import com.samax2.repositorio.TasaDolarRepositorio;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ActualizarTasaControlador {

    @FXML private Label lblTasaActual;
    @FXML private TextField txtNuevaTasa;
    @FXML private Label lblMensaje;
    @FXML private Button btnActualizar;
    @FXML private Button btnCancelar;

    private final TasaDolarRepositorio tasaRepo = new TasaDolarRepositorio();
    private boolean tasaActualizada = false;

    @FXML
    public void initialize() {
        cargarTasaActual();
    }

    private void cargarTasaActual() {
        TasaDolar tasa = tasaRepo.obtenerTasaActual();
        if (tasa != null && tasa.getValor() != null) {
            lblTasaActual.setText(String.format("Bs. %,.2f", tasa.getValor()));
            txtNuevaTasa.setText(String.format("%.2f", tasa.getValor()).replace(",", "."));
        } else {
            lblTasaActual.setText("Sin registro");
        }
    }

    @FXML
    public void actualizar() {
        String texto = txtNuevaTasa.getText().trim().replace(",", ".");
        if (texto.isEmpty()) {
            lblMensaje.setText("Por favor ingrese un valor de tasa.");
            txtNuevaTasa.requestFocus();
            return;
        }

        try {
            double nuevoValor = Double.parseDouble(texto);
            if (nuevoValor <= 0) {
                lblMensaje.setText("La tasa debe ser mayor a 0.");
                return;
            }

            String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            tasaRepo.guardarOActualizar(nuevoValor, fechaActual);
            tasaActualizada = true;

            Stage stage = (Stage) btnActualizar.getScene().getWindow();
            stage.close();

        } catch (NumberFormatException e) {
            lblMensaje.setText("El valor ingresado no es un número válido.");
            txtNuevaTasa.requestFocus();
        } catch (Exception e) {
            lblMensaje.setText("Error al guardar: " + e.getMessage());
        }
    }

    @FXML
    public void cancelar() {
        tasaActualizada = false;
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    public boolean isTasaActualizada() {
        return tasaActualizada;
    }
}
