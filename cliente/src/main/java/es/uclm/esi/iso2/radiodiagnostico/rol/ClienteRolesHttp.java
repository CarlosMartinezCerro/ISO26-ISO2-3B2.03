package es.uclm.esi.iso2.radiodiagnostico.rol;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/** Implementación de {@link ClienteRoles} sobre la API REST del servidor (D-009, D-024). */
public class ClienteRolesHttp implements ClienteRoles {

    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /** @param urlServidor dirección base del servidor, por ejemplo {@code http://localhost:7070} */
    public ClienteRolesHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteRolesHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** {@code /roles/{rol}/permisos}, con el rol codificado para que no pueda salirse de la ruta. */
    static String rutaPermisos(String rol) {
        return "/roles/" + URLEncoder.encode(rol, StandardCharsets.UTF_8).replace("+", "%20") + "/permisos";
    }

    @Override
    public ResultadoRoles consultar() {
        return enviar(peticion("/roles").GET().build());
    }

    @Override
    public ResultadoRoles configurar(String rol, List<String> permisos) {
        validar(rol);
        if (permisos == null) {
            throw new IllegalArgumentException("Faltan los permisos del rol.");
        }
        String cuerpo;
        try {
            ObjectNode nodo = json.createObjectNode();
            ArrayNode lista = nodo.putArray("permisos");
            permisos.forEach(lista::add);
            cuerpo = json.writeValueAsString(nodo);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo preparar la petición", e);
        }
        return enviar(peticion(rutaPermisos(rol))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build());
    }

    @Override
    public ResultadoRoles restablecer(String rol) {
        validar(rol);
        return enviar(peticion(rutaPermisos(rol)).DELETE().build());
    }

    /** Sin rol no hay petición que hacer: es un error de quien llama. */
    private static void validar(String rol) {
        if (rol == null) {
            throw new IllegalArgumentException("Falta el rol.");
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

    /** El servidor responde con un ResultadoRoles con cualquier código (200, 400, 404, 409, 500). */
    private ResultadoRoles enviar(HttpRequest peticion) {
        try {
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoRoles resultado = json.readValue(respuesta.body(), ResultadoRoles.class);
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
