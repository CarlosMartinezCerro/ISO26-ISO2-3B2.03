package es.uclm.esi.iso2.radiodiagnostico.cita;

import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.PeriodicidadSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UnidadPeriodicidad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Traduce los códigos de los apartados 4.1 y 4.2 de docs/testing/CdU14-diseno-pruebas.md
 * (por ejemplo {@code "D1 E1 R1"} o {@code "F1 T1 C1"}) a valores de prueba. Todos los datos son
 * ficticios (RGPD). Los resultados esperados están escritos a mano a partir de las tablas del diseño:
 * no se calculan con el código que se prueba.
 */
final class CasoConsultaEstado {

    private static final String NULO = null;
    private static final String[] DNI = {"00000001R", " 00000001R ", "00000001r", "00000002W", NULO, "", " ",
            "\u0001", "12345678Z"};
    private static final EstadoSolicitud[] ESTADO = {null, EstadoSolicitud.PENDIENTE, EstadoSolicitud.CITADA,
            EstadoSolicitud.CANCELADA};
    private static final LocalDate[] DESDE = {LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), null,
            LocalDate.MIN, LocalDate.MAX};
    private static final LocalDate[] HASTA = {LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 31), null, LocalDate.MIN, LocalDate.MAX};

    /** Repeticiones que puede devolver SS, tal como deben salir (tabla del apartado 4.1). */
    static final Map<String, SolicitudMedico> SOLICITUDES = Map.of(
            "REP-1-1", resumen("REP-1-1", "SEG-1", "FICTICIO-001", "Ecografía", PrioridadSolicitud.ORDINARIO,
                    LocalDate.of(2026, 12, 15), EstadoSolicitud.PENDIENTE),
            "REP-1-2", resumen("REP-1-2", "SEG-1", "FICTICIO-001", "Ecografía", PrioridadSolicitud.ORDINARIO,
                    LocalDate.of(2026, 11, 20), EstadoSolicitud.CITADA),
            "REP-2-1", resumen("REP-2-1", "SEG-2", "FICTICIO-002", "Resonancia", PrioridadSolicitud.URGENTE,
                    LocalDate.of(2026, 12, 15), EstadoSolicitud.PENDIENTE),
            "REP-3-1", resumen("REP-3-1", "SEG-3", "FICTICIO-003", "TAC", PrioridadSolicitud.PREFERENTE,
                    LocalDate.of(2026, 12, 10), EstadoSolicitud.CITADA));

    /** Citas de C1 (tabla del apartado 4.2). */
    static final Map<String, Cita> CITAS = Map.of(
            "A1", cita("A1", LocalDateTime.of(2026, 11, 30, 23, 59), "SALA-RX-1", EstadoCita.CONFIRMADA),
            "A2", cita("A2", LocalDateTime.of(2026, 12, 1, 8, 0), "SALA-RX-1", EstadoCita.ASIGNADA),
            "A3", cita("A3", LocalDateTime.of(2026, 12, 1, 10, 0), "SALA-RX-1", EstadoCita.CANCELADA),
            "A4", cita("A4", LocalDateTime.of(2026, 12, 1, 11, 0), "SALA-RX-1", EstadoCita.REALIZADA),
            "A5", cita("A5", LocalDateTime.of(2026, 12, 1, 19, 30), "SALA-RX-2", EstadoCita.CONFIRMADA),
            "A6", cita("A6", LocalDateTime.of(2026, 12, 2, 0, 0), "SALA-RX-1", EstadoCita.ASIGNADA),
            "A7", cita("A7", LocalDateTime.of(2026, 12, 31, 23, 59), "SALA-RX-1", EstadoCita.CONFIRMADA),
            "A8", cita("A8", LocalDateTime.of(2027, 1, 1, 0, 0), "SALA-RX-1", EstadoCita.ASIGNADA));

    private final Map<Character, Integer> codigos = new HashMap<>();
    final Seguimientos seguimientos;
    final SolicitudRepositorioEnMemoria diagnosticas = new SolicitudRepositorioEnMemoria();
    final Citas citas;

    CasoConsultaEstado(String texto) {
        for (String codigo : texto.trim().split(" ")) {
            codigos.put(codigo.charAt(0), Integer.parseInt(codigo.substring(1)) - 1);
        }
        seguimientos = new Seguimientos(codigos.containsKey('R') ? valor('R') : 0);
        citas = new Citas(codigos.containsKey('C') ? valor('C') : 0);
    }

    String dniMedico() {
        return DNI[valor('D')];
    }

    EstadoSolicitud estado() {
        return ESTADO[valor('E')];
    }

    LocalDate desde() {
        return DESDE[valor('F')];
    }

    LocalDate hasta() {
        return HASTA[valor('T')];
    }

    /** {@code "[A, B]"} → {@code [A, B]}; {@code "[]"} → lista vacía. */
    static List<String> ids(String lista) {
        String contenido = lista.trim().substring(1, lista.trim().length() - 1);
        return contenido.isEmpty() ? List.of() : Arrays.asList(contenido.split(", "));
    }

    private int valor(char variable) {
        return codigos.get(variable);
    }

    private static SolicitudMedico resumen(String id, String idSeguimiento, String paciente, String prueba,
                                           PrioridadSolicitud prioridad, LocalDate fecha, EstadoSolicitud estado) {
        return new SolicitudMedico(id, SolicitudMedico.SEGUIMIENTO, paciente, prueba, prioridad, fecha,
                idSeguimiento, estado);
    }

    private static Cita cita(String id, LocalDateTime fechaHora, String sala, EstadoCita estado) {
        return new Cita(id, "SOL-" + id, "FICTICIO-00" + id.charAt(1), "Radiografía", fechaHora, sala, estado);
    }

    private static SolicitudSeguimiento seguimiento(String id, String medico, String paciente, String prueba,
                                                    PrioridadSolicitud prioridad,
                                                    List<RepeticionSeguimiento> repeticiones) {
        return new SolicitudSeguimiento(id, paciente, medico, prueba, "Control ficticio", "Justificación ficticia",
                prioridad, new PeriodicidadSeguimiento(1, UnidadPeriodicidad.MESES), LocalDate.of(2026, 11, 1),
                repeticiones.size(), null, repeticiones);
    }

    private static RepeticionSeguimiento repeticion(String id, String seguimiento, int numero, LocalDate fecha,
                                                    EstadoRepeticionSeguimiento estado) {
        return new RepeticionSeguimiento(id, seguimiento, numero, fecha, estado);
    }

    /** R1 (con solicitudes), R2 (vacío) o R3 (falla); cuenta las consultas y las escrituras. */
    static final class Seguimientos extends SolicitudSeguimientoRepositorioEnMemoria {
        private final boolean falla;
        private boolean preparado;
        int consultas;
        int escrituras;

        Seguimientos(int estado) {
            falla = estado == 2;
            if (estado == 0) {
                guardar(seguimiento("SEG-1", "00000001R", "FICTICIO-001", "Ecografía", PrioridadSolicitud.ORDINARIO,
                        List.of(repeticion("REP-1-1", "SEG-1", 2, LocalDate.of(2026, 12, 15),
                                        EstadoRepeticionSeguimiento.PENDIENTE_CITA),
                                repeticion("REP-1-2", "SEG-1", 1, LocalDate.of(2026, 11, 20),
                                        EstadoRepeticionSeguimiento.CITADA))));
                guardar(seguimiento("SEG-2", "00000001R", "FICTICIO-002", "Resonancia", PrioridadSolicitud.URGENTE,
                        List.of(repeticion("REP-2-1", "SEG-2", 1, LocalDate.of(2026, 12, 15),
                                EstadoRepeticionSeguimiento.PENDIENTE_CITA))));
                guardar(seguimiento("SEG-3", "00000002W", "FICTICIO-003", "TAC", PrioridadSolicitud.PREFERENTE,
                        List.of(repeticion("REP-3-1", "SEG-3", 1, LocalDate.of(2026, 12, 10),
                                EstadoRepeticionSeguimiento.CITADA))));
            }
            preparado = true;
        }

        @Override
        public void guardar(SolicitudSeguimiento solicitud) {
            if (preparado) {
                escrituras++;
            }
            super.guardar(solicitud);
        }

        @Override
        public List<SolicitudSeguimiento> buscarPorMedico(String dniMedico) {
            consultas++;
            if (falla) {
                throw new IllegalStateException("No se pudieron buscar las solicitudes.");
            }
            return super.buscarPorMedico(dniMedico);
        }
    }

    /** C1 (con las citas de la tabla), C2 (vacío) o C3 (falla); cuenta las consultas y las escrituras. */
    static final class Citas extends CitaRepositorioEnMemoria {
        private final boolean falla;
        private boolean preparado;
        int consultas;
        int escrituras;

        Citas(int estado) {
            falla = estado == 2;
            if (estado == 0) {
                // Desordenadas a propósito: el orden del resultado lo decide el servicio.
                for (String id : List.of("A6", "A2", "A1", "A3", "A5", "A4", "A8", "A7")) {
                    guardar(CITAS.get(id));
                }
            }
            preparado = true;
        }

        @Override
        public void guardar(Cita cita) {
            if (preparado) {
                escrituras++;
            }
            super.guardar(cita);
        }

        @Override
        public void actualizar(Cita cita) {
            escrituras++;
            super.actualizar(cita);
        }

        @Override
        public List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta) {
            consultas++;
            if (falla) {
                throw new IllegalStateException("No se pudieron buscar las citas entre las fechas.");
            }
            return super.buscarEntreFechas(desde, hasta);
        }
    }
}
