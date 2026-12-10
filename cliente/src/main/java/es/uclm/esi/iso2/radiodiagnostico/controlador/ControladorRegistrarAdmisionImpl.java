package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import es.uclm.esi.iso2.radiodiagnostico.admision.ClienteAdmisiones;
import es.uclm.esi.iso2.radiodiagnostico.admision.ResultadoAdmision;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaRegistrarAdmision;
import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Supplier;

public class ControladorRegistrarAdmisionImpl implements ControladorRegistrarAdmision {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_DATOS_INCOMPLETOS = "Indique el código de la cita y el DNI del paciente.";
    static final String MENSAJE_SIN_FECHA = "Indique una fecha válida (dd/mm/aaaa).";

    private final VistaRegistrarAdmision vista;
    private final ClienteAdmisiones cliente;

    public ControladorRegistrarAdmisionImpl(VistaRegistrarAdmision vista, ClienteAdmisiones cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void registrarAdmision() {
        String idCita = vista.obtenerIdCita();
        String dni = vista.obtenerDniPaciente();
        if (vacio(idCita) || vacio(dni)) {
            vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS);
            return;
        }
        ResultadoAdmision resultado = llamar(() -> cliente.registrarAdmision(idCita, dni));
        if (resultado == null) {
            return;
        }
        if (!resultado.correcto()) {
            // Se dejan los campos para que el administrativo corrija lo que esté mal.
            vista.mostrarError(resultado.mensaje());
            return;
        }
        vista.limpiarFormulario();
        vista.mostrarExito(resultado.mensaje());
        Admision admision = resultado.admision();
        if (admision != null && admision.fechaHoraCita() != null) {
            // Se refresca la tabla con las admisiones del día de la cita (hoy).
            mostrar(admision.fechaHoraCita().toLocalDate(), false);
        }
    }

    @Override
    public void consultarAdmisiones() {
        LocalDate fecha = vista.obtenerFecha();
        if (fecha == null) {
            vista.mostrarError(MENSAJE_SIN_FECHA);
            return;
        }
        mostrar(fecha, true);
    }

    /** Pide las admisiones de ese día; los errores solo se avisan si la consulta la pidió el usuario. */
    private void mostrar(LocalDate fecha, boolean avisarErrores) {
        ResultadoAdmision resultado = avisarErrores
                ? llamar(() -> cliente.consultarAdmisiones(fecha))
                : silencioso(() -> cliente.consultarAdmisiones(fecha));
        if (resultado == null) {
            return;
        }
        if (resultado.correcto()) {
            vista.mostrarAdmisiones(fecha, resultado.admisiones());
        } else if (avisarErrores) {
            vista.mostrarError(resultado.mensaje());
        }
    }

    /** Llama al servidor; si no hay conexión o no responde nada, avisa y devuelve null. */
    private ResultadoAdmision llamar(Supplier<ResultadoAdmision> llamada) {
        try {
            ResultadoAdmision resultado = llamada.get();
            if (resultado == null) {
                vista.mostrarError(MENSAJE_SIN_CONEXION);
            }
            return resultado;
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(MENSAJE_SIN_CONEXION);
            return null;
        }
    }

    /** Igual que {@link #llamar}, pero sin avisar: la admisión ya se ha registrado y se ha dicho. */
    private static ResultadoAdmision silencioso(Supplier<ResultadoAdmision> llamada) {
        try {
            return llamada.get();
        } catch (ErrorComunicacionException e) {
            return null;
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
