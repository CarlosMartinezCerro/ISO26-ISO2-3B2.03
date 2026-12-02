package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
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
 * CdU26, unidades SR, SB y SC. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ServicioReprogramacionCitasImplTest}.
 * Los casos de decisiones y de MC/DC repiten entradas de each use y de pairwise (apartados 8 y 9),
 * así que se indican en el nombre del caso que los implementa.
 */
@DisplayName("CdU26 · ServicioReprogramacionCitasImpl")
class ServicioReprogramacionCitasImplCdU26Test {

    @Nested
    @DisplayName("SR, SB y SC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-EU-02 a SR-EU-09: reprogramaciones válidas")
        @CsvSource(delimiter = '|', value = {
                "SR-EU-02 | I1 M1 F2 E2 N2 O4 | OK(3)",
                "SR-EU-03 | I1 M3 F3 E1 N1 O6 | OK(1)",
                "SR-EU-04 | I1 M8 F4 E2 N1 O7 | OK(1)",
                "SR-EU-05 | I1 M1 F6 E1 N2 O1 | OK(3)",
                "SR-EU-06 | I1 M1 F11 E1 N1 O1 | OK(1)",
                "SR-EU-07 | I1 M1 F12 E1 N1 O1 | OK(1)",
                "SR-EU-08 | I1 M1 F13 E1 N1 O1 | OK(1)",
                "SR-EU-09 = SR-MC-06 | I1 M1 F14 E1 N1 O1 | OK(1)"})
        void reprogramacionesValidasEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-EU-11 a SR-EU-30: un solo valor inválido")
        @CsvSource(delimiter = '|', value = {
                "SR-EU-11 | I1 M5 F1 E1 N1 O1 | DI(motivo)",
                "SR-EU-16 | I3 M1 F1 E1 N1 O1 | DI(cita)",
                "SR-EU-18 = SR-DC-04 | I5 M1 F1 E1 N1 O1 | CNE",
                "SR-EU-19 | I6 M1 F1 E1 N1 O1 | CNE",
                "SR-EU-26 | I1 M1 F8 E1 N1 O1 | DI(futura)",
                "SR-EU-30 | I1 M1 F16 E1 N1 O1 | FH"})
        void unValorInvalidoEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-EU-21, SR-EU-35 y SR-EU-36: fallos del repositorio")
        @CsvSource(delimiter = '|', value = {
                "SR-EU-21 | I1 M1 F1 E1 N1 O8 | ISE",
                "SR-EU-35 | I1 M1 F1 E1 N1 O10 | ISE",
                "SR-EU-36 | I1 M1 F1 E1 N1 O9 | ISE"})
        void fallosDelRepositorioEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SR-EU-13 · Posible fallo PX-2: motivo con solo un carácter de control")
        void posibleFalloPx2EachUse() {
            comprobar("SR-EU-13", "I1 M7 F1 E1 N1 O1", "DI(motivo)");
        }

        @Test
        @DisplayName("SR-EU-31 · Posible fallo PX-5: la fecha mayor representable")
        void posibleFalloPx5EachUse() {
            comprobar("SR-EU-31", "I1 M1 F18 E1 N1 O1", "FH");
        }

        @Disabled("PX-7: pendiente de decisión del equipo, ver apartado de suposiciones")
        @Test
        @DisplayName("SR-EU-14 · Posible fallo PX-7: motivo que no cabe en la columna")
        void posibleFalloPx7EachUse() {
            comprobar("SR-EU-14", "I1 M9 F1 E1 N1 O1", "DI(motivo)");
        }

