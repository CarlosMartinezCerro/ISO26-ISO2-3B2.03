package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU21, unidades SM ({@code consultar}, método crítico), SK (constructores) y SA (funciones auxiliares) de
 * {@link ServicioEstadisticasMedicoImpl}. Solicitudes, citas y seguimientos en memoria con un juego de datos
 * fijo (S, G) y un reloj fijo (hoy = 08/12/2026). El resultado esperado lo da un oráculo independiente.
 * Diseño: docs/testing/CdU21-diseno-pruebas.md.
 */
@DisplayName("CdU21 · ServicioEstadisticasMedicoImpl")
class ServicioEstadisticasMedicoImplCdU21Test {

    static final String MEDICO = "00000001R";
    static final String OTRO = "00000002W";
    static final LocalDate HOY = LocalDate.of(2026, 12, 8);
    static final Clock RELOJ = Clock.fixed(HOY.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    // ------------------------------------------------------------------ each use

    @Nested
    @DisplayName("SM · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-EU-01 a SM-EU-06: valores válidos")
        @CsvSource(delimiter = '|', value = {
                "SM-EU-01 = SM-DC-01 | M1 D2 H1 S1 G1 R1 | OK(sol=5 pen=1 cit=3 can=1 esp=3/8.7/1/15 tipo={Resonancia=1, TAC=2} sala={Sala 1=1, Sala 2=2} real=1 adh=3/2/66.7)",
                "SM-EU-02 | M2 D1 H2 S1 G1 R1 | OK(sol=7 pen=1 cit=5 can=1 esp=4/7.5/1/15 tipo={Resonancia=1, TAC=4} sala={Sala 1=3, Sala 2=2} real=2 adh=4/3/75.0)",
                "SM-EU-03 | M1 D2 H4 S1 G1 R1 | OK(sol=3 pen=0 cit=2 can=1 esp=2/12.5/10/15 tipo={Resonancia=1, TAC=1} sala={Sala 1=1, Sala 2=1} real=1 adh=2/1/50.0)",
                "SM-EU-04 = SM-DC-07 | M1 D1 H1 S0 G0 R1 | OK(sol=0 pen=0 cit=0 can=0 esp=- tipo={} sala={} real=0 adh=-)",
                "SM-EU-05 | M1 D2 H1 S3 G1 R1 | OK(sol=5 pen=1 cit=3 can=1 esp=2/8.0/1/15 tipo={Resonancia=1, TAC=1} sala={Sala 2=2} real=1 adh=3/2/66.7)",
                "SM-EU-06 | M1 D2 H1 S2 G1 R1 | OK(sol=6 pen=1 cit=4 can=1 esp=4/6.5/0/15 tipo={Resonancia=1, TAC=3} sala={Sala 1=2, Sala 2=2} real=1 adh=3/2/66.7)"})
        void validos(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-EU-07 a SM-EU-13: un solo valor inválido o un estado alternativo")
        @CsvSource(delimiter = '|', value = {
                "SM-EU-07 = SM-DC-02 = SM-MC-02 | M3 D2 H1 S1 G1 R1 | NI(dni)",
                "SM-EU-08 = SM-MC-03 | M4 D2 H1 S1 G1 R1 | NI(dni)",
                "SM-EU-09 | M5 D2 H1 S1 G1 R1 | NI(dni)",
                "SM-EU-10 = SM-DC-03 | M6 D2 H1 S1 G1 R1 | UNM",
                "SM-EU-11 = SM-DC-04 | M1 D2 H3 S1 G1 R1 | NI(fin)",
                "SM-EU-12 = SM-DC-05 | M1 D4 H1 S1 G1 R1 | NI(periodo)",
                "SM-EU-13 | M1 D2 H1 S1 G1 R2 | ISE"})
        void invalidos(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }
    }

    // ------------------------------------------------------------------ valores límite y conjetura

    @Nested
    @DisplayName("SM · Valores límite y conjetura de errores")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-VL-01 a SM-VL-04: periodo de un día y fin = hoy / hoy + 1")
        @CsvSource(delimiter = '|', value = {
                "SM-VL-01 | M1 D3 H1 S1 G1 R1 | OK(sol=1 pen=0 cit=1 can=0 esp=1/1.0/1/1 tipo={TAC=1} sala={Sala 2=1} real=0 adh=1/1/100.0)",
                "SM-VL-02 | M1 D3 H2 S1 G1 R1 | OK(sol=1 pen=0 cit=1 can=0 esp=1/1.0/1/1 tipo={TAC=1} sala={Sala 2=1} real=0 adh=1/1/100.0)",
                "SM-VL-03 = SM-EU-11 | M1 D2 H3 S1 G1 R1 | NI(fin)",
                "SM-VL-04 = SM-EU-12 | M1 D4 H1 S1 G1 R1 | NI(periodo)"})
        void limites(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-CJ-01 a SM-CJ-03")
        @CsvSource(delimiter = '|', value = {
                "SM-CJ-01 = SM-EU-06 | M1 D2 H1 S2 G1 R1 | OK(sol=6 pen=1 cit=4 can=1 esp=4/6.5/0/15 tipo={Resonancia=1, TAC=3} sala={Sala 1=2, Sala 2=2} real=1 adh=3/2/66.7)",
                "SM-CJ-02 | M1 D3 H4 S1 G1 R1 | NI(periodo)",
                "SM-CJ-03 | M2 D1 H1 S1 G0 R1 | OK(sol=7 pen=1 cit=5 can=1 esp=4/7.5/1/15 tipo={Resonancia=1, TAC=4} sala={Sala 1=3, Sala 2=2} real=2 adh=-)"})
        void conjetura(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SM-CJ-04: el resultado lleva el DNI normalizado y el periodo efectivo")
        void periodoEfectivo() {
            Entorno e = new Entorno("M2 D2 H1 S0 G0 R1");
            EstadisticasSolicitudesMedico r = e.servicio().consultar(" 00000001r ", LocalDate.of(2026, 11, 8), null);
            assertEquals(MEDICO, r.dniMedico());
            assertEquals(LocalDate.of(2026, 11, 8), r.desde());
            assertEquals(HOY, r.hasta());
        }
    }

    // ------------------------------------------------------------------ pairwise

    @ParameterizedTest(name = "{0}")
    @DisplayName("SM · Pairwise (16 casos, 118 pares)")
    @CsvFileSource(resources = "/cdu21/sm-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
    void pairwise(String id, String entradas, String esperado) {
        comprobar(id, entradas, esperado);
    }

    // ------------------------------------------------------------------ SK y SA

    @Nested
    @DisplayName("SK · Constructores")
    class Constructores {

        @ParameterizedTest(name = "SK-EU-0{0}: dependencia {0} null")
        @CsvSource({"1", "2", "3", "4", "5"})
        void nulos(int cual) {
            assertThrows(NullPointerException.class, () -> new ServicioEstadisticasMedicoImpl(
                    cual == 1 ? null : new SolicitudRepositorioEnMemoria(),
                    cual == 2 ? null : new CitaRepositorioEnMemoria(),
                    cual == 3 ? null : new SolicitudSeguimientoRepositorioEnMemoria(),
                    cual == 4 ? null : new RegistroMedicosSimulado(),
                    cual == 5 ? null : RELOJ));
        }

        @Test
        @DisplayName("SK-EU-06: con el reloj del sistema")
        void relojDelSistema() {
            EstadisticasSolicitudesMedico r = new ServicioEstadisticasMedicoImpl(new SolicitudRepositorioEnMemoria(),
                    new CitaRepositorioEnMemoria(), new SolicitudSeguimientoRepositorioEnMemoria(),
                    new RegistroMedicosSimulado()).consultar(MEDICO, null, null);
            assertEquals(0, r.solicitudes());
        }
    }

    @Nested
    @DisplayName("SA · Funciones auxiliares (valores límite)")
    class Auxiliares {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-VL-01 a SA-VL-07: enPeriodo")
        @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                "SA-VL-01 | 2026-11-07 | 2026-11-08 | 2026-11-28 | false",
                "SA-VL-02 | 2026-11-08 | 2026-11-08 | 2026-11-28 | true",
                "SA-VL-03 | 2026-11-28 | 2026-11-08 | 2026-11-28 | true",
                "SA-VL-04 | 2026-11-29 | 2026-11-08 | 2026-11-28 | false",
                "SA-VL-05 | NULL | NULL | 2026-11-28 | true",
                "SA-VL-06 | NULL | 2026-11-08 | 2026-11-28 | false",
                "SA-VL-07 | 1990-01-01 | NULL | 2026-11-28 | true"})
        void enPeriodo(String id, LocalDate fecha, LocalDate desde, LocalDate fin, boolean dentro) {
            assertEquals(dentro, ServicioEstadisticasMedicoImpl.enPeriodo(
                    fecha == null ? null : fecha.atTime(23, 59), desde, fin), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-VL-08 a SA-VL-11: redondear a un decimal")
        @CsvSource({"SA-VL-08, 66.66666, 66.7", "SA-VL-09, 8.65, 8.7", "SA-VL-10, 8.64, 8.6", "SA-VL-11, 0.0, 0.0"})
        void redondear(String id, double valor, double esperado) {
            assertEquals(esperado, ServicioEstadisticasMedicoImpl.redondear(valor), id);
        }
    }

    // ------------------------------------------------------------------ intérprete

    /** Prepara el entorno según M D H S G R, consulta y compara con el resultado del oráculo. */
    static void comprobar(String id, String entradas, String esperado) {
        Entorno e = new Entorno(entradas);
        String obtenido;
        try {
            obtenido = resumen(e.servicio().consultar(e.dni, e.desde, e.hasta));
        } catch (DatosEstadisticasInvalidosException ex) {
            obtenido = ex.getMessage().contains("DNI") ? "NI(dni)"
                    : ex.getMessage().contains("posterior a hoy") ? "NI(fin)" : "NI(periodo)";
        } catch (UsuarioNoMedicoException ex) {
            obtenido = "UNM";
        } catch (IllegalStateException ex) {
            obtenido = "ISE";
        }
        assertEquals(esperado, obtenido, id);
    }

    static String resumen(EstadisticasSolicitudesMedico r) {
        String esp = r.citasConEspera() == 0 ? "-"
                : r.citasConEspera() + "/" + r.esperaMediaDias() + "/" + r.esperaMinimaDias() + "/" + r.esperaMaximaDias();
        String adh = r.repeticionesVencidas() == 0 ? "-"
                : r.repeticionesVencidas() + "/" + r.repeticionesCitadas() + "/" + r.adherenciaPorcentaje();
        return "OK(sol=" + r.solicitudes() + " pen=" + r.pendientes() + " cit=" + r.citadas() + " can=" + r.canceladas()
                + " esp=" + esp + " tipo=" + mapa(r.citasPorTipoPrueba()) + " sala=" + mapa(r.citasPorSala())
                + " real=" + r.citasRealizadas() + " adh=" + adh + ")";
    }

    private static String mapa(Map<String, Integer> m) {
        return new TreeMap<>(m).entrySet().stream().map(x -> x.getKey() + "=" + x.getValue())
                .collect(Collectors.joining(", ", "{", "}"));
    }

    /** Juego de datos fijo (ver apartado 4.1 del diseño). */
    static final class Entorno {
        final String dni;
        final LocalDate desde;
        final LocalDate hasta;
        final SolicitudRepositorioEnMemoria solicitudes;
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final SolicitudSeguimientoRepositorioEnMemoria seguimientos = new SolicitudSeguimientoRepositorioEnMemoria();

        Entorno(String entradas) {
            String[] v = entradas.split(" ");
            dni = switch (v[0]) {
                case "M1" -> MEDICO;
                case "M2" -> " 00000001r ";
                case "M3" -> null;
                case "M4" -> "";
                case "M5" -> "  ";
                default -> "12345678Z";
            };
            desde = switch (v[1]) {
                case "D2" -> LocalDate.of(2026, 11, 8);
                case "D3" -> HOY;
                case "D4" -> HOY.plusDays(1);
                default -> null;
            };
            hasta = switch (v[2]) {
                case "H2" -> HOY;
                case "H3" -> HOY.plusDays(1);
                case "H4" -> LocalDate.of(2026, 11, 28);
                default -> null;
            };
            boolean falla = "R2".equals(v[5]);
            solicitudes = new SolicitudRepositorioEnMemoria() {
                @Override
                public List<SolicitudPrueba> buscarPorMedico(String dniMedico) {
                    if (falla) {
                        throw new IllegalStateException("BD caída");
                    }
                    return super.buscarPorMedico(dniMedico);
                }
            };
            if (!"S0".equals(v[3])) {
                solicitud("SOL-1", MEDICO, EstadoSolicitud.PENDIENTE, LocalDate.of(2026, 12, 1), null, null, null, null);
                solicitud("SOL-2", MEDICO, EstadoSolicitud.CITADA, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 30),
                        "Sala 1", "TAC", "S3".equals(v[3]) ? EstadoCita.CANCELADA : EstadoCita.ASIGNADA);
                solicitud("SOL-3", MEDICO, EstadoSolicitud.CITADA, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 25),
                        "Sala 2", "Resonancia", EstadoCita.REALIZADA);
                solicitud("SOL-4", MEDICO, EstadoSolicitud.CANCELADA, LocalDate.of(2026, 11, 15),
                        LocalDate.of(2026, 11, 29), "Sala 1", "TAC", EstadoCita.CANCELADA);
                solicitud("SOL-5", MEDICO, EstadoSolicitud.CITADA, null, LocalDate.of(2026, 12, 2), "Sala 1", "TAC",
                        EstadoCita.CONFIRMADA);
                solicitud("SOL-6", MEDICO, EstadoSolicitud.CITADA, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5),
                        "Sala 1", "TAC", EstadoCita.REALIZADA);
                solicitud("SOL-7", OTRO, EstadoSolicitud.CITADA, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 30),
                        "Sala 3", "TAC", EstadoCita.ASIGNADA);
                solicitud("SOL-8", MEDICO, EstadoSolicitud.CITADA, HOY, HOY.plusDays(1), "Sala 2", "TAC",
                        EstadoCita.ASIGNADA);
            }
            if ("S2".equals(v[3])) {
                solicitud("SOL-9", MEDICO, EstadoSolicitud.CITADA, LocalDate.of(2026, 11, 28),
                        LocalDate.of(2026, 11, 26), "Sala 1", "TAC", EstadoCita.ASIGNADA);
            }
            if ("G1".equals(v[4])) {
                seguimiento("SEG-1", MEDICO, List.of(
                        rep(LocalDate.of(2026, 11, 15), EstadoRepeticionSeguimiento.CITADA),
                        rep(LocalDate.of(2026, 11, 25), EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                        rep(LocalDate.of(2026, 12, 1), EstadoRepeticionSeguimiento.CANCELADA),
                        rep(LocalDate.of(2026, 12, 20), EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                        rep(LocalDate.of(2026, 10, 20), EstadoRepeticionSeguimiento.CITADA),
                        rep(HOY, EstadoRepeticionSeguimiento.CITADA)));
                seguimiento("SEG-2", OTRO, List.of(rep(LocalDate.of(2026, 11, 20), EstadoRepeticionSeguimiento.CITADA)));
            }
        }

        private void solicitud(String id, String medico, EstadoSolicitud estado, LocalDate fecha, LocalDate diaCita,
                               String sala, String tipo, EstadoCita estadoCita) {
            solicitudes.guardar(new SolicitudPrueba(id, "12345678Z", medico, tipo == null ? "TAC" : tipo,
                    PrioridadSolicitud.ORDINARIO, estado, fecha == null ? null : fecha.atTime(10, 0)));
            if (diaCita != null) {
                citas.guardar(new Cita("CIT" + id.substring(3), id, "12345678Z", tipo,
                        LocalDateTime.of(diaCita, LocalTime.of(9, 0)), sala, estadoCita));
            }
        }

        private int numero;

        private RepeticionSeguimiento rep(LocalDate fecha, EstadoRepeticionSeguimiento estado) {
            numero++;
            return new RepeticionSeguimiento("REP-" + numero, "SEG", numero, fecha, estado);
        }

        private void seguimiento(String id, String medico, List<RepeticionSeguimiento> repeticiones) {
            seguimientos.guardar(new SolicitudSeguimiento(id, "12345678Z", medico, "Resonancia", "Control",
                    "Seguimiento", PrioridadSolicitud.ORDINARIO, new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES),
                    LocalDate.of(2026, 10, 20), repeticiones.size(), null, new ArrayList<>(repeticiones)));
        }

        ServicioEstadisticasMedico servicio() {
            return new ServicioEstadisticasMedicoImpl(solicitudes, citas, seguimientos, new RegistroMedicosSimulado(),
                    RELOJ);
        }
    }
}
