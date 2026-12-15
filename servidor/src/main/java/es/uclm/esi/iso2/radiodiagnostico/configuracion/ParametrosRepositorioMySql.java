package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/** Parámetros en las tablas {@code parametro_horario} y {@code tipo_prueba} (CdU33, D-010, D-026). */
public class ParametrosRepositorioMySql implements ParametrosRepositorio {

    /** La tabla del horario tiene como mucho una fila, con este id. */
    static final int ID_HORARIO = 1;

    private static final String BUSCAR_HORARIO = """
            SELECT hora_apertura, hora_cierre, duracion_minutos FROM parametro_horario WHERE id = ?
            """;
    private static final String GUARDAR_HORARIO = """
            INSERT INTO parametro_horario (id, hora_apertura, hora_cierre, duracion_minutos) VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE hora_apertura = VALUES(hora_apertura), hora_cierre = VALUES(hora_cierre),
                duracion_minutos = VALUES(duracion_minutos)
            """;
    private static final String BORRAR_HORARIO = """
            DELETE FROM parametro_horario WHERE id = ?
            """;
    private static final String BUSCAR_TIPOS = """
            SELECT nombre, admite_seguimiento, disponible FROM tipo_prueba ORDER BY orden
            """;
    private static final String CONTAR_TIPOS = """
            SELECT COUNT(*) FROM tipo_prueba
            """;
    private static final String GUARDAR_TIPO = """
            INSERT INTO tipo_prueba (nombre, admite_seguimiento, disponible) VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE admite_seguimiento = VALUES(admite_seguimiento), disponible = VALUES(disponible)
            """;

    private final DataSource dataSource;

    public ParametrosRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public ParametrosRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public Optional<HorarioCitacion> buscarHorario() {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_HORARIO)) {
            statement.setInt(1, ID_HORARIO);
            try (ResultSet fila = statement.executeQuery()) {
                if (!fila.next()) {
                    return Optional.empty();
                }
                return Optional.of(new HorarioCitacion(fila.getTime("hora_apertura").toLocalTime(),
                        fila.getTime("hora_cierre").toLocalTime(), fila.getInt("duracion_minutos")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo leer el horario.", e);
        }
    }

    @Override
    public void guardarHorario(HorarioCitacion horario) {
        Objects.requireNonNull(horario, "El horario es obligatorio");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(GUARDAR_HORARIO)) {
            statement.setInt(1, ID_HORARIO);
            statement.setTime(2, Time.valueOf(horario.apertura()));
            statement.setTime(3, Time.valueOf(horario.cierre()));
            statement.setInt(4, horario.duracionMinutos());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar el horario.", e);
        }
    }

    @Override
    public void borrarHorario() {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BORRAR_HORARIO)) {
            statement.setInt(1, ID_HORARIO);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo restablecer el horario.", e);
        }
    }

    /**
     * Si la tabla está vacía (no se ejecutaron los INSERT de schema.sql), se devuelve el catálogo por defecto;
     * al guardar el primer tipo se guardan también los por defecto (PX-2).
     */
    @Override
    public List<TipoPrueba> buscarTiposPrueba() {
        List<TipoPrueba> tipos = new ArrayList<>();
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_TIPOS);
             ResultSet filas = statement.executeQuery()) {
            while (filas.next()) {
                tipos.add(new TipoPrueba(filas.getString("nombre"), filas.getBoolean("admite_seguimiento"),
                        filas.getBoolean("disponible")));
            }
            return tipos.isEmpty() ? TipoPrueba.POR_DEFECTO : tipos;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo leer el catálogo de tipos de prueba.", e);
        }
    }

    @Override
    public void guardarTipoPrueba(TipoPrueba tipo) {
        Objects.requireNonNull(tipo, "El tipo de prueba es obligatorio");
        try (var connection = dataSource.getConnection()) {
            // PX-2: con la tabla vacía, el catálogo que se ve es el por defecto (buscarTiposPrueba). Se guarda
            // antes, en su orden, para que no desaparezca al guardar el primer tipo. Si el tipo es uno de ellos,
            // el ON DUPLICATE KEY UPDATE lo actualiza en su sitio.
            if (catalogoVacio(connection)) {
                for (TipoPrueba porDefecto : TipoPrueba.POR_DEFECTO) {
                    guardar(connection, porDefecto);
                }
            }
            guardar(connection, tipo);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar el tipo de prueba.", e);
        }
    }

    private static boolean catalogoVacio(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(CONTAR_TIPOS);
             ResultSet fila = statement.executeQuery()) {
            return fila.next() && fila.getInt(1) == 0;
        }
    }

    private static void guardar(Connection connection, TipoPrueba tipo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(GUARDAR_TIPO)) {
            statement.setString(1, tipo.nombre());
            statement.setBoolean(2, tipo.admiteSeguimiento());
            statement.setBoolean(3, tipo.disponible());
            statement.executeUpdate();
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
