package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import es.uclm.esi.iso2.radiodiagnostico.admision.AdmisionYaRegistradaException;
import es.uclm.esi.iso2.radiodiagnostico.admision.CitaNoAdmisibleException;
import es.uclm.esi.iso2.radiodiagnostico.admision.DatosAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.DatosAdmisionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.admision.ServicioAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.SistemaAdmisionNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU37 (unidad CA del diseño de pruebas): un caso por
 * cada respuesta del servicio (each use), valores límite de la fecha y del mensaje y constructor.
 */
@DisplayName("CdU37 · Controlador de admisiones del servidor")
class ControladorAdmisionesCdU37Test {

    private static final Admision ADMISION = new Admision("CITA-1", "12345678Z", "Radiografía", "SALA-1",
            LocalDateTime.of(2027, 3, 15, 10, 0), LocalDateTime.of(2027, 3, 15, 9, 30), "EP-20270315-CITA-1");

    /** Servicio que lanza la excepción indicada o devuelve la admisión de prueba. */
    private static final class ServicioFalso implements ServicioAdmision {
        RuntimeException fallo;
        List<Admision> lista = List.of();
        LocalDate fechaRecibida;

        @Override
        public Admision registrarAdmision(String idCita, String dniPaciente) {
            if (fallo != null) {
                throw fallo;
            }
            return ADMISION;
        }

        @Override
        public List<Admision> consultarAdmisiones(LocalDate fecha) {
            fechaRecibida = fecha;
            if (fallo != null) {
                throw fallo;
            }
            return lista;
        }
    }

    private static RuntimeException excepcion(String tipo) {
        return switch (tipo) {
            case "DATOS" -> new DatosAdmisionInvalidosException("El campo idCita es obligatorio.");
            case "PACIENTE" -> new PacienteNoEncontradoException("No existe ningún paciente.");
            case "CITA" -> new CitaNoEncontradaException("No existe la cita.");
            case "NO_ADMISIBLE" -> new CitaNoAdmisibleException("Solo se admiten las citas de hoy.");
            case "YA_REGISTRADA" -> new AdmisionYaRegistradaException("Ya está registrada.");
            case "NO_DISPONIBLE" -> new SistemaAdmisionNoDisponibleException("El sistema no está disponible.");
            case "IMPREVISTO" -> new IllegalStateException("SQLException: tabla admision bloqueada");
            default -> throw new IllegalArgumentException(tipo);
        };
    }

    @Nested
    @DisplayName("CA · Each use: registrarAdmision")
    class Registrar {

        @Test
        @DisplayName("CA-EU-01 · admisión registrada → 200 con la admisión y el número de episodio en el mensaje")
        void correcta() {
            ControladorAdmisiones.Respuesta respuesta = new ControladorAdmisiones(new ServicioFalso())
                    .registrarAdmision(new DatosAdmision("CITA-1", "12345678Z"));
            assertEquals(200, respuesta.codigo());
            assertTrue(respuesta.resultado().correcto());
            assertEquals(ADMISION, respuesta.resultado().admision());
            assertEquals("Admisión registrada: 12345678Z para la cita CITA-1 de las 10:00 en SALA-1. "
                    + "Número de episodio: EP-20270315-CITA-1.", respuesta.resultado().mensaje());
        }

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "CA-EU-02, DATOS,         400",
                "CA-EU-03, PACIENTE,      404",
                "CA-EU-04, CITA,          404",
                "CA-EU-05, NO_ADMISIBLE,  409",
                "CA-EU-06, YA_REGISTRADA, 409",
                "CA-EU-07, NO_DISPONIBLE, 503",
        })
        @DisplayName("CA-EU · cada rechazo del servicio tiene su código HTTP y su mensaje")
        void rechazos(String id, String tipo, int codigo) {
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallo = excepcion(tipo);
            ControladorAdmisiones.Respuesta respuesta = new ControladorAdmisiones(servicio)
                    .registrarAdmision(new DatosAdmision("CITA-1", "12345678Z"));
            assertEquals(codigo, respuesta.codigo(), id);
            assertFalse(respuesta.resultado().correcto(), id);
            assertEquals(servicio.fallo.getMessage(), respuesta.resultado().mensaje(), id);
            assertNull(respuesta.resultado().admision(), id);
        }

        @Test
        @DisplayName("CA-EU-08 · error imprevisto → 500 con un mensaje genérico, sin detalles internos")
        void imprevisto() {
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallo = excepcion("IMPREVISTO");
            ControladorAdmisiones.Respuesta respuesta = new ControladorAdmisiones(servicio)
                    .registrarAdmision(new DatosAdmision("CITA-1", "12345678Z"));
            assertEquals(500, respuesta.codigo());
            assertEquals(ControladorAdmisiones.ERROR_INTERNO, respuesta.resultado().mensaje());
        }

        @Test
        @DisplayName("CA-EU-09 · sin cuerpo (datos null) → 400")
        void sinDatos() {
            assertEquals(400, new ControladorAdmisiones(new ServicioFalso()).registrarAdmision(null).codigo());
        }
    }

    @Nested
    @DisplayName("CA · consultarAdmisiones: valores límite de la fecha y del mensaje")
    class Consultar {

        @ParameterizedTest(name = "{0} · «{1}» → {2}")
        @CsvSource(value = {
                "CA-VL-01, 2027-03-15,     200",
                "CA-VL-02, ' 2027-03-15 ', 200",
                "CA-VL-03, 2027-02-29,     400",
                "CA-VL-04, 2028-02-29,     200",
                "CA-VL-05, 15/03/2027,     400",
                "CA-VL-06, '',             400",
                "CA-VL-07, '  ',           400",
                "CA-VL-08, NULL,           400",
        }, nullValues = "NULL")
        @DisplayName("CA-VL · la fecha va en formato aaaa-mm-dd y tiene que existir")
        void fecha(String id, String fecha, int codigo) {
            assertEquals(codigo, new ControladorAdmisiones(new ServicioFalso()).consultarAdmisiones(fecha).codigo(), id);
        }

        @ParameterizedTest(name = "{0} · {1} admisiones → «{2}»")
        @CsvSource({
                "CA-VL-09, 0, 0 admisiones el 15/03/2027.",
                "CA-VL-10, 1, 1 admisión el 15/03/2027.",
                "CA-VL-11, 2, 2 admisiones el 15/03/2027.",
        })
        @DisplayName("CA-VL · el mensaje usa singular con una sola admisión")
        void mensaje(String id, int cuantas, String esperado) {
            ServicioFalso servicio = new ServicioFalso();
            servicio.lista = new ArrayList<>(Collections.nCopies(cuantas, ADMISION));
            ControladorAdmisiones.Respuesta respuesta = new ControladorAdmisiones(servicio)
                    .consultarAdmisiones("2027-03-15");
            assertEquals(esperado, respuesta.resultado().mensaje(), id);
            assertEquals(cuantas, respuesta.resultado().admisiones().size(), id);
            assertEquals(LocalDate.of(2027, 3, 15), servicio.fechaRecibida, id);
        }

        @Test
        @DisplayName("CA-EU-10 · un fallo del servicio al consultar → 500 genérico")
        void fallo() {
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallo = excepcion("IMPREVISTO");
            assertEquals(500, new ControladorAdmisiones(servicio).consultarAdmisiones("2027-03-15").codigo());
        }
    }

    @Test
    @DisplayName("CA-CO-01 · el servicio es obligatorio")
    void constructor() {
        assertThrows(NullPointerException.class, () -> new ControladorAdmisiones(null));
    }
}
