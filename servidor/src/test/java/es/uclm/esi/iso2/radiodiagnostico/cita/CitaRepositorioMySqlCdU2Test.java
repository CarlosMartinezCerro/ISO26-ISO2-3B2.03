package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU2, unidades YB y YA ({@code buscarPorId} y {@code actualizar}), con JDBC simulado con Mockito.
 * Diseño: docs/testing/CdU2-diseno-pruebas.md (4.3 y 7.2). Con dos variables, pairwise coincide con el
 * producto cartesiano. Solo están los casos que no cubre (o cubre en parte) {@link CitaRepositorioMySqlTest}.
 */
@DisplayName("CdU2 · CitaRepositorioMySql")
class CitaRepositorioMySqlCdU2Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2099, 1, 1, 9, 30);
    private static final Cita U1 = cita(EstadoCita.CONFIRMADA);

    private DataSource dataSource;
    private Connection conexion;
    private PreparedStatement sentencia;
    private ResultSet filas;
    private CitaRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws SQLException {
        dataSource = mock(DataSource.class);
        conexion = mock(Connection.class);
        sentencia = mock(PreparedStatement.class);
        filas = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(conexion);
        when(conexion.prepareStatement(anyString())).thenReturn(sentencia);
        when(sentencia.executeQuery()).thenReturn(filas);
        repositorio = new CitaRepositorioMySql(dataSource);
    }

    @Nested
    @DisplayName("YB y YA · Each use")
    class EachUse {

        @Test
        @DisplayName("YB-PW-01: fila en ASIGNADA")
        void buscarCitaAsignada() throws SQLException {
            prepararFila("ASIGNADA");

            assertEquals(Optional.of(cita(EstadoCita.ASIGNADA)), repositorio.buscarPorId("CITA-SOL-001"));
            verify(sentencia).setString(1, "CITA-SOL-001");
        }

        @Test
        @DisplayName("YB-PW-04: la base de datos falla al buscar")
        void buscarConFallo() throws SQLException {
            SQLException causa = new SQLException("Conexión perdida");
            when(sentencia.executeQuery()).thenThrow(causa);

            assertSame(causa, assertThrows(IllegalStateException.class,
                    () -> repositorio.buscarPorId("CITA-SOL-001")).getCause());
        }

        @Test
        @DisplayName("YB-PW-05 · Posible fallo PF-11: estado desconocido en la base de datos")
        void posibleFalloPf11EachUse() throws SQLException {
            prepararFila("ANULADA");

            assertThrows(IllegalStateException.class, () -> repositorio.buscarPorId("CITA-SOL-001"));
        }

        @Test
        @DisplayName("YA-PW-01: UPDATE con los 7 parámetros (el test actual comprueba 2)")
        void actualizarUnaFila() throws SQLException {
            when(sentencia.executeUpdate()).thenReturn(1);

            repositorio.actualizar(U1);

            verify(sentencia).setString(1, "SOL-001");
            verify(sentencia).setString(2, "12345678Z");
            verify(sentencia).setString(3, "Radiografía");
            verify(sentencia).setTimestamp(4, Timestamp.valueOf(FECHA));
            verify(sentencia).setString(5, "SALA-RX-1");
            verify(sentencia).setString(6, "CONFIRMADA");
            // CdU26: las posiciones 7 y 8 son el motivo y el contador; el id pasa a la 9.
            verify(sentencia).setString(9, "CITA-SOL-001");
            verify(sentencia).executeUpdate();
        }

        @Test
        @DisplayName("YA-PW-02: no se actualiza ninguna fila (duda 4)")
        void actualizarNingunaFila() throws SQLException {
            when(sentencia.executeUpdate()).thenReturn(0);

            repositorio.actualizar(U1);

            verify(sentencia).executeUpdate();
        }

        @Test
        @DisplayName("YA-PW-03: la base de datos falla al actualizar")
        void actualizarConFallo() throws SQLException {
            SQLException causa = new SQLException("Conexión perdida");
            when(sentencia.executeUpdate()).thenThrow(causa);

            assertSame(causa, assertThrows(IllegalStateException.class,
                    () -> repositorio.actualizar(U1)).getCause());
        }

        @Test
        @DisplayName("YA-PW-04: cita null, no se pide conexión")
        void actualizarNulo() throws SQLException {
            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null));
            verify(dataSource, never()).getConnection();
        }
    }

    @Nested
    @DisplayName("YB y YA · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("YB con id null: igual que con id")
        @CsvSource({"YB-PW-06, ASIGNADA", "YB-PW-07, CONFIRMADA"})
        void buscarIdNuloPairwise(String id, String estado) throws SQLException {
            prepararFila(estado);

            assertEquals(Optional.of(cita(EstadoCita.valueOf(estado))), repositorio.buscarPorId(null), id);
            verify(sentencia).setString(1, null);
        }

        @Test
        @DisplayName("YB-PW-08: id null y sin filas")
        void buscarIdNuloSinFilasPairwise() throws SQLException {
            when(filas.next()).thenReturn(false);

            assertEquals(Optional.empty(), repositorio.buscarPorId(null));
        }

        @Test
        @DisplayName("YB-PW-09: id null y la base de datos falla")
        void buscarIdNuloConFalloPairwise() throws SQLException {
            when(sentencia.executeQuery()).thenThrow(new SQLException("Conexión perdida"));

            assertThrows(IllegalStateException.class, () -> repositorio.buscarPorId(null));
        }

        @Test
        @DisplayName("YB-PW-10 · Posible fallo PF-11: id null y estado desconocido")
        void posibleFalloPf11Pairwise() throws SQLException {
            prepararFila("ANULADA");

            assertThrows(IllegalStateException.class, () -> repositorio.buscarPorId(null));
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("YA con cita null: no se pide conexión")
        @CsvSource({"YA-PW-05, B2", "YA-PW-06, B3"})
        void actualizarNuloPairwise(String id, String fallo) throws SQLException {
            if (fallo.equals("B2")) {
                when(sentencia.executeUpdate()).thenReturn(0);
            } else {
                when(sentencia.executeUpdate()).thenThrow(new SQLException("Conexión perdida"));
            }

            assertThrows(NullPointerException.class, () -> repositorio.actualizar(null), id);
            verify(dataSource, never()).getConnection();
        }
    }

    private void prepararFila(String estado) throws SQLException {
        when(filas.next()).thenReturn(true);
        when(filas.getString("id")).thenReturn("CITA-SOL-001");
        when(filas.getString("id_solicitud")).thenReturn("SOL-001");
        when(filas.getString("dni_paciente")).thenReturn("12345678Z");
        when(filas.getString("tipo_prueba")).thenReturn("Radiografía");
        when(filas.getTimestamp("fecha_hora")).thenReturn(Timestamp.valueOf(FECHA));
        when(filas.getString("sala")).thenReturn("SALA-RX-1");
        when(filas.getString("estado")).thenReturn(estado);
    }

    private static Cita cita(EstadoCita estado) {
        return new Cita("CITA-SOL-001", "SOL-001", "12345678Z", "Radiografía", FECHA, "SALA-RX-1", estado);
    }
}
