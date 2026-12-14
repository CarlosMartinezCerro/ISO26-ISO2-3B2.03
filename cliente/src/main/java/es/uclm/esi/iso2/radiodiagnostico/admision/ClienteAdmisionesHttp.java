package es.uclm.esi.iso2.radiodiagnostico.admision;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;

/** Implementación de {@link ClienteAdmisiones} sobre la API REST del servidor (D-009, D-030). */
public class ClienteAdmisionesHttp implements ClienteAdmisiones {

    static final String RUTA = "/admisiones";
    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteAdmisionesHttp(String urlServidor) {
        this(urlServidor, HttpClient.newBuilder().connectTimeout(TIEMPO_CONEXION).build());
    }

    public ClienteAdmisionesHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /admisiones?fecha=aaaa-mm-dd}. */
    static String rutaConsulta(LocalDate fecha) {
        return RUTA + "?fecha=" + URLEncoder.encode(fecha.toString(), StandardCharsets.UTF_8);
    }

    @Override
    public ResultadoAdmision registrarAdmision(String idCita, String dniPaciente) {
        if (idCita == null || dniPaciente == null) {
            // Sin cita o sin paciente no hay petición que hacer: es un error de quien llama (como en el CdU31).
            throw new IllegalArgumentException("Faltan el código de la cita o el DNI del paciente.");
        }
        String cuerpo;
        try {
            cuerpo = json.writeValueAsString(json.createObjectNode()
                    .put("idCita", idCita)
                    .put("dniPaciente", dniPaciente));
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo preparar la petición", e);
        }
        return enviar(peticion(RUTA)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build());
    }

    @Override
    public ResultadoAdmision consultarAdmisiones(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Falta la fecha de las admisiones.");
        }
        return enviar(peticion(rutaConsulta(fecha)).GET().build());
    }

    private HttpRequest.Builder peticion(String ruta) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta)).timeout(TIEMPO_MAXIMO);
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        }
    }

    /** El servidor responde con un ResultadoAdmision con cualquier código (200, 400, 404, 409, 500, 503). */
    private ResultadoAdmision enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoAdmision resultado = json.readValue(respuesta.body(), ResultadoAdmision.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor no ha devuelto ningún resultado", null);
            }
            return resultado;
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
