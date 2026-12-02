package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ClienteInformesHttpCdU16Test {

    private static final String URL = "http://localhost:7070";
    private static final String RESPUESTA_CREACION =
            "{\"correcto\":true,\"mensaje\":\"Creado\",\"informe\":null}";
    private static final String RESPUESTA_ANTECEDENTES =
            "{\"correcto\":true,\"mensaje\":\"OK\","
                    + "\"antecedentes\":\"A\",\"historialEspecialidad\":\"H\"}";

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("HC-E01: envía la creación como POST JSON")
        void enviaCrearInforme() {
            HttpClientFalso http = nuevoHttp(201, RESPUESTA_CREACION);
            ClienteInformesHttp cliente = new ClienteInformesHttp(URL, http);

            ResultadoCreacionInforme resultado = cliente.crearInforme(datosValidos());

            assertTrue(resultado.correcto());
            assertEquals("POST", http.peticiones.get(0).method());
            assertEquals("/informes", http.peticiones.get(0).uri().getPath());
            assertEquals("application/json",
                    http.peticiones.get(0).headers().firstValue("Content-Type").orElseThrow());
            assertTrue(http.cuerpos.get(0).contains("\"dniPaciente\":\"87654321B\""));
        }

        @Test
        @DisplayName("HA-E01: obtiene antecedentes por GET y deserializa los dos campos")
        void obtieneAntecedentes() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_ANTECEDENTES);
            ClienteInformesHttp cliente = new ClienteInformesHttp(URL, http);

            ResultadoAntecedentes resultado =
                    cliente.obtenerAntecedentes("87654321B", "Radiología");

            assertTrue(resultado.correcto());
            assertEquals("A", resultado.antecedentes());
            assertEquals("H", resultado.historialEspecialidad());
            assertEquals("GET", http.peticiones.get(0).method());
            assertTrue(http.peticiones.get(0).uri().getRawQuery()
                    .contains("dniPaciente=87654321B"));
            assertTrue(http.peticiones.get(0).uri().getRawQuery()
                    .contains("especialidad=Radiolog%C3%ADa"));
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HC-PW: serializa variables del DTO de creación")
        @CsvFileSource(resources = "/cdu16/cliente-http-crear-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void serializaDatosPairwise(String caso, String dni, String especialidad,
                String consulta, String diagnostico, String fecha, String alta) {
            HttpClientFalso http = nuevoHttp(201, RESPUESTA_CREACION);
            DatosCreacionInforme datos = new DatosCreacionInforme(
                    "12345678A",
                    valor(dni, "87654321B"),
                    valor(especialidad, "Radiologia"),
                    "",
                    valor(consulta, "Consulta"),
                    valor(diagnostico, "Diagnostico"),
                    "",
                    "",
                    "TRUE".equals(alta),
                    "V".equals(fecha) ? LocalDate.of(2025, 3, 1) : null,
                    "",
                    "",
                    "");

            ResultadoCreacionInforme resultado =
                    new ClienteInformesHttp(URL, http).crearInforme(datos);

            assertTrue(resultado.correcto());
            String cuerpo = http.cuerpos.get(0);
            assertTrue(cuerpo.contains("\"dniPaciente\""));
            assertTrue(cuerpo.contains("\"especialidad\""));
            assertTrue(cuerpo.contains("\"consultaActual\""));
            assertTrue(cuerpo.contains("\"diagnostico\""));
            assertTrue(cuerpo.contains("\"fecha\""));
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HC-E04: deserializa el cuerpo JSON incluso en estados no exitosos")
        @CsvFileSource(resources = "/cdu16/cliente-http-crear-respuestas.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void interpretaRespuestaCreacion(String caso, int estado, boolean correcto,
                String mensaje) {
            String cuerpo = "{\"correcto\":" + correcto + ",\"mensaje\":\"" + mensaje
                    + "\",\"informe\":null}";
            ResultadoCreacionInforme resultado = new ClienteInformesHttp(
                    URL, nuevoHttp(estado, cuerpo)).crearInforme(datosValidos());

            assertEquals(correcto, resultado.correcto());
            assertEquals(mensaje, resultado.mensaje());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HA-R: deserializa antecedentes aunque el estado no sea 2xx")
        @CsvFileSource(resources = "/cdu16/cliente-http-antecedentes-respuestas.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void interpretaRespuestaAntecedentes(String caso, int estado, boolean correcto,
                String mensaje, String antecedentes, String historial) {
            String cuerpo = "{\"correcto\":" + correcto + ",\"mensaje\":\"" + mensaje
                    + "\",\"antecedentes\":" + jsonTexto(antecedentes)
                    + ",\"historialEspecialidad\":" + jsonTexto(historial) + "}";
            ResultadoAntecedentes resultado = new ClienteInformesHttp(
                    URL, nuevoHttp(estado, cuerpo))
                    .obtenerAntecedentes("87654321B", "Radiologia");

            assertEquals(correcto, resultado.correcto());
            assertEquals(mensaje, resultado.mensaje());
            assertEquals(valorRespuesta(antecedentes), resultado.antecedentes());
            assertEquals(valorRespuesta(historial), resultado.historialEspecialidad());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HA-E02: rechaza cada parámetro nulo, vacío o blanco")
        @CsvFileSource(resources = "/cdu16/cliente-http-antecedentes-invalidos.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaAntecedenteInvalido(String caso, String dni, String especialidad) {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_ANTECEDENTES);
            assertThrows(IllegalArgumentException.class,
                    () -> new ClienteInformesHttp(URL, http)
                            .obtenerAntecedentes(valorEntrada(dni), valorEntrada(especialidad)));
            assertTrue(http.peticiones.isEmpty());
        }

        @Test
        @DisplayName("HA-E03: recorta y codifica caracteres reservados en la query")
        void codificaQuery() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_ANTECEDENTES);

            new ClienteInformesHttp(URL, http)
                    .obtenerAntecedentes(" 87654321B ", " Radiología & Medicina ");

            String query = http.peticiones.get(0).uri().getRawQuery();
            assertTrue(query.contains("dniPaciente=87654321B"));
            assertTrue(query.contains("especialidad=Radiolog%C3%ADa+%26+Medicina"));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("HC-E03: una respuesta de creación vacía se convierte en error de comunicación")
        void respuestaCreacionVacia() {
            ClienteInformesHttp cliente = new ClienteInformesHttp(URL, nuevoHttp(200, ""));

            assertThrows(ErrorComunicacionException.class,
                    () -> cliente.crearInforme(datosValidos()));
        }

        @Test
        @DisplayName("HA-E04: una respuesta de antecedentes mal formada se convierte en error")
        void respuestaAntecedentesMalFormada() {
            ClienteInformesHttp cliente = new ClienteInformesHttp(URL, nuevoHttp(200, "{"));

            assertThrows(ErrorComunicacionException.class,
                    () -> cliente.obtenerAntecedentes("87654321B", "Radiologia"));
        }

        @Test
        @DisplayName("HC-E05: traduce un fallo de red y conserva la causa")
        void falloDeRed() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_CREACION);
            IOException causa = new IOException("red desconectada");
            http.falloRed = causa;

            ErrorComunicacionException resultado = assertThrows(
                    ErrorComunicacionException.class,
                    () -> new ClienteInformesHttp(URL, http).crearInforme(datosValidos()));

            assertEquals(causa, resultado.getCause());
        }

        @Test
        @DisplayName("HA-E04: traduce un fallo de red al obtener antecedentes")
        void falloDeRedAntecedentes() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_ANTECEDENTES);
            IOException causa = new IOException("red desconectada");
            http.falloRed = causa;

            ErrorComunicacionException resultado = assertThrows(
                    ErrorComunicacionException.class,
                    () -> new ClienteInformesHttp(URL, http)
                            .obtenerAntecedentes("87654321B", "Radiologia"));

            assertEquals(causa, resultado.getCause());
        }

        @Test
        @DisplayName("HC-E05: restaura el estado de interrupción")
        void interrupcionRestauraFlag() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_CREACION);
            http.interrupcion = new InterruptedException("interrumpida");
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteInformesHttp(URL, http).crearInforme(datosValidos()));
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                assertTrue(Thread.interrupted());
            }
        }

        @Test
        @DisplayName("HA-E04: restaura el estado de interrupción al obtener antecedentes")
        void interrupcionAntecedentesRestauraFlag() {
            HttpClientFalso http = nuevoHttp(200, RESPUESTA_ANTECEDENTES);
            http.interrupcion = new InterruptedException("interrumpida");
            try {
                assertThrows(ErrorComunicacionException.class,
                        () -> new ClienteInformesHttp(URL, http)
                                .obtenerAntecedentes("87654321B", "Radiologia"));
                assertTrue(Thread.currentThread().isInterrupted());
            } finally {
                assertTrue(Thread.interrupted());
            }
        }

        @Test
        @DisplayName("HC-E02: null se serializa y se envía sin validación local")
        void enviaDatosNulos() {
            HttpClientFalso http = nuevoHttp(400,
                    "{\"correcto\":false,\"mensaje\":\"Datos obligatorios\",\"informe\":null}");

            ResultadoCreacionInforme resultado =
                    new ClienteInformesHttp(URL, http).crearInforme(null);

            assertFalse(resultado.correcto());
            assertEquals("null", http.cuerpos.get(0));
        }
    }

    private static HttpClientFalso nuevoHttp(int estado, String cuerpo) {
        HttpClientFalso http = new HttpClientFalso();
        http.codigo = estado;
        http.cuerpo = cuerpo;
        return http;
    }

    private static DatosCreacionInforme datosValidos() {
        return new DatosCreacionInforme("12345678A", "87654321B", "Radiologia",
                "Motivo", "Consulta", "Diagnostico", "Pruebas", "Tratamiento",
                false, LocalDate.of(2025, 3, 1), "Anamnesis", "Antecedentes", "Historial");
    }

    private static String valor(String validez, String valido) {
        return "V".equals(validez) ? valido : " ";
    }

    private static String valorEntrada(String valor) {
        return switch (valor) {
            case "NULL" -> null;
            case "EMPTY" -> "";
            case "SPACE" -> " ";
            case "VALID" -> "87654321B";
            case "SPECIALTY" -> "Radiologia";
            default -> throw new IllegalArgumentException("Valor desconocido: " + valor);
        };
    }

    private static String jsonTexto(String valor) {
        return "NULL".equals(valor) ? "null" : "\"" + valor + "\"";
    }

    private static String valorRespuesta(String valor) {
        return "NULL".equals(valor) ? null : valor;
    }
}
