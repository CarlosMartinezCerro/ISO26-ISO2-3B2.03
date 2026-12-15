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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Asynchronous HTTP client for the paginated audit endpoint. */
public class ClienteAuditoriaHttp implements ClienteAuditoria {
    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteAuditoriaHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteAuditoriaHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    @Override
    public CompletableFuture<ResultadoConsultaAuditoriaCliente> consultar(FiltrosAuditoriaCliente filtros) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        final HttpRequest peticion;
        try {
            peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta(filtros)))
                    .timeout(Duration.ofSeconds(15)).GET().build();
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(
                    new ErrorComunicacionAuditoriaException("La URL del servidor no es valida.", e));
        }

        try {
            return http.sendAsync(peticion, HttpResponse.BodyHandlers.ofString())
                    .handle((respuesta, fallo) -> {
                        if (fallo != null) {
                            throw new CompletionException(errorTransporte(fallo));
                        }
                        boolean respuestaExitosa = respuesta.statusCode() >= 200 && respuesta.statusCode() < 300;
                        try {
                            ResultadoConsultaAuditoriaCliente resultado = json.readValue(
                                    respuesta.body(), ResultadoConsultaAuditoriaCliente.class);
                            if (resultado == null) {
                                if (!respuestaExitosa) return errorHttp(respuesta.statusCode(), null);
                                throw new ErrorComunicacionAuditoriaException(
                                        "El servidor no devolvio un resultado.", null);
                            }
                            if (!respuestaExitosa) {
                                return errorHttp(respuesta.statusCode(), resultado.correcto() ? null : resultado.mensaje());
                            }
                            return resultado;
                        } catch (IOException e) {
                            if (!respuestaExitosa) return errorHttp(respuesta.statusCode(), null);
                            throw new CompletionException(new ErrorComunicacionAuditoriaException(
                                    "No se pudo interpretar la respuesta de auditoria.", e));
                        }
                    });
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(errorTransporte(e));
        }
    }

    private static ResultadoConsultaAuditoriaCliente errorHttp(int codigo, String mensajeServidor) {
        String mensaje = mensajeServidor;
        if (mensaje == null || mensaje.isBlank()) {
            mensaje = switch (codigo) {
                case 400 -> "La solicitud de auditoria no es valida.";
                case 401 -> "Se requiere una identidad autenticada para consultar la auditoria.";
                case 403 -> "La identidad no tiene permiso para consultar la auditoria.";
                case 503 -> "El servicio de auditoria no esta disponible.";
                default -> "El servidor rechazo la consulta de auditoria (HTTP " + codigo + ").";
            };
        }
        return new ResultadoConsultaAuditoriaCliente(false, mensaje, null);
    }

    private static ErrorComunicacionAuditoriaException errorTransporte(Throwable error) {
        Throwable causa = error;
        while ((causa instanceof CompletionException || causa instanceof java.util.concurrent.ExecutionException)
                && causa.getCause() != null) {
            causa = causa.getCause();
        }
        if (causa instanceof ErrorComunicacionAuditoriaException comunicacion) return comunicacion;
        return new ErrorComunicacionAuditoriaException("No se pudo completar la consulta de auditoria.", causa);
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
