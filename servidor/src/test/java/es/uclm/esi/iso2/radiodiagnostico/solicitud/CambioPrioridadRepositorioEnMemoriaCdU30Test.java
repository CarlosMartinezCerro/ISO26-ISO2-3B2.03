package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** CdU30, unidad MC. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.4). Datos ficticios. */
@DisplayName("CdU30 · CambioPrioridadRepositorioEnMemoria")
class CambioPrioridadRepositorioEnMemoriaCdU30Test {

    private static final CambioPrioridad PRIMERO = new CambioPrioridad("SOL-001", PrioridadSolicitud.ORDINARIO,
            PrioridadSolicitud.URGENTE, "Empeoramiento clínico", LocalDateTime.of(2026, 12, 1, 10, 0));
    private static final CambioPrioridad SEGUNDO = new CambioPrioridad("SOL-001", PrioridadSolicitud.URGENTE,
            PrioridadSolicitud.PREFERENTE, "Mejoría", LocalDateTime.of(2026, 12, 2, 10, 0));
    private static final CambioPrioridad OTRO = new CambioPrioridad("SOL-002", PrioridadSolicitud.ORDINARIO,
            PrioridadSolicitud.PREFERENTE, "Revisión", LocalDateTime.of(2026, 12, 1, 11, 0));

    @Nested
    @DisplayName("MC · Each use")
    class EachUse {

        @Test
        @DisplayName("MC-EU-01: repositorio vacío")
        void repositorioVacio() {
            assertEquals(List.of(), new CambioPrioridadRepositorioEnMemoria().buscarPorSolicitud("SOL-001"));
        }

        @Test
        @DisplayName("MC-EU-02 = MC-DC-01: dos cambios de la solicitud y uno de otra")
        void dosCambiosDeLaSolicitud() {
            assertEquals(List.of(PRIMERO, SEGUNDO), conTresCambios().buscarPorSolicitud("SOL-001"));
        }

        @Test
        @DisplayName("MC-EU-03: solicitud sin cambios")
        void solicitudSinCambios() {
            assertEquals(List.of(), conTresCambios().buscarPorSolicitud("SOL-999"));
        }

        @Test
        @DisplayName("MC-EU-04: id null")
        void idNulo() {
            assertEquals(List.of(), conTresCambios().buscarPorSolicitud(null));
        }

        @Test
        @DisplayName("MC-EU-05: guardar null")
        void guardarNulo() {
            assertThrows(NullPointerException.class, () -> new CambioPrioridadRepositorioEnMemoria().guardar(null));
        }
    }

    private static CambioPrioridadRepositorioEnMemoria conTresCambios() {
        CambioPrioridadRepositorioEnMemoria repositorio = new CambioPrioridadRepositorioEnMemoria();
        repositorio.guardar(PRIMERO);
        repositorio.guardar(OTRO);
        repositorio.guardar(SEGUNDO);
        return repositorio;
    }
}
