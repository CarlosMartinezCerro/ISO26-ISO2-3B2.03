package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.Objects;

/**
 * CdU4 · Cancelar cita. Solo añade lo propio del paciente (que la cita sea suya) y delega la
 * cancelación en el servicio del CdU27, para que las dos cancelaciones sigan las mismas reglas
 * (D-016) y queden en el mismo registro de cancelaciones.
 */
public class ServicioCancelacionCitasPacienteImpl implements ServicioCancelacionCitasPaciente {

    private final CitaRepositorio citas;
    private final ServicioCancelacionCitas cancelacion;

    public ServicioCancelacionCitasPacienteImpl(CitaRepositorio citas, ServicioCancelacionCitas cancelacion) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.cancelacion = Objects.requireNonNull(cancelacion, "El servicio de cancelación es obligatorio");
    }

    @Override
    public Cancelacion cancelarCita(String idCita, String dniPaciente, String motivo) {
        // Se comprueban todos los datos antes de buscar la cita, para no revelar si existe.
        obligatorio(idCita, "código de la cita");
        obligatorio(dniPaciente, "DNI del paciente");
        obligatorio(motivo, "motivo");
        String id = idCita.trim();
        String dni = dniPaciente.trim();

        // Una cita de otro paciente (o sin DNI) se trata igual que una que no existe, como en el CdU2.
        citas.buscarPorId(id)
                .filter(cita -> dni.equalsIgnoreCase(cita.dniPaciente()))
                .orElseThrow(() -> new CitaNoEncontradaException(
                        "No existe la cita " + id + " para este paciente."));

        return cancelacion.cancelarCita(id, motivo);
    }

    private void obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosCancelacionInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
