package es.uclm.esi.iso2.radiodiagnostico.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU23, unidades MA (repositorio en memoria) e YA (MySQL, JDBC simulado con Mockito): {@code actualizar}.
 * Diseño: docs/testing/CdU23-diseno-pruebas.md (4.3 y 7.2). Con dos variables, pairwise coincide con
 * el producto cartesiano.
 */
@DisplayName("CdU23 · PacienteRepositorio.actualizar")
class PacienteRepositorioCdU23Test {

    private static final Paciente ORIGINAL =
            new Paciente("12345678Z", "Ana", "Pérez Ruiz", LocalDate.of(1985, 3, 2), "600000000");
    private static final Paciente U1 =
            new Paciente("12345678Z", "Lucía", "García López", LocalDate.of(1990, 5, 10), "600111222");
    private static final Paciente U2 =
            new Paciente("12345678Z", "Lucía", "García López", LocalDate.of(1990, 5, 10), null);
    private static final Paciente OTRO =
            new Paciente("00000000T", "Mario", "Ruiz", LocalDate.of(1980, 1, 1), null);

    @Nested
    @DisplayName("MA · En memoria")
    class EnMemoria {

        private final PacienteRepositorioEnMemoria repositorio = new PacienteRepositorioEnMemoria();

        @Test
        @DisplayName("MA-PW-01: el paciente existe: se sustituyen sus datos")
        void actualizaElPacienteExistente() {
            repositorio.guardar(ORIGINAL);

            repositorio.actualizar(U1);

            assertEquals(Optional.of(U1), repositorio.buscarPorDni("12345678Z"));
        }

        @Test
        @DisplayName("MA-PW-02: el paciente no existe: no encontrado y no se añade")
        void pacienteInexistente() {
            repositorio.guardar(ORIGINAL);

            assertThrows(PacienteNoEncontradoException.class, () -> repositorio.actualizar(OTRO));
            assertEquals(Optional.empty(), repositorio.buscarPorDni("00000000T"));
            assertEquals(Optional.of(ORIGINAL), repositorio.buscarPorDni("12345678Z"));
        }

        @Test
        @DisplayName("MA-PW-03: repositorio vacío")
        void repositorioVacio() {
            assertThrows(PacienteNoEncontradoException.class, () -> repositorio.actualizar(U1));
            assertEquals(Optional.empty(), repositorio.buscarPorDni("12345678Z"));
        }

        @Test
        @DisplayName("MA-PW-04: paciente null")
        void pacienteNulo() {
            repositorio.guardar(ORIGINAL);

            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null));
            assertEquals(Optional.of(ORIGINAL), repositorio.buscarPorDni("12345678Z"));
        }
    }

    @Nested
    @DisplayName("YA · MySQL")
    class MySql {

        private DataSource dataSource;
        private PreparedStatement sentencia;
        private PacienteRepositorioMySql repositorio;

        @BeforeEach
        void crearRepositorio() throws SQLException {
            dataSource = mock(DataSource.class);
            Connection conexion = mock(Connection.class);
            sentencia = mock(PreparedStatement.class);
            when(dataSource.getConnection()).thenReturn(conexion);
            when(conexion.prepareStatement(anyString())).thenReturn(sentencia);
            repositorio = new PacienteRepositorioMySql(dataSource);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Se actualiza una fila: UPDATE con los 5 parámetros")
        @CsvSource({"YA-PW-01, U1, 600111222", "YA-PW-04, U2, "})
        void actualizaUnaFila(String id, String codigo, String telefono) throws SQLException {
            when(sentencia.executeUpdate()).thenReturn(1);

            repositorio.actualizar(codigo.equals("U1") ? U1 : U2);

            verify(sentencia).setString(1, "Lucía");
            verify(sentencia).setString(2, "García López");
            verify(sentencia).setDate(3, Date.valueOf(LocalDate.of(1990, 5, 10)));
            verify(sentencia).setString(4, telefono);
            verify(sentencia).setString(5, "12345678Z");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("No se actualiza ninguna fila: el paciente no existe")
        @CsvSource({"YA-PW-02, U1", "YA-PW-05, U2"})
        void ningunaFila(String id, String codigo) throws SQLException {
            when(sentencia.executeUpdate()).thenReturn(0);

            assertThrows(PacienteNoEncontradoException.class,
                    () -> repositorio.actualizar(codigo.equals("U1") ? U1 : U2), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("La base de datos falla")
        @CsvSource({"YA-PW-03, U1", "YA-PW-06, U2"})
        void falloDeLaBaseDeDatos(String id, String codigo) throws SQLException {
            SQLException causa = new SQLException("Conexión perdida");
            when(sentencia.executeUpdate()).thenThrow(causa);

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.actualizar(codigo.equals("U1") ? U1 : U2), id);
            assertSame(causa, error.getCause(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Paciente null: no se pide conexión")
        @CsvSource({"YA-PW-07, 1", "YA-PW-08, 0"})
        void pacienteNulo(String id, int filas) throws SQLException {
            when(sentencia.executeUpdate()).thenReturn(filas);

            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null), id);
            verify(dataSource, never()).getConnection();
        }
    }
}
