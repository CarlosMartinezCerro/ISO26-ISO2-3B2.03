package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU30, unidad QS: lo que añade el CdU30 a {@link SolicitudRepositorioMySql} (la columna
 * {@code fecha_solicitud}). Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.4).
 */
@DisplayName("CdU30 · SolicitudRepositorioMySql")
class SolicitudRepositorioMySqlCdU30Test {

    private static final LocalDateTime CREADA = LocalDateTime.of(2026, 12, 1, 9, 0);

    private Connection connection;
    private PreparedStatement statement;
    private ResultSet fila;
    private SolicitudRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        fila = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(fila);
        repositorio = new SolicitudRepositorioMySql(dataSource);
    }

    @Nested
    @DisplayName("QS · Each use")
    class EachUse {

        @Test
        @DisplayName("QS-EU-01 = QS-DC-02: guardar una solicitud con fecha")
        void guardarConFecha() throws Exception {
            repositorio.guardar(solicitud(CREADA));

            verify(statement).setTimestamp(7, Timestamp.valueOf(CREADA));
        }

        @Test
        @DisplayName("QS-EU-02 = QS-DC-01: guardar una solicitud sin fecha")
        void guardarSinFecha() throws Exception {
            repositorio.guardar(solicitud(null));

            verify(statement).setTimestamp(7, null);
        }

        @Test
        @DisplayName("QS-EU-03 = QS-DC-04: leer una solicitud con fecha")
        void leerConFecha() throws Exception {
            prepararFila(Timestamp.valueOf(CREADA));

            assertEquals(Optional.of(solicitud(CREADA)), repositorio.buscarPorId("SOL-001"));
        }

        @Test
        @DisplayName("QS-EU-04 = QS-DC-03: leer una solicitud histórica")
        void leerSinFecha() throws Exception {
            prepararFila(null);

            assertEquals(Optional.of(solicitud(null)), repositorio.buscarPorId("SOL-001"));
        }

        @Test
        @DisplayName("QS-EU-05: las búsquedas leen la fecha")
        void lasBusquedasLeenLaFecha() throws Exception {
            when(fila.next()).thenReturn(false);

            repositorio.buscarPorEstado(EstadoSolicitud.PENDIENTE);

            verify(connection).prepareStatement(contains("fecha_solicitud"));
        }

        @Test
        @DisplayName("QS-EU-06: el guardado escribe la fecha")
        void elGuardadoEscribeLaFecha() throws Exception {
            repositorio.guardar(solicitud(CREADA));

            verify(connection).prepareStatement(contains("fecha_solicitud = VALUES(fecha_solicitud)"));
        }
    }

    private void prepararFila(Timestamp fecha) throws Exception {
        when(fila.next()).thenReturn(true);
        when(fila.getString("id")).thenReturn("SOL-001");
        when(fila.getString("dni_paciente")).thenReturn("FICTICIO-001");
        when(fila.getString("dni_medico")).thenReturn("00000001R");
        when(fila.getString("tipo_prueba")).thenReturn("Radiografía");
        when(fila.getString("prioridad")).thenReturn("URGENTE");
        when(fila.getString("estado")).thenReturn("PENDIENTE");
        when(fila.getTimestamp("fecha_solicitud")).thenReturn(fecha);
    }

    private static SolicitudPrueba solicitud(LocalDateTime fecha) {
        return new SolicitudPrueba("SOL-001", "FICTICIO-001", "00000001R", "Radiografía", PrioridadSolicitud.URGENTE,
                EstadoSolicitud.PENDIENTE, fecha);
    }
}
