package com.samax2.controlador;

import com.samax2.modelo.Usuario;
import com.samax2.servicio.EmailServicio;
import com.samax2.util.RelojUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ReportesControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblFechaHora;

    @FXML
    private TextField txtEmail;
    @FXML
    private TextField txtAsunto;
    @FXML
    private Label lblArchivoAdjunto;
    @FXML
    private Button btnAdjuntar;
    @FXML
    private Button btnQuitarAdjunto;
    @FXML
    private Label lblEstadoEnvio;

    @FXML
    private TextArea txtContenido;
    @FXML
    private Label lblFirmaRemitente;
    @FXML
    private Button btnEnviar;
    @FXML
    private Button btnRegresar;

    private Usuario usuarioLogueado;
    private File archivoAdjunto;

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);

        // Prellenar con el correo predeterminado configurado en mail.properties si existe
        String correoDefault = EmailServicio.obtenerDestinatarioPredeterminado();
        if (correoDefault != null && !correoDefault.isEmpty()) {
            txtEmail.setText(correoDefault);
        }

        txtContenido.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F12:
                        case ESCAPE:
                            regresar();
                            break;
                        default:
                            break;
                    }
                });
            }
        });
    }

    public void setUsuarioLogueado(Usuario usuario) {
        this.usuarioLogueado = usuario;
        if (usuario != null) {
            String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "";
            lblUsuario.setText("Usuario: " + usuario.getNombre() + " (" + rol + ")");
            lblFirmaRemitente.setText("🔒 Enviado por (no editable): " + usuario.getNombre()
                    + (rol.isEmpty() ? "" : " (" + rol + ")"));
        } else {
            lblFirmaRemitente.setText("🔒 Enviado por (no editable): Usuario del Sistema");
        }
    }

    @FXML
    public void adjuntarArchivo() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleccionar archivo para adjuntar al reporte");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documentos y Libros Excel (*.xlsx, *.csv, *.pdf)", "*.xlsx", "*.csv",
                        "*.pdf"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*"));

        Stage stage = (Stage) btnAdjuntar.getScene().getWindow();
        File seleccionado = fileChooser.showOpenDialog(stage);

        if (seleccionado != null) {
            this.archivoAdjunto = seleccionado;
            lblArchivoAdjunto.setText("📎 " + seleccionado.getName() + " (" + (seleccionado.length() / 1024) + " KB)");
            lblArchivoAdjunto.setStyle("-fx-text-fill: #002B66; -fx-font-weight: bold;");
            btnQuitarAdjunto.setVisible(true);
        }
    }

    @FXML
    public void quitarAdjunto() {
        this.archivoAdjunto = null;
        lblArchivoAdjunto.setText("Ningún archivo seleccionado");
        lblArchivoAdjunto.setStyle("-fx-font-style: italic; -fx-text-fill: #666666;");
        btnQuitarAdjunto.setVisible(false);
    }

    @FXML
    public void enviarCorreo() {
        String email = txtEmail.getText().trim();
        String asunto = txtAsunto.getText().trim();
        String contenido = txtContenido.getText().trim();

        if (email.isEmpty() || !email.contains("@")) {
            mostrarAlerta(Alert.AlertType.WARNING, "Correo Inválido",
                    "Por favor ingrese una dirección de correo electrónico válida.");
            txtEmail.requestFocus();
            return;
        }

        if (asunto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Asunto Requerido", "Por favor ingrese el asunto del informe.");
            txtAsunto.requestFocus();
            return;
        }

        if (contenido.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Contenido Requerido",
                    "Por favor redacte el cuerpo del mensaje o las observaciones.");
            txtContenido.requestFocus();
            return;
        }

        String nombreRemitente = (usuarioLogueado != null && usuarioLogueado.getNombre() != null
                && !usuarioLogueado.getNombre().trim().isEmpty())
                ? usuarioLogueado.getNombre().trim()
                : "Usuario del Sistema";
        String usuarioCuenta = (usuarioLogueado != null && usuarioLogueado.getUsuario() != null)
                ? usuarioLogueado.getUsuario().trim()
                : "--";
        String rolRemitente = (usuarioLogueado != null && usuarioLogueado.getRol() != null
                && usuarioLogueado.getRol().getNombre() != null)
                ? usuarioLogueado.getRol().getNombre().trim()
                : "Sin rol";
        String fechaEnvio = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        String contenidoConFirma = contenido
                + "\n\n----------------------------------------\n"
                + "Enviado por: " + nombreRemitente + " (@" + usuarioCuenta + " - " + rolRemitente + ")\n"
                + "Fecha y hora de envío: " + fechaEnvio + "\n"
                + "Sistema: SAMAX ERP";

        btnEnviar.setDisable(true);
        lblEstadoEnvio.setStyle("-fx-text-fill: #002B66; -fx-font-weight: bold;");
        lblEstadoEnvio.setText("Enviando reporte, por favor espere...");

        Task<Void> tareaEnvio = new Task<>() {
            @Override
            protected Void call() throws Exception {
                EmailServicio.enviarCorreo(email, asunto, contenidoConFirma, archivoAdjunto, nombreRemitente);
                return null;
            }
        };

        tareaEnvio.setOnSucceeded(e -> {
            btnEnviar.setDisable(false);
            lblEstadoEnvio.setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
            lblEstadoEnvio.setText("¡Reporte enviado exitosamente a " + email + "!");

            String adjuntoTexto = (archivoAdjunto != null) ? "\nArchivo adjunto: " + archivoAdjunto.getName() : "";
            mostrarAlerta(Alert.AlertType.INFORMATION, "Envío Confirmado",
                    "El informe ha sido despachado exitosamente.\nDestinatario: " + email +
                            "\nAsunto: " + asunto + adjuntoTexto);

            txtAsunto.clear();
            txtContenido.clear();
            quitarAdjunto();
        });

        tareaEnvio.setOnFailed(e -> {
            btnEnviar.setDisable(false);
            Throwable error = tareaEnvio.getException();
            String errorMsg = (error != null && error.getMessage() != null) ? error.getMessage() : "Error de conexión o autenticación";
            lblEstadoEnvio.setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
            lblEstadoEnvio.setText("Error al enviar el reporte: " + errorMsg);
            mostrarAlerta(Alert.AlertType.ERROR, "Error de Envío", "No se pudo despachar el correo electrónico:\n" + errorMsg);
            if (error != null) {
                error.printStackTrace();
            }
        });

        Thread hilo = new Thread(tareaEnvio);
        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    public void regresar() {
        com.samax2.util.Navegador.regresarAlMenu(btnRegresar, usuarioLogueado);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
