package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimiento;

public record ResumenSolicitud(TipoSolicitud tipo, String idSolicitud, String dniPaciente,
                               String tipoPrueba, PrioridadSolicitud prioridad) {

    public static ResumenSolicitud deDiagnostica(SolicitudPrueba solicitud) {
        return new ResumenSolicitud(TipoSolicitud.DIAGNOSTICA, solicitud.id(),
                solicitud.dniPaciente(), solicitud.tipoPrueba(), solicitud.prioridad());
    }

    public static ResumenSolicitud deSeguimiento(SolicitudSeguimiento solicitud) {
        return new ResumenSolicitud(TipoSolicitud.SEGUIMIENTO, solicitud.id(),
                solicitud.dniPaciente(), solicitud.tipoPrueba(), solicitud.prioridad());
    }
}
