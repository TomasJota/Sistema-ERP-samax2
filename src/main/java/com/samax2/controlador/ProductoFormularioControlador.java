package com.samax2.controlador;

import com.samax2.modelo.Producto;
import com.samax2.modelo.Proveedor;
import com.samax2.repositorio.ProductoRepositorio;
import com.samax2.repositorio.ProveedorRepositorio;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ProductoFormularioControlador {

    @FXML private Label lblTituloVentana;
    @FXML private TextField txtNombre;
    @FXML private TextField txtCosto;
    @FXML private Label lblCostoBsEquiv;
    @FXML private TextField txtPrecio;
    @FXML private Label lblPrecioBsEquiv;
    @FXML private Label lblGananciaPreview;
    @FXML private Spinner<Integer> spnCantidad;
    @FXML private ComboBox<Proveedor> cmbProveedor;
    @FXML private DatePicker dpFechaEntrada;
    @FXML private DatePicker dpFechaVencimiento;
    @FXML private Label lblMensaje;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private Producto productoActual;
    private double tasaActual = 1.0;
    private boolean guardadoExitoso = false;

    private final ProductoRepositorio productoRepo = new ProductoRepositorio();
    private final ProveedorRepositorio proveedorRepo = new ProveedorRepositorio();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @FXML
    public void initialize() {
        spnCantidad.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100000, 0));
        cargarProveedores();

        // Cálculo dinámico del costo, precio en Bs y ganancia estimada
        txtCosto.textProperty().addListener((obs, oldVal, newVal) -> actualizarEquivalenteBs());
        txtPrecio.textProperty().addListener((obs, oldVal, newVal) -> actualizarEquivalenteBs());

        dpFechaEntrada.setValue(LocalDate.now());

        // Atajos de teclado
        btnGuardar.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F2:
                        case F3:
                            guardar();
                            break;
                        case F12:
                        case ESCAPE:
                            cancelar();
                            break;
                        default:
                            break;
                    }
                });
            }
        });
    }

    private void cargarProveedores() {
        List<Proveedor> lista = proveedorRepo.obtenerTodos();
        cmbProveedor.setItems(FXCollections.observableArrayList(lista));
    }

    public void setTasaActual(double tasa) {
        this.tasaActual = (tasa > 0) ? tasa : 1.0;
        actualizarEquivalenteBs();
    }

    private void actualizarEquivalenteBs() {
        double pCosto = parsearDecimalSeguro(txtCosto.getText());
        double pVenta = parsearDecimalSeguro(txtPrecio.getText());

        lblCostoBsEquiv.setText(String.format("≈ Bs. %.2f", pCosto * tasaActual));
        lblPrecioBsEquiv.setText(String.format("≈ Bs. %.2f", pVenta * tasaActual));

        double ganancia = pVenta - pCosto;
        double margenCosto = (pCosto > 0) ? (ganancia / pCosto) * 100.0 : 0.0;
        double margenVenta = (pVenta > 0) ? (ganancia / pVenta) * 100.0 : 0.0;

        lblGananciaPreview.setText(String.format(
                "Ganancia: $ %.2f | S/Costo: %.1f%% | S/Venta: %.1f%%",
                ganancia, margenCosto, margenVenta));

        if (ganancia > 0) {
            lblGananciaPreview.setStyle("-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #2E7D32;");
        } else if (ganancia < 0) {
            lblGananciaPreview.setStyle("-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #C62828;");
        } else {
            lblGananciaPreview.setStyle("-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #E65100;");
        }
    }

    private double parsearDecimalSeguro(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(texto.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public void setProducto(Producto producto) {
        this.productoActual = producto;
        if (producto != null) {
            lblTituloVentana.setText(" ERP  |  Editar Producto Existente");
            btnGuardar.setText("Actualizar (F3)");

            txtNombre.setText(producto.getNombre());
            txtCosto.setText(String.format("%.2f", producto.getPrecioCosto()).replace(",", "."));
            txtPrecio.setText(producto.getPrecio() != null ? String.valueOf(producto.getPrecio()) : "0.00");
            spnCantidad.getValueFactory().setValue(producto.getCantidad() != null ? producto.getCantidad() : 0);

            if (producto.getProveedor() != null) {
                for (Proveedor prov : cmbProveedor.getItems()) {
                    if (prov.getId().equals(producto.getProveedor().getId())) {
                        cmbProveedor.setValue(prov);
                        break;
                    }
                }
            }

            if (producto.getFechaEntrada() != null && !producto.getFechaEntrada().trim().isEmpty()) {
                try {
                    dpFechaEntrada.setValue(LocalDate.parse(producto.getFechaEntrada().trim(), DATE_FMT));
                } catch (Exception ignored) {
                }
            }

            if (producto.getFechaVencimiento() != null && !producto.getFechaVencimiento().trim().isEmpty()) {
                try {
                    dpFechaVencimiento.setValue(LocalDate.parse(producto.getFechaVencimiento().trim(), DATE_FMT));
                } catch (Exception ignored) {
                }
            }

            actualizarEquivalenteBs();
        } else {
            lblTituloVentana.setText(" ERP  |  Registrar Nuevo Producto");
            btnGuardar.setText("Guardar (F2)");
        }
    }

    @FXML
    private void guardar() {
        String nombre = txtNombre.getText().trim();
        String costoStr = txtCosto.getText() != null ? txtCosto.getText().trim().replace(",", ".") : "";
        String precioStr = txtPrecio.getText().trim().replace(",", ".");
        Integer cantidad = spnCantidad.getValue();
        Proveedor proveedor = cmbProveedor.getValue();

        if (nombre.isEmpty()) {
            lblMensaje.setText("El nombre del producto es obligatorio.");
            txtNombre.requestFocus();
            return;
        }

        double precioCosto = 0.0;
        if (!costoStr.isEmpty()) {
            try {
                precioCosto = Double.parseDouble(costoStr);
                if (precioCosto < 0) {
                    lblMensaje.setText("El costo no puede ser negativo.");
                    txtCosto.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                lblMensaje.setText("El costo debe ser un número válido.");
                txtCosto.requestFocus();
                return;
            }
        }

        double precio;
        try {
            precio = Double.parseDouble(precioStr);
            if (precio < 0) {
                lblMensaje.setText("El precio no puede ser negativo.");
                return;
            }
        } catch (NumberFormatException e) {
            lblMensaje.setText("El precio debe ser un número válido.");
            txtPrecio.requestFocus();
            return;
        }

        String fechaEntrada = (dpFechaEntrada.getValue() != null) ? dpFechaEntrada.getValue().format(DATE_FMT) : "";
        String fechaVencimiento = (dpFechaVencimiento.getValue() != null) ? dpFechaVencimiento.getValue().format(DATE_FMT) : "";

        if (productoActual == null) {
            productoActual = new Producto(nombre, proveedor, precioCosto, precio, cantidad, fechaEntrada, fechaVencimiento);
        } else {
            productoActual.setNombre(nombre);
            productoActual.setProveedor(proveedor);
            productoActual.setPrecioCosto(precioCosto);
            productoActual.setPrecio(precio);
            productoActual.setCantidad(cantidad);
            productoActual.setFechaEntrada(fechaEntrada);
            productoActual.setFechaVencimiento(fechaVencimiento);
        }

        try {
            productoRepo.guardar(productoActual);
            guardadoExitoso = true;
            cerrarVentana();
        } catch (Exception e) {
            lblMensaje.setText("Error al guardar: " + e.getMessage());
        }
    }

    @FXML
    private void cancelar() {
        guardadoExitoso = false;
        cerrarVentana();
    }

    private void cerrarVentana() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    public boolean isGuardadoExitoso() {
        return guardadoExitoso;
    }
}
