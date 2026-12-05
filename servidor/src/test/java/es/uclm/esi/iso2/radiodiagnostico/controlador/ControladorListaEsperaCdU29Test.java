package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ControladorListaEspera")
class ControladorListaEsperaCdU29Test {

    @Nested
    @DisplayName("CL · Each use")
    class EachUse {
        @Test
        void constructorNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorListaEspera(null));
        }

        @Test
        void datosNulos() {
            ControladorListaEspera controlador = new ControladorListaEspera(mock(ServicioListaEspera.class));
            ResultadoSetPrioridad resultado = controlador.setPrioridad(null);
            assertEquals(false, resultado.correcto());
            assertEquals("Los datos de prioridad son obligatorios.", resultado.mensaje());
        }
    }

    @Nested
    @DisplayName("CL · Pairwise")
    class Pairwise {
        @ParameterizedTest
        @CsvSource({
                "CL-PW-01, OK",
                "CL-PW-02, DATOS",
                "CL-PW-03, NO_ENCONTRADA",
                "CL-PW-04, ISE"
        })
        void resultados(String id, String respuesta) {
            ServicioListaEspera servicio = mock(ServicioListaEspera.class);
            DatosSetPrioridad datos = new DatosSetPrioridad(
                    "  SOL-001  ", TipoSolicitud.DIAGNOSTICA, PrioridadSolicitud.URGENTE);
            if (respuesta.equals("DATOS")) {
                doThrow(new DatosPrioridadInvalidosException("Prioridad inválida"))
                        .when(servicio).setPrioridad(any(), any(), any());
            } else if (respuesta.equals("NO_ENCONTRADA")) {
                doThrow(new SolicitudNoEncontradaException("No existe la solicitud SOL-001"))
                        .when(servicio).setPrioridad(any(), any(), any());
            } else if (respuesta.equals("ISE")) {
                doThrow(new IllegalStateException("fallo"))
                        .when(servicio).setPrioridad(any(), any(), any());
            }

            ResultadoSetPrioridad resultado = new ControladorListaEspera(servicio).setPrioridad(datos);

            if (respuesta.equals("OK")) {
                assertEquals(true, resultado.correcto());
                assertEquals("Prioridad de la solicitud SOL-001 actualizada a URGENTE.", resultado.mensaje());
            } else {
                assertEquals(false, resultado.correcto());
            }
            verify(servicio).setPrioridad(TipoSolicitud.DIAGNOSTICA,
                    "  SOL-001  ", PrioridadSolicitud.URGENTE);
        }
    }
}
