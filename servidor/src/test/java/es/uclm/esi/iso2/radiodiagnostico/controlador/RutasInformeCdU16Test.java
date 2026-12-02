package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosInformeInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.mockito.Mockito;

class RutasInformeCdU16Test {

    private final HttpClient http = HttpClient.newHttpClient();
    private ControladorInforme controlador;
    private Javalin app;

    @BeforeEach
    void arrancarServidorDePrueba() {
        controlador = Mockito.mock(ControladorInforme.class);
        app = Servidor.crear(new RutasInforme(controlador)).start(0);
    }

    @AfterEach
    void pararServidorDePrueba() {
        if (app != null) {
            app.stop();
        }
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("RI-E01: acepta una creación válida y responde 201")
        void creaInformeValido() throws Exception {
            when(controlador.crearInforme(any(Informe.class)))
                    .thenReturn(informe().conId(8));

            HttpResponse<String> respuesta = post(jsonValido());

            assertEquals(201, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":true"));
            assertTrue(respuesta.body().contains("\"id\":8"));
            verify(controlador).crearInforme(Mockito.argThat(dato ->
                    "87654321B".equals(dato.dniPaciente())
                            && "Radiologia".equals(dato.especialidad())
                            && "Consulta".equals(dato.consultaActual())));
        }

        @Test
        @DisplayName("RI-E05/06: usa DNI anidado y normaliza campos opcionales")
        void usaDniAnidadoYNormalizaOpcionales() throws Exception {
            when(controlador.crearInforme(any(Informe.class)))
                    .thenReturn(informe().conId(9));
            String cuerpo = "{\"dniPaciente\":null,\"paciente\":{\"dni\":\" 87654321B \"},"
                    + "\"dniMedico\":\" 12345678A \",\"especialidad\":\" Radiologia \","
                    + "\"consultaActual\":\" Consulta \",\"diagnostico\":\" Diagnostico \","
                    + "\"motivoConsulta\":null,\"antecedentes\":null,"
                    + "\"historialEspecialidad\":\" H \",\"fecha\":\"2025-03-01\","
                    + "\"alta\":null}";

            HttpResponse<String> respuesta = post(cuerpo);

            assertEquals(201, respuesta.statusCode());
            verify(controlador).crearInforme(Mockito.argThat(dato ->
                    "87654321B".equals(dato.dniPaciente())
                            && "12345678A".equals(dato.dniMedico())
                            && "".equals(dato.motivoConsulta())
                            && "".equals(dato.antecedentes())
                            && "H".equals(dato.historialEspecialidad())
                            && !dato.alta()));
        }

