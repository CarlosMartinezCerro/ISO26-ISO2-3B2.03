package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cancelacion;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosSistema;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU32, unidades SV (validación de las fechas), SO (ocupación), SE (espera) y SC (cancelaciones) de
 * {@link ServicioInformesOperativosImpl}, con los repositorios en memoria reales.
 * Diseño: docs/testing/CdU32-diseno-pruebas.md.
 */
@DisplayName("CdU32 · ServicioInformesOperativosImpl")
class ServicioInformesOperativosImplCdU32Test {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);
    private static final String DESDE = "2026-12-01";
    private static final String HASTA = "2026-12-31";

    private AgendaMedicoRepositorioEnMemoria agendas;
    private CitaRepositorioEnMemoria citas;
    private SolicitudRepositorioEnMemoria solicitudes;
    private CancelacionRepositorioEnMemoria cancelaciones;
    private ServicioInformesOperativosImpl servicio;
    private int siguiente;

    @BeforeEach
    void crearServicio() {
        agendas = new AgendaMedicoRepositorioEnMemoria();
        citas = new CitaRepositorioEnMemoria();
        solicitudes = new SolicitudRepositorioEnMemoria();
        cancelaciones = new CancelacionRepositorioEnMemoria();
        servicio = new ServicioInformesOperativosImpl(agendas, citas, solicitudes, cancelaciones);
        siguiente = 0;
    }

    @Nested
    @DisplayName("SV · Fechas del periodo (clases de equivalencia y valores límite)")
    class Validacion {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SV-EU-01 a SV-EU-09: each use")
        @CsvSource(delimiter = '|', value = {
                "SV-EU-01 | 2026-12-01 | 2026-12-31 | OK",
                "SV-EU-02 | ' 2026-12-01 ' | 2026-12-31 | OK",
                "SV-EU-03 | | 2026-12-31 | La fecha desde es obligatoria.",
                "SV-EU-04 | 2026-12-01 | | La fecha hasta es obligatoria.",
                "SV-EU-05 | '   ' | 2026-12-31 | La fecha desde es obligatoria.",
                "SV-EU-06 | 01/12/2026 | 2026-12-31 | La fecha desde no tiene el formato aaaa-mm-dd: 01/12/2026.",
                "SV-EU-07 | 2026-12-01 | 2026-02-30 | La fecha hasta no tiene el formato aaaa-mm-dd: 2026-02-30.",
                "SV-EU-08 | 2026-12-02 | 2026-12-01 | " + ServicioInformesOperativosImpl.DESDE_POSTERIOR,
                "SV-EU-09 | hoy | 2026-12-31 | La fecha desde no tiene el formato aaaa-mm-dd: hoy."})
        void fechas(String id, String desde, String hasta, String esperado) {
            comprobar(id, desde, hasta, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SV-VL-01 a SV-VL-05: valores límite del periodo (un día, 365, 366 y 367 días, al revés)")
        @CsvSource(delimiter = '|', value = {
                "SV-VL-01 | 2026-12-01 | 2026-12-01 | OK",
                "SV-VL-02 | 2026-01-01 | 2026-12-31 | OK",
                "SV-VL-03 | 2024-01-01 | 2024-12-31 | OK",
                "SV-VL-04 | 2024-01-01 | 2025-01-01 | " + ServicioInformesOperativosImpl.PERIODO_LARGO,
                "SV-VL-05 | 2026-12-01 | 2026-11-30 | " + ServicioInformesOperativosImpl.DESDE_POSTERIOR})
        void limites(String id, String desde, String hasta, String esperado) {
            comprobar(id, desde, hasta, esperado);
        }

        private void comprobar(String id, String desde, String hasta, String esperado) {
            if (esperado.equals("OK")) {
                InformeOperativo informe = servicio.generar(desde, hasta);
                assertEquals(LocalDate.parse(desde.trim()), informe.desde(), id);
                assertEquals(LocalDate.parse(hasta.trim()), informe.hasta(), id);
            } else {
                DatosInformeInvalidosException e = assertThrows(DatosInformeInvalidosException.class,
                        () -> servicio.generar(desde, hasta), id);
                assertEquals(esperado, e.getMessage(), id);
            }
        }

        @Test
        @DisplayName("SV-EU-10: sin repositorios no se puede crear el servicio")
        void constructor() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioInformesOperativosImpl(null, citas, solicitudes, cancelaciones));
            assertThrows(NullPointerException.class,
                    () -> new ServicioInformesOperativosImpl(agendas, null, solicitudes, cancelaciones));
            assertThrows(NullPointerException.class,
                    () -> new ServicioInformesOperativosImpl(agendas, citas, null, cancelaciones));
            assertThrows(NullPointerException.class,
                    () -> new ServicioInformesOperativosImpl(agendas, citas, solicitudes, null));
            assertThrows(NullPointerException.class,
                    () -> new ServicioInformesOperativosImpl(agendas, citas, solicitudes, cancelaciones, null));
        }
    }

    @Nested
    @DisplayName("SO · Ocupación de las agendas")
    class Ocupacion {

        @Test
        @DisplayName("SO-EU-01: sin agendas, 0 de 0 huecos y 0 % (sin dividir por cero)")
        void sinAgendas() {
            InformeOperativo informe = servicio.generar(DESDE, HASTA);

            assertTrue(informe.agendas().isEmpty());
            assertEquals(0, informe.huecos());
            assertEquals(0.0, informe.porcentajeOcupacion());
        }

        @Test
        @DisplayName("SO-EU-02: solo cuentan las citas no canceladas que caben en la franja y la sala de la agenda")
        void queCitasCuentan() {
            agenda("11111111H", DIA, "09:00", "11:00", "S1");
            cita(DIA.atTime(9, 0), "S1", EstadoCita.CONFIRMADA, null);    // cuenta
            cita(DIA.atTime(9, 30), "S1", EstadoCita.CANCELADA, null);    // cancelada
            cita(DIA.atTime(10, 0), "S2", EstadoCita.ASIGNADA, null);     // otra sala
            cita(DIA.atTime(10, 45), "S1", EstadoCita.ASIGNADA, null);    // termina a las 11:15
            cita(DIA.plusDays(1).atTime(9, 0), "S1", EstadoCita.ASIGNADA, null); // otro día

            OcupacionAgenda ocupacion = servicio.generar(DESDE, HASTA).agendas().get(0);

            assertEquals(new OcupacionAgenda("11111111H", DIA, "S1", LocalTime.of(9, 0), LocalTime.of(11, 0),
                    4, 1, 25.0), ocupacion);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SO-VL-01 a SO-VL-04: huecos de franjas que no son múltiplo de 30 minutos")
        @CsvSource({"SO-VL-01, 09:00, 09:29, 0", "SO-VL-02, 09:00, 09:30, 1", "SO-VL-03, 09:00, 10:15, 2",
                "SO-VL-04, 08:00, 20:00, 24"})
        void huecos(String id, String inicio, String fin, int huecos) {
            agenda("11111111H", DIA, inicio, fin, "S1");

            assertEquals(huecos, servicio.generar(DESDE, HASTA).agendas().get(0).huecos(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SO-VL-05 a SO-VL-08: redondeo del porcentaje a un decimal")
        @CsvSource({"SO-VL-05, 0, 0.0", "SO-VL-06, 1, 33.3", "SO-VL-07, 2, 66.7", "SO-VL-08, 3, 100.0"})
        void redondeo(String id, int ocupadas, double porcentaje) {
            agenda("11111111H", DIA, "09:00", "10:30", "S1");
            for (int i = 0; i < ocupadas; i++) {
                cita(DIA.atTime(9, 0).plusMinutes(30L * i), "S1", EstadoCita.ASIGNADA, null);
            }

            assertEquals(porcentaje, servicio.generar(DESDE, HASTA).porcentajeOcupacion(), id);
        }

        @Test
        @DisplayName("SO-EU-03: agendas del primer y último día sí; del día antes y del día después no")
        void limitesDelPeriodo() {
            agenda("A", DIA.minusDays(1), "09:00", "10:00", "S1");
            agenda("B", DIA, "09:00", "10:00", "S1");
            agenda("C", LocalDate.of(2026, 12, 31), "09:00", "10:00", "S1");
            agenda("D", LocalDate.of(2027, 1, 1), "09:00", "10:00", "S1");

            assertEquals(List.of("B", "C"),
                    servicio.generar(DESDE, HASTA).agendas().stream().map(OcupacionAgenda::dniMedico).toList());
        }

        @Test
        @DisplayName("SO-EU-04: orden por día, sala y médico; total de todas las agendas")
        void ordenYTotal() {
            agenda("B", DIA.plusDays(1), "09:00", "10:00", "S1");
            agenda("A", DIA, "09:00", "10:00", "s2");
            agenda("C", DIA, "10:00", "11:00", "S1");
            cita(DIA.atTime(9, 0), "S2", EstadoCita.REALIZADA, null);

            InformeOperativo informe = servicio.generar(DESDE, HASTA);

            assertEquals(List.of("C", "A", "B"), informe.agendas().stream().map(OcupacionAgenda::dniMedico).toList());
            assertEquals(6, informe.huecos());
            assertEquals(1, informe.huecosOcupados());
            assertEquals(16.7, informe.porcentajeOcupacion());
        }

        @Test
        @DisplayName("SO-EU-05: con citas de 20 minutos configuradas (CdU33) la franja tiene más huecos")
        void duracionConfigurada() {
            ParametrosSistema veinteMinutos = new ParametrosSistema() {
                @Override
                public HorarioCitacion horario() {
                    return new HorarioCitacion(LocalTime.of(8, 0), LocalTime.of(20, 0), 20);
                }

                @Override
                public List<TipoPrueba> tiposPrueba() {
                    return TipoPrueba.POR_DEFECTO;
                }
            };
            agenda("11111111H", DIA, "09:00", "10:00", "S1");
            cita(DIA.atTime(9, 0), "S1", EstadoCita.ASIGNADA, null);
            cita(DIA.atTime(9, 40), "S1", EstadoCita.ASIGNADA, null);

            OcupacionAgenda ocupacion = new ServicioInformesOperativosImpl(agendas, citas, solicitudes, cancelaciones,
                    veinteMinutos).generar(DESDE, HASTA).agendas().get(0);

            assertEquals(3, ocupacion.huecos());
            assertEquals(2, ocupacion.ocupados());
            assertEquals(66.7, ocupacion.porcentaje());
        }

        @Test
        @DisplayName("SO-CE-01: aunque haya dos citas a la misma hora (dato erróneo) no pasa del 100 %")
        void nuncaMasDelCien() {
            agenda("11111111H", DIA, "09:00", "09:30", "S1");
            cita(DIA.atTime(9, 0), "S1", EstadoCita.ASIGNADA, null);
            cita(DIA.atTime(9, 0), "S1", EstadoCita.CONFIRMADA, null);

            OcupacionAgenda ocupacion = servicio.generar(DESDE, HASTA).agendas().get(0);

            assertEquals(1, ocupacion.ocupados());
            assertEquals(100.0, ocupacion.porcentaje());
        }
    }

    @Nested
    @DisplayName("SE · Tiempos de espera")
    class Espera {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SE-PC-01 a SE-PC-20: estado de la cita × solicitud (producto cartesiano)")
        @CsvSource({
                "SE-PC-01, ASIGNADA, ANTES", "SE-PC-02, ASIGNADA, MISMO_DIA", "SE-PC-03, ASIGNADA, DESPUES",
                "SE-PC-04, ASIGNADA, SIN_FECHA", "SE-PC-05, ASIGNADA, NO_EXISTE",
                "SE-PC-06, CONFIRMADA, ANTES", "SE-PC-07, CONFIRMADA, MISMO_DIA", "SE-PC-08, CONFIRMADA, DESPUES",
                "SE-PC-09, CONFIRMADA, SIN_FECHA", "SE-PC-10, CONFIRMADA, NO_EXISTE",
                "SE-PC-11, REALIZADA, ANTES", "SE-PC-12, REALIZADA, MISMO_DIA", "SE-PC-13, REALIZADA, DESPUES",
                "SE-PC-14, REALIZADA, SIN_FECHA", "SE-PC-15, REALIZADA, NO_EXISTE",
                "SE-PC-16, CANCELADA, ANTES", "SE-PC-17, CANCELADA, MISMO_DIA", "SE-PC-18, CANCELADA, DESPUES",
                "SE-PC-19, CANCELADA, SIN_FECHA", "SE-PC-20, CANCELADA, NO_EXISTE"})
        void estadoPorSolicitud(String id, EstadoCita estado, String solicitud) {
            LocalDateTime diaCita = DIA.atTime(9, 0);
            LocalDateTime fechaSolicitud = switch (solicitud) {
                case "ANTES" -> diaCita.minusDays(10).withHour(18);
                case "MISMO_DIA" -> diaCita.withHour(8);
                case "DESPUES" -> diaCita.plusDays(3);
                default -> null;
            };
            String idSolicitud = "s1";
            if (!solicitud.equals("NO_EXISTE")) {
                solicitudes.guardar(new SolicitudPrueba(idSolicitud, "12345678Z", "11111111H", "RX",
                        PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA, fechaSolicitud));
            }
            citas.guardar(new Cita("c1", idSolicitud, "12345678Z", "RX", diaCita, "S1", estado));

            TiempoEspera espera = servicio.generar(DESDE, HASTA).espera();

            if (estado == EstadoCita.CANCELADA) {
                assertEquals(new TiempoEspera(0, 0, 0, 0, 0), espera, id);
            } else if (fechaSolicitud == null) {
                assertEquals(new TiempoEspera(0, 1, 0, 0, 0), espera, id);
            } else {
                long dias = solicitud.equals("ANTES") ? 10 : 0;
                assertEquals(new TiempoEspera(1, 0, dias, dias, dias), espera, id);
            }
        }

        @Test
        @DisplayName("SE-EU-01: media con un decimal, mínimo y máximo de varias citas")
        void variasCitas() {
            cita(DIA.atTime(9, 0), "S1", EstadoCita.ASIGNADA, DIA.minusDays(2).atStartOfDay());
            cita(DIA.atTime(9, 30), "S1", EstadoCita.CONFIRMADA, DIA.minusDays(5).atStartOfDay());
            cita(DIA.atTime(10, 0), "S1", EstadoCita.REALIZADA, DIA.minusDays(6).atStartOfDay());

            assertEquals(new TiempoEspera(3, 0, 4.3, 2, 6), servicio.generar(DESDE, HASTA).espera());
        }

        @Test
        @DisplayName("SE-EU-02: sin citas en el periodo, todo a 0")
        void sinCitas() {
            assertEquals(new TiempoEspera(0, 0, 0, 0, 0), servicio.generar(DESDE, HASTA).espera());
        }

        @Test
        @DisplayName("SE-MC-01: cita sin solicitud asociada (id null) cuenta como sin fecha")
        void citaSinIdSolicitud() {
            citas.guardar(new Cita("c1", null, "12345678Z", "RX", DIA.atTime(9, 0), "S1", EstadoCita.ASIGNADA));

            assertEquals(new TiempoEspera(0, 1, 0, 0, 0), servicio.generar(DESDE, HASTA).espera());
        }

        @Test
        @DisplayName("SE-MC-02: cita sin fecha (dato erróneo de otro repositorio) cuenta como sin fecha")
        void citaSinFecha() {
            CitaRepositorio repositorio = mock(CitaRepositorio.class);
            when(repositorio.buscarEntreFechas(any(), any())).thenReturn(
                    List.of(new Cita("c1", "s1", "12345678Z", "RX", null, "S1", EstadoCita.ASIGNADA)));
            solicitudes.guardar(new SolicitudPrueba("s1", "12345678Z", "11111111H", "RX",
                    PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA, DIA.atStartOfDay()));

            TiempoEspera espera = new ServicioInformesOperativosImpl(agendas, repositorio, solicitudes, cancelaciones)
                    .generar(DESDE, HASTA).espera();

            assertEquals(new TiempoEspera(0, 1, 0, 0, 0), espera);
        }
    }

    @Nested
    @DisplayName("SC · Cancelaciones")
    class Cancelaciones {

        @Test
        @DisplayName("SC-EU-01: sin citas, 0 de 0 y 0 % (sin dividir por cero)")
        void sinCitas() {
            InformeOperativo informe = servicio.generar(DESDE, HASTA);

            assertEquals(0, informe.citas());
            assertEquals(0, informe.cancelaciones());
            assertEquals(0.0, informe.porcentajeCancelaciones());
            assertTrue(informe.motivos().isEmpty());
        }

        @Test
        @DisplayName("SC-EU-02: canceladas sobre el total de citas del periodo, de cualquier estado")
        void porcentaje() {
            cita(DIA.atTime(9, 0), "S1", EstadoCita.CANCELADA, null);
            cita(DIA.atTime(9, 30), "S1", EstadoCita.ASIGNADA, null);
            cita(DIA.atTime(10, 0), "S1", EstadoCita.REALIZADA, null);

            InformeOperativo informe = servicio.generar(DESDE, HASTA);

            assertEquals(3, informe.citas());
            assertEquals(1, informe.cancelaciones());
            assertEquals(33.3, informe.porcentajeCancelaciones());
        }

        @Test
        @DisplayName("SC-EU-03: motivos agrupados sin espacios de los extremos, vacíos como «Sin motivo», "
                + "de más a menos veces y, si empatan, por orden alfabético")
        void motivos() {
            cancelar(DIA, " Paciente enfermo ");
            cancelar(DIA, "Paciente enfermo");
            cancelar(DIA, null);
            cancelar(DIA, "   ");
            cancelar(DIA, "Avería del equipo");
            cancelar(DIA, "Cambio de médico");

            assertEquals(List.of(new MotivoCancelacion("Paciente enfermo", 2),
                    new MotivoCancelacion(ServicioInformesOperativosImpl.SIN_MOTIVO, 2),
                    new MotivoCancelacion("Avería del equipo", 1),
                    new MotivoCancelacion("Cambio de médico", 1)),
                    servicio.generar(DESDE, HASTA).motivos());
        }

        @Test
        @DisplayName("SC-VL-01: cuentan las cancelaciones de citas del primer y último día, no las de fuera")
        void limitesDelPeriodo() {
            cancelar(DIA.minusDays(1), "Antes");
            cancelar(DIA, "Primer día");
            cancelar(LocalDate.of(2026, 12, 31), "Último día");
            cancelar(LocalDate.of(2027, 1, 1), "Después");

            assertEquals(List.of("Primer día", "Último día"),
                    servicio.generar(DESDE, HASTA).motivos().stream().map(MotivoCancelacion::motivo).sorted().toList());
        }

        @Test
        @DisplayName("SC-CE-01: una cancelación sin cita o sin fecha se ignora")
        void cancelacionIncompleta() {
            cancelaciones.guardar(new Cancelacion(null, "Sin cita", DIA.atStartOfDay()));
            cancelaciones.guardar(new Cancelacion(
                    new Cita("cx", "sx", "12345678Z", "RX", null, "S1", EstadoCita.CANCELADA), "Sin fecha",
                    DIA.atStartOfDay()));

            assertTrue(servicio.generar(DESDE, HASTA).motivos().isEmpty());
        }

        @Test
        @DisplayName("SC-CE-02: generar el informe no cambia ningún dato")
        void soloLee() {
            agenda("11111111H", DIA, "09:00", "10:00", "S1");
            cita(DIA.atTime(9, 0), "S1", EstadoCita.ASIGNADA, DIA.minusDays(3).atStartOfDay());
            cancelar(DIA, "Motivo");

            servicio.generar(DESDE, HASTA);
            servicio.generar(DESDE, HASTA);

            assertEquals(2, citas.contar());
            assertEquals(1, cancelaciones.buscarTodas().size());
            assertEquals(1, agendas.buscarPorFecha(DIA).size());
            assertEquals(servicio.generar(DESDE, HASTA), servicio.generar(DESDE, HASTA));
        }
    }

    // ---------------------------------------------------------------------------------------------

    private void agenda(String dni, LocalDate dia, String inicio, String fin, String sala) {
        agendas.guardar(new AgendaMedico(dni, dia, LocalTime.parse(inicio), LocalTime.parse(fin), sala));
    }

    /** Guarda una cita y, si se indica la fecha de la solicitud, también su solicitud. */
    private Cita cita(LocalDateTime fechaHora, String sala, EstadoCita estado, LocalDateTime fechaSolicitud) {
        siguiente++;
        String idSolicitud = "s" + siguiente;
        if (fechaSolicitud != null) {
            solicitudes.guardar(new SolicitudPrueba(idSolicitud, "12345678Z", "11111111H", "RX",
                    PrioridadSolicitud.ORDINARIO, EstadoSolicitud.CITADA, fechaSolicitud));
        }
        Cita cita = new Cita("c" + siguiente, idSolicitud, "12345678Z", "RX", fechaHora, sala, estado);
        citas.guardar(cita);
        return cita;
    }

    private void cancelar(LocalDate dia, String motivo) {
        Cita cita = cita(dia.atTime(9, 0), "S1", EstadoCita.CANCELADA, null);
        cancelaciones.guardar(new Cancelacion(cita, motivo, dia.minusDays(1).atStartOfDay()));
    }
}
