package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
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
 * CdU23, unidades SM ({@code modificar}), SC ({@code consultar}) y SK (constructores).
 * Diseño: docs/testing/CdU23-diseno-pruebas.md. Reloj fijo: 05/12/2026.
 * Los casos de decisiones y MC/DC repiten entradas de each use (apartados 8 y 9): se indican en el id.
 */
@DisplayName("CdU23 · ServicioModificacionPacientesImpl")
class ServicioModificacionPacientesImplCdU23Test {

    private static final String DNI = "12345678Z";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 5);
    private static final Clock RELOJ = Clock.fixed(HOY.atStartOfDay(ZONA).toInstant(), ZONA);
    private static final Paciente ORIGINAL =
            new Paciente(DNI, "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");

    @Nested
    @DisplayName("SM, SC y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-EU-01 a SM-EU-05: modificaciones válidas")
        @CsvSource(delimiter = '|', value = {
                "SM-EU-01 = SM-MC-03 | D1 N1 A1 F1 T1 R1 | OK",
                "SM-EU-02 | D2 N2 A1 F2 T2 R1 | OK",
                "SM-EU-03 | D3 N3 A1 F5 T3 R1 | OK",
                "SM-EU-04 | D1 N1 A1 F1 T4 R1 | OK",
                "SM-EU-05 | D2 N2 A1 F2 T8 R1 | OK"})
        void modificacionesValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-EU-06 a SM-EU-23: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SM-EU-06 | D4 N1 A1 F1 T1 R1 | NE",
                "SM-EU-07 | D5 N1 A1 F1 T1 R1 | DI(dni)",
                "SM-EU-08 | D6 N1 A1 F1 T1 R1 | DI(dni)",
                "SM-EU-09 | D7 N1 A1 F1 T1 R1 | DI(dni)",
                "SM-EU-10 | D1 N4 A1 F1 T1 R1 | DI(nombre)",
                "SM-EU-11 = SM-MC-02 | D1 N5 A1 F1 T1 R1 | DI(nombre)",
                "SM-EU-12 = SM-MC-01 | D1 N6 A1 F1 T1 R1 | DI(nombre)",
                "SM-EU-13 | D1 N1 A2 F1 T1 R1 | DI(apellidos)",
                "SM-EU-14 | D1 N1 A3 F1 T1 R1 | DI(apellidos)",
                "SM-EU-15 | D1 N1 A4 F1 T1 R1 | DI(apellidos)",
                "SM-EU-16 | D1 N1 A1 F3 T1 R1 | DI(fechaNacimiento)",
                "SM-EU-17 | D1 N1 A1 F4 T1 R1 | DI(fechaNacimiento)",
                "SM-EU-18 | D1 N1 A1 F1 T5 R1 | DI(telefono)",
                "SM-EU-19 | D1 N1 A1 F1 T6 R1 | DI(telefono)",
                "SM-EU-20 | D1 N1 A1 F1 T7 R1 | DI(telefono)",
                "SM-EU-21 | D1 N1 A1 F1 T1 R2 | ISE",
                "SM-EU-22 | D1 N1 A1 F1 T1 R3 | ISE",
                "SM-EU-23 | D1 N1 A1 F1 T1 R4 | NE"})
        void unValorInvalidoEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SM-EU-24: datos null")
        void datosNulosEachUse() {
            Caso caso = new Caso("D1 N1 A1 F1 T1 R1");

            DatosInvalidosException error = assertThrows(DatosInvalidosException.class,
                    () -> caso.servicio.modificar(DNI, null));
            assertEquals("Los datos del paciente son obligatorios.", error.getMessage());
            assertEquals(Optional.of(ORIGINAL), caso.repositorio.guardado(), "PC2");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC: consultar con cada DNI y con el repositorio normal o caído")
        @CsvSource(delimiter = '|', value = {
                "SC-PW-01 | D1 R1 | OK", "SC-PW-02 | D2 R1 | OK", "SC-PW-03 | D3 R1 | OK",
                "SC-PW-04 | D4 R1 | NE", "SC-PW-05 | D5 R1 | DI(dni)", "SC-PW-06 | D6 R1 | DI(dni)",
                "SC-PW-07 | D7 R1 | DI(dni)", "SC-PW-08 | D1 R2 | ISE", "SC-PW-09 | D2 R2 | ISE",
                "SC-PW-10 | D3 R2 | ISE", "SC-PW-11 | D4 R2 | ISE", "SC-PW-12 | D5 R2 | DI(dni)",
                "SC-PW-13 | D6 R2 | DI(dni)", "SC-PW-14 | D7 R2 | DI(dni)"})
        void consultarEachUse(String id, String entradas, String esperado) {
            Caso caso = new Caso(entradas + " N1 A1 F1 T1");

            if (esperado.equals("OK")) {
                assertEquals(ORIGINAL, caso.servicio.consultar(caso.dni), id);
                return;
            }
            RuntimeException error = assertThrows(RuntimeException.class,
                    () -> caso.servicio.consultar(caso.dni), id);
            comprobarError(id, esperado, error);
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio es obligatorio")
        void repositorioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ServicioModificacionPacientesImpl(null, RELOJ));
        }

        @Test
        @DisplayName("SK-EU-03: el reloj es obligatorio")
        void relojNuloEachUse() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioModificacionPacientesImpl(new PacienteRepositorioEnMemoria(), null));
        }
    }

    @Nested
    @DisplayName("SM · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-PW-01 a SM-PW-56")
        @CsvFileSource(resources = "/cdu23/sm-pairwise.csv", delimiter = '|')
        void casosPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("SM · Valores límite de la fecha")
    class ValoresLimite {

        @Test
        @DisplayName("SM-VL-01: nacido hoy (= SM-EU-02): válido")
        void nacidoHoy() {
            comprobar("SM-VL-01", "D1 N1 A1 F2 T1 R1", "OK");
        }

        @Test
        @DisplayName("SM-VL-02: nacido mañana (= SM-EU-16): no válido")
        void nacidoManana() {
            comprobar("SM-VL-02", "D1 N1 A1 F3 T1 R1", "DI(fechaNacimiento)");
        }
    }

    /** Comprueba el resultado y la postcondición: PC1 si es OK; PC2 (no cambia nada) en el resto. */
    private static void comprobar(String id, String entradas, String esperado) {
        Caso caso = new Caso(entradas);

        if (esperado.equals("OK")) {
            Paciente modificado = caso.servicio.modificar(caso.dni, caso.datos);

            Paciente esperadoPaciente = new Paciente(DNI, caso.datos.nombre().trim(),
                    caso.datos.apellidos().trim(), caso.datos.fechaNacimiento(), caso.telefonoEsperado);
            assertEquals(esperadoPaciente, modificado, id);
            assertEquals(Optional.of(esperadoPaciente), caso.repositorio.guardado(), id + " (PC1)");
            return;
        }

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> caso.servicio.modificar(caso.dni, caso.datos), id);
        comprobarError(id, esperado, error);
        assertEquals(Optional.of(ORIGINAL), caso.repositorio.guardado(), id + " (PC2)");
    }

    private static void comprobarError(String id, String esperado, RuntimeException error) {
        if (esperado.startsWith("DI(")) {
            assertEquals(DatosInvalidosException.class, error.getClass(), id);
            List<String> campos = Arrays.asList(esperado.substring(3, esperado.length() - 1).split(", "));
            assertTrue(campos.stream().anyMatch(campo -> error.getMessage().startsWith("El campo " + campo + " ")),
                    id + ": el mensaje «" + error.getMessage() + "» no nombra " + campos);
        } else if (esperado.equals("NE")) {
            assertEquals(PacienteNoEncontradoException.class, error.getClass(), id);
        } else if (esperado.equals("ISE")) {
            assertEquals(IllegalStateException.class, error.getClass(), id);
        } else {
            fail(id + ": resultado esperado desconocido " + esperado);
        }
    }

    /** Traduce los códigos del apartado 4.1 del diseño a parámetros y repositorio. */
    private static final class Caso {

        private static final Map<String, String> TEXTOS = new HashMap<>();

        static {
            String[][] textos = {
                    {"D1", DNI}, {"D2", "12345678z"}, {"D3", " 12345678Z "}, {"D4", "00000000T"},
                    {"D5", ""}, {"D6", " "}, {"D7", null},
                    {"N1", "Lucía"}, {"N2", "L"}, {"N3", " Lucía "}, {"N4", ""}, {"N5", " "}, {"N6", null},
                    {"A1", "García López"}, {"A2", ""}, {"A3", " "}, {"A4", null},
                    {"T1", "600111222"}, {"T2", null}, {"T3", ""}, {"T4", " "}, {"T5", "60011122"},
                    {"T6", "6001112223"}, {"T7", "60011122a"}, {"T8", " 600111222 "}};
            for (String[] texto : textos) {
                TEXTOS.put(texto[0], texto[1]);
            }
        }

        final String dni;
        final DatosModificacionPaciente datos;
        final String telefonoEsperado;
        final RepositorioFalso repositorio = new RepositorioFalso();
        final ServicioModificacionPacientesImpl servicio = new ServicioModificacionPacientesImpl(repositorio, RELOJ);

        Caso(String entradas) {
            Map<Character, String> codigos = new HashMap<>();
            for (String codigo : entradas.trim().split("\\s+")) {
                codigos.put(codigo.charAt(0), codigo);
            }
            dni = texto(codigos.get('D'));
            String telefono = texto(codigos.get('T'));
            datos = new DatosModificacionPaciente(texto(codigos.get('N')), texto(codigos.get('A')),
                    fecha(codigos.get('F')), telefono);
            telefonoEsperado = telefono == null || telefono.isBlank() ? null : telefono.trim();
            repositorio.guardar(ORIGINAL);
            String r = codigos.get('R');
            repositorio.fallaAlBuscar = r.equals("R2");
            repositorio.fallaAlActualizar = r.equals("R3");
            repositorio.borradoAlActualizar = r.equals("R4");
        }

        private static String texto(String codigo) {
            if (!TEXTOS.containsKey(codigo)) {
                throw new IllegalArgumentException("Código desconocido: " + codigo);
            }
            return TEXTOS.get(codigo);
        }

        private static LocalDate fecha(String codigo) {
            return switch (codigo) {
                case "F1" -> LocalDate.of(1990, 5, 10);
                case "F2" -> HOY;
                case "F3" -> HOY.plusDays(1);
                case "F4" -> null;
                case "F5" -> LocalDate.of(1900, 1, 1);
                default -> throw new IllegalArgumentException(codigo);
            };
        }
    }

    /**
     * Repositorio en memoria que puede fallar al buscar (R2), al actualizar (R3) o descubrir al
     * actualizar que el paciente ya no existe (R4: otro usuario lo ha borrado entre medias).
     */
    private static final class RepositorioFalso extends PacienteRepositorioEnMemoria {

        boolean fallaAlBuscar;
        boolean fallaAlActualizar;
        boolean borradoAlActualizar;

        @Override
        public Optional<Paciente> buscarPorDni(String dni) {
            if (fallaAlBuscar) {
                throw new IllegalStateException("No se pudo buscar el paciente.");
            }
            return super.buscarPorDni(dni);
        }

        @Override
        public void actualizar(Paciente paciente) {
            if (fallaAlActualizar) {
                throw new IllegalStateException("No se pudo modificar el paciente.");
            }
            if (borradoAlActualizar) {
                throw new PacienteNoEncontradoException("No existe ningún paciente con el DNI " + paciente.dni() + ".");
            }
            super.actualizar(paciente);
        }

        /** El paciente guardado, sin pasar por los fallos simulados. */
        Optional<Paciente> guardado() {
            return super.buscarPorDni(DNI);
        }
    }
}
