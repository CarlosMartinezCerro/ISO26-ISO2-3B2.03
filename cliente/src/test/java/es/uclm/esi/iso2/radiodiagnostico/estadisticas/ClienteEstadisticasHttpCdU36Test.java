package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU36 · ClienteEstadisticasHttp")
class ClienteEstadisticasHttpCdU36Test {

    private static final String RESPUESTA_CORRECTA =
            "{\"correcto\":true,\"mensaje\":\"ok\",\"estadisticas\":null,\"campoNuevo\":1}";
    private static final String RESPUESTA_ERROR =
            "{\"correcto\":false,\"mensaje\":\"fallo\",\"estadisticas\":null}";
    private FakeHttpClient http;

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CH-EU-01: GET usa ruta y URL normalizada")
        void getConUrlConBarraFinal() {
            http = new FakeHttpClient();
            http.body = RESPUESTA_CORRECTA;
            ClienteEstadisticasHttp cliente = new ClienteEstadisticasHttp("http://servidor.local///", http);

            ResultadoEstadisticas resultado = cliente.getEstadisticas();

            assertTrue(resultado.correcto());
            assertEquals("ok", resultado.mensaje());
            assertEquals("http://servidor.local" + ClienteEstadisticasHttp.RUTA_ESTADISTICAS,
                    http.requests.get(0).uri().toString());
            assertEquals("GET", http.requests.get(0).method());
            assertEquals(Duration.ofSeconds(15), http.requests.get(0).timeout().orElseThrow());
        }

        @Test
        @DisplayName("CH-EU-02: acepta resultado de error con mensaje")
        void resultadoDelServidorIncorrecto() {
            http = new FakeHttpClient();
            http.body = RESPUESTA_ERROR;

            ResultadoEstadisticas resultado = cliente().getEstadisticas();

            assertFalse(resultado.correcto());
            assertEquals("fallo", resultado.mensaje());
        }

        @Test
        @DisplayName("CH-EU-03: ignora campos JSON desconocidos")
        void ignoraCampoDesconocido() {
            http = new FakeHttpClient();
            http.body = RESPUESTA_CORRECTA;

            assertEquals("ok", cliente().getEstadisticas().mensaje());
        }

        @Test
        @DisplayName("CH-EU-04..05: valida URL y cliente HTTP")
        void constructorRechazaNulos() {
            assertThrows(NullPointerException.class, () -> new ClienteEstadisticasHttp(null, http));
            assertThrows(NullPointerException.class, () -> new ClienteEstadisticasHttp("http://localhost", null));
        }

        @Test
        @DisplayName("CH-EU-06: el constructor por defecto configura el cliente HTTP")
        void constructorPorDefecto() {
            assertNotNull(new ClienteEstadisticasHttp("http://localhost"));
        }

