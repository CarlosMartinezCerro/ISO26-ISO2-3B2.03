package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.DosFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU39, unidad AG. Diseño: docs/testing/CdU39-diseno-pruebas.md (apartados 4.2, 6.2 y 7.2).
 * Todo se escribe dentro de {@code @TempDir} y con rutas absolutas. E3 se prepara según el sistema
 * operativo (anexo B) y los permisos se devuelven al terminar. Datos ficticios (RGPD).
 */
@DisplayName("CdU39 · AlmacenInformesLocalJson")
class AlmacenInformesLocalJsonCdU39Test {

    private static final String ANTERIOR = "contenido anterior";
    private static final String PREFIJO = "No se pudo guardar el informe en ";

    private static final DatosCreacionInforme I1 = new DatosCreacionInforme("00000000T", "11111111H",
            "Traumatología", "Caída en la montaña", "Dolor de rodilla", "Esguince leve", "Radiografía", "Reposo",
            false, LocalDate.of(2026, 12, 10), "Sin alergias", "Ninguno", "Sin historial previo");
    private static final DatosCreacionInforme I2 = new DatosCreacionInforme("00000000T", "11111111H",
            "Traumatología", "", "Dolor de rodilla", "Esguince leve", "", "", false, LocalDate.of(2026, 12, 10),
            "", "", "");
    private static final DatosCreacionInforme I4 = new DatosCreacionInforme("00000000T", "11111111H",
            "Traumatología", "Caída en la montaña", "Dolor de rodilla", "Dice \"me duele\"\n\tC:\\temp",
            "Radiografía", "Reposo", false, LocalDate.of(2026, 12, 10), "Sin alergias", "Ninguno",
            "Sin historial previo");
    private static final DatosCreacionInforme I5 = new DatosCreacionInforme("00000000T", "11111111H",
            "Traumatología", null, "Dolor de rodilla", "Esguince leve", null, null, false,
            LocalDate.of(2026, 12, 10), null, null, null);
    private static final DatosCreacionInforme I6 = new DatosCreacionInforme("00000000T", "11111111H",
            "Traumatología", "Caída en la montaña", "Dolor de rodilla", "Esguince leve", "Radiografía", "Reposo",
            false, LocalDate.of(2026, 1, 5), "Sin alergias", "Ninguno", "Sin historial previo");
    private static final DatosCreacionInforme[] DATOS = {I1, I2, null, I4, I5, I6};
    /** D1 a D4: el nombre que se pasa y el nombre final. */
    private static final String[][] NOMBRES = {{"informe.json", "informe.json"}, {"informe", "informe.json"},
        {"informe.JSON", "informe.JSON"}, {"informe.txt", "informe.txt.json"}};

    @TempDir
    Path t;

    private final AlmacenInformesLocalJson almacen = new AlmacenInformesLocalJson();
    private final ObjectMapper lector = new ObjectMapper().registerModule(new JavaTimeModule());
    private final List<Runnable> restaurar = new ArrayList<>();

    @AfterEach
    void devolverPermisos() {
        restaurar.forEach(Runnable::run);
    }

