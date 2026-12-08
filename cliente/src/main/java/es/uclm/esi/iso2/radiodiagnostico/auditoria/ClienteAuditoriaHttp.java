package es.uclm.esi.iso2.radiodiagnostico.auditoria;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Implementación HTTP de la consulta paginada de auditoría. */
public class ClienteAuditoriaHttp implements ClienteAuditoria {
    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteAuditoriaHttp(String urlServidor) {
        this(urlServidor, HttpClient.newHttpClient());
    }

    public ClienteAuditoriaHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public ResultadoConsultaAuditoriaCliente consultar(FiltrosAuditoriaCliente filtros) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        String ruta = ruta(filtros);
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta))
                    .timeout(Duration.ofSeconds(15)).GET().build();
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            ResultadoConsultaAuditoriaCliente resultado = json.readValue(
                    respuesta.body(), ResultadoConsultaAuditoriaCliente.class);
            if (resultado == null) {
                throw new ErrorComunicacionAuditoriaException("El servidor no devolvió un resultado.", null);
            }
            return resultado;
        } catch (IOException e) {
            throw new ErrorComunicacionAuditoriaException("No se pudo interpretar la respuesta de auditoría.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionAuditoriaException("Se interrumpió la consulta de auditoría.", e);
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionAuditoriaException("La URL del servidor no es válida.", e);
        }
    }

    static String ruta(FiltrosAuditoriaCliente filtros) {
        List<String> parametros = new ArrayList<>();
        agregar(parametros, "desde", filtros.desde() == null ? null : filtros.desde().toString());
        agregar(parametros, "hasta", filtros.hasta() == null ? null : filtros.hasta().toString());
        agregar(parametros, "accion", filtros.accion());
        agregar(parametros, "recurso", filtros.recurso());
        agregar(parametros, "resultado", filtros.resultado());
        agregar(parametros, "actor", filtros.actor());
        agregar(parametros, "pagina", Integer.toString(filtros.pagina()));
        agregar(parametros, "tamanoPagina", Integer.toString(filtros.tamanoPagina()));
        return "/auditoria?" + String.join("&", parametros);
    }

    private static void agregar(List<String> parametros, String nombre, String valor) {
        if (valor != null && !valor.isBlank()) {
            parametros.add(codificar(nombre) + "=" + codificar(valor));
        }
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
