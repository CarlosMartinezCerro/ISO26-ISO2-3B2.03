package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU4, unidades SP y SK. Diseño: docs/testing/CdU4-diseno-pruebas.md.
 * El servicio del CdU27 al que delega es el real, con repositorios en memoria y un reloj fijo,
 * para poder comprobar las postcondiciones (cita, solicitud y registro de cancelaciones).
 * Los casos de decisiones y MC/DC repiten entradas de each use (apartados 8 y 9): se indican en el id.
 */
@DisplayName("CdU4 · ServicioCancelacionCitasPacienteImpl")
class ServicioCancelacionCitasPacienteImplCdU4Test {

    private static final String ID_CITA = "CITA-SOL-001";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 3, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    @Nested
    @DisplayName("SP y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SP-EU-01 a SP-EU-06: cancelaciones válidas")
        @CsvSource(delimiter = '|', value = {
                "SP-EU-01 = SP-MC-03 | I1 D1 M1 E1 H1 R1 | OK",
                "SP-EU-02 | I3 D2 M2 E2 H2 R2 | OK",
                "SP-EU-03 | I1 D3 M3 E1 H4 R1 | OK",
                "SP-EU-04 | I3 D1 M4 E2 H1 R2 | OK",
                "SP-EU-05 | I1 D2 M5 E1 H2 R1 | OK",
                "SP-EU-06 | I3 D3 M10 E2 H4 R2 | OK"})
        void cancelacionesValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SP-EU-07 a SP-EU-26: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SP-EU-07 | I2 D1 M1 E1 H1 R1 | NE",
                "SP-EU-08 | I4 D1 M1 E1 H1 R1 | DI(código de la cita)",
                "SP-EU-09 = SP-MC-02 | I5 D1 M1 E1 H1 R1 | DI(código de la cita)",
                "SP-EU-10 = SP-MC-01 | I6 D1 M1 E1 H1 R1 | DI(código de la cita)",
                "SP-EU-11 | I1 D4 M1 E1 H1 R1 | NE",
                "SP-EU-12 | I1 D5 M1 E1 H1 R1 | DI(DNI del paciente)",
                "SP-EU-13 | I1 D6 M1 E1 H1 R1 | DI(DNI del paciente)",
                "SP-EU-14 | I1 D7 M1 E1 H1 R1 | DI(DNI del paciente)",
                "SP-EU-15 | I1 D1 M6 E1 H1 R1 | DI(longitud)",
                "SP-EU-16 | I1 D1 M7 E1 H1 R1 | DI(motivo)",
                "SP-EU-17 | I1 D1 M8 E1 H1 R1 | DI(motivo)",
                "SP-EU-18 | I1 D1 M9 E1 H1 R1 | DI(motivo)",
                "SP-EU-19 | I1 D1 M1 E3 H1 R1 | NC",
                "SP-EU-20 | I1 D1 M1 E4 H1 R1 | NC",
                "SP-EU-21 | I1 D1 M1 E1 H3 R1 | NC",
                "SP-EU-22 | I1 D1 M1 E1 H1 R3 | ISE",
                "SP-EU-23 | I1 D1 M1 E1 H1 R4 | ISE",
                "SP-EU-24 | I1 D1 M1 E1 H1 R5 | ISE",
                "SP-EU-25 | I1 D1 M1 E1 H1 R6 | ISE",
                "SP-EU-26 | I1 D1 M1 E1 H1 R7 | NE"})
        void unValorInvalidoEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio de citas es obligatorio")
        void repositorioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ServicioCancelacionCitasPacienteImpl(null,
                    new ServicioCancelacionCitasImpl(new CitaRepositorioEnMemoria(),
                            new SolicitudRepositorioEnMemoria(), new CancelacionRepositorioEnMemoria(), RELOJ)));
        }

        @Test
        @DisplayName("SK-EU-03: el servicio de cancelación es obligatorio")
        void servicioNuloEachUse() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioCancelacionCitasPacienteImpl(new CitaRepositorioEnMemoria(), null));
        }
    }

    @Nested
    @DisplayName("SP · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SP-PW-01 a SP-PW-71")
        @CsvFileSource(resources = "/cdu4/sp-pairwise.csv", delimiter = '|')
        void casosPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("SP · Valores límite de la fecha")
    class ValoresLimite {

        @Test
        @DisplayName("SP-VL-01: la cita es justo ahora (= SP-EU-02): todavía se puede cancelar")
        void citaJustoAhora() {
            comprobar("SP-VL-01", "I1 D1 M1 E1 H2 R1", "OK");
        }

        @Test
        @DisplayName("SP-VL-02: la cita fue hace un minuto (= SP-EU-21): ya no se puede cancelar")
        void citaHaceUnMinuto() {
            comprobar("SP-VL-02", "I1 D1 M1 E1 H3 R1", "NC");
        }
    }

    /**
     * Comprueba el resultado y la postcondición: PC1 si es OK (la cita y su solicitud quedan CANCELADA
     * y se registra la cancelación); PC2 en el resto (no cambia nada).
     */
    private static void comprobar(String id, String entradas, String esperado) {
        Caso caso = new Caso(entradas);

        if (esperado.equals("OK")) {
            Cancelacion cancelacion = caso.servicio.cancelarCita(caso.idCita, caso.dni, caso.motivo);

            Cita cancelada = conEstado(caso.original, EstadoCita.CANCELADA);
            assertEquals(cancelada, cancelacion.cita(), id);
            assertEquals(caso.motivo.trim(), cancelacion.motivo(), id);
            assertEquals(AHORA, cancelacion.fechaCancelacion(), id);
            assertEquals(cancelada, caso.citas.guardada(), id + " (PC1: cita)");
            caso.solicitudOriginal.ifPresent(solicitud -> assertEquals(
                    solicitud.conEstado(EstadoSolicitud.CANCELADA),
                    caso.solicitudes.buscarPorId(solicitud.id()).orElseThrow(), id + " (PC1: solicitud)"));
            assertEquals(List.of(cancelacion), caso.cancelaciones.buscarTodas(), id + " (PC1: registro)");
            return;
        }

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> caso.servicio.cancelarCita(caso.idCita, caso.dni, caso.motivo), id);
        if (esperado.startsWith("DI(")) {
            assertEquals(DatosCancelacionInvalidosException.class, error.getClass(), id);
            List<String> campos = Arrays.asList(esperado.substring(3, esperado.length() - 1).split(", "));
            assertTrue(campos.stream().anyMatch(campo -> nombraElCampo(error.getMessage(), campo)),
                    id + ": el mensaje «" + error.getMessage() + "» no nombra " + campos);
        } else {
            Class<?> clase = switch (esperado) {
                case "NE" -> CitaNoEncontradaException.class;
                case "NC" -> CitaNoCancelableException.class;
                case "ISE" -> IllegalStateException.class;
                default -> null;
            };
            if (clase == null) {
                fail(id + ": resultado esperado desconocido " + esperado);
            }
            assertEquals(clase, error.getClass(), id);
        }
        assertEquals(caso.original, caso.citas.guardada(), id + " (PC2: cita)");
        caso.solicitudOriginal.ifPresent(solicitud -> assertEquals(solicitud,
                caso.solicitudes.buscarPorId(solicitud.id()).orElseThrow(), id + " (PC2: solicitud)"));
        assertEquals(List.of(), caso.cancelaciones.buscarTodas(), id + " (PC2: registro)");
    }

    private static boolean nombraElCampo(String mensaje, String campo) {
        return campo.equals("longitud")
                ? mensaje.equals("El motivo no puede superar los 200 caracteres.")
                : mensaje.equals("El campo " + campo + " es obligatorio.");
    }

    private static Cita conEstado(Cita cita, EstadoCita estado) {
        return new Cita(cita.id(), cita.idSolicitud(), cita.dniPaciente(), cita.tipoPrueba(),
                cita.fechaHora(), cita.sala(), estado);
    }

    /** Traduce los códigos del apartado 4.1 del diseño a parámetros, cita guardada y repositorios. */
    private static final class Caso {

        private static final Map<String, String> TEXTOS = new HashMap<>();

        static {
            String[][] textos = {
                    {"I1", ID_CITA}, {"I2", "CITA-SOL-999"}, {"I3", " CITA-SOL-001 "},
                    {"I4", ""}, {"I5", " "}, {"I6", null},
                    {"D1", "12345678Z"}, {"D2", "12345678z"}, {"D3", " 12345678Z "},
                    {"D4", "00000000T"}, {"D5", ""}, {"D6", " "}, {"D7", null},
                    {"M1", "No puedo acudir ese día"}, {"M2", "X"}, {"M3", "XY"},
                    {"M4", "a".repeat(199)}, {"M5", "a".repeat(200)}, {"M6", "a".repeat(201)},
                    {"M7", ""}, {"M8", " "}, {"M9", null}, {"M10", " " + "a".repeat(200) + " "}};
            for (String[] texto : textos) {
                TEXTOS.put(texto[0], texto[1]);
            }
        }

        final String idCita;
        final String dni;
        final String motivo;
        final Cita original;
        final Optional<SolicitudPrueba> solicitudOriginal;
        final CitasFalsas citas = new CitasFalsas();
        final SolicitudesFalsas solicitudes = new SolicitudesFalsas();
        final CancelacionesFalsas cancelaciones = new CancelacionesFalsas();
        final ServicioCancelacionCitasPacienteImpl servicio;

        Caso(String entradas) {
            Map<Character, String> codigos = new HashMap<>();
            for (String codigo : entradas.trim().split("\\s+")) {
                codigos.put(codigo.charAt(0), codigo);
            }
            idCita = texto(codigos.get('I'));
            dni = texto(codigos.get('D'));
            motivo = texto(codigos.get('M'));
            String repositorio = codigos.get('R');
            original = new Cita(ID_CITA, "SOL-001", repositorio.equals("R7") ? null : "12345678Z",
                    "Radiografía", fecha(codigos.get('H')), "SALA-RX-1", estado(codigos.get('E')));
            citas.guardar(original);
            if (repositorio.equals("R2")) {
                solicitudOriginal = Optional.empty();
            } else {
                solicitudOriginal = Optional.of(new SolicitudPrueba("SOL-001", "12345678Z", "Radiografía",
                        PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA));
                solicitudes.guardar(solicitudOriginal.get());
            }
            citas.fallaAlBuscar = repositorio.equals("R3");
            citas.fallaAlActualizar = repositorio.equals("R4");
            solicitudes.fallaAlGuardar = repositorio.equals("R5");
            cancelaciones.fallaAlGuardar = repositorio.equals("R6");
            servicio = new ServicioCancelacionCitasPacienteImpl(citas,
                    new ServicioCancelacionCitasImpl(citas, solicitudes, cancelaciones, RELOJ));
        }

        private static String texto(String codigo) {
            if (!TEXTOS.containsKey(codigo)) {
                throw new IllegalArgumentException("Código desconocido: " + codigo);
            }
            return TEXTOS.get(codigo);
        }

        private static LocalDateTime fecha(String codigo) {
            return switch (codigo) {
                case "H1" -> LocalDateTime.of(2099, 1, 1, 9, 30);
                case "H2" -> AHORA;
                case "H3" -> AHORA.minusMinutes(1);
                case "H4" -> AHORA.plusMinutes(1);
                default -> throw new IllegalArgumentException(codigo);
            };
        }

        private static EstadoCita estado(String codigo) {
            return switch (codigo) {
                case "E1" -> EstadoCita.ASIGNADA;
                case "E2" -> EstadoCita.CONFIRMADA;
                case "E3" -> EstadoCita.REALIZADA;
                case "E4" -> EstadoCita.CANCELADA;
                default -> throw new IllegalArgumentException(codigo);
            };
        }
    }

    /** Citas en memoria que pueden fallar al buscar (R3) o al actualizar (R4). */
    private static final class CitasFalsas extends CitaRepositorioEnMemoria {

        boolean fallaAlBuscar;
        boolean fallaAlActualizar;

        @Override
        public Optional<Cita> buscarPorId(String id) {
            if (fallaAlBuscar) {
                throw new IllegalStateException("No se pudo buscar la cita.");
            }
            return super.buscarPorId(id);
        }

        @Override
        public void actualizar(Cita cita) {
            if (fallaAlActualizar) {
                throw new IllegalStateException("No se pudo actualizar la cita.");
            }
            super.actualizar(cita);
        }

        /** La cita guardada, sin pasar por los fallos simulados. */
        Cita guardada() {
            return super.buscarPorId(ID_CITA).orElseThrow();
        }
    }

    /** Solicitudes en memoria que pueden fallar al guardar (R5). */
    private static final class SolicitudesFalsas extends SolicitudRepositorioEnMemoria {

        boolean fallaAlGuardar;
        private boolean yaHaFallado;

        @Override
        public void guardar(SolicitudPrueba solicitud) {
            // Falla solo la primera vez (al cancelar): la vuelta atrás del servicio sí debe poder guardar.
            if (fallaAlGuardar && !yaHaFallado) {
                yaHaFallado = true;
                throw new IllegalStateException("No se pudo guardar la solicitud.");
            }
            super.guardar(solicitud);
        }
    }

    /** Registro de cancelaciones en memoria que puede fallar al guardar (R6). */
    private static final class CancelacionesFalsas extends CancelacionRepositorioEnMemoria {

        boolean fallaAlGuardar;

        @Override
        public void guardar(Cancelacion cancelacion) {
            if (fallaAlGuardar) {
                throw new IllegalStateException("No se pudo registrar la cancelación.");
            }
            super.guardar(cancelacion);
        }
    }
}
