package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidades SC y SK. Diseño: docs/testing/CdU2-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ServicioConfirmacionCitasImplTest}.
 * Los casos de decisiones y MC/DC repiten entradas de each use (apartados 8 y 9): se indican en el id.
 */
@DisplayName("CdU2 · ServicioConfirmacionCitasImpl")
class ServicioConfirmacionCitasImplCdU2Test {

    private static final String ID_CITA = "CITA-SOL-001";
    private static final LocalDateTime FUTURA = LocalDateTime.of(2099, 1, 1, 9, 30);
    private static final LocalDateTime PASADA = LocalDateTime.of(2000, 1, 1, 9, 30);

    @Nested
    @DisplayName("SC y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-EU-02 y SC-EU-03: confirmaciones válidas")
        @CsvSource(delimiter = '|', value = {
                "SC-EU-02 | I1 D2 E1 H1 R1 | OK",
                "SC-EU-03 | I1 D3 E1 H1 R1 | OK"})
        void confirmacionesValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-EU-06 a SC-EU-16: un solo dato inválido o un fallo del repositorio")
        @CsvSource(delimiter = '|', value = {
                "SC-EU-06 | I4 D1 E1 H1 R1 | DI(cita)",
                "SC-EU-07 = SC-MC-02 | I5 D1 E1 H1 R1 | DI(cita)",
                "SC-EU-08 = SC-MC-01 | I6 D1 E1 H1 R1 | DI(cita)",
                "SC-EU-10 | I1 D5 E1 H1 R1 | DI(DNI del paciente)",
                "SC-EU-11 | I1 D6 E1 H1 R1 | DI(DNI del paciente)",
                "SC-EU-12 | I1 D7 E1 H1 R1 | DI(DNI del paciente)",
                "SC-EU-15 | I1 D1 E1 H1 R2 | ISE",
                "SC-EU-16 | I1 D1 E1 H1 R3 | ISE"})
        void unDatoInvalidoEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SC-EU-05 · Posible fallo PF-9: código de la cita con espacios")
        void posibleFalloPf9EachUse() {
            comprobar("SC-EU-05", "I3 D1 E1 H1 R1", "OK");
        }

        @Test
        @DisplayName("SC-EU-14 · Posible fallo PF-3: la cita ya ha pasado")
        void posibleFalloPf3EachUse() {
            comprobar("SC-EU-14", "I1 D1 E1 H2 R1", "NC");
        }

