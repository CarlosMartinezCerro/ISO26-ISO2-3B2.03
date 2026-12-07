package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.Notificacion;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionesImpl;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Pruebas de integración unitaria del flujo CdU6 sobre dobles locales, sin servicios externos. */
@DisplayName("CdU6 · Reprogramación y notificación de cita")
class ServicioReprogramacionCitasImplCdU6Test {

    private static final String ID_CITA = "CITA-FICTICIA-006";
    private static final String DNI = "FICTICIO-006";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 8, 0);
    private static final LocalDateTime NUEVA_FECHA = LocalDateTime.of(2026, 12, 8, 10, 30);
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC);

    @Nested
    @DisplayName("Reprogramaciones correctas")
    class Correctas {

        @Test
        @DisplayName("CdU6-SR-01: envía SMS y guarda aviso CITA en el historial")
        void enviaSmsYActualizaHistorial() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), false, true);

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería del equipo", CanalNotificacion.SMS);

            comprobarReprogramacionYAviso(f, resultado, CanalNotificacion.SMS);
            Notificacion guardada = f.repositorioNotificaciones.buscarPorPaciente(DNI).get(0);
            assertEquals("CITA", guardada.tipo().name());
            assertTrue(guardada.mensaje().startsWith("La cita " + ID_CITA + " se ha reprogramado para el"));
            assertTrue(guardada.mensaje().contains("08/12/2026 10:30"));
            assertTrue(guardada.asunto().contains(ID_CITA));
            assertTrue(guardada.asunto().contains("08/12/2026 10:30"));
            assertTrue(guardada.asunto().length() <= 100);
            assertEquals(1, f.repositorioNotificaciones.buscarPorPaciente(DNI).size());
        }

        @Test
        @DisplayName("CdU6-SR-02: envía aviso por aplicación al DNI de la cita")
        void enviaAplicacion() {
            Fixture f = new Fixture(CanalNotificacion.APLICACION,
                    new NotificacionRepositorioEnMemoria(), false, false);

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería del equipo", CanalNotificacion.APLICACION);

            comprobarReprogramacionYAviso(f, resultado, CanalNotificacion.APLICACION);
            assertEquals(DNI, f.repositorioNotificaciones.buscarPorPaciente(DNI).get(0).destino());
        }
    }

    @Nested
    @DisplayName("Fallos posteriores al cambio de fecha")
    class FallosAviso {

        @Test
        @DisplayName("CdU6-SR-03: paciente inexistente conserva la cita y no crea historial")
        void pacienteInexistente() {
            Fixture f = new Fixture(CanalNotificacion.APLICACION,
                    new NotificacionRepositorioEnMemoria(), false, false);
            f.pacientes = new PacienteRepositorioEnMemoria();
            f.recrearNotificaciones();

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.APLICACION);

            assertEquals(EstadoNotificacionReprogramacion.NO_ENVIADA, resultado.estadoNotificacion());
            assertEquals(NUEVA_FECHA, f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
            assertEquals(0, f.pasarela.envios);
            assertTrue(f.repositorioNotificaciones.buscarPorPaciente(DNI).isEmpty());
        }

        @Test
        @DisplayName("CdU6-SR-04: SMS sin teléfono conserva la cita sin envío")
        void smsSinTelefono() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), false, false);

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.SMS);

            assertEquals(EstadoNotificacionReprogramacion.NO_ENVIADA, resultado.estadoNotificacion());
            assertTrue(resultado.detalleNotificacion().contains("no tiene teléfono"));
            assertEquals(NUEVA_FECHA, f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
            assertEquals(0, f.pasarela.envios);
            assertTrue(f.repositorioNotificaciones.buscarPorPaciente(DNI).isEmpty());
        }

        @Test
        @DisplayName("CdU6-SR-05: pasarela no disponible conserva cita y no guarda aviso")
        void pasarelaNoDisponible() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), true, true);

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.SMS);

            assertEquals(EstadoNotificacionReprogramacion.NO_ENVIADA, resultado.estadoNotificacion());
            assertEquals(NUEVA_FECHA, f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
            assertTrue(f.repositorioNotificaciones.buscarPorPaciente(DNI).isEmpty());
        }

        @Test
        @DisplayName("CdU6-SR-06: fallo al guardar el historial deja la entrega como no confirmada")
        void persistenciaNoConfirmaEntrega() {
            FalloAlGuardar repositorio = new FalloAlGuardar();
            Fixture f = new Fixture(CanalNotificacion.APLICACION, repositorio, false, false);

            ResultadoReprogramacionConNotificacion resultado = f.servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.APLICACION);

            assertEquals(EstadoNotificacionReprogramacion.NO_CONFIRMADA, resultado.estadoNotificacion());
            assertTrue(resultado.detalleNotificacion().contains("No se pudo confirmar"));
            assertEquals(NUEVA_FECHA, f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
            assertEquals(1, f.pasarela.envios);
            assertTrue(repositorio.guardado);
        }
    }

    @Nested
    @DisplayName("Rechazos antes del aviso")
    class Rechazos {

        @Test
        @DisplayName("CdU6-SR-10: fallo al persistir la cita se propaga y no se intenta notificar")
        void falloAlPersistirCita() {
            CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria() {
                @Override
                public void actualizar(Cita cita) {
                    throw new IllegalStateException("detalle interno de persistencia");
                }
            };
            citas.guardar(new Cita(ID_CITA, "SOL-FICTICIA-006", DNI, "TAC",
                    AHORA.plusDays(14).withHour(9).withMinute(0), "SALA-FICTICIA-6", EstadoCita.CONFIRMADA));
            PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
            pacientes.guardar(new Paciente(DNI, "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), "600000006"));
            NotificacionRepositorioEnMemoria notificaciones = new NotificacionRepositorioEnMemoria();
            PasarelaFalsa pasarela = new PasarelaFalsa(false);
            var servicioNotificaciones = new ServicioNotificacionesImpl(pacientes, notificaciones, pasarela, RELOJ);
            ServicioReprogramacionCitasImpl servicio = new ServicioReprogramacionCitasImpl(
                    citas, RELOJ, new ServicioNotificacionCitaImpl(servicioNotificaciones));

            assertThrows(IllegalStateException.class, () -> servicio.reprogramarYNotificar(
                    ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.SMS));

            assertEquals(0, pasarela.envios);
            assertTrue(notificaciones.buscarPorPaciente(DNI).isEmpty());
        }

        @Test
        @DisplayName("CdU6-SR-07: canal ausente rechaza antes de modificar la cita")
        void canalAusente() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), false, true);

            assertThrows(DatosReprogramacionInvalidosException.class,
                    () -> f.servicio.reprogramarYNotificar(ID_CITA, NUEVA_FECHA, "Avería", null));

            assertEquals(AHORA.plusDays(14).withHour(9).withMinute(0),
                    f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
            assertEquals(0, f.pasarela.envios);
        }

        @Test
        @DisplayName("CdU6-SR-08: cita inexistente no produce notificación")
        void citaInexistente() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), false, true);

            assertThrows(CitaNoEncontradaException.class,
                    () -> f.servicio.reprogramarYNotificar("CITA-INEXISTENTE", NUEVA_FECHA, "Avería",
                            CanalNotificacion.SMS));

            assertEquals(0, f.pasarela.envios);
            assertTrue(f.repositorioNotificaciones.buscarPorPaciente(DNI).isEmpty());
        }

        @Test
        @DisplayName("CdU6-SR-09: estado no reprogramable no produce notificación")
        void reprogramacionRechazadaNoNotifica() {
            Fixture f = new Fixture(CanalNotificacion.SMS, new NotificacionRepositorioEnMemoria(), false, true);
            f.citas.actualizar(new Cita(ID_CITA, "SOL-FICTICIA-006", DNI, "TAC",
                    AHORA.plusDays(14).withHour(9).withMinute(0), "SALA-FICTICIA-6", EstadoCita.CANCELADA));

            assertThrows(CitaNoReprogramableException.class,
                    () -> f.servicio.reprogramarYNotificar(ID_CITA, NUEVA_FECHA, "Avería", CanalNotificacion.SMS));

            assertEquals(0, f.pasarela.envios);
            assertTrue(f.repositorioNotificaciones.buscarPorPaciente(DNI).isEmpty());
        }
    }

    private static void comprobarReprogramacionYAviso(
            Fixture f, ResultadoReprogramacionConNotificacion resultado, CanalNotificacion canal) {
        assertEquals(EstadoNotificacionReprogramacion.ENVIADA, resultado.estadoNotificacion());
        assertEquals(NUEVA_FECHA, f.citas.buscarPorId(ID_CITA).orElseThrow().fechaHora());
        assertEquals(NUEVA_FECHA, resultado.cita().fechaHora());
        Notificacion guardada = f.repositorioNotificaciones.buscarPorPaciente(DNI).get(0);
        assertEquals(canal, guardada.canal());
        assertEquals(1, f.pasarela.envios);
    }

    private static final class Fixture {
        final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
        PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
        final NotificacionRepositorio repositorioNotificaciones;
        final PasarelaFalsa pasarela;
        ServicioReprogramacionCitas servicio;

        Fixture(CanalNotificacion canal, NotificacionRepositorio repositorio, boolean pasarelaFalla,
                boolean telefono) {
            repositorioNotificaciones = repositorio;
            pasarela = new PasarelaFalsa(pasarelaFalla);
            citas.guardar(new Cita(ID_CITA, "SOL-FICTICIA-006", DNI, "TAC",
                    AHORA.plusDays(14).withHour(9).withMinute(0), "SALA-FICTICIA-6", EstadoCita.CONFIRMADA));
            if (telefono) {
                pacientes.guardar(new Paciente(DNI, "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), "600000006"));
            } else if (canal != CanalNotificacion.APLICACION) {
                pacientes.guardar(new Paciente(DNI, "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), null));
            } else {
                pacientes.guardar(new Paciente(DNI, "Paciente", "Ficticio", LocalDate.of(1990, 1, 1), null));
            }
            crearServicio();
        }

        void recrearNotificaciones() {
            crearServicio();
        }

        private void crearServicio() {
            var generico = new ServicioNotificacionesImpl(pacientes, repositorioNotificaciones, pasarela, RELOJ);
            servicio = new ServicioReprogramacionCitasImpl(
                    citas, RELOJ, new ServicioNotificacionCitaImpl(generico));
        }
    }

    private static final class PasarelaFalsa implements PasarelaNotificaciones {
        final boolean falla;
        int envios;

        PasarelaFalsa(boolean falla) {
            this.falla = falla;
        }

        @Override
        public void enviar(Notificacion notificacion) {
            envios++;
            if (falla) {
                throw new PasarelaNoDisponibleException("Pasarela no disponible");
            }
        }
    }

    private static final class FalloAlGuardar implements NotificacionRepositorio {
        boolean guardado;

        @Override
        public void guardar(Notificacion notificacion) {
            guardado = true;
            throw new IllegalStateException("No se pudo guardar el historial");
        }

        @Override
        public List<Notificacion> buscarPorPaciente(String dniPaciente) {
            return List.of();
        }

        @Override
        public int contar() {
            return 0;
        }
    }
}
