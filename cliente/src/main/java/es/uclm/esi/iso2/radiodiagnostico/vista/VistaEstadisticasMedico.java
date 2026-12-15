package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import java.time.LocalDate;

/** Vista del CdU21 · Consultar estadísticas de mis solicitudes, tal como la ve el controlador. */
public interface VistaEstadisticasMedico {

    /** @return el DNI escrito, recortado ({@code ""} si no hay nada) */
    String obtenerDniMedico();

    /** @return el primer día elegido o {@code null} */
    LocalDate obtenerDesde();

    /** @return el último día elegido o {@code null} (hoy) */
    LocalDate obtenerHasta();

    /** Muestra las estadísticas y el mensaje del servidor. */
    void mostrarEstadisticas(String mensaje, EstadisticasSolicitudesMedico estadisticas);

    /** Muestra un error y vacía las estadísticas que hubiera. */
    void mostrarError(String mensaje);
}
