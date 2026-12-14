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

/** Implementación de {@link ClienteAgendaMedico} sobre la API REST del servidor (D-009, D-021). */
public class ClienteAgendaMedicoHttp implements ClienteAgendaMedico {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    /** Ignora los campos de la cita que el cliente no usa (motivo de cambio, reprogramaciones...). */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteAgendaMedicoHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteAgendaMedicoHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /medicos/{dniMedico}/agenda/{aaaa-mm-dd}}. */
    static String ruta(String dniMedico, LocalDate fecha) {
        return "/medicos/" + codificar(dniMedico) + "/agenda/" + codificar(fecha.toString());
    }

    @Override
    public ResultadoAgendaMedico consultarAgenda(String dniMedico, LocalDate fecha) {
        validar(dniMedico, fecha);
        return enviar(peticion(dniMedico, fecha).GET().build());
    }

    @Override
    public ResultadoAgendaMedico definirAgenda(DatosAgendaMedico datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos de la agenda.");
        }
        validar(datos.dniMedico(), datos.fecha());
        String cuerpo;
        try {
            cuerpo = json.writeValueAsString(json.createObjectNode()
                    .put("horaInicio", datos.horaInicio())
                    .put("horaFin", datos.horaFin())
                    .put("sala", datos.sala()));
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo preparar la petición", e);
        }
        return enviar(peticion(datos.dniMedico(), datos.fecha())
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build());
    }

    @Override
    public ResultadoAgendaMedico cerrarAgenda(String dniMedico, LocalDate fecha) {
        validar(dniMedico, fecha);
        return enviar(peticion(dniMedico, fecha).DELETE().build());
    }

    /** Sin médico o sin día no hay petición que hacer: es un error de quien llama (como el PF-2 del CdU27). */
    private static void validar(String dniMedico, LocalDate fecha) {
        if (dniMedico == null || fecha == null) {
            throw new IllegalArgumentException("Faltan el DNI del médico o la fecha de la agenda.");
        }
    }

    private HttpRequest.Builder peticion(String dniMedico, LocalDate fecha) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta(dniMedico, fecha))).timeout(TIEMPO_MAXIMO);
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        }
    }

    /** El servidor responde con un ResultadoAgendaMedico con cualquier código (200, 400, 403, 404, 409, 500). */
    private ResultadoAgendaMedico enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoAgendaMedico resultado = json.readValue(respuesta.body(), ResultadoAgendaMedico.class);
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

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
