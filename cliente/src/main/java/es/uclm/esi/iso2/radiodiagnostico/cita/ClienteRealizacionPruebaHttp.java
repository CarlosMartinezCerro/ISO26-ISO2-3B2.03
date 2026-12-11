package es.uclm.esi.iso2.radiodiagnostico.cita;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/** Cliente HTTP del CdU20, separado de la presentación JavaFX. */
public class ClienteRealizacionPruebaHttp implements ClienteRealizacionPrueba {
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);
    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteRealizacionPruebaHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteRealizacionPruebaHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public CitaPaciente buscarCita(String idCita) {
        return enviar(peticion(idCita, false, null));
    }

    @Override
    public CitaPaciente registrarRealizacion(String idCita, DatosRealizacionPrueba datos) {
        return enviar(peticion(idCita, true, datos == null ? new DatosRealizacionPrueba(null) : datos));
    }

    private HttpRequest peticion(String idCita, boolean registrar, DatosRealizacionPrueba datos) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio.");
        }
        String ruta = "/citas/" + URLEncoder.encode(idCita.trim(), StandardCharsets.UTF_8).replace("+", "%20");
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(
                        urlServidor + ruta + (registrar ? "/realizacion" : "")))
                .timeout(TIEMPO_MAXIMO).header("Accept", "application/json");
        if (!registrar) {
            return builder.GET().build();
        }
        try {
            return builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos))).build();
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudieron preparar los datos de realización.", e);
        }
    }

    private CitaPaciente enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            int esperado = peticion.method().equals("GET") ? 200 : 201;
            if (respuesta.statusCode() != esperado) {
                throw new ErrorComunicacionException(mensajeError(respuesta), null);
            }
            CitaPaciente cita = json.readValue(respuesta.body(), CitaPaciente.class);
            if (cita == null) {
                throw new ErrorComunicacionException("El servidor ha enviado una respuesta vacía.", null);
            }
            return cita;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo interpretar la respuesta del servidor.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la comunicación con el servidor.", e);
        }
    }

    private String mensajeError(HttpResponse<String> respuesta) {
        try {
            var nodo = json.readTree(respuesta.body());
            if (nodo != null && nodo.hasNonNull("error")) {
                return nodo.get("error").asText();
            }
        } catch (IOException ignored) {
            // La respuesta de error puede no ser JSON; abajo se comunica el estado HTTP.
        }
        return "El servidor respondió con el código " + respuesta.statusCode() + ".";
    }
}
