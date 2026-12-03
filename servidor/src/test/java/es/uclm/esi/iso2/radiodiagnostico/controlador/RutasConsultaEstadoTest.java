package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConsultaEstadoImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import io.javalin.Javalin;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba la API REST del CdU14 de extremo a extremo, con el servidor arrancado en un puerto libre.
 * Son los casos de integración RT del apartado 6.6 de docs/testing/CdU14-diseno-pruebas.md.
 * Todos los datos son ficticios (RGPD).
 */
@DisplayName("CdU14 · RutasConsultaEstado")
class RutasConsultaEstadoTest {

    private static final String MAL_FORMADA = "La petición de consulta no tiene un formato válido.";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private Javalin app;

    @AfterEach
    void pararServidor() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    @DisplayName("RT-01: solicitudes del médico")
    void solicitudesDelMedico() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/medicos/00000001R/solicitudes"), 200, true);

        assertEquals(List.of("REP-1-2", "REP-1-1", "REP-2-1"), ids(cuerpo.get("solicitudes")));
    }

    @Test
    @DisplayName("RT-CdU12/15-01: solicitudes diagnósticas propias en la consulta del CdU14")
    void solicitudesDiagnosticasDelMedico() throws Exception {
        arrancar(false, true);

        JsonNode cuerpo = comprobar(get("/medicos/00000001R/solicitudes"), 200, true);
        JsonNode diagnostica = cuerpo.get("solicitudes").get(3);

        assertEquals("SOL-DIAG-1", diagnostica.get("id").asText());
        assertEquals("DIAGNOSTICA", diagnostica.get("origen").asText());
        assertEquals("PAC-1", diagnostica.get("dniPaciente").asText());
        assertEquals("PENDIENTE", diagnostica.get("estado").asText());
        assertEquals(true, diagnostica.get("fechaPrevista").isNull());
        assertEquals(true, diagnostica.get("idSeguimiento").isNull());
    }

    @Test
    @DisplayName("RT-02: estado en minúsculas (SU-10)")
    void estadoEnMinusculas() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/medicos/00000001R/solicitudes?estado=pendiente"), 200, true);

        assertEquals(List.of("REP-1-1", "REP-2-1"), ids(cuerpo.get("solicitudes")));
    }

    @Test
    @DisplayName("RT-03: estado que no existe")
    void estadoQueNoExiste() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/medicos/00000001R/solicitudes?estado=EN_CURSO"), 400, false);

        assertEquals(MAL_FORMADA, cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-04: el DNI no es de un médico")
    void noEsMedico() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/medicos/12345678Z/solicitudes"), 400, false);

        assertEquals("Solo un médico puede consultar el estado de sus solicitudes.", cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-05: DNI en blanco")
    void dniEnBlanco() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/medicos/%20/solicitudes"), 400, false);

        assertEquals("El campo dniMedico es obligatorio.", cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-06: el repositorio de solicitudes falla")
    void falloDelRepositorioDeSolicitudes() throws Exception {
        arrancar(true);

        JsonNode cuerpo = comprobar(get("/medicos/00000001R/solicitudes"), 500, false);

        assertEquals(ControladorConsultaEstado.ERROR_SOLICITUDES, cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-07: agenda de dos días")
    void agendaDeDosDias() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/agenda?desde=2026-12-01&hasta=2026-12-02"), 200, true);

        assertEquals(List.of("A2", "A5", "A6"), ids(cuerpo.get("citas")));
    }

    @Test
    @DisplayName("RT-08: fecha imposible en la URL")
    void fechaImposible() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/agenda?desde=2027-02-31&hasta=2027-03-01"), 400, false);

        assertEquals(MAL_FORMADA, cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-09: sin parámetros")
    void sinParametros() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/agenda"), 400, false);

        assertEquals("El campo desde es obligatorio.", cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-10: fechas invertidas")
    void fechasInvertidas() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/agenda?desde=2026-12-02&hasta=2026-12-01"), 400, false);

        assertEquals("La fecha hasta debe ser igual o posterior a la fecha desde.", cuerpo.get("mensaje").asText());
    }

    @Test
    @DisplayName("RT-11: años de 5 cifras")
    void aniosDeCincoCifras() throws Exception {
        arrancar(false);

        JsonNode cuerpo = comprobar(get("/agenda?desde=%2B10000-01-01&hasta=%2B10000-01-02"), 200, true);

        assertEquals(List.of(), ids(cuerpo.get("citas")));
    }

    @Test
    @DisplayName("RT-12: el repositorio de citas falla")
    void falloDelRepositorioDeCitas() throws Exception {
        arrancar(true);

        JsonNode cuerpo = comprobar(get("/agenda?desde=2026-12-01&hasta=2026-12-01"), 500, false);

        assertEquals(ControladorConsultaEstado.ERROR_AGENDA, cuerpo.get("mensaje").asText());
    }

    /** Datos de los apartados 4.1 y 4.2 (solo los necesarios), o repositorios que fallan. */
    private void arrancar(boolean fallan) {
        arrancar(fallan, false);
    }

    private void arrancar(boolean fallan, boolean conSolicitudDiagnostica) {
        SolicitudSeguimientoRepositorioEnMemoria seguimientos = fallan
                ? new SolicitudSeguimientoRepositorioEnMemoria() {
                    @Override
                    public List<SolicitudSeguimiento> buscarPorMedico(String dniMedico) {
                        throw new IllegalStateException("detalle interno");
                    }
                }
                : new SolicitudSeguimientoRepositorioEnMemoria();
        CitaRepositorioEnMemoria citas = fallan
                ? new CitaRepositorioEnMemoria() {
                    @Override
                    public List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta) {
                        throw new IllegalStateException("detalle interno");
                    }
                }
                : new CitaRepositorioEnMemoria();
        SolicitudRepositorioEnMemoria diagnosticas = new SolicitudRepositorioEnMemoria();
        if (conSolicitudDiagnostica) {
            diagnosticas.guardar(new SolicitudPrueba("SOL-DIAG-1", "PAC-1", "00000001R", "TAC",
                    PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
            diagnosticas.guardar(new SolicitudPrueba("SOL-DIAG-2", "PAC-2", "00000002W", "RX",
                    PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
        }
        seguimientos.guardar(seguimiento("SEG-1", "FICTICIO-001", List.of(
                new RepeticionSeguimiento("REP-1-1", "SEG-1", 2, LocalDate.of(2026, 12, 15),
                        EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                new RepeticionSeguimiento("REP-1-2", "SEG-1", 1, LocalDate.of(2026, 11, 20),
                        EstadoRepeticionSeguimiento.CITADA))));
        seguimientos.guardar(seguimiento("SEG-2", "FICTICIO-002", List.of(
                new RepeticionSeguimiento("REP-2-1", "SEG-2", 1, LocalDate.of(2026, 12, 15),
                        EstadoRepeticionSeguimiento.PENDIENTE_CITA))));
        citas.guardar(cita("A6", LocalDateTime.of(2026, 12, 2, 0, 0), EstadoCita.ASIGNADA));
        citas.guardar(cita("A2", LocalDateTime.of(2026, 12, 1, 8, 0), EstadoCita.ASIGNADA));
        citas.guardar(cita("A3", LocalDateTime.of(2026, 12, 1, 10, 0), EstadoCita.CANCELADA));
        citas.guardar(cita("A5", LocalDateTime.of(2026, 12, 1, 19, 30), EstadoCita.CONFIRMADA));
        app = Servidor.crear(new RutasConsultaEstado(new ControladorConsultaEstado(
                new ServicioConsultaEstadoImpl(seguimientos, diagnosticas, citas,
                        new RegistroMedicosSimulado()))));
        app.start(0);
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode comprobar(HttpResponse<String> respuesta, int codigo, boolean correcto) throws Exception {
        assertEquals(codigo, respuesta.statusCode(), respuesta.body());
        JsonNode cuerpo = json.readTree(respuesta.body());
        assertEquals(correcto, cuerpo.get("correcto").asBoolean(), respuesta.body());
        return cuerpo;
    }

    private static List<String> ids(JsonNode lista) {
        List<String> ids = new ArrayList<>();
        lista.forEach(elemento -> ids.add(elemento.get("id").asText()));
        return ids;
    }

    private static SolicitudSeguimiento seguimiento(String id, String paciente,
                                                    List<RepeticionSeguimiento> repeticiones) {
        return new SolicitudSeguimiento(id, paciente, "00000001R", "Ecografía", "Control ficticio",
                "Justificación ficticia", PrioridadSolicitud.ORDINARIO,
                new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES), LocalDate.of(2026, 11, 1),
                repeticiones.size(), null, repeticiones);
    }

    private static Cita cita(String id, LocalDateTime fechaHora, EstadoCita estado) {
        return new Cita(id, "SOL-" + id, "FICTICIO-001", "Radiografía", fechaHora, "SALA-RX-1", estado);
    }
}
