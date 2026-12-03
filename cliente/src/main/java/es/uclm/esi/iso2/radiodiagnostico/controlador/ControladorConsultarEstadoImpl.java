package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoConsultaSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConsultarEstado;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Controlador del cliente para el CdU14. Valida lo que puede antes de llamar al servidor y,
 * como el CdU11, si la consulta es correcta pero no hay resultados muestra el mensaje como aviso.
 */
public class ControladorConsultarEstadoImpl implements ControladorConsultarEstado {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_MEDICO_VACIO = "Indique el DNI del médico.";
    static final String MENSAJE_FECHAS_INCOMPLETAS =
            "Indique las fechas desde y hasta con el formato dd/mm/aaaa.";
    static final String MENSAJE_FECHAS_INVERTIDAS =
            "La fecha hasta debe ser igual o posterior a la fecha desde.";

    private final VistaConsultarEstado vista;
    private final ClienteConsultaEstado cliente;

    public ControladorConsultarEstadoImpl(VistaConsultarEstado vista, ClienteConsultaEstado cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void consultarSolicitudes() {
        String dniMedico = vista.obtenerDniMedico();
        if (dniMedico == null || dniMedico.isBlank()) {
            vista.mostrarError(MENSAJE_MEDICO_VACIO);
            return;
        }
        try {
            ResultadoConsultaSolicitudes resultado =
                    cliente.consultarSolicitudes(dniMedico.trim(), vista.obtenerEstado());
            if (resultado == null) {
                throw sinRespuesta();
            }
            if (resultado.correcto()) {
                vista.mostrarSolicitudes(resultado.solicitudes());
                if (resultado.solicitudes().isEmpty()) {
                    vista.mostrarMensaje(resultado.mensaje());
                }
            } else {
                vista.mostrarSolicitudes(List.of());
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void consultarAgenda() {
        LocalDate desde = vista.obtenerDesde();
        LocalDate hasta = vista.obtenerHasta();
        if (desde == null || hasta == null) {
            vista.mostrarError(MENSAJE_FECHAS_INCOMPLETAS);
            return;
        }
        if (hasta.isBefore(desde)) {
            vista.mostrarError(MENSAJE_FECHAS_INVERTIDAS);
            return;
        }
        try {
            ResultadoConsultaAgenda resultado = cliente.consultarAgenda(desde, hasta);
            if (resultado == null) {
                throw sinRespuesta();
            }
            if (resultado.correcto()) {
                vista.mostrarAgenda(resultado.citas());
                if (resultado.citas().isEmpty()) {
                    vista.mostrarMensaje(resultado.mensaje());
                }
            } else {
                vista.mostrarAgenda(List.of());
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    /** Una respuesta nula del cliente se trata como un error de conexión, como en el CdU26 (PX-3). */
    private static ErrorComunicacionException sinRespuesta() {
        return new ErrorComunicacionException("El servidor no ha devuelto ninguna respuesta", null);
    }
}
