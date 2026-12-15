package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU24 · PacienteRepositorioMySql")
class PacienteRepositorioMySqlCdU24Test {

    private static final String DNI = "12345678Z";

    @Nested
    @DisplayName("MY · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("MY-EU-01 a MY-EU-02 · resultado de DELETE")
        @CsvFileSource(resources = "/cdu24/repositorio-mysql-baja.csv", numLinesToSkip = 1)
        void eliminarEachUse(String id, int filas, boolean esperado) throws SQLException {
            Jdbc jdbc = new Jdbc();
            when(jdbc.statement.executeUpdate()).thenReturn(filas);

            assertEquals(esperado, jdbc.repositorio().eliminar(DNI), id);
            comprobarPeticionYRecursos(jdbc);
        }

        @Test
        @DisplayName("MY-EU-03 · restricción de integridad se traduce")
        void datosAsociados() throws SQLException {
            Jdbc jdbc = new Jdbc();
            SQLIntegrityConstraintViolationException causa =
                    new SQLIntegrityConstraintViolationException("foreign key");
            when(jdbc.statement.executeUpdate()).thenThrow(causa);

            PacienteConDatosAsociadosException excepcion = assertThrows(
                    PacienteConDatosAsociadosException.class, () -> jdbc.repositorio().eliminar(DNI));

            assertEquals("No se ha podido dar de baja al paciente porque tiene datos asociados.",
                    excepcion.getMessage());
            assertSame(causa, excepcion.getCause());
            comprobarPeticionYRecursos(jdbc);
        }

        @Test
        @DisplayName("MY-EU-04 · error SQL ordinario conserva la causa")
        void errorSql() throws SQLException {
            Jdbc jdbc = new Jdbc();
            SQLException causa = new SQLException("conexión perdida");
            when(jdbc.statement.executeUpdate()).thenThrow(causa);

            IllegalStateException excepcion = assertThrows(
                    IllegalStateException.class, () -> jdbc.repositorio().eliminar(DNI));

            assertEquals("No se pudo eliminar el paciente.", excepcion.getMessage());
            assertSame(causa, excepcion.getCause());
            comprobarPeticionYRecursos(jdbc);
        }

        @Test
        @DisplayName("MY-EU-07 · DataSource obligatorio")
        void dataSourceNulo() {
            assertThrows(NullPointerException.class, () -> new PacienteRepositorioMySql(null));
        }
    }

    @Nested
    @DisplayName("MY · Valores límite")
    class ValoresLimite {

        @Test
        @DisplayName("MY-EU-06 · DNI vacío se envía como clave y cero filas devuelve false")
        void dniVacio() throws SQLException {
            Jdbc jdbc = new Jdbc();
            when(jdbc.statement.executeUpdate()).thenReturn(0);

            assertEquals(false, jdbc.repositorio().eliminar(""));

            verify(jdbc.statement).setString(1, "");
            comprobarRecursos(jdbc);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("MY-DC-01 a MY-DC-02 · cero filas frente a una")
        @CsvFileSource(resources = "/cdu24/repositorio-mysql-decision.csv", numLinesToSkip = 1)
        void decisionFilas(String id, int filas, boolean esperado) throws SQLException {
            Jdbc jdbc = new Jdbc();
            when(jdbc.statement.executeUpdate()).thenReturn(filas);

            assertEquals(esperado, jdbc.repositorio().eliminar(DNI), id);
        }
    }

    @Nested
    @DisplayName("MY · Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("MY-EU-05 · DNI nulo falla antes de abrir conexión")
        void dniNulo() throws SQLException {
            Jdbc jdbc = new Jdbc();

            assertThrows(NullPointerException.class, () -> jdbc.repositorio().eliminar(null));
            org.mockito.Mockito.verifyNoInteractions(jdbc.dataSource);
        }
    }

    private static void comprobarPeticionYRecursos(Jdbc jdbc) throws SQLException {
        verify(jdbc.connection).prepareStatement("DELETE FROM paciente WHERE dni = ?");
        verify(jdbc.statement).setString(1, DNI);
        comprobarRecursos(jdbc);
    }

    private static void comprobarRecursos(Jdbc jdbc) throws SQLException {
        verify(jdbc.statement).close();
        verify(jdbc.connection).close();
    }

    private static final class Jdbc {
        private final DataSource dataSource = mock(DataSource.class);
        private final Connection connection = mock(Connection.class);
        private final PreparedStatement statement = mock(PreparedStatement.class);

        private Jdbc() throws SQLException {
            when(dataSource.getConnection()).thenReturn(connection);
            when(connection.prepareStatement(anyString())).thenReturn(statement);
        }

        private PacienteRepositorioMySql repositorio() {
            return new PacienteRepositorioMySql(dataSource);
        }
    }
}