        @Test
        @DisplayName("SC-EU-17 · Posible fallo PF-10: la cita guardada no tiene DNI")
        void posibleFalloPf10EachUse() {
            comprobar("SC-EU-17", "I1 D1 E1 H1 R4", "NE");
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio es obligatorio")
        void repositorioNuloEachUse() {
            assertThrows(NullPointerException.class, () -> new ServicioConfirmacionCitasImpl(null));
        }

        @Test
        @DisplayName("SK-EU-03: el reloj es obligatorio (constructor añadido al corregir PF-3)")
        void relojNuloEachUse() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioConfirmacionCitasImpl(new CitaRepositorioEnMemoria(), null));
        }
    }

    @Nested
    @DisplayName("SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-PW-01 a SC-PW-42")
        @CsvFileSource(resources = "/cdu2/sc-pairwise.csv", delimiter = '|')
        void casosPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PF-9: código de la cita con espacios")
        @CsvSource(delimiter = '|', value = {
                "SC-PW-03 (PF-9 y PF-3) | I3 D1 E1 H2 R3 | NC",
                "SC-PW-09 (PF-9) | I3 D2 E2 H1 R1 | NC"})
        void posibleFalloPf9Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SC-PW-19 · Posible fallo PF-10: la cita guardada no tiene DNI")
        void posibleFalloPf10Pairwise() {
            comprobar("SC-PW-19", "I1 D4 E1 H1 R4", "NE");
        }
    }

    /**
     * Comprueba el resultado y la postcondición: PC1 si es OK (la cita queda CONFIRMADA);
     * PC2 en el resto (la cita queda como estaba).
     */
    private static void comprobar(String id, String entradas, String esperado) {
        Caso caso = new Caso(entradas);
        ServicioConfirmacionCitasImpl servicio = new ServicioConfirmacionCitasImpl(caso.repositorio);

        if (esperado.equals("OK")) {
            Cita confirmada = servicio.confirmarCita(caso.idCita, caso.dni);

            Cita esperada = conEstado(caso.original, EstadoCita.CONFIRMADA);
            assertEquals(esperada, confirmada, id);
            assertEquals(esperada, caso.repositorio.guardada(), id + " (PC1)");
            return;
        }

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> servicio.confirmarCita(caso.idCita, caso.dni), id);
        Class<?> clase = switch (esperado) {
            case "NE" -> CitaNoEncontradaException.class;
            case "NC" -> CitaNoConfirmableException.class;
            case "ISE" -> IllegalStateException.class;
            default -> esperado.startsWith("DI(") ? DatosConfirmacionInvalidosException.class : null;
        };
        if (clase == null) {
            fail(id + ": resultado esperado desconocido " + esperado);
        }
        assertEquals(clase, error.getClass(), id);
        if (esperado.startsWith("DI(")) {
            boolean nombraAlguno = false;
            for (String campo : esperado.substring(3, esperado.length() - 1).split(", ")) {
                nombraAlguno |= error.getMessage().equals("El campo " + campo + " es obligatorio.");
            }
            assertEquals(true, nombraAlguno, id + ": el mensaje es «" + error.getMessage() + "»");
        }
        assertEquals(caso.original, caso.repositorio.guardada(), id + " (PC2)");
    }

    private static Cita conEstado(Cita cita, EstadoCita estado) {
        return new Cita(cita.id(), cita.idSolicitud(), cita.dniPaciente(), cita.tipoPrueba(),
                cita.fechaHora(), cita.sala(), estado);
    }

    /** Traduce los códigos del apartado 4.1 del diseño a parámetros y repositorio. */
    private static final class Caso {

        private static final Map<String, String> TEXTOS = new HashMap<>();

        static {
            String[][] textos = {
                    {"I1", ID_CITA}, {"I2", "CITA-SOL-999"}, {"I3", " CITA-SOL-001 "},
                    {"I4", ""}, {"I5", " "}, {"I6", null},
                    {"D1", "12345678Z"}, {"D2", "12345678z"}, {"D3", " 12345678Z "},
                    {"D4", "00000000T"}, {"D5", ""}, {"D6", " "}, {"D7", null}};
            for (String[] texto : textos) {
                TEXTOS.put(texto[0], texto[1]);
            }
        }

        final String idCita;
        final String dni;
        final Cita original;
        final RepositorioFalso repositorio = new RepositorioFalso();

        Caso(String entradas) {
            Map<Character, String> codigos = new HashMap<>();
            for (String codigo : entradas.trim().split("\\s+")) {
                codigos.put(codigo.charAt(0), codigo);
            }
            idCita = texto(codigos.get('I'));
            dni = texto(codigos.get('D'));
            String repositorioCodigo = codigos.get('R');
            original = new Cita(ID_CITA, "SOL-001",
                    repositorioCodigo.equals("R4") ? null : "12345678Z", "Radiografía",
                    codigos.get('H').equals("H1") ? FUTURA : PASADA, "SALA-RX-1",
                    codigos.get('E').equals("E1") ? EstadoCita.ASIGNADA : EstadoCita.CONFIRMADA);
            repositorio.guardar(original);
            repositorio.fallaAlBuscar = repositorioCodigo.equals("R2");
            repositorio.fallaAlActualizar = repositorioCodigo.equals("R3");
        }

        private static String texto(String codigo) {
            if (!TEXTOS.containsKey(codigo)) {
                throw new IllegalArgumentException("Código desconocido: " + codigo);
            }
            return TEXTOS.get(codigo);
        }
    }

    /** Repositorio en memoria que puede fallar al buscar (R2) o al actualizar (R3). */
    private static final class RepositorioFalso extends CitaRepositorioEnMemoria {

        boolean fallaAlBuscar;
        boolean fallaAlActualizar;

        @Override
        public Optional<Cita> buscarPorId(String id) {
            if (fallaAlBuscar) {
                throw new IllegalStateException("No se pudo buscar la cita.");
            }
            return super.buscarPorId(id);
        }

        @Override
        public void actualizar(Cita cita) {
            if (fallaAlActualizar) {
                throw new IllegalStateException("No se pudo actualizar la cita.");
            }
            super.actualizar(cita);
        }

        /** La cita guardada, sin pasar por los fallos simulados. */
        Cita guardada() {
            return super.buscarPorId(ID_CITA).orElseThrow();
        }
    }
}
