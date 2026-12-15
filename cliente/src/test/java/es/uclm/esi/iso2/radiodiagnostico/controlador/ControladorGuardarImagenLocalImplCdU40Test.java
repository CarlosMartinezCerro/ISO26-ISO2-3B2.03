package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenImagenesLocal;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorGuardadoImagenLocalException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGuardarImagenLocal;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU40, unidad CG ({@link ControladorGuardarImagenLocalImpl}), con vista y almacén falsos.
 * Diseño: docs/testing/CdU40-diseno-pruebas.md.
 */
@DisplayName("CdU40 · ControladorGuardarImagenLocalImpl")
class ControladorGuardarImagenLocalImplCdU40Test {

    private static final byte[] PNG = {1, 2, 3};
    private static final Path DESTINO = Path.of("C:/imagenes/imagen.json");
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-11T09:00:00Z"), ZoneId.of("Europe/Madrid"));
    private static final String TODOS_FALTAN = ControladorGuardarImagenLocalImpl.MENSAJE_FALTAN
            + "informe, DNI del paciente, médico, tipo de prueba, fichero.";

    private final VistaFalsa vista = new VistaFalsa();
    private final AlmacenFalso almacen = new AlmacenFalso();
    private final ControladorGuardarImagenLocalImpl controlador =
            new ControladorGuardarImagenLocalImpl(vista, almacen, RELOJ);

    @Nested
    @DisplayName("CG · Each use, clases de equivalencia y valores límite")
    class EachUse {

