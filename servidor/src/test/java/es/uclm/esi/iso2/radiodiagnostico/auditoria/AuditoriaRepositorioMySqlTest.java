package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.contains;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

@DisplayName("CdU35 · AuditoriaRepositorioMySql")
class AuditoriaRepositorioMySqlTest {
    private DataSource dataSource;
    private Connection connection;
    private PreparedStatement statement;
    private ResultSet rows;
    private AuditoriaRepositorioMySql repositorio;

    @BeforeEach void preparar() throws Exception {
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        rows = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
        repositorio = new AuditoriaRepositorioMySql(dataSource);
    }

    @Test
    @DisplayName("RA-EU-01: persiste todos los campos sin alterar identidad ausente")
    void guardarEvento() throws Exception {
        Instant instante = Instant.parse("2026-12-01T10:00:00Z");
        EventoAuditoria evento = new EventoAuditoria("id", "op", instante, null, null,
                "CONSULTAR", "CITA", "cita-1", ResultadoAuditoria.EXITOSA, "detalle seguro");

        repositorio.guardar(evento);

        verify(statement).setString(1, "id");
        verify(statement).setObject(3, LocalDateTime.ofInstant(instante, ZoneOffset.UTC));
        verify(statement).setString(4, null);
        verify(statement).setString(9, "EXITOSA");
        verify(statement).executeUpdate();
    }

    @Test
    @DisplayName("RA-CE-01: informa fallo SQL al insertar")
    void errorAlInsertar() throws Exception {
        when(statement.executeUpdate()).thenThrow(new SQLException("interno"));
        EventoAuditoria evento = EventoAuditoria.crear("op", Instant.EPOCH, null,
                "CONSULTAR", "CITA", null, ResultadoAuditoria.INICIADA, "inicio");

        ErrorAuditoriaException error = assertThrows(ErrorAuditoriaException.class, () -> repositorio.guardar(evento));

        assertEquals("No se pudo guardar el evento de auditoría.", error.getMessage());
    }

    @Test
    @DisplayName("RA-PW-01: parametriza filtros y usa orden determinista y límite")
    void consultaConFiltros() throws Exception {
        FiltrosAuditoria filtros = new FiltrosAuditoria(
                Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-01T11:00:00Z"),
                "CONSULTAR", "CITA", "EXITOSA", "admin", 2, 10);
        when(rows.next()).thenReturn(false);

        assertEquals(java.util.List.of(), repositorio.buscar(filtros));

        verify(connection).prepareStatement(contains("ORDER BY instante_utc DESC, id DESC LIMIT ? OFFSET ?"));
        verify(statement).setString(3, "CONSULTAR");
        verify(statement).setString(6, "admin");
        verify(statement).setInt(7, 10);
        verify(statement).setLong(8, 20L);
    }

    @Test
    @DisplayName("RA-CE-03: texto de inyección permanece como valor parametrizado")
    void noInterpolaFiltros() throws Exception {
        when(rows.next()).thenReturn(false);
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null,
                "CONSULTAR' OR 1=1 --", null, null, null, 0, 25);

        repositorio.buscar(filtros);