        @Test
        @DisplayName("CH-EU-07: una respuesta HTTP no exitosa conserva el resultado JSON de error")
        void respuestaHttpNoExitosaConErrorJson() {
            http = new FakeHttpClient();
            http.statusCode = 503;
            http.body = RESPUESTA_ERROR;

            ResultadoEstadisticas resultado = cliente().getEstadisticas();

            assertFalse(resultado.correcto());
            assertEquals("fallo", resultado.mensaje());
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/cliente-http-pairwise.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("CH-PW-01..04: URL, respuesta y transporte")
        void combinaUrlRespuestaYTransporte(String id, String tokenUrl, String tokenTransporte,
                                            String tokenRespuesta, String resultadoEsperado) {
            http = new FakeHttpClient();
            http.body = "MALFORMADO".equals(tokenRespuesta) ? "no-json" : RESPUESTA_CORRECTA;
            if ("FALLO".equals(tokenTransporte)) {
                http.failure = new IOException("fallo de red");
            }
            String url = "SIN_ESQUEMA".equals(tokenUrl) ? "localhost:7070" : "http://localhost/";
            ClienteEstadisticasHttp cliente = new ClienteEstadisticasHttp(url, http);

            if ("EXCEPCION".equals(resultadoEsperado)) {
                ErrorComunicacionException error = assertThrows(
                        ErrorComunicacionException.class, cliente::getEstadisticas, id);
                assertNotNull(error.getCause(), id);
            } else {
                ResultadoEstadisticas resultado = cliente.getEstadisticas();
                assertTrue(resultado.correcto(), id);
            }
            if ("SIN_ESQUEMA".equals(tokenUrl)) {
                assertTrue(http.requests.isEmpty(), id);
            } else {
                assertEquals(1, http.requests.size(), id);
            }
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaDeErrores {

        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu36/cliente-http-errores.csv",
                delimiter = '|', numLinesToSkip = 1)
        @DisplayName("CH-CE-01..04: respuesta null, incompleta o en blanco")
        void respuestaNoValida(String id, String tokenCuerpo) {
            http = new FakeHttpClient();
            http.body = switch (tokenCuerpo) {
                case "NULO" -> "null";
                case "OBJETO_VACIO" -> "{}";
                case "MENSAJE_NULO" -> "{\"correcto\":true,\"mensaje\":null}";
                default -> "{\"correcto\":true,\"mensaje\":\"   \"}";
            };

            ErrorComunicacionException error = assertThrows(
                    ErrorComunicacionException.class, cliente()::getEstadisticas, id);

            assertNotNull(error.getMessage(), id);
        }

        @Test
        @DisplayName("CH-CE-05: IOException se traduce con su causa")
        void falloDeRed() {
            http = new FakeHttpClient();
            http.failure = new IOException("sin conexión");

            ErrorComunicacionException error = assertThrows(
                    ErrorComunicacionException.class, cliente()::getEstadisticas);

            assertEquals("No se pudo contactar con el servidor.", error.getMessage());
            assertInstanceOf(IOException.class, error.getCause());
        }

        @Test
        @DisplayName("CH-CE-06: IllegalArgumentException se traduce como URL inválida")
        void urlInvalida() {
            http = new FakeHttpClient();
            ClienteEstadisticasHttp cliente = new ClienteEstadisticasHttp("http://host invalido", http);

            ErrorComunicacionException error = assertThrows(
                    ErrorComunicacionException.class, cliente::getEstadisticas);

            assertEquals("La dirección del servidor no es válida.", error.getMessage());
            assertInstanceOf(IllegalArgumentException.class, error.getCause());
            assertTrue(http.requests.isEmpty());
        }

        @Test
        @DisplayName("CH-EU-07: JSON malformado se traduce con causa de deserialización")
        void jsonMalformado() {
            http = new FakeHttpClient();
            http.body = "no-json";

            ErrorComunicacionException error = assertThrows(
                    ErrorComunicacionException.class, cliente()::getEstadisticas);

            assertEquals("No se pudo contactar con el servidor.", error.getMessage());
            assertInstanceOf(IOException.class, error.getCause());
        }

        @Test
        @DisplayName("CH-CE-07: restaura el estado de interrupción")
        void interrupcion() {
            http = new FakeHttpClient();
            http.interruption = new InterruptedException("interrumpido");

            ErrorComunicacionException error = assertThrows(
                    ErrorComunicacionException.class, cliente()::getEstadisticas);

            assertEquals("Se interrumpió la petición al servidor.", error.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        }
    }

    private ClienteEstadisticasHttp cliente() {
        return new ClienteEstadisticasHttp("http://localhost", http);
    }

    private static final class FakeHttpClient extends HttpClient {

        private final List<HttpRequest> requests = new java.util.ArrayList<>();
        private int statusCode = 200;
        private String body = "";
        private IOException failure;
        private InterruptedException interruption;

        @Override
        @SuppressWarnings("unchecked")
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
                throws IOException, InterruptedException {
            requests.add(request);
            if (failure != null) {
                throw failure;
            }
            if (interruption != null) {
                throw interruption;
            }
            return (HttpResponse<T>) new FakeResponse(statusCode, body, request);
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> handler) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> handler,
                HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            throw new UnsupportedOperationException();
        }

        @Override
        public SSLParameters sslParameters() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_1_1;
        }

        @Override
        public Optional<java.util.concurrent.Executor> executor() {
            return Optional.empty();
        }
    }

    private record FakeResponse(int statusCode, String body, HttpRequest request)
            implements HttpResponse<String> {

        @Override
        public Optional<HttpResponse<String>> previousResponse() {
            return Optional.empty();
        }

        @Override
        public HttpHeaders headers() {
            return HttpHeaders.of(Map.of(), (name, value) -> true);
        }

        @Override
        public Optional<SSLSession> sslSession() {
            return Optional.empty();
        }

        @Override
        public URI uri() {
            return request.uri();
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_1_1;
        }
    }
}
