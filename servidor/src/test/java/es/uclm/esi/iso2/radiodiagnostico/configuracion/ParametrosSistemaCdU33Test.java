package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CatalogoPruebas;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CdU33, unidad MO: {@link HorarioCitacion}, {@link TipoPrueba} y {@link ParametrosSistema}.
 * Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.4, 6.4 y 8).
 */
@DisplayName("CdU33 · HorarioCitacion, TipoPrueba y ParametrosSistema")
class ParametrosSistemaCdU33Test {

    @Test
    @DisplayName("MO-EU-01: el horario por defecto es el de Cita")
    void horarioPorDefecto() {
        assertEquals(new HorarioCitacion(Cita.HORA_APERTURA, Cita.HORA_CIERRE, (int) Cita.DURACION.toMinutes()),
                HorarioCitacion.POR_DEFECTO);
        assertEquals(HorarioCitacion.POR_DEFECTO, ParametrosSistema.POR_DEFECTO.horario());
    }

    @Test
    @DisplayName("MO-EU-02: duracion()")
    void duracion() {
        assertEquals(Duration.ofMinutes(30), new HorarioCitacion(LocalTime.of(8, 0), LocalTime.of(20, 0), 30).duracion());
    }

    @Test
    @DisplayName("MO-EU-03: describir()")
    void describir() {
        assertEquals("08:00-20:00, citas de 30 minutos", HorarioCitacion.POR_DEFECTO.describir());
    }

    @Test
    @DisplayName("MO-EU-04: el catálogo por defecto es el de CatalogoPruebas; solo Radiografía no admite seguimiento")
    void catalogoPorDefecto() {
        assertEquals(CatalogoPruebas.disponibles(), TipoPrueba.POR_DEFECTO.stream().map(TipoPrueba::nombre).toList());
        assertEquals(List.of("Radiografía"), TipoPrueba.POR_DEFECTO.stream()
                .filter(tipo -> !tipo.admiteSeguimiento()).map(TipoPrueba::nombre).toList());
        assertTrue(TipoPrueba.POR_DEFECTO.stream().allMatch(TipoPrueba::disponible));
        assertEquals(TipoPrueba.POR_DEFECTO, ParametrosSistema.POR_DEFECTO.tiposPrueba());
    }

    @Test
    @DisplayName("MO-EU-05 = MO-DC-01 (null): normalizar(null)")
    void normalizarNulo() {
        assertNull(TipoPrueba.normalizar(null));
    }

    @Test
    @DisplayName("MO-EU-06 = MO-DC-01 (no null): normalizar recorta y pasa a minúsculas")
    void normalizar() {
        assertEquals("tac", TipoPrueba.normalizar(" TAC "));
    }

    @Test
    @DisplayName("MO-EU-07: seLlama sin distinguir mayúsculas")
    void seLlamaSinMayusculas() {
        assertTrue(new TipoPrueba("TAC", true, true).seLlama("tac"));
    }

    @Test
    @DisplayName("MO-EU-08 · Posible fallo PX-1: seLlama sin distinguir tildes")
    void posibleFalloPx1() {
        assertTrue(new TipoPrueba("Ecografía", true, true).seLlama("Ecografia"));
    }

    @Test
    @DisplayName("MO-EU-09 = MO-DC-02 (no filtra): tiposDisponibles() por defecto")
    void tiposDisponiblesPorDefecto() {
        assertEquals(CatalogoPruebas.disponibles(), ParametrosSistema.POR_DEFECTO.tiposDisponibles());
    }

    @Test
    @DisplayName("MO-EU-10 = MO-DC-02 (filtra): tiposDisponibles() sin los desactivados")
    void tiposDisponiblesSinDesactivados() {
        ServicioConfiguracionImpl configuracion = new ServicioConfiguracionImpl(new ParametrosRepositorioEnMemoria());
        configuracion.modificarTipoPrueba("TAC", false, true);

        assertEquals(List.of("Radiografía", "Ecografía", "Mamografía", "Resonancia magnética"),
                configuracion.tiposDisponibles());
    }
}
