package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.LocalDate;
import java.util.List;

/** Informe operativo del CdU32 (RF-23) tal y como lo envía el servidor. */
public record InformeOperativo(LocalDate desde, LocalDate hasta,
        List<OcupacionAgenda> agendas, int huecos, int huecosOcupados, double porcentajeOcupacion,
        TiempoEspera espera,
        int citas, int cancelaciones, double porcentajeCancelaciones, List<MotivoCancelacion> motivos) {

    public InformeOperativo {
        agendas = agendas == null ? List.of() : List.copyOf(agendas);
        motivos = motivos == null ? List.of() : List.copyOf(motivos);
        espera = espera == null ? new TiempoEspera(0, 0, 0, 0, 0) : espera;
    }
}
