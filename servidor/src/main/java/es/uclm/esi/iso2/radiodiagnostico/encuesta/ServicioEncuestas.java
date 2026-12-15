package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico;
import java.util.List;

/** CdU9 · Responder encuesta de satisfacción (RF-05). */
public interface ServicioEncuestas {

    /**
     * Guarda la encuesta que el paciente responde sobre una de sus pruebas ya realizadas.
     *
     * @param idCita código de la cita
     * @param datos DNI del paciente, las cuatro valoraciones (1 a 5) y un comentario opcional de hasta
     *              500 caracteres
     * @return la encuesta guardada
     * @throws DatosEncuestaInvalidosException si falta algún dato o alguno no es válido
     * @throws es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException si la cita no existe o no es
     *         del paciente
     * @throws EncuestaNoDisponibleException si la prueba no se ha realizado
     * @throws EncuestaYaRespondidaException si la encuesta de esa cita ya se respondió
     * @throws IllegalStateException si falla la base de datos
     */
    Encuesta responder(String idCita, DatosEncuesta datos);

    List<PuntuacionMedico> getPuntuacionesMedicos();

    PuntuacionMedia getPuntuacionMedia();
}
