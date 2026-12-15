package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.util.List;
import java.util.Optional;

/** Persistencia de los parámetros del sistema (CdU33). */
public interface ParametrosRepositorio {

    /** @return el horario configurado, o vacío si no se ha configurado nunca (se usa el de por defecto) */
    Optional<HorarioCitacion> buscarHorario();

    void guardarHorario(HorarioCitacion horario);

    /** Borra el horario configurado: a partir de entonces se usa el de por defecto. */
    void borrarHorario();

    /** Todos los tipos de prueba, en el orden en que se dieron de alta. */
    List<TipoPrueba> buscarTiposPrueba();

    /** Guarda el tipo, sustituyendo el que tenga exactamente el mismo nombre. */
    void guardarTipoPrueba(TipoPrueba tipo);
}
