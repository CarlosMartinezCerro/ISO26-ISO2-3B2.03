package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

class ClienteGestionSolicitudesHttpCdU15Test {
    @Test
    @DisplayName("CH-EU-01")
    void publicaCancelacionDeSolicitudEnElEndpointCoordinado() throws Exception {
        try (ServidorLocal server = new ServidorLocal(200,
                "{\"correcto\":true,\"mensaje\":\"Cancelada\"}")) {
            var resultado = new ClienteGestionSolicitudesHttp(server.url())
                    .cancelarSolicitud("00000001R", "SOL-1");
            assertTrue(resultado.correcto());
            assertEquals("/medicos/00000001R/solicitudes/SOL-1/cancelacion", server.path);
            assertEquals("POST", server.method);
        }
    }

    @Test
    @DisplayName("CH-EU-02")
    void publicaCancelacionDeRepeticionConAmbosIdentificadores() throws Exception {
        try (ServidorLocal server = new ServidorLocal(200,
                "{\"correcto\":true,\"mensaje\":\"Cancelada\"}")) {
            new ClienteGestionSolicitudesHttp(server.url())
                    .cancelarRepeticionSeguimiento("00000001R", "SEG-1", "SEG-1-2");
            assertEquals("/medicos/00000001R/seguimientos/SEG-1/repeticiones/SEG-1-2/cancelacion",
                    server.path);
        }
    }

    @Test
    @DisplayName("CH-CE-01")
    void conservaMensajeDeErrorDelServidorYNoInformaExito() throws Exception {
        try (ServidorLocal server = new ServidorLocal(409,
                "{\"correcto\":false,\"mensaje\":\"Estado incompatible\"}")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("Estado incompatible", error.getMessage());
        }
    }

    @Test
    @DisplayName("CH-EG-01")
    void trataErrorInternoYRespuestaMalformadaComoFallosDeComunicacion() throws Exception {
        try (ServidorLocal server = new ServidorLocal(500,
                "{\"correcto\":false,\"mensaje\":\"Detalle interno\"}")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertTrue(error.getMessage().contains("Inténtelo de nuevo"));
            assertFalse(error.getMessage().contains("Detalle interno"));
        }
        try (ServidorLocal server = new ServidorLocal(200, "")) {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
        }
    }

    @Test
    @DisplayName("CH-EG-03")
    void noInterpretaJsonNullComoRespuestaDeExito() throws Exception {
        try (ServidorLocal server = new ServidorLocal(200, "null")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("El servidor devolvió una respuesta no válida.", error.getMessage());
        }
    }

    @Test
    @DisplayName("CH-CE-02")
    void noAceptaUnHttp200ConOperacionRechazada() throws Exception {
        try (ServidorLocal server = new ServidorLocal(200,
                "{\"correcto\":false,\"mensaje\":\"No se puede cancelar\"}")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("No se puede cancelar", error.getMessage());
        }
    }

    @Test
    @DisplayName("CH-CE-03")
    void informaElCodigoCuandoElServidorNoIncluyeMensaje() throws Exception {
        try (ServidorLocal server = new ServidorLocal(409, "{\"correcto\":false,\"mensaje\":\" \"}")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("El servidor rechazó la cancelación (HTTP 409).", error.getMessage());
        }
    }

    @Test
    @DisplayName("CH-CE-04")
    void usaCodigoHttpCuandoElMensajeEsNull() throws Exception {
        try (ServidorLocal server = new ServidorLocal(409, "{\"correcto\":false,\"mensaje\":null}")) {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp(server.url())
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("El servidor rechazó la cancelación (HTTP 409).", error.getMessage());
        }
    }

    @Test
    @DisplayName("CH-EG-04")
    void traduceErroresDeDireccionTransporteEInterrupcion() throws Exception {
        assertThrows(ErrorComunicacionException.class,
                () -> new ClienteGestionSolicitudesHttp("http://invalid host")
                        .cancelarSolicitud("00000001R", "SOL-1"));
        assertThrows(ErrorComunicacionException.class,
                () -> new ClienteGestionSolicitudesHttp("http://localhost:1")
                        .cancelarSolicitud("00000001R", "SOL-1"));

        Thread.currentThread().interrupt();
        try {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteGestionSolicitudesHttp("http://localhost:7070")
                            .cancelarSolicitud("00000001R", "SOL-1"));
            assertEquals("Se interrumpió la comunicación con el servidor.", error.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    @DisplayName("CH-PW-01")
    void codificaCadaIdentificadorComoSegmentoDeRuta() throws Exception {
        try (ServidorLocal server = new ServidorLocal(200,
                "{\"correcto\":true,\"mensaje\":\"Cancelada\"}")) {
            new ClienteGestionSolicitudesHttp(server.url())
                    .cancelarRepeticionSeguimiento("MED 1", "SEG/1", "REP 1/2");
            assertEquals("/medicos/MED%201/seguimientos/SEG%2F1/repeticiones/REP%201%2F2/cancelacion",
                    server.rawPath);
        }
    }

    @Test
    @DisplayName("CH-EG-02")
    void rechazaIdentificadoresAusentesAntesDeEnviar() {
        var cliente = new ClienteGestionSolicitudesHttp("http://localhost:1");
        assertThrows(ErrorComunicacionException.class,
                () -> cliente.cancelarSolicitud(" ", "SOL-1"));
    }

    @Test
    @DisplayName("CH-EG-05")
    void rechazaIdentificadorNullAntesDeEnviar() {
        var cliente = new ClienteGestionSolicitudesHttp("http://localhost:1");
        ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                () -> cliente.cancelarSolicitud("00000001R", null));
        assertEquals("Los datos de cancelación son obligatorios.", error.getMessage());
    }

    private static final class ServidorLocal implements AutoCloseable {
        private final HttpServer server;
        private String path;
        private String rawPath;
        private String method;
        private final int status;
        private final String body;

        ServidorLocal(int status, String body) throws Exception {
            this.status = status;
            this.body = body;
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                path = exchange.getRequestURI().getPath();
                rawPath = exchange.getRequestURI().getRawPath();
                method = exchange.getRequestMethod();
                exchange.getRequestBody().readAllBytes();
                byte[] bytes = this.body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(this.status, bytes.length);
                try (var out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            server.start();
        }

        String url() { return "http://localhost:" + server.getAddress().getPort(); }
        @Override public void close() { server.stop(0); }
    }
}
