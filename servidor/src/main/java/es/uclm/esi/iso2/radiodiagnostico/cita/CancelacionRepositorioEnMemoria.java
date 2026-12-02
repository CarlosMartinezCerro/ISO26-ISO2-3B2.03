package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Cancelaciones en memoria (como los seguimientos del CdU13; schema.sql todavía no tiene tabla). */
public class CancelacionRepositorioEnMemoria implements CancelacionRepositorio {

    private final List<Cancelacion> cancelaciones = new ArrayList<>();

    @Override
    public void guardar(Cancelacion cancelacion) {
        cancelaciones.add(Objects.requireNonNull(cancelacion, "La cancelación es obligatoria"));
    }

    @Override
    public List<Cancelacion> buscarTodas() {
        return List.copyOf(cancelaciones);
    }
}
