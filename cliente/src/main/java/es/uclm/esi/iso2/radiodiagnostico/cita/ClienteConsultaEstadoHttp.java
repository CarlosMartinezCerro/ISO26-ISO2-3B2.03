package es.uclm.esi.iso2.radiodiagnostico.cita;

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
import java.time.LocalDate;
import java.util.Objects;

/** Implementación de {@link ClienteConsultaEstado} sobre la API REST del servidor (D-009). */
public class ClienteConsultaEstadoHttp implements ClienteConsultaEstado {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;

    /** Ignora los campos que el cliente no usa (por ejemplo el historial de reprogramaciones de la cita). */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteConsultaEstadoHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteConsultaEstadoHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code GET /medicos/{dniMedico}/solicitudes}, con {@code ?estado=...} si se filtra. */
    static String rutaSolicitudes(String dniMedico, String estado) {
        String ruta = "/medicos/" + codificar(dniMedico) + "/solicitudes";
        return estado == null ? ruta : ruta + "?estado=" + codificar(estado);
    }

    /** {@code GET /agenda?desde=aaaa-mm-dd&hasta=aaaa-mm-dd}. Se codifica el "+" de los años de más de 4 cifras. */
    static String rutaAgenda(LocalDate desde, LocalDate hasta) {
        return "/agenda?desde=" + codificar(String.valueOf(desde)) + "&hasta=" + codificar(String.valueOf(hasta));
    }

    /**
     * El servidor responde con un {@link ResultadoConsultaSolicitudes} con 200, 400 y 500. Una URL
     * mal formada (por ejemplo sin {@code http://}) lanza {@link IllegalArgumentException}: también
     * es no poder contactar con el servidor, como en el CdU26.
     */
    @Override
    public ResultadoConsultaSolicitudes consultarSolicitudes(String dniMedico, String estado) {
        return consultar(rutaSolicitudes(dniMedico, estado), ResultadoConsultaSolicitudes.class);
    }

    @Override
    public ResultadoConsultaAgenda consultarAgenda(LocalDate desde, LocalDate hasta) {
        return consultar(rutaAgenda(desde, hasta), ResultadoConsultaAgenda.class);
    }

    private <T> T consultar(String ruta, Class<T> tipo) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta))
                    .timeout(TIEMPO_MAXIMO)
                    .GET()
                    .build();
            return leer(enviar(peticion).body(), tipo);
        } catch (IOException | IllegalArgumentException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        }
    }

    /** Un cuerpo {@code null} no es una respuesta: el contrato pide una respuesta o el error (como el PX-3 del CdU26). */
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
}
