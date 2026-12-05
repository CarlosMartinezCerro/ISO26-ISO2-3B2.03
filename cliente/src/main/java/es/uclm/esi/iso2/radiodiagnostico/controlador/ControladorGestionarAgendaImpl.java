package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarAgenda;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Supplier;

public class ControladorGestionarAgendaImpl implements ControladorGestionarAgenda {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DIA_INCOMPLETO = "Indique el DNI del médico y una fecha válida (dd/mm/aaaa).";
    static final String MENSAJE_DATOS_INCOMPLETOS =
            "Indique el DNI del médico, una fecha válida (dd/mm/aaaa), la hora de inicio, la hora de fin y la sala.";

    private final VistaGestionarAgenda vista;
    private final ClienteAgendaMedico cliente;

    public ControladorGestionarAgendaImpl(VistaGestionarAgenda vista, ClienteAgendaMedico cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void consultarAgenda() {
        String dni = vista.obtenerDniMedico();
        LocalDate fecha = vista.obtenerFecha();
        if (vacio(dni) || fecha == null) {
            vista.mostrarError(MENSAJE_DIA_INCOMPLETO);
            return;
        }
        ResultadoAgendaMedico resultado = llamar(() -> cliente.consultarAgenda(dni, fecha));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarAgenda(resultado.agenda(), resultado.citas());
        } else {
            // Sin agenda (o con error) no se deja en pantalla la de otra consulta.
            vista.limpiarAgenda();
            vista.mostrarError(resultado.mensaje());
        }
    }

    @Override
    public void guardarAgenda() {
        DatosAgendaMedico datos = vista.obtenerDatosAgenda();
        if (datos == null) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        ResultadoAgendaMedico resultado = llamar(() -> cliente.definirAgenda(datos));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarAgenda(resultado.agenda(), resultado.citas());
            vista.mostrarExito(resultado.mensaje());
        } else {
            vista.mostrarError(resultado.mensaje());
        }
    }

    @Override
    public void cerrarAgenda() {
        String dni = vista.obtenerDniMedico();
        LocalDate fecha = vista.obtenerFecha();
        if (vacio(dni) || fecha == null) {
            vista.mostrarError(MENSAJE_DIA_INCOMPLETO);
            return;
        }
        // Cerrar no se puede deshacer: se pide confirmación antes de llamar al servidor.
        if (!vista.confirmarCierre(dni, fecha)) {
            return;
        }
        ResultadoAgendaMedico resultado = llamar(() -> cliente.cerrarAgenda(dni, fecha));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.limpiarAgenda();
            vista.mostrarExito(resultado.mensaje());
        } else {
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Llama al servidor; si no hay conexión o no responde nada, avisa y devuelve null. */
    private ResultadoAgendaMedico llamar(Supplier<ResultadoAgendaMedico> llamada) {
        try {
            ResultadoAgendaMedico resultado = llamada.get();
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            }
            return resultado;
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
            return null;
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
