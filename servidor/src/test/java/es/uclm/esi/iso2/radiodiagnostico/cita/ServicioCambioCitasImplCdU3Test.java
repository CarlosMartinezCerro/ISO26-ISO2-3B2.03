package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · ServicioCambioCitasImpl")
class ServicioCambioCitasImplCdU3Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 12, 0);
    private static final LocalDateTime FECHA_CITA = AHORA.plusHours(2);
    private static final LocalDateTime PROPUESTA = AHORA.plusHours(3);
    private static final String DNI = "12345678Z";
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Nested
    @DisplayName("SC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-EU · Solicitar cambio: clases de equivalencia")
        @CsvFileSource(resources = "/cdu3/servicio-each.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambioEachUse(String id, String escenario, String esperado) {
            for (Caso caso : casos(escenario)) {
                comprobar(caso, esperado, id);
            }
        }
    }

    @Nested
    @DisplayName("SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-PW-01 a SC-PW-06")
        @CsvFileSource(resources = "/cdu3/servicio-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void solicitarCambioPairwise(String id, String cita, String propuesta,
                                     String dni, String historial, String esperado) {
            Caso caso = new Caso("CITA-1", DNI,
                    datos(dni.equals("COINCIDE") ? DNI : "87654321X",
                            propuesta.equals("IGUAL") ? FECHA_CITA : PROPUESTA, "Motivo"),
                    cita.equals("ELEGIBLE") ? cita("ASIGNADA", FECHA_CITA, DNI)
                            : cita(null, FECHA_CITA, DNI),
                    historial.equals("PENDIENTE"), false, false);
            if (propuesta.equals("IGUAL")) {
                assertEquals(caso.cita.fechaHora(), caso.datos.fechaHoraPropuesta(), id);
            }
            comprobar(caso, esperado, id);
        }
    }

    @Nested
    @DisplayName("SC · Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-VL · Longitud de motivo")
        @CsvFileSource(resources = "/cdu3/servicio-limites.csv", delimiter = '|', numLinesToSkip = 1)
        void longitudMotivo(String id, int longitud, String esperado) {
            Caso caso = casoBase();
            caso = new Caso(caso.id, caso.dni, datos(DNI, PROPUESTA, "x".repeat(longitud)),
                    caso.cita, false, false, false);
            comprobar(caso, esperado, id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-VL · Comparaciones temporales estrictas")
        @CsvFileSource(resources = "/cdu3/servicio-fechas-limite.csv", delimiter = '|', numLinesToSkip = 1)
        void limitesTemporales(String id, String escenario, String esperado) {
            Caso caso = switch (escenario) {
                case "PROPUESTA_ANTES" -> new Caso("CITA-1", DNI,
                        datos(DNI, AHORA.minusNanos(1), "Motivo"),
                        cita("ASIGNADA", FECHA_CITA, DNI), false, false, false);
                case "PROPUESTA_AHORA" -> new Caso("CITA-1", DNI,
                        datos(DNI, AHORA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                        false, false, false);
                case "PROPUESTA_DESPUES" -> new Caso("CITA-1", DNI,
                        datos(DNI, AHORA.plusNanos(1), "Motivo"),
                        cita("ASIGNADA", FECHA_CITA, DNI), false, false, false);
                case "CITA_AHORA" -> new Caso("CITA-1", DNI,
                        datos(DNI, PROPUESTA, "Motivo"), cita("ASIGNADA", AHORA, DNI),
                        false, false, false);
                case "CITA_DESPUES" -> new Caso("CITA-1", DNI,
                        datos(DNI, AHORA.plusNanos(2), "Motivo"),
                        cita("ASIGNADA", AHORA.plusNanos(1), DNI), false, false, false);
                case "PROPUESTA_IGUAL_CITA" -> new Caso("CITA-1", DNI,
                        datos(DNI, FECHA_CITA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                        false, false, false);
                default -> throw new IllegalArgumentException(escenario);
            };
            comprobar(caso, esperado, id);
        }
    }

    @Nested
    @DisplayName("SC · Constructores")
    class Constructores {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-CN-01 a SC-CN-03: dependencias obligatorias")
        @CsvFileSource(resources = "/cdu3/servicio-constructores.csv", delimiter = '|', numLinesToSkip = 1)
        void dependenciasObligatorias(String id, String dependencia) {
            FakeCitaRepositorio citas = new FakeCitaRepositorio(cita("ASIGNADA", FECHA_CITA, DNI));
            FakeSolicitudRepositorio cambios = new FakeSolicitudRepositorio(false);
            switch (dependencia) {
                case "CITAS" -> assertThrows(NullPointerException.class,
                        () -> new ServicioCambioCitasImpl(null, cambios, RELOJ), id);
                case "CAMBIOS" -> assertThrows(NullPointerException.class,
                        () -> new ServicioCambioCitasImpl(citas, null, RELOJ), id);
                case "RELOJ" -> assertThrows(NullPointerException.class,
                        () -> new ServicioCambioCitasImpl(citas, cambios, null), id);
                default -> throw new IllegalArgumentException(dependencia);
            }
        }
    }

    private static void comprobar(Caso caso, String esperado, String id) {
        FakeCitaRepositorio citas = new FakeCitaRepositorio(caso.cita);
        citas.fallarAlBuscar = caso.fallarBusqueda;
        FakeSolicitudRepositorio cambios = new FakeSolicitudRepositorio(caso.pendiente);
        cambios.fallarAlGuardar = caso.fallarGuardado;
        ServicioCambioCitasImpl servicio = new ServicioCambioCitasImpl(citas, cambios, RELOJ);

        switch (esperado) {
            case "OK" -> {
                SolicitudCambioCita solicitud = servicio.solicitarCambio(
                        caso.id, caso.dni, caso.datos);
                assertNotNull(solicitud, id);
                assertTrue(solicitud.id().startsWith("CAMBIO-"), id);
                assertEquals("CITA-1", solicitud.idCita(), id);
                assertEquals(DNI, solicitud.dniPaciente(), id);
                assertEquals(caso.cita.fechaHora(), solicitud.fechaHoraActual(), id);
                assertEquals(caso.datos.fechaHoraPropuesta(), solicitud.fechaHoraPropuesta(), id);
                assertEquals(caso.datos.motivo().trim(), solicitud.motivo(), id);
                assertEquals(EstadoSolicitudCambio.PENDIENTE, solicitud.estado(), id);
                assertEquals(solicitud, cambios.guardada, id);
            }
            case "INVALID" -> assertThrows(DatosCambioInvalidosException.class,
                    () -> servicio.solicitarCambio(caso.id, caso.dni, caso.datos), id);
            case "NOT_FOUND" -> assertThrows(CitaNoEncontradaException.class,
                    () -> servicio.solicitarCambio(caso.id, caso.dni, caso.datos), id);
            case "NO_CHANGE" -> assertThrows(CambioNoSolicitableException.class,
                    () -> servicio.solicitarCambio(caso.id, caso.dni, caso.datos), id);
            case "ISE" -> assertThrows(IllegalStateException.class,
                    () -> servicio.solicitarCambio(caso.id, caso.dni, caso.datos), id);
            default -> throw new IllegalArgumentException(esperado);
        }
        if (!esperado.equals("OK")) {
            assertNull(cambios.guardada, id + ": una petición rechazada no se guarda");
        }
    }

    private static List<Caso> casos(String escenario) {
        return switch (escenario) {
            case "SUCCESS_ASSIGNED" -> List.of(casoBase());
            case "SUCCESS_CONFIRMED_TRIM" -> List.of(new Caso(" CITA-1 ", DNI,
                    datos(" 12345678z ", PROPUESTA, " Motivo "),
                    cita("CONFIRMADA", FECHA_CITA, DNI), false, false, false));
            case "ID_INVALID" -> List.of(
                    caso(null, DNI, datos(DNI, PROPUESTA, "Motivo")),
                    caso("", DNI, datos(DNI, PROPUESTA, "Motivo")),
                    caso("   ", DNI, datos(DNI, PROPUESTA, "Motivo")));
            case "ARG_DNI_INVALID" -> List.of(
                    caso("CITA-1", null, datos(DNI, PROPUESTA, "Motivo")),
                    caso("CITA-1", "", datos(DNI, PROPUESTA, "Motivo")),
                    caso("CITA-1", "   ", datos(DNI, PROPUESTA, "Motivo")));
            case "DATOS_NULL" -> List.of(caso("CITA-1", DNI, null));
            case "BODY_DNI_INVALID" -> List.of(
                    caso("CITA-1", DNI, datos(null, PROPUESTA, "Motivo")),
                    caso("CITA-1", DNI, datos("", PROPUESTA, "Motivo")),
                    caso("CITA-1", DNI, datos("  ", PROPUESTA, "Motivo")));
            case "BODY_DNI_MISMATCH" -> List.of(
                    caso("CITA-1", DNI, datos("87654321X", PROPUESTA, "Motivo")));
            case "MOTIVE_INVALID" -> List.of(
                    caso("CITA-1", DNI, datos(DNI, PROPUESTA, null)),
                    caso("CITA-1", DNI, datos(DNI, PROPUESTA, "")),
                    caso("CITA-1", DNI, datos(DNI, PROPUESTA, " \t ")));
            case "MOTIVE_501" -> List.of(caso("CITA-1", DNI,
                    datos(DNI, PROPUESTA, "x".repeat(501))));
            case "PROPOSAL_INVALID" -> List.of(
                    caso("CITA-1", DNI, datos(DNI, null, "Motivo")),
                    caso("CITA-1", DNI, datos(DNI, AHORA, "Motivo")),
                    caso("CITA-1", DNI, datos(DNI, AHORA.minusHours(1), "Motivo")));
            case "CITA_NOT_FOUND_OR_OWNER" -> List.of(
                    new Caso("CITA-1", DNI, datos(DNI, PROPUESTA, "Motivo"),
                            null, false, false, false),
                    new Caso("CITA-1", DNI, datos(DNI, PROPUESTA, "Motivo"),
                            cita("ASIGNADA", FECHA_CITA, "87654321X"), false, false, false));
            case "CITA_NOT_ELIGIBLE" -> List.of(
                    new Caso("CITA-1", DNI, datos(DNI, PROPUESTA, "Motivo"),
                            cita("ASIGNADA", AHORA.minusMinutes(1), DNI), false, false, false),
                    new Caso("CITA-1", DNI, datos(DNI, PROPUESTA, "Motivo"),
                            cita(null, FECHA_CITA, DNI), false, false, false));
            case "PENDING" -> List.of(new Caso("CITA-1", DNI,
                    datos(DNI, PROPUESTA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                    true, false, false));
            case "PROPOSAL_EQUALS_CITA" -> List.of(new Caso("CITA-1", DNI,
                    datos(DNI, FECHA_CITA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                    false, false, false));
            case "LOOKUP_FAILURE" -> List.of(new Caso("CITA-1", DNI,
                    datos(DNI, PROPUESTA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                    false, true, false));
            case "SAVE_FAILURE" -> List.of(new Caso("CITA-1", DNI,
                    datos(DNI, PROPUESTA, "Motivo"), cita("ASIGNADA", FECHA_CITA, DNI),
                    false, false, true));
            default -> throw new IllegalArgumentException(escenario);
        };
    }

    private static Caso casoBase() {
        return caso("CITA-1", DNI, datos(DNI, PROPUESTA, "Motivo"));
    }

    private static Caso caso(String id, String dni, DatosCambioCita datos) {
        return new Caso(id, dni, datos, cita("ASIGNADA", FECHA_CITA, DNI),
                false, false, false);
    }

    private static DatosCambioCita datos(String dni, LocalDateTime propuesta, String motivo) {
        return new DatosCambioCita(dni, propuesta, motivo);
    }

    private static Cita cita(String estado, LocalDateTime fecha, String dni) {
        EstadoCita estadoCita = estado == null ? null : EstadoCita.valueOf(estado);
        return new Cita("CITA-1", "SOL-1", dni, "TAC", fecha, "SALA-1", estadoCita);
    }

    private record Caso(String id, String dni, DatosCambioCita datos, Cita cita,
                        boolean pendiente, boolean fallarBusqueda, boolean fallarGuardado) {
    }

    private static final class FakeCitaRepositorio implements CitaRepositorio {
        private final Cita cita;
        private boolean fallarAlBuscar;

        FakeCitaRepositorio(Cita cita) {
            this.cita = cita;
        }

        @Override public void guardar(Cita cita) { throw new UnsupportedOperationException(); }
        @Override public Optional<Cita> buscarPorSolicitud(String idSolicitud) {
            throw new UnsupportedOperationException();
        }
        @Override public Optional<Cita> buscarPorId(String id) {
            if (fallarAlBuscar) {
                throw new IllegalStateException("fallo de búsqueda");
            }
            return cita != null && cita.id().equals(id) ? Optional.of(cita) : Optional.empty();
        }
        @Override public void actualizar(Cita cita) { throw new UnsupportedOperationException(); }
        @Override public boolean registrarRealizacion(Cita citaRealizada, RealizacionPrueba realizacion) {
            throw new UnsupportedOperationException();
        }
        @Override public Optional<RealizacionPrueba> buscarRealizacionPorCita(String idCita) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean existeCitaEn(String sala, LocalDateTime fechaHora) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion, String idCitaExcluida) {
            throw new UnsupportedOperationException();
        }
        @Override public List<Cita> buscarPorDniPaciente(String dniPaciente) {
            throw new UnsupportedOperationException();
        }
        @Override public List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta) {
            throw new UnsupportedOperationException();
        }
        @Override public int contar() { throw new UnsupportedOperationException(); }
        @Override
        public java.util.Map<EstadoCita, Integer> contarPorEstado() {
            throw new UnsupportedOperationException();
        }
    }

    private static final class FakeSolicitudRepositorio implements SolicitudCambioCitaRepositorio {
        private final boolean pendiente;
        private boolean fallarAlGuardar;
        private SolicitudCambioCita guardada;

        FakeSolicitudRepositorio(boolean pendiente) {
            this.pendiente = pendiente;
        }

        @Override
        public void guardar(SolicitudCambioCita solicitud) {
            if (fallarAlGuardar) {
                throw new IllegalStateException("fallo de guardado");
            }
            guardada = solicitud;
        }

        @Override
        public List<SolicitudCambioCita> buscarPorCita(String idCita) {
            if (pendiente) {
                return List.of(new SolicitudCambioCita("CAMBIO-PREVIO", idCita, DNI,
                        FECHA_CITA, PROPUESTA, "Motivo anterior",
                        EstadoSolicitudCambio.PENDIENTE, AHORA.minusMinutes(1)));
            }
            return new ArrayList<>();
        }
    }
}
