package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU19, unidades SL ({@code listarImagenesPaciente}) y SI ({@code consultarImagen}) de
 * {@link ServicioImagenesImpl}. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ServicioImagenesConsultaTest}.
 */
@DisplayName("CdU19 · ServicioImagenesImpl")
class ServicioImagenesImplCdU19Test {

    private static final Map<String, String> VALORES = new HashMap<>();

    static {
        VALORES.put("M1", "MED-001");
        VALORES.put("M2", "MED-002");
        VALORES.put("M3", "MED-003");
        VALORES.put("M4", null);
        VALORES.put("M5", "");
        VALORES.put("M6", " ");
        VALORES.put("M7", " MED-001 ");
        VALORES.put("M8", "med-001");
        VALORES.put("P1", "12345678Z");
        VALORES.put("P2", "01234567L");
        VALORES.put("P3", "87654321X");
        VALORES.put("P4", null);
        VALORES.put("P5", "");
        VALORES.put("P6", " ");
        VALORES.put("P7", " 12345678Z ");
        VALORES.put("P8", "12345678z");
        VALORES.put("P9", "ABC");
        VALORES.put("G1", "IMG-002");
        VALORES.put("G2", "IMG-003");
        VALORES.put("G3", "IMG-999");
        VALORES.put("G4", null);
        VALORES.put("G5", "");
        VALORES.put("G6", " ");
        VALORES.put("G7", " IMG-002 ");
        VALORES.put("G8", "img-002");
    }

    // ------------------------------------------------------------------ SL · each use

