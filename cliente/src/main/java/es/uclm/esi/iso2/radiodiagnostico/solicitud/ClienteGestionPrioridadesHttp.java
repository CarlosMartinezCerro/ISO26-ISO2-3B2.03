package es.uclm.esi.iso2.radiodiagnostico.solicitud;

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

/** Implementación de {@link ClienteGestionPrioridades} sobre la API REST del servidor (D-009). */
public class ClienteGestionPrioridadesHttp implements ClienteGestionPrioridades {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;

    /** Ignora los campos que el cliente no usa. */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteGestionPrioridadesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteGestionPrioridadesHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code GET /solicitudes/prioridades}, con {@code ?prioridad=...} si se filtra. */
    static String rutaConsulta(String prioridad) {
        String ruta = "/solicitudes/prioridades";
        return prioridad == null ? ruta : ruta + "?prioridad=" + codificar(prioridad);
    }

    /** {@code PUT /solicitudes/{idSolicitud}/prioridad} con la prioridad y el motivo en el cuerpo. */
    static String rutaCambio(String idSolicitud) {
        return "/solicitudes/" + codificar(idSolicitud) + "/prioridad";
    }

    /**
     * El servidor responde con un {@link ResultadoConsultaPrioridades} con 200, 400 y 500. Una URL mal
     * formada (por ejemplo sin {@code http://}) lanza {@link IllegalArgumentException}: también es no
     * poder contactar con el servidor, como en el CdU26 y el CdU14.
     */
    @Override
    public ResultadoConsultaPrioridades consultarPendientes(String prioridad) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + rutaConsulta(prioridad)))
                    .timeout(TIEMPO_MAXIMO)
                    .GET()
                    .build();
            return leer(enviar(peticion).body(), ResultadoConsultaPrioridades.class);
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        }
    }

    /** El servidor responde con un {@link ResultadoCambioPrioridad} con 200, 400, 404 y 500. */
    @Override
    public ResultadoCambioPrioridad cambiarPrioridad(DatosCambioPrioridad datos) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + rutaCambio(datos.idSolicitud())))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(
                            new CuerpoCambio(datos.prioridad(), datos.motivo()))))
                    .build();
            return leer(enviar(peticion).body(), ResultadoCambioPrioridad.class);
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        }
    }

    /** Un cuerpo {@code null} no es una respuesta: el contrato pide una respuesta o el error. */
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

    /** Lo que va en el cuerpo: el id de la solicitud va en la URL. */
    private record CuerpoCambio(String prioridad, String motivo) {
    }
}
