package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ServicioSolicitudesImpl")
class ServicioSolicitudesCdU29Test {
    @Nested
    @DisplayName("SD · Pairwise y conjeturas")
    class SetPrioridad {
        @ParameterizedTest
        @CsvSource({
                "SD-PW-01, SOL-001, URGENTE, PREFERENTE, CAMBIA",
                "SD-PW-02, SOL-001, URGENTE, URGENTE, IGUAL",
                "SD-PW-03, DESCONOCIDO, URGENTE, PREFERENTE, NO_ENCONTRADA",
                "SD-PW-04, , URGENTE, PREFERENTE, DATOS"
        })
        void setPrioridad(String id, String idSolicitud, String actual, String nueva, String resultado) {
            SolicitudRepositorioEnMemoria repositorio = new SolicitudRepositorioEnMemoria();
            if (idSolicitud != null && !idSolicitud.equals("DESCONOCIDO")) {
                repositorio.guardar(new SolicitudPrueba(
                        idSolicitud, "12345678Z", "TAC",
                        PrioridadSolicitud.valueOf(actual), EstadoSolicitud.PENDIENTE));
            }
            ServicioSolicitudesImpl servicio = new ServicioSolicitudesImpl(repositorio);

            if (resultado.equals("CAMBIA") || resultado.equals("IGUAL")) {
                SolicitudPrueba salida = servicio.setPrioridad(
                        idSolicitud, PrioridadSolicitud.valueOf(nueva));
                assertEquals(PrioridadSolicitud.valueOf(nueva), salida.prioridad());
                assertEquals(PrioridadSolicitud.valueOf(nueva),
                        repositorio.buscarPorId(idSolicitud).orElseThrow().prioridad());
            } else if (resultado.equals("NO_ENCONTRADA")) {
                assertThrows(SolicitudNoEncontradaException.class,
                        () -> servicio.setPrioridad(idSolicitud, PrioridadSolicitud.valueOf(nueva)));
            } else {
                assertThrows(DatosSolicitudInvalidosException.class,
                        () -> servicio.setPrioridad("", PrioridadSolicitud.valueOf(nueva)));
            }
        }
    }
}
