package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class ServicioCambioCitasImpl implements ServicioCambioCitas {

    private final CitaRepositorio citas;
    private final SolicitudCambioCitaRepositorio cambios;
    private final Clock reloj;

    public ServicioCambioCitasImpl(CitaRepositorio citas,
                                  SolicitudCambioCitaRepositorio cambios,
                                  Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.cambios = Objects.requireNonNull(cambios, "El repositorio de cambios es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    public ServicioCambioCitasImpl(CitaRepositorio citas,
                                  SolicitudCambioCitaRepositorio cambios) {
        this(citas, cambios, Clock.systemDefaultZone());
    }

    @Override
    public synchronized SolicitudCambioCita solicitarCambio(String idCita, String dniPaciente,
                                                            DatosCambioCita datos) {
        validarTexto(idCita, "idCita");
        validarTexto(dniPaciente, "dniPaciente");
        if (datos == null) {
            throw new DatosCambioInvalidosException("Los datos del cambio son obligatorios.");
        }
        validarTexto(datos.dniPaciente(), "dniPaciente");
        validarTexto(datos.motivo(), "motivo");
        if (datos.motivo().length() > 500) {
            throw new DatosCambioInvalidosException(
                    "El motivo no puede superar los 500 caracteres.");
        }
        if (datos.fechaHoraPropuesta() == null) {
            throw new DatosCambioInvalidosException(
                    "El campo fechaHoraPropuesta es obligatorio.");
        }

        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (!datos.fechaHoraPropuesta().isAfter(ahora)) {
            throw new DatosCambioInvalidosException(
                    "La fecha y hora propuesta debe ser futura.");
        }

        String id = idCita.trim();
        String dni = dniPaciente.trim();
        if (!datos.dniPaciente().trim().equalsIgnoreCase(dni)) {
            throw new DatosCambioInvalidosException(
                    "El DNI del cuerpo debe coincidir con el DNI del paciente.");
        }
        Cita cita = citas.buscarPorId(id)
                .filter(encontrada -> encontrada.dniPaciente().equalsIgnoreCase(dni))
                .orElseThrow(() -> new CitaNoEncontradaException(
                        "No existe la cita " + id + " para este paciente."));

        if (!cita.fechaHora().isAfter(ahora)
                || (cita.estado() != EstadoCita.ASIGNADA
                && cita.estado() != EstadoCita.CONFIRMADA)) {
            throw new CambioNoSolicitableException(
                    "La cita no admite cambios porque ya ha pasado o no está asignada.");
        }
        if (cambios.buscarPorCita(id).stream()
                .anyMatch(cambio -> cambio.estado() == EstadoSolicitudCambio.PENDIENTE)) {
            throw new CambioNoSolicitableException(
                    "Ya existe una solicitud de cambio pendiente para esta cita.");
        }
        if (datos.fechaHoraPropuesta().equals(cita.fechaHora())) {
            throw new DatosCambioInvalidosException(
                    "La fecha y hora propuesta debe ser distinta de la actual.");
        }

        SolicitudCambioCita solicitud = new SolicitudCambioCita(
                "CAMBIO-" + UUID.randomUUID(), cita.id(), cita.dniPaciente(), cita.fechaHora(),
                datos.fechaHoraPropuesta(), datos.motivo().trim(),
                EstadoSolicitudCambio.PENDIENTE, ahora);
        cambios.guardar(solicitud);
        return solicitud;
    }

    private void validarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosCambioInvalidosException(
                    "El campo " + campo + " es obligatorio.");
        }
    }
}
