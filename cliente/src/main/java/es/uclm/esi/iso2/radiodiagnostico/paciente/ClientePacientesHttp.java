package es.uclm.esi.iso2.radiodiagnostico.paciente;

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

/** Implementación de {@link ClientePacientes} sobre la API REST del servidor (D-009). */
public class ClientePacientesHttp implements ClientePacientes {

    static final String RUTA_PACIENTES = "/pacientes";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final URI urlPacientes;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClientePacientesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClientePacientesHttp(String urlServidor, HttpClient http) {
        Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria");
        this.urlPacientes = URI.create(urlServidor.replaceAll("/+$", "") + RUTA_PACIENTES);
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoAlta darDeAlta(DatosAltaPaciente datos) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(urlPacientes)
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoAlta tanto si acepta (201) como si rechaza (400).
            ResultadoAlta resultado = json.readValue(respuesta.body(), ResultadoAlta.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor ha enviado una respuesta vacía", null);
            }
            return resultado;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }

    @Override
    public ResultadoBaja darDeBaja(String dni) {
        if (dni == null) {
            throw new IllegalArgumentException("Falta el DNI del paciente.");
        }
        try {
            URI uriPaciente = URI.create(urlPacientes + "/"
                    + URLEncoder.encode(dni, StandardCharsets.UTF_8).replace("+", "%20"));
            HttpRequest peticion = HttpRequest.newBuilder(uriPaciente)
                    .timeout(TIEMPO_MAXIMO)
                    .DELETE()
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoBaja resultado = json.readValue(respuesta.body(), ResultadoBaja.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor ha enviado una respuesta vacía", null);
            }
            return resultado;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
