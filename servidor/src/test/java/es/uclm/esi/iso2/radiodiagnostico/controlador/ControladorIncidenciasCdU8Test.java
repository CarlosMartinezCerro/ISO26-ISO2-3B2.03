package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidenciaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ServicioIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del controlador del servidor del CdU8 diseñadas en {@code docs/testing/CdU8-diseno-pruebas.md}
 * (unidades CI y CK). El servicio es un doble que devuelve o lanza lo que pide cada caso.
 */
@DisplayName("CdU8 · Controlador del servidor de incidencias")
class ControladorIncidenciasCdU8Test {

    private static final Incidencia INCIDENCIA = new Incidencia("INC-1", "12345678Z", TipoIncidencia.OTRA,
            "Texto", null, LocalDateTime.of(2027, 3, 15, 10, 0), EstadoIncidencia.ABIERTA);

    static final class ServicioFalso implements ServicioIncidencias {
        RuntimeException fallo;
        List<Incidencia> lista = List.of(INCIDENCIA);
        final List<String> llamadas = new ArrayList<>();

        @Override
        public Incidencia comunicarIncidencia(String dni, String tipo, String descripcion, String idCita) {
            llamadas.add("comunicar " + dni + " " + tipo + " " + descripcion + " " + idCita);
            lanzar();
            return INCIDENCIA;
        }

        @Override
        public List<Incidencia> consultarIncidencias(String dni) {
            llamadas.add("consultar " + dni);
            lanzar();
            return lista;
        }

        private void lanzar() {
            if (fallo != null) {
                throw fallo;
            }
        }
    }

    static RuntimeException excepcion(String j) {
        return switch (j) {
            case "J1" -> null;
            case "J2" -> new DatosIncidenciaInvalidosException("Datos mal.");
            case "J3" -> new PacienteNoEncontradoException("No existe el paciente.");
            case "J4" -> new CitaNoEncontradaException("No existe la cita.");
            case "J5" -> new IllegalStateException("Fallo de la base de datos");
            default -> throw new IllegalArgumentException(j);
        };
    }

    @Nested
    @DisplayName("CI · Each use: respuesta del servicio (J) → código HTTP")
    class Codigos {

        @ParameterizedTest(name = "{0} · {1} {2} → {3}")
        @CsvSource({
                "CI-EU-01, comunicar, J1, 200",
                "CI-EU-02, comunicar, J2, 400",
                "CI-EU-03, comunicar, J3, 404",
                "CI-EU-04, comunicar, J4, 404",
                "CI-EU-05, comunicar, J5, 500",
                "CI-EU-06, consultar, J1, 200",
                "CI-EU-07, consultar, J2, 400",
                "CI-EU-08, consultar, J3, 404",
                "CI-EU-09, consultar, J5, 500",
        })
        @DisplayName("CI · cada excepción del modelo tiene su código (apartado 6.3)")
        void codigos(String id, String operacion, String j, int codigo) {
            ServicioFalso servicio = new ServicioFalso();
            servicio.fallo = excepcion(j);
            ControladorIncidencias controlador = new ControladorIncidencias(servicio);

            ControladorIncidencias.Respuesta respuesta = operacion.equals("comunicar")
                    ? controlador.comunicarIncidencia("12345678Z", new DatosIncidencia("OTRA", "Texto", null))
                    : controlador.consultarIncidencias("12345678Z");

            assertEquals(codigo, respuesta.codigo(), id);
            assertEquals(codigo == 200, respuesta.resultado().correcto(), id);
            if (j.equals("J5")) {
                assertEquals(ControladorIncidencias.ERROR_INTERNO, respuesta.resultado().mensaje(), id);
            } else if (!j.equals("J1")) {
                assertEquals(servicio.fallo.getMessage(), respuesta.resultado().mensaje(), id);
                assertEquals(List.of(), respuesta.resultado().incidencias(), id);
            }
        }
    }

    @Nested
    @DisplayName("CI · Mensajes y decisiones")
    class Mensajes {

        @Test
        @DisplayName("CI-EU-10 · comunicar: mensaje con el código y la incidencia en la respuesta")
        void comunicar() {
            ServicioFalso servicio = new ServicioFalso();
            var r = new ControladorIncidencias(servicio).comunicarIncidencia(" 12345678z ",
                    new DatosIncidencia("cita", "Texto", "CITA-1")).resultado();

            assertEquals("Incidencia INC-1 registrada. El personal del servicio la revisará.", r.mensaje());
            assertEquals(List.of(INCIDENCIA), r.incidencias());
            assertEquals(List.of("comunicar  12345678z  cita Texto CITA-1"), servicio.llamadas,
                    "el controlador pasa los datos tal cual; los normaliza el servicio");
        }

        @ParameterizedTest(name = "{0} · {1} incidencia(s) → «{2}»")
        @CsvSource({
                "CI-DC-01, 0, No ha comunicado ninguna incidencia.",
                "CI-DC-02, 1, Tiene 1 incidencia(s).",
        })
        @DisplayName("CI · consultar: mensaje según haya incidencias o no (apartado 8)")
        void consultar(String id, int cuantas, String mensaje) {
            ServicioFalso servicio = new ServicioFalso();
            servicio.lista = cuantas == 0 ? List.of() : List.of(INCIDENCIA);
            var r = new ControladorIncidencias(servicio).consultarIncidencias("12345678Z").resultado();
            assertEquals(mensaje, r.mensaje(), id);
            assertEquals(cuantas, r.incidencias().size(), id);
        }

        @Test
        @DisplayName("CI-DC-03 · sin cuerpo (datos null) → 400 sin llamar al servicio")
        void sinDatos() {
            ServicioFalso servicio = new ServicioFalso();
            var respuesta = new ControladorIncidencias(servicio).comunicarIncidencia("12345678Z", null);
            assertEquals(400, respuesta.codigo());
            assertEquals("Faltan los datos de la incidencia.", respuesta.resultado().mensaje());
            assertEquals(List.of(), servicio.llamadas);
        }
    }

    @Test
    @DisplayName("CK-EU-01 · el servicio es obligatorio")
    void constructor() {
        assertThrows(NullPointerException.class, () -> new ControladorIncidencias(null));
    }
}
