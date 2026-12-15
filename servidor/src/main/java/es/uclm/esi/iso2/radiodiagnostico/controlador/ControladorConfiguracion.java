package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosParametrosInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoParametros;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ServicioConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import java.util.Objects;

/**
 * Controlador del servidor para el CdU33 · Configurar parámetros (D-026).
 * Recibe las peticiones del cliente, llama al modelo y convierte sus
 * excepciones en respuestas con un mensaje que el cliente puede mostrar.
 * No captura {@link es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPruebaNoEncontradoException} ni los
 * fallos de la base de datos ({@link IllegalStateException}): {@link RutasConfiguracion} responde 404 o 500,
 * como el CdU30.
 */
public class ControladorConfiguracion {

    static final String ERROR_CONSULTA = "No se han podido consultar los parámetros. Inténtelo de nuevo más tarde.";
    static final String ERROR_CAMBIO = "No se ha podido guardar el parámetro. Inténtelo de nuevo más tarde.";

    private final ServicioConfiguracion servicio;

    public ControladorConfiguracion(ServicioConfiguracion servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de configuración es obligatorio");
    }

    public ResultadoParametros consultar() {
        return new ResultadoParametros(true, "Parámetros del sistema.", servicio.horario(), servicio.tiposPrueba());
    }

    public ResultadoConfiguracion cambiarHorario(DatosHorario datos) {
        try {
            HorarioCitacion horario = servicio.cambiarHorario(datos.horaApertura(), datos.horaCierre(),
                    datos.duracionMinutos());
            return new ResultadoConfiguracion(true, "Horario actualizado: " + horario.describir() + ".");
        } catch (DatosParametrosInvalidosException e) {
            return ResultadoConfiguracion.error(e.getMessage());
        }
    }

    public ResultadoConfiguracion restablecerHorario() {
        HorarioCitacion horario = servicio.restablecerHorario();
        return new ResultadoConfiguracion(true, "Horario restablecido: " + horario.describir() + ".");
    }

    public ResultadoConfiguracion darDeAltaTipoPrueba(DatosTipoPrueba datos) {
        try {
            TipoPrueba tipo = servicio.darDeAltaTipoPrueba(datos.nombre(), datos.admiteSeguimiento());
            return new ResultadoConfiguracion(true, "Tipo de prueba " + tipo.nombre() + " dado de alta.");
        } catch (DatosParametrosInvalidosException e) {
            return ResultadoConfiguracion.error(e.getMessage());
        }
    }

    public ResultadoConfiguracion modificarTipoPrueba(String nombre, DatosTipoPrueba datos) {
        try {
            TipoPrueba tipo = servicio.modificarTipoPrueba(nombre, datos.disponible(), datos.admiteSeguimiento());
            return new ResultadoConfiguracion(true, "Tipo de prueba " + tipo.nombre() + " actualizado: "
                    + (tipo.disponible() ? "disponible" : "no disponible") + ", "
                    + (tipo.admiteSeguimiento() ? "admite" : "no admite") + " seguimiento.");
        } catch (DatosParametrosInvalidosException e) {
            return ResultadoConfiguracion.error(e.getMessage());
        }
    }
}
