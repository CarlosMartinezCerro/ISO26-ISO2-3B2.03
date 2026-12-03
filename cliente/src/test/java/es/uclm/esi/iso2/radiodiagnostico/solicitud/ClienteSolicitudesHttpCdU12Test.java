package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ClienteSolicitudesHttpCdU12Test {
    @Nested class EachUse {
        @ParameterizedTest(name = "HS-EU-{index}")
        @CsvFileSource(resources = "/cdu12/http-respuestas.csv", numLinesToSkip = 0)
        void parseaRespuestasDeRegistroAceptadas(int estado, String cuerpo, boolean correcto) throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(estado, cuerpo)) {
                ResultadoSolicitud r = new ClienteSolicitudesHttp(servidor.url()).solicitar(new DatosSolicitudPrueba("00000001R", "TAC", "URGENTE"));
                assertEquals(correcto, r.correcto());
                if (correcto) { assertEquals("SOL-1", r.idSolicitud()); assertEquals("PENDIENTE", r.estado()); }
            }
        }

        @Test @DisplayName("HL-EU-01")
        void cargaCatalogoDesdeElServidor() throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(200, "[\"TAC\"]")) {
                assertEquals(java.util.List.of("TAC"), new ClienteSolicitudesHttp(servidor.url()).obtenerPruebasDisponibles());
            }
        }

        @Test @DisplayName("HL-CE-01")
        void rechazaRespuestaNoExitosaDelCatalogo() throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(503, "{}")) {
                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteSolicitudesHttp(servidor.url()).obtenerPruebasDisponibles());
                assertEquals("No se pudieron cargar las pruebas disponibles.", error.getMessage());
            }
        }

        @Test @DisplayName("HL-EG-01")
        void rechazaJsonMalformadoEnCatalogo() throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(200, "[")) {
                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteSolicitudesHttp(servidor.url()).obtenerPruebasDisponibles());
                assertEquals("La respuesta de pruebas no es válida.", error.getMessage());
            }
        }
    }

    @Nested class ErrorGuessing {
        @Test @DisplayName("HS-PF-01")
        void estado401SeInformaComoErrorDeAutenticacion() throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(401, "{}")) {
                ErrorComunicacionException e = assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteSolicitudesHttp(servidor.url()).solicitar(new DatosSolicitudPrueba("00000001R", "TAC", "URGENTE")));
                assertTrue(e.getMessage().contains("autenticado"));
            }
        }

        @ParameterizedTest(name = "HS-PF-02-{index}")
        @CsvFileSource(resources = "/cdu12/http-errores.csv", numLinesToSkip = 0)
        void errorHttpONoJsonNoProduceResultadoExitoso(int estado, String cuerpo) throws Exception {
            try (ServidorLocal servidor = new ServidorLocal(estado, cuerpo)) {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteSolicitudesHttp(servidor.url()).solicitar(new DatosSolicitudPrueba("00000001R", "TAC", "URGENTE")));
            }
        }

        @Test @DisplayName("HS-EG-03")
        void falloDeTransporteNoSePresentaComoSolicitudRegistrada() {
            ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteSolicitudesHttp("http://localhost:1").obtenerPruebasDisponibles());
            assertEquals("No se pudo contactar con el servidor.", error.getMessage());
        }

        @Test @DisplayName("HS-EG-04")
        void interrupcionSeConservaYSeNotifica() {
            Thread.currentThread().interrupt();
            try {
                ErrorComunicacionException error = assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteSolicitudesHttp("http://localhost:7070").obtenerPruebasDisponibles());
                assertEquals("Se interrumpió la comunicación con el servidor.", error.getMessage());
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                Thread.interrupted();
            }
        }
    }

    private static class ServidorLocal implements AutoCloseable {
        final HttpServer servidor;
        ServidorLocal(int estado, String cuerpo) throws Exception {
            servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            servidor.createContext("/solicitudes", exchange -> {
                exchange.getRequestBody().readAllBytes();
                responder(exchange, estado, cuerpo);
            });
            servidor.createContext("/pruebas-disponibles", exchange -> responder(exchange, estado, cuerpo));
            servidor.start();
        }
        String url() { return "http://localhost:" + servidor.getAddress().getPort(); }
        public void close() { servidor.stop(0); }
    }

    private static void responder(com.sun.net.httpserver.HttpExchange exchange, int estado, String cuerpo)
            throws java.io.IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(estado, bytes.length);
        try (var salida = exchange.getResponseBody()) { salida.write(bytes); }
    }
}
