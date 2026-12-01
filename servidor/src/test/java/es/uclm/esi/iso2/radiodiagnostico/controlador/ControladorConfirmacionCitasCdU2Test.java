package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoConfirmableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosConfirmacionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConfirmacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConfirmacionCitas;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidades CR y CK. Diseño: docs/testing/CdU2-diseno-pruebas.md (4.2 y 7.2).
 * Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use.
 * Solo están los casos que no cubre {@link ControladorConfirmacionCitasTest}.
 */
@DisplayName("CdU2 · ControladorConfirmacionCitas")
class ControladorConfirmacionCitasCdU2Test {

    private static final Cita CONFIRMADA = new Cita("CITA-SOL-001", "SOL-001", "12345678Z",
            "Radiografía", LocalDateTime.of(2099, 1, 1, 9, 30), "SALA-RX-1", EstadoCita.CONFIRMADA);
    private static final String MENSAJE_EXITO =
            "Cita CITA-SOL-001 confirmada para el 2099-01-01T09:30 en SALA-RX-1.";
    private static final String MENSAJE_S2 = "El campo cita es obligatorio.";
    private static final String MENSAJE_S3 = "No existe la cita CITA-SOL-999 para este paciente.";
    private static final String MENSAJE_S4 =
            "La cita CITA-SOL-001 no se puede confirmar porque está CONFIRMADA.";
    private static final NullPointerException FALLO_S6 = new NullPointerException("fallo no previsto");

    private final ServicioConfirmacionCitas servicio = mock(ServicioConfirmacionCitas.class);
    private final ControladorConfirmacionCitas controlador = new ControladorConfirmacionCitas(servicio);

    @Nested
    @DisplayName("CR y CK · Each use")
    class EachUse {

        @Test
        @DisplayName("CR-PW-03: la cita no existe")
        void citaNoEncontradaEachUse() {
            comprobar("J1", "S3", "RECHAZO(" + MENSAJE_S3 + ")");
        }

        @Test
        @DisplayName("CR-PW-05 · Posible fallo PF-1: fallo del repositorio")
        void posibleFalloPf1EachUse() {
            comprobar("J1", "S5", "ERROR_INTERNO");
        }

        @Test
        @DisplayName("CR-PW-06: un fallo no previsto se propaga")
        void falloNoPrevistoEachUse() {
            comprobar("J1", "S6", "NPE");
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorConfirmacionCitas(null));
        }
    }

    @Nested
    @DisplayName("CR · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CR-PW-07 a CR-PW-12: parámetros null (el controlador no los mira)")
        @CsvSource(delimiter = '|', value = {
                "CR-PW-07 | S1 | CONFIRMADA",
                "CR-PW-08 | S2 | RECHAZO(" + MENSAJE_S2 + ")",
                "CR-PW-09 | S3 | RECHAZO(" + MENSAJE_S3 + ")",
                "CR-PW-10 | S4 | RECHAZO(" + MENSAJE_S4 + ")",
                "CR-PW-12 | S6 | NPE"})
        void parametrosNulosPairwise(String id, String respuesta, String esperado) {
            comprobar("J2", respuesta, esperado);
        }

        @Test
        @DisplayName("CR-PW-11 · Posible fallo PF-1: parámetros null y fallo del repositorio")
        void posibleFalloPf1Pairwise() {
            comprobar("J2", "S5", "ERROR_INTERNO");
        }
    }

    /** Postcondición: el servicio se llama una vez con los parámetros recibidos. */
    private void comprobar(String parametros, String respuesta, String esperado) {
        String idCita = parametros.equals("J1") ? "CITA-SOL-001" : null;
        String dni = parametros.equals("J1") ? "12345678Z" : null;
        switch (respuesta) {
            case "S1" -> when(servicio.confirmarCita(idCita, dni)).thenReturn(CONFIRMADA);
            case "S2" -> when(servicio.confirmarCita(idCita, dni))
                    .thenThrow(new DatosConfirmacionInvalidosException(MENSAJE_S2));
            case "S3" -> when(servicio.confirmarCita(idCita, dni))
                    .thenThrow(new CitaNoEncontradaException(MENSAJE_S3));
            case "S4" -> when(servicio.confirmarCita(idCita, dni))
                    .thenThrow(new CitaNoConfirmableException(MENSAJE_S4));
            case "S5" -> when(servicio.confirmarCita(idCita, dni))
                    .thenThrow(new IllegalStateException("detalle interno"));
            case "S6" -> when(servicio.confirmarCita(idCita, dni)).thenThrow(FALLO_S6);
            default -> throw new IllegalArgumentException(respuesta);
        }

        if (esperado.equals("NPE")) {
            assertSame(FALLO_S6, assertThrows(NullPointerException.class,
                    () -> controlador.confirmarCita(idCita, dni)));
        } else if (esperado.equals("ERROR_INTERNO")) {
            // Resultado correcto: un rechazo sin detalles internos, como en ControladorImagenes.
            ResultadoConfirmacion resultado = controlador.confirmarCita(idCita, dni);
            assertFalse(resultado.correcto());
            assertFalse(resultado.mensaje().contains("detalle interno"));
        } else if (esperado.equals("CONFIRMADA")) {
            assertEquals(new ResultadoConfirmacion(true, MENSAJE_EXITO), controlador.confirmarCita(idCita, dni));
        } else {
            String mensaje = esperado.substring("RECHAZO(".length(), esperado.length() - 1);
            assertEquals(new ResultadoConfirmacion(false, mensaje), controlador.confirmarCita(idCita, dni));
        }
        verify(servicio).confirmarCita(idCita, dni);
    }
}
