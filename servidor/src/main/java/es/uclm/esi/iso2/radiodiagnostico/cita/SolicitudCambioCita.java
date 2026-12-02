package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDateTime;

public record SolicitudCambioCita(String id, String idCita, String dniPaciente,
                                  LocalDateTime fechaHoraActual,
                                  LocalDateTime fechaHoraPropuesta, String motivo,
                                  EstadoSolicitudCambio estado, LocalDateTime fechaSolicitud) {
}
