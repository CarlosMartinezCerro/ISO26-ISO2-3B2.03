package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.notificacion.ClienteNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ResultadoNotificacion;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaNotificarInforme;
import java.util.Objects;

/** Implementación del controlador del CdU7 (MVC, D-007). */
public class ControladorNotificarInformeImpl implements ControladorNotificarInforme {

    static final String MENSAJE_SIN_INFORME = "Indique el número del informe.";
    static final String MENSAJE_INFORME_INVALIDO = "El número de informe debe ser un número entero mayor que 0.";
    static final String MENSAJE_SIN_CANAL = "Elija el canal por el que avisar al paciente.";
    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";

    private final VistaNotificarInforme vista;
    private final ClienteNotificacionInforme cliente;

    public ControladorNotificarInformeImpl(VistaNotificarInforme vista, ClienteNotificacionInforme cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void notificar() {
        String texto = vista.obtenerIdInforme();
        if (texto == null || texto.isBlank()) {
            vista.mostrarError(MENSAJE_SIN_INFORME);
            return;
        }
        long id;
        try {
            id = Long.parseLong(texto.trim());
        } catch (NumberFormatException e) {
            vista.mostrarError(MENSAJE_INFORME_INVALIDO);
            return;
        }
        if (id <= 0) {
            vista.mostrarError(MENSAJE_INFORME_INVALIDO);
            return;
        }
        String canal = vista.obtenerCanal();
        if (canal == null) {
            vista.mostrarError(MENSAJE_SIN_CANAL);
            return;
        }
        try {
            ResultadoNotificacion resultado = cliente.notificarInforme(id, canal);
            // PF-3: un resultado sin mensaje no se puede mostrar; se trata como fallo de comunicación.
            if (resultado == null || resultado.mensaje() == null || resultado.mensaje().isBlank()) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            } else if (resultado.correcto()) {
                vista.mostrarExito(resultado.mensaje());
                vista.limpiar();
            } else {
                vista.mostrarError(resultado.mensaje());
            }
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        }
    }
}
