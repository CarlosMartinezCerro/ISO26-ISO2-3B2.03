package es.uclm.esi.iso2.radiodiagnostico.notificacion;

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

/** Implementación de {@link ClienteNotificaciones} sobre la API REST del servidor (D-009). CdU5. */
public class ClienteNotificacionesHttp implements ClienteNotificaciones {

    static final String RUTA_NOTIFICACIONES = "/notificaciones";
    static final String RESPUESTA_NO_VALIDA = "El servidor no ha enviado una respuesta válida";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteNotificacionesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteNotificacionesHttp(String urlServidor, HttpClient http) {
        Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria");
        this.urlServidor = urlServidor.replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoNotificacion notificar(DatosNotificacion datos) {
        HttpRequest peticion;
        try {
            peticion = peticionA(RUTA_NOTIFICACIONES)
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)))
                    .build();
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudieron preparar los datos de la notificación", e);
        }
        // El servidor responde con un ResultadoNotificacion tanto si envía (201) como si rechaza (400).
        return enviar(peticion, ResultadoNotificacion.class);
    }

    @Override
    public RespuestaListadoNotificaciones historialPaciente(String dniPaciente) {
        HttpRequest peticion = peticionA("/pacientes/" + segmento(dniPaciente) + RUTA_NOTIFICACIONES)
                .timeout(TIEMPO_MAXIMO)
                .GET()
                .build();
        RespuestaListadoNotificaciones respuesta = enviar(peticion, RespuestaListadoNotificaciones.class);
        // PF-5: una respuesta correcta sin la lista está incompleta.
        if (respuesta.correcto() && respuesta.notificaciones() == null) {
            throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
        }
        return respuesta;
    }

    /** PF-6: una dirección del servidor que no es una URL válida es un fallo de comunicación. */
    private HttpRequest.Builder peticionA(String ruta) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta));
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("La dirección del servidor no es válida: " + urlServidor, e);
        }
    }

    private <T> T enviar(HttpRequest peticion, Class<T> tipo) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            T valor = json.readValue(respuesta.body(), tipo);
            // PF-5: el cuerpo "null" no es una respuesta.
            if (valor == null) {
                throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
            }
            return valor;
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }

    /** Codifica el DNI para ponerlo en la URL (espacios, caracteres raros...). */
    static String segmento(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
