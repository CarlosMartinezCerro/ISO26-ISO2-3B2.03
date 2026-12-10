package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import java.util.Map;

/**
 * CdU21 · Estadísticas de las solicitudes de un médico, tal como las envía el servidor. Las fechas van como
 * texto AAAA-MM-DD ({@code desde} es {@code null} si el periodo no tiene inicio).
 */
public record EstadisticasSolicitudesMedico(String dniMedico, String desde, String hasta,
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
