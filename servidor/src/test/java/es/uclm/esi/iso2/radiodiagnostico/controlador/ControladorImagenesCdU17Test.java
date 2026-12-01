package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagenInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Imagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.PacsNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoCreacionImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioImagenes;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidades CI y CK. Diseño: docs/testing/CdU17-diseno-pruebas.md (4.3 y 7.3).
 * Con dos variables, pairwise coincide con el producto cartesiano y contiene a each use (6.4).
 * Solo están los casos que no cubre (o cubre en parte) {@link ControladorImagenesTest}.
 */
@DisplayName("CdU17 · ControladorImagenes")
class ControladorImagenesCdU17Test {

    private static final DatosImagen J1 = new DatosImagen("INF-001", "12345678Z", "MED-001",
            "Radiografía", "torax.dcm", new byte[] {1, 2, 3});
    private static final Imagen IMAGEN = new Imagen("IMG-001", "INF-001", "12345678Z", "MED-001",
            "Radiografía", "torax.dcm", new byte[] {1, 2, 3}, LocalDateTime.of(2026, 11, 18, 10, 0),
            "pacs-test/IMG-001");
    private static final String MENSAJE_S2 = "El campo informe es obligatorio.";
    private static final String MENSAJE_S3 = "El PACS no responde.";
    private static final NullPointerException FALLO_S5 = new NullPointerException("fallo no previsto");

    private final ServicioImagenes servicio = mock(ServicioImagenes.class);
    private final ControladorImagenes controlador = new ControladorImagenes(servicio);

    @Nested
    @DisplayName("CI y CK · Each use")
    class EachUse {

        @Test
        @DisplayName("CI-PW-02: el servicio rechaza los datos (el test actual usa otro campo)")
        void datosInvalidosEachUse() {
            comprobar("J1", "S2", "RECHAZO(" + MENSAJE_S2 + ")");
        }

        @Test
        @DisplayName("CI-PW-04: fallo de persistencia, sin mostrar el detalle interno")
        void falloDePersistenciaEachUse() {
            comprobar("J1", "S4", "RECHAZO(" + ControladorImagenes.ERROR_INTERNO + ")");
        }

        @Test
        @DisplayName("CI-PW-05: un fallo no previsto se propaga")
        void falloNoPrevistoEachUse() {
            comprobar("J1", "S5", "NPE");
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ControladorImagenes(null));
        }
    }

    @Nested
    @DisplayName("CI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-PW-06 a CI-PW-10: datos null (el controlador no los mira)")
        @CsvSource(delimiter = '|', value = {
                "CI-PW-06 | S1 | CREADA",
                "CI-PW-07 | S2 | RECHAZO(" + MENSAJE_S2 + ")",
                "CI-PW-08 | S3 | RECHAZO(" + MENSAJE_S3 + ")",
                "CI-PW-09 | S4 | RECHAZO(" + ControladorImagenes.ERROR_INTERNO + ")",
                "CI-PW-10 | S5 | NPE"})
        void datosNulosPairwise(String id, String servicio, String esperado) {
            comprobar("J2", servicio, esperado);
        }
    }

    /** Postcondición: el servicio se llama una vez con los datos recibidos. */
    private void comprobar(String datosCodigo, String respuesta, String esperado) {
        DatosImagen datos = datosCodigo.equals("J1") ? J1 : null;
        switch (respuesta) {
            case "S1" -> when(servicio.crearImagen(datos)).thenReturn(IMAGEN);
            case "S2" -> when(servicio.crearImagen(datos)).thenThrow(new DatosImagenInvalidosException(MENSAJE_S2));
            case "S3" -> when(servicio.crearImagen(datos)).thenThrow(new PacsNoDisponibleException(MENSAJE_S3));
            case "S4" -> when(servicio.crearImagen(datos)).thenThrow(new IllegalStateException("detalle interno"));
            case "S5" -> when(servicio.crearImagen(datos)).thenThrow(FALLO_S5);
            default -> throw new IllegalArgumentException(respuesta);
        }

        if (esperado.equals("NPE")) {
            assertSame(FALLO_S5, assertThrows(NullPointerException.class,
                    () -> controlador.crearImagen(datos)));
        } else if (esperado.equals("CREADA")) {
            assertEquals(new ResultadoCreacionImagen(true,
                    "Imagen IMG-001 creada para el informe INF-001."), controlador.crearImagen(datos));
        } else {
            String mensaje = esperado.substring("RECHAZO(".length(), esperado.length() - 1);
            ResultadoCreacionImagen resultado = controlador.crearImagen(datos);
            assertEquals(new ResultadoCreacionImagen(false, mensaje), resultado);
            assertFalse(resultado.mensaje().contains("detalle interno"));
        }
        verify(servicio).crearImagen(datos);
    }
}
