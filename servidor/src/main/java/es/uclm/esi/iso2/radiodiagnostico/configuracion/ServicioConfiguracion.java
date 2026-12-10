package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;
import java.util.Set;

/**
 * Contrato del servidor para el CdU33 · Configurar parámetros (RF-24, D-026). Lo usa el administrador.
 * Los cambios no son retroactivos: las citas y agendas que ya existen no se tocan (SU-3).
 */
public interface ServicioConfiguracion extends ParametrosSistema {

    /** Duraciones admitidas, en minutos: dividen la hora, que es como el CdU28 reparte las agendas (SU-4). */
    Set<Integer> DURACIONES_PERMITIDAS = Set.of(10, 15, 20, 30, 60);

    /** Longitud máxima del nombre de un tipo de prueba (la columna {@code tipo_prueba.nombre}). */
    int LONGITUD_MAXIMA_NOMBRE = 100;

    /**
     * Cambia el horario de citación.
     *
     * @throws DatosParametrosInvalidosException si falta algún dato, la duración no está en
     *         {@link #DURACIONES_PERMITIDAS}, alguna hora no es un minuto exacto, la apertura no es anterior
     *         al cierre o alguna hora no cae en un tramo de la duración
     */
    HorarioCitacion cambiarHorario(LocalTime apertura, LocalTime cierre, Integer duracionMinutos);

    /** Vuelve al horario por defecto ({@link HorarioCitacion#POR_DEFECTO}). */
    HorarioCitacion restablecerHorario();

    /**
     * Da de alta un tipo de prueba, disponible.
     *
     * @throws DatosParametrosInvalidosException si falta el nombre o la marca de seguimiento, el nombre pasa de
     *         {@link #LONGITUD_MAXIMA_NOMBRE} caracteres o ya existe un tipo con ese nombre
     */
    TipoPrueba darDeAltaTipoPrueba(String nombre, Boolean admiteSeguimiento);

    /**
     * Cambia si un tipo está disponible y si admite seguimiento. Desactivarlo no afecta a las solicitudes
     * que ya lo usan (SU-6).
     *
     * @throws DatosParametrosInvalidosException si falta algún dato o se desactivaría el último tipo disponible
     * @throws TipoPruebaNoEncontradoException si no existe el tipo
     */
    TipoPrueba modificarTipoPrueba(String nombre, Boolean disponible, Boolean admiteSeguimiento);
}
