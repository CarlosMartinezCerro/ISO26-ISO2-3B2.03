package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarHuecos;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU31 diseñadas en {@code docs/testing/CdU31-diseno-pruebas.md}
 * (unidades KQ, KB, KU y KK). La vista y el cliente son falsos: cada llamada queda anotada en {@code eventos}.
 */
@DisplayName("CdU31 · Controlador de gestionar huecos")
class ControladorGestionarHuecosImplCdU31Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final AgendaMedico AGENDA = new AgendaMedico("00000001R", DIA, LocalTime.of(9, 0),
            LocalTime.of(10, 0), "SALA-1");
    private static final Hueco LIBRE = new Hueco(LocalTime.of(9, 0), LocalTime.of(9, 30), Hueco.LIBRE, null, null);
    private static final Hueco OCUPADO = new Hueco(LocalTime.of(9, 0), LocalTime.of(9, 30), Hueco.OCUPADO,
            "CITA-1", null);
    private static final Hueco BLOQUEADO = new Hueco(LocalTime.of(9, 30), LocalTime.of(10, 0), Hueco.BLOQUEADO,
            null, "Avería");
    private static final ResultadoHuecosAgenda CORRECTO = new ResultadoHuecosAgenda(true, "Hecho", AGENDA,
            List.of(LIBRE, BLOQUEADO));
    private static final ResultadoHuecosAgenda RECHAZO = new ResultadoHuecosAgenda(false, "Rechazado", null, null);

    /** Vista y cliente falsos: lo que la vista devuelve se configura y lo que recibe se anota. */
    static final class Doble implements VistaGestionarHuecos, ClienteHuecosAgenda {
        final List<String> eventos = new ArrayList<>();
        String dni = "00000001R";
        LocalDate fecha = DIA;
        Hueco hueco = LIBRE;
        String motivo = "Avería";
        ResultadoHuecosAgenda respuesta = CORRECTO;
        boolean sinConexion;

        @Override
        public String obtenerDniMedico() {
            return dni;
        }

        @Override
        public LocalDate obtenerFecha() {
            return fecha;
        }

        @Override
        public Hueco obtenerHuecoSeleccionado() {
            return hueco;
        }

        @Override
        public String obtenerMotivo() {
            return motivo;
        }

        @Override
        public void mostrarHuecos(AgendaMedico agenda, List<Hueco> huecos) {
            eventos.add("mostrarHuecos " + huecos.size());
        }

        @Override
        public void limpiarHuecos() {
            eventos.add("limpiarHuecos");
        }

        @Override
        public void mostrarExito(String mensaje) {
            eventos.add("exito " + mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            eventos.add("error " + mensaje);
        }

        private ResultadoHuecosAgenda responder(String llamada) {
            eventos.add(llamada);
            if (sinConexion) {
                throw new ErrorComunicacionException("sin red", null);
            }
            return respuesta;
        }

        @Override
        public ResultadoHuecosAgenda consultarHuecos(String dniMedico, LocalDate dia) {
            return responder("consultar " + dniMedico + " " + dia);
        }

        @Override
        public ResultadoHuecosAgenda bloquearHueco(String dniMedico, LocalDate dia, LocalTime hora, String texto) {
            return responder("bloquear " + hora + " " + texto);
        }

        @Override
        public ResultadoHuecosAgenda desbloquearHueco(String dniMedico, LocalDate dia, LocalTime hora) {
            return responder("desbloquear " + hora);
        }
    }

    /** Configura el doble con los valores del apartado 4.5, ejecuta la acción y devuelve los eventos. */
    private static String ejecutar(String accion, String vista, String hueco, String respuesta) {
        Doble doble = new Doble();
        switch (vista) {
            case "V1" -> { }
            case "V2" -> doble.dni = " ";
            case "V3" -> doble.fecha = null;
            case "V4" -> doble.motivo = "";
            case "V5" -> doble.dni = null;
            default -> throw new IllegalArgumentException(vista);
        }
        doble.hueco = switch (hueco) {
            case "LIBRE" -> LIBRE;
            case "OCUPADO" -> OCUPADO;
            case "BLOQUEADO" -> BLOQUEADO;
            case "NINGUNO" -> null;
            default -> throw new IllegalArgumentException(hueco);
        };
        switch (respuesta) {
            case "R1" -> doble.respuesta = CORRECTO;
            case "R2" -> doble.respuesta = RECHAZO;
            case "R3" -> doble.sinConexion = true;
            case "R4" -> doble.respuesta = null;
            default -> throw new IllegalArgumentException(respuesta);
        }
        ControladorGestionarHuecosImpl controlador = new ControladorGestionarHuecosImpl(doble, doble);
        switch (accion) {
            case "CONSULTAR" -> controlador.consultarHuecos();
            case "BLOQUEAR" -> controlador.bloquearHueco();
            case "DESBLOQUEAR" -> controlador.desbloquearHueco();
            default -> throw new IllegalArgumentException(accion);
        }
        return String.join(" | ", doble.eventos);
    }

    private static final String SIN_CONEXION = "error " + ControladorGestionarHuecosImpl.MENSAJE_SIN_CONEXION;
    private static final String DIA_INCOMPLETO = "error " + ControladorGestionarHuecosImpl.MENSAJE_DIA_INCOMPLETO;

    @Nested
    @DisplayName("KQ · consultarHuecos")
    class Consultar {

        @ParameterizedTest(name = "{0} · {1} {2}")
        @CsvSource({
                "KQ-EU-01, V1, R1",
                "KQ-EU-02, V1, R2",
                "KQ-EU-03, V1, R3",
                "KQ-EU-04, V1, R4",
                "KQ-MC-01, V2, R1",   // DNI en blanco
                "KQ-MC-02, V3, R1",   // fecha null
                "KQ-MC-03, V5, R1",   // DNI null
        })
        @DisplayName("KQ · each use, decisiones y MC/DC de «DNI vacío || fecha null» (apartados 6.5 y 9)")
        void consultar(String id, String vista, String respuesta) {
            String esperado = switch (id) {
                case "KQ-EU-01" -> "consultar 00000001R 2027-03-16 | mostrarHuecos 2";
                case "KQ-EU-02" -> "consultar 00000001R 2027-03-16 | limpiarHuecos | error Rechazado";
                case "KQ-EU-03", "KQ-EU-04" -> "consultar 00000001R 2027-03-16 | " + SIN_CONEXION;
                default -> DIA_INCOMPLETO;
            };
            assertEquals(esperado, ejecutar("CONSULTAR", vista, "LIBRE", respuesta), id);
        }
    }

    @Nested
    @DisplayName("KB · bloquearHueco")
    class Bloquear {

        @ParameterizedTest(name = "{0} · {1} {2} {3}")
        @CsvSource(delimiter = ';', value = {
                "KB-EU-01; V1; LIBRE;     R1; bloquear 09:00 Avería | mostrarHuecos 2 | exito Hecho",
                "KB-EU-02; V1; LIBRE;     R2; bloquear 09:00 Avería | error Rechazado",
                "KB-EU-03; V1; LIBRE;     R3; bloquear 09:00 Avería | SIN_CONEXION",
                "KB-EU-04; V1; LIBRE;     R4; bloquear 09:00 Avería | SIN_CONEXION",
                "KB-DC-01; V2; LIBRE;     R1; DIA_INCOMPLETO",
                "KB-DC-02; V3; LIBRE;     R1; DIA_INCOMPLETO",
                "KB-DC-03; V1; NINGUNO;   R1; error Seleccione un hueco de la tabla.",
                "KB-DC-04; V1; OCUPADO;   R1; error Solo se pueden bloquear huecos libres.",
                "KB-DC-05; V1; BLOQUEADO; R1; error Solo se pueden bloquear huecos libres.",
                "KB-DC-06; V4; LIBRE;     R1; error Indique el motivo del bloqueo.",
        })
        @DisplayName("KB · each use y una decisión por cada comprobación previa (apartados 6.5 y 8)")
        void bloquear(String id, String vista, String hueco, String respuesta, String esperado) {
            assertEquals(sustituir(esperado), ejecutar("BLOQUEAR", vista, hueco, respuesta), id);
        }
    }

    @Nested
    @DisplayName("KU · desbloquearHueco")
    class Desbloquear {

        @ParameterizedTest(name = "{0} · {1} {2} {3}")
        @CsvSource(delimiter = ';', value = {
                "KU-EU-01; V1; BLOQUEADO; R1; desbloquear 09:30 | mostrarHuecos 2 | exito Hecho",
                "KU-EU-02; V1; BLOQUEADO; R2; desbloquear 09:30 | error Rechazado",
                "KU-EU-03; V1; BLOQUEADO; R3; desbloquear 09:30 | SIN_CONEXION",
                "KU-DC-01; V3; BLOQUEADO; R1; DIA_INCOMPLETO",
                "KU-DC-02; V1; NINGUNO;   R1; error Seleccione un hueco de la tabla.",
                "KU-DC-03; V1; LIBRE;     R1; error Solo se pueden desbloquear huecos bloqueados.",
                "KU-DC-04; V4; BLOQUEADO; R1; desbloquear 09:30 | mostrarHuecos 2 | exito Hecho",
        })
        @DisplayName("KU · each use y decisiones; el motivo no hace falta para desbloquear (apartados 6.5 y 8)")
        void desbloquear(String id, String vista, String hueco, String respuesta, String esperado) {
            assertEquals(sustituir(esperado), ejecutar("DESBLOQUEAR", vista, hueco, respuesta), id);
        }
    }

    private static String sustituir(String esperado) {
        return esperado.replace("SIN_CONEXION", SIN_CONEXION).replace("DIA_INCOMPLETO", DIA_INCOMPLETO);
    }

    @Nested
    @DisplayName("KK · Constructor")
    class Constructor {

        @Test
        @DisplayName("KK-EU-01 · vista o cliente nulos → NullPointerException")
        void nulos() {
            Doble doble = new Doble();
            assertThrows(NullPointerException.class, () -> new ControladorGestionarHuecosImpl(null, doble));
            assertThrows(NullPointerException.class, () -> new ControladorGestionarHuecosImpl(doble, null));
        }
    }
}
