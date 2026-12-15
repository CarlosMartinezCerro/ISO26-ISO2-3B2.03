package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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

/** Implementación de {@link ClienteIncidencias} sobre la API REST del servidor (D-009, D-023). */
public class ClienteIncidenciasHttp implements ClienteIncidencias {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteIncidenciasHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteIncidenciasHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /pacientes/{dniPaciente}/incidencias}. */
    static String ruta(String dniPaciente) {
        return "/pacientes/" + URLEncoder.encode(dniPaciente, StandardCharsets.UTF_8).replace("+", "%20")
                + "/incidencias";
    }

    @Override
    public ResultadoIncidencias comunicarIncidencia(DatosIncidencia datos) {
        // Sin datos o sin DNI no hay petición que hacer: es un error de quien llama (como el PF-2 del CdU27).
        if (datos == null || datos.dniPaciente() == null) {
            throw new IllegalArgumentException("Faltan los datos de la incidencia o el DNI del paciente.");
        }
        String cuerpo;
        try {
            ObjectNode nodo = json.createObjectNode()
                    .put("tipo", datos.tipo())
                    .put("descripcion", datos.descripcion());
            if (datos.idCita() != null && !datos.idCita().isBlank()) {
                nodo.put("idCita", datos.idCita());
            }
            cuerpo = json.writeValueAsString(nodo);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo preparar la petición", e);
        }
        return enviar(peticion(datos.dniPaciente())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build());
    }

    @Override
    public ResultadoIncidencias consultarIncidencias(String dniPaciente) {
        if (dniPaciente == null) {
            throw new IllegalArgumentException("Falta el DNI del paciente.");
        }
        return enviar(peticion(dniPaciente).GET().build());
    }

    private HttpRequest.Builder peticion(String dniPaciente) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta(dniPaciente))).timeout(TIEMPO_MAXIMO);
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        }
    }

    /** El servidor responde con un ResultadoIncidencias con cualquier código (200, 400, 404, 500). */
    private ResultadoIncidencias enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoIncidencias resultado = json.readValue(respuesta.body(), ResultadoIncidencias.class);
            if (resultado == null) {
                throw new ErrorComunicacionException("El servidor no ha devuelto ningún resultado", null);
            }
            return resultado;
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
