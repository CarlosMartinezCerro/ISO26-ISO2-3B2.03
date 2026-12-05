package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU01 · CitaRepositorioMySql")
class CitaRepositorioMySqlCdU01Test {

    @Nested
    @DisplayName("Each use")
    class EachUse {
        @ParameterizedTest(name = "{0}")
        @CsvFileSource(resources = "/cdu01/rq-each-use.csv", numLinesToSkip = 1, delimiter = ';')
        @DisplayName("RQ-EU · devuelve y mapea las filas del paciente")
        void mapeaTodasLasFilas(String id, int numeroFilas, int cantidadEsperada) throws Exception {
            JdbcFalso jdbc = new JdbcFalso();
            jdbc.prepararFilas(numeroFilas);

            List<Cita> citas = jdbc.repositorio().buscarPorDniPaciente("12345678Z");

            assertEquals(cantidadEsperada, citas.size());
            for (int i = 0; i < citas.size(); i++) {
                assertEquals("CITA-" + (i + 1), citas.get(i).id());
                assertEquals(LocalDateTime.of(2026, 12, 1 + i, 10, 0), citas.get(i).fechaHora());
                assertEquals(EstadoCita.ASIGNADA, citas.get(i).estado());
            }
            verify(jdbc.statement).setString(1, "12345678Z");
            verify(jdbc.connection).prepareStatement(contains("ORDER BY fecha_hora"));
            verify(jdbc.resultado).close();
            verify(jdbc.statement).close();
            verify(jdbc.connection).close();
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ErrorGuessing {
        @Test
        @DisplayName("RQ-CJ-01 · SQLException al adquirir conexión conserva la causa")
        void falloDeConexionSeTraduce() throws Exception {
            DataSource dataSource = mock(DataSource.class);
            SQLException causa = new SQLException("fallo simulado");
            when(dataSource.getConnection()).thenThrow(causa);

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> new CitaRepositorioMySql(dataSource).buscarPorDniPaciente("12345678Z"));

            assertEquals("No se pudieron buscar las citas del paciente.", error.getMessage());
            assertEquals(causa, error.getCause());
        }

        @Test
        @DisplayName("RQ-CJ-02 · SQLException al consultar conserva la causa")
        void falloDeConsultaSeTraduce() throws Exception {
            JdbcFalso jdbc = new JdbcFalso();
            SQLException causa = new SQLException("fallo de consulta");
            when(jdbc.statement.executeQuery()).thenThrow(causa);

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> jdbc.repositorio().buscarPorDniPaciente("12345678Z"));

            assertEquals(causa, error.getCause());
            verify(jdbc.connection).close();
            verify(jdbc.statement).close();
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {
        @Test
        @DisplayName("RC-EU-01 · acepta un DataSource")
        void aceptaDataSource() {
            assertTrue(new CitaRepositorioMySql(mock(DataSource.class)) instanceof CitaRepositorioMySql);
        }

        @Test
        @DisplayName("RC-CJ-01 · rechaza DataSource nulo")
        void rechazaDataSourceNulo() {
            assertThrows(NullPointerException.class, () -> new CitaRepositorioMySql(null));
        }
    }

    private static final class JdbcFalso {
        private final DataSource dataSource = mock(DataSource.class);
        private final Connection connection = mock(Connection.class);
        private final PreparedStatement statement = mock(PreparedStatement.class);
        private final ResultSet resultado = mock(ResultSet.class);
        private final AtomicInteger cursor = new AtomicInteger();

        private JdbcFalso() throws Exception {
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(contains("UPPER(dni_paciente) = UPPER(?)")))
                    .thenReturn(statement);
            when(statement.executeQuery()).thenReturn(resultado);
        }

        private void prepararFilas(int numeroFilas) throws Exception {
            when(resultado.next()).thenAnswer(invocacion -> cursor.getAndIncrement() < numeroFilas);
            when(resultado.getString(eq("id"))).thenAnswer(invocacion -> "CITA-" + cursor.get());
            when(resultado.getString(eq("id_solicitud"))).thenAnswer(invocacion -> "SOL-" + cursor.get());
            when(resultado.getString(eq("dni_paciente"))).thenReturn("12345678Z");
            when(resultado.getString(eq("tipo_prueba"))).thenReturn("Radiografía");
            when(resultado.getTimestamp(eq("fecha_hora"))).thenAnswer(invocacion ->
                    Timestamp.valueOf(LocalDateTime.of(2026, 12, cursor.get(), 10, 0)));
            when(resultado.getString(eq("sala"))).thenReturn("SALA-1");
            when(resultado.getString(eq("estado"))).thenReturn("ASIGNADA");
        }

        private CitaRepositorioMySql repositorio() {
            return new CitaRepositorioMySql(dataSource);
        }
    }
}
