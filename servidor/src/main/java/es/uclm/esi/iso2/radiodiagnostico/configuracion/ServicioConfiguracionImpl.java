package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * Implementación del CdU33 (D-026). También es el {@link ParametrosSistema} que reciben el CdU12, el CdU13,
 * el CdU26 y el CdU28 en {@code Servidor.main}, así que leen siempre el valor configurado.
 */
public class ServicioConfiguracionImpl implements ServicioConfiguracion {

    private final ParametrosRepositorio parametros;

    public ServicioConfiguracionImpl(ParametrosRepositorio parametros) {
        this.parametros = Objects.requireNonNull(parametros, "El repositorio de parámetros es obligatorio");
    }

    @Override
    public HorarioCitacion horario() {
        return parametros.buscarHorario().orElse(HorarioCitacion.POR_DEFECTO);
    }

    @Override
    public List<TipoPrueba> tiposPrueba() {
        return parametros.buscarTiposPrueba();
    }

    @Override
    public HorarioCitacion cambiarHorario(LocalTime apertura, LocalTime cierre, Integer duracionMinutos) {
        if (apertura == null) {
            throw new DatosParametrosInvalidosException("El campo horaApertura es obligatorio.");
        }
        if (cierre == null) {
            throw new DatosParametrosInvalidosException("El campo horaCierre es obligatorio.");
        }
        if (duracionMinutos == null) {
            throw new DatosParametrosInvalidosException("El campo duracionMinutos es obligatorio.");
        }
        if (!DURACIONES_PERMITIDAS.contains(duracionMinutos)) {
            throw new DatosParametrosInvalidosException("La duración de una cita debe ser 10, 15, 20, 30 o 60 minutos.");
        }
        if (!minutoExacto(apertura) || !minutoExacto(cierre)) {
            throw new DatosParametrosInvalidosException("Las horas deben indicar solo horas y minutos.");
        }
        if (!apertura.isBefore(cierre)) {
            throw new DatosParametrosInvalidosException("La hora de apertura debe ser anterior a la de cierre.");
        }
        // Como la duración divide la hora, si las dos caen en un tramo entre ellas cabe al menos una cita.
        if (apertura.getMinute() % duracionMinutos != 0 || cierre.getMinute() % duracionMinutos != 0) {
            throw new DatosParametrosInvalidosException("Las horas de apertura y cierre deben caer en tramos de "
                    + duracionMinutos + " minutos.");
        }
        // El endpoint aplica CONFIGURAR_PARAMETROS mediante el filtro de identidad de servidor.
        HorarioCitacion nuevo = new HorarioCitacion(apertura, cierre, duracionMinutos);
        parametros.guardarHorario(nuevo);
        return nuevo;
    }

    @Override
    public HorarioCitacion restablecerHorario() {
        parametros.borrarHorario();
        return HorarioCitacion.POR_DEFECTO;
    }

    @Override
    public TipoPrueba darDeAltaTipoPrueba(String nombre, Boolean admiteSeguimiento) {
        String limpio = validarNombre(nombre);
        if (limpio.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new DatosParametrosInvalidosException(
                    "El nombre no puede tener más de " + LONGITUD_MAXIMA_NOMBRE + " caracteres.");
        }
        if (admiteSeguimiento == null) {
            throw new DatosParametrosInvalidosException("El campo admiteSeguimiento es obligatorio.");
        }
        if (parametros.buscarTiposPrueba().stream().anyMatch(tipo -> tipo.seLlama(limpio))) {
            throw new DatosParametrosInvalidosException("Ya existe el tipo de prueba " + limpio + ".");
        }
        TipoPrueba nuevo = new TipoPrueba(limpio, admiteSeguimiento, true);
        parametros.guardarTipoPrueba(nuevo);
        return nuevo;
    }

    @Override
    public TipoPrueba modificarTipoPrueba(String nombre, Boolean disponible, Boolean admiteSeguimiento) {
        String limpio = validarNombre(nombre);
        if (disponible == null) {
            throw new DatosParametrosInvalidosException("El campo disponible es obligatorio.");
        }
        if (admiteSeguimiento == null) {
            throw new DatosParametrosInvalidosException("El campo admiteSeguimiento es obligatorio.");
        }
        List<TipoPrueba> tipos = parametros.buscarTiposPrueba();
        TipoPrueba actual = tipos.stream().filter(tipo -> tipo.seLlama(limpio)).findFirst()
                .orElseThrow(() -> new TipoPruebaNoEncontradoException("No existe el tipo de prueba " + limpio + "."));
        boolean quedaOtroDisponible = tipos.stream().anyMatch(tipo -> tipo.disponible() && !tipo.seLlama(limpio));
        if (!disponible && !quedaOtroDisponible) {
            throw new DatosParametrosInvalidosException("Debe quedar al menos un tipo de prueba disponible.");
        }
        // Se conserva el nombre tal como se dio de alta.
        TipoPrueba modificado = new TipoPrueba(actual.nombre(), admiteSeguimiento, disponible);
        parametros.guardarTipoPrueba(modificado);
        return modificado;
    }

    /** Se valida el mismo texto que se guarda: {@code trim()} quita también los caracteres de control. */
    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.trim().isBlank()) {
            throw new DatosParametrosInvalidosException("El nombre del tipo de prueba es obligatorio.");
        }
        return nombre.trim();
    }

    private static boolean minutoExacto(LocalTime hora) {
        return hora.getSecond() == 0 && hora.getNano() == 0;
    }
}