        @Test
        @DisplayName("RI-E09: resultado nulo del controlador se serializa con HTTP 201")
        void creaRespuestaConInformeNulo() throws Exception {
            when(controlador.crearInforme(any(Informe.class))).thenReturn(null);

            HttpResponse<String> respuesta = post(jsonValido());

            assertEquals(201, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":true"));
            assertTrue(respuesta.body().contains("\"informe\":null"));
        }

        @Test
        @DisplayName("RA-E02: devuelve antecedentes en una respuesta 200")
        void obtieneAntecedentesValidos() throws Exception {
            when(controlador.obtenerAntecedentes(any(Informe.class)))
                    .thenReturn(informe().conAntecedentes("A", "H"));

            HttpResponse<String> respuesta = get(
                    RutasInforme.RUTA_ANTECEDENTES
                            + "?dniPaciente=87654321B&especialidad=Radiologia");

            assertEquals(200, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"antecedentes\":\"A\""));
            assertTrue(respuesta.body().contains("\"historialEspecialidad\":\"H\""));
            verify(controlador).obtenerAntecedentes(Mockito.argThat(dato ->
                    "87654321B".equals(dato.dniPaciente())
                            && "Radiologia".equals(dato.especialidad())));
        }

        @Test
        @DisplayName("RA-E05: resultado nulo del controlador produce error HTTP 500")
        void antecedentesNulosProducenErrorDelServidor() throws Exception {
            when(controlador.obtenerAntecedentes(any(Informe.class))).thenReturn(null);

            HttpResponse<String> respuesta = get(
                    RutasInforme.RUTA_ANTECEDENTES
                            + "?dniPaciente=87654321B&especialidad=Radiologia");

            assertEquals(500, respuesta.statusCode());
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RI-PW: combina variables requeridas para crear")
        @CsvFileSource(resources = "/cdu16/servicio-crear-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void crearInformePairwise(String caso, String dni, String especialidad,
                String consulta, String diagnostico, String fecha, String archivado,
                String esperado) throws Exception {
            when(controlador.crearInforme(any(Informe.class)))
                    .thenReturn(informe().conId(8));
            if ("FALLA".equals(archivado)) {
                doThrow(new HistorialClinicoNoDisponibleException("caido"))
                        .when(controlador).crearInforme(any(Informe.class));
            }

            HttpResponse<String> respuesta = post(jsonDesdeFlags(
                    dni, especialidad, consulta, diagnostico, fecha));

            if ("OK".equals(esperado)) {
                assertEquals(201, respuesta.statusCode());
                verify(controlador).crearInforme(any(Informe.class));
            } else {
                assertEquals(400, respuesta.statusCode());
                verifyNoInteractions(controlador);
            }
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RI-E03: cada dato obligatorio ausente produce 400")
        @CsvFileSource(resources = "/cdu16/rutas-creacion-invalida.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaDatoObligatorio(String caso, String campo, String valor)
                throws Exception {
            HttpResponse<String> respuesta = post(jsonConCampo(campo, valor));

            assertEquals(400, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":false"));
            verifyNoInteractions(controlador);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RA-E01: DNI o especialidad ausente producen 400")
        @CsvFileSource(resources = "/cdu16/rutas-antecedentes-invalidos.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaParametroAntecedentes(String caso, String dni, String especialidad)
                throws Exception {
            String query = parametro("dniPaciente", dni)
                    + "&" + parametro("especialidad", especialidad);
            HttpResponse<String> respuesta =
                    get(RutasInforme.RUTA_ANTECEDENTES + "?" + query);

            assertEquals(400, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":false"));
            verifyNoInteractions(controlador);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RI-E07/08 y RA-E03/04: traduce errores de dominio")
        @CsvFileSource(resources = "/cdu16/rutas-excepciones.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void traduceExcepciones(String caso, String operacion, String tipo,
                int estadoEsperado) throws Exception {
            RuntimeException fallo = switch (tipo) {
                case "DATOS" -> new DatosInformeInvalidosException("datos inválidos");
                case "DNI" -> new DniPacienteInvalidoException("dni inválido");
                case "ILLEGAL_STATE" -> new IllegalStateException("sin historial");
                default -> new HistorialClinicoNoDisponibleException("sin historial");
            };
            HttpResponse<String> respuesta;
            if ("CREAR".equals(operacion)) {
                doThrow(fallo).when(controlador).crearInforme(any(Informe.class));
                respuesta = post(jsonValido());
            } else {
                doThrow(fallo).when(controlador).obtenerAntecedentes(any(Informe.class));
                respuesta = get(RutasInforme.RUTA_ANTECEDENTES
                        + "?dniPaciente=87654321B&especialidad=Radiologia");
            }

            assertEquals(estadoEsperado, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":false"));
        }

        @Test
        @DisplayName("RI-E02: cuerpo JSON mal formado produce 400 sin invocar controlador")
        void rechazaJsonMalFormado() throws Exception {
            HttpResponse<String> respuesta = post("no-json");

            assertEquals(400, respuesta.statusCode());
            verifyNoInteractions(controlador);
        }
    }

    private HttpResponse<String> post(String cuerpo) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + RutasInforme.RUTA_INFORMES))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + ruta))
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String jsonValido() {
        return "{\"dniPaciente\":\"87654321B\",\"dniMedico\":\"12345678A\","
                + "\"especialidad\":\"Radiologia\",\"consultaActual\":\"Consulta\","
                + "\"diagnostico\":\"Diagnostico\",\"fecha\":\"2025-03-01\"}";
    }

    private static String jsonDesdeFlags(String dni, String especialidad,
            String consulta, String diagnostico, String fecha) {
        return "{\"dniPaciente\":" + jsonValor(dni, "\"87654321B\"")
                + ",\"especialidad\":" + jsonValor(especialidad, "\"Radiologia\"")
                + ",\"consultaActual\":" + jsonValor(consulta, "\"Consulta\"")
                + ",\"diagnostico\":" + jsonValor(diagnostico, "\"Diagnostico\"")
                + ",\"fecha\":" + ("V".equals(fecha) ? "\"2025-03-01\"" : "null") + "}";
    }

    private static String jsonConCampo(String campo, String valor) {
        String base = jsonValido();
        String propiedad = switch (campo) {
            case "dniPaciente" -> "\"dniPaciente\":\"87654321B\"";
            case "especialidad" -> "\"especialidad\":\"Radiologia\"";
            case "consultaActual" -> "\"consultaActual\":\"Consulta\"";
            case "diagnostico" -> "\"diagnostico\":\"Diagnostico\"";
            case "fecha" -> "\"fecha\":\"2025-03-01\"";
            default -> throw new IllegalArgumentException("Campo desconocido: " + campo);
        };
        String reemplazo = jsonValor(valor, propiedad.substring(
                propiedad.indexOf(':') + 1));
        return base.replace(propiedad, "\"" + campo + "\":" + reemplazo);
    }

    private static String jsonValor(String valor, String valido) {
        return switch (valor) {
            case "NULL" -> "null";
            case "EMPTY" -> "\"\"";
            case "SPACE" -> "\" \"";
            case "INVALID_DATE" -> "\"31/02/2025\"";
            case "I" -> "\" \"";
            case "V" -> valido;
            default -> throw new IllegalArgumentException("Valor desconocido: " + valor);
        };
    }

    private static String parametro(String nombre, String valor) {
        return switch (valor) {
            case "NULL" -> "";
            case "EMPTY" -> nombre + "=";
            case "SPACE" -> nombre + "=%20";
            case "VALID" -> nombre + "=87654321B";
            case "SPECIALTY" -> nombre + "=Radiologia";
            default -> throw new IllegalArgumentException("Parámetro desconocido: " + valor);
        };
    }

    private static Informe informe() {
        return new Informe("12345678A", "87654321B", "Radiologia", "Motivo",
                "Consulta", "Diagnostico", "", "", false,
                LocalDate.of(2025, 3, 1), "");
    }
}
