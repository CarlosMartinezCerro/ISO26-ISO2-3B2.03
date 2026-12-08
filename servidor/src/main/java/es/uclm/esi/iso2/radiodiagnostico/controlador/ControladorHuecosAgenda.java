package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosBloqueoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosHuecoInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoHueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoNoBloqueadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoOcupadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecoYaBloqueadoException;
import es.uclm.esi.iso2.radiodiagnostico.cita.HuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del servidor para el CdU31 · Gestionar huecos de agenda.
 * Convierte el texto de la petición (fecha y hora) y las excepciones del modelo en una respuesta con
 * el código HTTP que corresponde (D-026): 200, 400, 403, 404, 409 o 500.
 */
public class ControladorHuecosAgenda {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoHuecosAgenda resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int PROHIBIDO = 403;
    static final int NO_ENCONTRADO = 404;
    static final int CONFLICTO = 409;
    static final int ERROR_SERVIDOR = 500;

    static final String ERROR_INTERNO = "No se han podido gestionar los huecos. Inténtelo de nuevo más tarde.";
    static final String FECHA_INCORRECTA = "La fecha debe tener el formato aaaa-mm-dd.";
    static final String HORA_INCORRECTA = "La hora debe tener el formato HH:mm.";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ServicioHuecosAgenda servicio;

    public ControladorHuecosAgenda(ServicioHuecosAgenda servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de huecos es obligatorio");
    }

    public Respuesta consultarHuecos(String dniMedico, String fecha) {
        return ejecutar(() -> {
            HuecosAgenda huecos = servicio.consultarHuecos(dniMedico, fecha(fecha));
            return correcto(huecos, "Huecos de " + huecos.agenda().dniMedico() + " el "
                    + huecos.agenda().fecha().format(FECHA) + ": " + resumen(huecos.huecos()) + ".");
        });
    }

    public Respuesta bloquearHueco(String dniMedico, String fecha, String hora, DatosBloqueoHueco datos) {
        return ejecutar(() -> {
            if (datos == null) {
                throw new DatosHuecoInvalidosException("Faltan los datos del bloqueo.");
            }
            LocalDate dia = fecha(fecha);
            Hueco hueco = servicio.bloquearHueco(dniMedico, dia, hora(hora), datos.motivo());
            // Se devuelve la agenda entera para que el cliente refresque la tabla.
            return correcto(servicio.consultarHuecos(dniMedico, dia), "Hueco de las " + hueco.horaInicio()
                    + " bloqueado: " + hueco.motivo() + ".");
        });
    }

    public Respuesta desbloquearHueco(String dniMedico, String fecha, String hora) {
        return ejecutar(() -> {
            LocalDate dia = fecha(fecha);
            Hueco hueco = servicio.desbloquearHueco(dniMedico, dia, hora(hora));
            return correcto(servicio.consultarHuecos(dniMedico, dia), "Hueco de las " + hueco.horaInicio()
                    + " desbloqueado.");
        });
    }

    private static ResultadoHuecosAgenda correcto(HuecosAgenda huecos, String mensaje) {
        return new ResultadoHuecosAgenda(true, mensaje, huecos.agenda(), huecos.huecos());
    }

    /** "16 huecos (10 libres, 4 ocupados, 2 bloqueados)". */
    static String resumen(List<Hueco> huecos) {
        long libres = huecos.stream().filter(h -> h.estado() == EstadoHueco.LIBRE).count();
        long ocupados = huecos.stream().filter(h -> h.estado() == EstadoHueco.OCUPADO).count();
        return huecos.size() + " huecos (" + libres + " libres, " + ocupados + " ocupados, "
                + (huecos.size() - libres - ocupados) + " bloqueados)";
    }

    private static Respuesta ejecutar(Supplier<ResultadoHuecosAgenda> operacion) {
        try {
            return new Respuesta(OK, operacion.get());
        } catch (DatosHuecoInvalidosException e) {
            return error(PETICION_INCORRECTA, e.getMessage());
        } catch (UsuarioNoMedicoException e) {
            return error(PROHIBIDO, e.getMessage());
        } catch (AgendaNoEncontradaException e) {
            return error(NO_ENCONTRADO, e.getMessage());
        } catch (HuecoOcupadoException | HuecoYaBloqueadoException | HuecoNoBloqueadoException e) {
            return error(CONFLICTO, e.getMessage());
        } catch (RuntimeException e) {
            // Fallo del repositorio u otro imprevisto: mensaje genérico, sin detalles internos (como el CdU28).
            return error(ERROR_SERVIDOR, ERROR_INTERNO);
        }
    }

    private static Respuesta error(int codigo, String mensaje) {
        return new Respuesta(codigo, ResultadoHuecosAgenda.error(mensaje));
    }

    private static LocalDate fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosHuecoInvalidosException("El campo fecha es obligatorio.");
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new DatosHuecoInvalidosException(FECHA_INCORRECTA);
        }
    }

    /** Solo se admite HH:mm, como en el CdU28. */
    private static LocalTime hora(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosHuecoInvalidosException("El campo hora es obligatorio.");
        }
        String limpio = texto.trim();
        if (!limpio.matches("\\d{2}:\\d{2}")) {
            throw new DatosHuecoInvalidosException(HORA_INCORRECTA);
        }
        try {
            return LocalTime.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new DatosHuecoInvalidosException(HORA_INCORRECTA);
        }
    }
}
