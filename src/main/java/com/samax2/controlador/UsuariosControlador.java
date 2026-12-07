package com.samax2.controlador;

import com.samax2.modelo.Rol;
import com.samax2.modelo.Usuario;
import com.samax2.repositorio.RolRepositorio;
import com.samax2.repositorio.UsuarioRepositorio;
import com.samax2.util.RelojUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.util.List;

public class UsuariosControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblFechaHora;
    @FXML
    private Label lblTotalUsuarios;

    @FXML
    private TableView<Usuario> tablaUsuarios;
    @FXML
    private TableColumn<Usuario, String> colNombre;
    @FXML
    private TableColumn<Usuario, String> colUsuario;
    @FXML
    private TableColumn<Usuario, String> colRol;

    @FXML
    private Button btnModoAgregar;
    @FXML
    private Button btnModoEditar;

    @FXML
    private TextField txtNombre;
    @FXML
    private TextField txtUsuarioLogin;
    @FXML
    private ComboBox<Rol> cmbRol;
    @FXML
    private PasswordField txtClave;
    @FXML
    private TextField txtClaveVisible;
    @FXML
    private CheckBox chkMostrarClave;

    @FXML
    private Button btnRegistrar;
    @FXML
    private Button btnActualizar;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnRegresar;
    @FXML
    private Label lblMensaje;

    private Usuario usuarioLogueado;
    private Usuario usuarioSeleccionado;

    private final UsuarioRepositorio usuarioRepo = new UsuarioRepositorio();
    private final RolRepositorio rolRepo = new RolRepositorio();
    private final ObservableList<Usuario> listaUsuarios = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        txtClaveVisible.textProperty().bindBidirectional(txtClave.textProperty());

        configurarColumnas();
        cargarRoles();
        cargarUsuarios();

        // Al seleccionar fila, cargar datos
        tablaUsuarios.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            usuarioSeleccionado = newVal;
            if (newVal != null) {
                mostrarDatosUsuario(newVal);
            }
        });

        // Atajo F12 para regresar
        tablaUsuarios.sceneProperty().addListener((obs, oldScene, newScene) -> {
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
            lblUsuario.setText("Usuario: " + usuario.getNombre() + " ("
                    + (usuario.getRol() != null ? usuario.getRol().getNombre() : "") + ")");
        }
    }

    private void configurarColumnas() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colUsuario.setCellValueFactory(new PropertyValueFactory<>("usuario"));
        colRol.setCellValueFactory(cellData -> {
            Rol r = cellData.getValue().getRol();
            return new SimpleStringProperty(r != null ? r.getNombre() : "Sin Rol");
        });
        tablaUsuarios.setItems(listaUsuarios);
    }

    private void cargarRoles() {
        List<Rol> roles = rolRepo.obtenerTodos();
        cmbRol.setItems(FXCollections.observableArrayList(roles));
    }

    public void cargarUsuarios() {
        List<Usuario> usuarios = usuarioRepo.obtenerTodos();
        listaUsuarios.setAll(usuarios);
        lblTotalUsuarios.setText("Total: " + usuarios.size());
    }

    private void mostrarDatosUsuario(Usuario u) {
        txtNombre.setText(u.getNombre());
        txtUsuarioLogin.setText(u.getUsuario());
        txtClave.setText(u.getClave());

        if (u.getRol() != null) {
            for (Rol r : cmbRol.getItems()) {
                if (r.getId().equals(u.getRol().getId())) {
                    cmbRol.setValue(r);
                    break;
                }
            }
        }
    }

    @FXML
    public void toggleMostrarClave() {
        if (chkMostrarClave.isSelected()) {
            txtClaveVisible.setVisible(true);
            txtClaveVisible.setManaged(true);
            txtClave.setVisible(false);
            txtClave.setManaged(false);
        } else {
            txtClave.setVisible(true);
            txtClave.setManaged(true);
            txtClaveVisible.setVisible(false);
            txtClaveVisible.setManaged(false);
        }
    }

    @FXML
    public void modoNuevo() {
        usuarioSeleccionado = null;
        tablaUsuarios.getSelectionModel().clearSelection();
        txtNombre.clear();
        txtUsuarioLogin.clear();
        txtClave.clear();
        if (!cmbRol.getItems().isEmpty()) {
            cmbRol.getSelectionModel().selectFirst();
        }
        txtNombre.requestFocus();
    }

    @FXML
    public void cargarSeleccionado() {
        Usuario u = tablaUsuarios.getSelectionModel().getSelectedItem();
        if (u != null) {
            mostrarDatosUsuario(u);
        } else {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida", "Seleccione un usuario de la lista.");
        }
    }

    @FXML
    public void registrarUsuario() {
        String nombre = txtNombre.getText().trim();
        String login = txtUsuarioLogin.getText().trim();
        String pass = txtClave.getText().trim();
        Rol rol = cmbRol.getValue();

        if (nombre.isEmpty() || login.isEmpty() || pass.isEmpty() || rol == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos Incompletos",
                    "Por favor complete todos los campos requeridos.");
            return;
        }

        // Validar si el username ya existe
        Usuario existente = usuarioRepo.buscarPorUsuario(login);
        if (existente != null) {
            mostrarAlerta(Alert.AlertType.ERROR, "Usuario Duplicado",
                    "Ya existe un usuario con el nombre de acceso '" + login + "'.");
            txtUsuarioLogin.requestFocus();
            return;
        }

        try {
            Usuario nuevo = new Usuario(nombre, login, pass, rol);
            usuarioRepo.guardar(nuevo);
            cargarUsuarios();
            modoNuevo();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Usuario registrado correctamente.");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar el usuario: " + e.getMessage());
        }
    }

    @FXML
    public void actualizarUsuario() {
        if (usuarioSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un usuario de la lista para actualizar.");
            return;
        }

        String nombre = txtNombre.getText().trim();
        String login = txtUsuarioLogin.getText().trim();
        String pass = txtClave.getText().trim();
        Rol rol = cmbRol.getValue();

        if (nombre.isEmpty() || login.isEmpty() || pass.isEmpty() || rol == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos Incompletos", "Por favor complete todos los campos.");
            return;
        }

        // Si cambió el login, validar duplicados
        if (!login.equalsIgnoreCase(usuarioSeleccionado.getUsuario())) {
            Usuario existente = usuarioRepo.buscarPorUsuario(login);
            if (existente != null && !existente.getId().equals(usuarioSeleccionado.getId())) {
                mostrarAlerta(Alert.AlertType.ERROR, "Usuario Duplicado",
                        "El nombre de usuario '" + login + "' ya está en uso.");
                return;
            }
        }

        try {
            usuarioSeleccionado.setNombre(nombre);
            usuarioSeleccionado.setUsuario(login);
            usuarioSeleccionado.setClave(pass);
            usuarioSeleccionado.setRol(rol);

            usuarioRepo.guardar(usuarioSeleccionado);
            cargarUsuarios();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Usuario actualizado satisfactoriamente.");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo actualizar el usuario: " + e.getMessage());
        }
    }

    @FXML
    public void eliminarUsuario() {
        if (usuarioSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un usuario de la lista para eliminar.");
            return;
        }

        // Evitar que el usuario logueado se auto-elimine
        if (usuarioLogueado != null && usuarioLogueado.getId().equals(usuarioSeleccionado.getId())) {
            mostrarAlerta(Alert.AlertType.ERROR, "Operación no permitida",
                    "No puede eliminar su propia cuenta activa de usuario.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText("¿Está seguro de eliminar al usuario?");
        confirmacion.setContentText(usuarioSeleccionado.getNombre() + " (" + usuarioSeleccionado.getUsuario() + ")");

        if (confirmacion.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                usuarioRepo.eliminar(usuarioSeleccionado.getId());
                cargarUsuarios();
                modoNuevo();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Usuario eliminado del sistema.");
            } catch (Exception e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo eliminar el usuario: " + e.getMessage());
            }
        }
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
