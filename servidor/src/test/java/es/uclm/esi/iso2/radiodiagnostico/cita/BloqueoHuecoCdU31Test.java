package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de {@link BloqueoHueco#seSolapaCon} y del repositorio de bloqueos diseñadas en
 * {@code docs/testing/CdU31-diseno-pruebas.md} (unidades BS y BR). Bloqueo de prueba: 16/03/2027 a las 10:00
 * en SALA-1, de 10:00 a 10:30.
 */
@DisplayName("CdU31 · Bloqueo de un hueco")
class BloqueoHuecoCdU31Test {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 16);
    private static final BloqueoHueco BLOQUEO = new BloqueoHueco("00000001R", DIA, LocalTime.of(10, 0), "SALA-1",
            "Mantenimiento");
    private static final Duration MEDIA_HORA = Duration.ofMinutes(30);

    @Nested
    @DisplayName("BS · seSolapaCon: MC/DC")
    class Solapamiento {

        @ParameterizedTest(name = "{0} · sala={1} inicio={2} → {3}")
        @CsvSource({
                // Guarda: sala null || inicio null || duración null || sala distinta  (n + 1 = 5 casos)
                "BS-MC-01, NULO,   10:00, true,  false",   // C1 = V
                "BS-MC-02, SALA-1, NULO,  true,  false",   // C2 = V
                "BS-MC-03, SALA-1, 10:00, false, false",   // C3 = V (duración null)
                "BS-MC-04, SALA-2, 10:00, true,  false",   // C4 = V
                "BS-MC-05, SALA-1, 10:00, true,  true",    // las cuatro F
                // Solape: inicio < finBloqueo && inicioBloqueo < inicio + duración  (n + 1 = 3 casos)
                "BS-MC-06, SALA-1, 10:30, true,  false",   // C5 = F (empieza justo al acabar el bloqueo)
                "BS-MC-07, SALA-1, 09:30, true,  false",   // C6 = F (acaba justo al empezar el bloqueo)
                "BS-MC-08, SALA-1, 09:45, true,  true",    // C5 = V y C6 = V (solape parcial)
        })
        @DisplayName("BS · guarda de cuatro condiciones y solape de dos (apartado 9)")
        void mcdc(String id, String sala, String inicio, boolean conDuracion, boolean esperado) {
            String salaCita = "NULO".equals(sala) ? null : sala;
            LocalDateTime momento = "NULO".equals(inicio) ? null : DIA.atTime(LocalTime.parse(inicio));
            assertEquals(esperado, BLOQUEO.seSolapaCon(salaCita, momento, conDuracion ? MEDIA_HORA : null), id);
        }

        @Test
        @DisplayName("BS-CJ-01 · la sala se compara sin mayúsculas ni espacios")
        void salaNormalizada() {
            assertTrue(BLOQUEO.seSolapaCon(" sala-1 ", DIA.atTime(10, 15), MEDIA_HORA));
        }

        @Test
        @DisplayName("BS-CJ-02 · la misma hora otro día no se solapa")
        void otroDia() {
            assertFalse(BLOQUEO.seSolapaCon("SALA-1", DIA.plusDays(1).atTime(10, 0), MEDIA_HORA));
        }
    }

    @Nested
    @DisplayName("BR · Repositorio en memoria")
    class Repositorio {

        @Test
        @DisplayName("BR-EU-01 · guardar, buscar por agenda ordenado, existeBloqueo y eliminar")
        void cicloCompleto() {
            BloqueoHuecoRepositorioEnMemoria repositorio = new BloqueoHuecoRepositorioEnMemoria();
            BloqueoHueco temprano = new BloqueoHueco("00000001R", DIA, LocalTime.of(9, 0), "SALA-1", "A");
            repositorio.guardar(BLOQUEO);
            repositorio.guardar(temprano);
            repositorio.guardar(new BloqueoHueco("00000002W", DIA, LocalTime.of(9, 0), "SALA-2", "Otro médico"));

            assertEquals(List.of(temprano, BLOQUEO), repositorio.buscarPorAgenda("00000001R", DIA));
            assertTrue(repositorio.existeBloqueo("SALA-1", DIA.atTime(10, 0), MEDIA_HORA));
            assertTrue(repositorio.eliminar("00000001R", DIA, LocalTime.of(10, 0)));
            assertFalse(repositorio.eliminar("00000001R", DIA, LocalTime.of(10, 0)));
            assertFalse(repositorio.existeBloqueo("SALA-1", DIA.atTime(10, 0), MEDIA_HORA));
            assertTrue(repositorio.buscar("00000001R", DIA, LocalTime.of(10, 0)).isEmpty());
        }
    }
}