        @Test
        @DisplayName("SC-EU-05: el constructor de un parámetro exige el repositorio")
        void repositorioNuloConElConstructorDeUnParametro() {
            assertThrows(NullPointerException.class, () -> new ServicioReprogramacionCitasImpl(null));
        }
    }

    @Nested
    @DisplayName("SR, SB y SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SR-PW-001 a SR-PW-186")
        @CsvFileSource(resources = "/cdu26/sr-pairwise.csv", delimiter = '|')
        void paresPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-2: motivo con solo un carácter de control")
        @CsvFileSource(resources = "/cdu26/sr-pairwise-px2.csv", delimiter = '|')
        void posibleFalloPx2Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-5: la fecha mayor representable")
        @CsvFileSource(resources = "/cdu26/sr-pairwise-px5.csv", delimiter = '|')
        void posibleFalloPx5Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Disabled("PX-7: pendiente de decisión del equipo, ver apartado de suposiciones")
        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-7: motivo que no cabe en la columna")
        @CsvFileSource(resources = "/cdu26/sr-pairwise-px7.csv", delimiter = '|')
        void posibleFalloPx7Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SB-PW-01 a SB-PW-30")
        @CsvSource(delimiter = '|', value = {
                "SB-PW-01 = SB-DC-02 = SB-MC-03 | T1 R1 | [CITA-SOL-001]",
                "SB-PW-02 | T1 R2 | []",
                "SB-PW-03 | T1 R3 | ISE",
                "SB-PW-05 | T2 R2 | []",
                "SB-PW-06 | T2 R3 | ISE",
                "SB-PW-07 = SB-DC-03 | T3 R1 | [CITA-SOL-001, CITA-SOL-002]",
                "SB-PW-08 | T3 R2 | []",
                "SB-PW-09 | T3 R3 | ISE",
                "SB-PW-10 = SB-DC-04 | T4 R1 | [CITA-SOL-001, CITA-SOL-002]",
                "SB-PW-11 | T4 R2 | []",
                "SB-PW-12 | T4 R3 | ISE",
                "SB-PW-14 | T5 R2 | []",
                "SB-PW-15 | T5 R3 | ISE",
                "SB-PW-17 | T6 R2 | [] sin consultar",
                "SB-PW-18 | T6 R3 | [] sin consultar",
                "SB-PW-19 | T7 R1 | [] sin consultar",
                "SB-PW-20 | T7 R2 | [] sin consultar",
                "SB-PW-21 | T7 R3 | [] sin consultar",
                "SB-PW-23 | T8 R2 | [] sin consultar",
                "SB-PW-24 | T8 R3 | [] sin consultar",
                "SB-PW-25 | T9 R1 | []",
                "SB-PW-26 | T9 R2 | []",
                "SB-PW-27 | T9 R3 | ISE",
                "SB-PW-28 | T10 R1 | []",
                "SB-PW-29 | T10 R2 | []",
                "SB-PW-30 | T10 R3 | ISE"})
        void busquedaPairwise(String id, String entradas, String esperado) {
            comprobarBusqueda(id, entradas, esperado);
        }

        @Test
        @DisplayName("SC-PW-02: el reloj es obligatorio")
        void relojNuloPairwise() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioReprogramacionCitasImpl(new CitaRepositorioEnMemoria(), null));
        }

        @Test
        @DisplayName("SC-PW-03: el repositorio es obligatorio")
        void repositorioNuloPairwise() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioReprogramacionCitasImpl(null, Clock.systemDefaultZone()));
        }

        @Test
        @DisplayName("SC-PW-04: ambos son obligatorios")
        void ambosNulosPairwise() {
            assertThrows(NullPointerException.class, () -> new ServicioReprogramacionCitasImpl(null, null));
        }
    }

    /** Fragmento que debe contener el mensaje de cada {@code DI(x)} (apartado de códigos). */
    private static final Map<String, String> MENSAJE_DI = Map.of(
            "motivo", "campo motivo", "cita", "campo cita", "nuevaFechaHora", "campo nuevaFechaHora",
            "futura", "futura", "distinta", "distinta");

    /** Comprueba el resultado y la postcondición (PC1 si es OK, PC2 en el resto). */
    private static void comprobar(String id, String entradas, String esperado) {
        CasoReprogramacion caso = new CasoReprogramacion(entradas);
        Optional<Cita> otraAntes = caso.repositorio.leer(CasoReprogramacion.ID_OTRA);
        ServicioReprogramacionCitas servicio =
                new ServicioReprogramacionCitasImpl(caso.repositorio, caso.reloj);
        Cita esperada = caso.guardada();

        if (esperado.startsWith("OK(")) {
            Cita reprogramada = servicio.reprogramar(caso.idCita, caso.nuevaFechaHora, caso.motivo);

            esperada = caso.citaEsperada(Integer.parseInt(esperado.substring(3, esperado.length() - 1)));
            assertEquals(esperada, reprogramada, id);
        } else if (esperado.startsWith("DI(")) {
            DatosReprogramacionInvalidosException excepcion = assertThrows(
                    DatosReprogramacionInvalidosException.class,
                    () -> servicio.reprogramar(caso.idCita, caso.nuevaFechaHora, caso.motivo), id);
            String fragmento = MENSAJE_DI.get(esperado.substring(3, esperado.length() - 1));
            assertTrue(excepcion.getMessage().contains(fragmento),
                    () -> id + ": el mensaje «" + excepcion.getMessage() + "» debe contener «" + fragmento + "»");
        } else {
            Class<? extends Exception> tipo = switch (esperado) {
                case "CNE" -> CitaNoEncontradaException.class;
                case "CNR" -> CitaNoReprogramableException.class;
                case "FH" -> FueraDeHorarioException.class;
                case "HO" -> HuecoOcupadoException.class;
                case "ISE" -> IllegalStateException.class;
                default -> fail(id + ": resultado esperado desconocido: " + esperado);
            };
            assertThrows(tipo, () -> servicio.reprogramar(caso.idCita, caso.nuevaFechaHora, caso.motivo), id);
        }
        assertEquals(Optional.of(esperada), caso.repositorio.leer(CasoReprogramacion.ID),
                id + ": postcondición de la cita");
        assertEquals(otraAntes, caso.repositorio.leer(CasoReprogramacion.ID_OTRA),
                id + ": postcondición del resto del repositorio");
    }

    /** SB: textos T1 a T10 y repositorios R1 a R3 del apartado 4.2. */
    private static void comprobarBusqueda(String id, String entradas, String esperado) {
        String[] codigos = entradas.trim().split(" ");
        String[] textos = {"CITA-SOL-001", " CITA-SOL-001 ", "FICTICIO-001", "ficticio-001",
                "FICTICIO-999", null, "", " ", "XYZ", "\u0001"};
        RepositorioBusqueda repositorio = new RepositorioBusqueda(codigos[1]);
        ServicioReprogramacionCitas servicio = new ServicioReprogramacionCitasImpl(repositorio);
        String texto = textos[Integer.parseInt(codigos[0].substring(1)) - 1];

        if (esperado.equals("ISE")) {
            assertThrows(IllegalStateException.class, () -> servicio.buscarCitas(texto), id);
            return;
        }
        List<String> ids = servicio.buscarCitas(texto).stream().map(Cita::id).toList();
        String lista = esperado.replace(" sin consultar", "");
        List<String> esperados = lista.equals("[]") ? List.of()
                : Arrays.asList(lista.substring(1, lista.length() - 1).split(", "));
        assertEquals(esperados, ids, id);
        if (esperado.endsWith("sin consultar")) {
            assertEquals(0, repositorio.consultas, id + ": no debe consultar el repositorio");
        }
    }

    /** Repositorio con citas (R1), vacío (R2) o que falla (R3); cuenta las consultas. */
    private static final class RepositorioBusqueda extends CitaRepositorioEnMemoria {
        private final boolean falla;
        int consultas;

        RepositorioBusqueda(String estado) {
            falla = estado.equals("R3");
            if (estado.equals("R1")) {
                LocalDateTime fecha = LocalDateTime.of(2026, 12, 1, 10, 0);
                super.guardar(new Cita("CITA-SOL-001", "SOL-001", "FICTICIO-001", "Radiografía",
                        fecha, "SALA-RX-1", EstadoCita.ASIGNADA));
                super.guardar(new Cita("CITA-SOL-002", "SOL-002", "FICTICIO-001", "TAC",
                        fecha.plusDays(1), "SALA-RX-1", EstadoCita.CONFIRMADA));
                super.guardar(new Cita("CITA-SOL-003", "SOL-003", "FICTICIO-002", "Ecografía",
                        fecha.plusDays(2), "SALA-RX-2", EstadoCita.ASIGNADA));
            }
        }

        @Override
        public Optional<Cita> buscarPorId(String id) {
            consultar();
            return super.buscarPorId(id);
        }

        @Override
        public List<Cita> buscarPorDniPaciente(String dniPaciente) {
            consultar();
            return super.buscarPorDniPaciente(dniPaciente);
        }

        private void consultar() {
            consultas++;
            if (falla) {
                throw new IllegalStateException("No se pudieron buscar las citas.");
            }
        }
    }
}
