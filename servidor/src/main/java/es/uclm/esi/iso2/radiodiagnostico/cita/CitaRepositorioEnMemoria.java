package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CitaRepositorioEnMemoria implements CitaRepositorio {

    private final List<Cita> citas = new ArrayList<>();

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
                .anyMatch(cita -> cita.sala().equals(sala) && cita.fechaHora().equals(fechaHora));
    }

    @Override
    public boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion,
                                      String idCitaExcluida) {
        // TODO(CdU27): cuando exista un estado de cita cancelada, no contar esas citas.
        return citas.stream()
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
    public List<Cita> buscarPorDniPaciente(String dniPaciente) {
        return citas.stream()
                .filter(cita -> cita.dniPaciente().equals(dniPaciente))
                .toList();
    }

}
