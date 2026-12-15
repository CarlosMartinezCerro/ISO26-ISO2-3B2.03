package es.uclm.esi.iso2.radiodiagnostico.admision;

import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import java.time.LocalDate;

/**
 * Acceso del cliente a las admisiones (CdU37).
 * Lanza {@link ErrorComunicacionException} (la misma que el resto de clientes de citas) si no se puede
 * hablar con el servidor.
 */
public interface ClienteAdmisiones {

    ResultadoAdmision registrarAdmision(String idCita, String dniPaciente);

    ResultadoAdmision consultarAdmisiones(LocalDate fecha);
}
