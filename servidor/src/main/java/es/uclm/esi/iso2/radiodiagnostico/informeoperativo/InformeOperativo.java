package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.LocalDate;
import java.util.List;

/**
 * Informe operativo del CdU32 (RF-23) entre dos fechas, ambas incluidas: ocupación de las agendas, tiempos de
 * espera y cancelaciones.
 *
 * @param citas                   citas del periodo, de cualquier estado (las canceladas no se borran)
 * @param porcentajeCancelaciones canceladas sobre el total de citas del periodo, con un decimal
 */
public record InformeOperativo(LocalDate desde, LocalDate hasta,
        List<OcupacionAgenda> agendas, int huecos, int huecosOcupados, double porcentajeOcupacion,
        TiempoEspera espera,
        int citas, int cancelaciones, double porcentajeCancelaciones, List<MotivoCancelacion> motivos) {

    public InformeOperativo {
        agendas = agendas == null ? List.of() : List.copyOf(agendas);
        motivos = motivos == null ? List.of() : List.copyOf(motivos);
    }
}