        verify(statement).setString(1, "CONSULTAR' OR 1=1 --");
        verify(connection).prepareStatement(contains("accion = ?"));
    }

    @Test
    @DisplayName("RA-EU-03: cuenta resultados con los filtros de búsqueda")
    void contarCoincidencias() throws Exception {
        when(rows.next()).thenReturn(true);
        when(rows.getLong(1)).thenReturn(7L);
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, "CONSULTAR", null,
                "EXITOSA", null, 3, 10);

        assertEquals(7, repositorio.contar(filtros));

        verify(connection).prepareStatement(contains("SELECT COUNT(*) FROM evento_auditoria WHERE accion = ?"));
        verify(statement).setString(1, "CONSULTAR");
        verify(statement).setString(2, "EXITOSA");
    }

    @ParameterizedTest(name = "RA-PW-01 [{index}]")
    @CsvFileSource(resources = "/cdu35/auditoria-consulta-pairwise.csv")
    @DisplayName("RA-PW-01: combina pares válidos de rango, acción, recurso y resultado")
    void combinacionesPairwise(String rango, String accion, String recurso, String resultado) throws Exception {
        Instant desde = switch (rango) {
            case "NINGUNO" -> null;
            case "IGUAL" -> Instant.parse("2026-12-01T10:00:00Z");
            case "VALIDO" -> Instant.parse("2026-12-01T09:00:00Z");
            default -> throw new IllegalArgumentException(rango);
        };
        Instant hasta = switch (rango) {
            case "NINGUNO" -> null;
            case "IGUAL" -> desde;
            case "VALIDO" -> Instant.parse("2026-12-01T11:00:00Z");
            default -> throw new IllegalArgumentException(rango);
        };
        String accionFiltro = accion.equals("NINGUNA") ? null : accion.equals("COINCIDE") ? "CONSULTAR" : "AUSENTE";
        String recursoFiltro = recurso.equals("NINGUNO") ? null : recurso.equals("COINCIDE") ? "CITA" : "AUSENTE";
        String resultadoFiltro = resultado.equals("NINGUNO") ? null : resultado;
        when(rows.next()).thenReturn(false);

        repositorio.buscar(new FiltrosAuditoria(desde, hasta, accionFiltro, recursoFiltro, resultadoFiltro,
                null, 0, 25));

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertEquals(!accion.equals("NINGUNA"), sql.getValue().contains("accion = ?"));
        assertEquals(!recurso.equals("NINGUNO"), sql.getValue().contains("recurso = ?"));
        assertEquals(!resultado.equals("NINGUNO"), sql.getValue().contains("resultado = ?"));
        assertEquals(!rango.equals("NINGUNO"), sql.getValue().contains("instante_utc >= ?"));
    }

    @Test
    @DisplayName("RA-EU-02: recupera fila y convierte el instante UTC")
    void recuperarEvento() throws Exception {
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("id")).thenReturn("id");
        when(rows.getString("id_operacion")).thenReturn("op");
        when(rows.getObject("instante_utc", LocalDateTime.class))
                .thenReturn(LocalDateTime.of(2026, 12, 1, 10, 0));
        when(rows.getString("accion")).thenReturn("CONSULTAR");
        when(rows.getString("recurso")).thenReturn("CITA");
        when(rows.getString("resultado")).thenReturn("EXITOSA");
        when(rows.getString("detalle")).thenReturn("detalle");

        EventoAuditoria evento = repositorio.buscar(new FiltrosAuditoria(null, null, null, null, null,
                null, 0, 25)).getFirst();

        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), evento.instante());
        assertEquals(ResultadoAuditoria.EXITOSA, evento.resultado());
    }

    @Test
    @DisplayName("RA-CE-02: falla de consulta no se oculta")
    void errorAlConsultar() throws Exception {
        when(statement.executeQuery()).thenThrow(new SQLException("interno"));
        assertThrows(ErrorAuditoriaException.class,
                () -> repositorio.buscar(new FiltrosAuditoria(null, null, null, null, null, null, 0, 25)));
    }

    @Test
    @DisplayName("RA-EU-04: filas y total se leen en una transacción repetible")
    void paginaConsistenteEnUnaTransaccion() throws Exception {
        when(rows.next()).thenReturn(false, true);
        when(rows.getLong(1)).thenReturn(9L);
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, "CONSULTAR", null,
                null, null, 0, 25);

        PaginaAuditoria pagina = repositorio.consultarPagina(filtros);

        assertEquals(9L, pagina.total());
        verify(connection).setReadOnly(true);
        verify(connection).setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        verify(connection).setAutoCommit(false);
        verify(connection, times(2)).prepareStatement(anyString());
        verify(connection).commit();
    }

    @Test
    @DisplayName("RA-CE-04: revierte la lectura si falla una consulta de la página")
    void paginaFallaYRevierte() throws Exception {
        when(statement.executeQuery()).thenThrow(new SQLException("interno", "08006", 7));
        FiltrosAuditoria filtros = new FiltrosAuditoria(null, null, null, null, null, null, 0, 25);

        assertThrows(ErrorAuditoriaException.class, () -> repositorio.consultarPagina(filtros));

        verify(connection).rollback();
    }
}
