package es.uclm.esi.iso2.radiodiagnostico.admision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Pruebas del repositorio en memoria del CdU37 (unidad AR del diseño de pruebas). */
@DisplayName("CdU37 · Repositorio de admisiones en memoria")
class AdmisionRepositorioEnMemoriaCdU37Test {

    private static final LocalDate HOY = LocalDate.of(2027, 3, 15);

    private static Admision admision(String id, LocalDate dia) {
        return new Admision(id, "12345678Z", "Radiografía", "SALA-1", dia.atTime(10, 0), HOY.atTime(9, 30),
                "EP-" + id);
    }

    @Nested
    @DisplayName("AR · Each use")
    class EachUse {

        @Test
        @DisplayName("AR-EU-01 · guardar la primera vez da true y se encuentra por cita; la segunda da false y no cambia")
        void guardarYBuscar() {
            AdmisionRepositorioEnMemoria repositorio = new AdmisionRepositorioEnMemoria();
            Admision primera = admision("CITA-1", HOY);
            assertTrue(repositorio.guardarSiNoExiste(primera));
            assertFalse(repositorio.guardarSiNoExiste(admision("CITA-1", HOY.plusDays(1))));
            assertEquals(primera, repositorio.buscarPorCita("CITA-1").orElseThrow());
        }

        @Test
        @DisplayName("AR-EU-02 · buscarPorFecha devuelve solo las admisiones de citas de ese día")
        void porFecha() {
            AdmisionRepositorioEnMemoria repositorio = new AdmisionRepositorioEnMemoria();
            repositorio.guardarSiNoExiste(admision("CITA-1", HOY));
            repositorio.guardarSiNoExiste(admision("CITA-2", HOY.plusDays(1)));
            repositorio.guardarSiNoExiste(admision("CITA-3", HOY));
            assertEquals(List.of("CITA-1", "CITA-3"),
                    repositorio.buscarPorFecha(HOY).stream().map(Admision::idCita).toList());
            assertTrue(repositorio.buscarPorFecha(HOY.minusDays(1)).isEmpty());
        }
    }

    @Nested
    @DisplayName("AR · Conjetura de errores")
    class ConjeturaErrores {

        @ParameterizedTest(name = "{0} · «{1}»")
        @CsvSource({ "AR-CE-01, ' CITA-1 '", "AR-CE-02, cita-1", "AR-CE-03, ' Cita-1'" })
        @DisplayName("AR-CE · el código se compara sin espacios y sin distinguir mayúsculas")
        void claveNormalizada(String id, String codigo) {
            AdmisionRepositorioEnMemoria repositorio = new AdmisionRepositorioEnMemoria();
            repositorio.guardarSiNoExiste(admision("CITA-1", HOY));
            assertTrue(repositorio.buscarPorCita(codigo).isPresent(), id);
            assertFalse(repositorio.guardarSiNoExiste(admision(codigo, HOY)), id);
        }

        @Test
        @DisplayName("AR-CE-04 · buscarPorCita(null) no falla: no hay ninguna")
        void buscarNull() {
            assertTrue(new AdmisionRepositorioEnMemoria().buscarPorCita(null).isEmpty());
        }

        @Test
        @DisplayName("AR-CE-05 · guardar null o una admisión sin cita → NullPointerException")
        void guardarNull() {
            AdmisionRepositorioEnMemoria repositorio = new AdmisionRepositorioEnMemoria();
            assertThrows(NullPointerException.class, () -> repositorio.guardarSiNoExiste(null));
            assertThrows(NullPointerException.class, () -> repositorio.guardarSiNoExiste(
                    new Admision(null, "12345678Z", "Radiografía", "SALA-1", LocalDateTime.now(),
                            LocalDateTime.now(), "EP")));
        }

        @Test
        @DisplayName("AR-CE-06 · ocho administrativos admiten la misma cita a la vez: solo una se guarda (PX-2)")
        void concurrencia() throws Exception {
            AdmisionRepositorioEnMemoria repositorio = new AdmisionRepositorioEnMemoria();
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            try {
                List<Callable<Boolean>> tareas = new ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    tareas.add(() -> repositorio.guardarSiNoExiste(admision("CITA-1", HOY)));
                }
                int guardadas = 0;
                for (Future<Boolean> resultado : hilos.invokeAll(tareas)) {
                    guardadas += resultado.get() ? 1 : 0;
                }
                assertEquals(1, guardadas);
            } finally {
                hilos.shutdownNow();
            }
        }
    }
}
