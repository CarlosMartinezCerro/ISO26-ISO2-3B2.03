package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU40, unidad AG ({@link AlmacenImagenesLocalJson}), escribiendo de verdad en una carpeta temporal.
 * Diseño: docs/testing/CdU40-diseno-pruebas.md.
 */
@DisplayName("CdU40 · AlmacenImagenesLocalJson")
class AlmacenImagenesLocalJsonCdU40Test {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0, 1, 2, (byte) 0xFF};
    private static final DatosImagen DATOS =
            new DatosImagen("INF-001", "12345678Z", "MED-001", "Resonancia magnética", "rodilla.png", PNG);

    @TempDir
    Path carpeta;

    private final AlmacenImagenesLocalJson almacen = new AlmacenImagenesLocalJson();

    @Nested
    @DisplayName("AG · Each use")
    class EachUse {

        @Test
        @DisplayName("AG-EU-01: guarda un JSON que se lee de vuelta igual, con el contenido en Base64 y en UTF-8")
        void guardaYSeLeeIgual() throws IOException {
            Path guardado = almacen.guardar(DATOS, carpeta.resolve("imagen.json"));

            assertEquals(carpeta.resolve("imagen.json").toAbsolutePath().normalize(), guardado);
            String texto = Files.readString(guardado, StandardCharsets.UTF_8);
            assertTrue(texto.contains("\"tipoPrueba\" : \"Resonancia magnética\""));
            DatosImagen leidos = new ObjectMapper().readValue(texto, DatosImagen.class);
            assertEquals(DATOS.idInforme(), leidos.idInforme());
            assertEquals(DATOS.dniPaciente(), leidos.dniPaciente());
            assertEquals(DATOS.idMedico(), leidos.idMedico());
            assertEquals(DATOS.tipoPrueba(), leidos.tipoPrueba());
            assertEquals(DATOS.nombreFichero(), leidos.nombreFichero());
            assertArrayEquals(PNG, leidos.contenido());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("AG-EU-02 a AG-EU-04: extensión .json (se añade si falta; no se duplica)")
        @CsvSource({"AG-EU-02, imagen, imagen.json", "AG-EU-03, imagen.json, imagen.json",
                "AG-EU-04, imagen.JSON, imagen.JSON", "AG-EU-05, imagen.png, imagen.png.json"})
        void extension(String id, String nombre, String esperado) {
            Path guardado = almacen.guardar(DATOS, carpeta.resolve(nombre));

            assertEquals(esperado, guardado.getFileName().toString(), id);
            assertTrue(Files.exists(guardado), id);
        }

        @Test
        @DisplayName("AG-EU-06: si ya existe, lo sustituye")
        void sobrescribe() throws IOException {
            Path destino = carpeta.resolve("imagen.json");
            Files.writeString(destino, "contenido anterior");

            almacen.guardar(DATOS, destino);

            assertTrue(Files.readString(destino).contains("INF-001"));
        }

        @Test
        @DisplayName("AG-EU-07: sin destino, error controlado; sin datos, NullPointerException")
        void argumentosNull() {
            ErrorGuardadoImagenLocalException e =
                    assertThrows(ErrorGuardadoImagenLocalException.class, () -> almacen.guardar(DATOS, null));
            assertEquals("No se ha indicado dónde guardar la imagen.", e.getMessage());
            assertThrows(NullPointerException.class, () -> almacen.guardar(null, carpeta.resolve("x.json")));
        }

        @Test
        @DisplayName("AG-EU-08: una ruta relativa se guarda como absoluta")
        void rutaRelativa() {
            assertTrue(AlmacenImagenesLocalJson.rutaFinal(Path.of("relativa.json")).isAbsolute());
        }
    }

    @Nested
    @DisplayName("AG · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("AG-CE-01: el destino es una carpeta → error y no se crea «carpeta.json»")
        void destinoCarpeta() throws IOException {
            Path imagenes = Files.createDirectory(carpeta.resolve("imagenes"));

            ErrorGuardadoImagenLocalException e =
                    assertThrows(ErrorGuardadoImagenLocalException.class, () -> almacen.guardar(DATOS, imagenes));

            assertTrue(e.getMessage().endsWith("la ruta elegida es una carpeta."));
            assertFalse(Files.exists(carpeta.resolve("imagenes.json")));
        }

        @Test
        @DisplayName("AG-CE-02: «imagen» sin extensión cuando ya existe la carpeta «imagen.json» → error")
        void destinoConExtensionEsCarpeta() throws IOException {
            Files.createDirectory(carpeta.resolve("imagen.json"));

            ErrorGuardadoImagenLocalException e = assertThrows(ErrorGuardadoImagenLocalException.class,
                    () -> almacen.guardar(DATOS, carpeta.resolve("imagen")));

            assertTrue(e.getMessage().endsWith("la ruta elegida es una carpeta."));
        }

        @Test
        @DisplayName("AG-CE-03: la carpeta del destino no existe → error y no se crea")
        void carpetaInexistente() {
            Path destino = carpeta.resolve("no-existe").resolve("imagen.json");

            ErrorGuardadoImagenLocalException e =
                    assertThrows(ErrorGuardadoImagenLocalException.class, () -> almacen.guardar(DATOS, destino));

            assertTrue(e.getMessage().endsWith("la carpeta no existe."));
            assertFalse(Files.exists(destino.getParent()));
        }

        @Test
        @DisplayName("AG-CE-04: no deja ficheros temporales en la carpeta")
        void sinTemporales() throws IOException {
            almacen.guardar(DATOS, carpeta.resolve("imagen.json"));

            try (Stream<Path> ficheros = Files.list(carpeta)) {
                assertEquals(1, ficheros.count());
            }
        }

        @Test
        @DisplayName("AG-CE-05: una imagen de 2 MB se guarda y se lee completa")
        void imagenGrande() throws IOException {
            byte[] grande = new byte[2 * 1024 * 1024];
            for (int i = 0; i < grande.length; i++) {
                grande[i] = (byte) (i * 31);
            }
            Path guardado = almacen.guardar(new DatosImagen("INF-1", "12345678Z", "MED-1", "TAC", "a.dcm", grande),
                    carpeta.resolve("grande"));

            assertArrayEquals(grande, new ObjectMapper().readValue(guardado.toFile(), DatosImagen.class).contenido());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("AG-CE-06 a AG-CE-10: motivo del error que ve el médico")
        @CsvSource(delimiter = '|', value = {
                "AG-CE-06 | ACCESO | no hay permiso para escribir en esa ruta.",
                "AG-CE-07 | SEGURIDAD | no hay permiso para escribir en esa ruta.",
                "AG-CE-08 | RUTA | la ruta no es válida.",
                "AG-CE-09 | SISTEMA | No queda espacio en el disco",
                "AG-CE-10 | SIN_MENSAJE | IOException"})
        void motivo(String id, String tipo, String esperado) {
            Exception excepcion = switch (tipo) {
                case "ACCESO" -> new AccessDeniedException("C:/x");
                case "SEGURIDAD" -> new SecurityException("denegado");
                case "RUTA" -> new InvalidPathException("C:/<>", "carácter no válido");
                case "SISTEMA" -> new FileSystemException("C:/x", null, "No queda espacio en el disco");
                default -> new IOException();
            };

            assertEquals(esperado, AlmacenImagenesLocalJson.motivo(excepcion), id);
        }
    }
}
