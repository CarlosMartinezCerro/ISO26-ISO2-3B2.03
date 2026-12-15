package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;

/** Implementación de {@link ClienteInformesOperativos} sobre la API REST del servidor (D-009, D-029). */
public class ClienteInformesOperativosHttp implements ClienteInformesOperativos {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(30);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteInformesOperativosHttp(String urlServidor) {
        this(urlServidor, HttpClient.newBuilder().connectTimeout(TIEMPO_CONEXION).build());
    }

    public ClienteInformesOperativosHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /informes-operativos?desde=aaaa-mm-dd&hasta=aaaa-mm-dd}: las fechas ISO no necesitan codificarse. */
    static String ruta(LocalDate desde, LocalDate hasta) {
        return "/informes-operativos?desde=" + desde + "&hasta=" + hasta;
    }

    @Override
    public ResultadoInformeOperativo generar(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Faltan las fechas del informe.");
        }
        HttpRequest peticion;
        try {
            peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta(desde, hasta)))
                    .timeout(TIEMPO_MAXIMO).GET().build();
        } catch (IllegalArgumentException e) {
            // URL del servidor sin esquema o mal escrita: no se llega a enviar nada.
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        }
        try {
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoInformeOperativo resultado = json.readValue(respuesta.body(), ResultadoInformeOperativo.class);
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
