package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Lo que el CdU26 añade a CitaRepositorioMySql: historial de reprogramaciones y solapes. */
class CitaRepositorioMySqlCdU26Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Cita REPROGRAMADA = new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía",
            FECHA, "SALA-RX-1", EstadoCita.ASIGNADA, "Avería del equipo", 2);

    private Connection connection;
    private PreparedStatement statement;
    private ResultSet resultado;
    private CitaRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        resultado = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultado);

        repositorio = new CitaRepositorioMySql(dataSource);
    }

    @Test
    void guardarInsertaElHistorial() throws Exception {
        repositorio.guardar(REPROGRAMADA);

        verify(statement).setString(8, "Avería del equipo");
        verify(statement).setInt(9, 2);
        verify(statement).executeUpdate();
    }

    @Test
    void actualizarGuardaElHistorialSinPoderBorrarlo() throws Exception {
        repositorio.actualizar(REPROGRAMADA);

        verify(connection).prepareStatement(contains("COALESCE(?, motivo_cambio)"));
        verify(connection).prepareStatement(contains("GREATEST(num_reprogramaciones, ?)"));
        verify(statement).setString(7, "Avería del equipo");
        verify(statement).setInt(8, 2);
        verify(statement).setString(9, "CITA-1");
    }

    @Test
    void leeElHistorial() throws Exception {
        when(resultado.next()).thenReturn(true);
        when(resultado.getString("id")).thenReturn("CITA-1");
        when(resultado.getString("id_solicitud")).thenReturn("SOL-1");
        when(resultado.getString("dni_paciente")).thenReturn("FICTICIO-001");
        when(resultado.getString("tipo_prueba")).thenReturn("Radiografía");
        when(resultado.getTimestamp("fecha_hora")).thenReturn(Timestamp.valueOf(FECHA));
        when(resultado.getString("sala")).thenReturn("SALA-RX-1");
        when(resultado.getString("estado")).thenReturn("ASIGNADA");
        when(resultado.getString("motivo_cambio")).thenReturn("Avería del equipo");
        when(resultado.getInt("num_reprogramaciones")).thenReturn(2);

        assertEquals(REPROGRAMADA, repositorio.buscarPorId("CITA-1").orElseThrow());
    }

    @Test
    void buscaSolapesEnLaSalaSinContarLaPropiaCita() throws Exception {
        when(resultado.next()).thenReturn(true);
        when(resultado.getInt(1)).thenReturn(1);

        assertTrue(repositorio.existeSolapamiento("SALA-RX-1", FECHA, Cita.DURACION, "CITA-1"));

        verify(statement).setString(1, "SALA-RX-1");
        verify(statement).setString(2, "CITA-1");
        verify(statement).setTimestamp(3, Timestamp.valueOf(FECHA.plusMinutes(30)));
        verify(statement).setTimestamp(4, Timestamp.valueOf(FECHA.minusMinutes(30)));
    }

    @Test
    void sinCitasEnElIntervaloNoHaySolape() throws Exception {
        when(resultado.next()).thenReturn(true);
        when(resultado.getInt(1)).thenReturn(0);

        assertFalse(repositorio.existeSolapamiento("SALA-RX-1", FECHA, Cita.DURACION, "CITA-1"));
    }

    @Test
    void falloAlBuscarSolapesNoMuestraElErrorSql() throws Exception {
        when(statement.executeQuery()).thenThrow(new SQLException("detalle interno"));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repositorio.existeSolapamiento("SALA-RX-1", FECHA, Cita.DURACION, "CITA-1"));

        assertEquals("No se pudo comprobar la disponibilidad de la sala.", error.getMessage());
    }
}
