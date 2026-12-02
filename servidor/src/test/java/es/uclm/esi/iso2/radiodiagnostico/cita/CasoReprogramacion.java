package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Traduce los códigos del apartado 4.1 de docs/testing/CdU26-diseno-pruebas.md (por ejemplo
 * {@code "I1 M2 F1 E1 N1 O1"}) a valores de prueba. Todos los datos son ficticios (RGPD).
 * La cita esperada está escrita a mano: no se calcula con las reglas del código que se prueba.
 */
final class CasoReprogramacion {

    /** Instante de referencia H: lunes 16/11/2026 a las 10:00. */
    static final LocalDateTime H = LocalDateTime.of(2026, 11, 16, 10, 0);
    static final String ID = "CITA-SOL-001";
    static final String ID_OTRA = "CITA-SOL-002";
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime FECHA_ACTUAL = LocalDateTime.of(2026, 11, 18, 9, 30);
    private static final LocalDateTime DIA_20_A_LAS_12 = LocalDateTime.of(2026, 11, 20, 12, 0);
    private static final String NULO = null;

    private static final String[] ID_CITA = {ID, NULO, "", " ", "CITA-SOL-999", " " + ID + " "};
    private static final String[] MOTIVO = {"Avería del equipo", " Avería del equipo ", "a", NULO, "",
            " ", "\u0001", "a".repeat(65_535), "a".repeat(65_536)};
    private static final String[] MOTIVO_ESPERADO = {"Avería del equipo", "Avería del equipo", "a",
            NULO, NULO, NULO, NULO, "a".repeat(65_535), NULO};
    private static final LocalDateTime[] FECHA = {
            DIA_20_A_LAS_12,                          // F1
            LocalDateTime.of(2026, 11, 18, 9, 45),    // F2
            LocalDateTime.of(2026, 11, 18, 9, 29),    // F3
            LocalDateTime.of(2026, 11, 18, 9, 31),    // F4
            FECHA_ACTUAL,                             // F5
            H.plusMinutes(1),                         // F6
            H,                                        // F7
            H.minusMinutes(1),                        // F8
            H.minusDays(1),                           // F9
            LocalDateTime.of(2026, 11, 20, 7, 59),    // F10
            LocalDateTime.of(2026, 11, 20, 8, 0),     // F11
            LocalDateTime.of(2026, 11, 20, 8, 1),     // F12
            LocalDateTime.of(2026, 11, 20, 19, 29),   // F13
            LocalDateTime.of(2026, 11, 20, 19, 30),   // F14
            LocalDateTime.of(2026, 11, 20, 19, 31),   // F15
            LocalDateTime.of(2026, 11, 20, 0, 0),     // F16
            null,                                     // F17
            LocalDateTime.MAX};                       // F18
    /** Minutos de la otra cita respecto a la nueva fecha (O2 a O7); null si no hay otra cita. */
    private static final Integer[] DESPLAZAMIENTO = {null, 0, 29, 30, -29, -30, 0, null, null, null};

    final String idCita;
    final String motivo;
    final LocalDateTime nuevaFechaHora;
    final Clock reloj = Clock.fixed(H.atZone(ZONA).toInstant(), ZONA);
    final Repositorio repositorio;
    private final Map<Character, Integer> codigos = new HashMap<>();
    private final Cita guardada;

    CasoReprogramacion(String texto) {
        for (String codigo : texto.trim().split(" ")) {
            codigos.put(codigo.charAt(0), Integer.parseInt(codigo.substring(1)) - 1);
        }
        idCita = ID_CITA[valor('I')];
        motivo = MOTIVO[valor('M')];
        nuevaFechaHora = FECHA[valor('F')];
        boolean conHistorial = valor('N') == 1;
        guardada = new Cita(ID, "SOL-001", "FICTICIO-001", "Radiografía", FECHA_ACTUAL, "SALA-RX-1",
                estado(valor('E')), conHistorial ? "Cambio anterior" : null, conHistorial ? 2 : 0);
        repositorio = new Repositorio(valor('O'));
        repositorio.cargar(guardada);
        Integer desplazamiento = DESPLAZAMIENTO[valor('O')];
        if (desplazamiento != null) {
            repositorio.cargar(new Cita(ID_OTRA, "SOL-002", "FICTICIO-002", "TAC",
                    baseOtraCita().plusMinutes(desplazamiento), valor('O') == 6 ? "SALA-RX-2" : "SALA-RX-1",
                    EstadoCita.ASIGNADA));
        }
    }

    /** Cita que debe devolver y guardar la reprogramación; solo para los casos OK. */
    Cita citaEsperada(int numReprogramaciones) {
        return new Cita(ID, "SOL-001", "FICTICIO-001", "Radiografía", nuevaFechaHora, "SALA-RX-1",
                EstadoCita.ASIGNADA, MOTIVO_ESPERADO[valor('M')], numReprogramaciones);
    }

    Cita guardada() {
        return guardada;
    }

    /** La otra cita se coloca respecto a la nueva fecha; con F17 y F18, el 20/11/2026 a las 12:00. */
    private LocalDateTime baseOtraCita() {
        int f = valor('F');
        return f <= 15 ? FECHA[f] : DIA_20_A_LAS_12;
    }

    /**
     * E1 y E2 son los de la lista blanca. E3 y E4 son estados fuera de ella: un doble del enumerado
     * representa cualquiera, también los que se añadan (SU-6).
     */
    private static EstadoCita estado(int indice) {
        return switch (indice) {
            case 0 -> EstadoCita.ASIGNADA;
            case 1 -> EstadoCita.CONFIRMADA;
            default -> {
                EstadoCita simulado = mock(EstadoCita.class);
                when(simulado.toString()).thenReturn(indice == 2 ? "CANCELADA" : "REALIZADA");
                yield simulado;
            }
        };
    }

    private int valor(char variable) {
        return codigos.get(variable);
    }

    /** Repositorio en memoria que falla como indican O8 (buscar), O9 (guardar) y O10 (solape). */
    static final class Repositorio extends CitaRepositorioEnMemoria {
        private final int otraCita;

        Repositorio(int otraCita) {
            this.otraCita = otraCita;
        }

        void cargar(Cita cita) {
            super.guardar(cita);
        }

        /** Lee sin pasar por los fallos simulados, para comprobar las postcondiciones. */
        Optional<Cita> leer(String id) {
            return super.buscarPorId(id);
        }

        @Override
        public Optional<Cita> buscarPorId(String id) {
            if (otraCita == 7) {
                throw new IllegalStateException("No se pudo buscar la cita.");
            }
            return super.buscarPorId(id);
        }

        @Override
        public void actualizar(Cita cita) {
            if (otraCita == 8) {
                throw new IllegalStateException("No se pudo actualizar la cita.");
            }
            super.actualizar(cita);
        }

        @Override
        public boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion,
                                          String idCitaExcluida) {
            if (otraCita == 9) {
                throw new IllegalStateException("No se pudo comprobar la disponibilidad de la sala.");
            }
            return super.existeSolapamiento(sala, inicio, duracion, idCitaExcluida);
        }
    }
}
