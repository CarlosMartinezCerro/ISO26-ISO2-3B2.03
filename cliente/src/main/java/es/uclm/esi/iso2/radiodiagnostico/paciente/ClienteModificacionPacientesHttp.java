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

/** CdU23 · Modificar paciente: cliente REST (D-009) de {@code GET} y {@code PUT /pacientes/{dni}}. */
public class ClienteModificacionPacientesHttp implements ClienteModificacionPacientes {

    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public ClienteModificacionPacientesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteModificacionPacientesHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    static String ruta(String dni) {
        return "/pacientes/" + URLEncoder.encode(dni, StandardCharsets.UTF_8).replace("+", "%20");
    }

    @Override
    public ResultadoPaciente consultar(String dni) {
        // Sin DNI no hay petición que hacer: es un error de quien llama, no de comunicación.
        if (dni == null) {
            throw new IllegalArgumentException("Falta el DNI del paciente.");
        }
        return enviar(dni, HttpRequest.newBuilder().GET());
    }

    @Override
    public ResultadoPaciente modificar(String dni, DatosModificacionPaciente datos) {
        if (dni == null || datos == null) {
            throw new IllegalArgumentException("Faltan el DNI o los datos del paciente.");
        }
        try {
            return enviar(dni, HttpRequest.newBuilder()
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos))));
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudieron preparar los datos del paciente", e);
        }
    }

    private ResultadoPaciente enviar(String dni, HttpRequest.Builder peticion) {
        try {
            HttpRequest completa = peticion.uri(URI.create(urlServidor + ruta(dni)))
                    .timeout(TIEMPO_MAXIMO)
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, completa, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoPaciente en 200, 400 y 404.
            ResultadoPaciente resultado = json.readValue(respuesta.body(), ResultadoPaciente.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor no ha devuelto ningún resultado", null);
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
