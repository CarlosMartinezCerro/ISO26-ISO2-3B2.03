package es.uclm.esi.iso2.radiodiagnostico.cita;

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

public class ClienteCambioCitasHttp implements ClienteCambioCitas {

    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);
    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public ClienteCambioCitasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteCambioCitasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoCambioCita solicitarCambio(String idCita, DatosCambioCita datos) {
        try {
            String idCodificado = URLEncoder.encode(idCita, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            URI uri = URI.create(urlServidor + "/citas/" + idCodificado + "/cambios");
            HttpRequest peticion = HttpRequest.newBuilder(uri)
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, 
                    peticion, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() != 201 && respuesta.statusCode() != 400) {
                throw new ErrorComunicacionException(
                        "El servidor respondió con el código " + respuesta.statusCode(), null);
            }
            if (respuesta.body() == null || respuesta.body().isBlank()) {
                throw new ErrorComunicacionException(
                        "El servidor no ha devuelto ninguna respuesta.", null);
            }
            return json.readValue(respuesta.body(), ResultadoCambioCita.class);
        } catch (IOException e) {
            throw new ErrorComunicacionException(
                    "No se pudo contactar con el servidor para solicitar el cambio.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException(
                    "Se interrumpió la solicitud de cambio.", e);
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException(
                    "La dirección del servidor no es válida: " + urlServidor, e);
        }
    }
}
