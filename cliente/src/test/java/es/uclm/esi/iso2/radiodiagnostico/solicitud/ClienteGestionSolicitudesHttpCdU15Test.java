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
    @DisplayName("CH-EG-02")
    void rechazaIdentificadoresAusentesAntesDeEnviar() {
        var cliente = new ClienteGestionSolicitudesHttp("http://localhost:1");
        assertThrows(ErrorComunicacionException.class,
                () -> cliente.cancelarSolicitud(" ", "SOL-1"));
    }

    private static final class ServidorLocal implements AutoCloseable {
        private final HttpServer server;
        private String path;
        private String method;
        private final int status;
        private final String body;

        ServidorLocal(int status, String body) throws Exception {
            this.status = status;
            this.body = body;
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                path = exchange.getRequestURI().getPath();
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
