package es.uclm.esi.iso2.radiodiagnostico.prueba;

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

/**
 * Implementación de {@link ClienteSeguimientos} (CdU13, POST /seguimientos) y de
 * {@link ClienteConsultaSeguimientos} (CdU11, GET /seguimientos) sobre la API REST del servidor
 * (D-009, D-011).
 */
public class ClienteSeguimientosHttp implements ClienteSeguimientos, ClienteConsultaSeguimientos {

    static final String RUTA_SEGUIMIENTOS = "/seguimientos";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final URI urlSeguimientos;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteSeguimientosHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteSeguimientosHttp(String urlServidor, HttpClient http) {
        Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria");
        this.urlSeguimientos = URI.create(urlServidor.replaceAll("/+$", "") + RUTA_SEGUIMIENTOS);
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoSolicitudSeguimiento solicitar(DatosSolicitudSeguimiento datos) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(urlSeguimientos)
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoSolicitudSeguimiento tanto si acepta (201)
            // como si rechaza (400).
            ResultadoSolicitudSeguimiento resultado =
                    json.readValue(respuesta.body(), ResultadoSolicitudSeguimiento.class);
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
    public ResultadoConsultaSeguimientos consultarSeguimientos(String dniPaciente) {
        String dni = dniPaciente == null ? "" : dniPaciente;
        try {
            // PF-2: la petición se crea dentro del try para que una URL no válida
            // (IllegalArgumentException) también sea un error de comunicación.
            URI uri = URI.create(urlSeguimientos + "?dniPaciente="
                    + URLEncoder.encode(dni, StandardCharsets.UTF_8));
            HttpRequest peticion = HttpRequest.newBuilder(uri)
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
            // Solo la consulta ignora campos que no conoce; solicitar (CdU13) sigue siendo estricto.
            ResultadoConsultaSeguimientos resultado = json.readerFor(ResultadoConsultaSeguimientos.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(respuesta.body());
            if (resultado == null) {
                // PF-1: un cuerpo "null" no es una respuesta válida (igual que en solicitar).
                throw new ErrorComunicacionException("El servidor ha enviado una respuesta vacía", null);
            }
            return resultado;
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException(
                    "No se han podido consultar las pruebas de seguimiento.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException(
                    "Se interrumpió la consulta de pruebas de seguimiento.", e);
        }
    }
}
