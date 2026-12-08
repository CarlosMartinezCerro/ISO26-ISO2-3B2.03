package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAsignacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoOcupadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAsignacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU25, unidades CA, CS y CK (ControladorCitas). Diseño: docs/testing/CdU25-diseno-pruebas.md.
 * El servicio se sustituye por un doble que responde según el código V.
 */
@DisplayName("CdU25 · ControladorCitas")
class ControladorCitasCdU25Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final DatosAsignacionCita J1 = new DatosAsignacionCita("SOL-001", FECHA, "SALA-RX-1");

    @Nested
    @DisplayName("CA · Pairwise (= producto cartesiano)")
    class AsignarCita {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-PW-01 a CA-PW-14")
        @CsvSource(delimiter = '|', value = {
                "CA-PW-01 | J1 V1 | CORRECTO",
                "CA-PW-02 | J1 V2 | MENSAJE",
                "CA-PW-03 | J1 V3 | MENSAJE",
                "CA-PW-04 | J1 V4 | MENSAJE",
                "CA-PW-05 | J1 V5 | MENSAJE",
                "CA-PW-06 | J1 V6 | ERROR_GUARDAR",
                "CA-PW-07 | J1 V7 | IAE",
                "CA-PW-08 | J2 V1 | CORRECTO",
                "CA-PW-09 | J2 V2 | MENSAJE",
                "CA-PW-10 | J2 V3 | MENSAJE",
                "CA-PW-11 | J2 V4 | MENSAJE",
                "CA-PW-12 | J2 V5 | MENSAJE",
                "CA-PW-13 | J2 V6 | ERROR_GUARDAR",
                "CA-PW-14 | J2 V7 | IAE"})
        void asignarCita(String id, String entradas, String esperado) {
            String[] v = entradas.split(" ");
            DatosAsignacionCita datos = v[0].equals("J1") ? J1 : null;
            ServicioFalso servicio = new ServicioFalso(v[1]);
            ControladorCitas controlador = new ControladorCitas(servicio);

            switch (esperado) {
                case "CORRECTO" -> assertEquals(new ResultadoAsignacion(true,
                        "Cita asignada para la solicitud SOL-001 el 2026-11-17T10:00 en SALA-RX-1."),
                        controlador.asignarCita(datos), id);
                case "MENSAJE" -> {
                    ResultadoAsignacion resultado = controlador.asignarCita(datos);
                    assertEquals(new ResultadoAsignacion(false, servicio.mensaje), resultado, id);
                }
                case "ERROR_GUARDAR" -> assertEquals(new ResultadoAsignacion(false,
                        ControladorCitas.ERROR_GUARDAR_CITA), controlador.asignarCita(datos), id);
                case "IAE" -> assertThrows(IllegalArgumentException.class, () -> controlador.asignarCita(datos), id);
                default -> fail(esperado);
            }
            // Los datos llegan al servicio tal cual, también si son null.
            assertSame(datos, servicio.datosRecibidos, id);
        }
    }

    @Nested
    @DisplayName("CS y CK · Each use")
    class EachUse {

        @Test
        @DisplayName("CS-EU-01: devuelve la lista del servicio")
        void devuelveLaListaDelServicio() {
            ServicioFalso servicio = new ServicioFalso("V1");
            assertSame(servicio.pendientes, new ControladorCitas(servicio).solicitudesPendientes());
        }

        @Test
        @DisplayName("CS-EU-02: sin solicitudes pendientes devuelve una lista vacía")
        void sinPendientes() {
            ServicioFalso servicio = new ServicioFalso("V1");
            servicio.pendientes = List.of();
            assertEquals(List.of(), new ControladorCitas(servicio).solicitudesPendientes());
        }

        @Test
        @DisplayName("CS-EU-03: un fallo del servicio se propaga (RutasCitas responde 500)")
        void falloDelServicioSePropaga() {
            ServicioFalso servicio = new ServicioFalso("V6");
            assertThrows(IllegalStateException.class, () -> new ControladorCitas(servicio).solicitudesPendientes());
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioObligatorio() {
            assertThrows(NullPointerException.class, () -> new ControladorCitas(null));
        }
    }

    /** Doble del servicio: V1 asigna; V2 a V5, excepciones del modelo; V6, fallo de MySQL; V7, otro fallo. */
    private static final class ServicioFalso implements ServicioCitas {
        private final String respuesta;
        String mensaje;
        DatosAsignacionCita datosRecibidos;
        List<SolicitudPrueba> pendientes = List.of(new SolicitudPrueba("SOL-001", "12345678Z", "Radiografía",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));

        ServicioFalso(String respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public List<SolicitudPrueba> listarSolicitudesPendientes() {
            if (respuesta.equals("V6")) {
                throw new IllegalStateException("MySQL caído");
            }
            return pendientes;
        }

        @Override
        public Cita asignarCita(DatosAsignacionCita datos) {
            datosRecibidos = datos;
            switch (respuesta) {
                case "V1" -> {
                    return new Cita("CITA-SOL-001", "SOL-001", "12345678Z", "Radiografía", FECHA, "SALA-RX-1",
                            EstadoCita.ASIGNADA);
                }
                case "V2" -> throw new DatosAsignacionInvalidosException(mensaje = "El campo sala es obligatorio.");
                case "V3" -> throw new SolicitudNoEncontradaException(mensaje = "No existe la solicitud SOL-999.");
                case "V4" -> throw new SolicitudNoPendienteException(
                        mensaje = "La solicitud SOL-001 ya tiene una cita asignada.");
                case "V5" -> throw new HuecoOcupadoException(
                        mensaje = "La sala SALA-RX-1 ya está ocupada el 2026-11-17T10:00.");
                case "V6" -> throw new IllegalStateException("fk_cita_paciente");
                default -> throw new IllegalArgumentException("V7");
            }
        }

        @Override
        public Optional<Cita> buscarCitaPorSolicitud(String idSolicitud) {
            return Optional.empty();
        }

        @Override
        public List<Cita> buscarCitasPorPaciente(String dniPaciente) {
            return List.of();
        }

        @Override
        public int getNumCitas() {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Map<EstadoCita, Integer> getEstadosCitas() {
            throw new UnsupportedOperationException();
        }
    }
}
