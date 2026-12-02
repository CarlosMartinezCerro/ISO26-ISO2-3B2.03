package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.List;

/** Guarda las cancelaciones del CdU27, para los informes de cancelaciones (RF-23). */
public interface CancelacionRepositorio {

    void guardar(Cancelacion cancelacion);

    List<Cancelacion> buscarTodas();
}
