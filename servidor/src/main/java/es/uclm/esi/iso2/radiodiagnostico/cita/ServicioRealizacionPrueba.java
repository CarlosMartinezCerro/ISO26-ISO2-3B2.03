package es.uclm.esi.iso2.radiodiagnostico.cita;

public interface ServicioRealizacionPrueba {
    Cita buscarCita(String idCita);

    Cita registrarRealizacion(String idCita, DatosRealizacionPrueba datos);
}
