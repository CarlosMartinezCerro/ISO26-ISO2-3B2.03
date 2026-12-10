package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGestionarHuecos;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Supplier;

public class ControladorGestionarHuecosImpl implements ControladorGestionarHuecos {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DIA_INCOMPLETO = "Indique el DNI del médico y una fecha válida (dd/mm/aaaa).";
    static final String MENSAJE_SIN_HUECO = "Seleccione un hueco de la tabla.";
    static final String MENSAJE_NO_LIBRE = "Solo se pueden bloquear huecos libres.";
    static final String MENSAJE_NO_BLOQUEADO = "Solo se pueden desbloquear huecos bloqueados.";
    static final String MENSAJE_SIN_MOTIVO = "Indique el motivo del bloqueo.";

    private final VistaGestionarHuecos vista;
    private final ClienteHuecosAgenda cliente;

    public ControladorGestionarHuecosImpl(VistaGestionarHuecos vista, ClienteHuecosAgenda cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void consultarHuecos() {
        String dni = vista.obtenerDniMedico();
        LocalDate fecha = vista.obtenerFecha();
        if (vacio(dni) || fecha == null) {
            vista.mostrarError(MENSAJE_DIA_INCOMPLETO);
            return;
        }
        ResultadoHuecosAgenda resultado = llamar(() -> cliente.consultarHuecos(dni, fecha));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarHuecos(resultado.agenda(), resultado.huecos());
        } else {
            // Sin agenda (o con error) no se deja en pantalla la de otra consulta.
            vista.limpiarHuecos();
            vista.mostrarError(resultado.mensaje());
        }
    }

    @Override
    public void bloquearHueco() {
        String dni = vista.obtenerDniMedico();
        LocalDate fecha = vista.obtenerFecha();
        Hueco hueco = vista.obtenerHuecoSeleccionado();
        String motivo = vista.obtenerMotivo();
        if (vacio(dni) || fecha == null) {
            vista.mostrarError(MENSAJE_DIA_INCOMPLETO);
        } else if (hueco == null) {
            vista.mostrarError(MENSAJE_SIN_HUECO);
        } else if (!hueco.estaLibre()) {
            vista.mostrarError(MENSAJE_NO_LIBRE);
        } else if (vacio(motivo)) {
            vista.mostrarError(MENSAJE_SIN_MOTIVO);
        } else {
            actualizar(llamar(() -> cliente.bloquearHueco(dni, fecha, hueco.horaInicio(), motivo)));
        }
    }

    @Override
    public void desbloquearHueco() {
        String dni = vista.obtenerDniMedico();
        LocalDate fecha = vista.obtenerFecha();
        Hueco hueco = vista.obtenerHuecoSeleccionado();
        if (vacio(dni) || fecha == null) {
            vista.mostrarError(MENSAJE_DIA_INCOMPLETO);
        } else if (hueco == null) {
            vista.mostrarError(MENSAJE_SIN_HUECO);
        } else if (!hueco.estaBloqueado()) {
            vista.mostrarError(MENSAJE_NO_BLOQUEADO);
        } else {
            actualizar(llamar(() -> cliente.desbloquearHueco(dni, fecha, hueco.horaInicio())));
        }
    }

    /** Tras bloquear o desbloquear: se refresca la tabla y se avisa, o se muestra el rechazo del servidor. */
    private void actualizar(ResultadoHuecosAgenda resultado) {
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarHuecos(resultado.agenda(), resultado.huecos());
            vista.mostrarExito(resultado.mensaje());
        } else {
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Llama al servidor; si no hay conexión o no responde nada, avisa y devuelve null. */
    private ResultadoHuecosAgenda llamar(Supplier<ResultadoHuecosAgenda> llamada) {
        try {
            ResultadoHuecosAgenda resultado = llamada.get();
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
