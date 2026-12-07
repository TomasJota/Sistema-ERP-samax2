package com.samax2.controlador;

import com.samax2.modelo.Usuario;
import com.samax2.modelo.Venta;
import com.samax2.modelo.VentaPago;
import com.samax2.repositorio.VentaRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.ExcelUtil;
import com.samax2.util.RelojUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public class HistorialVentasControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblTasa;
    @FXML
    private Label lblFechaHora;

    @FXML
    private TextField txtBuscarVendedor;
    @FXML
    private ComboBox<String> cmbFiltroDia;
    @FXML
    private ComboBox<String> cmbFiltroMes;
    @FXML
    private ComboBox<String> cmbFiltroAnio;
    @FXML
    private Button btnHoy;
    @FXML
    private Button btnLimpiarFiltros;
    @FXML
    private Label lblConteoTransacciones;

    // Tabla superior (Ventas)
    @FXML
    private TableView<Venta> tablaVentas;
    @FXML
    private TableColumn<Venta, Long> colFolio;
    @FXML
    private TableColumn<Venta, String> colCajero;
    @FXML
    private TableColumn<Venta, String> colTotalDolar;
    @FXML
    private TableColumn<Venta, String> colTotalBs;
    @FXML
    private TableColumn<Venta, String> colFechaHora;

    // Tabla inferior (Detalle pagos)
    @FXML
    private TableView<VentaPago> tablaPagosVenta;
    @FXML
    private TableColumn<VentaPago, String> colDetMetodo;
    @FXML
    private TableColumn<VentaPago, String> colDetMontoDolar;
    @FXML
    private TableColumn<VentaPago, String> colDetMontoBs;

    @FXML
    private Label lblTotalPeriodoDolar;
    @FXML
    private Label lblTotalPeriodoBs;
    @FXML
    private Button btnExportar;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnRegresar;

    private static final String OPCION_TODOS = "Todos";

    private Usuario usuarioLogueado;
    private double tasaActual = 1.0;
    private boolean actualizandoCombos = false;

    private final VentaRepositorio ventaRepo = new VentaRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();
    private final ObservableList<Venta> listaVentas = FXCollections.observableArrayList();
    private final ObservableList<VentaPago> listaPagos = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarTasa();
        configurarColumnas();
        configurarFiltrosFecha();
        cargarDatos();

        // Filtro dinámico al escribir vendedor
        txtBuscarVendedor.textProperty().addListener((obs, oldVal, newVal) -> aplicarFiltros());

        // Filtros dinámicos de Día, Mes y Año
        cmbFiltroDia.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) {
                aplicarFiltros();
            }
        });
        cmbFiltroMes.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) {
                aplicarFiltros();
            }
        });
        cmbFiltroAnio.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) {
                aplicarFiltros();
            }
        });

        // Listener de selección en tabla de ventas para ver pagos asociados
        tablaVentas.getSelectionModel().selectedItemProperty().addListener((obs, oldVenta, nuevaVenta) -> {
            if (nuevaVenta != null && nuevaVenta.getPagos() != null) {
                listaPagos.setAll(nuevaVenta.getPagos());
            } else {
                listaPagos.clear();
            }
        });

        // Atajos de teclado
        tablaVentas.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F4:
                            if (btnEliminar != null && !btnEliminar.isDisabled()) {
                                eliminarVenta();
                            }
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
            if (usuario.getRol() != null && usuario.getRol().getNombre().toUpperCase().contains("CAJERO")) {
                btnEliminar.setDisable(true);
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
        // Ventas
        colFolio.setCellValueFactory(cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getId()));
        colCajero.setCellValueFactory(cellData -> {
            Usuario u = cellData.getValue().getUsuario();
            return new SimpleStringProperty(u != null ? u.getNombre() : "Desconocido");
        });
        colTotalDolar.setCellValueFactory(cellData -> {
            Double total = cellData.getValue().getTotal();
            return new SimpleStringProperty(total != null ? String.format("$ %.2f", total) : "$ 0.00");
        });
        colTotalBs.setCellValueFactory(cellData -> {
            Double total = cellData.getValue().getTotal();
            double totalBs = (total != null) ? total * tasaActual : 0.0;
            return new SimpleStringProperty(String.format("Bs. %,.2f", totalBs));
        });
        colFechaHora.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFechaFormateada()));
        tablaVentas.setItems(listaVentas);

        // Pagos
        colDetMetodo.setCellValueFactory(new PropertyValueFactory<>("metodoPago"));
        colDetMontoDolar.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getMontoDolar();
            return new SimpleStringProperty(p != null ? String.format("$ %.2f", p) : "$ 0.00");
        });
        colDetMontoBs.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getMontoBs();
            return new SimpleStringProperty(p != null ? String.format("Bs. %,.2f", p) : "Bs. 0,00");
        });
        tablaPagosVenta.setItems(listaPagos);
    }

    private void configurarFiltrosFecha() {
        actualizandoCombos = true;
        try {
            List<String> dias = new ArrayList<>();
            dias.add(OPCION_TODOS);
            for (int d = 1; d <= 31; d++) {
                dias.add(String.format("%02d", d));
            }
            cmbFiltroDia.getItems().setAll(dias);
            cmbFiltroDia.setValue(OPCION_TODOS);

            cmbFiltroMes.getItems().setAll(
                    OPCION_TODOS,
                    "01 - Enero",
                    "02 - Febrero",
                    "03 - Marzo",
                    "04 - Abril",
                    "05 - Mayo",
                    "06 - Junio",
                    "07 - Julio",
                    "08 - Agosto",
                    "09 - Septiembre",
                    "10 - Octubre",
                    "11 - Noviembre",
                    "12 - Diciembre"
            );
            cmbFiltroMes.setValue(OPCION_TODOS);

            cmbFiltroAnio.getItems().setAll(OPCION_TODOS, String.valueOf(LocalDate.now().getYear()));
            cmbFiltroAnio.setValue(OPCION_TODOS);
        } finally {
            actualizandoCombos = false;
        }
    }

    private void actualizarOpcionesAnio() {
        actualizandoCombos = true;
        try {
            String seleccionPrevia = cmbFiltroAnio.getValue();
            Set<Integer> anios = new TreeSet<>(Comparator.reverseOrder());
            anios.add(LocalDate.now().getYear());
            anios.addAll(ventaRepo.obtenerAniosDisponibles());

            List<String> opciones = new ArrayList<>();
            opciones.add(OPCION_TODOS);
            for (Integer anio : anios) {
                opciones.add(String.valueOf(anio));
            }

            cmbFiltroAnio.getItems().setAll(opciones);
            if (seleccionPrevia != null && opciones.contains(seleccionPrevia)) {
                cmbFiltroAnio.setValue(seleccionPrevia);
            } else {
                cmbFiltroAnio.setValue(OPCION_TODOS);
            }
        } finally {
            actualizandoCombos = false;
        }
    }

    public void cargarDatos() {
        actualizarOpcionesAnio();
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String vendedor = txtBuscarVendedor.getText() != null ? txtBuscarVendedor.getText().trim() : "";
        String diaSel = cmbFiltroDia.getValue();
        int mesSel = cmbFiltroMes.getSelectionModel().getSelectedIndex(); // 0 = Todos, 1..12 = Ene..Dic
        String anioSel = cmbFiltroAnio.getValue();

        Integer diaFiltro = (diaSel != null && !OPCION_TODOS.equals(diaSel)) ? Integer.parseInt(diaSel) : null;
        Integer mesFiltro = (mesSel > 0) ? mesSel : null;
        Integer anioFiltro = (anioSel != null && !OPCION_TODOS.equals(anioSel)) ? Integer.parseInt(anioSel) : null;

        List<Venta> filtradas = ventaRepo.buscarFiltradas(vendedor, diaFiltro, mesFiltro, anioFiltro);
        listaVentas.setAll(filtradas);
        listaPagos.clear();
        actualizarResumen();
    }

    @FXML
    public void filtrarHoy() {
        LocalDate hoy = LocalDate.now();
        actualizandoCombos = true;
        try {
            String anioHoy = String.valueOf(hoy.getYear());
            if (!cmbFiltroAnio.getItems().contains(anioHoy)) {
                cmbFiltroAnio.getItems().add(1, anioHoy);
            }
            cmbFiltroAnio.setValue(anioHoy);
            cmbFiltroMes.getSelectionModel().select(hoy.getMonthValue());
            cmbFiltroDia.setValue(String.format("%02d", hoy.getDayOfMonth()));
        } finally {
            actualizandoCombos = false;
        }
        aplicarFiltros();
    }

    @FXML
    public void limpiarFiltros() {
        actualizandoCombos = true;
        try {
            txtBuscarVendedor.clear();
            cmbFiltroDia.setValue(OPCION_TODOS);
            cmbFiltroMes.setValue(OPCION_TODOS);
            cmbFiltroAnio.setValue(OPCION_TODOS);
        } finally {
            actualizandoCombos = false;
        }
        cargarDatos();
    }

    @FXML
    public void eliminarVenta() {
        Venta seleccionada = tablaVentas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Por favor seleccione una venta de la tabla para eliminar.");
            return;
        }

        String cajero = (seleccionada.getUsuario() != null && seleccionada.getUsuario().getNombre() != null)
                ? seleccionada.getUsuario().getNombre() : "Desconocido";
        int cantProductos = (seleccionada.getDetalles() != null) ? seleccionada.getDetalles().size() : 0;
        int cantPagos = (seleccionada.getPagos() != null) ? seleccionada.getPagos().size() : 0;
        double total = (seleccionada.getTotal() != null) ? seleccionada.getTotal() : 0.0;

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Eliminación de Venta");
        confirmacion.setHeaderText("¿Está seguro de eliminar permanentemente la Venta #" + seleccionada.getId() + "?");

        Label lblDetalle = new Label(String.format(
                "Cajero: %s\nFecha: %s\nTotal: $ %.2f\n\nSe eliminará la venta junto con %d producto(s) de detalle y %d pago(s) asociados.\nEsta acción no se puede deshacer.",
                cajero,
                seleccionada.getFechaFormateada(),
                total,
                cantProductos,
                cantPagos
        ));
        lblDetalle.setWrapText(true);

        CheckBox chkReponerStock = new CheckBox("Devolver productos vendidos al stock del inventario");
        chkReponerStock.setSelected(false);
        chkReponerStock.setStyle("-fx-font-weight: bold; -fx-text-fill: #002B66;");

        VBox contenido = new VBox(12, lblDetalle, chkReponerStock);
        contenido.setPrefWidth(420);
        confirmacion.getDialogPane().setContent(contenido);

        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            try {
                boolean reponer = chkReponerStock.isSelected();
                ventaRepo.eliminar(seleccionada.getId(), reponer);
                cargarDatos();
                listaPagos.clear();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Venta Eliminada",
                        "La venta #" + seleccionada.getId() + " y todos sus registros relacionados fueron eliminados."
                                + (reponer ? "\nEl stock de los productos fue repuesto en el inventario." : ""));
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al Eliminar",
                        "No se pudo eliminar la venta: " + e.getMessage());
            }
        }
    }

    private void actualizarResumen() {
        lblConteoTransacciones.setText("Transacciones: " + listaVentas.size());
        double totalDolar = 0.0;
        for (Venta v : listaVentas) {
            if (v.getTotal() != null) {
                totalDolar += v.getTotal();
            }
        }
        double totalBs = totalDolar * tasaActual;
        lblTotalPeriodoDolar.setText(String.format("$ %,.2f", totalDolar));
        lblTotalPeriodoBs.setText(String.format("(Bs. %,.2f)", totalBs));
    }

    @FXML
    public void exportarExcel() {
        if (listaVentas.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Histórico Vacío",
                    "No hay transacciones registradas para exportar.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Reporte Historial de Ventas en Excel");
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        fileChooser.setInitialFileName(fechaHoy + "_Ventas.xlsx");
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Libros de Microsoft Excel (*.xlsx)", "*.xlsx"));

        Stage stage = (Stage) btnExportar.getScene().getWindow();
        File archivo = fileChooser.showSaveDialog(stage);

        if (archivo != null) {
            try {
                ExcelUtil.exportarHistorialVentas(new ArrayList<>(listaVentas), tasaActual, archivo);
                mostrarAlerta(Alert.AlertType.INFORMATION, "Exportación Exitosa",
                        "Historial de ventas guardado en:\n" + archivo.getAbsolutePath());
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
