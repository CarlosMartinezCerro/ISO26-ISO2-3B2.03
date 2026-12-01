package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CdU20 · CitaRepositorioMySql")
class CitaRepositorioMySqlCdU20Test {
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 30, 10, 0);

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @Test
        @DisplayName("RM-EU-01 · actualiza estado e inserta realización en una transacción")
        void registraEnUnaTransaccion() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement actualizar = mock(PreparedStatement.class);
            PreparedStatement insertar = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(actualizar, insertar);
            when(actualizar.executeUpdate()).thenReturn(1);
            when(insertar.executeUpdate()).thenReturn(1);
            CitaRepositorio repositorio = new CitaRepositorioMySql(dataSource);

            boolean guardada = repositorio.registrarRealizacion(cita(EstadoCita.REALIZADA),
                    new RealizacionPrueba("cita-1", "Retraso"));

            assertTrue(guardada);
            verify(connection).setAutoCommit(false);
            verify(actualizar).setString(1, "REALIZADA");
            verify(actualizar).setString(3, "ASIGNADA");
            verify(insertar).setString(1, "cita-1");
            verify(insertar).setString(2, "Retraso");
            verify(connection).commit();
        }

        @Test
        @DisplayName("RM-EU-02 · devuelve la realización asociada a la cita")
        void buscaRealizacion() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement statement = mock(PreparedStatement.class);
            ResultSet resultado = mock(ResultSet.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(statement);
            when(statement.executeQuery()).thenReturn(resultado);
            when(resultado.next()).thenReturn(true);
            when(resultado.getString("id_cita")).thenReturn("cita-1");
            when(resultado.getString("incidencias")).thenReturn("Retraso");

            Optional<RealizacionPrueba> encontrada = new CitaRepositorioMySql(dataSource)
                    .buscarRealizacionPorCita("cita-1");

            assertEquals(new RealizacionPrueba("cita-1", "Retraso"), encontrada.orElseThrow());
        }
    }

    @Nested
    @DisplayName("Valores no elegibles y conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("RM-CJ-01 · si el UPDATE no encuentra cita elegible revierte y no inserta")
        void noActualizaCitaNoElegible() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement actualizar = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(actualizar);
            when(actualizar.executeUpdate()).thenReturn(0);

            assertFalse(new CitaRepositorioMySql(dataSource).registrarRealizacion(
                    cita(EstadoCita.REALIZADA), new RealizacionPrueba("cita-1", null)));

            verify(connection).rollback();
            verify(connection, never()).commit();
        }

        @Test
        @DisplayName("RM-CJ-02 · un fallo al insertar revierte la actualización y se informa")
        void rollbackSiFallaInsertarRealizacion() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement actualizar = mock(PreparedStatement.class);
            PreparedStatement insertar = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(actualizar, insertar);
            when(actualizar.executeUpdate()).thenReturn(1);
            doThrow(new SQLException("fallo insert")).when(insertar).executeUpdate();

            assertThrows(IllegalStateException.class, () -> new CitaRepositorioMySql(dataSource)
                    .registrarRealizacion(cita(EstadoCita.REALIZADA), new RealizacionPrueba("cita-1", null)));

            verify(connection).rollback();
            verify(connection, never()).commit();
        }
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM", FECHA, "Sala 1", estado);
    }
}
