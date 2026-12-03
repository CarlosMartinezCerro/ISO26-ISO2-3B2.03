package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

public interface SolicitudCambioCitaRepositorio {

    void guardar(SolicitudCambioCita solicitud);

    List<SolicitudCambioCita> buscarPorCita(String idCita);
}
