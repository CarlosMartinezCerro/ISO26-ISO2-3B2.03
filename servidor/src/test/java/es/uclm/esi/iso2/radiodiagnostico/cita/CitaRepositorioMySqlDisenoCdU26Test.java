package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU26, unidades QS, QG, QA y QL. Diseño: docs/testing/CdU26-diseno-pruebas.md.
 * Solo están los casos que no cubre {@link CitaRepositorioMySqlCdU26Test}. La consulta SQL no
 * se ejecuta: se comprueba lo que se envía a JDBC y cómo se interpreta la respuesta.
 */
@DisplayName("CdU26 · CitaRepositorioMySql")
class CitaRepositorioMySqlDisenoCdU26Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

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

    @Nested
    @DisplayName("QS, QG, QA y QL · Each use")
    class EachUse {

        @Test
        @DisplayName("QS-EU-03: varias filas en el intervalo")
        void variasFilasSonSolape() throws Exception {
            when(resultado.next()).thenReturn(true);
            when(resultado.getInt(1)).thenReturn(3);

            assertTrue(repositorio.existeSolapamiento("SALA-RX-1", FECHA, Duration.ofMinutes(30), "CITA-1"));
        }

        @Test
        @DisplayName("QS-EU-05: la consulta no cuenta las citas canceladas (CdU27)")
        void laConsultaNoCuentaLasCanceladas() throws Exception {
            when(resultado.next()).thenReturn(true);
            when(resultado.getInt(1)).thenReturn(0);

            repositorio.existeSolapamiento("SALA-RX-1", FECHA, Duration.ofMinutes(30), "CITA-1");

            verify(connection).prepareStatement(contains("estado <> 'CANCELADA'"));
        }

        @Test
        @DisplayName("QG-EU-01: guardar una cita sin historial")
        void guardarSinHistorial() throws Exception {
            repositorio.guardar(cita(null, 0));

            verify(statement).setString(8, null);
            verify(statement).setInt(9, 0);
            verify(statement).executeUpdate();
        }

        @Test
        @DisplayName("QG-EU-03: la base de datos falla al guardar")
        void falloAlGuardar() throws Exception {
            when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.guardar(cita("Avería del equipo", 2)));

            assertEquals("No se pudo guardar la cita.", error.getMessage());
        }

        @Test
        @DisplayName("QA-EU-02: actualizar una cita sin historial")
        void actualizarSinHistorial() throws Exception {
            repositorio.actualizar(cita(null, 0));

            verify(statement).setString(7, null);
            verify(statement).setInt(8, 0);
            verify(statement).setString(9, "CITA-1");
            verify(statement).executeUpdate();
        }

        @Test
        @DisplayName("QA-EU-03: la base de datos falla al actualizar")
        void falloAlActualizar() throws Exception {
            when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.actualizar(cita("Avería del equipo", 2)));

            assertEquals("No se pudo actualizar la cita.", error.getMessage());
        }

        @Test
        @DisplayName("QL-EU-02: leer una cita sin historial")
        void leerSinHistorial() throws Exception {
            when(resultado.next()).thenReturn(true);
            when(resultado.getString("id")).thenReturn("CITA-1");
            when(resultado.getString("id_solicitud")).thenReturn("SOL-1");
            when(resultado.getString("dni_paciente")).thenReturn("FICTICIO-001");
            when(resultado.getString("tipo_prueba")).thenReturn("Radiografía");
            when(resultado.getTimestamp("fecha_hora")).thenReturn(Timestamp.valueOf(FECHA));
            when(resultado.getString("sala")).thenReturn("SALA-RX-1");
            when(resultado.getString("estado")).thenReturn("ASIGNADA");
            when(resultado.getString("motivo_cambio")).thenReturn(null);
            when(resultado.getInt("num_reprogramaciones")).thenReturn(0);

            assertEquals(Optional.of(cita(null, 0)), repositorio.buscarPorId("CITA-1"));
        }
    }

    private static Cita cita(String motivo, int contador) {
        return new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía", FECHA, "SALA-RX-1",
                EstadoCita.ASIGNADA, motivo, contador);
    }
}
