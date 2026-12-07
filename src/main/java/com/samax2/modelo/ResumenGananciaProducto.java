package com.samax2.modelo;

/**
 * DTO resumen de rentabilidad por producto para el Dashboard de Ganancias.
 */
public class ResumenGananciaProducto {

    private final Producto producto;
    private final String nombre;
    private final String proveedorNombre;
    private final double costoUnitario;
    private final double precioVenta;
    private final double gananciaUnitaria;
    private final double margenSobreCosto;
    private final double margenSobreVenta;
    private final int stockActual;
    private final double gananciaProyectadaStock;
    private int unidadesVendidas;
    private double ingresosPeriodo;
    private double costoPeriodo;
    private double gananciaPeriodo;

    public ResumenGananciaProducto(Producto producto) {
        this.producto = producto;
        this.nombre = (producto.getNombre() != null) ? producto.getNombre() : "--";
        this.proveedorNombre = (producto.getProveedor() != null && producto.getProveedor().getNombre() != null)
                ? producto.getProveedor().getNombre()
                : "Sin proveedor";
        this.costoUnitario = producto.getPrecioCosto();
        this.precioVenta = (producto.getPrecio() != null) ? producto.getPrecio() : 0.0;
        this.gananciaUnitaria = producto.getGananciaUnitaria();
        this.margenSobreCosto = producto.getPorcentajeSobreCosto();
        this.margenSobreVenta = producto.getPorcentajeSobreVenta();
        this.stockActual = (producto.getCantidad() != null) ? producto.getCantidad() : 0;
        this.gananciaProyectadaStock = this.gananciaUnitaria * this.stockActual;
    }

    public void registrarVenta(int cantidad, double precioUnitarioVenta, double costoEfectivo) {
        this.unidadesVendidas += cantidad;
        this.ingresosPeriodo += precioUnitarioVenta * cantidad;
        this.costoPeriodo += costoEfectivo * cantidad;
        this.gananciaPeriodo += (precioUnitarioVenta - costoEfectivo) * cantidad;
    }

    public Producto getProducto() {
        return producto;
    }

    public String getNombre() {
        return nombre;
    }

    public String getProveedorNombre() {
        return proveedorNombre;
    }

    public double getCostoUnitario() {
        return costoUnitario;
    }

    public double getPrecioVenta() {
        return precioVenta;
    }

    public double getGananciaUnitaria() {
        return gananciaUnitaria;
    }

    public double getMargenSobreCosto() {
        return margenSobreCosto;
    }

    public double getMargenSobreVenta() {
        return margenSobreVenta;
    }

    public int getStockActual() {
        return stockActual;
    }

    public double getGananciaProyectadaStock() {
        return gananciaProyectadaStock;
    }

    public int getUnidadesVendidas() {
        return unidadesVendidas;
    }

    public double getIngresosPeriodo() {
        return ingresosPeriodo;
    }

    public double getCostoPeriodo() {
        return costoPeriodo;
    }

    public double getGananciaPeriodo() {
        return gananciaPeriodo;
    }
}
