package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioReprogramacionCitasImplTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** "Ahora" fijo para las pruebas: 16/11/2026 a las 10:00. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 16, 10, 0);
    private static final LocalDateTime FECHA_CITA = LocalDateTime.of(2026, 11, 18, 9, 30);
    private static final LocalDateTime NUEVA_FECHA = LocalDateTime.of(2026, 11, 20, 12, 0);
    private static final String ID = "CITA-SOL-001";
    private static final String MOTIVO = "Avería del equipo";

    private CitaRepositorioEnMemoria citas;
    private ServicioReprogramacionCitas servicio;

    @BeforeEach
    void crearServicio() {
        citas = new CitaRepositorioEnMemoria();
        citas.guardar(cita(ID, "SALA-RX-1", FECHA_CITA, EstadoCita.ASIGNADA));
        servicio = new ServicioReprogramacionCitasImpl(citas,
                Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA));
    }

    // Reprogramación correcta

    @Test
    void reprogramaLaCitaYLaGuarda() {
        Cita reprogramada = servicio.reprogramar(ID, NUEVA_FECHA, " " + MOTIVO + " ");

        assertEquals(new Cita(ID, "SOL-" + ID, "FICTICIO-001", "Radiografía", NUEVA_FECHA, "SALA-RX-1",
                EstadoCita.ASIGNADA, MOTIVO, 1), reprogramada);
        assertEquals(reprogramada, guardada());
    }

    @Test
    void unaCitaConfirmadaVuelveAAsignada() {
        citas.actualizar(cita(ID, "SALA-RX-1", FECHA_CITA, EstadoCita.CONFIRMADA));

        servicio.reprogramar(ID, NUEVA_FECHA, MOTIVO);

        assertEquals(EstadoCita.ASIGNADA, guardada().estado());
    }

    @Test
    void cadaReprogramacionIncrementaElContadorYGuardaElUltimoMotivo() {
        servicio.reprogramar(ID, NUEVA_FECHA, MOTIVO);
        servicio.reprogramar(ID, NUEVA_FECHA.plusDays(1), "Petición del paciente");

        assertEquals(2, guardada().numReprogramaciones());
        assertEquals("Petición del paciente", guardada().motivoCambio());
    }

    @Test
    void confirmarLaNuevaFechaConElCdU2NoPierdeElHistorial() {
        servicio.reprogramar(ID, NUEVA_FECHA, MOTIVO);

        // Mismo reloj fijo que el resto de la clase: el CdU2 rechaza las citas que ya han pasado.
        new ServicioConfirmacionCitasImpl(citas, Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA))
                .confirmarCita(ID, "FICTICIO-001");

        assertEquals(new Cita(ID, "SOL-" + ID, "FICTICIO-001", "Radiografía", NUEVA_FECHA, "SALA-RX-1",
                EstadoCita.CONFIRMADA, MOTIVO, 1), guardada());
    }

    @Test
    void sePuedeMoverDentroDelMismoDiaSinChocarConsigoMisma() {
        servicio.reprogramar(ID, FECHA_CITA.plusMinutes(15), MOTIVO);

        assertEquals(FECHA_CITA.plusMinutes(15), guardada().fechaHora());
    }

    // Datos

    @Test
    void rechazaMotivoVacioONulo() {
        assertDatoInvalido(ID, NUEVA_FECHA, " ", "motivo");
        assertDatoInvalido(ID, NUEVA_FECHA, null, "motivo");
    }

    @Test
    void elMotivoSeValidaAntesQueLaExistenciaDeLaCita() {
        assertDatoInvalido("CITA-SOL-999", NUEVA_FECHA, "", "motivo");
    }

    @Test
    void rechazaIdVacioONulo() {
        assertDatoInvalido(" ", NUEVA_FECHA, MOTIVO, "cita");
        assertDatoInvalido(null, NUEVA_FECHA, MOTIVO, "cita");
    }

    @Test
    void rechazaFechaNula() {
        assertDatoInvalido(ID, null, MOTIVO, "nuevaFechaHora");
    }

    @Test
    void rechazaCitaInexistente() {
        CitaNoEncontradaException error = assertThrows(CitaNoEncontradaException.class,
                () -> servicio.reprogramar("CITA-SOL-999", NUEVA_FECHA, MOTIVO));

        assertTrue(error.getMessage().contains("CITA-SOL-999"));
    }

    // Estado: EstadoCita aún no tiene CANCELADA ni REALIZADA (los añadirán otros casos de uso),
    // así que un mock hace de estado que no está en la lista blanca.

    @Test
    void rechazaCitaCancelada() {
        assertEstadoNoReprogramable("CANCELADA");
    }

    @Test
    void rechazaCitaRealizada() {
        assertEstadoNoReprogramable("REALIZADA");
    }

    // Fecha

    @Test
    void rechazaFechaPasada() {
        assertDatoInvalido(ID, AHORA.minusDays(1), MOTIVO, "futura");
    }

    @Test
    void rechazaFechaIgualAAhora() {
        assertDatoInvalido(ID, AHORA, MOTIVO, "futura");
    }

    @Test
    void rechazaLaMismaFecha() {
        assertDatoInvalido(ID, FECHA_CITA, MOTIVO, "distinta");
    }

    // Horario: de Cita.HORA_APERTURA (08:00) a Cita.HORA_CIERRE (20:00), con citas de Cita.DURACION (30 min)

    @Test
    void elHorarioYLaDuracionSonLosAcordados() {
        assertEquals(LocalTime.of(8, 0), Cita.HORA_APERTURA);
        assertEquals(LocalTime.of(20, 0), Cita.HORA_CIERRE);
        assertEquals(Duration.ofMinutes(30), Cita.DURACION);
    }

    @Test
    void rechazaEmpezarAntesDeLas8() {
        assertFueraDeHorario(dia(7, 59));
    }

    @Test
    void admiteEmpezarALas8() {
        assertEquals(dia(8, 0), servicio.reprogramar(ID, dia(8, 0), MOTIVO).fechaHora());
    }

    @Test
    void admiteTerminarJustoALas20() {
        assertEquals(dia(19, 30), servicio.reprogramar(ID, dia(19, 30), MOTIVO).fechaHora());
    }

    @Test
    void rechazaTerminarDespuesDeLas20() {
        assertFueraDeHorario(dia(19, 31));
        assertFueraDeHorario(dia(23, 45));
    }

    // Ocupación de la sala

    @Test
    void rechazaHuecoOcupadoEnLaMismaSala() {
        ocupar("SALA-RX-1", NUEVA_FECHA);

        assertHuecoOcupado(NUEVA_FECHA);
    }

    @Test
    void rechazaSolapesParciales() {
        ocupar("SALA-RX-1", NUEVA_FECHA);

        assertHuecoOcupado(NUEVA_FECHA.plusMinutes(29));
        assertHuecoOcupado(NUEVA_FECHA.minusMinutes(29));
    }

    @Test
    void admiteCitasConsecutivas() {
        ocupar("SALA-RX-1", NUEVA_FECHA);

        servicio.reprogramar(ID, NUEVA_FECHA.plusMinutes(30), MOTIVO);
        servicio.reprogramar(ID, NUEVA_FECHA.minusMinutes(30), MOTIVO);

        assertEquals(NUEVA_FECHA.minusMinutes(30), guardada().fechaHora());
    }

    @Test
    void otraSalaNoBloquea() {
        ocupar("SALA-RX-2", NUEVA_FECHA);

        assertEquals(NUEVA_FECHA, servicio.reprogramar(ID, NUEVA_FECHA, MOTIVO).fechaHora());
    }

    // Búsqueda

    @Test
    void buscaPorCodigoDeCita() {
        assertEquals(List.of(guardada()), servicio.buscarCitas(" " + ID + " "));
    }

    @Test
    void buscaPorDniAunqueSeEscribaEnMinusculas() {
        ocupar("SALA-RX-1", NUEVA_FECHA);

        assertEquals(2, servicio.buscarCitas("FICTICIO-001").size());
        assertEquals(2, servicio.buscarCitas("ficticio-001").size());
    }

    @Test
    void sinCoincidenciasOSinTextoDevuelveListaVacia() {
        assertEquals(List.of(), servicio.buscarCitas("FICTICIO-999"));
        assertEquals(List.of(), servicio.buscarCitas(" "));
        assertEquals(List.of(), servicio.buscarCitas(null));
    }

    @Test
    void elConstructorSinRelojFunciona() {
        LocalDateTime fecha = LocalDateTime.now().plusYears(1).withHour(12).withMinute(0);

        assertEquals(fecha, new ServicioReprogramacionCitasImpl(citas).reprogramar(ID, fecha, MOTIVO).fechaHora());
    }

    private void assertDatoInvalido(String idCita, LocalDateTime fecha, String motivo, String texto) {
        DatosReprogramacionInvalidosException error = assertThrows(DatosReprogramacionInvalidosException.class,
                () -> servicio.reprogramar(idCita, fecha, motivo));

        assertTrue(error.getMessage().contains(texto), error.getMessage());
        assertSinCambios();
    }

    private void assertFueraDeHorario(LocalDateTime fecha) {
        assertThrows(FueraDeHorarioException.class, () -> servicio.reprogramar(ID, fecha, MOTIVO));
        assertSinCambios();
    }

    private void assertHuecoOcupado(LocalDateTime fecha) {
        assertThrows(HuecoOcupadoException.class, () -> servicio.reprogramar(ID, fecha, MOTIVO));
        assertSinCambios();
    }

    private void assertEstadoNoReprogramable(String nombre) {
        EstadoCita estado = mock(EstadoCita.class);
        when(estado.toString()).thenReturn(nombre);
        Cita original = cita(ID, "SALA-RX-1", FECHA_CITA, estado);
        citas.actualizar(original);

        CitaNoReprogramableException error = assertThrows(CitaNoReprogramableException.class,
                () -> servicio.reprogramar(ID, NUEVA_FECHA, MOTIVO));

        assertTrue(error.getMessage().contains(nombre), error.getMessage());
        assertEquals(original, guardada());
    }

    private void assertSinCambios() {
        assertEquals(cita(ID, "SALA-RX-1", FECHA_CITA, EstadoCita.ASIGNADA), guardada());
    }

    private Cita guardada() {
        return citas.buscarPorId(ID).orElseThrow();
    }

    private void ocupar(String sala, LocalDateTime fecha) {
        citas.guardar(cita("CITA-SOL-002", sala, fecha, EstadoCita.ASIGNADA));
    }

    private static LocalDateTime dia(int hora, int minuto) {
        return LocalDateTime.of(2026, 11, 20, hora, minuto);
    }

    private static Cita cita(String id, String sala, LocalDateTime fecha, EstadoCita estado) {
        return new Cita(id, "SOL-" + id, "FICTICIO-001", "Radiografía", fecha, sala, estado);
    }
}
