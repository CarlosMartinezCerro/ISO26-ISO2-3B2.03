package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import java.util.List;

public interface VistaSolicitarCambioCita {

    String obtenerDniPaciente();

    void mostrarCitas(List<CitaPaciente> citas);

    CitaPaciente obtenerCita();

    DatosCambioCita obtenerDatos();

    void mostrarExito(String mensaje);

    void mostrarError(String mensaje);
}
