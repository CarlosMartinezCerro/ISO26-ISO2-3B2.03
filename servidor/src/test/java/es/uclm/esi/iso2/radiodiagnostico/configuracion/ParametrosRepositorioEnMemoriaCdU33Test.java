package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** CdU33, unidad MR. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.4 y 6.4). */
@DisplayName("CdU33 · ParametrosRepositorioEnMemoria")
class ParametrosRepositorioEnMemoriaCdU33Test {

    private static final HorarioCitacion HORARIO = new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);

    private final ParametrosRepositorioEnMemoria repositorio = new ParametrosRepositorioEnMemoria();

    @Test
    @DisplayName("MR-EU-01: estado inicial")
    void estadoInicial() {
        assertEquals(Optional.empty(), repositorio.buscarHorario());
        assertEquals(TipoPrueba.POR_DEFECTO, repositorio.buscarTiposPrueba());
    }

    @Test
    @DisplayName("MR-EU-02: guardar y leer el horario")
    void guardarHorario() {
        repositorio.guardarHorario(HORARIO);

        assertEquals(Optional.of(HORARIO), repositorio.buscarHorario());
    }

    @Test
    @DisplayName("MR-EU-03: borrar el horario")
    void borrarHorario() {
        repositorio.guardarHorario(HORARIO);
        repositorio.borrarHorario();

        assertEquals(Optional.empty(), repositorio.buscarHorario());
    }

    @Test
    @DisplayName("MR-EU-04 = MR-DC-01 (añade): un tipo nuevo va al final")
    void tipoNuevo() {
        TipoPrueba nuevo = new TipoPrueba("Densitometría", true, true);
        repositorio.guardarTipoPrueba(nuevo);

        List<TipoPrueba> esperados = new ArrayList<>(TipoPrueba.POR_DEFECTO);
        esperados.add(nuevo);
        assertEquals(esperados, repositorio.buscarTiposPrueba());
    }

    @Test
    @DisplayName("MR-EU-05 = MR-DC-01 (sustituye): un tipo existente se sustituye en su posición")
    void tipoExistente() {
        TipoPrueba tac = new TipoPrueba("TAC", true, false);
        repositorio.guardarTipoPrueba(tac);

        List<TipoPrueba> tipos = repositorio.buscarTiposPrueba();
        assertEquals(5, tipos.size());
        assertEquals(tac, tipos.get(3));
    }

    @Test
    @DisplayName("MR-EU-06: guardar un horario null")
    void horarioNulo() {
        assertThrows(NullPointerException.class, () -> repositorio.guardarHorario(null));
    }

    @Test
    @DisplayName("MR-EU-07: guardar un tipo null")
    void tipoNulo() {
        assertThrows(NullPointerException.class, () -> repositorio.guardarTipoPrueba(null));
    }

    @Test
    @DisplayName("MR-EU-08: la lista devuelta no se puede modificar")
    void listaInmutable() {
        List<TipoPrueba> tipos = repositorio.buscarTiposPrueba();

        assertThrows(UnsupportedOperationException.class, () -> tipos.add(new TipoPrueba("Densitometría", true, true)));
        assertEquals(TipoPrueba.POR_DEFECTO, repositorio.buscarTiposPrueba());
    }
}
