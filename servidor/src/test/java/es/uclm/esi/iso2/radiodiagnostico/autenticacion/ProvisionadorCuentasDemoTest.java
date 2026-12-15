package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAutenticacion;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class ProvisionadorCuentasDemoTest {
    private static final Map<String, CredencialDemo> CREDENCIALES = Map.of(
            "demo.paciente", new CredencialDemo("CdU38-Paciente!", Rol.PACIENTE, "DEMO-PACIENTE-CDU38"),
            "demo.medico", new CredencialDemo("CdU38-Medico!", Rol.MEDICO, "00000001R"),
            "demo.administrativo", new CredencialDemo(
                    "CdU38-Administrativo!", Rol.PERSONAL_ADMINISTRATIVO, "DEMO-ADMINISTRATIVO-CDU38"),
            "demo.administrador", new CredencialDemo(
                    "CdU38-Administrador!", Rol.ADMINISTRADOR, "DEMO-ADMINISTRADOR-CDU38"));

    @Test
    void creaLasCuatroCuentasConHashSaltYRolesYPermiteIniciarSesion() {
        RepositorioMemoria repositorio = new RepositorioMemoria();
        HashContrasenas hashes = new HashContrasenas(100_000);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.provisionar(repositorio, hashes, salida(salida));

        assertEquals(4, repositorio.cuentas.size());
        assertEquals(4, repositorio.inserciones);
        ServicioAutenticacion servicio = new ServicioAutenticacionImpl(repositorio, hashes);
        for (var entrada : CREDENCIALES.entrySet()) {
            Cuenta cuenta = repositorio.cuentas.get(entrada.getKey());
            CredencialDemo credencial = entrada.getValue();
            assertNotNull(cuenta);
            assertEquals(credencial.rol(), cuenta.rol());
            assertEquals(credencial.dniFuncional(), cuenta.dniFuncional());
            assertTrue(cuenta.habilitada());
            assertNotEquals(credencial.contrasena(), cuenta.hashContrasena());
            assertNotEquals(cuenta.hashContrasena(), cuenta.sal());
            assertTrue(hashes.verificar(credencial.contrasena().toCharArray(), cuenta));
            assertEquals(cuenta.rol(), servicio.autenticar(
                    cuenta.identificador(), credencial.contrasena().toCharArray()).orElseThrow().rol());
            assertEquals(cuenta.dniFuncional(), servicio.autenticar(
                    cuenta.identificador(), credencial.contrasena().toCharArray()).orElseThrow().dniFuncional());
        }
        assertTrue(salida.toString(StandardCharsets.UTF_8).contains("creada con rol MEDICO"));
    }

    @Test
    void segundaEjecucionConservaTodasLasCuentasYComunicaQueNoSeModificaron() {
        RepositorioMemoria repositorio = new RepositorioMemoria();
        HashContrasenas hashes = new HashContrasenas(100_000);
        ProvisionadorCuentasDemo.provisionar(repositorio, hashes, salida(new ByteArrayOutputStream()));
        Map<String, Cuenta> originales = new HashMap<>(repositorio.cuentas);
        int insercionesOriginales = repositorio.inserciones;
        ByteArrayOutputStream salida = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.provisionar(repositorio, hashes, salida(salida));

        assertEquals(originales, repositorio.cuentas);
        assertEquals(insercionesOriginales, repositorio.inserciones);
        assertEquals(4, contar(salida.toString(StandardCharsets.UTF_8), "no se ha modificado"));
    }

    @Test
    void conservaUnaCuentaExistenteAunqueEsteDeshabilitadaYConOtrosDatos() {
        RepositorioMemoria repositorio = new RepositorioMemoria();
        Cuenta existente = new Cuenta("demo.paciente", "hash-existente", "sal-existente",
                "DNI-PREEXISTENTE", Rol.ADMINISTRADOR, false);
        repositorio.cuentas.put(existente.identificador(), existente);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.provisionar(repositorio, new HashContrasenas(100_000), salida(salida));

        assertSame(existente, repositorio.cuentas.get(existente.identificador()));
        assertFalse(repositorio.cuentas.get(existente.identificador()).habilitada());
        assertEquals(3, repositorio.inserciones);
        assertTrue(salida.toString(StandardCharsets.UTF_8).contains(
                "La cuenta demo.paciente ya existe; no se ha modificado."));
    }

    @Test
    void lasCuatroCuentasInicianSesionPorElEndpointReal() throws Exception {
        RepositorioMemoria repositorio = new RepositorioMemoria();
        HashContrasenas hashes = new HashContrasenas(100_000);
        ProvisionadorCuentasDemo.provisionar(repositorio, hashes, salida(new ByteArrayOutputStream()));
        var roles = new ServicioRolesImpl(new RolRepositorioEnMemoria());
        Javalin app = Javalin.create();
        new RutasAutenticacion(new ServicioAutenticacionImpl(repositorio, hashes),
                new GestorSesiones(), roles).registrar(app);
        app.start(0);
        try {
            HttpClient http = HttpClient.newHttpClient();
            String base = "http://localhost:" + app.port();
            for (var entrada : CREDENCIALES.entrySet()) {
                String json = "{\"identificador\":\"" + entrada.getKey()
                        + "\",\"contrasena\":\"" + entrada.getValue().contrasena() + "\"}";
                HttpResponse<String> respuesta = http.send(
                        HttpRequest.newBuilder(URI.create(base + "/auth/login"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(json)).build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, respuesta.statusCode(), entrada.getKey());
                assertTrue(respuesta.body().contains("\"rol\":\"" + entrada.getValue().rol() + "\""),
                        entrada.getKey());
                assertTrue(respuesta.body().contains("\"dniFuncional\":\""
                        + entrada.getValue().dniFuncional() + "\""), entrada.getKey());
            }
        } finally {
            app.stop();
        }
    }

    @Test
    void interaccionSolicitaDatosUsaUrlPredeterminadaYLiberaRecursos() throws SQLException {
        char[] contrasena = "secreto-local".toCharArray();
        ConsolaFalsa consola = new ConsolaFalsa(List.of("", "usuario-local", "DESARROLLO"), contrasena);
        Connection conexion = mock(Connection.class);
        RepositorioMemoria repositorio = new RepositorioMemoria();
        AtomicReference<String> urlRecibida = new AtomicReference<>();
        AtomicReference<String> usuarioRecibido = new AtomicReference<>();
        AtomicReference<String> passwordRecibida = new AtomicReference<>();
        ByteArrayOutputStream texto = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.ejecutar(consola,
                (url, usuario, password) -> {
                    urlRecibida.set(url);
                    usuarioRecibido.set(usuario);
                    passwordRecibida.set(new String(password));
                    return conexion;
                },
                (url, usuario, password) -> repositorio, new HashContrasenas(100_000),
                salida(texto), salida(new ByteArrayOutputStream()));

        assertEquals(ProvisionadorCuentasDemo.URL_MYSQL_PREDETERMINADA, urlRecibida.get());
        assertEquals("usuario-local", usuarioRecibido.get());
        assertEquals("secreto-local", passwordRecibida.get());
        assertEquals(4, repositorio.cuentas.size());
        assertTrue(repositorio.cerrado);
        assertArrayEquals(new char[contrasena.length], contrasena);
        verify(conexion).close();
        assertTrue(consola.prompts.get(0).contains(ProvisionadorCuentasDemo.URL_MYSQL_PREDETERMINADA));
        assertFalse(texto.toString(StandardCharsets.UTF_8).contains("secreto-local"));
    }

    @Test
    void rechazaConfirmacionDistintaSinIntentarConectar() {
        char[] contrasena = "secreto-local".toCharArray();
        ConsolaFalsa consola = new ConsolaFalsa(List.of("jdbc:mysql://localhost/db", "usuario", "desarrollo"),
                contrasena);
        AtomicBoolean conectado = new AtomicBoolean();
        AtomicBoolean creado = new AtomicBoolean();
        ByteArrayOutputStream texto = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.ejecutar(consola,
                (url, usuario, password) -> {
                    conectado.set(true);
                    return mock(Connection.class);
                },
                (url, usuario, password) -> {
                    creado.set(true);
                    return new RepositorioMemoria();
                }, new HashContrasenas(100_000), salida(texto), salida(new ByteArrayOutputStream()));

        assertFalse(conectado.get());
        assertFalse(creado.get());
        assertTrue(texto.toString(StandardCharsets.UTF_8).contains("Confirmación no válida"));
        assertArrayEquals(new char[contrasena.length], contrasena);
    }

    @Test
    void errorDeConexionNoConstruyeRepositorioNiInsertaYNoExponeCredenciales() {
        String urlSecreta = "jdbc:mysql://host-privado/db";
        String passwordSecreta = "password-privada";
        ConsolaFalsa consola = new ConsolaFalsa(List.of(urlSecreta, "usuario-privado", "DESARROLLO"),
                passwordSecreta.toCharArray());
        AtomicBoolean creado = new AtomicBoolean();
        ByteArrayOutputStream error = new ByteArrayOutputStream();

        ProvisionadorCuentasDemo.ejecutar(consola,
                (url, usuario, password) -> {
                    throw new SQLException("credenciales incorrectas");
                },
                (url, usuario, password) -> {
                    creado.set(true);
                    return new RepositorioMemoria();
                }, new HashContrasenas(100_000), salida(new ByteArrayOutputStream()), salida(error));

        String mensaje = error.toString(StandardCharsets.UTF_8);
        assertFalse(creado.get());
        assertTrue(mensaje.contains("No se pudo conectar a MySQL"));
        assertFalse(mensaje.contains(urlSecreta));
        assertFalse(mensaje.contains("usuario-privado"));
        assertFalse(mensaje.contains(passwordSecreta));
    }

    @Test
    void informaCuandoNoHayConsolaInteractiva() {
        ByteArrayOutputStream error = new ByteArrayOutputStream();
        ProvisionadorCuentasDemo.ejecutar(null,
                (url, usuario, password) -> { throw new AssertionError("No debe conectar."); },
                (url, usuario, password) -> { throw new AssertionError("No debe crear repositorio."); },
                new HashContrasenas(100_000), salida(new ByteArrayOutputStream()), salida(error));
        assertTrue(error.toString(StandardCharsets.UTF_8).contains("terminal compatible"));
    }

    @Test
    void asociacionDelMedicoUsaDniFicticioReconocidoPorElRegistroSimulado() {
        assertTrue(es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado.MEDICOS_FICTICIOS
                .contains(CREDENCIALES.get("demo.medico").dniFuncional()));
        assertFalse(CREDENCIALES.get("demo.paciente").dniFuncional().matches("\\d{8}[A-Z]"));
        assertFalse(CREDENCIALES.get("demo.administrativo").dniFuncional().matches("\\d{8}[A-Z]"));
        assertFalse(CREDENCIALES.get("demo.administrador").dniFuncional().matches("\\d{8}[A-Z]"));
    }

    private static PrintStream salida(ByteArrayOutputStream destino) {
        return new PrintStream(destino, true, StandardCharsets.UTF_8);
    }

    private static int contar(String texto, String fragmento) {
        return (texto.length() - texto.replace(fragmento, "").length()) / fragmento.length();
    }

    private record CredencialDemo(String contrasena, Rol rol, String dniFuncional) {
    }

    private static final class RepositorioMemoria implements CuentaRepositorio {
        private final Map<String, Cuenta> cuentas = new HashMap<>();
        private int inserciones;
        private boolean cerrado;

        @Override
        public Optional<Cuenta> buscar(String identificador) {
            return Optional.ofNullable(cuentas.get(identificador));
        }

        @Override
        public void guardarSiNoExiste(Cuenta cuenta) {
            inserciones++;
            cuentas.putIfAbsent(cuenta.identificador(), cuenta);
        }

        @Override
        public void close() {
            cerrado = true;
        }
    }

    private static final class ConsolaFalsa implements ProvisionadorCuentasDemo.ConsolaDesarrollo {
        private final List<String> respuestas;
        private final char[] contrasena;
        private final List<String> prompts = new ArrayList<>();
        private int siguienteRespuesta;

        private ConsolaFalsa(List<String> respuestas, char[] contrasena) {
            this.respuestas = respuestas;
            this.contrasena = contrasena;
        }

        @Override
        public String leerLinea(String prompt) {
            prompts.add(prompt);
            return respuestas.get(siguienteRespuesta++);
        }

        @Override
        public char[] leerContrasena(String prompt) {
            prompts.add(prompt);
            return contrasena;
        }
    }
}
