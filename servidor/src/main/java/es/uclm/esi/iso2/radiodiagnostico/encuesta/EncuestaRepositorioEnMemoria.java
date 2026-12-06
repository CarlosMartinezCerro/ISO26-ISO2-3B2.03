package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Encuestas en memoria, cuando no se configura MySQL. */
public class EncuestaRepositorioEnMemoria implements EncuestaRepositorio {

    private final List<Encuesta> encuestas = new ArrayList<>();

    @Override
    public synchronized void guardar(Encuesta encuesta) {
        encuestas.add(Objects.requireNonNull(encuesta, "La encuesta es obligatoria"));
    }

    @Override
    public synchronized Optional<Encuesta> buscarPorCita(String idCita) {
        return encuestas.stream().filter(e -> e.idCita().equalsIgnoreCase(idCita)).findFirst();
    }

    @Override
    public synchronized List<Encuesta> buscarTodas() {
        return encuestas.stream()
                .sorted(Comparator.comparing(Encuesta::fechaRespuesta).reversed())
                .toList();
    }

    @Override
    public synchronized int contar() {
        return encuestas.size();
    }
}
