package com.samax2.controlador;

import com.samax2.modelo.PagoPendienteProveedor;
import com.samax2.modelo.Proveedor;
import com.samax2.modelo.Usuario;
import com.samax2.repositorio.PagoProveedorRepositorio;
import com.samax2.repositorio.ProveedorRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.ExcelUtil;
import com.samax2.util.RelojUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProveedoresControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblFechaHora;
    @FXML
    private TextField txtBuscar;

    @FXML
    private TableView<Proveedor> tablaProveedores;
    @FXML
    private TableColumn<Proveedor, String> colNombre;
    @FXML
    private TableColumn<Proveedor, String> colTelefono;
    @FXML
    private TableColumn<Proveedor, String> colDireccion;
    @FXML
    private TableColumn<Proveedor, String> colPendiente;

    @FXML
    private HBox bannerAlertaPagos;
    @FXML
    private Label lblAlertaPagos;
    @FXML
    private Label lblTituloPagos;
    @FXML
    private Label lblTotalPendienteProv;

    @FXML
    private TableView<PagoPendienteProveedor> tablaPagos;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoConcepto;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoMontoDolar;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoMontoBs;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoFecha;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoEstado;
    @FXML
    private TableColumn<PagoPendienteProveedor, String> colPagoNota;

    @FXML
    private Button btnAnotarPago;
    @FXML
    private Button btnEditarPago;
    @FXML
    private Button btnMarcarPagado;
    @FXML
    private Button btnEliminarPago;

    @FXML
    private TextField txtNombre;
    @FXML
    private TextField txtTelefono;
    @FXML
    private TextArea txtDireccion;

    @FXML
    private Button btnLimpiar;
    @FXML
    private Button btnRegistrar;
    @FXML
    private Button btnActualizar;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnExportar;
    @FXML
    private Button btnRegresar;
    @FXML
    private Label lblMensaje;

    private Usuario usuarioLogueado;
    private Proveedor proveedorSeleccionado;
    private double tasaActual = 1.0;

    private final ProveedorRepositorio proveedorRepo = new ProveedorRepositorio();
    private final PagoProveedorRepositorio pagoRepo = new PagoProveedorRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();
    private final ObservableList<Proveedor> listaProveedores = FXCollections.observableArrayList();
    private final ObservableList<PagoPendienteProveedor> listaPagos = FXCollections.observableArrayList();
    private Map<Long, Double> totalesPendientes = new HashMap<>();
    private FilteredList<Proveedor> filtroProveedores;

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarTasa();
        configurarColumnas();
        cargarDatos();
        configurarBuscador();

        // Al seleccionar fila, cargar datos en el formulario lateral y sus pagos pendientes
        tablaProveedores.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            proveedorSeleccionado = newVal;
            if (newVal != null) {
                txtNombre.setText(newVal.getNombre());
                txtTelefono.setText(newVal.getTelefono());
                txtDireccion.setText(newVal.getDireccion());
                cargarPagosProveedor(newVal);
            } else {
                limpiarTablaPagos();
            }
        });

        // Doble clic en un pago para ver/editar nota y detalles
        tablaPagos.setRowFactory(tv -> {
            TableRow<PagoPendienteProveedor> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && !btnEditarPago.isDisabled()) {
                    editarPago();
                }
            });
            return row;
        });

        // Atajos de teclado
        tablaProveedores.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F5:
                            exportarExcel();
                            break;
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
            // Si el rol es Cajero, bloquear la opción de modificar proveedores y pagos
            if (usuario.getRol() != null && usuario.getRol().getNombre().toUpperCase().contains("CAJERO")) {
                btnRegistrar.setDisable(true);
                btnActualizar.setDisable(true);
                btnEliminar.setDisable(true);
                btnAnotarPago.setDisable(true);
                btnEditarPago.setDisable(true);
                btnMarcarPagado.setDisable(true);
                btnEliminarPago.setDisable(true);
            }
        }
    }

    private void cargarTasa() {
        try {
            String tasaStr = tasaServicio.obtenerTasaLocal();
            if (tasaStr != null && !tasaStr.startsWith("Error") && !tasaStr.contains("Sin conexión")) {
                tasaActual = Double.parseDouble(tasaStr.replace(",", "."));
            }
        } catch (Exception ignored) {
            tasaActual = 1.0;
        }
    }

    private void configurarColumnas() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colTelefono.setCellValueFactory(new PropertyValueFactory<>("telefono"));
        colDireccion.setCellValueFactory(new PropertyValueFactory<>("direccion"));
        colPendiente.setCellValueFactory(cellData -> {
            Long id = cellData.getValue().getId();
            double deuda = (id != null && totalesPendientes.containsKey(id)) ? totalesPendientes.get(id) : 0.0;
            return new SimpleStringProperty(deuda > 0 ? String.format("$ %.2f", deuda) : "Al día");
        });
        colPendiente.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (!"Al día".equals(item)) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #2E7D32;");
                    }
                }
            }
        });

        colPagoConcepto.setCellValueFactory(new PropertyValueFactory<>("concepto"));
        colPagoMontoDolar.setCellValueFactory(cellData -> {
            Double m = cellData.getValue().getMontoDolar();
            return new SimpleStringProperty(m != null ? String.format("$ %.2f", m) : "$ 0.00");
        });
        colPagoMontoBs.setCellValueFactory(cellData -> {
            Double m = cellData.getValue().getMontoDolar();
            double bs = (m != null) ? m * tasaActual : 0.0;
            return new SimpleStringProperty(String.format("Bs. %,.2f", bs));
        });
        colPagoFecha.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFechaLimiteFormateada()));
        colPagoEstado.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEtiquetaEstado()));
        colPagoEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.startsWith("VENCIDO") || item.startsWith("VENCE HOY")) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold; -fx-background-color: #FFEBEE;");
                    } else if (item.startsWith("PRÓXIMO")) {
                        setStyle("-fx-text-fill: #E65100; -fx-font-weight: bold; -fx-background-color: #FFF3E0;");
                    } else if ("PAGADO".equals(item)) {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold; -fx-background-color: #E8F5E9;");
                    } else {
                        setStyle("-fx-text-fill: #002B66; -fx-font-weight: bold;");
                    }
                }
            }
        });
        colPagoNota.setCellValueFactory(new PropertyValueFactory<>("nota"));
        tablaPagos.setItems(listaPagos);
    }

    public void cargarDatos() {
        totalesPendientes = pagoRepo.obtenerTotalesPendientesPorProveedor();
        List<Proveedor> lista = proveedorRepo.obtenerTodos();
        Long idSeleccionado = (proveedorSeleccionado != null) ? proveedorSeleccionado.getId() : null;
        listaProveedores.setAll(lista);
        tablaProveedores.refresh();

        if (idSeleccionado != null) {
            for (Proveedor p : listaProveedores) {
                if (idSeleccionado.equals(p.getId())) {
                    tablaProveedores.getSelectionModel().select(p);
                    cargarPagosProveedor(p);
                    break;
                }
            }
        } else {
            limpiarTablaPagos();
        }
        actualizarBannerAlertaPagos();
    }

    private void actualizarBannerAlertaPagos() {
        List<PagoPendienteProveedor> urgentes = pagoRepo.obtenerUrgentes(7);
        if (urgentes.isEmpty()) {
            bannerAlertaPagos.setVisible(false);
            bannerAlertaPagos.setManaged(false);
        } else {
            double totalUrgente = 0.0;
            for (PagoPendienteProveedor p : urgentes) {
                if (p.getMontoDolar() != null) {
                    totalUrgente += p.getMontoDolar();
                }
            }
            lblAlertaPagos.setText(String.format(
                    "⚠️ Atención: Hay %d pago(s) a proveedor(es) vencido(s) o por vencer en los próximos 7 días (Total: $ %.2f).",
                    urgentes.size(), totalUrgente));
            bannerAlertaPagos.setVisible(true);
            bannerAlertaPagos.setManaged(true);
        }
    }

    private void cargarPagosProveedor(Proveedor proveedor) {
        if (proveedor == null || proveedor.getId() == null) {
            limpiarTablaPagos();
            return;
        }
        List<PagoPendienteProveedor> pagos = pagoRepo.obtenerPorProveedor(proveedor.getId());
        listaPagos.setAll(pagos);
        lblTituloPagos.setText("💳 Pagos Pendientes y Notas — " + proveedor.getNombre());

        double totalPend = 0.0;
        for (PagoPendienteProveedor p : pagos) {
            if (p.esPendiente() && p.getMontoDolar() != null) {
                totalPend += p.getMontoDolar();
            }
        }
        lblTotalPendienteProv.setText(totalPend > 0 ? String.format("Pendiente: $ %.2f", totalPend) : "Sin deuda pendiente");
        lblTotalPendienteProv.setStyle(totalPend > 0
                ? "-fx-font-weight: bold; -fx-text-fill: #C62828; -fx-font-size: 11px;"
                : "-fx-font-weight: bold; -fx-text-fill: #2E7D32; -fx-font-size: 11px;");
    }

    private void limpiarTablaPagos() {
        listaPagos.clear();
        lblTituloPagos.setText("💳 Pagos Pendientes y Notas (seleccione un proveedor)");
        lblTotalPendienteProv.setText("");
    }

    private void configurarBuscador() {
        filtroProveedores = new FilteredList<>(listaProveedores, p -> true);
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> {
            filtroProveedores.setPredicate(p -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    return true;
                }
                String filter = newVal.toLowerCase().trim();
                return (p.getNombre() != null && p.getNombre().toLowerCase().contains(filter)) ||
                        (p.getTelefono() != null && p.getTelefono().toLowerCase().contains(filter)) ||
                        (p.getDireccion() != null && p.getDireccion().toLowerCase().contains(filter));
            });
        });
        tablaProveedores.setItems(filtroProveedores);
    }

    @FXML
    public void limpiarCampos() {
        proveedorSeleccionado = null;
        tablaProveedores.getSelectionModel().clearSelection();
        txtNombre.clear();
        txtTelefono.clear();
        txtDireccion.clear();
        txtNombre.requestFocus();
    }

    @FXML
    public void registrarProveedor() {
        String nombre = txtNombre.getText().trim();
        String telf = txtTelefono.getText().trim();
        String dir = txtDireccion.getText().trim();

        if (nombre.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campo Requerido",
                    "El nombre comercial del proveedor es obligatorio.");
            txtNombre.requestFocus();
            return;
        }

        try {
            Proveedor nuevo = new Proveedor(nombre, telf, dir);
            proveedorRepo.guardar(nuevo);
            cargarDatos();
            limpiarCampos();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Proveedor registrado correctamente.");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar el proveedor: " + e.getMessage());
        }
    }

    @FXML
    public void actualizarProveedor() {
        if (proveedorSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un proveedor de la tabla para actualizar.");
            return;
        }

        String nombre = txtNombre.getText().trim();
        String telf = txtTelefono.getText().trim();
        String dir = txtDireccion.getText().trim();

        if (nombre.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campo Requerido", "El nombre comercial no puede estar vacío.");
            txtNombre.requestFocus();
            return;
        }

        try {
            proveedorSeleccionado.setNombre(nombre);
            proveedorSeleccionado.setTelefono(telf);
            proveedorSeleccionado.setDireccion(dir);

            proveedorRepo.guardar(proveedorSeleccionado);
            cargarDatos();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Proveedor actualizado correctamente.");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo actualizar el proveedor: " + e.getMessage());
        }
    }

    @FXML
    public void eliminarProveedor() {
        if (proveedorSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un proveedor de la tabla para eliminar.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText("¿Está seguro de eliminar el proveedor?");
        confirmacion.setContentText(proveedorSeleccionado.getNombre());

        if (confirmacion.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                proveedorRepo.eliminar(proveedorSeleccionado.getId());
                cargarDatos();
                limpiarCampos();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Proveedor eliminado correctamente.");
            } catch (Exception e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al Eliminar",
                        "No se puede eliminar el proveedor porque tiene productos asociados o se presentó un error: "
                                + e.getMessage());
            }
        }
    }

    @FXML
    public void exportarExcel() {
        if (listaProveedores.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Directorio Vacío", "No hay proveedores registrados para exportar.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Directorio de Proveedores en Excel");
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        fileChooser.setInitialFileName(fechaHoy + "_Proveedores.xlsx");
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Libros de Microsoft Excel (*.xlsx)", "*.xlsx"));

        Stage stage = (Stage) btnExportar.getScene().getWindow();
        File archivo = fileChooser.showSaveDialog(stage);

        if (archivo != null) {
            try {
                ExcelUtil.exportarProveedores(new ArrayList<>(listaProveedores), archivo);
                mostrarAlerta(Alert.AlertType.INFORMATION, "Exportación Exitosa",
                        "Directorio de proveedores guardado en:\n" + archivo.getAbsolutePath());
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al Exportar",
                        "Ocurrió un error al generar el archivo: " + e.getMessage());
            }
        }
    }

    @FXML
    public void anotarPago() {
        if (proveedorSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un proveedor de la tabla para anotar un pago pendiente.");
            return;
        }
        abrirDialogoPago(proveedorSeleccionado, null);
    }

    @FXML
    public void editarPago() {
        if (proveedorSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione un proveedor primero.");
            return;
        }
        PagoPendienteProveedor pagoSel = tablaPagos.getSelectionModel().getSelectedItem();
        if (pagoSel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Seleccione un pago de la tabla inferior para editar o ver su nota.");
            return;
        }
        abrirDialogoPago(proveedorSeleccionado, pagoSel);
    }

    @FXML
    public void marcarPagado() {
        PagoPendienteProveedor pagoSel = tablaPagos.getSelectionModel().getSelectedItem();
        if (pagoSel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Seleccione un pago de la tabla inferior para marcarlo como pagado.");
            return;
        }
        if (!pagoSel.esPendiente()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Ya Pagado",
                    "Este registro ya se encuentra marcado como PAGADO.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar Pago");
        confirm.setHeaderText("¿Marcar este pago como PAGADO?");
        confirm.setContentText(String.format("%s — %s ($ %.2f)",
                proveedorSeleccionado != null ? proveedorSeleccionado.getNombre() : "",
                pagoSel.getConcepto(),
                pagoSel.getMontoDolar() != null ? pagoSel.getMontoDolar() : 0.0));

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                pagoRepo.marcarComoPagado(pagoSel.getId());
                cargarDatos();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Pago Actualizado", "El pago fue marcado como PAGADO.");
            } catch (Exception e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo actualizar el pago: " + e.getMessage());
            }
        }
    }

    @FXML
    public void eliminarPago() {
        PagoPendienteProveedor pagoSel = tablaPagos.getSelectionModel().getSelectedItem();
        if (pagoSel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Seleccione un pago de la tabla inferior para eliminar.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar Eliminación");
        confirm.setHeaderText("¿Está seguro de eliminar este registro de pago?");
        confirm.setContentText(pagoSel.getConcepto() + " ($ " + String.format("%.2f", pagoSel.getMontoDolar()) + ")");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                pagoRepo.eliminar(pagoSel.getId());
                cargarDatos();
            } catch (Exception e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo eliminar el registro: " + e.getMessage());
            }
        }
    }

    private void abrirDialogoPago(Proveedor proveedor, PagoPendienteProveedor pagoEditar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/PagoProveedorDialog.fxml"));
            Parent root = loader.load();

            PagoProveedorDialogControlador ctrl = loader.getController();
            ctrl.configurar(proveedor, pagoEditar, tasaActual);

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle(pagoEditar == null ? "SAMAX - Anotar Pago Pendiente" : "SAMAX - Editar Pago / Nota");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.initOwner(btnAnotarPago.getScene().getWindow());
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

            if (ctrl.isGuardadoExitoso()) {
                cargarDatos();
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario de pago: " + e.getMessage());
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
