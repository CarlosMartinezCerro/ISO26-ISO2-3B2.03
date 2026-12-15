package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** CdU21: cliente REST (D-009) de {@code GET /medicos/{dniMedico}/estadisticas}. */
public class ClienteEstadisticasMedicoHttp implements ClienteEstadisticasMedico {

    static final String RESPUESTA_NO_VALIDA = "El servidor no ha enviado una respuesta válida";
    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(15);

    private final String urlServidor;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public ClienteEstadisticasMedicoHttp(String urlServidor) {
        this(urlServidor, es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.instancia());
    }

    public ClienteEstadisticasMedicoHttp(String urlServidor, HttpClient http) {
        this.urlServidor = Objects.requireNonNull(urlServidor, "La URL del servidor es obligatoria")
                .replaceAll("/+$", "");
        this.http = Objects.requireNonNull(http, "El cliente HTTP es obligatorio");
    }

    /** Ruta con el DNI codificado y las fechas que haya. */
    static String ruta(String dniMedico, LocalDate desde, LocalDate hasta) {
        List<String> parametros = new ArrayList<>();
        if (desde != null) {
            parametros.add("desde=" + desde);
        }
        if (hasta != null) {
            parametros.add("hasta=" + hasta);
        }
        return "/medicos/" + URLEncoder.encode(dniMedico, StandardCharsets.UTF_8).replace("+", "%20")
                + "/estadisticas" + (parametros.isEmpty() ? "" : "?" + String.join("&", parametros));
    }

    @Override
    public ResultadoEstadisticasMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta) {
        if (dniMedico == null) {
            throw new IllegalArgumentException("Falta el DNI del médico.");
        }
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlServidor + ruta(dniMedico, desde, hasta)))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> respuesta = es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.enviar(http, peticion, HttpResponse.BodyHandlers.ofString());
            // El servidor responde con un ResultadoEstadisticasMedico tanto con 200 como con 400.
            ResultadoEstadisticasMedico resultado =
                    json.readValue(respuesta.body(), ResultadoEstadisticasMedico.class);
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()
                    || (resultado.correcto() && resultado.estadisticas() == null)) {
                throw new ErrorComunicacionException(RESPUESTA_NO_VALIDA, null);
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            throw new ErrorComunicacionException("La dirección del servidor no es válida", e);
        } catch (IOException e) {
            throw new ErrorComunicacionException("No se pudo contactar con el servidor", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErrorComunicacionException("Se interrumpió la petición al servidor", e);
        }
    }
}
