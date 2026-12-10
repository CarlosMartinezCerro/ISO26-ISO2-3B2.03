package es.uclm.esi.iso2.radiodiagnostico.configuracion;

/**
 * Comunicación del cliente con el servidor para el CdU33. Todos los métodos lanzan
 * {@link ErrorComunicacionException} si no se puede contactar con el servidor.
 */
public interface ClienteConfiguracion {

    ResultadoParametros consultar();

    ResultadoConfiguracion cambiarHorario(DatosHorario datos);

    ResultadoConfiguracion restablecerHorario();

    ResultadoConfiguracion darDeAltaTipoPrueba(DatosTipoPrueba datos);

    ResultadoConfiguracion modificarTipoPrueba(DatosTipoPrueba datos);
}
