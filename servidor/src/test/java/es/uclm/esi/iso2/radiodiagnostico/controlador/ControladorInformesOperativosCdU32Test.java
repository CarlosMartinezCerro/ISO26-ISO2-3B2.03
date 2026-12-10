package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.DatosInformeInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.InformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ServicioInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.TiempoEspera;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** CdU32, unidad CI ({@link ControladorInformesOperativos}), con el servicio simulado (Mockito). */
@DisplayName("CdU32 · ControladorInformesOperativos")
class ControladorInformesOperativosCdU32Test {

    private static final InformeOperativo INFORME = new InformeOperativo(LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31), List.of(), 0, 0, 0, new TiempoEspera(0, 0, 0, 0, 0), 5, 2, 40, List.of());

    private final ServicioInformesOperativos servicio = mock(ServicioInformesOperativos.class);
    private final ControladorInformesOperativos controlador = new ControladorInformesOperativos(servicio);

    @Test
    @DisplayName("CI-EU-01: informe generado → 200 con el informe y un resumen")
    void correcto() {
        when(servicio.generar(any(), any())).thenReturn(INFORME);

        ControladorInformesOperativos.Respuesta r = controlador.generar("2026-12-01", "2026-12-31");

        assertEquals(200, r.codigo());
        assertTrue(r.resultado().correcto());
        assertSame(INFORME, r.resultado().informe());
        assertEquals("Informe del 2026-12-01 al 2026-12-31: 0 agenda(s), 5 cita(s) y 2 cancelación(es).",
                r.resultado().mensaje());
        verify(servicio).generar("2026-12-01", "2026-12-31");
    }

    @Test
    @DisplayName("CI-EU-02: fechas no válidas → 400 con el mensaje del servicio")
    void datosInvalidos() {
        when(servicio.generar(any(), any())).thenThrow(new DatosInformeInvalidosException("La fecha desde es obligatoria."));

        ControladorInformesOperativos.Respuesta r = controlador.generar(null, "2026-12-31");

        assertEquals(400, r.codigo());
        assertFalse(r.resultado().correcto());
        assertEquals("La fecha desde es obligatoria.", r.resultado().mensaje());
        assertNull(r.resultado().informe());
    }

    @Test
    @DisplayName("CI-EU-03: fallo interno → 500 con un mensaje genérico, sin detalles")
    void errorInterno() {
        when(servicio.generar(any(), any())).thenThrow(new IllegalStateException("SQL: tabla agenda no existe"));

        ControladorInformesOperativos.Respuesta r = controlador.generar("2026-12-01", "2026-12-31");

        assertEquals(500, r.codigo());
        assertEquals(ControladorInformesOperativos.ERROR_INTERNO, r.resultado().mensaje());
        assertNull(r.resultado().informe());
    }

    @Test
    @DisplayName("CI-EU-04: sin servicio no se puede crear el controlador")
    void constructor() {
        assertThrows(NullPointerException.class, () -> new ControladorInformesOperativos(null));
    }
}
