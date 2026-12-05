package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NotificacionRepositorioEnMemoria implements NotificacionRepositorio {

    private final List<Notificacion> notificaciones = new ArrayList<>();

    @Override
    public void guardar(Notificacion notificacion) {
        notificaciones.add(notificacion);
    }

    @Override
    public List<Notificacion> buscarPorPaciente(String dniPaciente) {
        return notificaciones.stream()
                .filter(notificacion -> notificacion.dniPaciente().equalsIgnoreCase(dniPaciente))
                // PF-2: a igual fecha, NOT-1000 va antes que NOT-999 (se compara el número, no el texto).
                .sorted(Comparator.comparing(Notificacion::fechaEnvio)
                        .thenComparing(notificacion -> notificacion.id().length())
                        .thenComparing(Notificacion::id)
                        .reversed())
                .toList();
    }

    @Override
    public int contar() {
        return notificaciones.size();
    }
}
