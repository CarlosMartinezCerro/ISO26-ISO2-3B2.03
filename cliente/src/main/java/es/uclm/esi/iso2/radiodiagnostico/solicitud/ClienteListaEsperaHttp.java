package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

public class ClienteListaEsperaHttp implements ClienteListaEspera {

    static final String RUTA_RESUMENES = "/solicitudes/resumenes";
    static final String RUTA_PRIORIDAD = "/solicitudes/prioridad";
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteListaEsperaHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteListaEsperaHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public List<ResumenSolicitud> cargarSolicitudPendientes() {
        HttpRequest peticion = peticionA(RUTA_RESUMENES).GET().build();
        ResumenSolicitud[] solicitudes = enviar(peticion, ResumenSolicitud[].class, 200);
        return List.of(solicitudes);
    }

    @Override
    public ResultadoSetPrioridad setPrioridad(TipoSolicitud tipo, String idSolicitud,
                                               PrioridadSolicitud nuevaPrioridad) {
        DatosSetPrioridad datos = new DatosSetPrioridad(idSolicitud, tipo, nuevaPrioridad);
        HttpRequest peticion;
        try {
            peticion = peticionA(RUTA_PRIORIDAD)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)))
                    .build();
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudieron preparar los datos de prioridad.", e);
        }
        return enviar(peticion, ResultadoSetPrioridad.class, 200, 400, 500);
    }

    private <T> T enviar(HttpRequest peticion, Class<T> tipo, int... codigosAceptados) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            boolean codigoAceptado = false;
            for (int codigo : codigosAceptados) {
                if (respuesta.statusCode() == codigo) {
                    codigoAceptado = true;
                    break;
                }
            }
            if (!codigoAceptado) {
                throw new ErrorComunicacionException(
                        "El servidor respondió con el código " + respuesta.statusCode() + ".", null);
            }
            if (respuesta.body() == null || respuesta.body().isBlank()) {
                throw new ErrorComunicacionException(
                        "El servidor no ha devuelto ninguna respuesta.", null);
            }
            return json.readValue(respuesta.body(), tipo);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor.", e);
        }
    }

    private HttpRequest.Builder peticionA(String ruta) {
        try {
            return HttpRequest.newBuilder(URI.create(urlServidor + ruta)).timeout(TIEMPO_MAXIMO);
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException(
                    "La dirección del servidor no es válida: " + urlServidor, e);
        }
    }
}
