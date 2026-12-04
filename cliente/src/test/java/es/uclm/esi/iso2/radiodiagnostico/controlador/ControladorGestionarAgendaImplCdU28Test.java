package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarAgenda;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU28 diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades KC consultar, KG guardar, KX cerrar y KK constructor). La vista y el cliente son dobles que
 * apuntan lo que se les pide, en orden.
 */
@DisplayName("CdU28 · Controlador del cliente de gestionar agenda")
class ControladorGestionarAgendaImplCdU28Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(14, 0), "SALA-1");
    private static final List<CitaPaciente> CITAS = List.of(new CitaPaciente("CITA-1", "SOL-1", "FICTICIO-001",
            "Radiografía", LocalDateTime.of(2027, 3, 16, 10, 0), "SALA-1", "ASIGNADA"));
    private static final DatosAgendaMedico DATOS = new DatosAgendaMedico("00000001R", DIA, "09:00", "14:00", "SALA-1");

    /** Vista falsa: devuelve lo que se le indica y apunta cada llamada. */
    static final class VistaFalsa implements VistaGestionarAgenda {
        String dni = "00000001R";
        LocalDate fecha = DIA;
        DatosAgendaMedico datos = DATOS;
        boolean confirma = true;
        final List<String> llamadas = new ArrayList<>();

        @Override
        public String obtenerDniMedico() {
            return dni;
        }

        @Override
        public LocalDate obtenerFecha() {
            return fecha;
        }

        @Override
        public DatosAgendaMedico obtenerDatosAgenda() {
            return datos;
        }

        @Override
        public boolean confirmarCierre(String dniMedico, LocalDate dia) {
            llamadas.add("confirmar " + dniMedico + " " + dia);
            return confirma;
        }

        @Override
        public void mostrarAgenda(AgendaMedico agenda, List<CitaPaciente> citas) {
            llamadas.add("agenda " + agenda.sala() + " " + citas.size());
        }

        @Override
        public void limpiarAgenda() {
            llamadas.add("limpiar");
        }

        @Override
        public void mostrarExito(String mensaje) {
            llamadas.add("exito " + mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            llamadas.add("error " + mensaje);
        }
    }

    /** Cliente falso: R1 correcto, R2 rechazo, R3 null, R4 sin conexión. */
    static final class ClienteFalso implements ClienteAgendaMedico {
        String respuesta = "R1";
        final List<String> llamadas = new ArrayList<>();

        @Override
        public ResultadoAgendaMedico consultarAgenda(String dniMedico, LocalDate fecha) {
            llamadas.add("consultar " + dniMedico + " " + fecha);
            return responder();
        }

        @Override
        public ResultadoAgendaMedico definirAgenda(DatosAgendaMedico datos) {
            llamadas.add("definir " + datos);
            return responder();
        }

        @Override
        public ResultadoAgendaMedico cerrarAgenda(String dniMedico, LocalDate fecha) {
            llamadas.add("cerrar " + dniMedico + " " + fecha);
            return responder();
        }

        private ResultadoAgendaMedico responder() {
            return switch (respuesta) {
                case "R1" -> new ResultadoAgendaMedico(true, "Hecho.", AGENDA, CITAS);
                case "R2" -> new ResultadoAgendaMedico(false, "Conflicto.", null, List.of());
                case "R3" -> null;
                case "R4" -> throw new ErrorComunicacionException("Sin red", null);
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }

    private static final String SIN_CONEXION = "error " + ControladorGestionarAgendaImpl.MENSAJE_SIN_CONEXION;
    private static final String DIA_INCOMPLETO = "error " + ControladorGestionarAgendaImpl.MENSAJE_DIA_INCOMPLETO;

    /** Vista y cliente preparados según los códigos del apartado 4.5. */
    private static String[] ejecutar(String operacion, String dni, String fecha, String confirma, String respuesta) {
        VistaFalsa vista = new VistaFalsa();
        ClienteFalso cliente = new ClienteFalso();
        vista.dni = switch (dni) {
            case "V1" -> "00000001R";
            case "V2" -> "";
            case "V3" -> "   ";
            default -> null;
        };
        vista.fecha = fecha.equals("F1") ? DIA : null;
        vista.datos = fecha.equals("F1") && dni.equals("V1") ? DATOS : null;
        vista.confirma = confirma.equals("C1");
        cliente.respuesta = respuesta;
        ControladorGestionarAgendaImpl controlador = new ControladorGestionarAgendaImpl(vista, cliente);
        switch (operacion) {
            case "consultar" -> controlador.consultarAgenda();
            case "guardar" -> controlador.guardarAgenda();
            default -> controlador.cerrarAgenda();
        }
        return new String[] {String.join(" | ", vista.llamadas), String.join(" | ", cliente.llamadas)};
    }

    @Nested
    @DisplayName("KC · consultarAgenda")
    class Consultar {

        @ParameterizedTest(name = "{0} · {1} {2} {3} → {4}")
        @CsvSource(delimiter = ';', value = {
                "KC-EU-01; V1; F1; R1; agenda SALA-1 1",
                "KC-EU-02; V1; F1; R2; limpiar | error Conflicto.",
                "KC-EU-03; V1; F1; R3; SIN_CONEXION",
                "KC-EU-04; V1; F1; R4; SIN_CONEXION",
                "KC-MC-01; V2; F1; R1; DIA_INCOMPLETO",   // d1 = A || B: A (DNI vacío) = V
                "KC-MC-02; V1; F2; R1; DIA_INCOMPLETO",   // A = F, B (sin fecha) = V
                "KC-MC-03; V3; F1; R1; DIA_INCOMPLETO",   // DNI solo con espacios
                "KC-MC-04; V4; F1; R1; DIA_INCOMPLETO",   // DNI null
        })
        @DisplayName("KC · each use y MC/DC (apartados 6.5 y 9)")
        void consultar(String id, String dni, String fecha, String respuesta, String vista) {
            String[] r = ejecutar("consultar", dni, fecha, "C1", respuesta);
            assertEquals(esperado(vista), r[0], id);
            assertEquals(vista.equals("DIA_INCOMPLETO") ? "" : "consultar 00000001R 2027-03-16", r[1], id);
        }
    }

    @Nested
    @DisplayName("KG · guardarAgenda")
    class Guardar {

        @ParameterizedTest(name = "{0} · {1} {2} {3} → {4}")
        @CsvSource(delimiter = ';', value = {
                "KG-EU-01; V1; F1; R1; agenda SALA-1 1 | exito Hecho.",
                "KG-EU-02; V1; F1; R2; error Conflicto.",
                "KG-EU-03; V1; F1; R3; SIN_CONEXION",
                "KG-EU-04; V1; F1; R4; SIN_CONEXION",
                "KG-DC-01; V2; F1; R1; DATOS_INCOMPLETOS",  // la vista no da datos
        })
        @DisplayName("KG · each use y decisiones (apartados 6.5 y 8)")
        void guardar(String id, String dni, String fecha, String respuesta, String vista) {
            String[] r = ejecutar("guardar", dni, fecha, "C1", respuesta);
            assertEquals(esperado(vista), r[0], id);
            assertEquals(vista.equals("DATOS_INCOMPLETOS") ? "" : "definir " + DATOS, r[1], id);
        }
    }

    @Nested
    @DisplayName("KX · cerrarAgenda")
    class Cerrar {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvSource(delimiter = ';', value = {
                "KX-EU-01; V1; F1; C1; R1; CONFIRMA | limpiar | exito Hecho.",
                "KX-EU-02; V1; F1; C1; R2; CONFIRMA | error Conflicto.",
                "KX-EU-03; V1; F1; C1; R3; CONFIRMA | SIN_CONEXION",
                "KX-EU-04; V1; F1; C1; R4; CONFIRMA | SIN_CONEXION",
                "KX-DC-01; V1; F1; C2; R1; CONFIRMA",               // no confirma: no se llama al servidor
                "KX-MC-01; V2; F1; C1; R1; DIA_INCOMPLETO",
                "KX-MC-02; V1; F2; C1; R1; DIA_INCOMPLETO",
        })
        @DisplayName("KX · each use, decisiones y MC/DC (apartados 6.5, 8 y 9)")
        void cerrar(String id, String dni, String fecha, String confirma, String respuesta, String vista) {
            String[] r = ejecutar("cerrar", dni, fecha, confirma, respuesta);
            assertEquals(esperado(vista), r[0], id);
            boolean llama = !vista.equals("DIA_INCOMPLETO") && confirma.equals("C1");
            assertEquals(llama ? "cerrar 00000001R 2027-03-16" : "", r[1], id);
        }
    }

    private static String esperado(String texto) {
        return texto.replace("CONFIRMA", "confirmar 00000001R 2027-03-16")
                .replace("DIA_INCOMPLETO", DIA_INCOMPLETO)
                .replace("DATOS_INCOMPLETOS", "error " + ControladorGestionarAgendaImpl.MENSAJE_DATOS_INCOMPLETOS)
                .replace("SIN_CONEXION", SIN_CONEXION);
    }

    @Nested
    @DisplayName("KK · Each use (constructor)")
    class Constructor {

        @Test
        @DisplayName("KK-EU-01 · vista nula → NullPointerException")
        void vistaNula() {
            assertThrows(NullPointerException.class, () -> new ControladorGestionarAgendaImpl(null, new ClienteFalso()));
        }

        @Test
        @DisplayName("KK-EU-02 · cliente nulo → NullPointerException")
        void clienteNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorGestionarAgendaImpl(new VistaFalsa(), null));
        }
    }
}
