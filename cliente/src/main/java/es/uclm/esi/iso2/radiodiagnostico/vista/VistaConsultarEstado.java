package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import java.time.LocalDate;
import java.util.List;

/** Lo que el controlador necesita de cualquier vista del CdU14 (escritorio, web...). */
public interface VistaConsultarEstado {

    /** @return el DNI del médico escrito */
    String obtenerDniMedico();

    /** @return el estado elegido (PENDIENTE, CITADA o CANCELADA), o null para todas */
    String obtenerEstado();

    void mostrarSolicitudes(List<SolicitudMedico> solicitudes);

    /** @return la fecha desde, o null si falta o está mal escrita */
    LocalDate obtenerDesde();

    /** @return la fecha hasta, o null si falta o está mal escrita */
    LocalDate obtenerHasta();

    void mostrarAgenda(List<CitaPaciente> citas);

    void mostrarMensaje(String mensaje);

    void mostrarError(String mensaje);
}
