package es.uclm.esi.iso2.radiodiagnostico.admision;

import java.time.LocalDate;
import java.util.List;

/**
 * CdU37 · Registrar admisión (RF-27, D-030): el personal administrativo registra la llegada del
 * paciente a su cita de hoy, se comunica al sistema de admisión del hospital y se pueden consultar
 * las admisiones de un día.
 */
public interface ServicioAdmision {

    /**
     * @return la admisión registrada, con el número de episodio del sistema de admisión
     * @throws DatosAdmisionInvalidosException si falta la cita o el DNI
     * @throws es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException si el paciente no está dado de alta
     * @throws es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException si la cita no existe o es de otro paciente
     * @throws CitaNoAdmisibleException si la cita no es de hoy o no está ASIGNADA ni CONFIRMADA
     * @throws AdmisionYaRegistradaException si la cita ya tiene admisión
     * @throws SistemaAdmisionNoDisponibleException si el sistema de admisión no responde
     */
    Admision registrarAdmision(String idCita, String dniPaciente);

    /**
     * @return las admisiones de las citas de ese día, ordenadas por la hora de la cita
     * @throws DatosAdmisionInvalidosException si falta la fecha
     */
    List<Admision> consultarAdmisiones(LocalDate fecha);
}
