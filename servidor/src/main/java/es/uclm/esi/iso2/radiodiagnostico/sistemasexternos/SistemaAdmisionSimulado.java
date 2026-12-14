package es.uclm.esi.iso2.radiodiagnostico.sistemasexternos;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Sistema de admisión simulado (CdU37): no envía nada, solo devuelve un número de episodio ficticio
 * con el día de la cita y su código, como el PACS simulado del CdU17.
 */
public class SistemaAdmisionSimulado implements SistemaAdmision {

    private static final DateTimeFormatter DIA = DateTimeFormatter.BASIC_ISO_DATE;

    @Override
    public String registrar(Admision admision) {
        Objects.requireNonNull(admision, "La admisión es obligatoria");
        return "EP-" + admision.fechaHoraCita().format(DIA) + "-" + admision.idCita();
    }
}
