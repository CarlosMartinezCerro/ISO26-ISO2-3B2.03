package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidenciaInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ResultadoIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ServicioIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del servidor para el CdU8 · Comunicar incidencia. Convierte el resultado y las
 * excepciones del modelo en el código HTTP que corresponde (D-023): 200, 400, 404 o 500.
 */
public class ControladorIncidencias {

    /** Respuesta del controlador: el código HTTP y el cuerpo. No depende de Javalin para poder probarla sola. */
    public record Respuesta(int codigo, ResultadoIncidencias resultado) {
    }

    static final int OK = 200;
    static final int PETICION_INCORRECTA = 400;
    static final int NO_ENCONTRADO = 404;
    static final int ERROR_SERVIDOR = 500;

    static final String ERROR_INTERNO = "No se ha podido atender la incidencia. Inténtelo de nuevo más tarde.";

    private final ServicioIncidencias servicio;

    public ControladorIncidencias(ServicioIncidencias servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de incidencias es obligatorio");
    }

    public Respuesta comunicarIncidencia(String dniPaciente, DatosIncidencia datos) {
        return ejecutar(() -> {
            if (datos == null) {
                throw new DatosIncidenciaInvalidosException("Faltan los datos de la incidencia.");
            }
            Incidencia incidencia = servicio.comunicarIncidencia(dniPaciente, datos.tipo(), datos.descripcion(),
                    datos.idCita());
            return new ResultadoIncidencias(true, "Incidencia " + incidencia.id()
                    + " registrada. El personal del servicio la revisará.", List.of(incidencia));
        });
    }

    public Respuesta consultarIncidencias(String dniPaciente) {
        return ejecutar(() -> {
            List<Incidencia> lista = servicio.consultarIncidencias(dniPaciente);
            String mensaje = lista.isEmpty() ? "No ha comunicado ninguna incidencia."
                    : "Tiene " + lista.size() + " incidencia(s).";
            return new ResultadoIncidencias(true, mensaje, lista);
        });
    }

    private static Respuesta ejecutar(Supplier<ResultadoIncidencias> operacion) {
        try {
            return new Respuesta(OK, operacion.get());
        } catch (DatosIncidenciaInvalidosException e) {
            return error(PETICION_INCORRECTA, e.getMessage());
        } catch (PacienteNoEncontradoException | CitaNoEncontradaException e) {
            return error(NO_ENCONTRADO, e.getMessage());
        } catch (RuntimeException e) {
            // Fallo del repositorio u otro imprevisto: mensaje genérico, sin detalles internos (como en el CdU27).
            return error(ERROR_SERVIDOR, ERROR_INTERNO);
        }
    }

    private static Respuesta error(int codigo, String mensaje) {
        return new Respuesta(codigo, ResultadoIncidencias.error(mensaje));
    }
}
