package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class CitaRepositorioEnMemoria implements CitaRepositorio {

    private final List<Cita> citas = new ArrayList<>();
    private final Map<String, RealizacionPrueba> realizaciones = new HashMap<>();

    @Override
    public void guardar(Cita cita) {
        citas.add(cita);
    }

    @Override
    public Optional<Cita> buscarPorSolicitud(String idSolicitud) {
        return citas.stream()
                .filter(cita -> cita.idSolicitud().equals(idSolicitud))
                .findFirst();
    }

    @Override
    public boolean existeCitaEn(String sala, LocalDateTime fechaHora) {
        return citas.stream()
                // CdU27: una cita cancelada deja la sala libre.
                .anyMatch(cita -> cita.estado() != EstadoCita.CANCELADA
                        && cita.sala().equals(sala) && cita.fechaHora().equals(fechaHora));
    }

    @Override
    public boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion,
                                      String idCitaExcluida) {
        return citas.stream()
                // CdU27: una cita cancelada deja la sala libre, como en existeCitaEn.
                .filter(cita -> cita.estado() != EstadoCita.CANCELADA)
                .filter(cita -> !cita.id().equals(idCitaExcluida))
                .filter(cita -> cita.sala().equals(sala))
                .anyMatch(cita -> cita.fechaHora().isBefore(inicio.plus(duracion))
                        && cita.fechaHora().plus(duracion).isAfter(inicio));
    }

    @Override
    public Optional<Cita> buscarPorId(String id) {
        return citas.stream()
                .filter(cita -> cita.id().equals(id))
                .findFirst();
    }

    @Override
    public void actualizar(Cita cita) {
        Objects.requireNonNull(cita, "cita");
        citas.replaceAll(actual -> actual.id().equals(cita.id())
                ? conservandoHistorial(actual, cita)
                : actual);
    }

    /** Mismo criterio que el UPDATE de {@link CitaRepositorioMySql}. */
    private static Cita conservandoHistorial(Cita anterior, Cita nueva) {
        return new Cita(nueva.id(), nueva.idSolicitud(), nueva.dniPaciente(), nueva.tipoPrueba(),
                nueva.fechaHora(), nueva.sala(), nueva.estado(),
                nueva.motivoCambio() == null ? anterior.motivoCambio() : nueva.motivoCambio(),
                Math.max(anterior.numReprogramaciones(), nueva.numReprogramaciones()));
    }

    @Override
    public synchronized boolean registrarRealizacion(Cita citaRealizada, RealizacionPrueba realizacion) {
        Objects.requireNonNull(citaRealizada, "La cita es obligatoria");
        Objects.requireNonNull(realizacion, "La realización es obligatoria");
        if (!citaRealizada.id().equals(realizacion.idCita())) {
            throw new IllegalArgumentException("La realización y la cita deben tener el mismo identificador.");
        }

        Optional<Cita> encontrada = buscarPorId(citaRealizada.id());
        if (encontrada.isEmpty() || !permiteRealizacion(encontrada.get().estado())
                || realizaciones.containsKey(realizacion.idCita())) {
            return false;
        }

        Cita anterior = encontrada.get();
        // El historial de reprogramaciones (CdU26) se conserva al marcar la cita como realizada.
        Cita actualizada = new Cita(anterior.id(), anterior.idSolicitud(), anterior.dniPaciente(),
                anterior.tipoPrueba(), anterior.fechaHora(), anterior.sala(), EstadoCita.REALIZADA,
                anterior.motivoCambio(), anterior.numReprogramaciones());
        citas.replaceAll(actual -> actual.id().equals(actualizada.id()) ? actualizada : actual);
        realizaciones.put(realizacion.idCita(), realizacion);
        return true;
    }

    @Override
    public Optional<RealizacionPrueba> buscarRealizacionPorCita(String idCita) {
        return Optional.ofNullable(realizaciones.get(idCita));
    }

    private static boolean permiteRealizacion(EstadoCita estado) {
        return estado == EstadoCita.ASIGNADA || estado == EstadoCita.CONFIRMADA;
    }

    @Override
    public List<Cita> buscarPorDniPaciente(String dniPaciente) {
        return citas.stream()
                .filter(cita -> cita.dniPaciente().equalsIgnoreCase(dniPaciente))
                .toList();
    }

    @Override
    public List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta) {
        return citas.stream()
                .filter(cita -> !cita.fechaHora().toLocalDate().isBefore(desde)
                        && !cita.fechaHora().toLocalDate().isAfter(hasta))
                .toList();
    }

    @Override
    public int contar() {
        return citas.size();
    }

    @Override
    public Map<EstadoCita, Integer> contarPorEstado() {
        Map<EstadoCita, Integer> resultado = new EnumMap<>(EstadoCita.class);
        for (EstadoCita estado : EstadoCita.values()) {
            resultado.put(estado, 0);
        }
        citas.forEach(cita -> resultado.merge(cita.estado(), 1, Integer::sum));
        return resultado;
    }
}
