package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Bloqueos en memoria, como las agendas del CdU28 (D-021, D-028). Se pierden al parar el servidor. */
public class BloqueoHuecoRepositorioEnMemoria implements BloqueoHuecoRepositorio {

    private final Map<String, BloqueoHueco> bloqueos = new ConcurrentHashMap<>();

    @Override
    public void guardar(BloqueoHueco bloqueo) {
        Objects.requireNonNull(bloqueo, "El bloqueo es obligatorio");
        bloqueos.put(clave(bloqueo.dniMedico(), bloqueo.fecha(), bloqueo.horaInicio()), bloqueo);
    }

    @Override
    public Optional<BloqueoHueco> buscar(String dniMedico, LocalDate fecha, LocalTime horaInicio) {
        return Optional.ofNullable(bloqueos.get(clave(dniMedico, fecha, horaInicio)));
    }

    @Override
    public List<BloqueoHueco> buscarPorAgenda(String dniMedico, LocalDate fecha) {
        return bloqueos.values().stream()
                .filter(b -> b.dniMedico().equals(dniMedico) && b.fecha().equals(fecha))
                .sorted(Comparator.comparing(BloqueoHueco::horaInicio))
                .toList();
    }

    @Override
    public boolean eliminar(String dniMedico, LocalDate fecha, LocalTime horaInicio) {
        return bloqueos.remove(clave(dniMedico, fecha, horaInicio)) != null;
    }

    @Override
    public boolean existeBloqueo(String sala, LocalDateTime inicio, Duration duracion) {
        return bloqueos.values().stream().anyMatch(b -> b.seSolapaCon(sala, inicio, duracion));
    }

    private static String clave(String dniMedico, LocalDate fecha, LocalTime horaInicio) {
        return dniMedico + "|" + fecha + "|" + horaInicio;
    }
}
