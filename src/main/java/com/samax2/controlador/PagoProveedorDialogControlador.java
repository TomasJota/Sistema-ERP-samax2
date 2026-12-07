package com.samax2.controlador;

import com.samax2.modelo.PagoPendienteProveedor;
import com.samax2.modelo.Proveedor;
import com.samax2.repositorio.PagoProveedorRepositorio;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.time.LocalDate;

public class PagoProveedorDialogControlador {

    @FXML
    private Label lblTituloDialogo;
    @FXML
    private Label lblProveedor;
    @FXML
    private TextField txtConcepto;
    @FXML
    private TextField txtMontoDolar;
    @FXML
    private Label lblMontoBs;
    @FXML
    private DatePicker dpFechaLimite;
    @FXML
    private ComboBox<String> cmbEstado;
    @FXML
    private TextArea txtNota;
    @FXML
    private Label lblMensaje;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnGuardar;

    private final PagoProveedorRepositorio pagoRepo = new PagoProveedorRepositorio();
    private Proveedor proveedor;
    private PagoPendienteProveedor pagoActual;
    private double tasaActual = 1.0;
    private boolean guardadoExitoso = false;

    @FXML
    public void initialize() {
        cmbEstado.getItems().setAll(
                PagoPendienteProveedor.ESTADO_PENDIENTE,
                PagoPendienteProveedor.ESTADO_PAGADO
        );
        cmbEstado.setValue(PagoPendienteProveedor.ESTADO_PENDIENTE);
        dpFechaLimite.setValue(LocalDate.now().plusDays(7));

        txtMontoDolar.textProperty().addListener((obs, oldVal, newVal) -> actualizarEquivalenteBs());
    }

    public void configurar(Proveedor proveedor, PagoPendienteProveedor pagoEditar, double tasaActual) {
        this.proveedor = proveedor;
        this.pagoActual = pagoEditar;
        this.tasaActual = (tasaActual > 0) ? tasaActual : 1.0;

        if (proveedor != null) {
            lblProveedor.setText(proveedor.getNombre());
        }

        if (pagoEditar != null) {
            lblTituloDialogo.setText("  |  Editar Pago / Nota");
            txtConcepto.setText(pagoEditar.getConcepto());
            txtMontoDolar.setText(String.format("%.2f", pagoEditar.getMontoDolar() != null ? pagoEditar.getMontoDolar() : 0.0).replace(",", "."));
            LocalDate fecha = pagoEditar.getFechaLimite();
            if (fecha != null) {
                dpFechaLimite.setValue(fecha);
            }
            cmbEstado.setValue(pagoEditar.getEstado() != null ? pagoEditar.getEstado() : PagoPendienteProveedor.ESTADO_PENDIENTE);
            txtNota.setText(pagoEditar.getNota() != null ? pagoEditar.getNota() : "");
        } else {
            lblTituloDialogo.setText("  |  Anotar Pago Pendiente");
        }

        actualizarEquivalenteBs();
    }

    private void actualizarEquivalenteBs() {
        String texto = txtMontoDolar.getText() != null ? txtMontoDolar.getText().trim().replace(",", ".") : "";
        try {
            double monto = texto.isEmpty() ? 0.0 : Double.parseDouble(texto);
            lblMontoBs.setText(String.format("Equivalente: Bs. %,.2f", monto * tasaActual));
        } catch (NumberFormatException e) {
            lblMontoBs.setText("Equivalente: --");
        }
    }

    @FXML
    public void guardar() {
        lblMensaje.setText("");

        if (proveedor == null) {
            lblMensaje.setText("No se ha seleccionado un proveedor válido.");
            return;
        }

        String concepto = txtConcepto.getText() != null ? txtConcepto.getText().trim() : "";
        if (concepto.isEmpty()) {
            lblMensaje.setText("Ingrese el concepto o número de factura.");
            txtConcepto.requestFocus();
            return;
        }

        String montoStr = txtMontoDolar.getText() != null ? txtMontoDolar.getText().trim().replace(",", ".") : "";
        double monto;
        try {
            monto = Double.parseDouble(montoStr);
            if (monto <= 0) {
                lblMensaje.setText("El monto debe ser mayor a 0.");
                txtMontoDolar.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            lblMensaje.setText("Ingrese un monto válido en dólares.");
            txtMontoDolar.requestFocus();
            return;
        }

        LocalDate fecha = dpFechaLimite.getValue();
        if (fecha == null) {
            lblMensaje.setText("Seleccione la fecha límite de pago.");
            dpFechaLimite.requestFocus();
            return;
        }

        String estado = cmbEstado.getValue() != null ? cmbEstado.getValue() : PagoPendienteProveedor.ESTADO_PENDIENTE;
        String nota = txtNota.getText() != null ? txtNota.getText().trim() : "";

        try {
            if (pagoActual == null) {
                pagoActual = new PagoPendienteProveedor();
                pagoActual.setProveedor(proveedor);
            }
            pagoActual.setConcepto(concepto);
            pagoActual.setMontoDolar(monto);
            pagoActual.setDia(fecha.getDayOfMonth());
            pagoActual.setMes(fecha.getMonthValue());
            pagoActual.setAnio(fecha.getYear());
            pagoActual.setEstado(estado);
            pagoActual.setNota(nota);

            pagoRepo.guardar(pagoActual);
            guardadoExitoso = true;
            cerrar();
        } catch (Exception e) {
            e.printStackTrace();
            lblMensaje.setText("Error al guardar: " + e.getMessage());
        }
    }

    @FXML
    public void cancelar() {
        cerrar();
    }

    private void cerrar() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    public boolean isGuardadoExitoso() {
        return guardadoExitoso;
    }
}
