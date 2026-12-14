package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

public class ClienteEstadisticasHttp implements ClienteEstadisticas {

    public static final String RUTA_ESTADISTICAS = "/estadisticas";
    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);
    private static final String RESPUESTA_NO_VALIDA = "El servidor no ha enviado una respuesta válida.";

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteEstadisticasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteEstadisticasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoEstadisticas getEstadisticas() {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + RUTA_ESTADISTICAS))
                    .timeout(TIEMPO_MAXIMO)
                    .GET()
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoEstadisticas resultado = json.readValue(respuesta.body(), ResultadoEstadisticas.class);
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("La dirección del servidor no es válida.", e);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor.", e);
        }
    }
}
