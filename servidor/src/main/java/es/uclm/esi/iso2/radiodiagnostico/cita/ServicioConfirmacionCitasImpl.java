package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class ServicioConfirmacionCitasImpl implements ServicioConfirmacionCitas {

    private final CitaRepositorio citas;
    private final Clock reloj;

    public ServicioConfirmacionCitasImpl(CitaRepositorio citas) {
        this(citas, Clock.systemDefaultZone());
    }

    /** El reloj decide qué citas ya han pasado (PF-3); los tests le pasan uno fijo. */
    public ServicioConfirmacionCitasImpl(CitaRepositorio citas, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Cita confirmarCita(String idCita, String dniPaciente) {
        obligatorio(idCita, "cita");
        obligatorio(dniPaciente, "DNI del paciente");

        // Si la cita es de otro paciente (o no tiene DNI) se responde igual que si no existiera,
        // para no revelar citas ajenas. El código y el DNI se recortan (PF-9 y PF-10).
        String id = idCita.trim();
        String dni = dniPaciente.trim();
        Cita cita = citas.buscarPorId(id)
                .filter(encontrada -> dni.equalsIgnoreCase(encontrada.dniPaciente()))
                .orElseThrow(() -> new CitaNoEncontradaException(
                        "No existe la cita " + id + " para este paciente."));

        if (cita.estado() != EstadoCita.ASIGNADA) {
            throw new CitaNoConfirmableException("La cita " + id
                    + " no se puede confirmar porque está " + cita.estado() + ".");
        }
        if (cita.fechaHora().isBefore(LocalDateTime.now(reloj))) {
            throw new CitaNoConfirmableException("La cita " + id
                    + " no se puede confirmar porque ya ha pasado.");
        }

        Cita confirmada = new Cita(cita.id(), cita.idSolicitud(), cita.dniPaciente(),
                cita.tipoPrueba(), cita.fechaHora(), cita.sala(), EstadoCita.CONFIRMADA);
        citas.actualizar(confirmada);
        return confirmada;
    }

    private void obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosConfirmacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
