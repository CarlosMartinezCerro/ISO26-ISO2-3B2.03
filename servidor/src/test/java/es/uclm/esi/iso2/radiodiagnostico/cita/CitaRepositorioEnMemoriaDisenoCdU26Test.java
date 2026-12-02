package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU26, unidades MS y MA. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link CitaRepositorioEnMemoriaCdU26Test}.
 */
@DisplayName("CdU26 · CitaRepositorioEnMemoria")
class CitaRepositorioEnMemoriaDisenoCdU26Test {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Nested
    @DisplayName("MS y MA · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MS-EU-01 a MS-EU-11")
        @CsvSource(delimiter = '|', value = {
                "MS-EU-01 = MS-PW-01 | P1 X1 D1 | false",
                "MS-EU-03 | P3 X1 D1 | true",
                "MS-EU-05 = MS-PW-13 | P5 X1 D1 | true",
                "MS-EU-09 = MS-PW-06 | P2 X3 D1 | true",
                "MS-EU-10 = MS-PW-04 | P2 X1 D2 | false",
                "MS-EU-11 | P4 X1 D3 | true",
                "MS-EU-12 = MS-PW-23 = MS-DC-05 | P8 X1 D1 | false"})
        void solapeEachUse(String id, String entradas, boolean esperado) {
            comprobarSolape(id, entradas, esperado);
        }

        @Test
        @DisplayName("MA-EU-09 = MA-DC-03: actualizar una cita que no está")
        void actualizarUnaCitaQueNoEsta() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            Cita guardada = guardada("CITA-1", "Cambio anterior", 2);
            repositorio.guardar(guardada);

            repositorio.actualizar(nueva("CITA-9", "Nuevo motivo", 3));

            assertEquals(Optional.of(guardada), repositorio.buscarPorId("CITA-1"));
            assertEquals(Optional.empty(), repositorio.buscarPorId("CITA-9"));
        }
    }

    @Nested
    @DisplayName("MS y MA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MS-PW-01 a MS-PW-22")
        @CsvSource(delimiter = '|', value = {
                "MS-PW-02 | P1 X2 D2 | false",
                "MS-PW-03 | P1 X3 D3 | false",
                "MS-PW-07 | P3 X1 D3 | true",
                "MS-PW-08 | P3 X2 D1 | false",
                "MS-PW-09 | P3 X3 D2 | false",
                "MS-PW-11 | P4 X2 D3 | false",
                "MS-PW-12 | P4 X3 D2 | false",
                "MS-PW-14 | P5 X2 D2 | false",
                "MS-PW-15 | P5 X3 D3 | true",
                "MS-PW-17 | P6 X2 D2 | false",
                "MS-PW-18 | P6 X3 D3 | true",
                "MS-PW-20 | P7 X2 D2 | false",
                "MS-PW-21 | P7 X3 D3 | false",
                "MS-PW-22 | P2 X1 D3 | true",
                "MS-PW-24 | P8 X2 D2 | false",
                "MS-PW-25 | P8 X3 D3 | false"})
        void solapePairwise(String id, String entradas, boolean esperado) {
            comprobarSolape(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MA-PW-01 a MA-PW-08")
        @CsvSource(delimiter = '|', value = {
                "MA-PW-01 | H1 V1 | | 0",
                "MA-PW-02 | H1 V2 | Nuevo motivo | 3",
                "MA-PW-03 | H1 V3 | Nuevo motivo | 1",
                "MA-PW-04 | H1 V4 | | 5",
                "MA-PW-05 = MA-DC-01 | H2 V1 | Cambio anterior | 2",
                "MA-PW-06 = MA-DC-02 | H2 V2 | Nuevo motivo | 3",
                "MA-PW-07 | H2 V3 | Nuevo motivo | 2",
                "MA-PW-08 | H2 V4 | Cambio anterior | 5"})
        void actualizarPairwise(String id, String entradas, String motivo, int contador) {
            String[] codigos = entradas.trim().split(" ");
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            repositorio.guardar(codigos[0].equals("H1") ? guardada("CITA-1", null, 0)
                    : guardada("CITA-1", "Cambio anterior", 2));

            repositorio.actualizar(switch (codigos[1]) {
                case "V1" -> nueva("CITA-1", null, 0);
                case "V2" -> nueva("CITA-1", "Nuevo motivo", 3);
                case "V3" -> nueva("CITA-1", "Nuevo motivo", 1);
                default -> nueva("CITA-1", null, 5);
            });

            assertEquals(Optional.of(nueva("CITA-1", motivo, contador)), repositorio.buscarPorId("CITA-1"), id);
        }
    }

    /**
     * P: posición de CITA-2 respecto a INICIO (P8: misma sala y hora, pero CANCELADA);
     * X: id excluido; D: duración (apartado 4.5).
     */
    private static void comprobarSolape(String id, String entradas, boolean esperado) {
        String[] codigos = entradas.trim().split(" ");
        CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
        int[] minutos = {0, 0, 29, 30, -29, -30, 0, 0};
        int p = Integer.parseInt(codigos[0].substring(1));
        if (p > 1) {
            repositorio.guardar(new Cita("CITA-2", "SOL-2", "FICTICIO-002", "TAC",
                    INICIO.plusMinutes(minutos[p - 1]), p == 7 ? "SALA-RX-2" : "SALA-RX-1",
                    p == 8 ? EstadoCita.CANCELADA : EstadoCita.ASIGNADA));
        }
        String excluida = switch (codigos[1]) {
            case "X1" -> "CITA-X";
            case "X2" -> "CITA-2";
            default -> null;
        };
        Duration duracion = Duration.ofMinutes(switch (codigos[2]) {
            case "D1" -> 30;
            case "D2" -> 0;
            default -> 60;
        });

        assertEquals(esperado, repositorio.existeSolapamiento("SALA-RX-1", INICIO, duracion, excluida), id);
    }

    /** Cita guardada (H): ASIGNADA el día de FECHA. */
    private static Cita guardada(String id, String motivo, int contador) {
        return new Cita(id, "SOL-1", "FICTICIO-001", "Radiografía", FECHA, "SALA-RX-1",
                EstadoCita.ASIGNADA, motivo, contador);
    }

    /** Versión nueva (V): CONFIRMADA y un día después, para comprobar que el resto de campos se sustituye. */
    private static Cita nueva(String id, String motivo, int contador) {
        return new Cita(id, "SOL-1", "FICTICIO-001", "Radiografía", FECHA.plusDays(1), "SALA-RX-1",
                EstadoCita.CONFIRMADA, motivo, contador);
    }
}
