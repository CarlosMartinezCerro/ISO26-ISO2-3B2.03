package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

/** Respuesta del servidor al CdU21. */
public record ResultadoEstadisticasMedico(boolean correcto, String mensaje,
                                          EstadisticasSolicitudesMedico estadisticas) {
}
