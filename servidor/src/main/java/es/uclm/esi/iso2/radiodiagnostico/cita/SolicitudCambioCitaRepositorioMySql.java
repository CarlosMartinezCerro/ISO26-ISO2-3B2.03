package es.uclm.esi.iso2.radiodiagnostico.cita;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

public class SolicitudCambioCitaRepositorioMySql implements SolicitudCambioCitaRepositorio {

    private static final String GUARDAR = """
            INSERT INTO solicitud_cambio_cita
                (id, id_cita, dni_paciente, fecha_hora_actual, fecha_hora_propuesta,
                 motivo, estado, fecha_solicitud)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String BUSCAR_POR_CITA = """
            SELECT id, id_cita, dni_paciente, fecha_hora_actual, fecha_hora_propuesta,
                   motivo, estado, fecha_solicitud
            FROM solicitud_cambio_cita
            WHERE id_cita = ?
            """;

    private final DataSource dataSource;

    public SolicitudCambioCitaRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public SolicitudCambioCitaRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(SolicitudCambioCita solicitud) {
        Objects.requireNonNull(solicitud, "La solicitud de cambio es obligatoria");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(GUARDAR)) {
            statement.setString(1, solicitud.id());
            statement.setString(2, solicitud.idCita());
            statement.setString(3, solicitud.dniPaciente());
            statement.setTimestamp(4, Timestamp.valueOf(solicitud.fechaHoraActual()));
            statement.setTimestamp(5, Timestamp.valueOf(solicitud.fechaHoraPropuesta()));
            statement.setString(6, solicitud.motivo());
            statement.setString(7, solicitud.estado().name());
            statement.setTimestamp(8, Timestamp.valueOf(solicitud.fechaSolicitud()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar la solicitud de cambio.", e);
        }
    }

    @Override
    public List<SolicitudCambioCita> buscarPorCita(String idCita) {
        List<SolicitudCambioCita> solicitudes = new ArrayList<>();
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_CITA)) {
            statement.setString(1, idCita);
            try (ResultSet filas = statement.executeQuery()) {
                while (filas.next()) {
                    solicitudes.add(convertir(filas));
                }
            }
            return solicitudes;
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "No se pudieron buscar las solicitudes de cambio de la cita.", e);
        }
    }

    private SolicitudCambioCita convertir(ResultSet fila) throws SQLException {
        return new SolicitudCambioCita(
                fila.getString("id"),
                fila.getString("id_cita"),
                fila.getString("dni_paciente"),
                fila.getTimestamp("fecha_hora_actual").toLocalDateTime(),
                fila.getTimestamp("fecha_hora_propuesta").toLocalDateTime(),
                fila.getString("motivo"),
                EstadoSolicitudCambio.valueOf(fila.getString("estado")),
                fila.getTimestamp("fecha_solicitud").toLocalDateTime());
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
            throw new IllegalStateException(
                    "Debe configurarse la variable de entorno " + nombre + ".");
        }
        return valor;
    }
}
