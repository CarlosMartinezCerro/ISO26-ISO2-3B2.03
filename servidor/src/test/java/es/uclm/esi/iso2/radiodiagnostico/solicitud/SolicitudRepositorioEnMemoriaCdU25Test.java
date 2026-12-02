package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CdU25, unidades SB, SE y SG: lo que el CdU25 usa de {@link SolicitudRepositorioEnMemoria}.
 * Diseño: docs/testing/CdU25-diseno-pruebas.md. Precondición: SOL-001 pendiente y SOL-002 citada.
 */
@DisplayName("CdU25 · SolicitudRepositorioEnMemoria")
class SolicitudRepositorioEnMemoriaCdU25Test {

    private static final SolicitudPrueba SOL_001 = new SolicitudPrueba("SOL-001", "12345678Z", "Radiografía",
            PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE);
    private static final SolicitudPrueba SOL_002 = new SolicitudPrueba("SOL-002", "01234567L", "TAC",
            PrioridadSolicitud.URGENTE, EstadoSolicitud.CITADA);

    private SolicitudRepositorioEnMemoria repositorio;

    @BeforeEach
    void preparar() {
        repositorio = new SolicitudRepositorioEnMemoria();
        repositorio.guardar(SOL_001);
        repositorio.guardar(SOL_002);
    }

    @Test
    @DisplayName("SB-EU-01: buscar una solicitud que existe")
    void buscarExistente() {
        assertEquals(Optional.of(SOL_001), repositorio.buscarPorId("SOL-001"));
    }

    @Test
    @DisplayName("SB-EU-02 y SB-EU-03: buscar una que no existe o con id null")
    void buscarInexistenteONula() {
        assertTrue(repositorio.buscarPorId("SOL-999").isEmpty());
        assertTrue(repositorio.buscarPorId(null).isEmpty());
    }

    @Test
    @DisplayName("SE-EU-01 y SE-EU-02: buscar por estado separa pendientes y citadas")
    void buscarPorEstado() {
        assertEquals(List.of(SOL_001), repositorio.buscarPorEstado(EstadoSolicitud.PENDIENTE));
        assertEquals(List.of(SOL_002), repositorio.buscarPorEstado(EstadoSolicitud.CITADA));
    }

    @Test
    @DisplayName("SG-EU-01: guardar una solicitud nueva la añade al final")
    void guardarNueva() {
        SolicitudPrueba nueva = new SolicitudPrueba("SOL-003", "87654321X", "Ecografía",
                PrioridadSolicitud.PREFERENTE, EstadoSolicitud.PENDIENTE);
        repositorio.guardar(nueva);
        assertEquals(List.of(SOL_001, nueva), repositorio.buscarPorEstado(EstadoSolicitud.PENDIENTE));
    }

    @Test
    @DisplayName("SG-EU-02: guardar con un id que ya existe la sustituye sin duplicarla ni moverla")
    void guardarSustituye() {
        repositorio.guardar(SOL_001.conEstado(EstadoSolicitud.CITADA));

        assertEquals(EstadoSolicitud.CITADA, repositorio.buscarPorId("SOL-001").orElseThrow().estado());
        assertEquals(List.of("SOL-001", "SOL-002"), repositorio.buscarPorEstado(EstadoSolicitud.CITADA).stream()
                .map(SolicitudPrueba::id).toList());
        assertTrue(repositorio.buscarPorEstado(EstadoSolicitud.PENDIENTE).isEmpty());
    }
}
