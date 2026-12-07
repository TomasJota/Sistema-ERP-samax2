package com.samax2.controlador;

import com.samax2.modelo.PagoPendienteProveedor;
import com.samax2.modelo.Producto;
import com.samax2.modelo.Usuario;
import com.samax2.repositorio.PagoProveedorRepositorio;
import com.samax2.repositorio.ProductoRepositorio;
import com.samax2.repositorio.VentaRepositorio;
import com.samax2.servicio.TasaServicio;
import com.samax2.util.RelojUtil;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class MenuPrincipalControlador {

    @FXML
    private Label lblUsuarioRol;
    @FXML
    private Label lblFechaHora;
    @FXML
    private Label lblBienvenida;
    @FXML
    private Label lblVentasDia;
    @FXML
    private Label lblBajosStock;
    @FXML
    private Label lblProximosVencer;
    @FXML
    private Label lblPagosProveedores;
    @FXML
    private Label lblTasaDolar;

    @FXML
    private Button btnInventario;
    @FXML
    private Button btnVentas;
    @FXML
    private Button btnHistorialVentas;
    @FXML
    private Button btnReportes;
    @FXML
    private Button btnProveedores;
    @FXML
    private Button btnUsuarios;
    @FXML
    private Button btnGanancias;
    @FXML
    private Button btnSalir;
    @FXML
    private Button btnRefrescar;
    @FXML
    private Button btnInfo;
    @FXML
    private Button btnActualizarTasa;
    @FXML
    private Button btnRegistrarProductoRapido;
    @FXML
    private Button btnNuevaVenta;

    private Usuario usuarioLogueado;
    private static boolean alertaPagosMostradaEnSesion = false;

    private final ProductoRepositorio productoRepo = new ProductoRepositorio();
    private final VentaRepositorio ventaRepo = new VentaRepositorio();
    private final PagoProveedorRepositorio pagoProveedorRepo = new PagoProveedorRepositorio();
    private final TasaServicio tasaServicio = new TasaServicio();

    @FXML
    public void initialize() {
        RelojUtil.iniciarReloj(lblFechaHora);
        cargarDashboard();

        // Configuración de atajos de teclado globales en la ventana
        btnInventario.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.setOnKeyPressed(event -> {
                    switch (event.getCode()) {
                        case F1:
                            abrirInfo();
                            break;
                        case F2:
                            abrirRegistrarProductoRapido();
                            break;
                        case F4:
                            actualizarTasaManual(null);
                            break;
                        case F5:
                            refrescarDashboard();
                            break;
                        case F6:
                            abrirInventario();
                            break;
                        case F7:
                            abrirVentas();
                            break;
                        case F8:
                            abrirReportes();
                            break;
                        case F9:
                            abrirProveedores();
                            break;
                        case F10:
                            abrirUsuarios();
                            break;
                        case F11:
                            abrirGanancias();
                            break;
                        case F12:
                            cerrarSesion(null);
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
            String nombreRol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "Usuario";
            lblBienvenida.setText("Bienvenido: " + usuario.getNombre());
            lblUsuarioRol.setText("Usuario: " + usuario.getNombre() + " (" + nombreRol + ")");

            // Control de acceso según el Rol
            boolean esAdmin = nombreRol.equalsIgnoreCase("ADMINISTRADOR") || nombreRol.equalsIgnoreCase("ADMIN");
            boolean esSupervisor = nombreRol.equalsIgnoreCase("SUPERVISOR");

            if (!esAdmin) {
                btnUsuarios.setDisable(true);
                btnGanancias.setDisable(true);
            }
            if (!esAdmin && !esSupervisor) {
                btnActualizarTasa.setDisable(true);
            }
        }
    }

    @FXML
    public void refrescarDashboard() {
        cargarDashboard();
    }

    private void cargarDashboard() {
        // Cargar métricas en segundo plano
        Task<Void> task = new Task<>() {
            private long ventasDia;
            private long bajosStock;
            private long proxVencer;
            private List<PagoPendienteProveedor> pagosUrgentes;
            private int totalPagosPendientes;
            private String tasaStr;

            @Override
            protected Void call() throws Exception {
                ventasDia = ventaRepo.contarVentasHoy();
                bajosStock = productoRepo.contarBajoStock(5);
                proxVencer = productoRepo.contarProximosVencer(30);
                pagosUrgentes = pagoProveedorRepo.obtenerUrgentes(7);
                totalPagosPendientes = pagoProveedorRepo.obtenerTodosPendientes().size();
                tasaStr = tasaServicio.obtenerTasaLocal();
                return null;
            }

            @Override
            protected void succeeded() {
                lblVentasDia.setText(String.format("%03d", ventasDia));
                lblBajosStock.setText(String.valueOf(bajosStock));
                lblProximosVencer.setText(String.valueOf(proxVencer));

                int cantUrgentes = (pagosUrgentes != null) ? pagosUrgentes.size() : 0;
                if (cantUrgentes > 0) {
                    double sumaUrgentes = 0.0;
                    for (PagoPendienteProveedor p : pagosUrgentes) {
                        if (p.getMontoDolar() != null) {
                            sumaUrgentes += p.getMontoDolar();
                        }
                    }
                    lblPagosProveedores.setText(String.format("%d urgente(s) ($ %.2f)", cantUrgentes, sumaUrgentes));
                    lblPagosProveedores.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #C62828;");
                } else if (totalPagosPendientes > 0) {
                    lblPagosProveedores.setText("0 urgentes (" + totalPagosPendientes + " pend.)");
                    lblPagosProveedores.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #002B66;");
                } else {
                    lblPagosProveedores.setText("0");
                    lblPagosProveedores.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2E7D32;");
                }

                if (tasaStr != null && !tasaStr.startsWith("Error") && !tasaStr.contains("Sin conexión")) {
                    lblTasaDolar.setText(tasaStr + " Bs/$");
                    try {
                        String fecha = tasaServicio.obtenerFechaUltimaActualizacion();
                        javafx.scene.control.Tooltip tooltip = new javafx.scene.control.Tooltip("Última actualización: " + fecha);
                        javafx.scene.control.Tooltip.install(lblTasaDolar, tooltip);
                    } catch (Exception ignored) {}
                } else {
                    lblTasaDolar.setText(tasaStr != null ? tasaStr : "Sin conexión");
                }

                if (!alertaPagosMostradaEnSesion && pagosUrgentes != null && !pagosUrgentes.isEmpty()) {
                    alertaPagosMostradaEnSesion = true;
                    Platform.runLater(() -> mostrarNotificacionPagosPendientes(pagosUrgentes));
                }
            }
        };

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    public void verProductosBajosStock() {
        List<Producto> lista = productoRepo.obtenerBajoStock(5);
        mostrarVentanaListaProductos(
                "SAMAX ERP - Productos Bajos en Stock",
                "  |  Alerta de Inventario Bajo Stock",
                "Productos con stock menor o igual a 5 unidades (" + lista.size() + " encontrado(s)):",
                lista,
                false
        );
    }

    @FXML
    public void verProductosProximosVencer() {
        List<Producto> lista = productoRepo.obtenerProximosVencer(30);
        mostrarVentanaListaProductos(
                "SAMAX ERP - Productos Próximos a Vencer",
                "  |  Alerta de Vencimiento",
                "Productos vencidos o que vencen en los próximos 30 días (" + lista.size() + " encontrado(s)):",
                lista,
                true
        );
    }

    private void mostrarVentanaListaProductos(String tituloVentana, String subtituloBar,
                                              String descripcion, List<Producto> productos,
                                              boolean modoVencimiento) {
        Stage modal = new Stage();
        com.samax2.util.Navegador.aplicarIcono(modal);
        modal.setTitle(tituloVentana);
        modal.initModality(Modality.APPLICATION_MODAL);
        if (btnInventario.getScene() != null && btnInventario.getScene().getWindow() != null) {
            modal.initOwner(btnInventario.getScene().getWindow());
        }

        BorderPane root = new BorderPane();
        root.getStylesheets().add(getClass().getResource("/estilos/estilos.css").toExternalForm());

        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPrefHeight(40);
        topBar.getStyleClass().add("top-bar");
        Label lblLogo = new Label("SAMAX");
        lblLogo.getStyleClass().add("top-bar-title");
        Label lblSub = new Label(subtituloBar);
        lblSub.getStyleClass().add("top-bar-sub");
        topBar.getChildren().addAll(lblLogo, lblSub);
        root.setTop(topBar);

        VBox centro = new VBox(10);
        centro.setPadding(new Insets(12));

        Label lblDesc = new Label(descripcion);
        lblDesc.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #002B66;");
        lblDesc.setWrapText(true);

        TableView<Producto> tabla = new TableView<>();
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        TableColumn<Producto, Long> colId = new TableColumn<>("ID");
        colId.setPrefWidth(55);
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<Producto, String> colNombre = new TableColumn<>("Producto");
        colNombre.setPrefWidth(200);
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));

        TableColumn<Producto, String> colProv = new TableColumn<>("Proveedor");
        colProv.setPrefWidth(150);
        colProv.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getProveedor() != null ? c.getValue().getProveedor().getNombre() : "Sin proveedor"));

        TableColumn<Producto, Integer> colStock = new TableColumn<>("Stock");
        colStock.setPrefWidth(75);
        colStock.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCantidad()));

        TableColumn<Producto, String> colPrecio = new TableColumn<>("Precio ($)");
        colPrecio.setPrefWidth(85);
        colPrecio.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPrecio() != null ? String.format("$ %.2f", c.getValue().getPrecio()) : "$ 0.00"));

        TableColumn<Producto, String> colVenc = new TableColumn<>("Vencimiento");
        colVenc.setPrefWidth(105);
        colVenc.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFechaVencimiento() != null && !c.getValue().getFechaVencimiento().isEmpty()
                        ? c.getValue().getFechaVencimiento() : "N/A"));

        TableColumn<Producto, String> colEstado = new TableColumn<>("Condición");
        colEstado.setPrefWidth(130);
        colEstado.setCellValueFactory(c -> {
            Producto p = c.getValue();
            if (modoVencimiento) {
                LocalDate fv = productoRepo.parsearFechaProducto(p.getFechaVencimiento());
                if (fv == null) return new SimpleStringProperty("--");
                long dias = ChronoUnit.DAYS.between(LocalDate.now(), fv);
                if (dias < 0) return new SimpleStringProperty("VENCIDO (" + Math.abs(dias) + " d)");
                if (dias == 0) return new SimpleStringProperty("VENCE HOY");
                return new SimpleStringProperty("Vence en " + dias + " d");
            } else {
                int cant = (p.getCantidad() != null) ? p.getCantidad() : 0;
                return new SimpleStringProperty(cant <= 0 ? "AGOTADO" : "Bajo stock (" + cant + ")");
            }
        });
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.startsWith("AGOTADO") || item.startsWith("VENCIDO") || item.startsWith("VENCE HOY")) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold; -fx-background-color: #FFEBEE;");
                    } else {
                        setStyle("-fx-text-fill: #E65100; -fx-font-weight: bold; -fx-background-color: #FFF3E0;");
                    }
                }
            }
        });

        tabla.getColumns().addAll(colId, colNombre, colProv, colStock, colPrecio, colVenc, colEstado);
        tabla.setItems(FXCollections.observableArrayList(productos));
        tabla.setPlaceholder(new Label("No hay productos que cumplan esta condición."));

        Button btnIrInventario = new Button("📦 Ir a Inventario");
        btnIrInventario.getStyleClass().add("btn-primary");
        btnIrInventario.setPrefHeight(30);
        btnIrInventario.setOnAction(e -> {
            modal.close();
            abrirInventario();
        });

        Button btnCerrar = new Button("Cerrar");
        btnCerrar.getStyleClass().add("btn-neutral");
        btnCerrar.setPrefHeight(30);
        btnCerrar.setOnAction(e -> modal.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox pie = new HBox(10, spacer, btnIrInventario, btnCerrar);
        pie.setAlignment(Pos.CENTER_RIGHT);

        centro.getChildren().addAll(lblDesc, tabla, pie);
        root.setCenter(centro);

        modal.setScene(new Scene(root, 760, 440));
        modal.showAndWait();
    }

    private void mostrarNotificacionPagosPendientes(List<PagoPendienteProveedor> urgentes) {
        Stage modal = new Stage();
        com.samax2.util.Navegador.aplicarIcono(modal);
        modal.setTitle("SAMAX ERP - Recordatorio de Pagos a Proveedores");
        modal.initModality(Modality.APPLICATION_MODAL);
        if (btnInventario.getScene() != null && btnInventario.getScene().getWindow() != null) {
            modal.initOwner(btnInventario.getScene().getWindow());
        }

        BorderPane root = new BorderPane();
        root.getStylesheets().add(getClass().getResource("/estilos/estilos.css").toExternalForm());

        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPrefHeight(40);
        topBar.getStyleClass().add("top-bar");
        Label lblLogo = new Label("SAMAX");
        lblLogo.getStyleClass().add("top-bar-title");
        Label lblSub = new Label("  |  Notificación de Pagos Pendientes (7 días)");
        lblSub.getStyleClass().add("top-bar-sub");
        topBar.getChildren().addAll(lblLogo, lblSub);
        root.setTop(topBar);

        VBox centro = new VBox(10);
        centro.setPadding(new Insets(12));

        double total = 0.0;
        for (PagoPendienteProveedor p : urgentes) {
            if (p.getMontoDolar() != null) {
                total += p.getMontoDolar();
            }
        }

        Label lblAviso = new Label(String.format(
                "⚠️ Tienes %d pago(s) a proveedor(es) vencido(s) o por vencer dentro de los próximos 7 días (Total: $ %.2f):",
                urgentes.size(), total));
        lblAviso.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #856404; -fx-background-color: #FFF3CD; -fx-padding: 8 10; -fx-background-radius: 5;");
        lblAviso.setWrapText(true);

        TableView<PagoPendienteProveedor> tabla = new TableView<>();
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        TableColumn<PagoPendienteProveedor, String> colProv = new TableColumn<>("Proveedor");
        colProv.setPrefWidth(140);
        colProv.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getProveedor() != null ? c.getValue().getProveedor().getNombre() : "--"));

        TableColumn<PagoPendienteProveedor, String> colConc = new TableColumn<>("Concepto");
        colConc.setPrefWidth(150);
        colConc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConcepto()));

        TableColumn<PagoPendienteProveedor, String> colMonto = new TableColumn<>("Monto ($)");
        colMonto.setPrefWidth(80);
        colMonto.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getMontoDolar() != null ? String.format("$ %.2f", c.getValue().getMontoDolar()) : "$ 0.00"));

        TableColumn<PagoPendienteProveedor, String> colFecha = new TableColumn<>("Fecha Límite");
        colFecha.setPrefWidth(95);
        colFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaLimiteFormateada()));

        TableColumn<PagoPendienteProveedor, String> colEstado = new TableColumn<>("Estado");
        colEstado.setPrefWidth(105);
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEtiquetaEstado()));
        colEstado.setCellFactory(col -> new TableCell<>() {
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
                    } else {
                        setStyle("-fx-text-fill: #E65100; -fx-font-weight: bold; -fx-background-color: #FFF3E0;");
                    }
                }
            }
        });

        TableColumn<PagoPendienteProveedor, String> colNota = new TableColumn<>("Nota");
        colNota.setPrefWidth(160);
        colNota.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNota() != null ? c.getValue().getNota() : ""));

        tabla.getColumns().addAll(colProv, colConc, colMonto, colFecha, colEstado, colNota);
        tabla.setItems(FXCollections.observableArrayList(urgentes));

        Button btnIrProv = new Button("🔀 Ir a Proveedores");
        btnIrProv.getStyleClass().add("btn-primary");
        btnIrProv.setPrefHeight(30);
        btnIrProv.setOnAction(e -> {
            modal.close();
            abrirProveedores();
        });

        Button btnEntendido = new Button("Entendido");
        btnEntendido.getStyleClass().add("btn-neutral");
        btnEntendido.setPrefHeight(30);
        btnEntendido.setOnAction(e -> modal.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox pie = new HBox(10, spacer, btnIrProv, btnEntendido);
        pie.setAlignment(Pos.CENTER_RIGHT);

        centro.getChildren().addAll(lblAviso, tabla, pie);
        root.setCenter(centro);

        modal.setScene(new Scene(root, 780, 420));
        modal.showAndWait();
    }

    @FXML
    public void abrirInventario() {
        abrirVentana("/vistas/Inventario.fxml", "SAMAX ERP - Consulta de Inventario", controlador -> {
            if (controlador instanceof InventarioControlador invCtrl) {
                invCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirVentas() {
        abrirVentana("/vistas/PuntoVenta.fxml", "SAMAX ERP - Punto de Venta", controlador -> {
            if (controlador instanceof PuntoVentaControlador pvCtrl) {
                pvCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirHistorialVentas() {
        abrirVentana("/vistas/HistorialVentas.fxml", "SAMAX ERP - Historial de Ventas", controlador -> {
            if (controlador instanceof HistorialVentasControlador histCtrl) {
                histCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirReportes() {
        abrirVentana("/vistas/Reportes.fxml", "SAMAX ERP - Gestión de Reportes por Correo", controlador -> {
            if (controlador instanceof ReportesControlador repCtrl) {
                repCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirProveedores() {
        abrirVentana("/vistas/Proveedores.fxml", "SAMAX ERP - Directorio de Proveedores", controlador -> {
            if (controlador instanceof ProveedoresControlador provCtrl) {
                provCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirUsuarios() {
        if (usuarioLogueado != null && usuarioLogueado.getRol() != null &&
                !usuarioLogueado.getRol().getNombre().toUpperCase().contains("ADMIN")) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Acceso Restringido");
            alert.setHeaderText(null);
            alert.setContentText(
                    "El módulo de usuarios está restringido exclusivamente a usuarios con rol de Administrador.");
            alert.showAndWait();
            return;
        }

        abrirVentana("/vistas/Usuarios.fxml", "SAMAX ERP - Gestión de Usuarios", controlador -> {
            if (controlador instanceof UsuariosControlador usrCtrl) {
                usrCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirGanancias() {
        if (usuarioLogueado != null && usuarioLogueado.getRol() != null &&
                !usuarioLogueado.getRol().getNombre().toUpperCase().contains("ADMIN")) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Acceso Restringido");
            alert.setHeaderText(null);
            alert.setContentText(
                    "El dashboard de ganancias está restringido exclusivamente a usuarios con rol de Administrador.");
            alert.showAndWait();
            return;
        }

        abrirVentana("/vistas/DashboardGanancias.fxml", "SAMAX ERP - Dashboard de Ganancias", controlador -> {
            if (controlador instanceof DashboardGananciasControlador ganCtrl) {
                ganCtrl.setUsuarioLogueado(usuarioLogueado);
            }
        });
    }

    @FXML
    public void abrirRegistrarProductoRapido() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/ProductoFormulario.fxml"));
            Parent root = loader.load();

            ProductoFormularioControlador formCtrl = loader.getController();
            formCtrl.setProducto(null);

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX ERP - Registrar Producto");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            cargarDashboard();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void abrirInfo() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/AcercaDeDialog.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX ERP - Acerca del Sistema");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void actualizarTasaManual(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/ActualizarTasaDialog.fxml"));
            Parent root = loader.load();

            ActualizarTasaControlador ctrl = loader.getController();

            Stage stage = new Stage();
            com.samax2.util.Navegador.aplicarIcono(stage);
            stage.setTitle("SAMAX - Modificar Tasa de Cambio");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (ctrl.isTasaActualizada()) {
                cargarDashboard();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void abrirVentana(String rutaFxml, String titulo, java.util.function.Consumer<Object> setupControlador) {
        try {
            com.samax2.util.Navegador.cambiarVista(btnInventario, rutaFxml, titulo, setupControlador);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error de Navegación");
            alert.setHeaderText("No se pudo abrir la ventana");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    public void cerrarSesion(ActionEvent event) {
        alertaPagosMostradaEnSesion = false;
        try {
            Stage stage = (Stage) btnSalir.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/vistas/Inicio.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, com.samax2.Samax2.LOGIN_ANCHO, com.samax2.Samax2.LOGIN_ALTO);
            stage.setMaximized(false);
            stage.setTitle("SANTIMAX MARKET - Inicio de Sesión");
            stage.setScene(scene);
            stage.setWidth(com.samax2.Samax2.LOGIN_ANCHO);
            stage.setHeight(com.samax2.Samax2.LOGIN_ALTO);
            stage.setMinWidth(480);
            stage.setMinHeight(480);
            stage.centerOnScreen();
            stage.setOnCloseRequest(e -> com.samax2.Samax2.cerrarAplicacion());
        } catch (Exception e) {
            com.samax2.Samax2.cerrarAplicacion();
        }
    }
}
