package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidades SI y SK. Diseño: docs/testing/CdU17-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ServicioImagenesImplTest}.
 * Los casos de decisiones y MC/DC repiten entradas de each use (apartados 8 y 9): se indican en el id.
 */
@DisplayName("CdU17 · ServicioImagenesImpl")
class ServicioImagenesImplCdU17Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 18, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    @Nested
    @DisplayName("SI y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-02 a SI-EU-05: altas válidas")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-02 | I2 P1 M1 T1 F2 C2 R2 A1 | OK(IMG-999)",
                "SI-EU-03 | I1 P1 M1 T1 F3 C5 R3 A1 | OK(IMG-1000)",
                "SI-EU-04 | I2 P1 M1 T1 F4 C1 R1 A1 | OK(IMG-001)",
                "SI-EU-05 | I1 P1 M1 T1 F5 C2 R2 A1 | OK(IMG-999)"})
        void altasValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-06 a SI-EU-28: un solo dato inválido")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-06 | I3 P1 M1 T1 F1 C1 R1 A1 | DI(informe)",
                "SI-EU-07 = SI-MC-02 | I4 P1 M1 T1 F1 C1 R1 A1 | DI(informe)",
                "SI-EU-08 = SI-MC-01 | I5 P1 M1 T1 F1 C1 R1 A1 | DI(informe)",
                "SI-EU-10 | I1 P3 M1 T1 F1 C1 R1 A1 | DI(paciente)",
                "SI-EU-11 | I1 P4 M1 T1 F1 C1 R1 A1 | DI(paciente)",
                "SI-EU-12 | I1 P5 M1 T1 F1 C1 R1 A1 | DI(paciente)",
                "SI-EU-13 | I1 P1 M2 T1 F1 C1 R1 A1 | DI(médico)",
                "SI-EU-14 | I1 P1 M3 T1 F1 C1 R1 A1 | DI(médico)",
                "SI-EU-15 | I1 P1 M4 T1 F1 C1 R1 A1 | DI(médico)",
                "SI-EU-16 | I1 P1 M1 T2 F1 C1 R1 A1 | DI(tipo de prueba)",
                "SI-EU-17 | I1 P1 M1 T3 F1 C1 R1 A1 | DI(tipo de prueba)",
                "SI-EU-18 | I1 P1 M1 T4 F1 C1 R1 A1 | DI(tipo de prueba)",
                "SI-EU-19 | I1 P1 M1 T1 F6 C1 R1 A1 | DI(formato)",
                "SI-EU-20 | I1 P1 M1 T1 F7 C1 R1 A1 | DI(formato)",
                "SI-EU-22 | I1 P1 M1 T1 F9 C1 R1 A1 | DI(formato)",
                "SI-EU-23 | I1 P1 M1 T1 F10 C1 R1 A1 | DI(formato)",
                "SI-EU-24 | I1 P1 M1 T1 F11 C1 R1 A1 | DI(fichero)",
                "SI-EU-25 | I1 P1 M1 T1 F12 C1 R1 A1 | DI(fichero)",
                "SI-EU-26 | I1 P1 M1 T1 F13 C1 R1 A1 | DI(fichero)",
                "SI-EU-27 = SI-MC-05 | I1 P1 M1 T1 F1 C3 R1 A1 | DI(contenido)",
                "SI-EU-28 = SI-MC-04 | I1 P1 M1 T1 F1 C4 R1 A1 | DI(contenido)"})
        void unDatoInvalidoEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-29, SI-EU-30 y SI-EU-33: fallos del repositorio y del PACS")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-29 | I1 P1 M1 T1 F1 C1 R4 A1 | ISE",
                "SI-EU-30 | I1 P1 M1 T1 F1 C1 R5 A1 | ISE",
                "SI-EU-33 | I1 P1 M1 T1 F1 C1 R1 A4 | RTE"})
        void fallosExternosEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SI-EU-09 · Posible fallo PF-4: el paciente no es un DNI")
        void posibleFalloPf4EachUse() {
            comprobar("SI-EU-09", "I1 P2 M1 T1 F1 C1 R1 A1", "DI(paciente)");
        }

        @Test
        @DisplayName("SI-EU-21 · Posible fallo PF-3: fichero sin nombre, solo «.png»")
        void posibleFalloPf3EachUse() {
            comprobar("SI-EU-21", "I1 P1 M1 T1 F8 C1 R1 A1", "DI(formato)");
        }

        @Test
        @DisplayName("SI-EU-32 · Posible fallo PF-6: el PACS no devuelve referencia")
        void posibleFalloPf6EachUse() {
            comprobar("SI-EU-32", "I1 P1 M1 T1 F1 C1 R1 A3", "PACS");
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio es obligatorio")
        void repositorioNuloEachUse() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioImagenesImpl(null, imagen -> "pacs-test/" + imagen.id(), RELOJ));
        }

        @Test
        @DisplayName("SK-EU-03: el PACS es obligatorio")
        void pacsNuloEachUse() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioImagenesImpl(new ImagenRepositorioEnMemoria(), null, RELOJ));
        }

        @Test
        @DisplayName("SK-EU-04: el reloj es obligatorio")
        void relojNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ServicioImagenesImpl(
                    new ImagenRepositorioEnMemoria(), imagen -> "pacs-test/" + imagen.id(), null));
        }
    }

    @Nested
    @DisplayName("SI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-PW-01 a SI-PW-73")
        @CsvFileSource(resources = "/cdu17/si-pairwise.csv", delimiter = '|')
        void casosPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SI-PW-37 · Posibles fallos PF-3 y PF-4: DNI «1» y fichero «.png»")
        void posiblesFallosPf3YPf4Pairwise() {
            comprobar("SI-PW-37", "I2 P2 M1 T1 F8 C2 R2 A1", "DI(paciente, formato)");
        }

        @Test
        @DisplayName("SI-PW-69 · Posible fallo PF-6: el PACS no devuelve referencia")
        void posibleFalloPf6Pairwise() {
            comprobar("SI-PW-69", "I1 P1 M1 T1 F5 C1 R4 A3", "PACS");
        }
    }

    /**
     * Comprueba el resultado y la postcondición: PC1 si es OK (el repositorio tiene una imagen más,
     * la devuelta); PC2 en el resto (no se guarda nada).
     */
    private static void comprobar(String id, String entradas, String esperado) {
        Caso caso = new Caso(entradas);
        ServicioImagenesImpl servicio = new ServicioImagenesImpl(caso.repositorio, caso.pacs, RELOJ);

        if (esperado.startsWith("OK(")) {
            String idImagen = esperado.substring(3, esperado.length() - 1);
            Imagen imagen = servicio.crearImagen(caso.datos);

            assertEquals(idImagen, imagen.id(), id);
            assertEquals(caso.datos.idInforme(), imagen.idInforme(), id);
            assertEquals(caso.datos.dniPaciente(), imagen.dniPaciente(), id);
            assertEquals(caso.datos.idMedico(), imagen.idMedico(), id);
            assertEquals(caso.datos.tipoPrueba(), imagen.tipoPrueba(), id);
            assertEquals(caso.datos.nombreFichero(), imagen.nombreFichero(), id);
            assertSame(caso.datos.contenido(), imagen.contenido(), id);
            assertEquals(AHORA, imagen.fechaCreacion(), id);
            assertEquals("pacs-test/" + idImagen, imagen.referenciaPacs(), id);
            assertEquals(caso.repositorio.previas + 1, caso.repositorio.contar(), id + " (PC1)");
            assertEquals(Optional.of(imagen), caso.repositorio.buscarPorId(idImagen), id + " (PC1)");
            return;
        }

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.crearImagen(caso.datos), id);
        if (esperado.startsWith("DI(")) {
            assertEquals(DatosImagenInvalidosException.class, error.getClass(), id);
            List<String> campos = Arrays.asList(
                    esperado.substring(3, esperado.length() - 1).split(", "));
            assertTrue(campos.stream().anyMatch(campo -> nombraElCampo(error.getMessage(), campo)),
                    id + ": el mensaje «" + error.getMessage() + "» no nombra " + campos);
        } else if (esperado.equals("PACS")) {
            assertEquals(PacsNoDisponibleException.class, error.getClass(), id);
        } else if (esperado.equals("ISE")) {
            assertEquals(IllegalStateException.class, error.getClass(), id);
        } else if (esperado.equals("RTE")) {
            assertSame(Caso.FALLO_PACS, error, id);
        } else {
            fail(id + ": resultado esperado desconocido " + esperado);
        }
        assertTrue(caso.repositorio.guardadas.isEmpty(), id + " (PC2)");
    }

    private static boolean nombraElCampo(String mensaje, String campo) {
        return switch (campo) {
            case "contenido" -> mensaje.equals("El fichero de la imagen está vacío.");
            case "formato" -> mensaje.startsWith("Formato no permitido.");
            case "paciente" -> mensaje.equals("El campo paciente es obligatorio.")
                    || mensaje.equals("El DNI del paciente no es válido.");
            default -> mensaje.equals("El campo " + campo + " es obligatorio.");
        };
    }

    /** Traduce los códigos del apartado 4.1 del diseño a datos, repositorio y PACS. */
    private static final class Caso {

        static final IllegalArgumentException FALLO_PACS = new IllegalArgumentException("fallo no previsto");

        private static final Map<String, String> TEXTOS = new HashMap<>();
        private static final Map<String, byte[]> CONTENIDOS = new HashMap<>();

        static {
            String[][] textos = {
                    {"I1", "INF-001"}, {"I2", "I"}, {"I3", ""}, {"I4", " "}, {"I5", null},
                    {"P1", "12345678Z"}, {"P2", "1"}, {"P3", ""}, {"P4", " "}, {"P5", null},
                    {"M1", "MED-001"}, {"M2", ""}, {"M3", " "}, {"M4", null},
                    {"T1", "Radiografía"}, {"T2", ""}, {"T3", " "}, {"T4", null},
                    {"F1", "torax.dcm"}, {"F2", "torax.png"}, {"F3", "torax.jpg"},
                    {"F4", "torax.jpeg"}, {"F5", "TORAX.PNG"}, {"F6", "informe.pdf"},
                    {"F7", "torax"}, {"F8", ".png"}, {"F9", "torax.png.exe"},
                    {"F10", "torax.jpe"}, {"F11", ""}, {"F12", " "}, {"F13", null}};
            for (String[] texto : textos) {
                TEXTOS.put(texto[0], texto[1]);
            }
            CONTENIDOS.put("C1", new byte[] {1, 2, 3});
            CONTENIDOS.put("C2", new byte[] {7});
            CONTENIDOS.put("C3", new byte[0]);
            CONTENIDOS.put("C4", null);
            CONTENIDOS.put("C5", new byte[3 * 1024 * 1024]);
        }

        final DatosImagen datos;
        final RepositorioFalso repositorio = new RepositorioFalso();
        final SistemaPacs pacs;

        Caso(String entradas) {
            Map<Character, String> codigos = new HashMap<>();
            for (String codigo : entradas.trim().split("\\s+")) {
                codigos.put(codigo.charAt(0), codigo);
            }
            datos = new DatosImagen(texto(codigos, 'I'), texto(codigos, 'P'), texto(codigos, 'M'),
                    texto(codigos, 'T'), texto(codigos, 'F'), contenido(codigos.get('C')));
            switch (codigos.get('R')) {
                case "R1" -> repositorio.previas = 0;
                case "R2" -> repositorio.previas = 998;
                case "R3" -> repositorio.previas = 999;
                case "R4" -> repositorio.fallaAlGuardar = true;
                case "R5" -> repositorio.fallaAlContar = true;
                default -> throw new IllegalArgumentException(codigos.get('R'));
            }
            pacs = switch (codigos.get('A')) {
                case "A1" -> imagen -> "pacs-test/" + imagen.id();
                case "A2" -> imagen -> {
                    throw new PacsNoDisponibleException("El PACS no responde.");
                };
                case "A3" -> imagen -> null;
                case "A4" -> imagen -> {
                    throw FALLO_PACS;
                };
                default -> throw new IllegalArgumentException(codigos.get('A'));
            };
        }

        private static String texto(Map<Character, String> codigos, char variable) {
            String codigo = codigos.get(variable);
            if (!TEXTOS.containsKey(codigo)) {
                throw new IllegalArgumentException("Código desconocido: " + codigo);
            }
            return TEXTOS.get(codigo);
        }

        private static byte[] contenido(String codigo) {
            if (!CONTENIDOS.containsKey(codigo)) {
                throw new IllegalArgumentException("Código desconocido: " + codigo);
            }
            return CONTENIDOS.get(codigo);
        }
    }

    /** Repositorio en memoria que simula imágenes previas (R1 a R3) o fallos (R4 y R5). */
    private static final class RepositorioFalso implements ImagenRepositorio {

        final List<Imagen> guardadas = new ArrayList<>();
        int previas;
        boolean fallaAlGuardar;
        boolean fallaAlContar;

        @Override
        public void guardar(Imagen imagen) {
            if (fallaAlGuardar) {
                throw new IllegalStateException("No se pudo guardar la imagen.");
            }
            guardadas.add(imagen);
        }

        @Override
        public Optional<Imagen> buscarPorId(String id) {
            return guardadas.stream().filter(imagen -> imagen.id().equals(id)).findFirst();
        }

        @Override
        public List<Imagen> buscarPorInforme(String idInforme) {
            return guardadas.stream().filter(imagen -> imagen.idInforme().equals(idInforme)).toList();
        }

        @Override
        public List<Imagen> buscarPorPaciente(String dniPaciente) {
            return guardadas.stream().filter(imagen -> imagen.dniPaciente().equals(dniPaciente)).toList();
        }

        @Override
        public int contar() {
            if (fallaAlContar) {
                throw new IllegalStateException("No se pudieron contar las imágenes.");
            }
            return previas + guardadas.size();
        }
    }
}
