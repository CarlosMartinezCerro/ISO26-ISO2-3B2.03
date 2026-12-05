package es.uclm.esi.iso2.radiodiagnostico.cita;

public interface ClienteRealizacionPrueba {
    CitaPaciente buscarCita(String idCita);

    CitaPaciente registrarRealizacion(String idCita, DatosRealizacionPrueba datos);
}
