package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas del servicio del CdU8 diseñadas en {@code docs/testing/CdU8-diseno-pruebas.md}
 * (unidades SI, SL y SC): each use, pairwise, valores límite, decisiones y MC/DC.
 * Los casos de SI se leen de {@code /cdu8/si-eachuse.csv} y {@code /cdu8/si-pairwise.csv}.
 * Todos los DNI son ficticios.
 */
@DisplayName("CdU8 · Servicio de incidencias (diseño de pruebas)")
class ServicioIncidenciasImplCdU8Test {

    static final String PACIENTE = "12345678Z";
    static final String OTRO_PACIENTE = "00000001R";
    static final LocalDateTime AHORA = LocalDateTime.of(2027, 3, 15, 10, 0);

    /** Contexto: un paciente registrado, su cita CITA-1 y la cita CITA-2 de otro paciente; reloj fijo. */
    static final class Contexto {
        final IncidenciaRepositorioEnMemoria incidencias = new IncidenciaRepositorioEnMemoria();
        final PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        final RelojMovil reloj = new RelojMovil(AHORA);
        final ServicioIncidenciasImpl servicio = new ServicioIncidenciasImpl(incidencias, pacientes, citas, reloj);

        Contexto() {
            pacientes.guardar(new Paciente(PACIENTE, "Ana", "Ficticia", LocalDate.of(1990, 1, 1), "600000000"));
            pacientes.guardar(new Paciente(OTRO_PACIENTE, "Luis", "Ficticio", LocalDate.of(1985, 5, 5), "600000001"));
            citas.guardar(new Cita("CITA-1", "SOL-1", PACIENTE, "Radiografía", AHORA.plusDays(2), "SALA-1",
                    EstadoCita.ASIGNADA));
            citas.guardar(new Cita("CITA-2", "SOL-2", OTRO_PACIENTE, "Ecografía", AHORA.plusDays(3), "SALA-2",
                    EstadoCita.ASIGNADA));
        }
    }

    /** Reloj que se puede adelantar, para comprobar el orden de la consulta. */
    static final class RelojMovil extends Clock {
        private LocalDateTime ahora;

        RelojMovil(LocalDateTime ahora) {
            this.ahora = ahora;
        }

        void adelantar(int minutos) {
            ahora = ahora.plusMinutes(minutos);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora.toInstant(ZoneOffset.UTC);
        }
    }

    static String dni(String d) {
        return switch (d) {
            case "D1" -> PACIENTE;
            case "D2" -> " 12345678z ";
            case "D3" -> null;
            case "D4" -> "";
            case "D5" -> " ";
            case "D6" -> "87654321X";
            default -> throw new IllegalArgumentException(d);
        };
    }

    static String tipo(String t) {
        return switch (t) {
            case "T1" -> "CITA";
            case "T2" -> "prueba";
            case "T3" -> "ATENCION";
            case "T4" -> "OTRA";
            case "T5" -> null;
            case "T6" -> "";
            case "T7" -> "QUEJA";
            case "T8" -> " otra ";
            default -> throw new IllegalArgumentException(t);
        };
    }

    static String descripcion(String x) {
        return switch (x) {
            case "X1" -> "x";
            case "X2" -> "x".repeat(500);
            case "X3" -> "x".repeat(501);
            case "X4" -> null;
            case "X5" -> "";
            case "X6" -> " ";
            case "X7" -> "x".repeat(499);
            case "X8" -> " " + "x".repeat(500) + " ";
            default -> throw new IllegalArgumentException(x);
        };
    }

    static String cita(String c) {
        return switch (c) {
            case "C1" -> null;
            case "C2" -> "";
            case "C3" -> "CITA-1";
            case "C4" -> " CITA-1 ";
            case "C5" -> "CITA-2";
            case "C6" -> "CITA-9";
            default -> throw new IllegalArgumentException(c);
        };
    }

    static void esperar(String id, String resultado, Runnable llamada) {
        switch (resultado) {
            case "OK" -> llamada.run();
            case "DATOS" -> assertThrows(DatosIncidenciaInvalidosException.class, llamada::run, id);
            case "NO_PACIENTE" -> assertThrows(PacienteNoEncontradoException.class, llamada::run, id);
            case "NO_CITA" -> assertThrows(CitaNoEncontradaException.class, llamada::run, id);
            default -> fail(id + ": resultado esperado desconocido " + resultado);
        }
    }

