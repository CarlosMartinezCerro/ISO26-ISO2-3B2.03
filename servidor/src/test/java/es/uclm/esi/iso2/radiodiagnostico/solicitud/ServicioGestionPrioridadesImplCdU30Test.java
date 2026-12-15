package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudNoPendienteException;
import java.time.Clock;
import java.time.LocalDateTime;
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
 * CdU30, unidades SP, SC y SK. Diseño: docs/testing/CdU30-diseno-pruebas.md.
 * Los casos de decisiones y de MC/DC repiten entradas de each use y de pairwise (apartados 8 y 9),
 * así que se indican en el nombre del caso que los implementa.
 */
@DisplayName("CdU30 · ServicioGestionPrioridadesImpl")
class ServicioGestionPrioridadesImplCdU30Test {

    @Nested
    @DisplayName("SP, SC y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SP-EU-01 a SP-EU-23")
        @CsvSource(delimiter = '|', value = {
                "SP-EU-01 = SP-DC-01 = SP-MC-03 = SP-MC-06 | I1 E1 A3 P1 M1 R1 | OK(URGENTE)",
                "SP-EU-02 | I6 E1 A1 P2 M2 R1 | OK(PREFERENTE)",
                "SP-EU-03 | I1 E1 A2 P3 M3 R1 | OK(ORDINARIO)",
                "SP-EU-04 | I1 E1 A3 P2 M8 R1 | OK(PREFERENTE)",
                "SP-EU-05 | I1 E1 A1 P3 M9 R1 | OK(ORDINARIO)",
                "SP-EU-06 | I1 E1 A2 P1 M11 R1 | OK(URGENTE)",
                "SP-EU-07 = SP-DC-02 = SP-MC-01 | I2 E1 A3 P1 M1 R1 | DI(id)",
                "SP-EU-08 | I3 E1 A3 P1 M1 R1 | DI(id)",
                "SP-EU-09 = SP-MC-02 | I4 E1 A3 P1 M1 R1 | DI(id)",
                "SP-EU-10 | I5 E1 A3 P1 M1 R1 | DI(id)",
                "SP-EU-11 = SP-DC-06 | I7 E1 A3 P1 M1 R1 | SNE",
                "SP-EU-12 = SP-DC-07 | I1 E2 A3 P1 M1 R1 | SNP",
                "SP-EU-13 | I1 E3 A3 P1 M1 R1 | SNP",
                "SP-EU-14 = SP-DC-03 | I1 E1 A3 P4 M1 R1 | DI(prioridad)",
                "SP-EU-15 = SP-PW-01 = SP-DC-08 | I1 E1 A1 P1 M1 R1 | DI(misma)",
                "SP-EU-16 = SP-DC-04 = SP-MC-04 | I1 E1 A3 P1 M4 R1 | DI(motivo)",
                "SP-EU-17 | I1 E1 A3 P1 M5 R1 | DI(motivo)",
                "SP-EU-18 = SP-MC-05 | I1 E1 A3 P1 M6 R1 | DI(motivo)",
                "SP-EU-19 | I1 E1 A3 P1 M7 R1 | DI(motivo)",
                "SP-EU-20 = SP-DC-05 | I1 E1 A3 P1 M10 R1 | DI(longitud)",
                "SP-EU-21 | I1 E1 A3 P1 M1 R2 | ISE",
                "SP-EU-22 | I1 E1 A3 P1 M1 R3 | ISE",
                "SP-EU-23 = SP-DC-09 | I1 E1 A3 P1 M1 R4 | ISE"})
        void cambiarPrioridadEachUse(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @Test
        @DisplayName("SP-EU-24 · Posible fallo PX-1: otra operación cita la solicitud a la vez")
        void posibleFalloPx1EachUse() {
            comprobar("SP-EU-24", "I1 E1 A3 P1 M1 R5", "SNP");
        }

        @Test
        @DisplayName("SP-EU-25: falla el registro y otra operación cita la solicitud antes de restaurarla (PX-1)")
        void restauracionCondicional() {
            CasoGestionPrioridades caso = new CasoGestionPrioridades("I1 E1 A3 P1 M1 R6");
            ServicioGestionPrioridades servicio =
                    new ServicioGestionPrioridadesImpl(caso.solicitudes, caso.cambios, caso.reloj);

            assertThrows(IllegalStateException.class, () -> servicio.cambiarPrioridad(caso.idSolicitud(),
                    caso.nuevaPrioridad(), caso.motivo()));

            // La restauración no deshace la cita: la solicitud se queda CITADA, con la prioridad que tenía al citarla.
            assertEquals(Optional.of(caso.cambiada().conEstado(EstadoSolicitud.CITADA)),
                    caso.solicitudes.leer(CasoGestionPrioridades.ID));
            assertEquals(List.of(), caso.cambios.buscarPorSolicitud(CasoGestionPrioridades.ID));
        }

        @Test
        @DisplayName("SK-EU-01 = SK-PW-01: constructor correcto")
        void constructorCorrecto() {
            assertNotNull(new ServicioGestionPrioridadesImpl(new SolicitudRepositorioEnMemoria(),
                    new CambioPrioridadRepositorioEnMemoria(), Clock.systemDefaultZone()));
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio de solicitudes es obligatorio")
        void solicitudesObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioGestionPrioridadesImpl(null,
                    new CambioPrioridadRepositorioEnMemoria(), Clock.systemDefaultZone()));
        }