    @Nested
    @DisplayName("AG · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("AG-EU-01 a AG-EU-07")
        @CsvSource(delimiter = '|', value = {
                "AG-EU-01 = AG-PW-01 = AG-DC-01..07 (false) = AG-MC-03 | I1 D1 E1 | OK(informe.json)",
                "AG-EU-02 = AG-DC-04 (false) | I2 D2 E2 | OK(informe.json)",
                "AG-EU-03 | I4 D3 E1 | OK(informe.JSON)",
                "AG-EU-04 | I5 D4 E2 | OK(informe.txt.json)",
                "AG-EU-05 = AG-PW-21 | I6 D1 E1 | OK(informe.json)",
                "AG-EU-06 = AG-DC-01 (true) | I3 D1 E1 | NPE",
                "AG-EU-07 = AG-DC-07 (true) = AG-DC-08 (true) = AG-DC-09 | I1 D1 E3 | ERROR(permiso)"})
        void datosDestinoYEstado(String id, String entradas, String esperado) throws IOException {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("AG-EU-08 a AG-EU-19 · destinos no válidos y límites")
        @CsvSource(delimiter = '|', value = {
                "AG-EU-08 = AG-DC-02 (true) | D5 | ERROR(sin destino)",
                "AG-EU-09 = AG-DC-03 (true, carpeta) = AG-MC-05 · PX-11 | D6 | ERROR(carpeta)",
                "AG-EU-10 | D7 | ERROR(carpeta)",
                "AG-EU-11 = AG-DC-06 (true) = AG-MC-02 | D8 | ERROR(no existe)",
                "AG-EU-12 = AG-DC-03 (true, raíz) = AG-MC-04 | D9 | ERROR(carpeta)",
                "AG-EU-19 = AG-DC-05 (true) · PX-11 | D16 | ERROR(carpeta)",
                "AG-EU-13 | D10 | OK(249)",
                "AG-EU-14 | D11 | OK(250)",
                "AG-EU-15 = AG-DC-08 (false) | D12 | ERROR(sistema)",
                "AG-EU-16 | D13 | ERROR(sistema)",
                "AG-EU-17 | D14 | OK(.json)",
                "AG-EU-18 | D15 | OK(informe.json)"})
        void destinos(String id, String destino, String esperado) throws IOException {
            Path ruta = switch (destino) {
                case "D5" -> null;
                // La propia carpeta de trabajo. Con PX-11 corregido se rechaza antes de escribir nada
                // (en la fase 3 se usó T/carpeta para no escribir fuera de @TempDir; anexo C).
                case "D6" -> t;
                // D16 (fase 4, PX-11): T/sub no existe, pero T/sub.json es una carpeta (a5 true).
                case "D16" -> Files.createDirectory(t.resolve("sub.json")).resolveSibling("sub");
                case "D7" -> Files.createDirectory(t.resolve("sub.json"));
                case "D8" -> t.resolve("no-existe").resolve("informe.json");
                case "D9" -> t.getRoot();
                case "D10" -> t.resolve("a".repeat(249) + ".json");
                case "D11" -> t.resolve("a".repeat(250) + ".json");
                case "D12" -> t.resolve("a".repeat(251) + ".json");
                case "D13" -> t.resolve("a".repeat(251));
                case "D14" -> t.resolve(".json");
                default -> Files.createDirectory(t.resolve("sub")).resolve("..").resolve("informe.json");
            };
            Map<String, String> antes = contenido(t);
            Executable guardar = () -> almacen.guardar(I1, ruta);
            if (esperado.startsWith("OK(")) {
                String nombre = esperado.substring(3, esperado.length() - 1);
                nombre = nombre.matches("\\d+") ? "a".repeat(Integer.parseInt(nombre)) + ".json" : nombre;
                comprobarOk(id, almacen.guardar(I1, ruta), t, nombre, I1);
                if ("D15".equals(destino)) {
                    assertFalse(Files.exists(t.resolve("sub").resolve("informe.json")), id + ": no en T/sub");
                }
            } else {
                ErrorGuardadoLocalException e = assertThrows(ErrorGuardadoLocalException.class, guardar, id);
                comprobarMensaje(id, e.getMessage(), esperado, ruta);
                assertEquals(antes, contenido(t), id + ": la carpeta queda como estaba");
                if ("D8".equals(destino)) {
                    assertFalse(Files.exists(t.resolve("no-existe")), id + ": no se crea la carpeta");
                }
            }
            sinTemporales(id, t);
        }
    }

    @Nested
    @DisplayName("AG · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("AG-PW (los que no repiten each use)")
        @CsvFileSource(resources = "/cdu39/ag-pairwise.csv", delimiter = '|')
        void pairwise(String id, String entradas, String esperado) throws IOException {
            comprobar(id, entradas, esperado);
        }
    }

    // ---------------------------------------------------------------- oráculo

    private void comprobar(String id, String entradas, String esperado) throws IOException {
        String[] c = entradas.trim().split("\\s+");
        DatosCreacionInforme datos = DATOS[Integer.parseInt(c[0].substring(1)) - 1];
        String[] nombre = NOMBRES[Integer.parseInt(c[1].substring(1)) - 1];
        String estado = c[2];

        Path trabajo = "E3".equals(estado) ? Files.createDirectory(t.resolve("bloqueada")) : t;
        Path finalEsperado = trabajo.resolve(nombre[1]);
        if (!"E1".equals(estado)) {
            Files.writeString(finalEsperado, ANTERIOR);
        }
        if ("E3".equals(estado)) {
            bloquear(trabajo, finalEsperado);
        }
        Map<String, String> antes = contenido(trabajo);
        Path destino = trabajo.resolve(nombre[0]);

        switch (esperado) {
            case "NPE" -> {
                assertThrows(NullPointerException.class, () -> almacen.guardar(datos, destino), id);
                assertEquals(antes, contenido(trabajo), id + ": no se crea nada");
            }
            case "ERROR(permiso)" -> {
                ErrorGuardadoLocalException e = assertThrows(ErrorGuardadoLocalException.class,
                        () -> almacen.guardar(datos, destino), id);
                comprobarMensaje(id, e.getMessage(), esperado, finalEsperado);
                assertEquals(ANTERIOR, Files.readString(finalEsperado), id + ": el contenido anterior sigue (PX-3)");
                assertEquals(antes, contenido(trabajo), id + ": la carpeta queda como estaba");
            }
            default -> {
                String esperadoNombre = esperado.substring(3, esperado.length() - 1);
                assertEquals(nombre[1], esperadoNombre, id + ": tabla y CSV de acuerdo");
                comprobarOk(id, almacen.guardar(datos, destino), trabajo, nombre[1], datos);
            }
        }
        sinTemporales(id, trabajo);
    }

    private void comprobarOk(String id, Path devuelta, Path trabajo, String nombre, DatosCreacionInforme datos)
            throws IOException {
        Path fichero = trabajo.resolve(nombre).toAbsolutePath().normalize();
        assertEquals(fichero, devuelta, id + ": ruta devuelta");
        assertTrue(Files.isRegularFile(fichero), id + ": el fichero existe");
        byte[] bytes = Files.readAllBytes(fichero);
        assertEquals(datos, lector.readValue(bytes, DatosCreacionInforme.class), id + ": JSON leído");
        String texto = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(texto.matches("(?s).*\"fecha\"\\s*:\\s*\"" + datos.fecha() + "\".*"), id + ": fecha (PX-1): " + texto);
        assertTrue(texto.contains(datos.especialidad()), id + ": UTF-8 (PX-2)");
    }

    private static void comprobarMensaje(String id, String mensaje, String esperado, Path ruta) {
        if ("ERROR(sin destino)".equals(esperado)) {
            assertEquals("No se ha indicado dónde guardar el informe.", mensaje, id);
            return;
        }
        assertTrue(mensaje.startsWith(PREFIJO), id + ": " + mensaje);
        if (ruta.getFileName() != null) {
            String sinExtension = ruta.toAbsolutePath().normalize().toString().replaceAll("(?i)\\.json$", "");
            assertTrue(mensaje.contains(sinExtension), id + ": con la ruta: " + mensaje);
        }
        String fin = switch (esperado) {
            case "ERROR(carpeta)" -> ": la ruta elegida es una carpeta.";
            case "ERROR(no existe)" -> ": la carpeta no existe.";
            case "ERROR(permiso)" -> ": no hay permiso para escribir en esa ruta.";
            default -> null;
        };
        if (fin != null) {
            assertTrue(mensaje.endsWith(fin), id + ": " + mensaje);
        } else {
            assertTrue(mensaje.length() > PREFIJO.length() + 3, id + ": con el motivo del sistema: " + mensaje);
        }
    }

    private static void sinTemporales(String id, Path carpeta) throws IOException {
        try (Stream<Path> ficheros = Files.list(carpeta)) {
            List<String> temporales = ficheros.map(p -> p.getFileName().toString())
                    .filter(n -> n.startsWith(".informe-") && n.endsWith(".tmp")).toList();
            assertEquals(List.of(), temporales, id + ": no quedan temporales (PX-3)");
        }
    }

    /** Nombre y contenido de los ficheros de la carpeta (las carpetas, con contenido vacío). */
    private static Map<String, String> contenido(Path carpeta) throws IOException {
        Map<String, String> mapa = new TreeMap<>();
        try (Stream<Path> ficheros = Files.list(carpeta)) {
            for (Path p : ficheros.toList()) {
                mapa.put(p.getFileName().toString(), Files.isRegularFile(p) ? Files.readString(p) : "");
            }
        }
        return mapa;
    }

    /**
     * E3: en Windows, el fichero final de solo lectura; en POSIX, la carpeta sin permiso de escritura.
     * Si aun así se puede escribir (por ejemplo, como root), el caso se omite.
     */
    private void bloquear(Path carpeta, Path fichero) throws IOException {
        DosFileAttributeView dos = Files.getFileAttributeView(fichero, DosFileAttributeView.class);
        PosixFileAttributeView posix = Files.getFileAttributeView(carpeta, PosixFileAttributeView.class);
        if (posix != null) {
            Set<PosixFilePermission> antes = Files.getPosixFilePermissions(carpeta);
            Files.setPosixFilePermissions(carpeta, PosixFilePermissions.fromString("r-xr-xr-x"));
            restaurar.add(() -> {
                try {
                    Files.setPosixFilePermissions(carpeta, antes);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            Assumptions.assumeFalse(Files.isWritable(carpeta), "E3: el usuario puede escribir igualmente (root)");
        } else {
            Assumptions.assumeTrue(dos != null, "E3: sistema de ficheros sin atributos DOS ni POSIX");
            dos.setReadOnly(true);
            restaurar.add(() -> {
                try {
                    dos.setReadOnly(false);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            Assumptions.assumeFalse(Files.isWritable(fichero), "E3: el fichero sigue siendo escribible");
        }
    }
}
