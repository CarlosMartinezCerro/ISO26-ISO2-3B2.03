package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/** Acceso del cliente a la API del CdU21 · Consultar estadísticas de mis solicitudes. */
public interface ClienteEstadisticasMedico {

    /**
     * Pide las estadísticas de las solicitudes del médico en el periodo.
     *
     * @param dniMedico DNI del médico (obligatorio)
     * @param desde primer día o {@code null} (sin inicio)
     * @param hasta último día o {@code null} (hoy)
     * @return el resultado del servidor, tanto si calcula las estadísticas como si rechaza la consulta
     * @throws IllegalArgumentException si falta el DNI
     * @throws ErrorComunicacionException si no se puede contactar con el servidor o su respuesta no es válida
     */
    ResultadoEstadisticasMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta);
}
