package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Agendas en memoria (D-021): de momento no hay tabla en {@code schema.sql}, como las cancelaciones
 * del CdU27. Se pierden al parar el servidor.
 */
public class AgendaMedicoRepositorioEnMemoria implements AgendaMedicoRepositorio {

    private final Map<String, AgendaMedico> agendas = new ConcurrentHashMap<>();

    @Override
    public void guardar(AgendaMedico agenda) {
        Objects.requireNonNull(agenda, "La agenda es obligatoria");
        agendas.put(clave(agenda.dniMedico(), agenda.fecha()), agenda);
    }

    @Override
    public Optional<AgendaMedico> buscar(String dniMedico, LocalDate fecha) {
        return Optional.ofNullable(agendas.get(clave(dniMedico, fecha)));
    }

    @Override
    public List<AgendaMedico> buscarPorFecha(LocalDate fecha) {
        return agendas.values().stream().filter(agenda -> agenda.fecha().equals(fecha)).toList();
    }

    @Override
    public boolean eliminar(String dniMedico, LocalDate fecha) {
        return agendas.remove(clave(dniMedico, fecha)) != null;
    }

    private static String clave(String dniMedico, LocalDate fecha) {
        return dniMedico + "|" + fecha;
    }
}
