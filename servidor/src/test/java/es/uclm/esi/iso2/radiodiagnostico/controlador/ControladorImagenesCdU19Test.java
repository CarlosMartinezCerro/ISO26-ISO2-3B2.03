package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.informe.AccesoDenegadoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagenInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Imagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoConsultaImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoListadoImagenes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioImagenes;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades CL ({@code imagenesPaciente}), CI ({@code consultarImagen}) y CK (constructor)
 * de {@link ControladorImagenes}. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 * El servicio es un doble que responde según el código V.
 */
@DisplayName("CdU19 · ControladorImagenes")
class ControladorImagenesCdU19Test {

    private static final Imagen IMG_1 = imagen("IMG-001");
    private static final Imagen IMG_2 = imagen("IMG-002");

    @Nested
    @DisplayName("CL · Each use: listado de imágenes del paciente")
    class Listado {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CL-EU-01 a CL-EU-05")
        @CsvSource(delimiter = '|', value = {
                "CL-EU-01 = CL-DC-02 | V1 | true  | 2 imagen(es) encontradas. | 2",
                "CL-EU-02 | V2 | true  | 1 imagen(es) encontradas. | 1",
                "CL-EU-03 = CL-DC-01 | V3 | true  | El paciente 12345678Z no tiene imágenes disponibles. | 0",
                "CL-EU-04 | V4 | false | El campo paciente es obligatorio. | 0",
                "CL-EU-05 | V5 | false | " + ControladorImagenes.ERROR_INTERNO + " | 0"})
        void listado(String id, String v, boolean correcto, String mensaje, int imagenes) {
            ServicioFalso servicio = new ServicioFalso(v);

            ResultadoListadoImagenes resultado =
                    new ControladorImagenes(servicio).imagenesPaciente("MED-001", "12345678Z");

            assertEquals(correcto, resultado.correcto(), id);
            assertEquals(mensaje, resultado.mensaje(), id);
            assertEquals(imagenes, resultado.imagenes().size(), id);
            if (v.equals("V1")) {
                assertEquals(List.of(IMG_2, IMG_1), resultado.imagenes(), id + ": mismo orden que el servicio");
            }
            assertEquals("MED-001", servicio.medicoRecibido, id);
            assertEquals("12345678Z", servicio.valorRecibido, id);
        }

        @Test
        @DisplayName("CL-EU-06: un fallo no previsto se propaga (RutasImagenes responde 500)")
        void falloNoPrevisto() {
            ControladorImagenes controlador = new ControladorImagenes(new ServicioFalso("V6"));
            assertThrows(IllegalArgumentException.class,
                    () -> controlador.imagenesPaciente("MED-001", "12345678Z"));
        }
    }

    @Nested
    @DisplayName("CI · Each use: consulta de una imagen")
    class Consulta {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-EU-01 a CI-EU-05")
        @CsvSource(delimiter = '|', value = {
                "CI-EU-01 | V1 | true  | Imagen recuperada.",
                "CI-EU-02 | V4 | false | El campo imagen es obligatorio.",
                "CI-EU-03 | V7 | false | No existe la imagen IMG-999.",
                "CI-EU-04 | V8 | false | La imagen IMG-003 no pertenece a un paciente de este médico.",
                "CI-EU-05 | V5 | false | " + ControladorImagenes.ERROR_INTERNO})
        void consulta(String id, String v, boolean correcto, String mensaje) {
            ServicioFalso servicio = new ServicioFalso(v);

            ResultadoConsultaImagen resultado = new ControladorImagenes(servicio).consultarImagen("MED-001", "IMG-002");

            assertEquals(correcto, resultado.correcto(), id);
            assertEquals(mensaje, resultado.mensaje(), id);
            if (correcto) {
                assertSame(IMG_2, resultado.imagen(), id);
            } else {
                assertNull(resultado.imagen(), id);
            }
            assertEquals("MED-001", servicio.medicoRecibido, id);
            assertEquals("IMG-002", servicio.valorRecibido, id);
        }

        @Test
        @DisplayName("CI-EU-06: un fallo no previsto se propaga")
        void falloNoPrevisto() {
            ControladorImagenes controlador = new ControladorImagenes(new ServicioFalso("V6"));
            assertThrows(IllegalArgumentException.class, () -> controlador.consultarImagen("MED-001", "IMG-002"));
        }
    }

    @Test
    @DisplayName("CK-EU-01: el servicio es obligatorio")
    void servicioObligatorio() {
        NullPointerException error = assertThrows(NullPointerException.class, () -> new ControladorImagenes(null));
        assertTrue(error.getMessage().contains("servicio"));
    }

    private static Imagen imagen(String id) {
        return new Imagen(id, "INF-001", "12345678Z", "MED-001", "Radiografía", "torax.png",
                new byte[] {1, 2, 3}, LocalDateTime.of(2026, 11, 2, 9, 0), "pacs://" + id);
    }

    /** Servicio falso: V1 dos imágenes, V2 una, V3 ninguna, V4 datos inválidos, V5 fallo de la base de datos,
     *  V6 fallo no previsto, V7 no existe, V8 imagen de otro médico. */
    private static final class ServicioFalso implements ServicioImagenes {
        private final String v;
        String medicoRecibido;
        String valorRecibido;

        ServicioFalso(String v) {
            this.v = v;
        }

        @Override
        public Imagen crearImagen(DatosImagen datos) {
            throw new AssertionError("No es del CdU19");
        }

        @Override
        public List<Imagen> listarImagenesDeInforme(String idInforme) {
            throw new AssertionError("No es del CdU19");
        }

        @Override
        public List<Imagen> listarImagenesPaciente(String idMedico, String dniPaciente) {
            medicoRecibido = idMedico;
            valorRecibido = dniPaciente;
            return switch (v) {
                case "V1" -> List.of(IMG_2, IMG_1);
                case "V2" -> List.of(IMG_1);
                case "V3" -> List.of();
                default -> {
                    lanzar("paciente");
                    yield List.of();
                }
            };
        }

        @Override
        public Imagen consultarImagen(String idMedico, String idImagen) {
            medicoRecibido = idMedico;
            valorRecibido = idImagen;
            if (v.equals("V1")) {
                return IMG_2;
            }
            lanzar("imagen");
            return null;
        }

        private void lanzar(String campo) {
            switch (v) {
                case "V4" -> throw new DatosImagenInvalidosException("El campo " + campo + " es obligatorio.");
                case "V5" -> throw new IllegalStateException("No se pudieron buscar las imágenes.");
                case "V6" -> throw new IllegalArgumentException("fallo no previsto");
                case "V7" -> throw new ImagenNoEncontradaException("No existe la imagen IMG-999.");
                case "V8" -> throw new AccesoDenegadoException(
                        "La imagen IMG-003 no pertenece a un paciente de este médico.");
                default -> fail("Respuesta desconocida: " + v);
            }
        }
    }
}
