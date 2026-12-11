package es.uclm.esi.iso2.radiodiagnostico.cita;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Implementación de {@link ClienteReprogramacionCitas} sobre la API REST del servidor (D-009). */
public class ClienteReprogramacionCitasHttp implements ClienteReprogramacionCitas {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;

    /** Ignora los campos que el cliente no usa (por ejemplo el contador de reprogramaciones). */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteReprogramacionCitasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteReprogramacionCitasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code GET /citas/busqueda?texto=...} */
    static String rutaBusqueda(String texto) {
        return "/citas/busqueda?texto=" + codificar(texto);
    }

    /** {@code POST /citas/{idCita}/reprogramacion} con la nueva fecha y el motivo en el cuerpo. */
    static String rutaReprogramacion(String idCita) {
        return "/citas/" + codificar(idCita) + "/reprogramacion";
    }

    /**
     * Una URL mal formada (por ejemplo sin {@code http://}) hace que la petición lance
     * {@link IllegalArgumentException}: también es no poder contactar con el servidor (PX-4).
     */
    @Override
    public List<CitaPaciente> buscarCitas(String idCitaODni) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + rutaBusqueda(idCitaODni)))
                    .timeout(TIEMPO_MAXIMO)
                    .GET()
                    .build();
            HttpResponse<String> respuesta = enviar(peticion);
            if (respuesta.statusCode() != 200) {
                throw new ErrorComunicacionException(
                        "El servidor respondió con el código " + respuesta.statusCode(), null);
            }
            return List.of(leer(respuesta.body(), CitaPaciente[].class));
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        }
    }

    @Override
    public ResultadoReprogramacion reprogramarCita(DatosReprogramacionCita datos) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(
                            URI.create(urlServidor + rutaReprogramacion(datos.idCita())))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(
                            new CuerpoReprogramacion(datos.nuevaFechaHora(), datos.motivo(), datos.canal()))))
                    .build();
            HttpResponse<String> respuestaHttp = enviar(peticion);
            ResultadoReprogramacion resultado = leer(respuestaHttp.body(), ResultadoReprogramacion.class);
            if (resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                throw new ErrorComunicacionException("El servidor ha devuelto una respuesta incompleta", null);
            }
            boolean respuestaCoherente = (respuestaHttp.statusCode() == 200 && resultado.correcto())
                    || (respuestaHttp.statusCode() == 400 && !resultado.correcto());
            if (!respuestaCoherente) {
                throw new ErrorComunicacionException("El servidor ha devuelto una respuesta incoherente", null);
            }
            return resultado;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        }
    }

    /** Un cuerpo {@code null} no es una respuesta: el contrato pide una respuesta o el error (PX-3). */
    private <T> T leer(String cuerpo, Class<T> tipo) throws IOException {
        T valor = json.readValue(cuerpo, tipo);
        if (valor == null) {
            throw new ErrorComunicacionException("El servidor no ha devuelto ninguna respuesta", null);
        }
        return valor;
    }

    private HttpResponse<String> enviar(HttpRequest peticion) throws IOException {
        try {
            return es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Lo que va en el cuerpo: el id de la cita va en la URL. */
    private record CuerpoReprogramacion(
            LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {
    }
}
