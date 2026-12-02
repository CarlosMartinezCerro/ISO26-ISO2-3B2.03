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
        @DisplayName("SQL-EU-01 · actualiza estado e inserta realización en una transacción")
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
            verify(actualizar).close();
            verify(insertar).close();
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-EU-02 · devuelve la realización asociada a la cita")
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
            verify(resultado).close();
            verify(statement).close();
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-EU-03 · la búsqueda sin fila devuelve Optional vacío y cierra recursos")
        void buscaRealizacionAusente() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement statement = mock(PreparedStatement.class);
            ResultSet resultado = mock(ResultSet.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(statement);
            when(statement.executeQuery()).thenReturn(resultado);
            when(resultado.next()).thenReturn(false);

            Optional<RealizacionPrueba> encontrada = new CitaRepositorioMySql(dataSource)
                    .buscarRealizacionPorCita("cita-1");

            assertTrue(encontrada.isEmpty());
            verify(resultado).close();
            verify(statement).close();
            verify(connection).close();
        }
    }

    @Nested
    @DisplayName("Valores no elegibles y conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("SQL-CJ-01 · si el UPDATE no encuentra cita elegible revierte y no inserta")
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
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-CJ-03 · un fallo al insertar revierte la actualización y se informa")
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
            verify(actualizar).close();
            verify(insertar).close();
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-CJ-02 · SQLException durante UPDATE revierte y se propaga como estado ilegal")
        void rollbackSiFallaUpdate() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement actualizar = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(actualizar);
            doThrow(new SQLException("fallo update")).when(actualizar).executeUpdate();

            assertThrows(IllegalStateException.class, () -> new CitaRepositorioMySql(dataSource)
                    .registrarRealizacion(cita(EstadoCita.REALIZADA), new RealizacionPrueba("cita-1", null)));

            verify(connection).rollback();
            verify(connection, never()).commit();
            verify(actualizar).close();
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-CJ-04 · SQLException al abrir conexión se informa")
        void errorAlAbrirConexion() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            when(dataSource.getConnection()).thenThrow(new SQLException("sin conexión"));

            assertThrows(IllegalStateException.class, () -> new CitaRepositorioMySql(dataSource)
                    .registrarRealizacion(cita(EstadoCita.REALIZADA), new RealizacionPrueba("cita-1", null)));
        }

        @Test
        @DisplayName("SQL-CJ-05 · SQLException en SELECT se informa y cierra recursos")
        void errorAlBuscar() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            Connection connection = mock(Connection.class);
            PreparedStatement statement = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(statement);
            when(statement.executeQuery()).thenThrow(new SQLException("fallo select"));

            assertThrows(IllegalStateException.class,
                    () -> new CitaRepositorioMySql(dataSource).buscarRealizacionPorCita("cita-1"));

            verify(statement).close();
            verify(connection).close();
        }

        @Test
        @DisplayName("SQL-CJ-06 · cita null se rechaza antes de abrir conexión")
        void citaNula() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            CitaRepositorioMySql repositorio = new CitaRepositorioMySql(dataSource);

            assertThrows(NullPointerException.class, () -> repositorio.registrarRealizacion(null,
                    new RealizacionPrueba("cita-1", null)));
            verify(dataSource, never()).getConnection();
        }

        @Test
        @DisplayName("SQL-CJ-07 · realización null se rechaza antes de abrir conexión")
        void realizacionNula() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            CitaRepositorioMySql repositorio = new CitaRepositorioMySql(dataSource);

            assertThrows(NullPointerException.class, () -> repositorio.registrarRealizacion(
                    cita(EstadoCita.REALIZADA), null));
            verify(dataSource, never()).getConnection();
        }

        @Test
        @DisplayName("SQL-CJ-08 · ids incompatibles se rechazan antes de conectar")
        void idsIncompatibles() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            CitaRepositorioMySql repositorio = new CitaRepositorioMySql(dataSource);

            assertThrows(IllegalArgumentException.class, () -> repositorio.registrarRealizacion(
                    cita(EstadoCita.REALIZADA), new RealizacionPrueba("otra-cita", null)));
            verify(dataSource, never()).getConnection();
        }

        @Test
        @DisplayName("SQL-CJ-09 · cita que no está REALIZADA se rechaza antes de conectar")
        void estadoIncompatible() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            CitaRepositorioMySql repositorio = new CitaRepositorioMySql(dataSource);

            assertThrows(IllegalArgumentException.class, () -> repositorio.registrarRealizacion(
                    cita(EstadoCita.ASIGNADA), new RealizacionPrueba("cita-1", null)));
            verify(dataSource, never()).getConnection();
        }
    }

    @Nested
    @DisplayName("Clases de equivalencia")
    class Equivalence {
        @Test
        @DisplayName("SQL-CT-01 · DataSource null se rechaza")
        void dataSourceObligatorio() {
            assertThrows(NullPointerException.class, () -> new CitaRepositorioMySql(null));
        }
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("cita-1", "sol-1", "12345678A", "RM", FECHA, "Sala 1", estado);
    }
}
