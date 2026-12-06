package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Incidencias en memoria (D-023), como las cancelaciones del CdU27 y las agendas del CdU28:
 * no hay tabla en {@code schema.sql} y se pierden al parar el servidor.
 */
public class IncidenciaRepositorioEnMemoria implements IncidenciaRepositorio {

    private final List<Incidencia> incidencias = new CopyOnWriteArrayList<>();
    private final AtomicInteger contador = new AtomicInteger();

    @Override
    public String nuevoId() {
        return "INC-" + contador.incrementAndGet();
    }

    @Override
    public void guardar(Incidencia incidencia) {
        incidencias.add(Objects.requireNonNull(incidencia, "La incidencia es obligatoria"));
    }

    @Override
    public List<Incidencia> buscarPorPaciente(String dniPaciente) {
        return incidencias.stream().filter(i -> i.dniPaciente().equals(dniPaciente)).toList();
    }
}
