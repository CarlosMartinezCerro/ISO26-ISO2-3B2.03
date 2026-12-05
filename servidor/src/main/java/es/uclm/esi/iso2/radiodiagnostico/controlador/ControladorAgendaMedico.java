package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaDia;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaEnConflictoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.FueraDeHorarioException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del servidor para el CdU28 · Gestionar agenda médico.
 * Convierte el texto de la petición (fecha y horas) y las excepciones del modelo en una respuesta con
 * el código HTTP que corresponde (D-021): 200, 400, 403, 404, 409 o 500.
 */
public class ControladorAgendaMedico {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoAgendaMedico resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int PROHIBIDO = 403;
    static final int NO_ENCONTRADO = 404;
    static final int CONFLICTO = 409;
    static final int ERROR_SERVIDOR = 500;

    static final String ERROR_INTERNO = "No se ha podido gestionar la agenda. Inténtelo de nuevo más tarde.";
    static final String FECHA_INCORRECTA = "La fecha debe tener el formato aaaa-mm-dd.";
    static final String HORA_INCORRECTA = "Las horas deben tener el formato HH:mm.";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ServicioAgendaMedico servicio;

    public ControladorAgendaMedico(ServicioAgendaMedico servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de agendas es obligatorio");
    }

    public Respuesta consultarAgenda(String dniMedico, String fecha) {
        return ejecutar(() -> {
            AgendaDia dia = servicio.consultarAgenda(dniMedico, fecha(fecha));
            AgendaMedico agenda = dia.agenda();
            return new ResultadoAgendaMedico(true, "Agenda de " + agenda.dniMedico() + " el "
                    + agenda.fecha().format(FECHA) + ": " + agenda.horaInicio() + "-" + agenda.horaFin()
                    + " en " + agenda.sala() + ", " + dia.citas().size() + " cita(s).", agenda, dia.citas());
        });
    }

    public Respuesta definirAgenda(String dniMedico, String fecha, DatosAgendaMedico datos) {
        return ejecutar(() -> {
            if (datos == null) {
                throw new DatosAgendaInvalidosException("Faltan los datos de la agenda.");
            }
            AgendaMedico agenda = servicio.definirAgenda(dniMedico, fecha(fecha), hora(datos.horaInicio()),
                    hora(datos.horaFin()), datos.sala());
            // Se devuelven también las citas que ya caen en la franja, para que el cliente las muestre.
            AgendaDia dia = servicio.consultarAgenda(agenda.dniMedico(), agenda.fecha());
            return new ResultadoAgendaMedico(true, "Agenda guardada: " + agenda.dniMedico() + " el "
                    + agenda.fecha().format(FECHA) + " de " + agenda.horaInicio() + " a " + agenda.horaFin()
                    + " en " + agenda.sala() + ".", agenda, dia.citas());
        });
    }

    public Respuesta cerrarAgenda(String dniMedico, String fecha) {
        return ejecutar(() -> {
            AgendaMedico agenda = servicio.cerrarAgenda(dniMedico, fecha(fecha));
            return new ResultadoAgendaMedico(true, "Agenda de " + agenda.dniMedico() + " del "
                    + agenda.fecha().format(FECHA) + " cerrada.", agenda, List.of());
        });
    }

    private static Respuesta ejecutar(Supplier<ResultadoAgendaMedico> operacion) {
        try {
            return new Respuesta(OK, operacion.get());
        } catch (DatosAgendaInvalidosException | FueraDeHorarioException e) {
            return error(PETICION_INCORRECTA, e.getMessage());
        } catch (UsuarioNoMedicoException e) {
            return error(PROHIBIDO, e.getMessage());
        } catch (AgendaNoEncontradaException e) {
            return error(NO_ENCONTRADO, e.getMessage());
        } catch (AgendaEnConflictoException e) {
            return error(CONFLICTO, e.getMessage());
        } catch (RuntimeException e) {
            // Fallo del repositorio u otro imprevisto: mensaje genérico, sin detalles internos
            // (como el PF-3 del CdU27).
            return error(ERROR_SERVIDOR, ERROR_INTERNO);
        }
    }

    private static Respuesta error(int codigo, String mensaje) {
        return new Respuesta(codigo, ResultadoAgendaMedico.error(mensaje));
    }

    private static LocalDate fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosAgendaInvalidosException("El campo fecha es obligatorio.");
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new DatosAgendaInvalidosException(FECHA_INCORRECTA);
        }
    }

    /** Solo se admite HH:mm: "9:00" o "09:00:30" se rechazan con un mensaje claro. */
    private static LocalTime hora(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosAgendaInvalidosException("Los campos horaInicio y horaFin son obligatorios.");
        }
        String limpio = texto.trim();
        if (!limpio.matches("\\d{2}:\\d{2}")) {
            throw new DatosAgendaInvalidosException(HORA_INCORRECTA);
        }
        try {
            return LocalTime.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new DatosAgendaInvalidosException(HORA_INCORRECTA);
        }
    }
}
