package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import java.time.LocalDateTime;

/**
 * CdU9 · Encuesta de satisfacción que un paciente responde sobre una prueba ya realizada.
 * Las cuatro valoraciones van de 1 (muy mal) a 5 (muy bien); el comentario es opcional.
 */
public record Encuesta(String id, String idCita, String dniPaciente, int atencion, int puntualidad,
                       int instalaciones, int informacion, String comentario, LocalDateTime fechaRespuesta) {

    /** Media de las cuatro valoraciones, para las estadísticas (CdU21). */
    public double media() {
        return (atencion + puntualidad + instalaciones + informacion) / 4.0;
    }
}
