package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * CdU30, unidad QC. Diseño: docs/testing/CdU30-diseno-pruebas.md (apartado 4.4).
 * La consulta SQL no se ejecuta: se comprueba lo que se envía a JDBC y cómo se interpreta la respuesta.
 */
@DisplayName("CdU30 · CambioPrioridadRepositorioMySql")
class CambioPrioridadRepositorioMySqlCdU30Test {

    private static final LocalDateTime H = LocalDateTime.of(2026, 12, 5, 10, 0);
    private static final CambioPrioridad CAMBIO = new CambioPrioridad("SOL-001", PrioridadSolicitud.ORDINARIO,
            PrioridadSolicitud.URGENTE, "Empeoramiento clínico", H);

    private Connection connection;
    private PreparedStatement statement;
    private ResultSet filas;
    private CambioPrioridadRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        filas = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(filas);
        repositorio = new CambioPrioridadRepositorioMySql(dataSource);
    }

    @Nested
    @DisplayName("QC · Each use")
    class EachUse {

        @Test
        @DisplayName("QC-EU-01: guardar un cambio")
        void guardarUnCambio() throws Exception {
            repositorio.guardar(CAMBIO);

            verify(statement).setString(1, "SOL-001");
            verify(statement).setString(2, "ORDINARIO");
            verify(statement).setString(3, "URGENTE");
            verify(statement).setString(4, "Empeoramiento clínico");
            verify(statement).setTimestamp(5, Timestamp.valueOf(H));
            verify(statement).executeUpdate();
        }

        @Test
        @DisplayName("QC-EU-02: la base de datos falla al guardar")
        void falloAlGuardar() throws Exception {
            when(statement.executeUpdate()).thenThrow(new SQLException("detalle interno"));

            IllegalStateException error = assertThrows(IllegalStateException.class, () -> repositorio.guardar(CAMBIO));

            assertEquals("No se pudo registrar el cambio de prioridad.", error.getMessage());
            assertFalse(error.getMessage().contains("detalle interno"));
        }

        @Test
        @DisplayName("QC-EU-03: buscar sin filas")
        void buscarSinFilas() throws Exception {
            when(filas.next()).thenReturn(false);

            assertEquals(List.of(), repositorio.buscarPorSolicitud("SOL-001"));
            verify(statement).setString(1, "SOL-001");
        }

        @Test
        @DisplayName("QC-EU-04: buscar dos filas")
        void buscarDosFilas() throws Exception {
            when(filas.next()).thenReturn(true, true, false);
            when(filas.getString("id_solicitud")).thenReturn("SOL-001", "SOL-001");
            when(filas.getString("prioridad_anterior")).thenReturn("ORDINARIO", "URGENTE");
            when(filas.getString("prioridad_nueva")).thenReturn("URGENTE", "PREFERENTE");
            when(filas.getString("motivo")).thenReturn("Empeoramiento clínico", "Mejoría");
            when(filas.getTimestamp("fecha_cambio")).thenReturn(Timestamp.valueOf(H),
                    Timestamp.valueOf(H.plusDays(1)));

            assertEquals(List.of(CAMBIO, new CambioPrioridad("SOL-001", PrioridadSolicitud.URGENTE,
                            PrioridadSolicitud.PREFERENTE, "Mejoría", H.plusDays(1))),
                    repositorio.buscarPorSolicitud("SOL-001"));
        }

        @Test
        @DisplayName("QC-EU-05: la base de datos falla al buscar")
        void falloAlBuscar() throws Exception {
            when(statement.executeQuery()).thenThrow(new SQLException("detalle interno"));

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.buscarPorSolicitud("SOL-001"));

            assertFalse(error.getMessage().contains("detalle interno"));
        }

        @Test
        @DisplayName("QC-EU-06: la consulta ordena")
        void laConsultaOrdena() throws Exception {
            when(filas.next()).thenReturn(false);

            repositorio.buscarPorSolicitud("SOL-001");

            verify(connection).prepareStatement(contains("ORDER BY fecha_cambio, id"));
        }

        @Test
        @DisplayName("QC-EU-07: el DataSource es obligatorio")
        void dataSourceObligatorio() {
            assertThrows(NullPointerException.class, () -> new CambioPrioridadRepositorioMySql(null));
        }
    }
}
