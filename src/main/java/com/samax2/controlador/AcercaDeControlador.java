package com.samax2.controlador;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public class AcercaDeControlador {

    @FXML private Button btnOk;

    @FXML
    public void cerrar() {
        Stage stage = (Stage) btnOk.getScene().getWindow();
        stage.close();
    }
}