    /** Un caso de SI: comprueba el resultado y lo que queda guardado. */
    static void comprobarSi(String id, String d, String t, String x, String c, String resultado) {
        Contexto ctx = new Contexto();
        esperar(id, resultado, () -> ctx.servicio.comunicarIncidencia(dni(d), tipo(t), descripcion(x), cita(c)));

        List<Incidencia> guardadas = ctx.incidencias.buscarPorPaciente(PACIENTE);
        if (!resultado.equals("OK")) {
            assertEquals(List.of(), guardadas, id + ": no se guarda nada");
            return;
        }
        assertEquals(1, guardadas.size(), id);
        Incidencia i = guardadas.get(0);
        assertEquals("INC-1", i.id(), id);
        assertEquals(PACIENTE, i.dniPaciente(), id + ": DNI sin espacios y en mayúsculas");
        assertEquals(TipoIncidencia.valueOf(tipo(t).trim().toUpperCase()), i.tipo(), id);
        assertEquals(descripcion(x).trim(), i.descripcion(), id + ": descripción sin espacios en los extremos");
        assertEquals(cita(c) == null || cita(c).isBlank() ? null : cita(c).trim(), i.idCita(), id);
        assertEquals(AHORA, i.fechaHora(), id);
        assertEquals(EstadoIncidencia.ABIERTA, i.estado(), id);
    }

    @Nested
    @DisplayName("SI · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvFileSource(resources = "/cdu8/si-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SI · each use (apartado 6.1)")
        void eachUse(String id, String d, String t, String x, String c, String resultado) {
            comprobarSi(id, d, t, x, c, resultado);
        }
    }

    @Nested
    @DisplayName("SI · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvFileSource(resources = "/cdu8/si-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SI · pairwise (apartado 7.1, comprobado con PICT)")
        void pairwise(String id, String d, String t, String x, String c, String resultado) {
            comprobarSi(id, d, t, x, c, resultado);
        }
    }

    @Nested
    @DisplayName("SI · Valores límite, decisiones y MC/DC")
    class Decisiones {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvSource({
                // Longitud de la descripción: 499, 500 (límite), 501, y 500 con espacios alrededor
                "SI-VL-01, D1, T4, X7, C1, OK",
                "SI-VL-02, D1, T4, X2, C1, OK",
                "SI-VL-03, D1, T4, X3, C1, DATOS",
                "SI-VL-04, D1, T4, X8, C1, OK",
                // d1 = A || B en el DNI (A: null; B: en blanco)
                "SI-MC-01, D3, T4, X1, C1, DATOS",
                "SI-MC-02, D5, T4, X1, C1, DATOS",
                "SI-MC-03, D1, T4, X1, C1, OK",
                // d2 = A || B en el tipo (A: null; B: en blanco); d3 tipo no admitido
                "SI-MC-04, D1, T5, X1, C1, DATOS",
                "SI-MC-05, D1, T6, X1, C1, DATOS",
                "SI-DC-01, D1, T7, X1, C1, DATOS",
                // d4 = A || B en la descripción (A: null; B: en blanco)
                "SI-MC-06, D1, T4, X4, C1, DATOS",
                "SI-MC-07, D1, T4, X6, C1, DATOS",
                // d6 = A && B (A: tipo CITA; B: sin código de cita)
                "SI-MC-08, D1, T1, X1, C2, DATOS",  // A=V, B=V -> V
                "SI-MC-09, D1, T1, X1, C3, OK",     // A=V, B=F -> F
                "SI-MC-10, D1, T3, X1, C1, OK",     // A=F, B=V -> F
                // d7 paciente no registrado; d8 cita indicada; d9 la cita es suya
                "SI-DC-02, D6, T4, X1, C1, NO_PACIENTE",
                "SI-DC-03, D1, T2, X1, C4, OK",     // d8 V, d9 V (código con espacios)
                "SI-DC-04, D1, T2, X1, C5, NO_CITA",  // d9 F: cita de otro paciente
                "SI-DC-05, D1, T2, X1, C6, NO_CITA",  // la cita no existe
                // Conjetura de errores: el orden de las comprobaciones no revela si el paciente existe
                "SI-CJ-01, D6, T7, X1, C1, DATOS",
                "SI-CJ-02, D6, T1, X1, C1, DATOS",
        })
        @DisplayName("SI · decisiones d1-d9 (apartados 4.1, 8 y 9)")
        void decisiones(String id, String d, String t, String x, String c, String resultado) {
            comprobarSi(id, d, t, x, c, resultado);
        }

