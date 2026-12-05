package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ClienteListaEsperaHttp")
class ClienteListaEsperaHttpCdU29Test {

    @Nested
    @DisplayName("CH · Constructores")
    class Constructores {
        @Test void sinUrl() {
            assertThrows(NullPointerException.class,
                    () -> new ClienteListaEsperaHttp(null, new HttpFalso()));
        }
        @Test void sinHttp() {
            assertThrows(NullPointerException.class,
                    () -> new ClienteListaEsperaHttp("http://localhost:7070", null));
        }
    }

    @Nested
    @DisplayName("CH · Pairwise y conjeturas")
    class Operaciones {
        @ParameterizedTest
        @CsvSource({
                "CH-EU-01, RESUMENES, 200, VALIDO, OK",
                "CH-EU-02, PRIORIDAD, 200, VALIDO, OK",
                "CH-EU-03, PRIORIDAD, 400, RECHAZO, RECHAZO",
                "CH-EU-04, PRIORIDAD, 500, INTERNO, RECHAZO",
                "CH-CJ-01, RESUMENES, 200, VACIO, COMUNICACION",
                "CH-CJ-02, RESUMENES, 200, MALFORMADO, COMUNICACION",
                "CH-CJ-03, RESUMENES, 418, VALIDO, COMUNICACION",
                "CH-CJ-04, PRIORIDAD, 200, RED, COMUNICACION"
        })
        void operaciones(String id, String operacion, int codigo, String cuerpo, String resultado) {
            HttpFalso http = new HttpFalso();
            http.codigo=codigo;
            http.cuerpo=switch (cuerpo) {
                case "VACIO" -> "";
                case "MALFORMADO" -> "{";
                case "VALIDO" -> operacion.equals("RESUMENES")
                        ? "[{\"tipo\":\"DIAGNOSTICA\",\"idSolicitud\":\"SOL-001\",\"dniPaciente\":\"12345678Z\",\"tipoPrueba\":\"TAC\",\"prioridad\":\"URGENTE\"}]"
                        : "{\"correcto\":true,\"mensaje\":\"Prioridad actualizada.\"}";
                case "RECHAZO" -> "{\"correcto\":false,\"mensaje\":\"No existe la solicitud.\"}";
                case "INTERNO" -> "{\"correcto\":false,\"mensaje\":\"No se ha podido guardar la prioridad.\"}";
                case "RED" -> null;
                default -> throw new IllegalArgumentException(cuerpo);
            };
            if (cuerpo.equals("RED")) http.fallo=new IOException("red");
            ClienteListaEsperaHttp cliente =
                    new ClienteListaEsperaHttp("http://localhost:7070/", http);

            if (resultado.equals("OK")) {
                if (operacion.equals("RESUMENES")) {
                    assertEquals(1, cliente.cargarSolicitudPendientes().size(), id);
                } else {
                    assertTrue(cliente.setPrioridad(TipoSolicitud.DIAGNOSTICA,
                            "SOL-001", PrioridadSolicitud.URGENTE).correcto(), id);
                }
            } else if (resultado.equals("RECHAZO")) {
                ResultadoSetPrioridad r=cliente.setPrioridad(TipoSolicitud.DIAGNOSTICA,
                        "SOL-001", PrioridadSolicitud.URGENTE);
                assertEquals(false,r.correcto(),id);
            } else {
                assertThrows(ErrorComunicacionException.class,
                        () -> {
                            if (operacion.equals("RESUMENES")) {
                                cliente.cargarSolicitudPendientes();
                            } else {
                                cliente.setPrioridad(TipoSolicitud.DIAGNOSTICA,
                                        "SOL-001", PrioridadSolicitud.URGENTE);
                            }
                        }, id);
            }
        }
    }

    private static final class HttpFalso extends HttpClient {
        int codigo=200;
        String cuerpo="";
        IOException fallo;
        final List<HttpRequest> peticiones=new ArrayList<>();

        @Override public <T> HttpResponse<T> send(HttpRequest r,HttpResponse.BodyHandler<T> h)
                throws IOException,InterruptedException {
            peticiones.add(r);
            if(fallo!=null) throw fallo;
            return (HttpResponse<T>) new Respuesta(codigo,cuerpo,r);
        }
        @Override public Optional<CookieHandler> cookieHandler(){return Optional.empty();}
        @Override public Optional<Duration> connectTimeout(){return Optional.empty();}
        @Override public Redirect followRedirects(){return Redirect.NEVER;}
        @Override public Optional<ProxySelector> proxy(){return Optional.empty();}
        @Override public SSLContext sslContext(){throw new UnsupportedOperationException();}
        @Override public SSLParameters sslParameters(){throw new UnsupportedOperationException();}
        @Override public Optional<Authenticator> authenticator(){return Optional.empty();}
        @Override public Version version(){return Version.HTTP_1_1;}
        @Override public Optional<Executor> executor(){return Optional.empty();}
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r,HttpResponse.BodyHandler<T> h){throw new UnsupportedOperationException();}
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r,HttpResponse.BodyHandler<T> h,HttpResponse.PushPromiseHandler<T> p){throw new UnsupportedOperationException();}
    }

    private record Respuesta(int statusCode,String body,HttpRequest request)
            implements HttpResponse<String> {
        public Optional<HttpResponse<String>> previousResponse(){return Optional.empty();}
        public HttpHeaders headers(){return HttpHeaders.of(Map.of(),(n,v)->true);}
        public Optional<SSLSession> sslSession(){return Optional.empty();}
        public URI uri(){return request.uri();}
        public HttpClient.Version version(){return HttpClient.Version.HTTP_1_1;}
    }
}
