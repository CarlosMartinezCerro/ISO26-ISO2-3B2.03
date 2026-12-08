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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Implementación de {@link ClienteHuecosAgenda} sobre la API REST del servidor (D-009, D-026). */
public class ClienteHuecosAgendaHttp implements ClienteHuecosAgenda {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteHuecosAgendaHttp(String urlServidor) {
        this(urlServidor, HttpClient.newBuilder().connectTimeout(TIEMPO_CONEXION).build());
    }

    public ClienteHuecosAgendaHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /medicos/{dniMedico}/agenda/{aaaa-mm-dd}/huecos}. */
    static String ruta(String dniMedico, LocalDate fecha) {
        return "/medicos/" + codificar(dniMedico) + "/agenda/" + codificar(fecha.toString()) + "/huecos";
    }

    /** {@code /medicos/{dniMedico}/agenda/{aaaa-mm-dd}/huecos/{HH:mm}/bloqueo}. */
    static String rutaBloqueo(String dniMedico, LocalDate fecha, LocalTime hora) {
        return ruta(dniMedico, fecha) + "/" + codificar(hora.format(HORA)) + "/bloqueo";
    }

    @Override
    public ResultadoHuecosAgenda consultarHuecos(String dniMedico, LocalDate fecha) {
        validar(dniMedico, fecha);
        return enviar(peticion(ruta(dniMedico, fecha)).GET().build());
    }

    @Override
    public ResultadoHuecosAgenda bloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora, String motivo) {
        validar(dniMedico, fecha);
        validarHora(hora);
        String cuerpo;
        try {
            cuerpo = json.writeValueAsString(json.createObjectNode().put("motivo", motivo));
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo preparar la petición", e);
        }
        return enviar(peticion(rutaBloqueo(dniMedico, fecha, hora))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build());
    }

    @Override
    public ResultadoHuecosAgenda desbloquearHueco(String dniMedico, LocalDate fecha, LocalTime hora) {
        validar(dniMedico, fecha);
        validarHora(hora);
        return enviar(peticion(rutaBloqueo(dniMedico, fecha, hora)).DELETE().build());
    }

    /** Sin médico, día u hora no hay petición que hacer: es un error de quien llama (como en el CdU28). */
    private static void validar(String dniMedico, LocalDate fecha) {
        if (dniMedico == null || fecha == null) {
            throw new IllegalArgumentException("Faltan el DNI del médico o la fecha de la agenda.");
        }
    }

    private static void validarHora(LocalTime hora) {
        if (hora == null) {
            throw new IllegalArgumentException("Falta la hora del hueco.");
        }
    }

    private HttpRequest.Builder peticion(String ruta) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta)).timeout(TIEMPO_MAXIMO);
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        }
    }

    /** El servidor responde con un ResultadoHuecosAgenda con cualquier código (200, 400, 403, 404, 409, 500). */
    private ResultadoHuecosAgenda enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoHuecosAgenda resultado = json.readValue(respuesta.body(), ResultadoHuecosAgenda.class);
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
