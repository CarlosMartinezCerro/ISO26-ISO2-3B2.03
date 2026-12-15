package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

public class SolicitudRepositorioMySql implements SolicitudRepositorio {

    private static final String GUARDAR = """
            INSERT INTO solicitud (id, dni_paciente, dni_medico, tipo_prueba, prioridad, estado, fecha_solicitud)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE dni_paciente = VALUES(dni_paciente), dni_medico = VALUES(dni_medico),
                tipo_prueba = VALUES(tipo_prueba), prioridad = VALUES(prioridad),
                estado = VALUES(estado), fecha_solicitud = VALUES(fecha_solicitud)
            """;
    private static final String BUSCAR_POR_ID = """
            SELECT id, dni_paciente, dni_medico, tipo_prueba, prioridad, estado, fecha_solicitud
            FROM solicitud WHERE id = ?
            """;
    private static final String BUSCAR_POR_ESTADO = """
            SELECT id, dni_paciente, dni_medico, tipo_prueba, prioridad, estado, fecha_solicitud
            FROM solicitud WHERE estado = ?
            """;
    private static final String BUSCAR_POR_PACIENTE = """
            SELECT id, dni_paciente, dni_medico, tipo_prueba, prioridad, estado, fecha_solicitud
            FROM solicitud WHERE dni_paciente = ?
            """;
    private static final String BUSCAR_POR_MEDICO = """
            SELECT id, dni_paciente, dni_medico, tipo_prueba, prioridad, estado, fecha_solicitud
            FROM solicitud WHERE dni_medico = ?
            """;
    private static final String CANCELAR_PENDIENTE = """
            UPDATE solicitud SET estado = ? WHERE id = ? AND dni_medico = ? AND estado = ?
            """;
    /** CdU30 (PX-1): una sola sentencia, así la comprobación y el cambio no se pueden separar. */
    private static final String CAMBIAR_PRIORIDAD_PENDIENTE = """
            UPDATE solicitud SET prioridad = ? WHERE id = ? AND estado = 'PENDIENTE' AND prioridad = ?
            """;
    private static final String CONTAR_SOLICITUDES = "SELECT COUNT(*) FROM solicitud";
    private static final String CONTAR_POR_PRIORIDAD = """
            SELECT prioridad, COUNT(*) AS cantidad FROM solicitud GROUP BY prioridad
            """;

    private final DataSource dataSource;

    public SolicitudRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public SolicitudRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public Optional<SolicitudPrueba> buscarPorId(String id) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_ID)) {
            statement.setString(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? Optional.of(convertir(resultado)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar la solicitud.", e);
        }
    }

    @Override
    public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
        return buscar(BUSCAR_POR_ESTADO, estado.name());
    }

    @Override
    public List<SolicitudPrueba> buscarPorPaciente(String dniPaciente) {
        return buscar(BUSCAR_POR_PACIENTE, dniPaciente);
    }

    @Override
    public List<SolicitudPrueba> buscarPorMedico(String dniMedico) {
        return buscar(BUSCAR_POR_MEDICO, dniMedico);
    }

    private List<SolicitudPrueba> buscar(String consulta, String parametro) {
        List<SolicitudPrueba> resultado = new ArrayList<>();
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(consulta)) {
            statement.setString(1, parametro);
            try (ResultSet filas = statement.executeQuery()) {
                while (filas.next()) {
                    resultado.add(convertir(filas));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron buscar las solicitudes.", e);
        }
    }

    @Override
    public void guardar(SolicitudPrueba solicitud) {
        Objects.requireNonNull(solicitud, "La solicitud es obligatoria");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(GUARDAR)) {
            statement.setString(1, solicitud.id());
            statement.setString(2, solicitud.dniPaciente());
            statement.setString(3, solicitud.dniMedico());
            statement.setString(4, solicitud.tipoPrueba());
            statement.setString(5, solicitud.prioridad().name());
            statement.setString(6, solicitud.estado().name());
            // CdU30: la fecha de la solicitud, para ordenar por antigüedad (null en las históricas).
            statement.setTimestamp(7, solicitud.fechaSolicitud() == null ? null
                    : Timestamp.valueOf(solicitud.fechaSolicitud()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar la solicitud.", e);
        }
    }

    @Override
    public boolean cancelarPendiente(String id, String dniMedico) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CANCELAR_PENDIENTE)) {
            statement.setString(1, EstadoSolicitud.CANCELADA.name());
            statement.setString(2, id);
            statement.setString(3, dniMedico);
            statement.setString(4, EstadoSolicitud.PENDIENTE.name());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo cancelar la solicitud.", e);
        }
    }

    @Override
    public boolean cambiarPrioridadPendiente(String id, PrioridadSolicitud prioridadEsperada,
                                             PrioridadSolicitud nuevaPrioridad) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CAMBIAR_PRIORIDAD_PENDIENTE)) {
            statement.setString(1, nuevaPrioridad.name());
            statement.setString(2, id);
            statement.setString(3, prioridadEsperada.name());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo cambiar la prioridad de la solicitud.", e);
        }
    }

    @Override
    public int contar() {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CONTAR_SOLICITUDES);
             ResultSet resultado = statement.executeQuery()) {
            resultado.next();
            return resultado.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar las solicitudes.", e);
        }
    }

    @Override
    public Map<PrioridadSolicitud, Integer> contarPorPrioridad() {
        Map<PrioridadSolicitud, Integer> resultado = new EnumMap<>(PrioridadSolicitud.class);
        for (PrioridadSolicitud prioridad : PrioridadSolicitud.values()) {
            resultado.put(prioridad, 0);
        }
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CONTAR_POR_PRIORIDAD);
             ResultSet filas = statement.executeQuery()) {
            while (filas.next()) {
                resultado.put(PrioridadSolicitud.valueOf(filas.getString("prioridad")),
                        filas.getInt("cantidad"));
            }
            return resultado;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar las solicitudes por prioridad.", e);
        }
    }

    private SolicitudPrueba convertir(ResultSet fila) throws SQLException {
        return new SolicitudPrueba(fila.getString("id"), fila.getString("dni_paciente"),
                fila.getString("dni_medico"),
                fila.getString("tipo_prueba"),
                PrioridadSolicitud.valueOf(fila.getString("prioridad")),
                EstadoSolicitud.valueOf(fila.getString("estado")),
                fecha(fila.getTimestamp("fecha_solicitud")));
    }

    private static LocalDateTime fecha(Timestamp valor) {
        return valor == null ? null : valor.toLocalDateTime();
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
