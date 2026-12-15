package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteConDatosAsociadosException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientesImpl;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · RutasPacientes DELETE")
class RutasPacientesCdU24Test {

    private static final String DNI = "12345678Z";
    private static final Paciente PACIENTE =
            new Paciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    private final HttpClient http = HttpClient.newHttpClient();
    private PacienteRepositorioEnMemoria repositorio;
    private Javalin app;

    @AfterEach
    void pararServidor() {
        if (app != null) {
            app.stop();
        }
    }

    @Nested
    @DisplayName("RP · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RP-EU-01 a RP-EU-02 · DELETE éxito y no encontrado")
        @CsvFileSource(resources = "/cdu24/ruta-baja.csv", numLinesToSkip = 1)
        void bajaEachUse(String id, String dni, boolean existe, int status, boolean eliminado)
                throws IOException, InterruptedException {
            repositorio = new PacienteRepositorioEnMemoria();
            if (existe) {
                repositorio.guardar(PACIENTE);
            }
            arrancar(new ServicioPacientesImpl(repositorio));

            HttpResponse<String> respuesta = enviarBaja(dni);

            assertEquals(status, respuesta.statusCode(), id);
            assertEquals(eliminado, respuesta.body().contains("\"correcto\":true"), id);
            assertEquals(existe && !eliminado,
                    repositorio.buscarPorDni(DNI).isPresent(), id);
            if (!eliminado) {
                assertTrue(respuesta.body().contains("\"correcto\":false"), id);
                assertTrue(respuesta.body().contains("No existe ningún paciente"), id);
            }
        }

        @Test
        @DisplayName("RP-EU-04 · los datos asociados se traducen a HTTP 400")
        void datosAsociados() throws Exception {
            repositorio = new RepositorioConError(new PacienteConDatosAsociadosException(
                    "No se ha podido dar de baja al paciente porque tiene datos asociados.",
                    new SQLException("foreign key")));
            repositorio.guardar(PACIENTE);
            arrancar(new ServicioPacientesImpl(repositorio));

            HttpResponse<String> respuesta = enviarBaja(DNI);

            assertEquals(400, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":false"));
            assertTrue(respuesta.body().contains("datos asociados"));
            assertFalse(repositorio.buscarPorDni(DNI).isEmpty());
        }

        @Test
        @DisplayName("RP-EU-05 · fallo de persistencia devuelve mensaje genérico")
        void falloPersistencia() throws Exception {
            repositorio = new RepositorioConError(new IllegalStateException("detalle interno"));
            repositorio.guardar(PACIENTE);
            arrancar(new ServicioPacientesImpl(repositorio));

            HttpResponse<String> respuesta = enviarBaja(DNI);

            assertEquals(400, respuesta.statusCode());
            assertTrue(respuesta.body().contains(
                    "No se ha podido dar de baja al paciente. Inténtelo de nuevo más tarde."));
            assertFalse(respuesta.body().contains("detalle interno"));
            assertFalse(repositorio.buscarPorDni(DNI).isEmpty());
        }
    }

    @Nested
    @DisplayName("RP · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("RP-EU-03 · DNI de formato atípico no elimina un paciente")
        void dniAtipico() throws Exception {
            repositorio = new PacienteRepositorioEnMemoria();
            repositorio.guardar(PACIENTE);
            arrancar(new ServicioPacientesImpl(repositorio));

            HttpResponse<String> respuesta = enviarBaja("X");

            assertEquals(400, respuesta.statusCode());
            assertTrue(respuesta.body().contains("\"correcto\":false"));
            assertFalse(repositorio.buscarPorDni(DNI).isEmpty());
        }
    }

    private void arrancar(es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientes servicio) {
        app = Servidor.crear(servicio).start(0);
    }

    private HttpResponse<String> enviarBaja(String dni) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + app.port() + "/pacientes/" + dni))
                .DELETE()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static final class RepositorioConError extends PacienteRepositorioEnMemoria {
        private final RuntimeException error;

        private RepositorioConError(RuntimeException error) {
            this.error = error;
        }

        @Override
        public boolean eliminar(String dni) {
            throw error;
        }
    }
}
