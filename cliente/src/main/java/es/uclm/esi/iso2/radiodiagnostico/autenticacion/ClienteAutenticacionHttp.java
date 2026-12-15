package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

/** API del inicio, consulta y cierre de sesión; comparte el almacén de cookies de toda la aplicación. */
public final class ClienteAutenticacionHttp {
    private final String base;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();
    public ClienteAutenticacionHttp(String url) { this(url, ClienteHttpCompartido.instancia()); }
    public ClienteAutenticacionHttp(String url, HttpClient http) {
        this.base = url.replaceAll("/+$", ""); this.http = http;
    }
    public IdentidadCliente iniciar(String identificador, char[] contrasena) {
        try {
            String body = json.writeValueAsString(Map.of("identificador", identificador, "contrasena", new String(contrasena)));
            HttpResponse<String> r = enviar(HttpRequest.newBuilder(URI.create(base + "/auth/login"))
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build());
            if (r.statusCode() == 200) return json.readValue(r.body(), IdentidadCliente.class);
            if (r.statusCode() == 401) throw new ErrorAutenticacion("Identificador o contraseña incorrectos.");
            if (r.statusCode() == 400) throw new ErrorAutenticacion("Introduce el identificador y la contraseña.");
            throw new ErrorAutenticacion("No se pudo iniciar sesión. Comprueba el servidor.");
        } catch (IOException e) { throw new ErrorAutenticacion("La respuesta de autenticación no es válida.", e); }
    }
    public IdentidadCliente actual() {
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(URI.create(base + "/auth/sesion")).GET().build());
        if (r.statusCode() == 401) return null;
        if (r.statusCode() != 200) throw new ErrorAutenticacion("No se pudo consultar la sesión.");
        try { return json.readValue(r.body(), IdentidadCliente.class); }
        catch (IOException e) { throw new ErrorAutenticacion("La respuesta de sesión no es válida.", e); }
    }
    public void cerrar() {
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(URI.create(base + "/auth/logout")).POST(HttpRequest.BodyPublishers.noBody()).build());
        if (r.statusCode() != 204 && r.statusCode() != 401) throw new ErrorAutenticacion("No se pudo cerrar la sesión.");
    }
    private HttpResponse<String> enviar(HttpRequest request) {
        try { return es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, request, HttpResponse.BodyHandlers.ofString()); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new ErrorAutenticacion("Se interrumpió la comunicación.", e); }
        catch (IOException e) { throw new ErrorAutenticacion("No se pudo contactar con el servidor.", e); }
    }
    public static final class ErrorAutenticacion extends RuntimeException {
        public ErrorAutenticacion(String m) { super(m); }
        public ErrorAutenticacion(String m, Throwable cause) { super(m, cause); }
    }
}
