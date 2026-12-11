package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

public class ClienteGestionSolicitudesHttp implements ClienteGestionSolicitudes {
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);
    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();

    public ClienteGestionSolicitudesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteGestionSolicitudesHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor)
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http);
    }

    @Override
    public ResultadoGestionSolicitudes cancelarSolicitud(String dniMedico, String idSolicitud) {
        return publicar("/medicos/" + segmento(dniMedico) + "/solicitudes/"
                + segmento(idSolicitud) + "/cancelacion");
    }

    @Override
    public ResultadoGestionSolicitudes cancelarRepeticionSeguimiento(
            String dniMedico, String idSeguimiento, String idRepeticion) {
        return publicar("/medicos/" + segmento(dniMedico) + "/seguimientos/"
                + segmento(idSeguimiento) + "/repeticiones/" + segmento(idRepeticion)
                + "/cancelacion");
    }

    private ResultadoGestionSolicitudes publicar(String ruta) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(urlServidor + ruta))
                    .timeout(TIEMPO_MAXIMO)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("Los datos de cancelación no son válidos.", e);
        }
        HttpResponse<String> response;
        try {
            response = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la comunicación con el servidor.", e);
        }
        try {
            ResultadoGestionSolicitudes resultado = json.readValue(
                    response.body(), ResultadoGestionSolicitudes.class);
            if (resultado == null) {
                throw new ErrorComunicacionException(
                        "El servidor devolvió una respuesta no válida.", null);
            }
            if (response.statusCode() == 200 && resultado.correcto()) {
                return resultado;
            }
            throw new ErrorComunicacionException(mensajeError(response.statusCode(), resultado), null);
        } catch (IOException e) {
            throw new ErrorComunicacionException("El servidor devolvió una respuesta no válida.", e);
        }
    }

    private static String segmento(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ErrorComunicacionException("Los datos de cancelación son obligatorios.", null);
        }
        return java.net.URLEncoder.encode(valor.trim(), java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    private static String mensajeError(int status, ResultadoGestionSolicitudes resultado) {
        if (status >= 500) {
            return "No se pudo completar la cancelación. Inténtelo de nuevo más tarde.";
        }
        if (resultado.mensaje() != null && !resultado.mensaje().isBlank()) {
            return resultado.mensaje();
        }
        return "El servidor rechazó la cancelación (HTTP " + status + ").";
    }
}
