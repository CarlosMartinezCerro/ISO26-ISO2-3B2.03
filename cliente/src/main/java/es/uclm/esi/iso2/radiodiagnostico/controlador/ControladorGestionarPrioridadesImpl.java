package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResultadoConsultaPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarPrioridades;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del cliente para el CdU30. Valida lo que puede antes de llamar al servidor y, como el
 * CdU14, si la consulta es correcta pero no hay resultados muestra el mensaje como aviso.
 */
public class ControladorGestionarPrioridadesImpl implements ControladorGestionarPrioridades {

    /** La misma longitud máxima que comprueba el servidor (SU-3). */
    static final int LONGITUD_MAXIMA_MOTIVO = 200;

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DATOS_INCOMPLETOS =
            "Seleccione una solicitud e indique la nueva prioridad y el motivo.";
    static final String MENSAJE_MOTIVO_LARGO =
            "El motivo no puede tener más de " + LONGITUD_MAXIMA_MOTIVO + " caracteres.";

    private final VistaGestionarPrioridades vista;
    private final ClienteGestionPrioridades cliente;

    /** Último filtro consultado, para refrescar la tabla tras un cambio. */
    private String filtro;

    public ControladorGestionarPrioridadesImpl(VistaGestionarPrioridades vista, ClienteGestionPrioridades cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void consultarPendientes() {
        filtro = vista.obtenerFiltro();
        try {
            mostrar(consultar());
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void cambiarPrioridad() {
        DatosCambioPrioridad datos = vista.obtenerDatosCambio();
        if (datos == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        if (datos.motivo().trim().length() > LONGITUD_MAXIMA_MOTIVO) {
            vista.mostrarError(MENSAJE_MOTIVO_LARGO);
            return;
        }
        try {
            ResultadoCambioPrioridad resultado = cliente.cambiarPrioridad(datos);
            if (resultado == null) {
                throw sinRespuesta();
            }
            if (!resultado.correcto()) {
                vista.mostrarError(resultado.mensaje());
                return;
            }
            vista.mostrarExito(resultado.mensaje());
            // La prioridad ya ha cambiado: si falla el refresco, se avisa después del éxito (como en el CdU26).
            mostrar(consultar());
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    private ResultadoConsultaPrioridades consultar() {
        ResultadoConsultaPrioridades resultado = cliente.consultarPendientes(filtro);
        if (resultado == null) {
            throw sinRespuesta();
        }
        return resultado;
    }

    private void mostrar(ResultadoConsultaPrioridades resultado) {
        if (resultado.correcto()) {
            vista.mostrarSolicitudes(resultado.solicitudes());
            if (resultado.solicitudes().isEmpty()) {
                vista.mostrarMensaje(resultado.mensaje());
            }
        } else {
            vista.mostrarSolicitudes(List.of());
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Una respuesta nula del cliente se trata como un error de conexión, como en el CdU26 (PX-3). */
    private static ErrorComunicacionException sinRespuesta() {
        return new ErrorComunicacionException("El servidor no ha devuelto ninguna respuesta", null);
    }
}
