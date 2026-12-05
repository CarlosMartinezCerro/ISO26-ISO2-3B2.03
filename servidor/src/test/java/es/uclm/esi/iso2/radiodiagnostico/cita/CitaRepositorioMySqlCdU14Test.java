package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * CdU14, unidad QF ({@code buscarEntreFechas}). Diseño: docs/testing/CdU14-diseno-pruebas.md.
 * La consulta SQL no se ejecuta: se comprueba lo que se envía a JDBC y cómo se interpreta la respuesta.
 */
@DisplayName("CdU14 · CitaRepositorioMySql")
class CitaRepositorioMySqlCdU14Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 2);
    /** Rango del tipo DATE de MySQL. */
    private static final LocalDate PRIMER_DIA_MYSQL = LocalDate.of(1000, 1, 1);
    private static final LocalDate ULTIMO_DIA_MYSQL = LocalDate.of(9999, 12, 31);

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
    @DisplayName("QF · Each use")
    class EachUse {

        @Test
        @DisplayName("QF-EU-01: ninguna fila")
        void ningunaFila() throws Exception {
            when(resultado.next()).thenReturn(false);

            assertEquals(List.of(), repositorio.buscarEntreFechas(DESDE, HASTA));
            verify(statement).setDate(1, Date.valueOf(DESDE));
            verify(statement).setDate(2, Date.valueOf(HASTA));
        }

        @Test
        @DisplayName("QF-EU-02: dos filas")
        void dosFilas() throws Exception {
            when(resultado.next()).thenReturn(true, true, false);
            when(resultado.getString("id")).thenReturn("CITA-1", "CITA-2");
            when(resultado.getString("id_solicitud")).thenReturn("SOL-1", "SOL-2");
            when(resultado.getString("dni_paciente")).thenReturn("FICTICIO-001", "FICTICIO-002");
            when(resultado.getString("tipo_prueba")).thenReturn("Radiografía", "TAC");
            when(resultado.getTimestamp("fecha_hora")).thenReturn(
                    Timestamp.valueOf(LocalDateTime.of(2026, 12, 1, 8, 0)),
                    Timestamp.valueOf(LocalDateTime.of(2026, 12, 2, 9, 30)));
            when(resultado.getString("sala")).thenReturn("SALA-RX-1", "SALA-RX-2");
            when(resultado.getString("estado")).thenReturn("ASIGNADA", "CONFIRMADA");
            when(resultado.getString("motivo_cambio")).thenReturn(null, "Avería del equipo");
            when(resultado.getInt("num_reprogramaciones")).thenReturn(0, 2);

            assertEquals(List.of(
                    new Cita("CITA-1", "SOL-1", "FICTICIO-001", "Radiografía", LocalDateTime.of(2026, 12, 1, 8, 0),
                            "SALA-RX-1", EstadoCita.ASIGNADA, null, 0),
                    new Cita("CITA-2", "SOL-2", "FICTICIO-002", "TAC", LocalDateTime.of(2026, 12, 2, 9, 30),
                            "SALA-RX-2", EstadoCita.CONFIRMADA, "Avería del equipo", 2)),
                    repositorio.buscarEntreFechas(DESDE, HASTA));
        }

        @Test
        @DisplayName("QF-EU-03: la base de datos falla")
        void falloDeLaBaseDeDatos() throws Exception {
            when(statement.executeQuery()).thenThrow(new SQLException("detalle interno"));

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.buscarEntreFechas(DESDE, HASTA));

            assertEquals("No se pudieron buscar las citas entre las fechas.", error.getMessage());
            assertFalse(error.getMessage().contains("detalle interno"));
        }

        @Test
        @DisplayName("QF-EU-04: la consulta compara el día y ordena")
        void laConsultaComparaElDiaYOrdena() throws Exception {
            when(resultado.next()).thenReturn(false);

            repositorio.buscarEntreFechas(DESDE, HASTA);

            verify(connection).prepareStatement(contains("DATE(fecha_hora) BETWEEN ? AND ?"));
            verify(connection).prepareStatement(contains("ORDER BY fecha_hora"));
        }

        @Test
        @DisplayName("QF-EU-05 · Posible fallo PX-1: intervalo de todo el calendario")
        void posibleFalloPx1TodoElCalendario() throws Exception {
            when(resultado.next()).thenReturn(false);

            repositorio.buscarEntreFechas(LocalDate.MIN, LocalDate.MAX);

            LocalDate primero = parametro(1);
            LocalDate segundo = parametro(2);
            assertTrue(!primero.isAfter(PRIMER_DIA_MYSQL),
                    "el primer parámetro (" + primero + ") no debe ser posterior a " + PRIMER_DIA_MYSQL);
            assertTrue(!segundo.isBefore(ULTIMO_DIA_MYSQL),
                    "el segundo parámetro (" + segundo + ") no debe ser anterior a " + ULTIMO_DIA_MYSQL);
        }

        @Test
        @DisplayName("QF-EU-06 · Posible fallo PX-1: desde la fecha menor")
        void posibleFalloPx1DesdeLaFechaMenor() throws Exception {
            when(resultado.next()).thenReturn(false);

            repositorio.buscarEntreFechas(LocalDate.MIN, DESDE);

            LocalDate primero = parametro(1);
            assertTrue(!primero.isAfter(PRIMER_DIA_MYSQL),
                    "el primer parámetro (" + primero + ") no debe ser posterior a " + PRIMER_DIA_MYSQL);
            assertEquals(DESDE, parametro(2));
        }
    }

    /** Fecha enviada en la posición indicada. */
    private LocalDate parametro(int posicion) throws Exception {
        ArgumentCaptor<Date> fecha = ArgumentCaptor.forClass(Date.class);
        verify(statement).setDate(eq(posicion), fecha.capture());
        return fecha.getValue().toLocalDate();
    }
}
