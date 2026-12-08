package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.util.List;

/**
 * Lo que los demás casos de uso leen de la configuración (CdU33, D-026): el horario de citación y el
 * catálogo de tipos de prueba. Los servicios que no reciben una configuración usan {@link #POR_DEFECTO},
 * que son los valores que había fijados antes del CdU33, así que se comportan igual que antes.
 */
public interface ParametrosSistema {

    /** Los valores fijos anteriores al CdU33. */
    ParametrosSistema POR_DEFECTO = new ParametrosSistema() {
        @Override
        public HorarioCitacion horario() {
            return HorarioCitacion.POR_DEFECTO;
        }

        @Override
        public List<TipoPrueba> tiposPrueba() {
            return TipoPrueba.POR_DEFECTO;
        }
    };

    HorarioCitacion horario();

    /** Todos los tipos de prueba, disponibles o no, en el orden en que se dieron de alta. */
    List<TipoPrueba> tiposPrueba();

    /** Nombres de los tipos que los médicos pueden solicitar, en el orden del catálogo. */
    default List<String> tiposDisponibles() {
        return tiposPrueba().stream().filter(TipoPrueba::disponible).map(TipoPrueba::nombre).toList();
    }
}
