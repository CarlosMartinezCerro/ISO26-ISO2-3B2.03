package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import es.uclm.esi.iso2.radiodiagnostico.prueba.EstadoRepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicos;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RepeticionSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ServicioGestionSolicitudesImpl implements ServicioGestionSolicitudes {

    private final SolicitudRepositorio solicitudes;
    private final SolicitudSeguimientoRepositorio seguimientos;
    private final RegistroMedicos medicos;

    public ServicioGestionSolicitudesImpl(SolicitudRepositorio solicitudes,
            SolicitudSeguimientoRepositorio seguimientos, RegistroMedicos medicos) {
        this.solicitudes = Objects.requireNonNull(solicitudes);
        this.seguimientos = Objects.requireNonNull(seguimientos);
        this.medicos = Objects.requireNonNull(medicos);
    }

    @Override
    public void cancelarSolicitud(String dniMedico, String idSolicitud) {
        validarMedico(dniMedico);
        validarIdentificador(idSolicitud, "El identificador de solicitud es obligatorio.");
        SolicitudPrueba solicitud = solicitudes.buscarPorId(idSolicitud.trim())
                .orElseThrow(() -> new SolicitudNoEncontradaException(idSolicitud.trim()));
        validarPropiedad(dniMedico, solicitud.dniMedico());
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            throw new EstadoSolicitudNoCancelableException(
                    "Solo se pueden cancelar solicitudes en estado PENDIENTE.");
        }
        if (!solicitudes.cancelarPendiente(solicitud.id(), dniMedico.trim())) {
            SolicitudPrueba actual = solicitudes.buscarPorId(solicitud.id())
                    .orElseThrow(() -> new SolicitudNoEncontradaException(solicitud.id()));
            validarPropiedad(dniMedico, actual.dniMedico());
            throw new EstadoSolicitudNoCancelableException(
                    "Solo se pueden cancelar solicitudes en estado PENDIENTE.");
        }
    }

    @Override
    public void cancelarRepeticionSeguimiento(String dniMedico, String idSeguimiento,
                                              String idRepeticion) {
        validarMedico(dniMedico);
        validarIdentificador(idSeguimiento, "El identificador del seguimiento es obligatorio.");
        validarIdentificador(idRepeticion, "El identificador de repetición es obligatorio.");
        // El repositorio de seguimientos vigente es en memoria. Sincronizar la secuencia de lectura
        // y guardado evita dos cancelaciones simultáneas sobre la misma repetición.
        synchronized (seguimientos) {
            SolicitudSeguimiento seguimiento = seguimientos.buscarPorId(idSeguimiento.trim())
                    .orElseThrow(() -> new SolicitudNoEncontradaException(idSeguimiento.trim()));
            validarPropiedad(dniMedico, seguimiento.dniMedico());
            List<RepeticionSeguimiento> nuevas = new ArrayList<>(seguimiento.repeticiones());
            int indice = -1;
            for (int i = 0; i < nuevas.size(); i++) {
                if (nuevas.get(i).id().equals(idRepeticion.trim())) {
                    indice = i;
                    break;
                }
            }
            if (indice < 0) {
                throw new RepeticionNoEncontradaException();
            }
            RepeticionSeguimiento repeticion = nuevas.get(indice);
            if (repeticion.estado() != EstadoRepeticionSeguimiento.PENDIENTE_CITA) {
                throw new EstadoSolicitudNoCancelableException(
                        "Solo se pueden cancelar repeticiones en estado PENDIENTE_CITA.");
            }
            nuevas.set(indice, repeticion.conEstado(EstadoRepeticionSeguimiento.CANCELADA));
            seguimientos.guardar(seguimiento.conRepeticiones(nuevas));
        }
    }

    private void validarMedico(String dniMedico) {
        validarIdentificador(dniMedico, "El DNI del médico es obligatorio.");
        if (!medicos.esMedico(dniMedico.trim())) {
            throw new UsuarioNoMedicoException("El médico indicado no está registrado.");
        }
    }

    private static void validarIdentificador(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new DatosGestionSolicitudesInvalidosException(mensaje);
        }
    }

    private static void validarPropiedad(String solicitadoPor, String propietario) {
        if (propietario == null || !propietario.equalsIgnoreCase(solicitadoPor.trim())) {
            throw new SolicitudAjenaException();
        }
    }
}
