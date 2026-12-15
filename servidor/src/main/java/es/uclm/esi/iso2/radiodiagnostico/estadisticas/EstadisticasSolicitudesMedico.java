package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import java.time.LocalDate;
import java.util.Map;

/**
 * CdU21 · Estadísticas de las solicitudes de un médico en un periodo (RF-14).
 *
 * @param solicitudes solicitudes diagnósticas del médico en el periodo
 * @param pendientes, citadas, canceladas reparto de esas solicitudes por estado
 * @param citasConEspera citas (no canceladas) de esas solicitudes con fecha de solicitud conocida
 * @param esperaMediaDias media de días entre la solicitud y la cita, con un decimal ({@code null} si no hay)
 * @param esperaMinimaDias espera mínima en días ({@code null} si no hay)
 * @param esperaMaximaDias espera máxima en días ({@code null} si no hay)
 * @param citasPorTipoPrueba uso de recursos: citas por tipo de prueba, ordenadas por nombre
 * @param citasPorSala uso de recursos: citas por sala, ordenadas por nombre
 * @param citasRealizadas citas ya realizadas
 * @param repeticionesVencidas repeticiones de seguimiento previstas en el periodo y hasta hoy (no canceladas)
 * @param repeticionesCitadas de ellas, las que ya tienen cita
 * @param adherenciaPorcentaje citadas / vencidas en %, con un decimal ({@code null} si no hay vencidas)
 */
public record EstadisticasSolicitudesMedico(String dniMedico, LocalDate desde, LocalDate hasta,
                                            int solicitudes, int pendientes, int citadas, int canceladas,
                                            int citasConEspera, Double esperaMediaDias, Integer esperaMinimaDias,
                                            Integer esperaMaximaDias, Map<String, Integer> citasPorTipoPrueba,
                                            Map<String, Integer> citasPorSala, int citasRealizadas,
                                            int repeticionesVencidas, int repeticionesCitadas,
                                            Double adherenciaPorcentaje) {

    public EstadisticasSolicitudesMedico {
        citasPorTipoPrueba = citasPorTipoPrueba == null ? Map.of() : Map.copyOf(citasPorTipoPrueba);
        citasPorSala = citasPorSala == null ? Map.of() : Map.copyOf(citasPorSala);
    }
}
