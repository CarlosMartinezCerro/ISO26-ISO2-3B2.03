package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informe.DniPacienteInvalidoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.PruebaHistorica;
import es.uclm.esi.iso2.radiodiagnostico.informe.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioHistorialPruebas;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU10 · Consultar pruebas históricas.
 */
public class ControladorHistorialPruebas {

    /** Mensaje para el usuario si falla la base de datos; no muestra detalles internos (SUP-3). */
    static final String ERROR_INTERNO =
            "No se ha podido consultar el historial de pruebas. Inténtelo de nuevo más tarde.";

    private final ServicioHistorialPruebas servicio;

    public ControladorHistorialPruebas(ServicioHistorialPruebas servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de historial es obligatorio");
    }

    public ResultadoHistorialPruebas consultarPruebasHistoricas(String dniPaciente) {
        try {
            List<PruebaHistorica> pruebas = servicio.consultarPruebasHistoricas(dniPaciente);
            String mensaje;
            if (pruebas.isEmpty()) {
                // PF-3 (SUP-4): sin DNI no se pone en el mensaje.
                mensaje = (dniPaciente == null ? "El paciente" : "El paciente " + dniPaciente.trim())
                        + " no tiene pruebas históricas registradas.";
            } else if (pruebas.size() == 1) {
                // PF-1: singular con una sola prueba.
                mensaje = "Se ha encontrado 1 prueba histórica.";
            } else {
                mensaje = "Se han encontrado " + pruebas.size() + " pruebas históricas.";
            }
            return new ResultadoHistorialPruebas(true, mensaje, pruebas);
        } catch (DniPacienteInvalidoException e) {
            return new ResultadoHistorialPruebas(false, e.getMessage(), List.of());
        } catch (IllegalStateException e) {
            // PF-2 (SUP-3): fallo de la base de datos, sin mostrar sus detalles al usuario.
            return new ResultadoHistorialPruebas(false, ERROR_INTERNO, List.of());
        }
    }
}