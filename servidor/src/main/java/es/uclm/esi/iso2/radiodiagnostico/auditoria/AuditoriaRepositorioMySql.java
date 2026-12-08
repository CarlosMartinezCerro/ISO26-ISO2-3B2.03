package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

/** Persistencia MySQL append-only de eventos de auditoría (D-025). */
public class AuditoriaRepositorioMySql implements AuditoriaRepositorio {
    private static final String INSERTAR = """
            INSERT INTO evento_auditoria
              (id, id_operacion, instante_utc, actor, rol_actor, accion, recurso, id_recurso, resultado, detalle)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String COLUMNAS = "id, id_operacion, instante_utc, actor, rol_actor, accion, recurso, "
            + "id_recurso, resultado, detalle";

    private final DataSource dataSource;

    public AuditoriaRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public AuditoriaRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(EventoAuditoria evento) {
        Objects.requireNonNull(evento, "El evento es obligatorio");
        try (var conexion = dataSource.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(INSERTAR)) {
            sentencia.setString(1, evento.id());
            sentencia.setString(2, evento.idOperacion());
            sentencia.setObject(3, LocalDateTime.ofInstant(evento.instante(), ZoneOffset.UTC));
            sentencia.setString(4, evento.actor());
            sentencia.setString(5, evento.rolActor());
            sentencia.setString(6, evento.accion());
            sentencia.setString(7, evento.recurso());
            sentencia.setString(8, evento.idRecurso());
            sentencia.setString(9, evento.resultado().name());
            sentencia.setString(10, evento.detalle());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new ErrorAuditoriaException("No se pudo guardar el evento de auditoría.", e);
        }
    }

    @Override
    public List<EventoAuditoria> buscar(FiltrosAuditoria filtros) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        String where = consulta(filtros);
        String sql = "SELECT " + COLUMNAS + " FROM evento_auditoria" + where
                + " ORDER BY instante_utc DESC, id DESC LIMIT ? OFFSET ?";
        try (var conexion = dataSource.getConnection()) {
            return buscar(conexion, filtros, sql);
        } catch (SQLException | IllegalArgumentException e) {
            throw new ErrorAuditoriaException("No se pudieron consultar los eventos de auditoría.", e);
        }
    }

    @Override
    public long contar(FiltrosAuditoria filtros) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        String where = consulta(filtros);
        String sql = "SELECT COUNT(*) FROM evento_auditoria" + where;
        try (var conexion = dataSource.getConnection()) {
            return contar(conexion, filtros, sql);
        } catch (SQLException e) {
            throw new ErrorAuditoriaException("No se pudo contar los eventos de auditoría.", e);
        }
    }

    @Override
    public PaginaAuditoria consultarPagina(FiltrosAuditoria filtros) {
        Objects.requireNonNull(filtros, "Los filtros son obligatorios");
        String where = consulta(filtros);
        String sqlBusqueda = "SELECT " + COLUMNAS + " FROM evento_auditoria" + where
                + " ORDER BY instante_utc DESC, id DESC LIMIT ? OFFSET ?";
        String sqlConteo = "SELECT COUNT(*) FROM evento_auditoria" + where;
        try (var conexion = dataSource.getConnection()) {
            conexion.setReadOnly(true);
            conexion.setTransactionIsolation(java.sql.Connection.TRANSACTION_REPEATABLE_READ);
            conexion.setAutoCommit(false);
            try {
                List<EventoAuditoria> eventos = buscar(conexion, filtros, sqlBusqueda);
                long total = contar(conexion, filtros, sqlConteo);
                conexion.commit();
                return new PaginaAuditoria(eventos, total, filtros.pagina(), filtros.tamanoPagina());
            } catch (SQLException | RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof ErrorAuditoriaException error) throw error;
                throw new ErrorAuditoriaException("No se pudo consultar la página de auditoría.", e);
            }
        } catch (SQLException e) {
            throw new ErrorAuditoriaException("No se pudo consultar la página de auditoría.", e);
        }
    }

    private static List<EventoAuditoria> buscar(java.sql.Connection conexion, FiltrosAuditoria filtros, String sql)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            int indice = enlazarFiltros(sentencia, filtros);
            sentencia.setInt(indice++, filtros.tamanoPagina());
            sentencia.setLong(indice, (long) filtros.pagina() * filtros.tamanoPagina());
            try (ResultSet resultado = sentencia.executeQuery()) {
                List<EventoAuditoria> eventos = new ArrayList<>();
                while (resultado.next()) eventos.add(leer(resultado));
                return List.copyOf(eventos);
            }
        }
    }

    private static long contar(java.sql.Connection conexion, FiltrosAuditoria filtros, String sql)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            enlazarFiltros(sentencia, filtros);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next() ? resultado.getLong(1) : 0;
            }
        }
    }

    private static EventoAuditoria leer(ResultSet resultado) throws SQLException {
        LocalDateTime utc = resultado.getObject("instante_utc", LocalDateTime.class);
        return new EventoAuditoria(
                resultado.getString("id"), resultado.getString("id_operacion"), utc.toInstant(ZoneOffset.UTC),
                resultado.getString("actor"), resultado.getString("rol_actor"),
                resultado.getString("accion"), resultado.getString("recurso"),
                resultado.getString("id_recurso"),
                ResultadoAuditoria.valueOf(resultado.getString("resultado")), resultado.getString("detalle"));
    }

    private static String consulta(FiltrosAuditoria filtros) {
        List<String> condiciones = new ArrayList<>();
        if (filtros.desde() != null) {
            condiciones.add("instante_utc >= ?");
        }
        if (filtros.hasta() != null) {
            condiciones.add("instante_utc <= ?");
        }
        agregar(condiciones, "accion", filtros.accion());
        agregar(condiciones, "recurso", filtros.recurso());
        agregar(condiciones, "resultado", filtros.resultado());
        agregar(condiciones, "actor", filtros.actor());
        return condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
    }

    private static void agregar(List<String> condiciones, String columna, String valor) {
        if (valor != null) {
            condiciones.add(columna + " = ?");
        }
    }

    private static int enlazarFiltros(PreparedStatement sentencia, FiltrosAuditoria filtros) throws SQLException {
        int indice = 1;
        if (filtros.desde() != null) {
            sentencia.setObject(indice++, LocalDateTime.ofInstant(filtros.desde(), ZoneOffset.UTC));
        }
        if (filtros.hasta() != null) {
            sentencia.setObject(indice++, LocalDateTime.ofInstant(filtros.hasta(), ZoneOffset.UTC));
        }
        if (filtros.accion() != null) sentencia.setString(indice++, filtros.accion());
        if (filtros.recurso() != null) sentencia.setString(indice++, filtros.recurso());
        if (filtros.resultado() != null) sentencia.setString(indice++, filtros.resultado());
        if (filtros.actor() != null) sentencia.setString(indice++, filtros.actor());
        return indice;
    }

    private static DataSource dataSourceDesdeEntorno() {
        MysqlDataSource dataSource = new MysqlDataSource();
        dataSource.setURL(valorEntornoObligatorio("MYSQL_URL"));
        dataSource.setUser(valorEntornoObligatorio("MYSQL_USER"));
        dataSource.setPassword(valorEntornoObligatorio("MYSQL_PASSWORD"));
        return dataSource;
    }

    private static String valorEntornoObligatorio(String nombre) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Debe configurarse la variable de entorno " + nombre + ".");
        }
        return valor;
    }
}
