package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Admisiones en memoria, como las agendas del CdU28 y los bloqueos del CdU31 (D-021, D-028, D-030).
 * Se pierden al reiniciar el servidor.
 */
public class AdmisionRepositorioEnMemoria implements AdmisionRepositorio {

    private final Map<String, Admision> porCita = new LinkedHashMap<>();

    @Override
    public synchronized boolean guardarSiNoExiste(Admision admision) {
        Objects.requireNonNull(admision, "La admisión es obligatoria");
        return porCita.putIfAbsent(clave(admision.idCita()), admision) == null;
    }

    @Override
    public synchronized Optional<Admision> buscarPorCita(String idCita) {
        return idCita == null ? Optional.empty() : Optional.ofNullable(porCita.get(clave(idCita)));
    }

    @Override
    public synchronized List<Admision> buscarPorFecha(LocalDate fecha) {
        return porCita.values().stream()
                .filter(a -> a.fechaHoraCita().toLocalDate().equals(fecha))
                .toList();
    }

    /** Los códigos de cita se comparan sin espacios y sin distinguir mayúsculas. */
    private static String clave(String idCita) {
        return Objects.requireNonNull(idCita, "La cita es obligatoria").trim().toUpperCase(Locale.ROOT);
    }
}
