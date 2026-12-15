package es.uclm.esi.iso2.radiodiagnostico.incidencia;

/** De qué trata una incidencia comunicada por un paciente (CdU8, D-023). */
public enum TipoIncidencia {
    /** Un problema con una cita concreta: exige el código de la cita. */
    CITA,
    /** Un problema con la prueba o su preparación. */
    PRUEBA,
    /** Un problema con la atención recibida. */
    ATENCION,
    /** Cualquier otra cosa. */
    OTRA
}
