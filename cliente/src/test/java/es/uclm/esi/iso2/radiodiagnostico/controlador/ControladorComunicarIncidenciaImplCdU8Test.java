package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.ClienteIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ResultadoIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaComunicarIncidencia;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU8 diseñadas en {@code docs/testing/CdU8-diseno-pruebas.md}
 * (unidades KI comunicar, KL consultar y KK constructor). Vista y cliente son dobles que apuntan las llamadas.
 */
@DisplayName("CdU8 · Controlador del cliente de comunicar incidencia")
class ControladorComunicarIncidenciaImplCdU8Test {

    private static final DatosIncidencia DATOS = new DatosIncidencia("12345678Z", "OTRA", "Texto", null);
    private static final Incidencia INCIDENCIA = new Incidencia("INC-1", "12345678Z", "OTRA", "Texto", null,
            LocalDateTime.of(2027, 3, 15, 10, 0), "ABIERTA");

    static final class VistaFalsa implements VistaComunicarIncidencia {
        String dni = "12345678Z";
        DatosIncidencia datos = DATOS;
        final List<String> llamadas = new ArrayList<>();

        @Override
        public String obtenerDni() {
            return dni;
        }

        @Override
        public DatosIncidencia obtenerDatos() {
            return datos;
        }

        @Override
        public void mostrarIncidencias(List<Incidencia> incidencias) {
            llamadas.add("lista " + incidencias.size());
        }

        @Override
        public void limpiarFormulario() {
            llamadas.add("limpiar");
        }

        @Override
        public void mostrarExito(String mensaje) {
            llamadas.add("exito " + mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            llamadas.add("error " + mensaje);
        }
    }

    /** R1 correcto, R2 rechazo, R3 null, R4 sin conexión. */
    static final class ClienteFalso implements ClienteIncidencias {
        String respuesta = "R1";
        final List<String> llamadas = new ArrayList<>();

        @Override
        public ResultadoIncidencias comunicarIncidencia(DatosIncidencia datos) {
            llamadas.add("comunicar " + datos.dniPaciente());
            return responder();
        }

        @Override
        public ResultadoIncidencias consultarIncidencias(String dniPaciente) {
            llamadas.add("consultar " + dniPaciente);
            return responder();
        }

        private ResultadoIncidencias responder() {
            return switch (respuesta) {
                case "R1" -> new ResultadoIncidencias(true, "Hecho.", List.of(INCIDENCIA));
                case "R2" -> new ResultadoIncidencias(false, "Rechazada.", List.of());
                case "R3" -> null;
                case "R4" -> throw new ErrorComunicacionException("Sin red", null);
                default -> throw new IllegalArgumentException(respuesta);
            };
        }
    }

    private static String[] ejecutar(String operacion, String vista, String respuesta) {
        VistaFalsa v = new VistaFalsa();
        ClienteFalso c = new ClienteFalso();
        switch (vista) {
            case "V1" -> { }
            case "V2" -> { v.datos = null; v.dni = ""; }
            case "V3" -> { v.datos = null; v.dni = "   "; }
            case "V4" -> { v.datos = null; v.dni = null; }
            default -> throw new IllegalArgumentException(vista);
        }
        c.respuesta = respuesta;
        ControladorComunicarIncidenciaImpl controlador = new ControladorComunicarIncidenciaImpl(v, c);
        if (operacion.equals("comunicar")) {
            controlador.comunicarIncidencia();
        } else {
            controlador.consultarIncidencias();
        }
        return new String[] {String.join(" | ", v.llamadas), String.join(" | ", c.llamadas)};
    }

    private static String esperado(String texto) {
        return texto.replace("SIN_CONEXION", "error " + ControladorComunicarIncidenciaImpl.MENSAJE_SIN_CONEXION)
                .replace("DATOS_INCOMPLETOS", "error " + ControladorComunicarIncidenciaImpl.MENSAJE_DATOS_INCOMPLETOS)
                .replace("SIN_DNI", "error " + ControladorComunicarIncidenciaImpl.MENSAJE_SIN_DNI);
    }

    @Nested
    @DisplayName("KI · comunicarIncidencia")
    class Comunicar {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource(delimiter = ';', value = {
                "KI-EU-01; V1; R1; limpiar | exito Hecho.",
                "KI-EU-02; V1; R2; error Rechazada.",
                "KI-EU-03; V1; R3; SIN_CONEXION",
                "KI-EU-04; V1; R4; SIN_CONEXION",
                "KI-DC-01; V2; R1; DATOS_INCOMPLETOS",   // la vista no da datos: no se llama al servidor
        })
        @DisplayName("KI · each use y decisiones (apartados 6.5 y 8)")
        void comunicar(String id, String vista, String respuesta, String llamadas) {
            String[] r = ejecutar("comunicar", vista, respuesta);
            assertEquals(esperado(llamadas), r[0], id);
            assertEquals(vista.equals("V1") ? "comunicar 12345678Z" : "", r[1], id);
        }
    }

    @Nested
    @DisplayName("KL · consultarIncidencias")
    class Consultar {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource(delimiter = ';', value = {
                "KL-EU-01; V1; R1; lista 1",
                "KL-EU-02; V1; R2; lista 0 | error Rechazada.",
                "KL-EU-03; V1; R3; SIN_CONEXION",
                "KL-EU-04; V1; R4; SIN_CONEXION",
                "KL-MC-01; V4; R1; SIN_DNI",   // d = A || B: A (DNI null) = V
                "KL-MC-02; V2; R1; SIN_DNI",   // A = F, B (vacío) = V
                "KL-MC-03; V3; R1; SIN_DNI",   // solo espacios
        })
        @DisplayName("KL · each use y MC/DC (apartados 6.5 y 9)")
        void consultar(String id, String vista, String respuesta, String llamadas) {
            String[] r = ejecutar("consultar", vista, respuesta);
            assertEquals(esperado(llamadas), r[0], id);
            assertEquals(vista.equals("V1") ? "consultar 12345678Z" : "", r[1], id);
        }
    }

    @Nested
    @DisplayName("KK · Each use (constructor)")
    class Constructor {

        @Test
        @DisplayName("KK-EU-01 · vista nula → NullPointerException")
        void vistaNula() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorComunicarIncidenciaImpl(null, new ClienteFalso()));
        }

        @Test
        @DisplayName("KK-EU-02 · cliente nulo → NullPointerException")
        void clienteNulo() {
            assertThrows(NullPointerException.class,
                    () -> new ControladorComunicarIncidenciaImpl(new VistaFalsa(), null));
        }
    }
}
