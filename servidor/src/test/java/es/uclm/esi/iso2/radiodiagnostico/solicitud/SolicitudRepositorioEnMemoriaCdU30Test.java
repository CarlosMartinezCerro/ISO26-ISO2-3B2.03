package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU30, unidades MP ({@link SolicitudRepositorioEnMemoria#cambiarPrioridadPendiente}) e IP (la versión
 * {@code default} de {@link SolicitudRepositorio}, la que usan los dobles). Se añadieron al corregir PX-1:
 * diseño en el anexo C de docs/testing/CdU30-diseno-pruebas.md. Datos ficticios (RGPD).
 */
@DisplayName("CdU30 · cambiarPrioridadPendiente")
class SolicitudRepositorioEnMemoriaCdU30Test {

    private static final LocalDateTime CREADA = LocalDateTime.of(2026, 12, 1, 9, 0);

    @Nested
    @DisplayName("MP e IP · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MP-PW-01 a MP-PW-08 (each use: 01, 02, 03, 05 y 07)")
        @CsvSource(delimiter = '|', value = {
                "MP-PW-01 = MP-DC-02 = MP-MC-04 | E1 X1 | true",
                "MP-PW-02 = MP-MC-03 | E1 X2 | false",
                "MP-PW-03 = MP-MC-02 | E2 X1 | false",
                "MP-PW-04 | E2 X2 | false",
                "MP-PW-05 | E3 X1 | false",
                "MP-PW-06 | E3 X2 | false",
                "MP-PW-07 = MP-DC-01 = MP-MC-01 | E4 X1 | false",
                "MP-PW-08 | E4 X2 | false"})
        void enMemoriaPairwise(String id, String entradas, boolean cambia) {
            comprobar(id, entradas, cambia, new SolicitudRepositorioEnMemoria());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("IP-PW-01 a IP-PW-08 (each use: 01, 02, 03, 05 y 07)")
        @CsvSource(delimiter = '|', value = {
                "IP-PW-01 = IP-DC-02 = IP-MC-04 | E1 X1 | true",
                "IP-PW-02 = IP-MC-03 | E1 X2 | false",
                "IP-PW-03 = IP-MC-02 | E2 X1 | false",
                "IP-PW-04 | E2 X2 | false",
                "IP-PW-05 | E3 X1 | false",
                "IP-PW-06 | E3 X2 | false",
                "IP-PW-07 = IP-DC-01 = IP-MC-01 | E4 X1 | false",
                "IP-PW-08 | E4 X2 | false"})
        void porDefectoPairwise(String id, String entradas, boolean cambia) {
            comprobar(id, entradas, cambia, new RepositorioMinimo());
        }
    }

    /** E: estado de SOL-001 (E4: no existe); X: la prioridad esperada coincide (X1) o no (X2). */
    private static void comprobar(String id, String entradas, boolean cambia, SolicitudRepositorio repositorio) {
        String[] codigos = entradas.trim().split(" ");
        EstadoSolicitud estado = switch (codigos[0]) {
            case "E1" -> EstadoSolicitud.PENDIENTE;
            case "E2" -> EstadoSolicitud.CITADA;
            case "E3" -> EstadoSolicitud.CANCELADA;
            default -> null;
        };
        SolicitudPrueba guardada = estado == null ? null
                : new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                        PrioridadSolicitud.ORDINARIO, estado, CREADA);
        if (guardada != null) {
            repositorio.guardar(guardada);
        }
        PrioridadSolicitud esperada = codigos[1].equals("X1") ? PrioridadSolicitud.ORDINARIO : PrioridadSolicitud.PREFERENTE;

        assertEquals(cambia, repositorio.cambiarPrioridadPendiente("SOL-001", esperada, PrioridadSolicitud.URGENTE), id);

        Optional<SolicitudPrueba> despues = repositorio.buscarPorId("SOL-001");
        if (cambia) {
            // El médico y la fecha se conservan.
            assertEquals(Optional.of(guardada.conPrioridad(PrioridadSolicitud.URGENTE)), despues, id);
        } else {
            assertEquals(Optional.ofNullable(guardada), despues, id + ": el repositorio no cambia");
        }
    }

    /** Repositorio que solo implementa lo obligatorio, para usar la versión {@code default} del método. */
    private static final class RepositorioMinimo implements SolicitudRepositorio {
        private final Map<String, SolicitudPrueba> solicitudes = new LinkedHashMap<>();

        @Override
        public Optional<SolicitudPrueba> buscarPorId(String id) {
            return Optional.ofNullable(solicitudes.get(id));
        }

        @Override
        public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
            return solicitudes.values().stream().filter(s -> s.estado() == estado).toList();
        }

        @Override
        public List<SolicitudPrueba> buscarPorPaciente(String dniPaciente) {
            return List.of();
        }

        @Override
        public void guardar(SolicitudPrueba solicitud) {
            solicitudes.put(solicitud.id(), solicitud);
        }

        @Override
        public int contar() {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Map<PrioridadSolicitud, Integer> contarPorPrioridad() {
            throw new UnsupportedOperationException();
        }
    }
}
