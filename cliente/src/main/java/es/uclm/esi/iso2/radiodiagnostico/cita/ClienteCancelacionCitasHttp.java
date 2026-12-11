package es.uclm.esi.iso2.radiodiagnostico.cita;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/** Implementación de {@link ClienteCancelacionCitas} sobre la API REST del servidor (D-009). */
public class ClienteCancelacionCitasHttp implements ClienteCancelacionCitas {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteCancelacionCitasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteCancelacionCitasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code POST /citas/{idCita}/cancelacion} con el motivo en el cuerpo. */
    static String ruta(String idCita) {
        return "/citas/" + URLEncoder.encode(idCita, StandardCharsets.UTF_8).replace("+", "%20")
                + "/cancelacion";
    }

    @Override
    public ResultadoCancelacion cancelarCita(DatosCancelacionCita datos) {
        // PF-2: sin datos o sin código no hay petición que hacer; es un error de quien llama,
        // no de comunicación con el servidor.
        if (datos == null || datos.idCita() == null) {
            throw new IllegalArgumentException("Faltan los datos de la cancelación (código de la cita).");
        }
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta(datos.idCita())))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            json.writeValueAsString(json.createObjectNode().put("motivo", datos.motivo()))))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoCancelacion tanto si cancela (200) como si rechaza (400).
            ResultadoCancelacion resultado = json.readValue(respuesta.body(), ResultadoCancelacion.class);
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
