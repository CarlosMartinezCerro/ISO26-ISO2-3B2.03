package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CambioPrioridadRepositorioEnMemoria implements CambioPrioridadRepositorio {

    private final List<CambioPrioridad> cambios = new ArrayList<>();

    @Override
    public synchronized void guardar(CambioPrioridad cambio) {
        cambios.add(Objects.requireNonNull(cambio, "El cambio es obligatorio"));
    }

    @Override
    public synchronized List<CambioPrioridad> buscarPorSolicitud(String idSolicitud) {
        return cambios.stream()
                .filter(cambio -> cambio.idSolicitud().equals(idSolicitud))
                .toList();
    }
}
