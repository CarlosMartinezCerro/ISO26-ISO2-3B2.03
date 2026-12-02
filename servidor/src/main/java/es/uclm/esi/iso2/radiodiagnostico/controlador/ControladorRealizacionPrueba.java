package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioRealizacionPrueba;
import java.util.Objects;

public class ControladorRealizacionPrueba {
    private final ServicioRealizacionPrueba servicio;

    public ControladorRealizacionPrueba(ServicioRealizacionPrueba servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
    }

    public Cita buscarCita(String idCita) {
        return servicio.buscarCita(idCita);
    }

    public Cita registrarRealizacion(String idCita, DatosRealizacionPrueba datos) {
        return servicio.registrarRealizacion(idCita, datos);
    }
}
