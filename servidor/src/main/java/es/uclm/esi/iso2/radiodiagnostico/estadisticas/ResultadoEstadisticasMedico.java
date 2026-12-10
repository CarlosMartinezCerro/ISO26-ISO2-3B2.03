package es.uclm.esi.iso2.radiodiagnostico.estadisticas;

/** Respuesta de la API del CdU21: si se han podido calcular, el mensaje y las estadísticas. */
public record ResultadoEstadisticasMedico(boolean correcto, String mensaje,
                                          EstadisticasSolicitudesMedico estadisticas) {
}
