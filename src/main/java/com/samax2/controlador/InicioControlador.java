package com.samax2.controlador;

import com.samax2.modelo.Usuario;
import com.samax2.repositorio.UsuarioRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.RelojUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

public class InicioControlador {

    // Componentes del FXML
    @FXML
    private ImageView imgBanner;
    @FXML
    private TextField txtUsuario;
    @FXML
    private PasswordField txtClave;
    @FXML
    private TextField txtClaveTexto;
    @FXML
    private CheckBox chkMostrarClave;
    @FXML
    private Hyperlink linkOlvidoClave;
    @FXML
    private Button btnIngresar;
    @FXML
    private Label lblMensaje;
    @FXML
    private Label lblFechaHora;
    @FXML
    private Label lblTasaDolar;

    private UsuarioRepositorio usuarioRepo;
    private TasaServicio tasaServicio;

    @FXML
    public void initialize() {
        this.usuarioRepo = new UsuarioRepositorio();
        this.tasaServicio = new TasaServicio();

        // 1. Configurar reloj dinámico
        RelojUtil.iniciarReloj(lblFechaHora);

        // 2. Sincronizar campo de texto plano y oculto para la clave
        txtClaveTexto.textProperty().bindBidirectional(txtClave.textProperty());

        // 3. Cargar la tasa del dólar en segundo plano
        cargarTasaDolar();
    }

    // Alternar visibilidad de la contraseña
    @FXML
    private void toggleMostrarClave() {
        if (chkMostrarClave.isSelected()) {
            txtClaveTexto.setVisible(true);
            txtClaveTexto.setManaged(true);
            txtClave.setVisible(false);
            txtClave.setManaged(false);
        } else {
            txtClave.setVisible(true);
            txtClave.setManaged(true);
            txtClaveTexto.setVisible(false);
            txtClaveTexto.setManaged(false);
        }
    }

    // Acción del botón Ingresar
    @FXML
    private void ingresar() {
        String user = txtUsuario.getText().trim();
        String pass = txtClave.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            lblMensaje.setStyle("-fx-text-fill: red;");
            lblMensaje.setText("Por favor, ingrese todos los campos.");
            return;
        }

        Usuario usuarioBD = usuarioRepo.buscarPorUsuario(user);

        if (usuarioBD != null && usuarioBD.getClave().equals(pass)) {
            lblMensaje.setStyle("-fx-text-fill: green;");
            lblMensaje.setText("¡Bienvenido, " + usuarioBD.getNombre() + "!");

            try {
                Stage stage = (Stage) btnIngresar.getScene().getWindow();
                stage.setOnCloseRequest(event -> com.samax2.Samax2.cerrarAplicacion());

                FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/MenuPrincipal.fxml"));
                Parent root = loader.load();

                // Pasar el usuario al controlador
                MenuPrincipalControlador menuControlador = loader.getController();
                menuControlador.setUsuarioLogueado(usuarioBD);

                // Asignar dimensiones completas de la pantalla para evitar bug de media pantalla
                javafx.geometry.Rectangle2D bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
                stage.setX(bounds.getMinX());
                stage.setY(bounds.getMinY());
                stage.setWidth(bounds.getWidth());
                stage.setHeight(bounds.getHeight());

                Scene scene = new Scene(root);
                stage.setTitle("SAMAX ERP - Menú Principal");
                stage.setScene(scene);
                stage.setMinWidth(800);
                stage.setMinHeight(500);

                Platform.runLater(() -> {
                    stage.setMaximized(false);
                    stage.setMaximized(true);
                });

            } catch (Exception e) {
                e.printStackTrace();
                lblMensaje.setStyle("-fx-text-fill: red;");
                lblMensaje.setText("Error al cargar la pantalla principal: " + e.getMessage());
            }
        } else {
            lblMensaje.setStyle("-fx-text-fill: red;");
            lblMensaje.setText("Usuario o contraseña incorrectos.");
        }
    }

    @FXML
    private void olvidoContrasena() {
        lblMensaje.setStyle("-fx-text-fill: #002b66;");
        lblMensaje.setText("Contacte al administrador para restablecer su clave.");
    }

    private void cargarTasaDolar() {
        // 1. Mostrar de inmediato la tasa guardada en la base de datos local
        String tasaLocal = tasaServicio.obtenerTasaLocal();
        if (tasaLocal != null && !tasaLocal.startsWith("Error") && !tasaLocal.contains("Sin conexión")) {
            mostrarTasaEnLabel(tasaLocal);
        } else {
            lblTasaDolar.setText("Cargando...");
        }

        // 2. En segundo plano, consultar la web del BCV para actualizar el valor
        Task<String> tareaTasa = new Task<>() {
            @Override
            protected String call() throws Exception {
                return tasaServicio.sincronizarTasaWeb();
            }
        };

        tareaTasa.setOnSucceeded(event -> {
            String valorTasa = tareaTasa.getValue();

            if (valorTasa == null || valorTasa.startsWith("Error") || valorTasa.contains("Sin conexión")) {
                if (lblTasaDolar.getText().equals("Cargando...")) {
                    lblTasaDolar.setText(valorTasa != null ? valorTasa : "Sin conexión");
                }
            } else {
                mostrarTasaEnLabel(valorTasa);
            }
        });

        tareaTasa.setOnFailed(event -> {
            if (lblTasaDolar.getText().equals("Cargando...")) {
                lblTasaDolar.setText("Error");
            }
        });

        Thread hilo = new Thread(tareaTasa);
        hilo.setDaemon(true);
        hilo.start();
    }

    private void mostrarTasaEnLabel(String valorTasa) {
        lblTasaDolar.setText("Bs. " + valorTasa);

        try {
            String fecha = tasaServicio.obtenerFechaUltimaActualizacion();

            // Mensaje flotante al posar el cursor sobre el texto de la tasa
            Tooltip tooltip = new Tooltip("Última actualización: " + fecha);
            Tooltip.install(lblTasaDolar, tooltip);

            // Evento al hacer clic en el texto de la tasa
            lblTasaDolar.setStyle("-fx-cursor: hand;");
            lblTasaDolar.setOnMouseClicked(mouseEvent -> {
                Alert alerta = new Alert(AlertType.INFORMATION);
                alerta.setTitle("Detalle de Tasa BCV");
                alerta.setHeaderText("Tasa Oficial BCV");
                alerta.setContentText("Valor: Bs. " + valorTasa +
                        "\nÚltima actualización registrada: " + fecha +
                        "\nhttps://www.bcv.org.ve/");

                alerta.showAndWait();
            });

        } catch (Exception e) {
            System.err.println("Error al configurar Tooltip/Alerta: " + e.getMessage());
        }
    }
}