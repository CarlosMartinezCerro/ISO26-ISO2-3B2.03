package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/** CdU9 · Responder encuesta: cliente REST (D-009) de {@code POST /citas/{idCita}/encuesta}. */
public class ClienteEncuestasHttp implements ClienteEncuestas {

    static final String RESPUESTA_NO_VALIDA = "El servidor no ha enviado una respuesta válida";
    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteEncuestasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteEncuestasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** Ruta con el código de la cita codificado, por si lleva espacios u otros caracteres. */
    static String ruta(String idCita) {
        return "/citas/" + URLEncoder.encode(idCita, StandardCharsets.UTF_8).replace("+", "%20") + "/encuesta";
    }

    @Override
    public ResultadoEncuesta responder(DatosEncuesta datos) {
        if (datos == null || datos.idCita() == null) {
            throw new IllegalArgumentException("Faltan los datos de la encuesta (código de la cita).");
        }
        try {
            ObjectNode cuerpo = json.createObjectNode()
                    .put("dniPaciente", datos.dniPaciente())
                    .put("atencion", datos.atencion())
                    .put("puntualidad", datos.puntualidad())
                    .put("instalaciones", datos.instalaciones())
                    .put("informacion", datos.informacion())
                    .put("comentario", datos.comentario());
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta(datos.idCita())))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo)))
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoEncuesta tanto si la guarda (201) como si la rechaza (400).
            ResultadoEncuesta resultado = json.readValue(respuesta.body(), ResultadoEncuesta.class);
            // PF-5: "null", {} o un resultado sin mensaje no son una respuesta del servidor.
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
