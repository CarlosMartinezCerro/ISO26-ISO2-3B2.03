package es.uclm.esi.iso2.radiodiagnostico.sistemasexternos;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import es.uclm.esi.iso2.radiodiagnostico.admision.SistemaAdmisionNoDisponibleException;

/**
 * Contrato con el sistema de admisión del hospital (RF-27), igual que {@link HistorialClinico} con la
 * historia clínica y {@code SistemaPacs} con el RIS/PACS. Mientras no haya integración real se usa
 * {@link SistemaAdmisionSimulado}.
 */
public interface SistemaAdmision {

    /**
     * Comunica la llegada del paciente a su cita.
     *
     * @param admision admisión todavía sin número de episodio
     * @return el número de episodio con el que el hospital identifica la admisión
     * @throws SistemaAdmisionNoDisponibleException si el sistema no responde
     */
    String registrar(Admision admision);
}
