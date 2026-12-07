package com.samax2.controlador;

import com.samax2.modelo.Producto;
import com.samax2.modelo.ResumenGananciaProducto;
import com.samax2.modelo.Usuario;
import com.samax2.modelo.VentaDetalle;
import com.samax2.repositorio.ProductoRepositorio;
import com.samax2.repositorio.VentaRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.ExcelUtil;
import com.samax2.util.RelojUtil;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DashboardGananciasControlador {

    @FXML private Label lblUsuario;
    @FXML private Label lblTasa;
    @FXML private Label lblFechaHora;

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroDia;
    @FXML private ComboBox<String> cmbFiltroMes;
    @FXML private ComboBox<String> cmbFiltroAnio;
    @FXML private Button btnHoy;
    @FXML private Button btnLimpiar;
    @FXML private Label lblPeriodoInfo;

    @FXML private Label lblGananciaPeriodoDolar;
    @FXML private Label lblGananciaPeriodoBs;
    @FXML private Label lblVentasVsCosto;
    @FXML private Label lblMargenGlobal;
    @FXML private Label lblGananciaProyectada;
    @FXML private Label lblInversionStock;
    @FXML private Label lblTopProductoNombre;
    @FXML private Label lblTopProductoValor;

    @FXML private TableView<ResumenGananciaProducto> tablaGanancias;
    @FXML private TableColumn<ResumenGananciaProducto, String> colProducto;
    @FXML private TableColumn<ResumenGananciaProducto, String> colCosto;
    @FXML private TableColumn<ResumenGananciaProducto, String> colVenta;
    @FXML private TableColumn<ResumenGananciaProducto, String> colGananciaUd;
    @FXML private TableColumn<ResumenGananciaProducto, String> colMargenCosto;
    @FXML private TableColumn<ResumenGananciaProducto, String> colMargenVenta;
    @FXML private TableColumn<ResumenGananciaProducto, Integer> colStock;
    @FXML private TableColumn<ResumenGananciaProducto, Integer> colVendidos;
    @FXML private TableColumn<ResumenGananciaProducto, String> colGananciaTotal;

    @FXML private Label lblTituloGrafico;
    @FXML private BarChart<String, Number> chartGanancias;

    @FXML private Button btnEditarCosto;
    @FXML private Button btnExportar;
    @FXML private Button btnRegresar;

    private static final String OPCION_TODOS = "Todos";

    private Usuario usuarioLogueado;
    private double tasaActual = 1.0;
    private boolean actualizandoCombos = false;

    private final ProductoRepositorio productoRepo = new ProductoRepositorio();
    private final VentaRepositorio ventaRepo = new VentaRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();

    private final List<ResumenGananciaProducto> resumenCompleto = new ArrayList<>();
    private final ObservableList<ResumenGananciaProducto> listaFiltrada = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarTasa();
        configurarColumnas();
        configurarFiltrosFecha();
        cargarDatos();

        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> aplicarFiltroTexto());

        cmbFiltroDia.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) cargarDatos();
        });
        cmbFiltroMes.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) cargarDatos();
        });
        cmbFiltroAnio.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!actualizandoCombos) cargarDatos();
        });

        tablaGanancias.setRowFactory(tv -> {
            TableRow<ResumenGananciaProducto> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    editarProductoCosto();
                }
            });
            return row;
        });

        tablaGanancias.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F3:
                            editarProductoCosto();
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
        colProducto.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colCosto.setCellValueFactory(c -> new SimpleStringProperty(String.format("$ %.2f", c.getValue().getCostoUnitario())));
        colVenta.setCellValueFactory(c -> new SimpleStringProperty(String.format("$ %.2f", c.getValue().getPrecioVenta())));
        colGananciaUd.setCellValueFactory(c -> new SimpleStringProperty(String.format("$ %.2f", c.getValue().getGananciaUnitaria())));
        colGananciaUd.setCellFactory(col -> crearCeldaColorGanancia());

        colMargenCosto.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.1f%%", c.getValue().getMargenSobreCosto())));
        colMargenVenta.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.1f%%", c.getValue().getMargenSobreVenta())));
        colStock.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStockActual()));
        colVendidos.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getUnidadesVendidas()));
        colGananciaTotal.setCellValueFactory(c -> new SimpleStringProperty(String.format("$ %.2f", c.getValue().getGananciaPeriodo())));
        colGananciaTotal.setCellFactory(col -> crearCeldaColorGanancia());

        tablaGanancias.setItems(listaFiltrada);
    }

    private TableCell<ResumenGananciaProducto, String> crearCeldaColorGanancia() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.contains("-")) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                    } else if (item.equals("$ 0.00") || item.equals("$ 0,00")) {
                        setStyle("-fx-text-fill: #78909C; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    }
                }
            }
        };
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
                    "01 - Enero", "02 - Febrero", "03 - Marzo", "04 - Abril",
                    "05 - Mayo", "06 - Junio", "07 - Julio", "08 - Agosto",
                    "09 - Septiembre", "10 - Octubre", "11 - Noviembre", "12 - Diciembre"
            );
            cmbFiltroMes.setValue(OPCION_TODOS);

            Set<Integer> anios = new TreeSet<>(Comparator.reverseOrder());
            anios.add(LocalDate.now().getYear());
            anios.addAll(ventaRepo.obtenerAniosDisponibles());
            List<String> opcionesAnio = new ArrayList<>();
            opcionesAnio.add(OPCION_TODOS);
            for (Integer a : anios) {
                opcionesAnio.add(String.valueOf(a));
            }
            cmbFiltroAnio.getItems().setAll(opcionesAnio);
            cmbFiltroAnio.setValue(OPCION_TODOS);
        } finally {
            actualizandoCombos = false;
        }
    }

    public void cargarDatos() {
        String diaSel = cmbFiltroDia.getValue();
        int mesSel = cmbFiltroMes.getSelectionModel().getSelectedIndex();
        String anioSel = cmbFiltroAnio.getValue();

        Integer diaFiltro = (diaSel != null && !OPCION_TODOS.equals(diaSel)) ? Integer.parseInt(diaSel) : null;
        Integer mesFiltro = (mesSel > 0) ? mesSel : null;
        Integer anioFiltro = (anioSel != null && !OPCION_TODOS.equals(anioSel)) ? Integer.parseInt(anioSel) : null;

        actualizarEtiquetaPeriodo(diaFiltro, mesFiltro, anioFiltro);

        List<Producto> productos = productoRepo.obtenerTodos();
        List<VentaDetalle> detallesPeriodo = ventaRepo.obtenerDetallesPorPeriodo(diaFiltro, mesFiltro, anioFiltro);

        Map<Long, ResumenGananciaProducto> mapaPorId = new LinkedHashMap<>();
        Map<String, ResumenGananciaProducto> mapaPorNombre = new HashMap<>();

        for (Producto p : productos) {
            ResumenGananciaProducto res = new ResumenGananciaProducto(p);
            if (p.getId() != null) {
                mapaPorId.put(p.getId(), res);
            }
            if (p.getNombre() != null) {
                mapaPorNombre.put(p.getNombre().toLowerCase(), res);
            }
        }

        for (VentaDetalle d : detallesPeriodo) {
            ResumenGananciaProducto target = null;
            if (d.getProductoCodigo() != null) {
                try {
                    Long idProd = Long.parseLong(d.getProductoCodigo().trim());
                    target = mapaPorId.get(idProd);
                } catch (NumberFormatException ignored) {
                }
            }
            if (target == null && d.getProductoNombre() != null) {
                target = mapaPorNombre.get(d.getProductoNombre().toLowerCase());
            }
            if (target != null) {
                int cant = (d.getCantidad() != null) ? d.getCantidad() : 0;
                double precioUd = (d.getPrecioUnitario() != null) ? d.getPrecioUnitario() : target.getPrecioVenta();
                double costoUd = (d.getCostoUnitario() != null && d.getCostoUnitario() > 0)
                        ? d.getCostoUnitario()
                        : target.getCostoUnitario();
                target.registrarVenta(cant, precioUd, costoUd);
            }
        }

        resumenCompleto.clear();
        resumenCompleto.addAll(mapaPorId.values());
        resumenCompleto.sort(Comparator.comparingDouble(ResumenGananciaProducto::getGananciaPeriodo).reversed()
                .thenComparing(ResumenGananciaProducto::getGananciaUnitaria, Comparator.reverseOrder()));

        aplicarFiltroTexto();
    }

    private void aplicarFiltroTexto() {
        String q = (txtBuscar.getText() != null) ? txtBuscar.getText().trim().toLowerCase() : "";
        List<ResumenGananciaProducto> filtrados = new ArrayList<>();

        for (ResumenGananciaProducto r : resumenCompleto) {
            if (q.isEmpty()
                    || r.getNombre().toLowerCase().contains(q)
                    || r.getProveedorNombre().toLowerCase().contains(q)) {
                filtrados.add(r);
            }
        }

        listaFiltrada.setAll(filtrados);
        actualizarKPIsYGrafico(filtrados);
    }

    private void actualizarKPIsYGrafico(List<ResumenGananciaProducto> datos) {
        double totalGananciaReal = 0.0;
        double totalIngresos = 0.0;
        double totalCostoVendido = 0.0;
        double totalGananciaProyectada = 0.0;
        double totalInversionStock = 0.0;

        ResumenGananciaProducto top = null;

        for (ResumenGananciaProducto r : datos) {
            totalGananciaReal += r.getGananciaPeriodo();
            totalIngresos += r.getIngresosPeriodo();
            totalCostoVendido += r.getCostoPeriodo();
            totalGananciaProyectada += r.getGananciaProyectadaStock();
            totalInversionStock += r.getCostoUnitario() * r.getStockActual();

            if (top == null || r.getGananciaPeriodo() > top.getGananciaPeriodo()) {
                top = r;
            }
        }

        lblGananciaPeriodoDolar.setText(String.format("$ %,.2f", totalGananciaReal));
        lblGananciaPeriodoBs.setText(String.format("Bs. %,.2f", totalGananciaReal * tasaActual));
        lblVentasVsCosto.setText(String.format("$ %,.2f / $ %,.2f", totalIngresos, totalCostoVendido));

        double margenSobreCosto = (totalCostoVendido > 0) ? (totalGananciaReal / totalCostoVendido) * 100.0 : 0.0;
        double margenSobreVenta = (totalIngresos > 0) ? (totalGananciaReal / totalIngresos) * 100.0 : 0.0;
        lblMargenGlobal.setText(String.format("S/Costo: %.1f%% | S/Venta: %.1f%%", margenSobreCosto, margenSobreVenta));

        lblGananciaProyectada.setText(String.format("$ %,.2f", totalGananciaProyectada));
        lblInversionStock.setText(String.format("Inversión en stock: $ %,.2f", totalInversionStock));

        if (top != null && top.getGananciaPeriodo() > 0) {
            lblTopProductoNombre.setText(top.getNombre());
            lblTopProductoValor.setText(String.format("$ %,.2f (%d uds.)", top.getGananciaPeriodo(), top.getUnidadesVendidas()));
        } else {
            lblTopProductoNombre.setText("Sin ventas en período");
            lblTopProductoValor.setText("$ 0.00");
        }

        // Actualizar gráfico
        chartGanancias.getData().clear();
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        boolean mostrarProyeccion = (totalGananciaReal <= 0);
        lblTituloGrafico.setText(mostrarProyeccion
                ? "📊 Top Productos (Ganancia / Ud $)"
                : "📊 Top Productos por Ganancia Real ($)");

        List<ResumenGananciaProducto> paraGrafico = new ArrayList<>(datos);
        if (mostrarProyeccion) {
            paraGrafico.sort(Comparator.comparingDouble(ResumenGananciaProducto::getGananciaUnitaria).reversed());
        } else {
            paraGrafico.sort(Comparator.comparingDouble(ResumenGananciaProducto::getGananciaPeriodo).reversed());
        }

        int limite = Math.min(7, paraGrafico.size());
        for (int i = 0; i < limite; i++) {
            ResumenGananciaProducto r = paraGrafico.get(i);
            double valor = mostrarProyeccion ? r.getGananciaUnitaria() : r.getGananciaPeriodo();
            if (valor > 0) {
                String nombreCorto = r.getNombre().length() > 14 ? r.getNombre().substring(0, 13) + "…" : r.getNombre();
                serie.getData().add(new XYChart.Data<>(nombreCorto, valor));
            }
        }
        chartGanancias.getData().add(serie);
    }

    private void actualizarEtiquetaPeriodo(Integer dia, Integer mes, Integer anio) {
        if (dia == null && mes == null && anio == null) {
            lblPeriodoInfo.setText("Período: Todo el historial");
            return;
        }
        String dStr = (dia != null) ? String.format("%02d", dia) : "Todos";
        String mStr = (mes != null) ? String.format("%02d", mes) : "Todos";
        String aStr = (anio != null) ? String.valueOf(anio) : "Todos";
        lblPeriodoInfo.setText(String.format("Período: Día %s | Mes %s | Año %s", dStr, mStr, aStr));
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
        cargarDatos();
    }

    @FXML
    public void limpiarFiltros() {
        actualizandoCombos = true;
        try {
            txtBuscar.clear();
            cmbFiltroDia.setValue(OPCION_TODOS);
            cmbFiltroMes.setValue(OPCION_TODOS);
            cmbFiltroAnio.setValue(OPCION_TODOS);
        } finally {
            actualizandoCombos = false;
        }
        cargarDatos();
    }

    @FXML
    public void editarProductoCosto() {
        ResumenGananciaProducto sel = tablaGanancias.getSelectionModel().getSelectedItem();
        if (sel == null || sel.getProducto() == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección Requerida",
                    "Seleccione un producto de la tabla para configurar su costo y precio de venta.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/ProductoFormulario.fxml"));
            Parent root = loader.load();

            ProductoFormularioControlador formCtrl = loader.getController();
            formCtrl.setTasaActual(tasaActual);
            formCtrl.setProducto(sel.getProducto());

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX ERP - Configurar Costo y Precio");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.initOwner(btnEditarCosto.getScene().getWindow());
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
    public void exportarExcel() {
        if (listaFiltrada.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin Datos", "No hay productos para exportar.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Reporte de Ganancias en Excel");
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        fileChooser.setInitialFileName(fechaHoy + "_Ganancias.xlsx");
        fileChooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Libros de Microsoft Excel (*.xlsx)", "*.xlsx"));

        Stage stage = (Stage) btnExportar.getScene().getWindow();
        File archivo = fileChooser.showSaveDialog(stage);

        if (archivo != null) {
            try {
                ExcelUtil.exportarGanancias(new ArrayList<>(listaFiltrada), tasaActual, archivo);
                mostrarAlerta(Alert.AlertType.INFORMATION, "Exportación Exitosa",
                        "Reporte de ganancias guardado en:\n" + archivo.getAbsolutePath());
            } catch (Exception e) {
                e.printStackTrace();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al Exportar",
                        "No se pudo generar el archivo: " + e.getMessage());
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
