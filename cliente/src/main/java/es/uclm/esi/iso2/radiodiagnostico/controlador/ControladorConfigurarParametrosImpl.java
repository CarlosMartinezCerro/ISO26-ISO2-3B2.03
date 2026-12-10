package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.ClienteConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoParametros;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConfigurarParametros;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Controlador del cliente para el CdU33 (D-026). Comprueba que la vista tenga los datos completos antes de llamar
 * al servidor; las reglas (duraciones permitidas, tramos, duplicados...) las comprueba el servidor. Tras un cambio
 * correcto recarga los parámetros, como el CdU30 refresca la tabla.
 */
public class ControladorConfigurarParametrosImpl implements ControladorConfigurarParametros {

    /** La misma longitud máxima que comprueba el servidor. */
    static final int LONGITUD_MAXIMA_NOMBRE = 100;

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_HORARIO_INCOMPLETO =
            "Indique la hora de apertura y la de cierre (hh:mm) y la duración de las citas.";
    static final String MENSAJE_TIPO_INCOMPLETO = "Indique el nombre del tipo de prueba.";
    static final String MENSAJE_NOMBRE_LARGO =
            "El nombre no puede tener más de " + LONGITUD_MAXIMA_NOMBRE + " caracteres.";
    static final String MENSAJE_SIN_SELECCION = "Seleccione un tipo de prueba de la tabla.";

    private final VistaConfigurarParametros vista;
    private final ClienteConfiguracion cliente;

    public ControladorConfigurarParametrosImpl(VistaConfigurarParametros vista, ClienteConfiguracion cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void cargar() {
        try {
            mostrar(consultar());
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    @Override
    public void cambiarHorario() {
        DatosHorario datos = vista.obtenerHorario();
        if (datos == null) {
            vista.mostrarError(MENSAJE_HORARIO_INCOMPLETO);
            return;
        }
        cambiar(() -> cliente.cambiarHorario(datos));
    }

    @Override
    public void restablecerHorario() {
        cambiar(cliente::restablecerHorario);
    }

    @Override
    public void darDeAltaTipoPrueba() {
        DatosTipoPrueba datos = vista.obtenerNuevoTipo();
        if (datos == null) {
            vista.mostrarError(MENSAJE_TIPO_INCOMPLETO);
            return;
        }
        if (datos.nombre().trim().length() > LONGITUD_MAXIMA_NOMBRE) {
            vista.mostrarError(MENSAJE_NOMBRE_LARGO);
            return;
        }
        cambiar(() -> cliente.darDeAltaTipoPrueba(datos));
    }

    @Override
    public void modificarTipoPrueba() {
        DatosTipoPrueba datos = vista.obtenerCambioTipo();
        if (datos == null) {
            vista.mostrarError(MENSAJE_SIN_SELECCION);
            return;
        }
        cambiar(() -> cliente.modificarTipoPrueba(datos));
    }

    /** Envía el cambio; si sale bien muestra el éxito y recarga (si la recarga falla, se avisa después). */
    private void cambiar(Supplier<ResultadoConfiguracion> envio) {
        try {
            ResultadoConfiguracion resultado = envio.get();
            if (resultado == null) {
                throw sinRespuesta();
            }
            if (!resultado.correcto()) {
                vista.mostrarError(resultado.mensaje());
                return;
            }
            vista.mostrarExito(resultado.mensaje());
            mostrar(consultar());
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }

    private ResultadoParametros consultar() {
        ResultadoParametros resultado = cliente.consultar();
        if (resultado == null) {
            throw sinRespuesta();
        }
        return resultado;
    }

    private void mostrar(ResultadoParametros resultado) {
        if (resultado.correcto()) {
            vista.mostrarParametros(resultado.horario(), resultado.tiposPrueba());
        } else {
            vista.mostrarParametros(null, List.of());
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Una respuesta nula del cliente se trata como un error de conexión, como en el CdU26 y el CdU30. */
    private static ErrorComunicacionException sinRespuesta() {
        return new ErrorComunicacionException("El servidor no ha devuelto ninguna respuesta", null);
    }
}
