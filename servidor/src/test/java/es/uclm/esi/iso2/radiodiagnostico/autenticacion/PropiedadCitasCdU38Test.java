package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAutenticacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCambioCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConfirmacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfirmacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasConfirmacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PropiedadCitasCdU38Test {
    private static final String DNI_A = "12345678Z";
    private static final String DNI_B = "87654321X";

    private Javalin app;
    private CitaRepositorioEnMemoria citas;
    private SolicitudCambioCitaRepositorioEnMemoria cambios;
    private HttpClient paciente;
    private HttpClient sinSesion;

    @BeforeEach
    void iniciar() throws Exception {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);
        citas = new CitaRepositorioEnMemoria();
        cambios = new SolicitudCambioCitaRepositorioEnMemoria();
        citas.guardar(cita("CONF-A", DNI_A));
        citas.guardar(cita("CONF-B", DNI_B));
        citas.guardar(cita("CANC-A", DNI_A));
        citas.guardar(cita("CANC-B", DNI_B));
        citas.guardar(cita("CAM-A", DNI_A));
        citas.guardar(cita("CAM-B", DNI_B));

        HashContrasenas hashes = new HashContrasenas(100_000);
        String salt = hashes.nuevoSalt();
        char[] clave = "clave-segura".toCharArray();
        Cuenta cuenta = new Cuenta("paciente-a", hashes.calcular(clave, salt), salt,
                DNI_A, Rol.PACIENTE, true);
        java.util.Arrays.fill(clave, '\0');
        CuentaRepositorio cuentas = new CuentaRepositorio() {
            @Override public Optional<Cuenta> buscar(String id) {
                return "paciente-a".equals(id) ? Optional.of(cuenta) : Optional.empty();
            }
            @Override public void guardarSiNoExiste(Cuenta c) {
                throw new UnsupportedOperationException();
            }
        };

        GestorSesiones sesiones = new GestorSesiones(reloj);
        var roles = new ServicioRolesImpl(new RolRepositorioEnMemoria());
        ObjectMapper json = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        app = Javalin.create(config -> config.jsonMapper(new JavalinJackson(json, false)));
        new RutasAutenticacion(new ServicioAutenticacionImpl(cuentas, new HashContrasenas(100_000)),
                sesiones, roles).registrar(app);

        SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
        var confirmacion = new ServicioConfirmacionCitasImpl(citas, reloj);
        var cancelacion = new ServicioCancelacionCitasImpl(citas, solicitudes,
                new CancelacionRepositorioEnMemoria(), reloj);
        var cancelacionPaciente = new ServicioCancelacionCitasPacienteImpl(citas, cancelacion);
        var cambio = new ServicioCambioCitasImpl(citas, cambios, reloj);
        new RutasConfirmacionCitas(new ControladorConfirmacionCitas(confirmacion)).registrar(app);
        new RutasCancelacionCitasPaciente(new ControladorCancelacionCitasPaciente(cancelacionPaciente)).registrar(app);
        new RutasCambioCitas(new ControladorCambioCitas(cambio)).registrar(app);
        app.start(0);

        CookieManager jar = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        paciente = HttpClient.newBuilder().cookieHandler(jar).build();
        sinSesion = HttpClient.newHttpClient();
        login();
    }

    @AfterEach
    void cerrar() {
        if (app != null) app.stop();
    }

    @Test
    void confirmacionPropiaYSuplantacionNoAlteranCitas() throws Exception {
        assertEquals(200, enviar("CONF-A", "/confirmacion", DNI_A, null).statusCode());
        assertEquals(EstadoCita.CONFIRMADA, citas.buscarPorId("CONF-A").orElseThrow().estado());

        HttpResponse<String> confAjena = enviar("CONF-B", "/confirmacion", DNI_A, null);
        assertEquals(400, confAjena.statusCode(), confAjena.body());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CONF-B").orElseThrow().estado());

        HttpResponse<String> confSuplantada = enviar("CONF-B", "/confirmacion", DNI_B, null);
        assertEquals(403, confSuplantada.statusCode(), confSuplantada.body());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CONF-B").orElseThrow().estado());
    }

    @Test
    void cancelacionPropiaYSuplantacionNoAlteranCitas() throws Exception {
        assertEquals(200, enviar("CANC-A", "/cancelacion-paciente", DNI_A,
                "{\"motivo\":\"No puedo acudir\"}").statusCode());
        assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CANC-A").orElseThrow().estado());

        HttpResponse<String> cancAjena = enviar("CANC-B", "/cancelacion-paciente", DNI_A,
                "{\"motivo\":\"No puedo acudir\"}");
        assertEquals(400, cancAjena.statusCode(), cancAjena.body());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CANC-B").orElseThrow().estado());

        HttpResponse<String> cancSuplantada = enviar("CANC-B", "/cancelacion-paciente", DNI_B,
                "{\"motivo\":\"No puedo acudir\"}");
        assertEquals(403, cancSuplantada.statusCode(), cancSuplantada.body());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CANC-B").orElseThrow().estado());
    }

    @Test
    void cambioPropioYSuplantacionNoAlteranCitas() throws Exception {
        String propio = "{\"dniPaciente\":\"" + DNI_A
                + "\",\"fechaHoraPropuesta\":\"2099-01-02T10:30:00\",\"motivo\":\"Nueva hora\"}";
        HttpResponse<String> cambioPropio = enviar("CAM-A", "/cambios", null, propio);
        assertEquals(201, cambioPropio.statusCode(), cambioPropio.body());
        assertEquals(1, cambios.buscarPorCita("CAM-A").size());

        String ajeno = "{\"dniPaciente\":\"" + DNI_B
                + "\",\"fechaHoraPropuesta\":\"2099-01-02T10:30:00\",\"motivo\":\"Nueva hora\"}";
        assertEquals(403, enviar("CAM-B", "/cambios", null, ajeno).statusCode());
        assertTrue(cambios.buscarPorCita("CAM-B").isEmpty());
    }

    @Test
    void usuarioSinSesionNoPuedeOperar() throws Exception {
        HttpResponse<String> respuesta = sinSesion.send(HttpRequest.newBuilder(
                URI.create(base() + "/citas/CONF-B/confirmacion"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"dniPaciente\":\"" + DNI_B + "\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(401, respuesta.statusCode());
        assertEquals(EstadoCita.ASIGNADA, citas.buscarPorId("CONF-B").orElseThrow().estado());
    }

    private Cita cita(String id, String dni) {
        return new Cita(id, "SOL-" + id, dni, "Radiografía",
                LocalDateTime.of(2099, 1, 1, 9, 30), "SALA-1", EstadoCita.ASIGNADA);
    }

    private void login() throws Exception {
        HttpResponse<String> respuesta = paciente.send(HttpRequest.newBuilder(URI.create(base() + "/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"identificador\":\"paciente-a\",\"contrasena\":\"clave-segura\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, respuesta.statusCode());
    }

    private HttpResponse<String> enviar(String cita, String sufijo, String dniIgnorado, String cuerpoExtra) throws Exception {
        String cuerpo;
        if (cuerpoExtra != null) {
            if (sufijo.equals("/cancelacion-paciente") && dniIgnorado != null) {
                cuerpo = "{\"dniPaciente\":\"" + dniIgnorado + "\",\"motivo\":\"No puedo acudir\"}";
            } else {
                cuerpo = cuerpoExtra;
            }
        } else {
            cuerpo = "{\"dniPaciente\":\"" + dniIgnorado + "\"}";
        }
        return paciente.send(HttpRequest.newBuilder(URI.create(base() + "/citas/" + cita + sufijo))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private String base() {
        return "http://localhost:" + app.port();
    }
}
