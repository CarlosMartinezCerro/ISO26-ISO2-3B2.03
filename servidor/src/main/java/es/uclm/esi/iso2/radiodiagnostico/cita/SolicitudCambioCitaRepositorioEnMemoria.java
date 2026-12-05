package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SolicitudCambioCitaRepositorioEnMemoria implements SolicitudCambioCitaRepositorio {

    private final Map<String, SolicitudCambioCita> solicitudes = new LinkedHashMap<>();

    @Override
    public void guardar(SolicitudCambioCita solicitud) {
        Objects.requireNonNull(solicitud, "La solicitud de cambio es obligatoria");
        solicitudes.put(solicitud.id(), solicitud);
    }

    @Override
    public List<SolicitudCambioCita> buscarPorCita(String idCita) {
        return solicitudes.values().stream()
                .filter(solicitud -> solicitud.idCita().equals(idCita))
                .toList();
    }
}
