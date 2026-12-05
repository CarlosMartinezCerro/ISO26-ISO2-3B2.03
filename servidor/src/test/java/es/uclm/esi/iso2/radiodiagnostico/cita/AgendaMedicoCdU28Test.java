package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de {@link AgendaMedico} diseñadas en {@code docs/testing/CdU28-diseno-pruebas.md}
 * (unidades AC {@code contiene} y AS {@code seSolapaCon}): valores límite y MC/DC.
 * Agenda de referencia: 16/03/2027, SALA-1, 09:00-14:00.
 */
@DisplayName("CdU28 · Agenda del médico: citas dentro y solapamientos")
class AgendaMedicoCdU28Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(14, 0), "SALA-1");

    @Nested
    @DisplayName("AC · contiene")
    class Contiene {

        @ParameterizedTest(name = "{0} · cita {1} {2} en {3} → {4}")
        @CsvSource({
                "AC-VL-01, 2027-03-16, 08:59, SALA-1, false",  // inicio - 1 min
                "AC-VL-02, 2027-03-16, 09:00, SALA-1, true",   // inicio
                "AC-VL-03, 2027-03-16, 09:01, SALA-1, true",   // inicio + 1 min
                "AC-VL-04, 2027-03-16, 13:29, SALA-1, true",   // acaba 1 min antes del fin
                "AC-VL-05, 2027-03-16, 13:30, SALA-1, true",   // acaba justo en el fin
                "AC-VL-06, 2027-03-16, 13:31, SALA-1, false",  // acaba 1 min después del fin
                "AC-MC-01, 2027-03-17, 10:00, SALA-1, false",  // otro día
                "AC-MC-02, 2027-03-16, 10:00, SALA-2, false",  // otra sala
                "AC-MC-03, 2027-03-16, 10:00, sala-1, true",   // misma sala con otras mayúsculas
                "AC-CJ-01, 2027-03-16, 23:45, SALA-1, false",  // la cita acaba al día siguiente
        })
        @DisplayName("AC · valores límite y MC/DC (apartados 4.6 y 9)")
        void contiene(String id, String fecha, String hora, String sala, boolean esperado) {
            Cita cita = new Cita("C-1", "S-1", "FICTICIO-001", "Radiografía",
                    LocalDateTime.of(LocalDate.parse(fecha), LocalTime.parse(hora)), sala, EstadoCita.ASIGNADA);
            assertEquals(esperado, AGENDA.contiene(cita), id);
        }

        @ParameterizedTest(name = "{0} · {1} → false")
        @CsvSource({"AC-MC-04, cita nula", "AC-MC-05, cita sin fecha", "AC-MC-06, cita sin sala"})
        @DisplayName("AC · datos que faltan en la cita (apartado 9)")
        void incompleta(String id, String caso) {
            Cita cita = switch (caso) {
                case "cita nula" -> null;
                case "cita sin fecha" -> new Cita("C-1", "S-1", "F", "R", null, "SALA-1", EstadoCita.ASIGNADA);
                default -> new Cita("C-1", "S-1", "F", "R", DIA.atTime(10, 0), null, EstadoCita.ASIGNADA);
            };
            assertEquals(false, AGENDA.contiene(cita), id);
        }
    }

    @Nested
    @DisplayName("AS · seSolapaCon")
    class SeSolapa {

        @ParameterizedTest(name = "{0} · otra {1} {2}-{3} en {4} → {5}")
        @CsvSource({
                "AS-VL-01, 2027-03-16, 14:00, 16:00, SALA-1, false", // empieza justo cuando acaba (se tocan)
                "AS-VL-02, 2027-03-16, 13:30, 16:00, SALA-1, true",  // empieza 30 min antes del fin
                "AS-VL-03, 2027-03-16, 07:00, 09:00, SALA-1, false", // acaba justo cuando empieza
                "AS-VL-04, 2027-03-16, 07:00, 09:30, SALA-1, true",  // acaba 30 min después del inicio
                "AS-MC-01, 2027-03-16, 10:00, 12:00, SALA-1, true",  // todas las condiciones V
                "AS-MC-02, 2027-03-17, 10:00, 12:00, SALA-1, false", // otro día
                "AS-MC-03, 2027-03-16, 10:00, 12:00, SALA-2, false", // otra sala
                "AS-MC-04, 2027-03-16, 10:00, 12:00, sala-1, true",  // mayúsculas distintas
                "AS-MC-05, 2027-03-16, 08:00, 20:00, SALA-1, true",  // la otra contiene a esta
        })
        @DisplayName("AS · valores límite y MC/DC (apartados 4.6 y 9)")
        void seSolapa(String id, String fecha, String inicio, String fin, String sala, boolean esperado) {
            AgendaMedico otra = new AgendaMedico("00000002W", LocalDate.parse(fecha), LocalTime.parse(inicio),
                    LocalTime.parse(fin), sala);
            assertEquals(esperado, AGENDA.seSolapaCon(otra), id);
            assertEquals(esperado, otra.seSolapaCon(AGENDA), id + ": es simétrico");
        }

        @ParameterizedTest(name = "{0} · otra nula → false")
        @CsvSource("AS-MC-06")
        @DisplayName("AS · otra agenda nula (apartado 9)")
        void nula(String id) {
            assertEquals(false, AGENDA.seSolapaCon(null), id);
        }
    }
}
