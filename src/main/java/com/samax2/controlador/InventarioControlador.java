package com.samax2.controlador;

import com.samax2.modelo.Producto;
import com.samax2.modelo.Usuario;
import com.samax2.repositorio.ProductoRepositorio;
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
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class InventarioControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblTasa;
    @FXML
    private Label lblFechaHora;
    @FXML
    private TextField txtBuscar;
    @FXML
    private Button btnNuevo;
    @FXML
    private Button btnEditar;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnExportar;
    @FXML
    private Button btnRegresar;

    @FXML
    private TableView<Producto> tablaProductos;
    @FXML
    private TableColumn<Producto, Long> colId;
    @FXML
    private TableColumn<Producto, String> colNombre;
    @FXML
    private TableColumn<Producto, String> colProveedor;
    @FXML
    private TableColumn<Producto, String> colCostoDolar;
    @FXML
    private TableColumn<Producto, String> colPrecioDolar;
    @FXML
    private TableColumn<Producto, String> colPrecioBs;
    @FXML
    private TableColumn<Producto, Integer> colCantidad;
    @FXML
    private TableColumn<Producto, String> colFechaEntrada;
    @FXML
    private TableColumn<Producto, String> colFechaVencimiento;

    @FXML
    private Label lblTotalBs;
    @FXML
    private Label lblTotalDolar;
    @FXML
    private Label lblTotalProductos;
    @FXML
    private Label lblBajosStock;

    private Usuario usuarioLogueado;
    private double tasaActual = 1.0;

    private final ProductoRepositorio productoRepo = new ProductoRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();
    private final ObservableList<Producto> listaProductos = FXCollections.observableArrayList();
    private FilteredList<Producto> filtroProductos;

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarTasa();
        configurarColumnas();
        cargarDatos();
        configurarBuscador();

        // Atajos de teclado en la escena
        tablaProductos.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F2:
                            abrirRegistrarProducto();
                            break;
                        case F3:
                            editarProducto();
                            break;
                        case F4:
                            eliminarProducto();
                            break;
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
            // Si el rol es Cajero, bloquear la opción de editar y eliminar
            if (usuario.getRol() != null && usuario.getRol().getNombre().toUpperCase().contains("CAJERO")) {
                btnEditar.setDisable(true);
                btnEliminar.setDisable(true);
                btnNuevo.setDisable(true);
            }
        }
    }

    private void cargarTasa() {
        try {
            String tasaStr = tasaServicio.obtenerTasaLocal();
            if (tasaStr != null && !tasaStr.startsWith("Error") && !tasaStr.contains("Sin conexión")) {
                tasaActual = Double.parseDouble(tasaStr.replace(",", "."));
                lblTasa.setText(String.format("Tasa BCV: Bs. %.2f", tasaActual));
            } else {
                lblTasa.setText("Tasa BCV: No disponible");
            }
        } catch (Exception e) {
            lblTasa.setText("Tasa: Bs. 1.00");
        }
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));

        colProveedor.setCellValueFactory(cellData -> {
            Producto p = cellData.getValue();
            String prov = (p.getProveedor() != null) ? p.getProveedor().getNombre() : "Sin proveedor";
            return new SimpleStringProperty(prov);
        });

        colCostoDolar.setCellValueFactory(cellData -> {
            double costo = cellData.getValue().getPrecioCosto();
            return new SimpleStringProperty(String.format("$ %.2f", costo));
        });

        colPrecioDolar.setCellValueFactory(cellData -> {
            Double precio = cellData.getValue().getPrecio();
            return new SimpleStringProperty(precio != null ? String.format("$ %.2f", precio) : "$ 0.00");
        });

        colPrecioBs.setCellValueFactory(cellData -> {
            Double precio = cellData.getValue().getPrecio();
            double pBs = (precio != null) ? precio * tasaActual : 0.0;
            return new SimpleStringProperty(String.format("Bs. %.2f", pBs));
        });

        colCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));

        // Alerta visual de bajo stock
        colCantidad.setCellFactory(column -> new TableCell<Producto, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.toString());
                    if (item <= 5) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold; -fx-background-color: #FFEBEE;");
                    } else {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    }
                }
            }
        });

        colFechaEntrada.setCellValueFactory(new PropertyValueFactory<>("fechaEntrada"));
        colFechaVencimiento.setCellValueFactory(new PropertyValueFactory<>("fechaVencimiento"));
    }

    public void cargarDatos() {
        List<Producto> productos = productoRepo.obtenerTodos();
        listaProductos.setAll(productos);
        actualizarTotales();
    }

    private void configurarBuscador() {
        filtroProductos = new FilteredList<>(listaProductos, p -> true);
        txtBuscar.textProperty().addListener((observable, oldValue, newValue) -> {
            filtroProductos.setPredicate(producto -> {
                if (newValue == null || newValue.trim().isEmpty()) {
                    return true;
                }
                String lowerFilter = newValue.toLowerCase().trim();
                if (producto.getNombre() != null && producto.getNombre().toLowerCase().contains(lowerFilter)) {
                    return true;
                }
                if (producto.getId() != null && String.valueOf(producto.getId()).contains(lowerFilter)) {
                    return true;
                }
                if (producto.getProveedor() != null
                        && producto.getProveedor().getNombre().toLowerCase().contains(lowerFilter)) {
                    return true;
                }
                return false;
            });
            actualizarTotales();
        });
        tablaProductos.setItems(filtroProductos);
    }

    private void actualizarTotales() {
        double totalDolar = 0.0;
        int bajos = 0;
        var coleccion = (filtroProductos != null ? filtroProductos : listaProductos);
        for (Producto p : coleccion) {
            if (p.getPrecio() != null && p.getCantidad() != null) {
                totalDolar += p.getPrecio() * p.getCantidad();
            }
            if (p.getCantidad() != null && p.getCantidad() <= 5) {
                bajos++;
            }
        }
        double totalBs = totalDolar * tasaActual;
        if (lblTotalBs != null) {
            lblTotalBs.setText(String.format("Bs. %,.2f", totalBs));
        }
        if (lblTotalDolar != null) {
            lblTotalDolar.setText(String.format("($ %,.2f)", totalDolar));
        }
        if (lblTotalProductos != null) {
            lblTotalProductos.setText("Total ítems: " + coleccion.size());
        }
        if (lblBajosStock != null) {
            lblBajosStock.setText("Bajos en stock: " + bajos);
        }
    }

    @FXML
    public void abrirEditarProducto() {
        editarProducto();
    }

    @FXML
    public void abrirRegistrarProducto() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/ProductoFormulario.fxml"));
            Parent root = loader.load();

            ProductoFormularioControlador formCtrl = loader.getController();
            formCtrl.setTasaActual(tasaActual);
            formCtrl.setProducto(null);

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX ERP - Registrar Producto");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (formCtrl.isGuardadoExitoso()) {
                cargarDatos();
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo abrir el formulario: " + e.getMessage());
        }
    }

    @FXML
    public void editarProducto() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atención",
                    "Por favor seleccione un producto de la tabla para editar.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/ProductoFormulario.fxml"));
            Parent root = loader.load();

            ProductoFormularioControlador formCtrl = loader.getController();
            formCtrl.setTasaActual(tasaActual);
            formCtrl.setProducto(seleccionado);

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX ERP - Editar Producto");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (formCtrl.isGuardadoExitoso()) {
                cargarDatos();
            }
        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error",
                    "No se pudo abrir el formulario de edición: " + e.getMessage());
        }
    }

    @FXML
    public void eliminarProducto() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atención",
                    "Por favor seleccione un producto de la tabla para eliminar.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Eliminación");
        confirmacion.setHeaderText("¿Está seguro de eliminar el producto seleccionado?");
        confirmacion.setContentText(seleccionado.getNombre() + " (Stock: " + seleccionado.getCantidad() + ")");

        if (confirmacion.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                productoRepo.eliminar(seleccionado.getId());
                cargarDatos();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Producto eliminado correctamente.");
            } catch (Exception e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo eliminar el producto: " + e.getMessage());
            }
        }
    }

    @FXML
    public void exportarExcel() {
        if (listaProductos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Inventario Vacío", "No hay productos en inventario para exportar.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Reporte de Inventario en Excel");
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        fileChooser.setInitialFileName(fechaHoy + "_Inventario.xlsx");
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Libros de Microsoft Excel (*.xlsx)", "*.xlsx"));

        Stage stage = (Stage) btnExportar.getScene().getWindow();
        File archivo = fileChooser.showSaveDialog(stage);

        if (archivo != null) {
            try {
                ExcelUtil.exportarInventario(listaProductos, tasaActual, archivo);
                mostrarAlerta(Alert.AlertType.INFORMATION, "Exportación Exitosa",
                        "Reporte de inventario guardado en:\n" + archivo.getAbsolutePath());
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al Exportar",
                        "Ocurrió un error al generar el archivo: " + e.getMessage());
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
