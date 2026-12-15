package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.FueraDeHorarioException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoOcupadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioAgendaMedicoImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosSolicitudInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosSolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CdU33, unidad UC: el CdU12, el CdU13, el CdU26 y el CdU28 leen el valor configurado.
 * Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.5 y 6.3). Configuración real
 * ({@link ServicioConfiguracionImpl} con repositorio en memoria). Todos los datos son ficticios (RGPD).
 */
@DisplayName("CdU33 · Los demás casos de uso leen la configuración")
class ParametrosConfiguradosCdU33Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 8);
    private static final LocalDate MANANA = HOY.plusDays(1);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = "00000001R";
    private static final String PACIENTE = "00000000T";
    private static final String SALA = "SALA-1";

    private final ServicioConfiguracionImpl configuracion =
            new ServicioConfiguracionImpl(new ParametrosRepositorioEnMemoria());
    private final SolicitudRepositorioEnMemoria solicitudes = new SolicitudRepositorioEnMemoria();
    private final ServicioSolicitudesImpl cdu12 =
            new ServicioSolicitudesImpl(solicitudes, new RegistroMedicosSimulado(), RELOJ, configuracion);
    private final CatalogoTiposPruebaConfigurable cdu13 = new CatalogoTiposPruebaConfigurable(configuracion);
    private final CitaRepositorioEnMemoria citas = new CitaRepositorioEnMemoria();
    private final ServicioReprogramacionCitasImpl cdu26 =
            new ServicioReprogramacionCitasImpl(citas, RELOJ, null, configuracion);
    private final ServicioAgendaMedicoImpl cdu28 = new ServicioAgendaMedicoImpl(new AgendaMedicoRepositorioEnMemoria(),
            citas, new RegistroMedicosSimulado(), RELOJ, configuracion);

    private void horarioDeManana() {
        configuracion.cambiarHorario(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
    }

    private void cita(String id, int hora, int minuto) {
        citas.guardar(new Cita(id, "SOL-" + id, "FICTICIO-001", "Radiografía", MANANA.atTime(hora, minuto), SALA,
                EstadoCita.ASIGNADA));
    }

    private static DatosSolicitudPrueba solicitud(String tipo) {
        return new DatosSolicitudPrueba(MEDICO, tipo, PrioridadSolicitud.URGENTE);
    }

    @Test
    @DisplayName("UC-EU-01: CdU12, un tipo dado de alta se puede listar")
    void altaSeLista() {
        configuracion.darDeAltaTipoPrueba("Densitometría", true);

        List<String> disponibles = cdu12.listarPruebasDisponibles();
        assertEquals("Densitometría", disponibles.get(disponibles.size() - 1));
    }

    @Test
    @DisplayName("UC-EU-02: CdU12, un tipo dado de alta se puede solicitar")
    void altaSeSolicita() {
        configuracion.darDeAltaTipoPrueba("Densitometría", true);

        SolicitudPrueba creada = cdu12.solicitar(PACIENTE, solicitud("Densitometría"));

        assertEquals("Densitometría", creada.tipoPrueba());
        assertEquals(Optional.of(creada), solicitudes.buscarPorId(creada.id()));
    }

    @Test
    @DisplayName("UC-EU-03: CdU12, un tipo desactivado no se lista ni se solicita")
    void desactivadoNoSeSolicita() {
        configuracion.modificarTipoPrueba("TAC", false, true);

        assertFalse(cdu12.listarPruebasDisponibles().contains("TAC"));
        assertThrows(DatosSolicitudInvalidosException.class, () -> cdu12.solicitar(PACIENTE, solicitud("TAC")));
    }

    @Test
    @DisplayName("UC-EU-04: CdU12, desactivar un tipo no afecta a sus solicitudes (SU-6)")
    void desactivarNoAfectaASolicitudes() {
        SolicitudPrueba antes = cdu12.solicitar(PACIENTE, solicitud("TAC"));

        configuracion.modificarTipoPrueba("TAC", false, true);

        SolicitudPrueba despues = solicitudes.buscarPorId(antes.id()).orElseThrow();
        assertEquals(antes, despues);
        assertEquals(EstadoSolicitud.PENDIENTE, despues.estado());
        assertEquals("TAC", despues.tipoPrueba());
    }

    @Test
    @DisplayName("UC-EU-05: CdU13, un tipo dado de alta existe y admite seguimiento")
    void cdu13Alta() {
        configuracion.darDeAltaTipoPrueba("Densitometría", true);

        assertTrue(cdu13.existe("Densitometría"));
        assertTrue(cdu13.admiteSeguimiento("Densitometría"));
    }

    @Test
    @DisplayName("UC-EU-06: CdU13, un tipo desactivado no se puede pedir")
    void cdu13Desactivado() {
        configuracion.modificarTipoPrueba("TAC", false, true);

        assertFalse(cdu13.existe("tac"));
        assertFalse(cdu13.admiteSeguimiento("TAC"));
    }

    @Test
    @DisplayName("UC-EU-07: CdU13, el catálogo por defecto conserva las marcas del simulado")
    void cdu13PorDefecto() {
        assertTrue(cdu13.existe("Radiografía"));
        assertFalse(cdu13.admiteSeguimiento("Radiografía"));
        assertTrue(cdu13.existe("Ecografía"));
        assertTrue(cdu13.admiteSeguimiento("Ecografía"));
    }

    @Test
    @DisplayName("UC-EU-08: CdU26, el horario configurado limita la reprogramación")
    void cdu26Horario() {
        cita("CITA-1", 11, 0);
        horarioDeManana();

        assertThrows(FueraDeHorarioException.class,
                () -> cdu26.reprogramar("CITA-1", MANANA.atTime(8, 30), "Petición del paciente"));
        assertThrows(FueraDeHorarioException.class,
                () -> cdu26.reprogramar("CITA-1", MANANA.atTime(13, 30), "Petición del paciente"));
        assertEquals(MANANA.atTime(13, 0),
                cdu26.reprogramar("CITA-1", MANANA.atTime(13, 0), "Petición del paciente").fechaHora());
    }

    @Test
    @DisplayName("UC-EU-09: CdU26, la duración configurada cuenta en el solape (SU-5)")
    void cdu26Solape() {
        cita("CITA-1", 12, 0);
        cita("CITA-2", 10, 30);
        horarioDeManana();

        assertThrows(HuecoOcupadoException.class,
                () -> cdu26.reprogramar("CITA-1", MANANA.atTime(10, 0), "Petición del paciente"));
    }

    @Test
    @DisplayName("UC-EU-10: CdU26, tras restablecer vuelve el horario por defecto")
    void cdu26Restablecer() {
        cita("CITA-1", 11, 0);
        horarioDeManana();
        configuracion.restablecerHorario();

        LocalDateTime temprano = MANANA.atTime(8, 30);
        assertEquals(temprano, cdu26.reprogramar("CITA-1", temprano, "Petición del paciente").fechaHora());
        LocalDateTime tarde = MANANA.atTime(19, 30);
        assertEquals(tarde, cdu26.reprogramar("CITA-1", tarde, "Petición del paciente").fechaHora());
    }

    @Test
    @DisplayName("UC-EU-11: CdU28, la franja sigue el horario y los tramos configurados")
    void cdu28Franja() {
        horarioDeManana();

        assertEquals(LocalTime.of(14, 0),
                cdu28.definirAgenda(MEDICO, MANANA, LocalTime.of(9, 0), LocalTime.of(14, 0), SALA).horaFin());
        assertThrows(FueraDeHorarioException.class,
                () -> cdu28.definirAgenda(MEDICO, MANANA, LocalTime.of(8, 0), LocalTime.of(10, 0), SALA));
        DatosAgendaInvalidosException e = assertThrows(DatosAgendaInvalidosException.class,
                () -> cdu28.definirAgenda(MEDICO, MANANA, LocalTime.of(9, 30), LocalTime.of(11, 0), SALA));
        assertTrue(e.getMessage().contains("tramos de 60 minutos"), e.getMessage());
    }

    @Test
    @DisplayName("UC-EU-12: CdU28, la duración configurada decide si una cita cabe en la agenda")
    void cdu28Contiene() {
        cita("CITA-1", 10, 30);
        cdu28.definirAgenda(MEDICO, MANANA, LocalTime.of(9, 0), LocalTime.of(11, 0), SALA);
        // Con el horario por defecto (30 minutos) la cita acaba a las 11:00 y cabe.
        assertEquals(1, cdu28.consultarAgenda(MEDICO, MANANA).citas().size());

        horarioDeManana();

        assertEquals(List.of(), cdu28.consultarAgenda(MEDICO, MANANA).citas());
    }

    @Test
    @DisplayName("UC-EU-13: CdU28, tras restablecer vuelve el horario por defecto")
    void cdu28Restablecer() {
        horarioDeManana();
        configuracion.restablecerHorario();

        assertEquals(LocalTime.of(8, 30),
                cdu28.definirAgenda(MEDICO, MANANA, LocalTime.of(8, 0), LocalTime.of(8, 30), SALA).horaFin());
    }
}
