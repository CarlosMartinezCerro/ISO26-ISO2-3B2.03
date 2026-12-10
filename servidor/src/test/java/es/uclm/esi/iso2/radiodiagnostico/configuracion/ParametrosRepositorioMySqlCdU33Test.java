package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InOrder;

/**
 * CdU33, unidad QR. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.4 y 6.4).
 * La consulta SQL no se ejecuta: se comprueba lo que se envía a JDBC y cómo se interpreta la respuesta.
 */
@DisplayName("CdU33 · ParametrosRepositorioMySql")
class ParametrosRepositorioMySqlCdU33Test {

    private static final HorarioCitacion HORARIO = new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
    private static final TipoPrueba DENSITOMETRIA = new TipoPrueba("Densitometría", true, true);

    private Connection connection;
    private PreparedStatement statement;
    private ResultSet filas;
    private ParametrosRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        filas = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(filas);
        repositorio = new ParametrosRepositorioMySql(dataSource);
    }

    @Test
    @DisplayName("QR-EU-01 = QR-DC-01 (sin fila): sin horario guardado")
    void sinHorario() throws Exception {
        when(filas.next()).thenReturn(false);

        assertEquals(Optional.empty(), repositorio.buscarHorario());
        verify(statement).setInt(1, 1);
    }

    @Test
    @DisplayName("QR-EU-02 = QR-DC-01 (con fila): con horario guardado")
    void conHorario() throws Exception {
        when(filas.next()).thenReturn(true);
        when(filas.getTime("hora_apertura")).thenReturn(Time.valueOf(LocalTime.of(9, 0)));
        when(filas.getTime("hora_cierre")).thenReturn(Time.valueOf(LocalTime.of(14, 0)));
        when(filas.getInt("duracion_minutos")).thenReturn(60);

        assertEquals(Optional.of(HORARIO), repositorio.buscarHorario());
    }

    @Test
    @DisplayName("QR-EU-03: guardar el horario")
    void guardarHorario() throws Exception {
        repositorio.guardarHorario(HORARIO);

        verify(statement).setInt(1, 1);
        verify(statement).setTime(2, Time.valueOf(LocalTime.of(9, 0)));
        verify(statement).setTime(3, Time.valueOf(LocalTime.of(14, 0)));
        verify(statement).setInt(4, 60);
        verify(statement).executeUpdate();
    }

    @Test
    @DisplayName("QR-EU-04: borrar el horario")
    void borrarHorario() throws Exception {
        repositorio.borrarHorario();

        verify(connection).prepareStatement(contains("DELETE FROM parametro_horario"));
        verify(statement).setInt(1, 1);
        verify(statement).executeUpdate();
    }

    @Test
    @DisplayName("QR-EU-05 = QR-DC-02 (con filas): leer el catálogo en el orden de las filas")
    void leerCatalogo() throws Exception {
        when(filas.next()).thenReturn(true, true, false);
        when(filas.getString("nombre")).thenReturn("TAC", "Radiografía");
        when(filas.getBoolean("admite_seguimiento")).thenReturn(true, false);
        when(filas.getBoolean("disponible")).thenReturn(false, true);

        assertEquals(List.of(new TipoPrueba("TAC", true, false), new TipoPrueba("Radiografía", false, true)),
                repositorio.buscarTiposPrueba());
    }

    @Test
    @DisplayName("QR-EU-06 = QR-DC-02 (sin filas): catálogo vacío, el por defecto (PX-2)")
    void catalogoVacio() throws Exception {
        when(filas.next()).thenReturn(false);

        assertEquals(TipoPrueba.POR_DEFECTO, repositorio.buscarTiposPrueba());
    }

    @Test
    @DisplayName("QR-EU-07: guardar un tipo")
    void guardarTipo() throws Exception {
        repositorio.guardarTipoPrueba(DENSITOMETRIA);

        verify(statement).setString(1, "Densitometría");
        verify(statement).setBoolean(2, true);
        verify(statement).setBoolean(3, true);
        verify(statement).executeUpdate();
    }

    @Test
    @DisplayName("QR-EU-08: falla la lectura del horario")
    void falloLeerHorario() throws Exception {
        when(statement.executeQuery()).thenThrow(new SQLException("detalle interno"));

        sinDetalles("No se pudo leer el horario.", repositorio::buscarHorario);
    }

    @Test
    @DisplayName("QR-EU-09: falla el guardado del horario")
    void falloGuardarHorario() throws Exception {
        when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

        sinDetalles("No se pudo guardar el horario.", () -> repositorio.guardarHorario(HORARIO));
    }

    @Test
    @DisplayName("QR-EU-10: falla el borrado del horario")
    void falloBorrar() throws Exception {
        when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

        sinDetalles("No se pudo restablecer el horario.", repositorio::borrarHorario);
    }

    @Test
    @DisplayName("QR-EU-11: falla la lectura del catálogo")
    void falloLeerCatalogo() throws Exception {
        when(statement.executeQuery()).thenThrow(new SQLException("detalle interno"));

        sinDetalles("No se pudo leer el catálogo de tipos de prueba.", repositorio::buscarTiposPrueba);
    }

    @Test
    @DisplayName("QR-EU-12: falla el guardado de un tipo")
    void falloGuardarTipo() throws Exception {
        when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

        sinDetalles("No se pudo guardar el tipo de prueba.", () -> repositorio.guardarTipoPrueba(DENSITOMETRIA));
    }

    @Test
    @DisplayName("QR-EU-13: las consultas")
    void consultas() throws Exception {
        when(filas.next()).thenReturn(false);
        repositorio.buscarTiposPrueba();
        repositorio.guardarHorario(HORARIO);
        repositorio.guardarTipoPrueba(DENSITOMETRIA);

        verify(connection).prepareStatement(contains("ORDER BY orden"));
        verify(connection, times(2)).prepareStatement(contains("ON DUPLICATE KEY UPDATE"));
    }

    @Test
    @DisplayName("QR-EU-14: el DataSource es obligatorio")
    void dataSourceObligatorio() {
        assertThrows(NullPointerException.class, () -> new ParametrosRepositorioMySql(null));
    }

    @Test
    @DisplayName("QR-EU-15 = QR-DC-03 (true) · PX-2: con la tabla vacía, se guardan antes los tipos por defecto")
    void primerTipoConTablaVacia() throws Exception {
        when(filas.next()).thenReturn(true);
        when(filas.getInt(1)).thenReturn(0);

        repositorio.guardarTipoPrueba(DENSITOMETRIA);

        verify(connection).prepareStatement(contains("SELECT COUNT(*) FROM tipo_prueba"));
        InOrder orden = inOrder(statement);
        for (TipoPrueba tipo : TipoPrueba.POR_DEFECTO) {
            orden.verify(statement).setString(1, tipo.nombre());
            orden.verify(statement).setBoolean(2, tipo.admiteSeguimiento());
            orden.verify(statement).setBoolean(3, tipo.disponible());
            orden.verify(statement).executeUpdate();
        }
        orden.verify(statement).setString(1, "Densitometría");
        orden.verify(statement).executeUpdate();
        verify(statement, times(6)).executeUpdate();
    }

    @Test
    @DisplayName("QR-DC-03 (false): con la tabla ya rellena, solo se guarda el tipo")
    void tablaConTipos() throws Exception {
        when(filas.next()).thenReturn(true);
        when(filas.getInt(1)).thenReturn(5);

        repositorio.guardarTipoPrueba(DENSITOMETRIA);

        verify(statement, times(1)).executeUpdate();
        verify(statement).setString(1, "Densitometría");
    }

    private static void sinDetalles(String mensaje, Executable llamada) {
        IllegalStateException error = assertThrows(IllegalStateException.class, llamada);
        assertEquals(mensaje, error.getMessage());
        assertFalse(error.getMessage().contains("detalle interno"));
    }
}
