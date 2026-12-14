package es.uclm.esi.iso2.radiodiagnostico.configuracion;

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

/** Implementación de {@link ClienteConfiguracion} sobre la API REST del servidor (D-009, D-026). */
public class ClienteConfiguracionHttp implements ClienteConfiguracion {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);
    static final String RUTA_PARAMETROS = "/parametros";
    static final String RUTA_HORARIO = "/parametros/horario";
    static final String RUTA_TIPOS_PRUEBA = "/parametros/tipos-prueba";

    private final String urlServidor;
    private final HttpClient http;

    /** Las horas van como "08:00"; se ignoran los campos que el cliente no usa. */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteConfiguracionHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteConfiguracionHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code PUT /parametros/tipos-prueba/{nombre}}, con el nombre codificado (puede tener espacios y tildes). */
    static String rutaTipoPrueba(String nombre) {
        return RUTA_TIPOS_PRUEBA + "/" + URLEncoder.encode(nombre, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * El servidor responde con el resultado con 200, 400, 404 y 500. Una URL mal formada (por ejemplo sin
     * {@code http://}) lanza {@link IllegalArgumentException}: también es no poder contactar con el servidor.
     */
    @Override
    public ResultadoParametros consultar() {
        return enviar("GET", RUTA_PARAMETROS, null, ResultadoParametros.class);
    }

    @Override
    public ResultadoConfiguracion cambiarHorario(DatosHorario datos) {
        return enviar("PUT", RUTA_HORARIO, datos, ResultadoConfiguracion.class);
    }

    @Override
    public ResultadoConfiguracion restablecerHorario() {
        return enviar("DELETE", RUTA_HORARIO, null, ResultadoConfiguracion.class);
    }

    @Override
    public ResultadoConfiguracion darDeAltaTipoPrueba(DatosTipoPrueba datos) {
        return enviar("POST", RUTA_TIPOS_PRUEBA, new CuerpoAlta(datos.nombre(), datos.admiteSeguimiento()),
                ResultadoConfiguracion.class);
    }

    @Override
    public ResultadoConfiguracion modificarTipoPrueba(DatosTipoPrueba datos) {
        return enviar("PUT", rutaTipoPrueba(datos.nombre()),
                new CuerpoCambio(datos.disponible(), datos.admiteSeguimiento()), ResultadoConfiguracion.class);
    }

    private <T> T enviar(String metodo, String ruta, Object cuerpo, Class<T> tipo) {
        try {
            HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta)).timeout(TIEMPO_MAXIMO);
            if (cuerpo == null) {
                peticion.method(metodo, HttpRequest.BodyPublishers.noBody());
            } else {
                peticion.header("Content-Type", "application/json")
                        .method(metodo, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo)));
            }
            return leer(enviar(peticion.build()).body(), tipo);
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

    /** Cuerpo del alta: el servidor da de alta el tipo como disponible. */
    private record CuerpoAlta(String nombre, Boolean admiteSeguimiento) {
    }

    /** Cuerpo del cambio: el nombre va en la URL. */
    private record CuerpoCambio(Boolean disponible, Boolean admiteSeguimiento) {
    }
}
