package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaRealizarPrueba;
import java.util.Objects;

public class ControladorRealizarPruebaImpl implements ControladorRealizarPrueba {
    static final String MENSAJE_SIN_CONEXION = "No se ha podido completar la operación con el servidor. Inténtelo de nuevo más tarde.";
    private final VistaRealizarPrueba vista;
    private final ClienteRealizacionPrueba cliente;
    private CitaPaciente citaSeleccionada;
    private boolean envioEnCurso;

    public ControladorRealizarPruebaImpl(VistaRealizarPrueba vista, ClienteRealizacionPrueba cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void buscarCita() {
        String id = vista.obtenerIdCita();
        if (id == null || id.isBlank()) {
            vista.mostrarError("Indique el identificador de la cita.");
            return;
        }
        try {
            citaSeleccionada = cliente.buscarCita(id.trim());
            vista.mostrarCita(citaSeleccionada);
        } catch (ErrorComunicacionException e) {
            citaSeleccionada = null;
            vista.mostrarError(e.getMessage());
        }
    }

    @Override
    public void registrarRealizacion() {
        if (envioEnCurso) {
            return;
        }
        if (citaSeleccionada == null) {
            vista.mostrarError("Busque una cita antes de registrar su realización.");
            return;
        }
        String idFormulario = vista.obtenerIdCita();
        if (idFormulario == null || !citaSeleccionada.id().equals(idFormulario.trim())) {
            citaSeleccionada = null;
            vista.mostrarError("Vuelva a buscar la cita antes de registrar su realización.");
            return;
        }
        String id = citaSeleccionada.id();
        envioEnCurso = true;
        vista.setEnvioEnCurso(true);
        try {
            CitaPaciente realizada = cliente.registrarRealizacion(id,
                    new DatosRealizacionPrueba(vista.obtenerIncidencias()));
            citaSeleccionada = realizada;
            vista.mostrarCita(realizada);
            vista.mostrarExito("La realización de la prueba se ha registrado correctamente.");
        } catch (ErrorComunicacionException e) {
            vista.mostrarError(e.getMessage() == null ? MENSAJE_SIN_CONEXION : e.getMessage());
        } finally {
            envioEnCurso = false;
            vista.setEnvioEnCurso(false);
        }
    }
}
