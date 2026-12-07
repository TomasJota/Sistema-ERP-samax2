package com.samax2.controlador;

import com.samax2.modelo.*;
import com.samax2.repositorio.MetodoPagoRepositorio;
import com.samax2.repositorio.ProductoRepositorio;
import com.samax2.repositorio.VentaRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.RelojUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PuntoVentaControlador {

    @FXML
    private Label lblUsuario;
    @FXML
    private Label lblTasa;
    @FXML
    private Label lblFechaHora;

    // Catálogo
    @FXML
    private TextField txtBuscarProducto;
    @FXML
    private TableView<Producto> tablaCatalogo;
    @FXML
    private TableColumn<Producto, String> colCatNombre;
    @FXML
    private TableColumn<Producto, Integer> colCatStock;
    @FXML
    private TableColumn<Producto, String> colCatPrecio;
    @FXML
    private Spinner<Integer> spnCantidad;
    @FXML
    private Button btnAgregarCarrito;

    // Carrito
    @FXML
    private Button btnQuitarCarrito;
    @FXML
    private TableView<VentaDetalle> tablaCarrito;
    @FXML
    private TableColumn<VentaDetalle, String> colCarProducto;
    @FXML
    private TableColumn<VentaDetalle, Integer> colCarCantidad;
    @FXML
    private TableColumn<VentaDetalle, String> colCarPrecioDolar;
    @FXML
    private TableColumn<VentaDetalle, String> colCarPrecioBs;
    @FXML
    private TableColumn<VentaDetalle, String> colCarSubtotalDolar;
    @FXML
    private TableColumn<VentaDetalle, String> colCarSubtotalBs;

    // Pagos
    @FXML
    private ComboBox<String> cmbMetodoPago;
    @FXML
    private TextField txtMontoPago;
    @FXML
    private Button btnAgregarPago;
    @FXML
    private Button btnEliminarPago;
    @FXML
    private TableView<VentaPago> tablaPagos;
    @FXML
    private TableColumn<VentaPago, String> colPagoMetodo;
    @FXML
    private TableColumn<VentaPago, String> colPagoDolar;
    @FXML
    private TableColumn<VentaPago, String> colPagoBs;

    // Totales
    @FXML
    private Label lblTotalPagarDolar;
    @FXML
    private Label lblTotalPagarBs;
    @FXML
    private Label lblTotalPagadoDolar;
    @FXML
    private Label lblTotalPagadoBs;
    @FXML
    private Label lblTituloRestante;
    @FXML
    private Label lblRestanteDolar;
    @FXML
    private Label lblRestanteBs;
    @FXML
    private Button btnFinalizarVenta;
    @FXML
    private Button btnRegresar;

    private Usuario usuarioLogueado;
    private double tasaActual = 1.0;

    private final ProductoRepositorio productoRepo = new ProductoRepositorio();
    private final MetodoPagoRepositorio metodoRepo = new MetodoPagoRepositorio();
    private final VentaRepositorio ventaRepo = new VentaRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();

    private final ObservableList<Producto> listaCatalogo = FXCollections.observableArrayList();
    private final ObservableList<VentaDetalle> listaCarrito = FXCollections.observableArrayList();
    private final ObservableList<VentaPago> listaPagos = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarTasa();
        spnCantidad.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 1000, 1));

        configurarTablas();
        cargarCatalogo();
        cargarMetodosPago();
        actualizarTotales();

        // Atajos de teclado
        tablaCatalogo.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F2:
                            agregarAlCarrito();
                            break;
                        case F3:
                            quitarDelCarrito();
                            break;
                        case F4:
                            agregarPago();
                            break;
                        case F6:
                            eliminarPago();
                            break;
                        case F7:
                            finalizarVenta();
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

    private void configurarTablas() {
        // Catálogo
        colCatNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCatStock.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colCatPrecio.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getPrecio();
            return new SimpleStringProperty(p != null ? String.format("$ %.2f", p) : "$ 0.00");
        });

        // Carrito
        colCarProducto.setCellValueFactory(new PropertyValueFactory<>("productoNombre"));
        colCarCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colCarPrecioDolar.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getPrecioUnitario();
            return new SimpleStringProperty(p != null ? String.format("$ %.2f", p) : "$ 0.00");
        });
        colCarPrecioBs.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getPrecioUnitarioBs();
            return new SimpleStringProperty(p != null ? String.format("Bs. %.2f", p) : "Bs. 0,00");
        });
        colCarSubtotalDolar.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getSubtotal();
            return new SimpleStringProperty(p != null ? String.format("$ %.2f", p) : "$ 0.00");
        });
        colCarSubtotalBs.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getSubtotalBs();
            return new SimpleStringProperty(p != null ? String.format("Bs. %.2f", p) : "Bs. 0,00");
        });
        tablaCarrito.setItems(listaCarrito);

        // Pagos
        colPagoMetodo.setCellValueFactory(new PropertyValueFactory<>("metodoPago"));
        colPagoDolar.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getMontoDolar();
            return new SimpleStringProperty(p != null ? String.format("$ %.2f", p) : "$ 0.00");
        });
        colPagoBs.setCellValueFactory(cellData -> {
            Double p = cellData.getValue().getMontoBs();
            return new SimpleStringProperty(p != null ? String.format("Bs. %.2f", p) : "Bs. 0,00");
        });
        tablaPagos.setItems(listaPagos);
    }

    private void cargarCatalogo() {
        List<Producto> productos = productoRepo.obtenerTodos();
        listaCatalogo.setAll(productos);

        FilteredList<Producto> filtrados = new FilteredList<>(listaCatalogo, p -> true);
        txtBuscarProducto.textProperty().addListener((obs, oldVal, newVal) -> {
            filtrados.setPredicate(p -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    return true;
                }
                String filter = newVal.toLowerCase().trim();
                return (p.getNombre() != null && p.getNombre().toLowerCase().contains(filter)) ||
                        (p.getId() != null && String.valueOf(p.getId()).contains(filter));
            });
        });
        tablaCatalogo.setItems(filtrados);
    }

    private void cargarMetodosPago() {
        List<MetodoPago> metodos = metodoRepo.obtenerTodos();
        ObservableList<String> nombres = FXCollections.observableArrayList();
        for (MetodoPago m : metodos) {
            nombres.add(m.getNombre());
        }
        cmbMetodoPago.setItems(nombres);
        if (!nombres.isEmpty()) {
            cmbMetodoPago.getSelectionModel().selectFirst();
        }
    }

    @FXML
    public void agregarAlCarrito() {
        Producto seleccionado = tablaCatalogo.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida",
                    "Por favor seleccione un producto del catálogo.");
            return;
        }

        int cantidadPedida = spnCantidad.getValue();
        if (cantidadPedida <= 0) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida", "La cantidad debe ser mayor a 0.");
            return;
        }

        // Verificar stock disponible considerando lo que ya esté en el carrito
        int yaEnCarrito = 0;
        VentaDetalle detalleExistente = null;
        for (VentaDetalle d : listaCarrito) {
            if (d.getProductoCodigo().equals(String.valueOf(seleccionado.getId()))) {
                yaEnCarrito += d.getCantidad();
                detalleExistente = d;
                break;
            }
        }

        int stockDisponible = (seleccionado.getCantidad() != null) ? seleccionado.getCantidad() : 0;
        if (yaEnCarrito + cantidadPedida > stockDisponible) {
            mostrarAlerta(Alert.AlertType.WARNING, "Stock insuficiente",
                    "No hay suficiente stock disponible.\nStock en almacén: " + stockDisponible +
                            "\nYa en carrito: " + yaEnCarrito);
            return;
        }

        double precioUnitario = (seleccionado.getPrecio() != null) ? seleccionado.getPrecio() : 0.0;
        double costoUnitario = seleccionado.getPrecioCosto();
        double precioUnitarioBs = precioUnitario * tasaActual;

        if (detalleExistente != null) {
            int nuevaCant = detalleExistente.getCantidad() + cantidadPedida;
            detalleExistente.setCantidad(nuevaCant);
            detalleExistente.setCostoUnitario(costoUnitario);
            detalleExistente.setSubtotal(nuevaCant * precioUnitario);
            detalleExistente.setSubtotalBs(nuevaCant * precioUnitarioBs);
            tablaCarrito.refresh();
        } else {
            double subtotal = cantidadPedida * precioUnitario;
            double subtotalBs = cantidadPedida * precioUnitarioBs;
            VentaDetalle nuevo = new VentaDetalle(
                    String.valueOf(seleccionado.getId()),
                    seleccionado.getNombre(),
                    cantidadPedida,
                    precioUnitario,
                    subtotal,
                    precioUnitarioBs,
                    subtotalBs);
            nuevo.setCostoUnitario(costoUnitario);
            listaCarrito.add(nuevo);
        }

        actualizarTotales();
        spnCantidad.getValueFactory().setValue(1);
    }

    @FXML
    public void quitarDelCarrito() {
        VentaDetalle seleccionado = tablaCarrito.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida",
                    "Seleccione un artículo del carrito para quitarlo.");
            return;
        }
        listaCarrito.remove(seleccionado);
        actualizarTotales();
    }

    @FXML
    public void agregarPago() {
        String metodo = cmbMetodoPago.getValue();
        if (metodo == null || metodo.trim().isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Método de Pago", "Por favor seleccione un método de pago.");
            return;
        }

        String montoStr = txtMontoPago.getText().trim().replace(",", ".");
        if (montoStr.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto requerido", "Por favor ingrese el monto del pago.");
            txtMontoPago.requestFocus();
            return;
        }

        double montoIngresado;
        try {
            montoIngresado = Double.parseDouble(montoStr);
            if (montoIngresado <= 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Monto inválido", "El monto debe ser mayor a 0.");
                return;
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Monto inválido", "Ingrese un valor numérico válido.");
            txtMontoPago.requestFocus();
            return;
        }

        double montoDolar;
        double montoBs;

        // Si el método es en divisas / dólares
        if (metodo.toLowerCase().contains("divisa") || metodo.contains("$")) {
            montoDolar = montoIngresado;
            montoBs = montoDolar * tasaActual;
        } else {
            // El usuario ingresó en Bs o en $, calculamos ambos según valor
            // Si el monto ingresado parece estar en Bs (ej: >= tasaActual/2 o si es un
            // método en Bs)
            if (montoIngresado >= 50.0 && tasaActual > 1.0) {
                montoBs = montoIngresado;
                montoDolar = montoBs / tasaActual;
            } else {
                montoDolar = montoIngresado;
                montoBs = montoDolar * tasaActual;
            }
        }

        VentaPago pago = new VentaPago(metodo, redondear(montoDolar), redondear(montoBs));
        listaPagos.add(pago);
        txtMontoPago.clear();
        actualizarTotales();
    }

    @FXML
    public void eliminarPago() {
        VentaPago seleccionado = tablaPagos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un pago para eliminarlo.");
            return;
        }
        listaPagos.remove(seleccionado);
        actualizarTotales();
    }

    private void actualizarTotales() {
        double totalVentaDolar = 0.0;
        for (VentaDetalle d : listaCarrito) {
            totalVentaDolar += (d.getSubtotal() != null) ? d.getSubtotal() : 0.0;
        }
        double totalVentaBs = totalVentaDolar * tasaActual;

        double totalPagadoDolar = 0.0;
        double totalPagadoBs = 0.0;
        for (VentaPago p : listaPagos) {
            totalPagadoDolar += (p.getMontoDolar() != null) ? p.getMontoDolar() : 0.0;
            totalPagadoBs += (p.getMontoBs() != null) ? p.getMontoBs() : 0.0;
        }

        double restanteDolar = totalVentaDolar - totalPagadoDolar;
        double restanteBs = totalVentaBs - totalPagadoBs;

        lblTotalPagarDolar.setText(String.format("%.2f $", totalVentaDolar));
        lblTotalPagarBs.setText(String.format("Bs. %,.2f", totalVentaBs));

        lblTotalPagadoDolar.setText(String.format("%.2f $", totalPagadoDolar));
        lblTotalPagadoBs.setText(String.format("Bs. %,.2f", totalPagadoBs));

        if (restanteDolar <= 0.009) {
            lblTituloRestante.setText("Vuelto:");
            double vueltoDolar = Math.abs(restanteDolar);
            double vueltoBs = Math.abs(restanteBs);
            lblRestanteDolar.setText(String.format("%.2f $", vueltoDolar));
            lblRestanteDolar.setStyle("-fx-text-fill: #2E7D32; -fx-font-size: 14px; -fx-font-weight: bold;");
            lblRestanteBs.setText(String.format("Bs. %,.2f", vueltoBs));
            lblRestanteBs.setStyle("-fx-text-fill: #2E7D32; -fx-font-size: 13px; -fx-font-weight: bold;");
        } else {
            lblTituloRestante.setText("Restante:");
            lblRestanteDolar.setText(String.format("%.2f $", restanteDolar));
            lblRestanteDolar.setStyle("-fx-text-fill: #C62828; -fx-font-size: 14px; -fx-font-weight: bold;");
            lblRestanteBs.setText(String.format("Bs. %,.2f", restanteBs));
            lblRestanteBs.setStyle("-fx-text-fill: #C62828; -fx-font-size: 13px; -fx-font-weight: bold;");
        }
    }

    @FXML
    public void finalizarVenta() {
        if (listaCarrito.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Carrito Vacío", "No hay artículos en el carrito de compras.");
            return;
        }

        double totalVentaDolar = 0.0;
        for (VentaDetalle d : listaCarrito) {
            totalVentaDolar += d.getSubtotal();
        }

        double totalPagadoDolar = 0.0;
        for (VentaPago p : listaPagos) {
            totalPagadoDolar += p.getMontoDolar();
        }

        if (totalPagadoDolar < (totalVentaDolar - 0.01)) {
            double falta = totalVentaDolar - totalPagadoDolar;
            double faltaBs = falta * tasaActual;
            mostrarAlerta(Alert.AlertType.WARNING, "Pago Incompleto",
                    String.format("El monto pagado no cubre el total de la venta.\nFaltan: $ %.2f (Bs. %.2f)", falta,
                            faltaBs));
            return;
        }

        LocalDateTime ahora = LocalDateTime.now();
        int dia = ahora.getDayOfMonth();
        int mes = ahora.getMonthValue();
        int anio = ahora.getYear();
        String hora = ahora.format(DateTimeFormatter.ofPattern("HH:mm"));
        Venta venta = new Venta(dia, mes, anio, hora, usuarioLogueado, redondear(totalVentaDolar));

        for (VentaDetalle detalle : listaCarrito) {
            venta.addDetalle(detalle);
        }

        for (VentaPago pago : listaPagos) {
            venta.addPago(pago);
        }

        try {
            ventaRepo.guardarVenta(venta);

            double vueltoDolar = Math.max(0.0, totalPagadoDolar - totalVentaDolar);
            double vueltoBs = vueltoDolar * tasaActual;

            String mensajeExito = String.format(
                    "¡Venta #%d procesada con éxito!\n\nTotal: $ %.2f (Bs. %,.2f)\nPagado: $ %.2f\nVuelto: $ %.2f (Bs. %,.2f)",
                    venta.getId() != null ? venta.getId() : 0,
                    totalVentaDolar,
                    totalVentaDolar * tasaActual,
                    totalPagadoDolar,
                    vueltoDolar,
                    vueltoBs);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Venta Exitosa", mensajeExito);

            // Limpiar caja
            listaCarrito.clear();
            listaPagos.clear();
            cargarCatalogo();
            actualizarTotales();

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al Facturar", "No se pudo guardar la venta: " + e.getMessage());
        }
    }

    @FXML
    public void regresar() {
        com.samax2.util.Navegador.regresarAlMenu(btnRegresar, usuarioLogueado);
    }

    private double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
