package com.samax2.util;

import com.samax2.modelo.Producto;
import com.samax2.modelo.Proveedor;
import com.samax2.modelo.ResumenGananciaProducto;
import com.samax2.modelo.Venta;
import com.samax2.modelo.VentaPago;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class ExcelUtil {

    private static CellStyle crearEstiloEncabezado(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    public static void exportarInventario(List<Producto> productos, double tasa, File archivo) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Inventario");

            CellStyle headerStyle = crearEstiloEncabezado(workbook);

            String[] columnas = {"ID", "Nombre del Producto", "Proveedor", "Costo ($)", "Precio ($)", "Precio (Bs)", "Stock", "Fecha Entrada", "Fecha Vencimiento"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columnas[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Producto p : productos) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(p.getId() != null ? p.getId() : 0);
                row.createCell(1).setCellValue(p.getNombre() != null ? p.getNombre() : "");
                row.createCell(2).setCellValue(p.getProveedor() != null ? p.getProveedor().getNombre() : "Sin proveedor");
                row.createCell(3).setCellValue(p.getPrecioCosto());
                row.createCell(4).setCellValue(p.getPrecio() != null ? p.getPrecio() : 0.0);

                double precioBs = (p.getPrecio() != null) ? p.getPrecio() * tasa : 0.0;
                row.createCell(5).setCellValue(precioBs);
                row.createCell(6).setCellValue(p.getCantidad() != null ? p.getCantidad() : 0);
                row.createCell(7).setCellValue(p.getFechaEntrada() != null ? p.getFechaEntrada() : "");
                row.createCell(8).setCellValue(p.getFechaVencimiento() != null ? p.getFechaVencimiento() : "");
            }

            for (int i = 0; i < columnas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(archivo)) {
                workbook.write(out);
            }
        }
    }

    public static void exportarHistorialVentas(List<Venta> ventas, double tasa, File archivo) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Historial_Ventas");

            CellStyle headerStyle = crearEstiloEncabezado(workbook);

            String[] columnas = {"N° Folio", "Cajero / Operador", "Fecha y Hora", "Total ($)", "Total (Bs)", "Formas de Pago"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columnas[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Venta v : ventas) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(v.getId() != null ? v.getId() : 0);
                row.createCell(1).setCellValue(v.getUsuario() != null ? v.getUsuario().getNombre() : "Desconocido");
                row.createCell(2).setCellValue(v.getFechaFormateada());
                row.createCell(3).setCellValue(v.getTotal() != null ? v.getTotal() : 0.0);

                double totalBs = (v.getTotal() != null) ? v.getTotal() * tasa : 0.0;
                row.createCell(4).setCellValue(totalBs);

                String pagosStr = "";
                if (v.getPagos() != null && !v.getPagos().isEmpty()) {
                    pagosStr = v.getPagos().stream()
                            .map(p -> p.getMetodoPago() + ": $" + p.getMontoDolar() + " (Bs. " + p.getMontoBs() + ")")
                            .collect(Collectors.joining("; "));
                }
                row.createCell(5).setCellValue(pagosStr);
            }

            for (int i = 0; i < columnas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(archivo)) {
                workbook.write(out);
            }
        }
    }

    public static void exportarProveedores(List<Proveedor> proveedores, File archivo) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Proveedores");

            CellStyle headerStyle = crearEstiloEncabezado(workbook);

            String[] columnas = {"ID", "Nombre Comercial", "Teléfono", "Dirección"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columnas[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Proveedor p : proveedores) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(p.getId() != null ? p.getId() : 0);
                row.createCell(1).setCellValue(p.getNombre() != null ? p.getNombre() : "");
                row.createCell(2).setCellValue(p.getTelefono() != null ? p.getTelefono() : "");
                row.createCell(3).setCellValue(p.getDireccion() != null ? p.getDireccion() : "");
            }

            for (int i = 0; i < columnas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(archivo)) {
                workbook.write(out);
            }
        }
    }

    public static void exportarGanancias(List<ResumenGananciaProducto> resumenes, double tasa, File archivo) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Ganancias_Productos");

            CellStyle headerStyle = crearEstiloEncabezado(workbook);

            String[] columnas = {
                    "Producto", "Proveedor", "Costo ($)", "Precio Venta ($)",
                    "Ganancia / Ud ($)", "Ganancia / Ud (Bs)", "Margen s/Costo (%)",
                    "Margen s/Venta (%)", "Stock", "Vendidos (Período)", "Ganancia Total ($)"
            };
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columnas[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (ResumenGananciaProducto r : resumenes) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.getNombre());
                row.createCell(1).setCellValue(r.getProveedorNombre());
                row.createCell(2).setCellValue(r.getCostoUnitario());
                row.createCell(3).setCellValue(r.getPrecioVenta());
                row.createCell(4).setCellValue(r.getGananciaUnitaria());
                row.createCell(5).setCellValue(r.getGananciaUnitaria() * tasa);
                row.createCell(6).setCellValue(String.format("%.1f%%", r.getMargenSobreCosto()));
                row.createCell(7).setCellValue(String.format("%.1f%%", r.getMargenSobreVenta()));
                row.createCell(8).setCellValue(r.getStockActual());
                row.createCell(9).setCellValue(r.getUnidadesVendidas());
                row.createCell(10).setCellValue(r.getGananciaPeriodo());
            }

            for (int i = 0; i < columnas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream out = new FileOutputStream(archivo)) {
                workbook.write(out);
            }
        }
    }
}
