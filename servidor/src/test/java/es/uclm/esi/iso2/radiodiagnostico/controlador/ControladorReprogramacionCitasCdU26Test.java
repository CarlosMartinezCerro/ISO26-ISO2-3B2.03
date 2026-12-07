package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoReprogramableException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoNotificacionReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoReprogramacionConNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU26, unidades CR, CB y CK. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre (o cubre en parte) {@link ControladorReprogramacionCitasTest}.
 * El servicio es un doble que responde según S (apartado 4.7).
 */
@DisplayName("CdU26 · ControladorReprogramacionCitas")
class ControladorReprogramacionCitasCdU26Test {

    private static final LocalDateTime NUEVA = LocalDateTime.of(2026, 11, 20, 12, 0);
    private static final DatosReprogramacionCita DATOS =
            new DatosReprogramacionCita(NUEVA, "Avería del equipo", CanalNotificacion.SMS);

    @Nested
    @DisplayName("CR, CB y CK · Each use")
    class EachUse {

        @Test
        @DisplayName("CR-EU-01: reprogramación correcta, con el mensaje completo")
        void reprogramacionCorrecta() {
            ServicioFalso servicio = new ServicioFalso(() -> new Cita("CITA-SOL-001", "SOL-001",
                    "FICTICIO-001", "Radiografía", NUEVA, "SALA-RX-1", EstadoCita.ASIGNADA, "Avería del equipo", 1));

            ResultadoReprogramacion resultado =
                    new ControladorReprogramacionCitas(servicio).reprogramarCita("CITA-SOL-001", DATOS);

            assertEquals(new ResultadoReprogramacion(true, "Cita CITA-SOL-001 reprogramada para el "
                    + "20/11/2026 12:00 en SALA-RX-1. El paciente debe confirmar la nueva fecha. "
                    + "El aviso se ha enviado por SMS.", EstadoNotificacionReprogramacion.ENVIADA), resultado);
            assertEquals(List.of("CITA-SOL-001", NUEVA, "Avería del equipo", CanalNotificacion.SMS), servicio.recibido);
        }

        @Test
        @DisplayName("CR-EU-04: cita no reprogramable")
        void citaNoReprogramable() {
            ServicioFalso servicio = new ServicioFalso(() -> {
                throw new CitaNoReprogramableException("La cita CITA-SOL-001 no se puede reprogramar.");
            });

            assertEquals(new ResultadoReprogramacion(false, "La cita CITA-SOL-001 no se puede reprogramar."),
                    new ControladorReprogramacionCitas(servicio).reprogramarCita("CITA-SOL-001", DATOS));
        }

        @Test
        @DisplayName("CdU6-CR-01: el fallo de notificación no convierte la reprogramación en rechazo")
        void notificacionNoEnviadaEsResultadoParcial() {
            ServicioFalso servicio = new ServicioFalso(() -> new Cita("CITA-SOL-001", "SOL-001",
                    "FICTICIO-001", "Radiografía", NUEVA, "SALA-RX-1", EstadoCita.ASIGNADA));
            servicio.estadoNotificacion = EstadoNotificacionReprogramacion.NO_ENVIADA;
            servicio.detalleNotificacion = "El paciente no tiene teléfono.";

            ResultadoReprogramacion resultado =
                    new ControladorReprogramacionCitas(servicio).reprogramarCita("CITA-SOL-001", DATOS);

            assertTrue(resultado.correcto());
            assertEquals(EstadoNotificacionReprogramacion.NO_ENVIADA, resultado.estadoNotificacion());
            assertTrue(resultado.mensaje().contains("La cita se ha reprogramado, pero no se pudo enviar"));
        }

        @Test
        @DisplayName("CdU6-CR-02: el fallo de persistencia se propaga para que la ruta responda HTTP 500")
        void falloPersistenciaSePropaga() {
            IllegalStateException fallo = new IllegalStateException("detalle interno");
            ServicioFalso servicio = new ServicioFalso(() -> {
                throw fallo;
            });

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> new ControladorReprogramacionCitas(servicio)
                            .reprogramarCita("CITA-SOL-001", DATOS));

            assertSame(fallo, error);
        }

        @Test
        @DisplayName("CR-EU-08: un fallo no previsto se propaga")
        void falloNoPrevisto() {
            ServicioFalso servicio = new ServicioFalso(() -> {
                throw new DateTimeException("fecha fuera de rango");
            });

            assertThrows(DateTimeException.class,
                    () -> new ControladorReprogramacionCitas(servicio).reprogramarCita("CITA-SOL-001", DATOS));
        }

        @Test
        @DisplayName("CB-EU-02: un fallo del servicio al buscar se propaga")
        void falloAlBuscar() {
            ServicioFalso servicio = new ServicioFalso(null);
            IllegalStateException fallo = new IllegalStateException("detalle interno");
            servicio.falloBusqueda = fallo;

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> new ControladorReprogramacionCitas(servicio).buscarCitas("FICTICIO-001"));

            assertSame(fallo, error);
        }

        @Test
        @DisplayName("CK-EU-02: el servicio es obligatorio")
        void servicioNulo() {
            assertThrows(NullPointerException.class, () -> new ControladorReprogramacionCitas(null));
        }
    }

    /** Servicio que responde con lo que se le indique y guarda lo que recibe. */
    private static final class ServicioFalso implements ServicioReprogramacionCitas {
        private final Supplier<Cita> respuesta;
        List<Object> recibido;
        RuntimeException falloBusqueda;
        EstadoNotificacionReprogramacion estadoNotificacion = EstadoNotificacionReprogramacion.ENVIADA;
        String detalleNotificacion;

        ServicioFalso(Supplier<Cita> respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public List<Cita> buscarCitas(String idCitaODni) {
            if (falloBusqueda != null) {
                throw falloBusqueda;
            }
            return List.of();
        }

        @Override
        public Cita reprogramar(String idCita, LocalDateTime nuevaFechaHora, String motivo) {
            recibido = List.of(idCita, nuevaFechaHora, motivo);
            return respuesta.get();
        }

        @Override
        public ResultadoReprogramacionConNotificacion reprogramarYNotificar(
                String idCita, LocalDateTime nuevaFechaHora, String motivo, CanalNotificacion canal) {
            recibido = List.of(idCita, nuevaFechaHora, motivo, canal);
            return new ResultadoReprogramacionConNotificacion(
                    respuesta.get(), estadoNotificacion, detalleNotificacion);
        }
    }
}