        @Test
        @DisplayName("CG-EU-01: datos correctos → propone un nombre sin datos personales, guarda lo recortado y limpia")
        void guardaCorrecto() {
            vista.datos = new DatosImagen(" INF-001 ", " 12345678Z ", " MED-001 ", "TAC", " rodilla.png ", PNG);

            controlador.guardarImagen();

            assertEquals(List.of("imagen-local-2026-12-11.json"), vista.nombresSugeridos);
            DatosImagen guardados = almacen.guardados.get(0);
            assertEquals(List.of("INF-001", "12345678Z", "MED-001", "TAC", "rodilla.png"),
                    List.of(guardados.idInforme(), guardados.dniPaciente(), guardados.idMedico(),
                            guardados.tipoPrueba(), guardados.nombreFichero()));
            assertEquals(List.of(ControladorGuardarImagenLocalImpl.MENSAJE_GUARDADO + DESTINO + "."), vista.exitos);
            assertEquals(1, vista.limpiezas);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-EU-02 a CG-EU-06: falta un campo (uno cada vez)")
        @CsvSource(delimiter = '|', value = {
                "CG-EU-02 | informe", "CG-EU-03 | DNI del paciente", "CG-EU-04 | médico",
                "CG-EU-05 | tipo de prueba", "CG-EU-06 | fichero"})
        void faltaUnCampo(String id, String campo) {
            vista.datos = new DatosImagen(
                    campo.equals("informe") ? "  " : "INF-001",
                    campo.equals("DNI del paciente") ? "" : "12345678Z",
                    campo.equals("médico") ? null : "MED-001",
                    campo.equals("tipo de prueba") ? null : "TAC",
                    campo.equals("fichero") ? null : "a.png",
                    campo.equals("fichero") ? null : PNG);

            controlador.guardarImagen();

            assertEquals(List.of(ControladorGuardarImagenLocalImpl.MENSAJE_FALTAN + campo + "."), vista.errores, id);
            assertTrue(almacen.guardados.isEmpty(), id);
            assertTrue(vista.nombresSugeridos.isEmpty(), id);
        }

        @Test
        @DisplayName("CG-EU-07: la vista no devuelve datos → faltan todos los campos")
        void sinDatos() {
            vista.datos = null;

            controlador.guardarImagen();

            assertEquals(List.of(TODOS_FALTAN), vista.errores);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-VL-01 a CG-VL-06: DNI del paciente (8 dígitos y letra de control)")
        @CsvSource({"CG-VL-01, 12345678Z, true", "CG-VL-02, 12345678z, true", "CG-VL-03, 12345678A, false",
                "CG-VL-04, 1234567Z, false", "CG-VL-05, 123456789Z, false", "CG-VL-06, 1234567AZ, false"})
        void dni(String id, String dni, boolean valido) {
            assertEquals(valido, ControladorGuardarImagenLocalImpl.dniValido(dni), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-EU-08 a CG-EU-15: fichero de la imagen (contenido y formato)")
        @CsvSource(delimiter = '|', value = {
                "CG-EU-08 | rodilla.png | 3 | OK",
                "CG-EU-09 | RODILLA.JPEG | 3 | OK",
                "CG-EU-10 | torax.dcm | 1 | OK",
                "CG-EU-11 | torax.jpg | -1 | " + ControladorGuardarImagenLocalImpl.MENSAJE_ILEGIBLE,
                "CG-EU-12 | torax.jpg | 0 | " + ControladorGuardarImagenLocalImpl.MENSAJE_VACIO,
                "CG-EU-13 | torax.gif | 3 | " + ControladorGuardarImagenLocalImpl.MENSAJE_FORMATO,
                "CG-EU-14 | .png | 3 | " + ControladorGuardarImagenLocalImpl.MENSAJE_FORMATO,
                "CG-EU-15 | png | 3 | " + ControladorGuardarImagenLocalImpl.MENSAJE_FORMATO})
        void fichero(String id, String nombre, int bytes, String esperado) {
            vista.datos = new DatosImagen("INF-001", "12345678Z", "MED-001", "TAC", nombre,
                    bytes < 0 ? null : new byte[bytes]);

            controlador.guardarImagen();

            if (esperado.equals("OK")) {
                assertEquals(1, almacen.guardados.size(), id);
            } else {
                assertEquals(List.of(esperado), vista.errores, id);
                assertTrue(almacen.guardados.isEmpty(), id);
            }
        }

        @Test
        @DisplayName("CG-EU-16: el médico cancela el diálogo → no se guarda nada ni se muestra ningún mensaje")
        void cancela() {
            vista.destino = null;

            controlador.guardarImagen();

            assertTrue(almacen.guardados.isEmpty());
            assertTrue(vista.errores.isEmpty());
            assertTrue(vista.exitos.isEmpty());
        }

        @Test
        @DisplayName("CG-EU-17: el diálogo devuelve una ruta que no se puede representar")
        void rutaInvalida() {
            vista.rutaInvalida = true;

            controlador.guardarImagen();

            assertEquals(List.of(ControladorGuardarImagenLocalImpl.MENSAJE_RUTA), vista.errores);
            assertTrue(almacen.guardados.isEmpty());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-EU-18 y CG-EU-19: no se puede escribir → su mensaje (o uno genérico) y se conserva el formulario")
        @CsvSource(delimiter = '|', value = {
                "CG-EU-18 | No se pudo guardar la imagen en C:/x.json: la carpeta no existe. | "
                        + "No se pudo guardar la imagen en C:/x.json: la carpeta no existe.",
                "CG-EU-19 | '  ' | " + ControladorGuardarImagenLocalImpl.MENSAJE_ERROR})
        void errorAlGuardar(String id, String mensaje, String esperado) {
            almacen.error = new ErrorGuardadoImagenLocalException(mensaje, null);

            controlador.guardarImagen();

            assertEquals(List.of(esperado), vista.errores, id);
            assertEquals(0, vista.limpiezas, id);
        }

        @Test
        @DisplayName("CG-EU-20: sin vista, sin almacén o sin reloj no se puede crear el controlador")
        void constructores() {
            assertThrows(NullPointerException.class, () -> new ControladorGuardarImagenLocalImpl(null, almacen));
            assertThrows(NullPointerException.class, () -> new ControladorGuardarImagenLocalImpl(vista, null));
            assertThrows(NullPointerException.class,
                    () -> new ControladorGuardarImagenLocalImpl(vista, almacen, null));
        }
    }

    @Nested
    @DisplayName("CG · Pairwise (campos × DNI × fichero × destino × almacén)")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-PW-01 a CG-PW-12: 12 casos cubren los 89 pares (PICT, CdU40-CG)")
        @CsvFileSource(resources = "/cdu40/cg-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
        void pairwise(String id, String campos, String dni, String fichero, String destino, String almacenado,
                String esperado) {
            vista.datos = new DatosImagen(
                    campos.equals("N1") ? "INF-001" : "",
                    switch (dni) {
                        case "D1" -> "12345678Z";
                        case "D2" -> "12345678A";
                        default -> "1234Z";
                    },
                    campos.equals("N3") ? " " : "MED-001",
                    "TAC",
                    fichero.equals("F4") ? "rodilla.gif" : "rodilla.png",
                    switch (fichero) {
                        case "F2" -> null;
                        case "F3" -> new byte[0];
                        default -> PNG;
                    });
            vista.destino = destino.equals("R2") ? null : DESTINO;
            vista.rutaInvalida = destino.equals("R3");
            if (almacenado.equals("A2")) {
                almacen.error = new ErrorGuardadoImagenLocalException("Disco lleno.", null);
            }

            controlador.guardarImagen();

            String mensaje = switch (esperado) {
                case "FALTAN" -> vista.errores.get(0).startsWith(ControladorGuardarImagenLocalImpl.MENSAJE_FALTAN)
                        ? "FALTAN" : vista.errores.get(0);
                case "DNI" -> vista.errores.get(0).equals(ControladorGuardarImagenLocalImpl.MENSAJE_DNI)
                        ? "DNI" : vista.errores.get(0);
                case "ILEGIBLE", "VACIO", "FORMATO", "RUTA", "ERROR_ALMACEN" -> vista.errores.size() == 1
                        ? esperado : "sin error";
                case "CANCELA" -> vista.errores.isEmpty() && vista.exitos.isEmpty() ? "CANCELA" : "con mensaje";
                default -> vista.exitos.size() == 1 ? "GUARDADA" : "sin guardar";
            };
            assertEquals(esperado, mensaje, id);
            assertEquals(esperado.equals("GUARDADA") || esperado.equals("ERROR_ALMACEN"),
                    !almacen.intentos.isEmpty(), id);
        }
    }

    private static final class VistaFalsa implements VistaGuardarImagenLocal {
        DatosImagen datos = new DatosImagen("INF-001", "12345678Z", "MED-001", "TAC", "rodilla.png", PNG);
        Path destino = DESTINO;
        boolean rutaInvalida;
        final List<String> nombresSugeridos = new ArrayList<>();
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();
        int limpiezas;

        @Override
        public DatosImagen obtenerDatos() {
            return datos;
        }

        @Override
        public Path elegirDestino(String nombreSugerido) {
            nombresSugeridos.add(nombreSugerido);
            if (rutaInvalida) {
                throw new InvalidPathException("C:/<>", "carácter no válido");
            }
            return destino;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }
    }

    private static final class AlmacenFalso implements AlmacenImagenesLocal {
        ErrorGuardadoImagenLocalException error;
        final List<DatosImagen> intentos = new ArrayList<>();
        final List<DatosImagen> guardados = new ArrayList<>();

        @Override
        public Path guardar(DatosImagen datos, Path destino) {
            intentos.add(datos);
            if (error != null) {
                throw error;
            }
            guardados.add(datos);
            return destino;
        }
    }
}
