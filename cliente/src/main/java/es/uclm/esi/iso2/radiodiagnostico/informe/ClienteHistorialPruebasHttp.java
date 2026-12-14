package es.uclm.esi.iso2.radiodiagnostico.informe;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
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

/**
 * Implementación de {@link ClienteHistorialPruebas} sobre la API REST del servidor (D-009):
 * {@code GET /historial?dniPaciente=...}. CdU10.
 */
public class ClienteHistorialPruebasHttp implements ClienteHistorialPruebas {

    static final String RUTA_HISTORIAL = "/historial";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlHistorial;
    private final HttpClient http;
    /** Ignora campos que el cliente no usa, por si el servidor añade alguno. */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteHistorialPruebasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteHistorialPruebasHttp(String urlServidor, HttpClient http) {
        Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria");
        this.urlHistorial = urlServidor.replaceAll("/+$", "") + RUTA_HISTORIAL;
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoHistorialPruebas consultarPruebasHistoricas(String dniPaciente) {
        String dni = dniPaciente == null ? "" : dniPaciente;
        try {
            // La petición se crea dentro del try: una URL no válida también es un error de comunicación.
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlHistorial + "?dniPaciente="
                            + URLEncoder.encode(dni, StandardCharsets.UTF_8)))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // 200: consulta hecha; 400: el servidor la rechaza con un mensaje para el usuario.
            if (respuesta.statusCode() != 200 && respuesta.statusCode() != 400) {
                throw new ErrorComunicacionException(
                        "El servidor respondió con el código " + respuesta.statusCode(), null);
            }
            ResultadoHistorialPruebas resultado =
                    json.readValue(respuesta.body(), ResultadoHistorialPruebas.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor ha enviado una respuesta vacía", null);
            }
            return resultado;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se ha podido consultar el historial de pruebas.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la consulta del historial de pruebas.", e);
        }
    }
}
