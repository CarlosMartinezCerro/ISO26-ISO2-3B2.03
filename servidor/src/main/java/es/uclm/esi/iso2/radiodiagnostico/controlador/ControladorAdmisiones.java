package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import es.uclm.esi.iso2.radiodiagnostico.admision.AdmisionYaRegistradaException;
import es.uclm.esi.iso2.radiodiagnostico.admision.CitaNoAdmisibleException;
import es.uclm.esi.iso2.radiodiagnostico.admision.DatosAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.DatosAdmisionInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.admision.ResultadoAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.ServicioAdmision;
import es.uclm.esi.iso2.radiodiagnostico.admision.SistemaAdmisionNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del servidor para el CdU37 · Registrar admisión.
 * Convierte el texto de la petición y las excepciones del modelo en una respuesta con el código HTTP
 * que corresponde (D-030): 200, 400, 404, 409, 500 o 503.
 */
public class ControladorAdmisiones {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoAdmision resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int NO_ENCONTRADO = 404;
    static final int CONFLICTO = 409;
    static final int ERROR_SERVIDOR = 500;
    static final int NO_DISPONIBLE = 503;

    static final String ERROR_INTERNO = "No se ha podido registrar la admisión. Inténtelo de nuevo más tarde.";
    static final String FECHA_INCORRECTA = "La fecha debe tener el formato aaaa-mm-dd.";

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final ServicioAdmision servicio;

    public ControladorAdmisiones(ServicioAdmision servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de admisión es obligatorio");
    }

    public Respuesta registrarAdmision(DatosAdmision datos) {
        return ejecutar(() -> {
            if (datos == null) {
                throw new DatosAdmisionInvalidosException("Faltan los datos de la admisión.");
            }
            Admision admision = servicio.registrarAdmision(datos.idCita(), datos.dniPaciente());
            return new ResultadoAdmision(true, "Admisión registrada: " + admision.dniPaciente() + " para la cita "
                    + admision.idCita() + " de las " + admision.fechaHoraCita().format(HORA) + " en "
                    + admision.sala() + ". Número de episodio: " + admision.numeroEpisodio() + ".",
                    admision, List.of());
        });
    }

    public Respuesta consultarAdmisiones(String fecha) {
        return ejecutar(() -> {
            LocalDate dia = fecha(fecha);
            List<Admision> lista = servicio.consultarAdmisiones(dia);
            String mensaje = lista.size() == 1
                    ? "1 admisión el " + dia.format(FECHA) + "."
                    : lista.size() + " admisiones el " + dia.format(FECHA) + ".";
            return new ResultadoAdmision(true, mensaje, null, lista);
        });
    }

    private static Respuesta ejecutar(Supplier<ResultadoAdmision> operacion) {
        try {
            return new Respuesta(OK, operacion.get());
        } catch (DatosAdmisionInvalidosException e) {
            return error(PETICION_INCORRECTA, e.getMessage());
        } catch (PacienteNoEncontradoException | CitaNoEncontradaException e) {
            return error(NO_ENCONTRADO, e.getMessage());
        } catch (CitaNoAdmisibleException | AdmisionYaRegistradaException e) {
            return error(CONFLICTO, e.getMessage());
        } catch (SistemaAdmisionNoDisponibleException e) {
            return error(NO_DISPONIBLE, e.getMessage());
        } catch (RuntimeException e) {
            // Fallo del repositorio u otro imprevisto: mensaje genérico, sin detalles internos (como el CdU28).
            return error(ERROR_SERVIDOR, ERROR_INTERNO);
        }
    }

    private static Respuesta error(int codigo, String mensaje) {
        return new Respuesta(codigo, ResultadoAdmision.error(mensaje));
    }

    private static LocalDate fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new DatosAdmisionInvalidosException("El campo fecha es obligatorio.");
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new DatosAdmisionInvalidosException(FECHA_INCORRECTA);
        }
    }
}
