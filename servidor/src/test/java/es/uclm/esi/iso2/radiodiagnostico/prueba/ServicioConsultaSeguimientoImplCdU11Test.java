package es.uclm.esi.iso2.radiodiagnostico.prueba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU11 diseñadas en {@code docs/testing/CdU11-diseno-pruebas.md}
 * (unidades SS, SD y SC): each use, pairwise, decisiones y MC/DC.
 *
 * <p>Los seguimientos se crean con el servicio real del CdU13. Los casos de SS y sus resultados
 * esperados se leen de {@code /cdu11/ss-eachuse.csv} y {@code /cdu11/ss-pairwise.csv}, generados a
 * partir de las tablas 6.1 y 7.1 del diseño. Todos los DNI son ficticios.
 */
@DisplayName("CdU11 · Servicio de consulta de seguimientos (diseño de pruebas)")
class ServicioConsultaSeguimientoImplCdU11Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** Día en que el médico registra los seguimientos (anterior a todos los inicios). */
    private static final LocalDate DIA_ALTA = LocalDate.of(2027, 1, 1);
    /** Inicio del seguimiento del caso: fin de mes (conjetura de errores). */
    private static final LocalDate INICIO = LocalDate.of(2027, 1, 31);
    private static final String PACIENTE = "12345678Z";
    private static final String OTRO_PACIENTE = "87654321X";
    private static final String MEDICO = "00000001R";

    @Nested
    @DisplayName("SS, SD y SC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1}")
        @CsvFileSource(resources = "/cdu11/ss-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SS · each use (apartado 6.1)")
        void eachUse(String id, String objetivo, String dni, String hoy, String repositorio,
                     String citadas, String cada, String unidad, String resultado, String numero,
                     String estado, String proxima, String fin, String citadasEsperadas,
                     String periodicidad) {
            comprobar(dni, hoy, repositorio, citadas, cada, unidad, resultado, numero, estado,
                    proxima, fin, citadasEsperadas, periodicidad);
        }
    }

    @Nested
    @DisplayName("SS, SD y SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} {5} {6} → {7}")
        @CsvFileSource(resources = "/cdu11/ss-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SS · pairwise generado con PICT (apartado 7.1)")
        void pairwise(String id, String dni, String hoy, String repositorio, String citadas,
                      String cada, String unidad, String resultado, String numero, String estado,
                      String proxima, String fin, String citadasEsperadas, String periodicidad) {
            comprobar(dni, hoy, repositorio, citadas, cada, unidad, resultado, numero, estado,
                    proxima, fin, citadasEsperadas, periodicidad);
        }

        @ParameterizedTest(name = "{0} · cada {1} {2} → {3}")
        @CsvSource({
            "SD-PW-01, 1,  DIAS,    Cada día",
            "SD-PW-02, 1,  SEMANAS, Cada semana",
            "SD-PW-03, 1,  MESES,   Cada mes",
            "SD-PW-04, 2,  DIAS,    Cada 2 días",
            "SD-PW-05, 2,  SEMANAS, Cada 2 semanas",
            "SD-PW-06, 2,  MESES,   Cada 2 meses",
            "SD-PW-07, 12, DIAS,    Cada 12 días",
            "SD-PW-08, 12, SEMANAS, Cada 12 semanas",
            "SD-PW-09, 12, MESES,   Cada 12 meses"
        })
        @DisplayName("SD · describir la periodicidad (singular, plural y las tres unidades)")
        void describir(String id, int cada, UnidadPeriodicidad unidad, String esperado) {
            assertEquals(esperado,
                    ServicioConsultaSeguimientoImpl.describir(new PeriodicidadSeguimiento(cada, unidad)));
        }

        @Test
        @DisplayName("SC-PW-01 · Con servicio y reloj se crea y usa los dos")
        void constructorCorrecto() {
            Escenario e = new Escenario("R2", "C1", "P1", "U1");

            List<SeguimientoPeriodico> lista = new ServicioConsultaSeguimientoImpl(e.solicitudes,
                    reloj(INICIO)).consultarSeguimientos(PACIENTE);

            assertEquals(INICIO, lista.get(0).proximaFecha());
        }

        @Test
        @DisplayName("SC-PW-02 a 04 y SC-EU-05 · El servicio del CdU13 y el reloj son obligatorios")
        void constructorConNulos() {
            ServicioSolicitudSeguimiento servicio = new Escenario("R1", "C1", "P1", "U1").solicitudes;
            Clock reloj = reloj(INICIO);

            assertThrows(NullPointerException.class, () -> new ServicioConsultaSeguimientoImpl(null, reloj));
            assertThrows(NullPointerException.class, () -> new ServicioConsultaSeguimientoImpl(servicio, null));
            assertThrows(NullPointerException.class, () -> new ServicioConsultaSeguimientoImpl(null, null));
            assertThrows(NullPointerException.class, () -> new ServicioConsultaSeguimientoImpl(null));
        }
    }

    @Nested
    @DisplayName("SS, SD y SC · Decisiones")
    class Decisiones {

        @Test
        @DisplayName("SS-DC · La rama false de d2 sin repeticiones futuras deja la próxima fecha vacía")
        void sinRepeticionesFuturasNoHayProxima() {
            Escenario e = new Escenario("R2", "C1", "P1", "U1");

            SeguimientoPeriodico s = new ServicioConsultaSeguimientoImpl(e.solicitudes,
                    reloj(e.hoy("K6"))).consultarSeguimientos(PACIENTE).get(0);

            assertNull(s.proximaFecha());
            assertEquals(SeguimientoPeriodico.FINALIZADO, s.estado());
        }
    }

    /** Prepara el escenario con los códigos del apartado 4.1 y aplica el oráculo del caso. */
    private void comprobar(String dni, String hoy, String repositorio, String citadas,
                           String cada, String unidad, String resultado, String numero,
                           String estado, String proxima, String fin, String citadasEsperadas,
                           String periodicidad) {
        Escenario e = new Escenario(repositorio, citadas, cada, unidad);
        ServicioConsultaSeguimiento consulta =
                new ServicioConsultaSeguimientoImpl(e.solicitudes, reloj(e.hoy(hoy)));
        List<SolicitudSeguimiento> antes = e.contenidoDelPaciente();

        switch (resultado) {
            case "DI" -> {
                DniPacienteInvalidoException error = assertThrows(DniPacienteInvalidoException.class,
                        () -> consulta.consultarSeguimientos(dni(dni)));
                assertEquals(ServicioConsultaSeguimientoImpl.DNI_OBLIGATORIO, error.getMessage());
            }
            case "ISE" -> assertThrows(IllegalStateException.class,
                    () -> consulta.consultarSeguimientos(dni(dni)));
            default -> {
                List<SeguimientoPeriodico> lista = consulta.consultarSeguimientos(dni(dni));
                assertEquals(Integer.parseInt(numero), lista.size(), "número de seguimientos");
                if (!lista.isEmpty()) {
                    SeguimientoPeriodico s = lista.get(0);
                    assertEquals(e.caso.id(), s.idSolicitud(), "el seguimiento del caso va primero");
                    assertEquals(estado, s.estado());
                    assertEquals(proxima == null ? null : LocalDate.parse(proxima), s.proximaFecha());
                    assertEquals(LocalDate.parse(fin), s.fechaFin());
                    assertEquals(3, s.repeticionesTotales());
                    assertEquals(Integer.parseInt(citadasEsperadas), s.repeticionesCitadas());
                    assertEquals(periodicidad, s.periodicidad());
                    assertEquals(e.caso.repeticiones(), s.repeticiones());
                    assertEquals(INICIO, s.fechaInicio());
                    assertEquals(PACIENTE, s.dniPaciente());
                    assertEquals(MEDICO, s.dniMedico());
                }
            }
        }
        // PC1: la consulta no modifica el repositorio.
        assertEquals(antes, e.contenidoDelPaciente(), "PC1");
    }

    // ---------------------------------------------------------------- Auxiliares

    /** Traduce el código D del apartado 4.1 al DNI que se pasa al servicio. */
    private static String dni(String codigo) {
        return switch (codigo) {
            case "D1" -> PACIENTE;
            case "D2" -> " 12345678z ";
            case "D3" -> null;
            case "D4" -> "";
            case "D5" -> " ";
            case "D6" -> "\t";
            case "D7" -> "X1234567L";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private static Clock reloj(LocalDate dia) {
        return Clock.fixed(dia.atStartOfDay(ZONA).toInstant(), ZONA);
    }

    /** Repositorio en memoria que puede fallar al buscar (valor R4). */
    private static final class RepositorioQuePuedeFallar implements SolicitudSeguimientoRepositorio {

        private final SolicitudSeguimientoRepositorioEnMemoria memoria =
                new SolicitudSeguimientoRepositorioEnMemoria();
        private boolean falla;

        @Override
        public Optional<SolicitudSeguimiento> buscarPorId(String id) {
            return memoria.buscarPorId(id);
        }

        @Override
        public List<SolicitudSeguimiento> buscarTodas() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<SolicitudSeguimiento> buscarPorPaciente(String dniPaciente) {
            if (falla) {
                throw new IllegalStateException("Base de datos no disponible");
            }
            return memoria.buscarPorPaciente(dniPaciente);
        }

        @Override
        public List<SolicitudSeguimiento> buscarPorMedico(String dniMedico) {
            return memoria.buscarPorMedico(dniMedico);
        }

        @Override
        public void guardar(SolicitudSeguimiento solicitud) {
            memoria.guardar(solicitud);
        }

        @Override
        public int contar() {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Map<es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud, Integer>
                contarPorPrioridad() {
            throw new UnsupportedOperationException();
        }
    }

    /** Precondiciones del caso: los seguimientos que hay y cómo está el repositorio (R, C, P, U). */
    private static final class Escenario {

        private final RepositorioQuePuedeFallar repositorio = new RepositorioQuePuedeFallar();
        private final ServicioSolicitudSeguimiento solicitudes = new ServicioSolicitudSeguimientoImpl(
                repositorio, new CatalogoTiposPruebaSimulado(), new RegistroMedicosSimulado(),
                reloj(DIA_ALTA));
        private SolicitudSeguimiento caso;

        Escenario(String r, String c, String p, String u) {
            caso = solicitar(PACIENTE, "Mamografía", cada(p), unidad(u), INICIO, 3);
            caso = marcarCitadas(caso, c);
            switch (r) {
                // R1: el paciente no tiene seguimientos; el mismo seguimiento pasa a otro paciente.
                case "R1" -> repositorio.memoria.guardar(conPaciente(caso, OTRO_PACIENTE));
                case "R3" -> solicitar(PACIENTE, "Ecografía", 1, UnidadPeriodicidad.DIAS, DIA_ALTA, 2);
                case "R4" -> repositorio.falla = true;
                default -> {
                    // R2: solo el seguimiento del caso.
                }
            }
        }

        /** Fecha de hoy del código K, respecto a la primera (r1) y la última (r3) repetición. */
        LocalDate hoy(String k) {
            LocalDate r1 = caso.repeticiones().get(0).fechaPrevista();
            LocalDate r3 = caso.repeticiones().get(2).fechaPrevista();
            return switch (k) {
                case "K1" -> r1.minusDays(1);
                case "K2" -> r1;
                case "K3" -> r1.plusDays(1);
                case "K4" -> r3.minusDays(1);
                case "K5" -> r3;
                case "K6" -> r3.plusDays(1);
                default -> throw new IllegalArgumentException(k);
            };
        }

        List<SolicitudSeguimiento> contenidoDelPaciente() {
            return repositorio.falla ? List.of() : repositorio.memoria.buscarPorPaciente(PACIENTE);
        }

        private SolicitudSeguimiento solicitar(String paciente, String tipo, int cada,
                                               UnidadPeriodicidad unidad, LocalDate inicio,
                                               int repeticiones) {
            return solicitudes.solicitar(new DatosSolicitudSeguimiento(paciente, MEDICO, tipo,
                    "Indicación ficticia", "Justificación ficticia", PrioridadSolicitud.ORDINARIO,
                    cada, unidad, inicio, repeticiones, null));
        }

        private SolicitudSeguimiento marcarCitadas(SolicitudSeguimiento s, String c) {
            List<RepeticionSeguimiento> repeticiones = new ArrayList<>();
            for (RepeticionSeguimiento r : s.repeticiones()) {
                boolean citada = "C3".equals(c) || ("C2".equals(c) && r.numero() == s.repeticiones().get(0).numero());
                repeticiones.add(new RepeticionSeguimiento(r.id(), r.idSolicitudSeguimiento(), r.numero(),
                        r.fechaPrevista(), citada ? EstadoRepeticionSeguimiento.CITADA : r.estado()));
            }
            SolicitudSeguimiento nueva = new SolicitudSeguimiento(s.id(), s.dniPaciente(), s.dniMedico(),
                    s.tipoPrueba(), s.indicacionClinica(), s.justificacion(), s.prioridad(),
                    s.periodicidad(), s.fechaInicio(), s.numeroRepeticiones(), s.fechaLimite(), repeticiones);
            repositorio.memoria.guardar(nueva);
            return nueva;
        }

        private SolicitudSeguimiento conPaciente(SolicitudSeguimiento s, String paciente) {
            return new SolicitudSeguimiento(s.id(), paciente, s.dniMedico(), s.tipoPrueba(),
                    s.indicacionClinica(), s.justificacion(), s.prioridad(), s.periodicidad(),
                    s.fechaInicio(), s.numeroRepeticiones(), s.fechaLimite(), s.repeticiones());
        }

        private static int cada(String p) {
            return switch (p) {
                case "P1" -> 1;
                case "P2" -> 2;
                case "P3" -> 12;
                default -> throw new IllegalArgumentException(p);
            };
        }

        private static UnidadPeriodicidad unidad(String u) {
            return switch (u) {
                case "U1" -> UnidadPeriodicidad.DIAS;
                case "U2" -> UnidadPeriodicidad.SEMANAS;
                case "U3" -> UnidadPeriodicidad.MESES;
                default -> throw new IllegalArgumentException(u);
            };
        }
    }
}
