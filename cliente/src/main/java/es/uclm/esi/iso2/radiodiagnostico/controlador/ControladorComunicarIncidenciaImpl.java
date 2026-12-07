package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.ClienteIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ResultadoIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaComunicarIncidencia;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public class ControladorComunicarIncidenciaImpl implements ControladorComunicarIncidencia {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DATOS_INCOMPLETOS = "Indique su DNI, el tipo de incidencia y la descripción.";
    static final String MENSAJE_SIN_DNI = "Indique su DNI para ver sus incidencias.";

    private final VistaComunicarIncidencia vista;
    private final ClienteIncidencias cliente;

    public ControladorComunicarIncidenciaImpl(VistaComunicarIncidencia vista, ClienteIncidencias cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void comunicarIncidencia() {
        DatosIncidencia datos = vista.obtenerDatos();
        if (datos == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        ResultadoIncidencias resultado = llamar(() -> cliente.comunicarIncidencia(datos));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            // Se limpia la descripción para no enviar la misma incidencia dos veces por error.
            vista.limpiarFormulario();
            vista.mostrarExito(resultado.mensaje());
        } else {
            vista.mostrarError(resultado.mensaje());
        }
    }

    @Override
    public void consultarIncidencias() {
        String dni = vista.obtenerDni();
        if (dni == null || dni.isBlank()) {
            vista.mostrarError(MENSAJE_SIN_DNI);
            return;
        }
        ResultadoIncidencias resultado = llamar(() -> cliente.consultarIncidencias(dni));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarIncidencias(resultado.incidencias());
        } else {
            // No se deja en pantalla la lista de otra consulta.
            vista.mostrarIncidencias(List.of());
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Llama al servidor; si no hay conexión o no responde nada, avisa y devuelve null. */
    private ResultadoIncidencias llamar(Supplier<ResultadoIncidencias> llamada) {
        try {
            ResultadoIncidencias resultado = llamada.get();
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            }
            return resultado;
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
            return null;
        }
    }
}
