package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU30, unidad SS: lo que añade el CdU30 a {@link ServicioSolicitudesImpl} (la fecha de la solicitud).
 * Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.4). Datos ficticios (RGPD).
 */
@DisplayName("CdU30 · ServicioSolicitudesImpl")
class ServicioSolicitudesImplCdU30Test {

    private static final LocalDateTime H = LocalDateTime.of(2026, 12, 5, 10, 0);
    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final DatosSolicitudPrueba DATOS =
            new DatosSolicitudPrueba("00000001R", "TAC", PrioridadSolicitud.URGENTE);

    @Nested
    @DisplayName("SS · Each use")
    class EachUse {

        @Test
        @DisplayName("SS-EU-01: la solicitud se crea con la fecha del reloj")
        void fechaDelReloj() {
            SolicitudRepositorioEnMemoria repositorio = new SolicitudRepositorioEnMemoria();
            ServicioSolicitudesImpl servicio = new ServicioSolicitudesImpl(repositorio, new RegistroMedicosSimulado(),
                    Clock.fixed(H.atZone(ZONA).toInstant(), ZONA));

            SolicitudPrueba solicitud = servicio.solicitar("12345678Z", DATOS);

            assertEquals(H, solicitud.fechaSolicitud());
            assertEquals(H, repositorio.buscarPorId(solicitud.id()).orElseThrow().fechaSolicitud());
        }

        @Test
        @DisplayName("SS-EU-02: el reloj es obligatorio")
        void relojObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioSolicitudesImpl(
                    new SolicitudRepositorioEnMemoria(), new RegistroMedicosSimulado(), null));
        }

        @Test
        @DisplayName("SS-EU-03: los constructores anteriores siguen funcionando")
        void constructoresAnteriores() {
            assertNotNull(new ServicioSolicitudesImpl(new SolicitudRepositorioEnMemoria())
                    .solicitar("12345678Z", DATOS).fechaSolicitud());
            assertNotNull(new ServicioSolicitudesImpl(new SolicitudRepositorioEnMemoria(), new RegistroMedicosSimulado())
                    .solicitar("12345678Z", DATOS).fechaSolicitud());
        }
    }
}
