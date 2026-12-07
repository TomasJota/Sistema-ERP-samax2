package com.samax2.servicio;

/**
 *
 * @author Tomas Jota
 */

import com.samax2.modelo.TasaDolar;
import com.samax2.repositorio.TasaDolarRepositorio;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TasaServicio {

    private final TasaDolarRepositorio tasaRepo;

    public TasaServicio() {
        this.tasaRepo = new TasaDolarRepositorio();
    }

    /**
     * Obtiene la tasa guardada localmente en la base de datos (instantáneo, sin bloquear la interfaz).
     */
    public String obtenerTasaLocal() {
        TasaDolar tasaGuardada = tasaRepo.obtenerTasaActual();
        if (tasaGuardada != null && tasaGuardada.getValor() != null) {
            return String.format("%.2f", tasaGuardada.getValor());
        }
        return "Sin conexión";
    }

    /**
     * Sincroniza la tasa con la web ejecutando el script externo .exe y la guarda en la BD.
     * Solo debe ejecutarse en segundo plano (hilos/Task).
     */
    public String sincronizarTasaWeb() {
        try {
            // 1. Intentar obtener la tasa actual ejecutando el script .exe
            String rutaExe = "bin/obtenerTasaDolar.exe";
            File archivoExe = new File(rutaExe);

            if (archivoExe.exists()) {
                ProcessBuilder processBuilder = new ProcessBuilder(archivoExe.getAbsolutePath());
                Process process = processBuilder.start();

                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String resultado = reader.readLine();

                int exitCode = process.waitFor();

                if (exitCode == 0 && resultado != null && !resultado.trim().isEmpty()
                        && !resultado.equalsIgnoreCase("Error")) {
                    String valorTexto = resultado.trim();

                    try {
                        // Reemplazar comas por puntos si viniera en formato regional
                        double valorNumerico = Double.parseDouble(valorTexto.replace(",", "."));
                        String fechaActual = LocalDateTime.now()
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

                        // Guardar o actualizar en SQLite
                        tasaRepo.guardarOActualizar(valorNumerico, fechaActual);

                        return String.format("%.2f", valorNumerico);
                    } catch (NumberFormatException e) {
                        System.err.println("Error al parsear el valor obtenido de Python: " + valorTexto);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("No se pudo conectar a Internet o fallo la ejecucion del .exe: " + e.getMessage());
        }

        // 2. FALLBACK OFFLINE: Si falla el script o no hay Internet, retornar la guardada localmente
        return obtenerTasaLocal();
    }

    public String obtenerTasaBCV() {
        return sincronizarTasaWeb();
    }

    // Método para consultar la fecha de la última actualización en la BD
    public String obtenerFechaUltimaActualizacion() {
        TasaDolar tasa = tasaRepo.obtenerTasaActual();
        if (tasa != null && tasa.getFechaActualizacion() != null) {
            return tasa.getFechaActualizacion();
        }
        return "Sin registro";
    }

}
