package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Parámetros en memoria. Empieza sin horario configurado y con el catálogo por defecto. */
public class ParametrosRepositorioEnMemoria implements ParametrosRepositorio {

    private HorarioCitacion horario;
    private final Map<String, TipoPrueba> tipos = new LinkedHashMap<>();

    public ParametrosRepositorioEnMemoria() {
        TipoPrueba.POR_DEFECTO.forEach(tipo -> tipos.put(tipo.nombre(), tipo));
    }

    @Override
    public synchronized Optional<HorarioCitacion> buscarHorario() {
        return Optional.ofNullable(horario);
    }

    @Override
    public synchronized void guardarHorario(HorarioCitacion nuevo) {
        horario = Objects.requireNonNull(nuevo, "El horario es obligatorio");
    }

    @Override
    public synchronized void borrarHorario() {
        horario = null;
    }

    @Override
    public synchronized List<TipoPrueba> buscarTiposPrueba() {
        return List.copyOf(tipos.values());
    }

    @Override
    public synchronized void guardarTipoPrueba(TipoPrueba tipo) {
        Objects.requireNonNull(tipo, "El tipo de prueba es obligatorio");
        tipos.put(tipo.nombre(), tipo);
    }
}