        @Test
        @DisplayName("SI-DC-06 · cada incidencia recibe un código nuevo")
        void codigosNuevos() {
            Contexto ctx = new Contexto();
            Incidencia primera = ctx.servicio.comunicarIncidencia(PACIENTE, "OTRA", "Primera", null);
            Incidencia segunda = ctx.servicio.comunicarIncidencia(OTRO_PACIENTE, "PRUEBA", "Segunda", null);
            assertEquals("INC-1", primera.id());
            assertEquals("INC-2", segunda.id());
            assertNull(primera.idCita());
        }
    }

    @Nested
    @DisplayName("SL · consultarIncidencias")
    class Consultar {

        @ParameterizedTest(name = "{0} · {1} → {2}")
        @CsvSource({
                "SL-EU-01, D1, OK",
                "SL-EU-02, D2, OK",
                "SL-EU-03, D3, DATOS",
                "SL-EU-04, D4, DATOS",
                "SL-EU-05, D6, NO_PACIENTE",
        })
        @DisplayName("SL · each use (apartado 6.2)")
        void eachUse(String id, String d, String resultado) {
            Contexto ctx = new Contexto();
            ctx.servicio.comunicarIncidencia(PACIENTE, "OTRA", "Una", null);
            esperar(id, resultado, () -> assertEquals(1, ctx.servicio.consultarIncidencias(dni(d)).size(), id));
        }

        @Test
        @DisplayName("SL-DC-01 · solo las del paciente, de la más reciente a la más antigua")
        void ordenYFiltro() {
            Contexto ctx = new Contexto();
            ctx.servicio.comunicarIncidencia(PACIENTE, "OTRA", "Antigua", null);
            ctx.reloj.adelantar(5);
            ctx.servicio.comunicarIncidencia(OTRO_PACIENTE, "OTRA", "De otro", null);
            ctx.reloj.adelantar(5);
            ctx.servicio.comunicarIncidencia(PACIENTE, "CITA", "Reciente", "CITA-1");

            assertEquals(List.of("Reciente", "Antigua"), ctx.servicio.consultarIncidencias(PACIENTE).stream()
                    .map(Incidencia::descripcion).toList());
        }

        @Test
        @DisplayName("SL-DC-02 · paciente sin incidencias: lista vacía")
        void vacia() {
            assertEquals(List.of(), new Contexto().servicio.consultarIncidencias(PACIENTE));
        }
    }

    @Nested
    @DisplayName("SC · Each use (constructores)")
    class Constructores {

        @ParameterizedTest(name = "{0} · nulo: {1}")
        @CsvSource({"SC-EU-01, incidencias", "SC-EU-02, pacientes", "SC-EU-03, citas", "SC-EU-04, reloj"})
        @DisplayName("SC · cualquier dependencia nula lanza NullPointerException")
        void nulos(String id, String nulo) {
            assertThrows(NullPointerException.class, () -> new ServicioIncidenciasImpl(
                    nulo.equals("incidencias") ? null : new IncidenciaRepositorioEnMemoria(),
                    nulo.equals("pacientes") ? null : new PacienteRepositorioEnMemoria(),
                    nulo.equals("citas") ? null : new CitaRepositorioEnMemoria(),
                    nulo.equals("reloj") ? null : Clock.systemDefaultZone()), id);
        }

        @Test
        @DisplayName("SC-EU-05 · el constructor sin reloj usa el del sistema")
        void sinReloj() {
            PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
            pacientes.guardar(new Paciente(PACIENTE, "Ana", "Ficticia", LocalDate.of(1990, 1, 1), "600000000"));
            Incidencia i = new ServicioIncidenciasImpl(new IncidenciaRepositorioEnMemoria(), pacientes,
                    new CitaRepositorioEnMemoria()).comunicarIncidencia(PACIENTE, "OTRA", "Texto", null);
            assertEquals(TipoIncidencia.OTRA, i.tipo());
        }
    }
}
