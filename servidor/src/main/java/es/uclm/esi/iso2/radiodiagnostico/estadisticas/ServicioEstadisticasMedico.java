package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/** CdU21 · Consultar estadísticas de mis solicitudes (RF-14). */
public interface ServicioEstadisticasMedico {

    /**
     * Calcula las estadísticas de las solicitudes del médico en el periodo.
     *
     * @param dniMedico DNI del médico (se ignoran espacios y mayúsculas)
     * @param desde primer día del periodo; {@code null} = desde el principio
     * @param hasta último día del periodo; {@code null} = hoy. No puede ser futuro
     * @return las estadísticas (con ceros si no hay solicitudes)
     * @throws DatosEstadisticasInvalidosException si falta el DNI o el periodo no es válido
     * @throws es.uclm.esi.iso2.radiodiagnostico.prueba.UsuarioNoMedicoException si el DNI no es de un médico
     * @throws IllegalStateException si falla la base de datos
     */
    EstadisticasSolicitudesMedico consultar(String dniMedico, LocalDate desde, LocalDate hasta);
}