    @Nested
    @DisplayName("SL · Each use")
    class ListarEachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SL-EU-01 a SL-EU-08: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "SL-EU-01 = SL-DC-01 = SL-MC-03 | M1 P1 O1 R1 | LISTA(IMG-002 IMG-001)",
                "SL-EU-02 | M2 P2 O2 R1 | LISTA()",
                "SL-EU-03 | M3 P3 O3 R1 | LISTA()",
                "SL-EU-04 (PF-1) | M7 P7 O1 R1 | LISTA(IMG-002 IMG-001)",
                "SL-EU-05 | M1 P8 O2 R1 | LISTA(IMG-002 IMG-001)",
                "SL-EU-06 | M1 P1 O3 R1 | LISTA(IMG-002 IMG-005 IMG-001)",
                "SL-EU-07 = SL-DC-04 | M2 P1 O1 R1 | LISTA(IMG-003)",
                "SL-EU-08 | M1 P2 O1 R1 | LISTA(IMG-004)"})
        void valoresValidos(String id, String entradas, String esperado) {
            comprobarListado(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SL-EU-10 a SL-EU-17: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SL-EU-10 = SL-DC-02 = SL-MC-01 | M4 P1 O1 R1 | DI(médico)",
                "SL-EU-11 | M5 P1 O1 R1 | DI(médico)",
                "SL-EU-12 = SL-MC-02 | M6 P1 O1 R1 | DI(médico)",
                "SL-EU-13 = SL-DC-03 = SL-MC-04 | M1 P4 O1 R1 | DI(paciente)",
                "SL-EU-14 | M1 P5 O1 R1 | DI(paciente)",
                "SL-EU-15 = SL-MC-05 | M1 P6 O1 R1 | DI(paciente)",
                "SL-EU-17 | M1 P1 O1 R2 | ISE"})
        void unValorInvalido(String id, String entradas, String esperado) {
            comprobarListado(id, entradas, esperado);
        }

        @Disabled("PF-2: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SL-EU-09 · Posible fallo PF-2: médico en minúsculas")
        void posibleFalloPf2() {
            comprobarListado("SL-EU-09", "M8 P1 O1 R1", "LISTA(IMG-002 IMG-001)");
        }

        @Disabled("PF-3: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SL-EU-16 · Posible fallo PF-3: DNI con formato inválido")
        void posibleFalloPf3() {
            comprobarListado("SL-EU-16", "M1 P9 O1 R1", "DI(paciente)");
        }
    }

    // ------------------------------------------------------------------ SL · pairwise

    @Nested
    @DisplayName("SL · Pairwise")
    class ListarPairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SL-PW-01 a SL-PW-72 (sin los pendientes)")
        @CsvFileSource(resources = "/cdu19/sl-pairwise.csv", delimiter = '|')
        void pairwise(String id, String entradas, String esperado) {
            comprobarListado(id, entradas, esperado);
        }

        @Disabled("PF-2 y PF-3: pendientes de decisión del equipo, ver apartado 11")
        @ParameterizedTest(name = "{0}")
        @DisplayName("SL-PW pendientes de PF-2 y PF-3")
        @CsvFileSource(resources = "/cdu19/sl-pairwise-pendientes.csv", delimiter = '|')
        void pairwisePendientes(String id, String entradas, String esperado) {
            comprobarListado(id, entradas, esperado);
        }
    }

    // ------------------------------------------------------------------ SI · each use

    @Nested
    @DisplayName("SI · Each use")
    class ConsultarEachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-01 a SI-EU-07: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-01 = SI-DC-01 = SI-MC-03 | M1 G1 R1 | IMAGEN(IMG-002)",
                "SI-EU-02 | M2 G2 R1 | IMAGEN(IMG-003)",
                "SI-EU-03 (PF-1) | M7 G7 R1 | IMAGEN(IMG-002)",
                "SI-EU-04 | M3 G1 R1 | DENEGADO",
                "SI-EU-05 = SI-DC-05 | M1 G2 R1 | DENEGADO",
                "SI-EU-06 = SI-DC-04 | M1 G3 R1 | NOENC",
                "SI-EU-07 | M1 G8 R1 | NOENC"})
        void valoresValidos(String id, String entradas, String esperado) {
            comprobarConsulta(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-09 a SI-EU-15: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-09 = SI-DC-02 = SI-MC-01 | M4 G1 R1 | DI(médico)",
                "SI-EU-10 | M5 G1 R1 | DI(médico)",
                "SI-EU-11 = SI-MC-02 | M6 G1 R1 | DI(médico)",
                "SI-EU-12 = SI-DC-03 = SI-MC-04 | M1 G4 R1 | DI(imagen)",
                "SI-EU-13 | M1 G5 R1 | DI(imagen)",
                "SI-EU-14 = SI-MC-05 | M1 G6 R1 | DI(imagen)",
                "SI-EU-15 | M1 G1 R2 | ISE"})
        void unValorInvalido(String id, String entradas, String esperado) {
            comprobarConsulta(id, entradas, esperado);
        }

        @Disabled("PF-2: pendiente de decisión del equipo, ver apartado 11")
        @Test
        @DisplayName("SI-EU-08 · Posible fallo PF-2: médico en minúsculas")
        void posibleFalloPf2() {
            comprobarConsulta("SI-EU-08", "M8 G1 R1", "IMAGEN(IMG-002)");
        }
    }

    // ------------------------------------------------------------------ SI · pairwise

    @Nested
    @DisplayName("SI · Pairwise")
    class ConsultarPairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-PW-01 a SI-PW-64 (sin los pendientes)")
        @CsvFileSource(resources = "/cdu19/si-pairwise.csv", delimiter = '|')
        void pairwise(String id, String entradas, String esperado) {
            comprobarConsulta(id, entradas, esperado);
        }

        @Disabled("PF-2: pendiente de decisión del equipo, ver apartado 11")
        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-PW pendientes de PF-2")
        @CsvFileSource(resources = "/cdu19/si-pairwise-pendientes.csv", delimiter = '|')
        void pairwisePendientes(String id, String entradas, String esperado) {
            comprobarConsulta(id, entradas, esperado);
        }
    }

    // ------------------------------------------------------------------ constructores

    @Nested
    @DisplayName("SC · Each use: constructores")
    class Constructores {

        @Test
        @DisplayName("SC-EU-01 a SC-EU-03: repositorio, PACS o reloj null")
        void obligatorios() {
            ImagenRepositorio repositorio = new ImagenRepositorioEnMemoria();
            SistemaPacs pacs = new SistemaPacsSimulado();
            assertThrows(NullPointerException.class, () -> new ServicioImagenesImpl(null, pacs));
            assertThrows(NullPointerException.class, () -> new ServicioImagenesImpl(repositorio, null));
            assertThrows(NullPointerException.class,
                    () -> new ServicioImagenesImpl(repositorio, pacs, null));
        }
    }

    // ------------------------------------------------------------------ intérprete

    private void comprobarListado(String id, String entradas, String esperado) {
        String[] e = entradas.split(" ");
        Escenario escenario = new Escenario(e[2], e[3]);
        String medico = VALORES.get(e[0]);
        String paciente = VALORES.get(e[1]);

        if (esperado.startsWith("LISTA(")) {
            List<Imagen> imagenes = escenario.servicio.listarImagenesPaciente(medico, paciente);
            String ids = esperado.substring(6, esperado.length() - 1);
            List<String> esperados = ids.isBlank() ? List.of() : Arrays.asList(ids.split(" "));
            assertEquals(esperados, imagenes.stream().map(Imagen::id).toList(), id);
            for (Imagen imagen : imagenes) {
                assertTrue(imagen.dniPaciente().equalsIgnoreCase(paciente.trim()), id + ": paciente");
                assertEquals(escenario.guardada(imagen.id()), imagen, id + ": la imagen es la guardada");
            }
        } else {
            comprobarExcepcion(id, esperado, () -> escenario.servicio.listarImagenesPaciente(medico, paciente));
        }
        escenario.comprobarQueNoCambiaNada(id);
    }

    private void comprobarConsulta(String id, String entradas, String esperado) {
        String[] e = entradas.split(" ");
        Escenario escenario = new Escenario("O1", e[2]);
        String medico = VALORES.get(e[0]);
        String idImagen = VALORES.get(e[1]);

        if (esperado.startsWith("IMAGEN(")) {
            String esperada = esperado.substring(7, esperado.length() - 1);
            Imagen imagen = escenario.servicio.consultarImagen(medico, idImagen);
            Imagen guardada = escenario.guardada(esperada);
            assertEquals(esperada, imagen.id(), id);
            assertEquals(guardada.dniPaciente(), imagen.dniPaciente(), id);
            assertEquals(guardada.idMedico(), imagen.idMedico(), id);
            assertEquals(guardada.referenciaPacs(), imagen.referenciaPacs(), id);
            assertArrayEquals(guardada.contenido(), imagen.contenido(), id + ": contenido");
        } else {
            comprobarExcepcion(id, esperado, () -> escenario.servicio.consultarImagen(medico, idImagen));
        }
        escenario.comprobarQueNoCambiaNada(id);
    }

    private static void comprobarExcepcion(String id, String esperado, Runnable accion) {
        if (esperado.startsWith("DI(")) {
            String campo = esperado.substring(3, esperado.length() - 1);
            DatosImagenInvalidosException error =
                    assertThrows(DatosImagenInvalidosException.class, accion::run, id);
            assertTrue(error.getMessage().contains(campo), id + ": el mensaje nombra el campo " + campo);
        } else if (esperado.equals("NOENC")) {
            ImagenNoEncontradaException error = assertThrows(ImagenNoEncontradaException.class, accion::run, id);
            assertTrue(error.getMessage().startsWith("No existe la imagen"), id);
        } else if (esperado.equals("DENEGADO")) {
            assertThrows(AccesoDenegadoException.class, accion::run, id);
        } else if (esperado.equals("ISE")) {
            assertThrows(IllegalStateException.class, accion::run, id);
        } else {
            fail(id + ": resultado desconocido " + esperado);
        }
    }

    /**
     * Prepara el repositorio según O (orden y empates) y R (fallos). Imágenes:
     * IMG-001 12345678Z MED-001 10/09/2026; IMG-002 12345678Z MED-001 02/11/2026;
     * IMG-003 12345678Z MED-002 05/10/2026; IMG-004 01234567L MED-001 01/10/2026;
     * con O3, además IMG-005 12345678Z MED-001 02/11/2026 (misma fecha que IMG-002).
     */
    private static final class Escenario {
        final RepositorioEspia repositorio;
        final ServicioImagenesImpl servicio;
        private final List<Imagen> guardadas = new ArrayList<>();

        Escenario(String orden, String fallos) {
            List<Imagen> imagenes = new ArrayList<>(List.of(
                    imagen("IMG-001", "12345678Z", "MED-001", LocalDateTime.of(2026, 9, 10, 9, 0)),
                    imagen("IMG-002", "12345678Z", "MED-001", LocalDateTime.of(2026, 11, 2, 9, 0)),
                    imagen("IMG-003", "12345678Z", "MED-002", LocalDateTime.of(2026, 10, 5, 9, 0)),
                    imagen("IMG-004", "01234567L", "MED-001", LocalDateTime.of(2026, 10, 1, 9, 0))));
            switch (orden) {
                case "O1" -> { }
                case "O2" -> java.util.Collections.reverse(imagenes);
                case "O3" -> imagenes.add(
                        imagen("IMG-005", "12345678Z", "MED-001", LocalDateTime.of(2026, 11, 2, 9, 0)));
                default -> fail("Orden desconocido: " + orden);
            }
            repositorio = new RepositorioEspia(fallos.equals("R2"));
            for (Imagen imagen : imagenes) {
                repositorio.guardar(imagen);
                guardadas.add(imagen);
            }
            repositorio.escrituras = 0;
            servicio = new ServicioImagenesImpl(repositorio, imagen -> {
                throw new AssertionError("El CdU19 no debe archivar en el PACS");
            });
        }

        Imagen guardada(String id) {
            return guardadas.stream().filter(i -> i.id().equals(id)).findFirst()
                    .orElseThrow(() -> new AssertionError("No hay imagen " + id));
        }

        /** Consultar no escribe: el repositorio tiene las mismas imágenes, sin cambios. */
        void comprobarQueNoCambiaNada(String id) {
            assertEquals(0, repositorio.escrituras, id + ": no se escribe en el repositorio");
            assertEquals(guardadas.size(), repositorio.contar(), id + ": mismo número de imágenes");
            for (Imagen imagen : guardadas) {
                assertEquals(Optional.of(imagen), repositorio.sinFallos(imagen.id()), id + ": " + imagen.id() + " no cambia");
            }
        }

        private static Imagen imagen(String id, String dni, String medico, LocalDateTime fecha) {
            return new Imagen(id, "INF-" + id.substring(4), dni, medico, "Radiografía", "torax.png",
                    new byte[] {1, 2, 3}, fecha, "pacs://radiodiagnostico/" + dni + "/" + id);
        }
    }

    /** Repositorio en memoria que cuenta las escrituras y, con R2, falla al buscar. */
    private static final class RepositorioEspia extends ImagenRepositorioEnMemoria {
        private final boolean falla;
        int escrituras;

        RepositorioEspia(boolean falla) {
            this.falla = falla;
        }

        @Override
        public void guardar(Imagen imagen) {
            escrituras++;
            super.guardar(imagen);
        }

        @Override
        public Optional<Imagen> buscarPorId(String id) {
            if (falla) {
                throw new IllegalStateException("MySQL caído");
            }
            return super.buscarPorId(id);
        }

        @Override
        public List<Imagen> buscarPorPaciente(String dniPaciente) {
            if (falla) {
                throw new IllegalStateException("MySQL caído");
            }
            return super.buscarPorPaciente(dniPaciente);
        }

        Optional<Imagen> sinFallos(String id) {
            return super.buscarPorId(id);
        }
    }
}
