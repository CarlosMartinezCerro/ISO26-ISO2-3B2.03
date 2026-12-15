package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import java.util.List;
import java.util.Optional;

/** Persistencia de las encuestas de satisfacción (CdU9). */
public interface EncuestaRepositorio {

    /** Guarda una encuesta nueva. */
    void guardar(Encuesta encuesta);

    /** Encuesta de la cita indicada, si ya se ha respondido (como mucho hay una por cita). */
    Optional<Encuesta> buscarPorCita(String idCita);

    /** Todas las encuestas, de la más reciente a la más antigua (para el CdU21). */
    List<Encuesta> buscarTodas();

    /** Número de encuestas guardadas; el servicio lo usa para numerarlas (ENC-001, ENC-002...). */
    int contar();
}
