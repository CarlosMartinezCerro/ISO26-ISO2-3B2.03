package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.encuesta.ClienteEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.DatosEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ResultadoEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaResponderEncuesta;
import java.util.Objects;

/** Implementación del controlador del CdU9 (MVC, D-007). */
public class ControladorResponderEncuestaImpl implements ControladorResponderEncuesta {

    static final String MENSAJE_SIN_CITA = "Indique el código de la cita.";
    static final String MENSAJE_SIN_DNI = "Indique su DNI.";
    static final String MENSAJE_SIN_RESPONDER = "Responda a las cuatro preguntas de la encuesta.";
    static final String MENSAJE_COMENTARIO_LARGO = "El comentario no puede tener más de 500 caracteres.";
    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final int MAXIMO_COMENTARIO = 500;

    private final VistaResponderEncuesta vista;
    private final ClienteEncuestas cliente;

    public ControladorResponderEncuestaImpl(VistaResponderEncuesta vista, ClienteEncuestas cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void enviar() {
        String idCita = vista.obtenerIdCita();
        if (idCita == null || idCita.isBlank()) {
            vista.mostrarError(MENSAJE_SIN_CITA);
            return;
        }
        String dni = vista.obtenerDniPaciente();
        if (dni == null || dni.isBlank()) {
            vista.mostrarError(MENSAJE_SIN_DNI);
            return;
        }
        Integer atencion = vista.obtenerAtencion();
        Integer puntualidad = vista.obtenerPuntualidad();
        Integer instalaciones = vista.obtenerInstalaciones();
        Integer informacion = vista.obtenerInformacion();
        if (atencion == null || puntualidad == null || instalaciones == null || informacion == null) {
            vista.mostrarError(MENSAJE_SIN_RESPONDER);
            return;
        }
        String comentario = vista.obtenerComentario();
        // PF-3: cuenta el comentario sin los espacios de los extremos, como el servidor.
        if (comentario != null && comentario.trim().length() > MAXIMO_COMENTARIO) {
            vista.mostrarError(MENSAJE_COMENTARIO_LARGO);
            return;
        }
        try {
            ResultadoEncuesta resultado = cliente.responder(new DatosEncuesta(idCita.trim(), dni.trim(), atencion,
                    puntualidad, instalaciones, informacion, comentario));
            // PF-4: un resultado sin mensaje no se puede mostrar; se trata como fallo de comunicación.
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
