package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU3 · SolicitudCambioCitaRepositorioMySql")
class SolicitudCambioCitaRepositorioMySqlCdU3Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 12, 0);
    private static final SolicitudCambioCita SOLICITUD = new SolicitudCambioCita(
            "CAMBIO-1", "CITA-1", "12345678Z", AHORA.plusHours(1), AHORA.plusHours(3),
            "Motivo", EstadoSolicitudCambio.PENDIENTE, AHORA);

    private final DataSource dataSource = mock(DataSource.class);
    private final Connection conexion = mock(Connection.class);
    private final PreparedStatement sentencia = mock(PreparedStatement.class);
    private final ResultSet filas = mock(ResultSet.class);
    private SolicitudCambioCitaRepositorioMySql repositorio;

    @BeforeEach
    void prepararJDBC() throws SQLException {
        when(dataSource.getConnection()).thenReturn(conexion);
        when(conexion.prepareStatement(contains("INSERT INTO solicitud_cambio_cita")))
                .thenReturn(sentencia);
        when(conexion.prepareStatement(contains("WHERE id_cita = ?"))).thenReturn(sentencia);
        when(sentencia.executeUpdate()).thenReturn(1);
        when(sentencia.executeQuery()).thenReturn(filas);
        repositorio = new SolicitudCambioCitaRepositorioMySql(dataSource);
    }

    @Nested
    @DisplayName("RG · Each use")
    class Guardar {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RG-EU · Guardar solicitud")
        @CsvFileSource(resources = "/cdu3/repositorio-mysql-guardar.csv", delimiter = '|', numLinesToSkip = 1)
        void guardar(String id, String escenario) throws SQLException {
            if (escenario.equals("NULL")) {
                assertThrows(NullPointerException.class, () -> repositorio.guardar(null), id);
                verifyNoInteractions(dataSource);
                return;
            }
            if (escenario.equals("SQL_ERROR")) {
                SQLException fallo = new SQLException("base de datos no disponible");
                when(sentencia.executeUpdate()).thenThrow(fallo);
                IllegalStateException resultado = assertThrows(IllegalStateException.class,
                        () -> repositorio.guardar(SOLICITUD), id);
                assertSame(fallo, resultado.getCause(), id);
            } else {
                repositorio.guardar(SOLICITUD);
                verify(sentencia).setString(1, SOLICITUD.id());
                verify(sentencia).setString(2, SOLICITUD.idCita());
                verify(sentencia).setString(3, SOLICITUD.dniPaciente());
                verify(sentencia).setTimestamp(4, Timestamp.valueOf(SOLICITUD.fechaHoraActual()));
                verify(sentencia).setTimestamp(5, Timestamp.valueOf(SOLICITUD.fechaHoraPropuesta()));
                verify(sentencia).setString(6, SOLICITUD.motivo());
                verify(sentencia).setString(7, SOLICITUD.estado().name());
                verify(sentencia).setTimestamp(8, Timestamp.valueOf(SOLICITUD.fechaSolicitud()));
                verify(sentencia).executeUpdate();
            }
            verify(sentencia).close();
            verify(conexion).close();
        }
    }

    @Nested
    @DisplayName("RB · Each use")
    class BuscarPorCita {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RB-EU · Buscar solicitudes por cita")
        @CsvFileSource(resources = "/cdu3/repositorio-mysql-buscar.csv", delimiter = '|', numLinesToSkip = 1)
        void buscar(String id, String escenario) throws SQLException {
            switch (escenario) {
                case "EMPTY" -> {
                    when(filas.next()).thenReturn(false);
                    assertEquals(List.of(), repositorio.buscarPorCita("CITA-1"), id);
                    verify(filas).close();
                    verify(sentencia).close();
                    verify(conexion).close();
                }
                case "ONE" -> {
                    prepararFila();
                    assertEquals(List.of(SOLICITUD), repositorio.buscarPorCita("CITA-1"), id);
                    verify(sentencia).setString(1, "CITA-1");
                    verify(filas).close();
                    verify(sentencia).close();
                    verify(conexion).close();
                }
                case "SQL_ERROR" -> {
                    SQLException fallo = new SQLException("consulta fallida");
                    when(sentencia.executeQuery()).thenThrow(fallo);
                    IllegalStateException resultado = assertThrows(IllegalStateException.class,
                            () -> repositorio.buscarPorCita("CITA-1"), id);
                    assertSame(fallo, resultado.getCause(), id);
                    verify(sentencia).close();
                    verify(conexion).close();
                }
                default -> throw new IllegalArgumentException(escenario);
            }
        }
    }

    @Nested
    @DisplayName("RG · Constructor")
    class Constructor {

        @ParameterizedTest(name = "{0}")
        @DisplayName("RG-CN-01: DataSource obligatorio")
        @CsvFileSource(resources = "/cdu3/repositorio-mysql-constructor.csv", delimiter = '|',
                numLinesToSkip = 1)
        void dataSourceObligatorio(String id) throws SQLException {
            assertThrows(NullPointerException.class,
                    () -> new SolicitudCambioCitaRepositorioMySql(null), id);
            verify(dataSource, never()).getConnection();
        }
    }

    private void prepararFila() throws SQLException {
        when(filas.next()).thenReturn(true, false);
        when(filas.getString("id")).thenReturn(SOLICITUD.id());
        when(filas.getString("id_cita")).thenReturn(SOLICITUD.idCita());
        when(filas.getString("dni_paciente")).thenReturn(SOLICITUD.dniPaciente());
        when(filas.getTimestamp("fecha_hora_actual"))
                .thenReturn(Timestamp.valueOf(SOLICITUD.fechaHoraActual()));
        when(filas.getTimestamp("fecha_hora_propuesta"))
                .thenReturn(Timestamp.valueOf(SOLICITUD.fechaHoraPropuesta()));
        when(filas.getString("motivo")).thenReturn(SOLICITUD.motivo());
        when(filas.getString("estado")).thenReturn(SOLICITUD.estado().name());
        when(filas.getTimestamp("fecha_solicitud"))
                .thenReturn(Timestamp.valueOf(SOLICITUD.fechaSolicitud()));
    }
}
