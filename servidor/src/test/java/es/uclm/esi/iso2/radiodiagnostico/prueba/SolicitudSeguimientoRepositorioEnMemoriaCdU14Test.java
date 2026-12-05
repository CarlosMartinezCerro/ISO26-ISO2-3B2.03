package es.uclm.esi.iso2.radiodiagnostico.prueba;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** CdU14, unidad MM ({@code buscarPorMedico}). Diseño: docs/testing/CdU14-diseno-pruebas.md. */
@DisplayName("CdU14 · SolicitudSeguimientoRepositorioEnMemoria")
class SolicitudSeguimientoRepositorioEnMemoriaCdU14Test {

    private static final String[] DNI = {"00000001R", "00000001r", "00000009X", null, " 00000001R "};

    @Nested
    @DisplayName("MM · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MM-PW-01 a MM-PW-10 (each use: 01, 02, 03, 05, 07 y 09)")
        @CsvSource(delimiter = '|', value = {
                "MM-PW-01 = MM-DC-01 | K1 R1 | SEG-1, SEG-2",
                "MM-PW-02 | K1 R2 | ",
                "MM-PW-03 | K2 R1 | SEG-1, SEG-2",
                "MM-PW-04 | K2 R2 | ",
                "MM-PW-05 | K3 R1 | ",
                "MM-PW-06 | K3 R2 | ",
                "MM-PW-07 | K4 R1 | ",
                "MM-PW-08 | K4 R2 | ",
                "MM-PW-09 | K5 R1 | ",
                "MM-PW-10 | K5 R2 | "})
        void buscarPorMedicoPairwise(String id, String entradas, String esperados) {
            String[] codigos = entradas.trim().split(" ");
            SolicitudSeguimientoRepositorioEnMemoria repositorio = new SolicitudSeguimientoRepositorioEnMemoria();
            if (codigos[1].equals("R1")) {
                repositorio.guardar(seguimiento("SEG-1", "00000001R", "FICTICIO-001"));
                repositorio.guardar(seguimiento("SEG-2", "00000001R", "FICTICIO-002"));
                repositorio.guardar(seguimiento("SEG-3", "00000002W", "FICTICIO-003"));
            }
            List<String> antes = ids(repositorio, "00000001R");

            List<String> ids = repositorio.buscarPorMedico(DNI[Integer.parseInt(codigos[0].substring(1)) - 1])
                    .stream().map(SolicitudSeguimiento::id).toList();

            assertEquals(esperados == null ? List.of() : Arrays.asList(esperados.split(", ")), ids, id);
            assertEquals(antes, ids(repositorio, "00000001R"), id + ": el repositorio no cambia");
        }
    }

    private static List<String> ids(SolicitudSeguimientoRepositorioEnMemoria repositorio, String dni) {
        return repositorio.buscarPorMedico(dni).stream().map(SolicitudSeguimiento::id).toList();
    }

    private static SolicitudSeguimiento seguimiento(String id, String medico, String paciente) {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        return new SolicitudSeguimiento(id, paciente, medico, "Ecografía", "Control ficticio", "Justificación ficticia",
                PrioridadSolicitud.ORDINARIO, new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES), inicio, 1, null,
                List.of(new RepeticionSeguimiento(id + "-1", id, 1, inicio, EstadoRepeticionSeguimiento.PENDIENTE_CITA)));
    }
}
