package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import es.uclm.esi.iso2.radiodiagnostico.admision.ClienteAdmisiones;
import es.uclm.esi.iso2.radiodiagnostico.admision.ResultadoAdmision;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaRegistrarAdmision;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del cliente del CdU37 diseñadas en {@code docs/testing/CdU37-diseno-pruebas.md}
 * (unidades KR, KQ y KK). La vista y el cliente son falsos: cada llamada queda anotada en {@code eventos}.
 */
@DisplayName("CdU37 · Controlador de registrar admisión")
class ControladorRegistrarAdmisionImplCdU37Test {

    private static final LocalDate HOY = LocalDate.of(2027, 3, 15);
    private static final Admision ADMISION = new Admision("CITA-1", "12345678Z", "Radiografía", "SALA-1",
            HOY.atTime(10, 0), HOY.atTime(9, 30), "EP-1");
    private static final ResultadoAdmision REGISTRADA = new ResultadoAdmision(true, "Admisión registrada",
            ADMISION, List.of());
    private static final ResultadoAdmision LISTA = new ResultadoAdmision(true, "2 admisiones", null,
            List.of(ADMISION, ADMISION));
    private static final ResultadoAdmision RECHAZO = new ResultadoAdmision(false, "Rechazado", null, null);

    /** Vista y cliente falsos: lo que la vista devuelve se configura y lo que recibe se anota. */
    static final class Doble implements VistaRegistrarAdmision, ClienteAdmisiones {
        final List<String> eventos = new ArrayList<>();
        String idCita = "CITA-1";
        String dni = "12345678Z";
        LocalDate fecha = HOY;
        ResultadoAdmision alRegistrar = REGISTRADA;
        ResultadoAdmision alConsultar = LISTA;
        boolean sinConexionAlRegistrar;
        boolean sinConexionAlConsultar;

        @Override
        public String obtenerIdCita() {
            return idCita;
        }

        @Override
        public String obtenerDniPaciente() {
            return dni;
        }

        @Override
        public LocalDate obtenerFecha() {
            return fecha;
        }

        @Override
        public void mostrarAdmisiones(LocalDate dia, List<Admision> admisiones) {
            eventos.add("mostrarAdmisiones " + dia + " " + admisiones.size());
        }

        @Override
        public void limpiarFormulario() {
            eventos.add("limpiarFormulario");
        }

        @Override
        public void mostrarExito(String mensaje) {
            eventos.add("exito " + mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            eventos.add("error " + mensaje);
        }

        @Override
        public ResultadoAdmision registrarAdmision(String cita, String dniPaciente) {
            eventos.add("registrar " + cita + " " + dniPaciente);
            if (sinConexionAlRegistrar) {
                throw new ErrorComunicacionException("Sin red", null);
            }
            return alRegistrar;
        }

        @Override
        public ResultadoAdmision consultarAdmisiones(LocalDate dia) {
            eventos.add("consultar " + dia);
            if (sinConexionAlConsultar) {
                throw new ErrorComunicacionException("Sin red", null);
            }
            return alConsultar;
        }

        ControladorRegistrarAdmisionImpl controlador() {
            return new ControladorRegistrarAdmisionImpl(this, this);
        }
    }

    @Nested
    @DisplayName("KR · registrarAdmision: decisiones y MC/DC")
    class Registrar {

        @Test
        @DisplayName("KR-EU-01 · registrada → limpia el formulario, avisa y refresca las admisiones del día de la cita")
        void correcta() {
            Doble doble = new Doble();
            doble.controlador().registrarAdmision();
            assertEquals(List.of("registrar CITA-1 12345678Z", "limpiarFormulario", "exito Admisión registrada",
                    "consultar 2027-03-15", "mostrarAdmisiones 2027-03-15 2"), doble.eventos);
        }

        @ParameterizedTest(name = "{0} · cita «{1}», dni «{2}»")
        @CsvSource(value = {
                "KR-MC-01, '',     12345678Z",
                "KR-MC-02, CITA-1, ''",
                "KR-MC-03, '  ',   '  '",
                "KR-MC-04, NULL,   12345678Z",
                "KR-MC-05, CITA-1, NULL",
        }, nullValues = "NULL")
        @DisplayName("KR-MC · vacio(cita) || vacio(dni): cualquiera de las dos sola impide llamar al servidor")
        void incompletos(String id, String cita, String dni) {
            Doble doble = new Doble();
            doble.idCita = cita;
            doble.dni = dni;
            doble.controlador().registrarAdmision();
            assertEquals(List.of("error " + ControladorRegistrarAdmisionImpl.MENSAJE_DATOS_INCOMPLETOS),
                    doble.eventos, id);
        }

