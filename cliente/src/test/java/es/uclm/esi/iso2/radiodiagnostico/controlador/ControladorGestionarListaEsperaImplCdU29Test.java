package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.*;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarListaEspera;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU29 · ControladorGestionarListaEsperaImpl")
class ControladorGestionarListaEsperaImplCdU29Test {

    @Nested
    @DisplayName("CG · Constructores")
    class Constructores {
        @Test void sinVista() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionarListaEsperaImpl(null, new ClienteFalso("C1")));
        }
        @Test void sinCliente() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionarListaEsperaImpl(new VistaFalsa(), null));
        }
    }

    @Nested
    @DisplayName("CG · Pairwise")
    class Pairwise {
        @ParameterizedTest
        @CsvSource(delimiter=';', value={
                "CG-PW-01;F1;N1;C1;1;Prioridad actualizada.;-;false",
                "CG-PW-02;F1;N1;C2;1;-;rechazado;false",
                "CG-PW-03;F1;N2;C1;0;-;-;false",
                "CG-PW-04;F1;N3;C1;0;-;Seleccione una solicitud y una prioridad.;false",
                "CG-PW-05;F2;N1;C4;0;-;Seleccione una solicitud y una prioridad.;false",
                "CG-PW-06;F1;N1;C3;1;-;No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.;false",
                "CG-PW-07;F1;N1;C4;1;-;No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.;false"
        })
        void pairwise(String id, String fila, String prioridad, String respuesta,
                      int llamadas, String exito, String error, boolean enviadoFinal) {
            ResumenSolicitud seleccionada = fila.equals("F1")
                    ? new ResumenSolicitud(TipoSolicitud.DIAGNOSTICA, "SOL-001", "12345678Z",
                    "TAC", PrioridadSolicitud.PREFERENTE) : null;
            PrioridadSolicitud nueva = prioridad.equals("N1") ? PrioridadSolicitud.URGENTE
                    : prioridad.equals("N2") ? PrioridadSolicitud.PREFERENTE : null;
            VistaFalsa vista = new VistaFalsa(seleccionada, nueva);
            ClienteFalso cliente = new ClienteFalso(respuesta);

            new ControladorGestionarListaEsperaImpl(vista, cliente).setPrioridad();

            assertEquals(llamadas, cliente.llamadas, id);
            assertEquals(exito, vista.exito, id);
            assertEquals(error, vista.error, id);
            assertEquals(enviadoFinal, vista.enviando, id);
            assertEquals(false, vista.enviando, id + ": debe quedar habilitado");
        }
    }

    private static final class VistaFalsa implements VistaGestionarListaEspera {
        final ResumenSolicitud seleccionada;
        final PrioridadSolicitud nueva;
        String exito="-";
        String error="-";
        boolean enviando;

        VistaFalsa() { this(null, null); }
        VistaFalsa(ResumenSolicitud seleccionada, PrioridadSolicitud nueva) {
            this.seleccionada=seleccionada;
            this.nueva=nueva;
        }
        public void mostrarSolicitudes(List<ResumenSolicitud> solicitudes) {}
        public ResumenSolicitud obtenerSolicitudSeleccionada() { return seleccionada; }
        public PrioridadSolicitud obtenerPrioridadSeleccionada() { return nueva; }
        public void mostrarPrioridad(PrioridadSolicitud prioridad) {}
        public void establecerEnviando(boolean enviando) { this.enviando=enviando; }
        public void mostrarExito(String mensaje) { exito=mensaje; }
        public void mostrarError(String mensaje) { error=mensaje; }
    }

    private static final class ClienteFalso implements ClienteListaEspera {
        final String respuesta;
        int llamadas;
        ClienteFalso(String respuesta) { this.respuesta=respuesta; }
        public List<ResumenSolicitud> cargarSolicitudPendientes() { return List.of(); }
        public ResultadoSetPrioridad setPrioridad(TipoSolicitud tipo, String id,
                                                  PrioridadSolicitud prioridad) {
            llamadas++;
            return switch (respuesta) {
                case "C1" -> new ResultadoSetPrioridad(true, "Prioridad actualizada.");
                case "C2" -> new ResultadoSetPrioridad(false, "rechazado");
                case "C3" -> null;
                case "C4" -> throw new ErrorComunicacionException("Sin conexión",
                        new IOException("fallo"));
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }
}
