package es.uclm.esi.iso2.radiodiagnostico.rol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU34, unidad HR ({@link ClienteRolesHttp}), con un {@code HttpClient} falso sin red.
 * Diseño: docs/testing/CdU34-diseno-pruebas.md.
 */
@DisplayName("CdU34 · ClienteRolesHttp")
class ClienteRolesHttpCdU34Test {

    private static final String URL = "http://servidor:7070";
    private static final String CUERPO_OK = "{\"correcto\":true,\"mensaje\":\"Hecho.\","
            + "\"roles\":[{\"rol\":\"MEDICO\",\"nombre\":\"Médico\",\"permisos\":[\"CONSULTAR_CITAS\"]}],"
            + "\"permisos\":[{\"codigo\":\"CONSULTAR_CITAS\",\"descripcion\":\"Consultar sus citas\"}],"
            + "\"otroCampo\":1}";
    private static final RolPermisos MEDICO = new RolPermisos("MEDICO", "Médico", List.of("CONSULTAR_CITAS"));

    private final HttpClientFalsoCdU34 http = new HttpClientFalsoCdU34();
    private final ClienteRolesHttp cliente = new ClienteRolesHttp(URL, http);

    @AfterEach
    void limpiarInterrupcion() {
        Thread.interrupted();
    }

    @Nested
    @DisplayName("HR · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HR-EU-01 a HR-EU-03: cada operación usa su método y su ruta")
        @CsvSource(delimiter = '|', value = {
                "HR-EU-01 | CONSULTAR | GET | /roles | ''",
                "HR-EU-02 | CONFIGURAR | PUT | /roles/MEDICO/permisos | '{\"permisos\":[\"CONSULTAR_CITAS\",\"AUDITAR_ACCESOS\"]}'",
                "HR-EU-03 | RESTABLECER | DELETE | /roles/MEDICO/permisos | ''"})
        void metodoRutaYCuerpo(String id, String operacion, String metodo, String ruta, String cuerpo) {
            http.cuerpo = CUERPO_OK;

            ResultadoRoles resultado = ejecutar(operacion, "MEDICO");

            assertEquals(metodo, http.peticiones.get(0).method(), id);
            assertEquals(URL + ruta, http.peticiones.get(0).uri().toString(), id);
            assertEquals(cuerpo, http.cuerpos.get(0), id);
            assertTrue(resultado.correcto(), id);
            assertEquals(List.of(MEDICO), resultado.roles(), id);
            assertEquals(List.of(new PermisoDisponible("CONSULTAR_CITAS", "Consultar sus citas")),
                    resultado.permisos(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HR-EU-04 a HR-EU-07: los errores del servidor llegan como resultado, no como excepción")
        @CsvSource({"HR-EU-04, 400", "HR-EU-05, 404", "HR-EU-06, 409", "HR-EU-07, 500"})
        void erroresDelServidor(String id, int codigo) {
            http.codigo = codigo;
            http.cuerpo = "{\"correcto\":false,\"mensaje\":\"No se pudo.\",\"roles\":[],\"permisos\":[]}";

            ResultadoRoles resultado = cliente.configurar("MEDICO", List.of());

            assertFalse(resultado.correcto(), id);
            assertEquals("No se pudo.", resultado.mensaje(), id);
        }

        @Test
        @DisplayName("HR-EU-08: listas que faltan en la respuesta se leen como vacías")
        void listasQueFaltan() {
            http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Hecho.\"}";

            ResultadoRoles resultado = cliente.consultar();

            assertEquals(List.of(), resultado.roles());
            assertEquals(List.of(), resultado.permisos());
        }
    }

    @Nested
    @DisplayName("HR · Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("HR-CE-01 a HR-CE-03: el rol se codifica y no puede salirse de /roles/")
        @CsvSource(delimiter = '|', value = {
                "HR-CE-01 | ../pacientes | /roles/..%2Fpacientes/permisos",
                "HR-CE-02 | medico general | /roles/medico%20general/permisos",
                "HR-CE-03 | MÉDICO | /roles/M%C3%89DICO/permisos"})
        void rutaCodificada(String id, String rol, String ruta) {
            http.cuerpo = CUERPO_OK;

            cliente.restablecer(rol);

            assertEquals(URL + ruta, http.peticiones.get(0).uri().toString(), id);
        }

        @Test
        @DisplayName("HR-CE-04: se quitan las barras finales de la URL del servidor")
        void barrasFinales() {
            http.cuerpo = CUERPO_OK;

            new ClienteRolesHttp(URL + "//", http).consultar();

            assertEquals(URL + "/roles", http.peticiones.get(0).uri().toString());
        }

        @Test
        @DisplayName("HR-CE-05: rol null o permisos null no llegan a enviarse")
        void argumentosNull() {
            assertThrows(IllegalArgumentException.class, () -> cliente.configurar(null, List.of()));
            assertThrows(IllegalArgumentException.class, () -> cliente.configurar("MEDICO", null));
            assertThrows(IllegalArgumentException.class, () -> cliente.restablecer(null));
            assertTrue(http.peticiones.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("HR-CE-06 a HR-CE-08: respuesta vacía, \"null\" o que no es JSON")
        @CsvSource(delimiter = '|', value = {"HR-CE-06 | ''", "HR-CE-07 | null", "HR-CE-08 | <html>Error</html>"})
        void respuestaInvalida(String id, String cuerpo) {
            http.cuerpo = cuerpo;

            assertThrows(ErrorComunicacionException.class, cliente::consultar, id);
        }

        @Test
        @DisplayName("HR-CE-09: sin red")
        void sinRed() {
            http.falloRed = new IOException("Conexión rechazada");

            assertThrows(ErrorComunicacionException.class, cliente::consultar);
        }

        @Test
        @DisplayName("HR-CE-10: si se interrumpe, se avisa y el hilo sigue marcado como interrumpido")
        void interrupcion() {
            http.interrupcion = new InterruptedException();

            assertThrows(ErrorComunicacionException.class, () -> cliente.restablecer("MEDICO"));
            assertTrue(Thread.currentThread().isInterrupted());
        }

        @Test
        @DisplayName("HR-CE-11: URL del servidor mal escrita")
        void urlMalEscrita() {
            ClienteRolesHttp mal = new ClienteRolesHttp("servidor sin esquema", http);

            assertThrows(ErrorComunicacionException.class, mal::consultar);
            assertTrue(http.peticiones.isEmpty());
        }

        @Test
        @DisplayName("HR-CE-12: constructores sin URL o sin cliente HTTP")
        void constructores() {
            assertThrows(NullPointerException.class, () -> new ClienteRolesHttp(null, http));
            assertThrows(NullPointerException.class, () -> new ClienteRolesHttp(URL, null));
        }
    }

    private ResultadoRoles ejecutar(String operacion, String rol) {
        return switch (operacion) {
            case "CONSULTAR" -> cliente.consultar();
            case "CONFIGURAR" -> cliente.configurar(rol, List.of("CONSULTAR_CITAS", "AUDITAR_ACCESOS"));
            default -> cliente.restablecer(rol);
        };
    }
}