        @Test
        @DisplayName("KR-DC-01 · rechazo del servidor → solo el error; no se limpian los campos ni se refresca")
        void rechazo() {
            Doble doble = new Doble();
            doble.alRegistrar = RECHAZO;
            doble.controlador().registrarAdmision();
            assertEquals(List.of("registrar CITA-1 12345678Z", "error Rechazado"), doble.eventos);
        }

        @Test
        @DisplayName("KR-DC-02 · registrada pero sin admisión en la respuesta → no se refresca la tabla")
        void sinAdmision() {
            Doble doble = new Doble();
            doble.alRegistrar = new ResultadoAdmision(true, "Hecho", null, null);
            doble.controlador().registrarAdmision();
            assertEquals(List.of("registrar CITA-1 12345678Z", "limpiarFormulario", "exito Hecho"), doble.eventos);
        }

        @Test
        @DisplayName("KR-DC-03 · registrada pero falla el refresco → no se muestra ningún error (ya se avisó del éxito)")
        void refrescoSinConexion() {
            Doble doble = new Doble();
            doble.sinConexionAlConsultar = true;
            doble.controlador().registrarAdmision();
            assertEquals(List.of("registrar CITA-1 12345678Z", "limpiarFormulario", "exito Admisión registrada",
                    "consultar 2027-03-15"), doble.eventos);
        }

        @Test
        @DisplayName("KR-DC-04 · registrada pero el refresco es un rechazo → tampoco se muestra error")
        void refrescoRechazado() {
            Doble doble = new Doble();
            doble.alConsultar = RECHAZO;
            doble.controlador().registrarAdmision();
            assertEquals(List.of("registrar CITA-1 12345678Z", "limpiarFormulario", "exito Admisión registrada",
                    "consultar 2027-03-15"), doble.eventos);
        }
    }

    @Nested
    @DisplayName("KQ · consultarAdmisiones")
    class Consultar {

        @Test
        @DisplayName("KQ-EU-01 · con fecha → muestra las admisiones de ese día")
        void correcta() {
            Doble doble = new Doble();
            doble.controlador().consultarAdmisiones();
            assertEquals(List.of("consultar 2027-03-15", "mostrarAdmisiones 2027-03-15 2"), doble.eventos);
        }

        @Test
        @DisplayName("KQ-DC-01 · sin fecha válida → error sin llamar al servidor")
        void sinFecha() {
            Doble doble = new Doble();
            doble.fecha = null;
            doble.controlador().consultarAdmisiones();
            assertEquals(List.of("error " + ControladorRegistrarAdmisionImpl.MENSAJE_SIN_FECHA), doble.eventos);
        }

        @Test
        @DisplayName("KQ-DC-02 · rechazo del servidor → error con su mensaje")
        void rechazo() {
            Doble doble = new Doble();
            doble.alConsultar = RECHAZO;
            doble.controlador().consultarAdmisiones();
            assertEquals(List.of("consultar 2027-03-15", "error Rechazado"), doble.eventos);
        }
    }

    @Nested
    @DisplayName("KK · Conjetura de errores: sin conexión")
    class SinConexion {

        @ParameterizedTest(name = "{0} · {1}")
        @CsvSource({ "KK-CE-01, REGISTRAR, excepcion", "KK-CE-02, REGISTRAR, null",
                "KK-CE-03, CONSULTAR, excepcion", "KK-CE-04, CONSULTAR, null" })
        @DisplayName("KK-CE · sin conexión o respuesta null → mensaje de sin conexión, sin mostrar nada más")
        void sinConexion(String id, String accion, String forma) {
            Doble doble = new Doble();
            boolean excepcion = "excepcion".equals(forma);
            if ("REGISTRAR".equals(accion)) {
                doble.sinConexionAlRegistrar = excepcion;
                doble.alRegistrar = excepcion ? REGISTRADA : null;
                doble.controlador().registrarAdmision();
                assertEquals(List.of("registrar CITA-1 12345678Z",
                        "error " + ControladorRegistrarAdmisionImpl.MENSAJE_SIN_CONEXION), doble.eventos, id);
            } else {
                doble.sinConexionAlConsultar = excepcion;
                doble.alConsultar = excepcion ? LISTA : null;
                doble.controlador().consultarAdmisiones();
                assertEquals(List.of("consultar 2027-03-15",
                        "error " + ControladorRegistrarAdmisionImpl.MENSAJE_SIN_CONEXION), doble.eventos, id);
            }
        }
    }

    @Test
    @DisplayName("KC-01 · la vista y el cliente son obligatorios")
    void constructor() {
        Doble doble = new Doble();
        assertThrows(NullPointerException.class, () -> new ControladorRegistrarAdmisionImpl(null, doble));
        assertThrows(NullPointerException.class, () -> new ControladorRegistrarAdmisionImpl(doble, null));
    }
}
