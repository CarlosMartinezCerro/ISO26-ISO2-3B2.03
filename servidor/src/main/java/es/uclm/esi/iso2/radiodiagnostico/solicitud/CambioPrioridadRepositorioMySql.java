package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

/** Registro de cambios de prioridad en la tabla {@code cambio_prioridad} (CdU30, D-010). */
public class CambioPrioridadRepositorioMySql implements CambioPrioridadRepositorio {

    private static final String GUARDAR = """
            INSERT INTO cambio_prioridad (id_solicitud, prioridad_anterior, prioridad_nueva, motivo, fecha_cambio)
            VALUES (?, ?, ?, ?, ?)
            """;
    private static final String BUSCAR_POR_SOLICITUD = """
            SELECT id_solicitud, prioridad_anterior, prioridad_nueva, motivo, fecha_cambio
            FROM cambio_prioridad WHERE id_solicitud = ?
            ORDER BY fecha_cambio, id
            """;

    private final DataSource dataSource;

    public CambioPrioridadRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public CambioPrioridadRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(CambioPrioridad cambio) {
        Objects.requireNonNull(cambio, "El cambio es obligatorio");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(GUARDAR)) {
            statement.setString(1, cambio.idSolicitud());
            statement.setString(2, cambio.prioridadAnterior().name());
            statement.setString(3, cambio.prioridadNueva().name());
            statement.setString(4, cambio.motivo());
            statement.setTimestamp(5, Timestamp.valueOf(cambio.fechaCambio()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo registrar el cambio de prioridad.", e);
        }
    }

    @Override
    public List<CambioPrioridad> buscarPorSolicitud(String idSolicitud) {
        List<CambioPrioridad> cambios = new ArrayList<>();
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_SOLICITUD)) {
            statement.setString(1, idSolicitud);
            try (ResultSet filas = statement.executeQuery()) {
                while (filas.next()) {
                    cambios.add(new CambioPrioridad(filas.getString("id_solicitud"),
                            PrioridadSolicitud.valueOf(filas.getString("prioridad_anterior")),
                            PrioridadSolicitud.valueOf(filas.getString("prioridad_nueva")),
                            filas.getString("motivo"),
                            filas.getTimestamp("fecha_cambio").toLocalDateTime()));
                }
            }
            return cambios;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron buscar los cambios de prioridad.", e);
        }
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
