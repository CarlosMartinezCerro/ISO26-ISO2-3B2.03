package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Implementación de {@link ClienteNotificacionInforme} sobre la API REST del servidor (D-009). CdU7. */
public class ClienteNotificacionInformeHttp implements ClienteNotificacionInforme {

    static final String RESPUESTA_NO_VALIDA = "El servidor no ha enviado una respuesta válida";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteNotificacionInformeHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteNotificacionInformeHttp(String urlServidor, HttpClient http) {
        Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria");
        this.urlServidor = urlServidor.replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoNotificacion notificarInforme(long idInforme, String canal) {
        // PF-4: Map.of no admite null; un canal sin elegir se envía como null y lo rechaza el servidor.
        Map<String, String> cuerpo = new LinkedHashMap<>();
        cuerpo.put("canal", canal);
        try {
            HttpRequest peticion = HttpRequest.newBuilder(
                            URI.create(urlServidor + "/informes/" + idInforme + "/notificaciones"))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo)))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoNotificacion tanto si avisa (201) como si rechaza (400).
            ResultadoNotificacion resultado = json.readValue(respuesta.body(), ResultadoNotificacion.class);
            // PF-2: "null", {} o un resultado sin mensaje no son una respuesta del servidor.
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("La dirección del servidor no es válida: " + urlServidor, e);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
