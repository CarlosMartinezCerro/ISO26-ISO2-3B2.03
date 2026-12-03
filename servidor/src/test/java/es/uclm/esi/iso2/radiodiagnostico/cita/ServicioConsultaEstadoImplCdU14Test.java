package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU14, unidades SS, SA y SC. Diseño: docs/testing/CdU14-diseno-pruebas.md.
 * Los casos de decisiones y de MC/DC repiten entradas de each use y de pairwise (apartados 8 y 9),
 * así que se indican en el nombre del caso que los implementa.
 */
@DisplayName("CdU14 · ServicioConsultaEstadoImpl")
class ServicioConsultaEstadoImplCdU14Test {

    @Nested
    @DisplayName("SS, SA y SC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SS-EU-01 a SS-EU-12")
        @CsvSource(delimiter = '|', value = {
                "SS-EU-01 = SS-PW-01 = SS-DC-01 = SS-MC-03 = SS-MC-04 | D1 E1 R1 | [REP-1-2, REP-1-1, REP-2-1]",
                "SS-EU-02 = SS-PW-06 = SS-DC-04 = SS-MC-05 | D2 E2 R1 | [REP-1-1, REP-2-1]",
                "SS-EU-03 | D3 E3 R1 | [REP-1-2]",
                "SS-EU-04 = SS-PW-04 | D1 E4 R1 | []",
                "SS-EU-05 = SS-PW-13 | D4 E1 R1 | [REP-3-1]",
                "SS-EU-06 | D1 E1 R2 | []",
                "SS-EU-07 = SS-PW-17 = SS-DC-02 = SS-MC-01 | D5 E1 R1 | DI(dniMedico)",
                "SS-EU-08 = SS-PW-21 | D6 E1 R1 | DI(dniMedico)",
                "SS-EU-09 = SS-PW-25 = SS-MC-02 | D7 E1 R1 | DI(dniMedico)",
                "SS-EU-10 = SS-PW-29 | D8 E1 R1 | DI(dniMedico)",
                "SS-EU-11 = SS-PW-33 = SS-DC-03 | D9 E1 R1 | UNM",
                "SS-EU-12 | D1 E1 R3 | ISE"})
        void solicitudesEachUse(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-EU-01 a SA-EU-15")
        @CsvSource(delimiter = '|', value = {
                "SA-EU-01 = SA-PW-01 = SA-DC-01 | F1 T1 C1 | [A2, A5]",
                "SA-EU-02 | F1 T2 C1 | [A2, A5, A6]",
                "SA-EU-03 = SA-PW-07 | F2 T2 C1 | [A6]",
                "SA-EU-04 = SA-PW-16 | F1 T4 C1 | [A2, A5, A6, A7]",
                "SA-EU-05 = SA-PW-04 | F4 T1 C1 | [A1, A2, A5]",
                "SA-EU-06 = SA-PW-31 | F1 T7 C1 | [A2, A5, A6, A7, A8]",
                "SA-EU-07 = SA-PW-34 | F4 T7 C1 | [A1, A2, A5, A6, A7, A8]",
                "SA-EU-08 = SA-PW-35 | F5 T7 C1 | []",
                "SA-EU-09 = SA-PW-29 | F4 T6 C1 | []",
                "SA-EU-10 | F1 T1 C2 | []",
                "SA-EU-11 = SA-DC-02 | F3 T1 C1 | DI(desde)",
                "SA-EU-12 = SA-PW-21 = SA-DC-03 | F1 T5 C1 | DI(hasta)",
                "SA-EU-13 = SA-DC-04 | F1 T3 C1 | DI(orden)",
                "SA-EU-14 | F2 T1 C1 | DI(orden)",
                "SA-EU-15 | F1 T1 C3 | ISE"})
        void agendaEachUse(String id, String entradas, String esperado) {
            comprobarAgenda(id, entradas, esperado);
        }

        @Test
        @DisplayName("SC-EU-01 = SC-PW-01: constructor correcto")
        void constructorCorrecto() {
            assertNotNull(new ServicioConsultaEstadoImpl(new SolicitudSeguimientoRepositorioEnMemoria(),
                    new SolicitudRepositorioEnMemoria(), new CitaRepositorioEnMemoria(),
                    new RegistroMedicosSimulado()));
        }

        @Test
        @DisplayName("SC-EU-02: el repositorio de seguimientos es obligatorio")
        void seguimientosObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(null,
                    new SolicitudRepositorioEnMemoria(), new CitaRepositorioEnMemoria(),
                    new RegistroMedicosSimulado()));
        }

        @Test
        @DisplayName("SC-EU-03: el repositorio de solicitudes diagnósticas es obligatorio")
        void diagnosticasObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(
                    new SolicitudSeguimientoRepositorioEnMemoria(), null, new CitaRepositorioEnMemoria(),
                    new RegistroMedicosSimulado()));
        }

        @Test
        @DisplayName("SC-EU-03: el repositorio de citas es obligatorio")
        void citasObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(
                    new SolicitudSeguimientoRepositorioEnMemoria(), new SolicitudRepositorioEnMemoria(), null,
                    new RegistroMedicosSimulado()));
        }

        @Test
        @DisplayName("SC-EU-04: el registro de médicos es obligatorio")
        void medicosObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(
                    new SolicitudSeguimientoRepositorioEnMemoria(), new SolicitudRepositorioEnMemoria(),
                    new CitaRepositorioEnMemoria(), null));
        }
    }

    @Nested
    @DisplayName("SS, SA y SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SS-PW-01 a SS-PW-36")
        @CsvFileSource(resources = "/cdu14/ss-pairwise.csv", delimiter = '|')
        void solicitudesPairwise(String id, String entradas, String esperado) {
            comprobarSolicitudes(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-PW-01 a SA-PW-35")
        @CsvFileSource(resources = "/cdu14/sa-pairwise.csv", delimiter = '|')
        void agendaPairwise(String id, String entradas, String esperado) {
            comprobarAgenda(id, entradas, esperado);
        }

        @Test
        @DisplayName("SC-PW-02: citas y médicos null")
        void citasYMedicosNulos() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(
                    new SolicitudSeguimientoRepositorioEnMemoria(), new SolicitudRepositorioEnMemoria(), null,
                    null));
        }

        @Test
        @DisplayName("SC-PW-03: seguimientos y médicos null")
        void seguimientosYMedicosNulos() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(null,
                    new SolicitudRepositorioEnMemoria(), new CitaRepositorioEnMemoria(), null));
        }

        @Test
        @DisplayName("SC-PW-04: seguimientos y citas null")
        void seguimientosYCitasNulos() {
            assertThrows(NullPointerException.class, () -> new ServicioConsultaEstadoImpl(null,
                    new SolicitudRepositorioEnMemoria(), null, new RegistroMedicosSimulado()));
        }
    }

    private static final RegistroMedicos MEDICOS = new RegistroMedicosSimulado();

    @Test
    @DisplayName("SS-CdU12-01: incluye solicitudes diagnósticas propias y filtra por estado")
    void incluyeSolicitudesDiagnosticasDelMedico() {
        var diagnosticas = new SolicitudRepositorioEnMemoria();
        diagnosticas.guardar(new SolicitudPrueba("SOL-1", "PAC-1", "00000001R", "TAC",
                PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE));
        diagnosticas.guardar(new SolicitudPrueba("SOL-2", "PAC-2", "00000002W", "RX",
                PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE));
        diagnosticas.guardar(new SolicitudPrueba("SOL-3", "PAC-1", "00000001R", "RM",
                PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CANCELADA));
        var servicio = new ServicioConsultaEstadoImpl(new SolicitudSeguimientoRepositorioEnMemoria(),
                diagnosticas, new CitaRepositorioEnMemoria(), MEDICOS);

        List<SolicitudMedico> todas = servicio.consultarSolicitudes("00000001R", null);
        assertEquals(List.of("SOL-1", "SOL-3"), todas.stream().map(SolicitudMedico::id).toList());
        assertEquals(SolicitudMedico.DIAGNOSTICA, todas.get(0).origen());
        assertEquals(null, todas.get(0).fechaPrevista());
        assertEquals(null, todas.get(0).idSeguimiento());
        assertEquals(List.of("SOL-1"), servicio.consultarSolicitudes("00000001R", EstadoSolicitud.PENDIENTE)
                .stream().map(SolicitudMedico::id).toList());
    }

    /** SS: resultado y postcondiciones (PC1: no se escribe nada; PC2: además no se consulta). */
    private static void comprobarSolicitudes(String id, String entradas, String esperado) {
        CasoConsultaEstado caso = new CasoConsultaEstado(entradas);
        ServicioConsultaEstado servicio = new ServicioConsultaEstadoImpl(caso.seguimientos, caso.diagnosticas,
                caso.citas, MEDICOS);

        switch (esperado.trim()) {
            case "DI(dniMedico)" -> {
                DatosConsultaInvalidosException e = assertThrows(DatosConsultaInvalidosException.class,
                        () -> servicio.consultarSolicitudes(caso.dniMedico(), caso.estado()), id);
                assertTrue(e.getMessage().contains("dniMedico"), id + ": " + e.getMessage());
                assertEquals(0, caso.seguimientos.consultas, id + ": no debe consultar el repositorio");
            }
            case "UNM" -> {
                assertThrows(UsuarioNoMedicoException.class,
                        () -> servicio.consultarSolicitudes(caso.dniMedico(), caso.estado()), id);
                assertEquals(0, caso.seguimientos.consultas, id + ": no debe consultar el repositorio");
            }
            case "ISE" -> assertThrows(IllegalStateException.class,
                    () -> servicio.consultarSolicitudes(caso.dniMedico(), caso.estado()), id);
            default -> {
                List<SolicitudMedico> esperadas = CasoConsultaEstado.ids(esperado).stream()
                        .map(CasoConsultaEstado.SOLICITUDES::get).toList();
                assertEquals(esperadas, servicio.consultarSolicitudes(caso.dniMedico(), caso.estado()), id);
            }
        }
        assertEquals(0, caso.seguimientos.escrituras, id + ": el repositorio no debe cambiar");
    }

    /** SA: resultado y postcondición (el repositorio no cambia; con DI no se consulta). */
    private static void comprobarAgenda(String id, String entradas, String esperado) {
        CasoConsultaEstado caso = new CasoConsultaEstado(entradas);
        ServicioConsultaEstado servicio = new ServicioConsultaEstadoImpl(caso.seguimientos, caso.diagnosticas,
                caso.citas, MEDICOS);
        String resultado = esperado.trim();

        if (resultado.startsWith("DI(")) {
            String fragmento = switch (resultado) {
                case "DI(desde)" -> "campo desde";
                case "DI(hasta)" -> "campo hasta";
                default -> "igual o posterior";
            };
            DatosConsultaInvalidosException e = assertThrows(DatosConsultaInvalidosException.class,
                    () -> servicio.consultarAgenda(caso.desde(), caso.hasta()), id);
            assertTrue(e.getMessage().contains(fragmento),
                    () -> id + ": el mensaje «" + e.getMessage() + "» debe contener «" + fragmento + "»");
            assertEquals(0, caso.citas.consultas, id + ": no debe consultar el repositorio");
        } else if (resultado.equals("ISE")) {
            assertThrows(IllegalStateException.class, () -> servicio.consultarAgenda(caso.desde(), caso.hasta()), id);
        } else {
            List<Cita> esperadas = CasoConsultaEstado.ids(resultado).stream()
                    .map(CasoConsultaEstado.CITAS::get).toList();
            assertEquals(esperadas, servicio.consultarAgenda(caso.desde(), caso.hasta()), id);
        }
        assertEquals(0, caso.citas.escrituras, id + ": el repositorio no debe cambiar");
    }
}