        @Test
        @DisplayName("SK-EU-03: el registro de cambios es obligatorio")
        void cambiosObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioGestionPrioridadesImpl(
                    new SolicitudRepositorioEnMemoria(), null, Clock.systemDefaultZone()));
        }

        @Test
        @DisplayName("SK-EU-04: el reloj es obligatorio")
        void relojObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioGestionPrioridadesImpl(
                    new SolicitudRepositorioEnMemoria(), new CambioPrioridadRepositorioEnMemoria(), null));
        }

        @Test
        @DisplayName("SK-EU-05: constructor de dos parámetros, reloj del sistema")
        void constructorDeDosParametros() {
            SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
            CambioPrioridadRepositorioEnMemoria cambios = new CambioPrioridadRepositorioEnMemoria();
            solicitudes.guardar(new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía",
                    PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE, LocalDateTime.of(2026, 12, 1, 9, 0)));

            new ServicioGestionPrioridadesImpl(solicitudes, cambios)
                    .cambiarPrioridad("SOL-001", PrioridadSolicitud.URGENTE, "Empeoramiento clínico");

            assertNotNull(cambios.buscarPorSolicitud("SOL-001").get(0).fechaCambio());
        }

        @Test
        @DisplayName("SK-EU-06: constructor de dos parámetros sin repositorio")
        void constructorDeDosParametrosSinRepositorio() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioGestionPrioridadesImpl(null, new CambioPrioridadRepositorioEnMemoria()));
        }
    }

    @Nested
    @DisplayName("SP, SC y SK · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SP-PW-01 a SP-PW-78")
        @CsvFileSource(resources = "/cdu30/sp-pairwise.csv", delimiter = '|')
        void cambiarPrioridadPairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-1: otra operación cita la solicitud a la vez")
        @CsvFileSource(resources = "/cdu30/sp-pairwise-px1.csv", delimiter = '|')
        void posibleFalloPx1Pairwise(String id, String entradas, String esperado) {
            comprobar(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SC-PW-01 a SC-PW-12 (each use: 01, 02, 03, 04, 07 y 10)")
        @CsvSource(delimiter = '|', value = {
                "SC-PW-01 = SC-DC-01 = SC-MC-01 | F1 B1 | [S3, S6, S2, S4, S5, S1, S9]",
                "SC-PW-02 | F1 B2 | []",
                "SC-PW-03 | F1 B3 | ISE",
                "SC-PW-04 = SC-DC-02 = SC-MC-02 = SC-MC-03 | F2 B1 | [S3, S6, S2, S4]",
                "SC-PW-05 | F2 B2 | []",
                "SC-PW-06 | F2 B3 | ISE",
                "SC-PW-07 | F3 B1 | [S5]",
                "SC-PW-08 | F3 B2 | []",
                "SC-PW-09 | F3 B3 | ISE",
                "SC-PW-10 | F4 B1 | [S1, S9]",
                "SC-PW-11 | F4 B2 | []",
                "SC-PW-12 | F4 B3 | ISE"})
        void consultarPendientesPairwise(String id, String entradas, String esperado) {
            CasoGestionPrioridades caso = new CasoGestionPrioridades(entradas);
            ServicioGestionPrioridades servicio =
                    new ServicioGestionPrioridadesImpl(caso.solicitudes, caso.cambios, caso.reloj);

            if (esperado.trim().equals("ISE")) {
                assertThrows(IllegalStateException.class, () -> servicio.consultarPendientes(caso.filtro()), id);
                return;
            }
            List<String> ids = servicio.consultarPendientes(caso.filtro()).stream().map(SolicitudPrueba::id).toList();

            assertEquals(CasoGestionPrioridades.ids(esperado), ids, id);
            assertEquals(List.of(), caso.cambios.buscarPorSolicitud("S1"), id + ": no se registra nada");
        }

        @Test
        @DisplayName("SK-PW-02: cambios y reloj null")
        void cambiosYRelojNulos() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioGestionPrioridadesImpl(new SolicitudRepositorioEnMemoria(), null, null));
        }

        @Test
        @DisplayName("SK-PW-03: solicitudes y reloj null")
        void solicitudesYRelojNulos() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioGestionPrioridadesImpl(null, new CambioPrioridadRepositorioEnMemoria(), null));
        }

        @Test
        @DisplayName("SK-PW-04: solicitudes y cambios null")
        void solicitudesYCambiosNulos() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioGestionPrioridadesImpl(null, null, Clock.systemDefaultZone()));
        }
    }

    /** Fragmento que debe contener el mensaje de cada {@code DI(x)} (códigos de los resultados). */
    private static final Map<String, String> MENSAJE_DI = Map.of(
            "id", "id de la solicitud", "prioridad", "La prioridad es obligatoria", "motivo", "motivo del cambio",
            "longitud", "más de 200 caracteres", "misma", "ya tiene la prioridad");

    /** SP: resultado y postcondiciones (PC1 si es OK, PC3 con R5 y PC2 en el resto). */
    private static void comprobar(String id, String entradas, String esperado) {
        CasoGestionPrioridades caso = new CasoGestionPrioridades(entradas);
        ServicioGestionPrioridades servicio =
                new ServicioGestionPrioridadesImpl(caso.solicitudes, caso.cambios, caso.reloj);
        SolicitudPrueba antes = caso.guardada();
        String resultado = esperado.trim();

        if (resultado.startsWith("OK(")) {
            assertEquals(caso.cambiada(), servicio.cambiarPrioridad(caso.idSolicitud(), caso.nuevaPrioridad(),
                    caso.motivo()), id);
            assertEquals(Optional.of(caso.cambiada()), caso.solicitudes.leer(CasoGestionPrioridades.ID),
                    id + ": PC1, la solicitud guardada");
            assertEquals(List.of(caso.cambio()), caso.cambios.buscarPorSolicitud(CasoGestionPrioridades.ID),
                    id + ": PC1, el cambio registrado");
            return;
        }
        if (resultado.startsWith("DI(")) {
            DatosPrioridadInvalidosException e = assertThrows(DatosPrioridadInvalidosException.class,
                    () -> servicio.cambiarPrioridad(caso.idSolicitud(), caso.nuevaPrioridad(), caso.motivo()), id);
            String fragmento = MENSAJE_DI.get(resultado.substring(3, resultado.length() - 1));
            assertTrue(e.getMessage().contains(fragmento),
                    () -> id + ": el mensaje «" + e.getMessage() + "» debe contener «" + fragmento + "»");
        } else {
            Class<? extends RuntimeException> tipo = switch (resultado) {
                case "SNE" -> SolicitudNoEncontradaException.class;
                case "SNP" -> SolicitudNoPendienteException.class;
                default -> IllegalStateException.class;
            };
            assertThrows(tipo, () -> servicio.cambiarPrioridad(caso.idSolicitud(), caso.nuevaPrioridad(),
                    caso.motivo()), id);
        }
        // PC3 (R5): la solicitud se queda como la dejó la otra operación, CITADA. PC2: como estaba.
        SolicitudPrueba esperada = caso.solicitudes.citadaPorOtraOperacion
                ? antes.conEstado(EstadoSolicitud.CITADA) : antes;
        assertEquals(Optional.of(esperada), caso.solicitudes.leer(CasoGestionPrioridades.ID),
                id + ": la solicitud no debe cambiar de prioridad");
        assertEquals(List.of(), caso.cambios.buscarPorSolicitud(CasoGestionPrioridades.ID),
                id + ": no se registra ningún cambio");
    }
}
