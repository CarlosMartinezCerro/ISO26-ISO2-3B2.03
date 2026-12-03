package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** CdU14, unidad MF ({@code buscarEntreFechas}). Diseño: docs/testing/CdU14-diseno-pruebas.md. */
@DisplayName("CdU14 · CitaRepositorioEnMemoria")
class CitaRepositorioEnMemoriaCdU14Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);

    @Nested
    @DisplayName("MF · Each use")
    class EachUse {

        @Test
        @DisplayName("MF-EU-10: intervalo de todo el calendario")
        void todoElCalendario() {
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            Cita cita = cita(DESDE.atTime(10, 0), EstadoCita.ASIGNADA);
            repositorio.guardar(cita);

            assertEquals(List.of(cita), repositorio.buscarEntreFechas(LocalDate.MIN, LocalDate.MAX));
        }
    }

    @Nested
    @DisplayName("MF · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MF-PW-01 a MF-PW-16 (each use: 01, 02, 03, 05, 07, 09, 11, 13 y 15)")
        @CsvSource(delimiter = '|', value = {
                "MF-PW-01 | P1 G1 | false",
                "MF-PW-02 | P1 G2 | false",
                "MF-PW-03 = MF-DC-02 = MF-MC-01 | P2 G1 | false",
                "MF-PW-04 | P2 G2 | false",
                "MF-PW-05 = MF-DC-01 = MF-MC-03 | P3 G1 | true",
                "MF-PW-06 | P3 G2 | true",
                "MF-PW-07 | P4 G1 | true",
                "MF-PW-08 | P4 G2 | true",
                "MF-PW-09 | P5 G1 | true",
                "MF-PW-10 | P5 G2 | true",
                "MF-PW-11 | P6 G1 | true",
                "MF-PW-12 | P6 G2 | true",
                "MF-PW-13 = MF-MC-02 | P7 G1 | false",
                "MF-PW-14 | P7 G2 | false",
                "MF-PW-15 | P8 G1 | true",
                "MF-PW-16 | P8 G2 | true"})
        void buscarEntreFechasPairwise(String id, String entradas, boolean laDevuelve) {
            String[] codigos = entradas.trim().split(" ");
            LocalDate hasta = codigos[1].equals("G1") ? DESDE : DESDE.plusDays(2);
            CitaRepositorioEnMemoria repositorio = new CitaRepositorioEnMemoria();
            Cita cita = switch (codigos[0]) {
                case "P1" -> null;
                case "P2" -> cita(DESDE.minusDays(1).atTime(23, 59), EstadoCita.ASIGNADA);
                case "P3" -> cita(DESDE.atStartOfDay(), EstadoCita.ASIGNADA);
                case "P4" -> cita(DESDE.atTime(0, 1), EstadoCita.ASIGNADA);
                case "P5" -> cita(hasta.atTime(23, 58), EstadoCita.ASIGNADA);
                case "P6" -> cita(hasta.atTime(23, 59), EstadoCita.ASIGNADA);
                case "P7" -> cita(hasta.plusDays(1).atStartOfDay(), EstadoCita.ASIGNADA);
                default -> cita(DESDE.atTime(10, 0), EstadoCita.CANCELADA);
            };
            if (cita != null) {
                repositorio.guardar(cita);
            }

            assertEquals(laDevuelve ? List.of(cita) : List.of(), repositorio.buscarEntreFechas(DESDE, hasta), id);
            assertEquals(cita == null ? List.of() : List.of(cita),
                    repositorio.buscarEntreFechas(LocalDate.MIN, LocalDate.MAX), id + ": el repositorio no cambia");
        }
    }

    private static Cita cita(LocalDateTime fechaHora, EstadoCita estado) {
        return new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía", fechaHora, "SALA-RX-1", estado);
    }
}
