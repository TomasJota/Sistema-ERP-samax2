package com.samax2.servicio;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;
import java.util.Properties;

/**
 * Servicio para envío de correos electrónicos y reportes usando la API v3.1 de Mailjet.
 */
public class EmailServicio {

    private static final String RUTA_PROPERTIES = "datos/mail.properties";
    private static final String RUTA_PROPERTIES_ALT = "../datos/mail.properties";
    private static final String MAILJET_ENDPOINT = "https://api.mailjet.com/v3.1/send";

    /**
     * Carga las propiedades del archivo mail.properties.
     */
    public static Properties cargarConfiguracion() {
        Properties props = new Properties();
        File archivo = new File(RUTA_PROPERTIES);
        if (!archivo.exists()) {
            File alt = new File(RUTA_PROPERTIES_ALT);
            if (alt.exists()) {
                archivo = alt;
            }
        }
        if (archivo.exists()) {
            try (InputStreamReader reader = new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (Exception e) {
                System.err.println("Error al cargar " + archivo.getPath() + ": " + e.getMessage());
            }
        }
        return props;
    }

    /**
     * Obtiene el correo de destino predeterminado configurado en mail.properties.
     */
    public static String obtenerDestinatarioPredeterminado() {
        Properties props = cargarConfiguracion();
        String to = props.getProperty("mail.mailTo");
        if (to == null || to.trim().isEmpty()) {
            to = props.getProperty("mai.maitTo");
        }
        if (to == null || to.trim().isEmpty()) {
            to = props.getProperty("mail.to");
        }
        if (to != null && to.contains("@")) {
            return to.trim();
        }
        return "";
    }

    /**
     * Envía un correo electrónico mediante la API REST v3.1 de Mailjet con asunto, cuerpo y adjunto opcional.
     */
    public static void enviarCorreo(String destinatario, String asunto, String contenido, File adjunto) throws Exception {
        enviarCorreo(destinatario, asunto, contenido, adjunto, null);
    }

    /**
     * Envía un correo electrónico mediante la API REST v3.1 de Mailjet incluyendo el nombre del usuario remitente.
     */
    public static void enviarCorreo(String destinatario, String asunto, String contenido, File adjunto, String enviadoPor) throws Exception {
        Properties config = cargarConfiguracion();

        String apiKey = config.getProperty("mailjet.apiKey");
        String secretKey = config.getProperty("mailjet.secretKey");
        String remitente = config.getProperty("mail.mailFrom");

        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException("No se ha configurado 'mailjet.apiKey' en datos/mail.properties");
        }
        if (secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalStateException("No se ha configurado 'mailjet.secretKey' en datos/mail.properties");
        }
        if (remitente == null || remitente.trim().isEmpty() || !remitente.contains("@")) {
            throw new IllegalStateException("No se ha configurado un correo remitente válido ('mail.mailFrom') en datos/mail.properties");
        }

        apiKey = apiKey.trim();
        secretKey = secretKey.trim();
        remitente = remitente.trim();
        destinatario = destinatario.trim();

        String nombreMostrar = (enviadoPor != null && !enviadoPor.trim().isEmpty())
                ? "SAMAX ERP - " + enviadoPor.trim()
                : "SAMAX ERP - Reportes";

        String jsonBody = construirJsonMailjet(remitente, nombreMostrar, destinatario, asunto, contenido, adjunto);

        String credenciales = apiKey + ":" + secretKey;
        String authHeader = "Basic " + Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(MAILJET_ENDPOINT))
                .timeout(Duration.ofSeconds(25))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Authorization", authHeader)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        int status = response.statusCode();
        String body = response.body() != null ? response.body() : "";

        if (status < 200 || status >= 300 || body.contains("\"Status\":\"error\"") || body.contains("\"Status\": \"error\"")) {
            throw new IllegalStateException("Mailjet respondió HTTP " + status + ": " + body);
        }
    }

    private static String construirJsonMailjet(String remitente, String nombreMostrar, String destinatario,
                                               String asunto, String contenido, File adjunto) throws Exception {
        String htmlContenido = "<p>" + escaparHtml(contenido).replace("\n", "<br/>") + "</p>";
        StringBuilder sb = new StringBuilder();
        sb.append("{\"Messages\":[{");
        sb.append("\"From\":{\"Email\":\"").append(escaparJson(remitente)).append("\",\"Name\":\"").append(escaparJson(nombreMostrar)).append("\"},");
        sb.append("\"To\":[{\"Email\":\"").append(escaparJson(destinatario)).append("\"}],");
        sb.append("\"Subject\":\"").append(escaparJson(asunto)).append("\",");
        sb.append("\"TextPart\":\"").append(escaparJson(contenido)).append("\",");
        sb.append("\"HTMLPart\":\"").append(escaparJson(htmlContenido)).append("\"");

        if (adjunto != null && adjunto.exists()) {
            byte[] bytes = Files.readAllBytes(adjunto.toPath());
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String contentType = detectarMimeType(adjunto);

            sb.append(",\"Attachments\":[{");
            sb.append("\"ContentType\":\"").append(escaparJson(contentType)).append("\",");
            sb.append("\"Filename\":\"").append(escaparJson(adjunto.getName())).append("\",");
            sb.append("\"Base64Content\":\"").append(base64).append("\"");
            sb.append("}]");
        }

        sb.append("}]}");
        return sb.toString();
    }

    private static String detectarMimeType(File archivo) {
        String nombre = archivo.getName().toLowerCase();
        if (nombre.endsWith(".xlsx")) {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        } else if (nombre.endsWith(".csv")) {
            return "text/csv";
        } else if (nombre.endsWith(".pdf")) {
            return "application/pdf";
        } else if (nombre.endsWith(".txt")) {
            return "text/plain";
        } else if (nombre.endsWith(".png")) {
            return "image/png";
        } else if (nombre.endsWith(".jpg") || nombre.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        try {
            String probed = Files.probeContentType(archivo.toPath());
            if (probed != null && !probed.isEmpty()) {
                return probed;
            }
        } catch (Exception ignored) {
        }
        return "application/octet-stream";
    }

    private static String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static String escaparJson(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
