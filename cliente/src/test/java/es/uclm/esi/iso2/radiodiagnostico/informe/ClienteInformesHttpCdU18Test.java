package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ClienteInformesHttpCdU18Test {

    private static final String URL = "http://localhost:7070";
    private static final String LISTA =
            "[{\"id\":1,\"especialidad\":\"Radiologia\",\"fecha\":\"2026-11-23\"}]";
    private static final String DETALLE =
            "{\"id\":1,\"dniMedico\":\"12345678A\",\"dniPaciente\":\"87654321B\","
                    + "\"especialidad\":\"Radiologia\",\"motivoConsulta\":\"Motivo\","
                    + "\"antecedentes\":\"A\",\"historialEspecialidad\":\"H\","
                    + "\"consultaActual\":\"Consulta\",\"diagnostico\":\"Diagnostico\","
                    + "\"pruebas\":\"\",\"tratamiento\":\"\",\"alta\":false,"
                    + "\"fecha\":\"2026-11-23\",\"anamnesis\":\"\"}";

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("HI-EU-01: lista y codifica el DNI")
        void listaInformes() {
            HttpClientFalso http = nuevoHttp(200, LISTA);

            var resultado = new ClienteInformesHttp(URL, http)
                    .listarInformes(" 87654321B ");

            assertEquals(1, resultado.size());
            assertEquals(1, resultado.get(0).id());
            assertEquals("87654321B", http.peticiones.get(0).uri()
                    .getRawQuery().substring("dniPaciente=".length()));
        }

        @Test
        @DisplayName("HI-EU-02: obtiene y deserializa el detalle")
        void obtieneInforme() {
            HttpClientFalso http = nuevoHttp(200, DETALLE);

            InformeRespuesta resultado = new ClienteInformesHttp(URL, http)
                    .obtenerInforme(1);

            assertEquals(1, resultado.id());
            assertEquals("87654321B", resultado.dniPaciente());
            assertEquals("/informes/1", http.peticiones.get(0).uri().getPath());
        }

        @Test
        @DisplayName("HI-EU-03: convierte 404 en informe no disponible")
        void informeNoEncontrado() {
            assertNull(new ClienteInformesHttp(URL, nuevoHttp(404, ""))
                    .obtenerInforme(1));
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-CJ-01: rechaza DNI inválido")
        @CsvFileSource(resources = "/cdu18/cliente-listar.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaDni(String caso, String dni) {
            HttpClientFalso http = nuevoHttp(200, LISTA);

            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteInformesHttp(URL, http)
                            .listarInformes("NULL".equals(dni) ? null : dni));
            assertTrue(http.peticiones.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HI-CJ-02: rechaza ID no positivo")
        @CsvFileSource(resources = "/cdu18/cliente-obtener.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaId(String caso, long id) {
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteInformesHttp(URL, nuevoHttp(200, DETALLE))
                            .obtenerInforme(id));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("HI-CJ-03: estado no exitoso al listar es error")
        void estadoNoExitoso() {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteInformesHttp(URL, nuevoHttp(500, "{}"))
                            .listarInformes("87654321B"));
        }

        @Test
        @DisplayName("HI-CJ-04: JSON mal formado es error")
        void jsonMalFormado() {
            assertThrows(ErrorComunicacionException.class,
                    () -> new ClienteInformesHttp(URL, nuevoHttp(200, "{"))
                            .obtenerInforme(1));
        }

        @Test
        @DisplayName("HI-CJ-05: traduce fallo de red")
        void falloRed() {
            HttpClientFalso http = nuevoHttp(200, LISTA);
            IOException causa = new IOException("red");
            http.falloRed = causa;

            ErrorComunicacionException resultado = assertThrows(
                    ErrorComunicacionException.class,
                    () -> new ClienteInformesHttp(URL, http)
                            .listarInformes("87654321B"));

            assertEquals(causa, resultado.getCause());
        }

        @Test
        @DisplayName("HI-CJ-06: restaura interrupción")
        void interrupcion() {
            HttpClientFalso http = nuevoHttp(200, LISTA);
            http.interrupcion = new InterruptedException("interrumpida");
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteInformesHttp(URL, http)
                                .listarInformes("87654321B"));
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                assertTrue(Thread.interrupted());
            }
        }
    }

    private static HttpClientFalso nuevoHttp(int estado, String cuerpo) {
        HttpClientFalso http = new HttpClientFalso();
        http.codigo = estado;
        http.cuerpo = cuerpo;
        return http;
    }
}
