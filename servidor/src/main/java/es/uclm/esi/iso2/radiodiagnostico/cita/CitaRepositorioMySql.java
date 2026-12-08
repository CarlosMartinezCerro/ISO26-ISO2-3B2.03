
package es.uclm.esi.iso2.radiodiagnostico.cita;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

public class CitaRepositorioMySql implements CitaRepositorio {

    private static final String INSERTAR_CITA = """
            INSERT INTO cita (id, id_solicitud, dni_paciente, tipo_prueba,
                              fecha_hora, sala, estado,
                              motivo_cambio, num_reprogramaciones)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String BUSCAR_POR_SOLICITUD = """
            SELECT id, id_solicitud, dni_paciente, tipo_prueba,
                   fecha_hora, sala, estado,
                   motivo_cambio, num_reprogramaciones
            FROM cita
            WHERE id_solicitud = ?
            """;

    private static final String BUSCAR_POR_DNI = """
            SELECT id, id_solicitud, dni_paciente, tipo_prueba,
                   fecha_hora, sala, estado,
                   motivo_cambio, num_reprogramaciones
            FROM cita
            WHERE UPPER(dni_paciente) = UPPER(?)
            ORDER BY fecha_hora
            """;

    /** Rango del tipo DATE de MySQL (PX-1). */
    private static final LocalDate PRIMER_DIA_MYSQL = LocalDate.of(1000, 1, 1);
    private static final LocalDate ULTIMO_DIA_MYSQL = LocalDate.of(9999, 12, 31);

    /** Compara solo el día: así no hay que sumar un día a "hasta", que con LocalDate.MAX se desbordaría. */
    private static final String BUSCAR_ENTRE_FECHAS = """
            SELECT id, id_solicitud, dni_paciente, tipo_prueba,
                   fecha_hora, sala, estado,
                   motivo_cambio, num_reprogramaciones
            FROM cita
            WHERE DATE(fecha_hora) BETWEEN ? AND ?
            ORDER BY fecha_hora
            """;

    private static final String BUSCAR_POR_ID = """
            SELECT id, id_solicitud, dni_paciente, tipo_prueba,
                   fecha_hora, sala, estado,
                   motivo_cambio, num_reprogramaciones
            FROM cita
            WHERE id = ?
            """;

    private static final String ACTUALIZAR_CITA = """
            UPDATE cita
            SET id_solicitud = ?, dni_paciente = ?, tipo_prueba = ?,
                fecha_hora = ?, sala = ?, estado = ?,
                motivo_cambio = COALESCE(?, motivo_cambio),
                num_reprogramaciones = GREATEST(num_reprogramaciones, ?)
            WHERE id = ?
            """;

    private static final String REGISTRAR_REALIZACION = """
            UPDATE cita SET estado = ?
            WHERE id = ? AND estado IN (?, ?)
            """;

    private static final String INSERTAR_REALIZACION = """
            INSERT INTO realizacion_prueba (id_cita, incidencias)
            VALUES (?, ?)
            """;

    private static final String BUSCAR_REALIZACION_POR_CITA = """
            SELECT id_cita, incidencias
            FROM realizacion_prueba
            WHERE id_cita = ?
            """;
    private static final String CONTAR_CITAS = "SELECT COUNT(*) FROM cita";
    private static final String CONTAR_POR_ESTADO = """
            SELECT estado, COUNT(*) AS cantidad FROM cita GROUP BY estado
            """;

    private static final String EXISTE_CITA = """
            SELECT COUNT(*)
            FROM cita
            WHERE sala = ? AND fecha_hora = ? AND estado <> 'CANCELADA'
            """;

    // `<=>` es la igualdad de MySQL que admite null: con un id excluido null no se excluye ninguna
    // cita, como en el repositorio en memoria. Con `id <> NULL` no se contaría ninguna (PX-6).
    // Las citas canceladas (CdU27) no ocupan la sala, como en EXISTE_CITA.
    private static final String EXISTE_SOLAPAMIENTO = """
            SELECT COUNT(*)
            FROM cita
            WHERE sala = ? AND NOT (id <=> ?) AND fecha_hora < ? AND fecha_hora > ?
              AND estado <> 'CANCELADA'
            """;

    private final DataSource dataSource;

    public CitaRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public CitaRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(Cita cita) {
        Objects.requireNonNull(cita, "La cita es obligatoria");

        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERTAR_CITA)) {

            statement.setString(1, cita.id());
            statement.setString(2, cita.idSolicitud());
            statement.setString(3, cita.dniPaciente());
            statement.setString(4, cita.tipoPrueba());
            statement.setTimestamp(5, Timestamp.valueOf(cita.fechaHora()));
            statement.setString(6, cita.sala());
            statement.setString(7, cita.estado().name());
            statement.setString(8, cita.motivoCambio());
            statement.setInt(9, cita.numReprogramaciones());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar la cita.", e);
        }
    }

    @Override
    public Optional<Cita> buscarPorSolicitud(String idSolicitud) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_SOLICITUD)) {

            statement.setString(1, idSolicitud);

            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }

                return Optional.of(convertirCita(resultado));
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar la cita.", e);
        }
    }

    @Override
    public List<Cita> buscarPorDniPaciente(String dniPaciente) {
        List<Cita> citas = new ArrayList<>();

        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_DNI)) {

            statement.setString(1, dniPaciente);

            try (ResultSet resultado = statement.executeQuery()) {
                while (resultado.next()) {
                    citas.add(convertirCita(resultado));
                }
            }

            return citas;

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron buscar las citas del paciente.", e);
        }
    }

    @Override
    public List<Cita> buscarEntreFechas(LocalDate desde, LocalDate hasta) {
        List<Cita> citas = new ArrayList<>();

        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_ENTRE_FECHAS)) {

            statement.setDate(1, Date.valueOf(enRangoMySql(desde)));
            statement.setDate(2, Date.valueOf(enRangoMySql(hasta)));

            try (ResultSet resultado = statement.executeQuery()) {
                while (resultado.next()) {
                    citas.add(convertirCita(resultado));
                }
            }

            return citas;

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron buscar las citas entre las fechas.", e);
        }
    }

    /**
     * Limita la fecha al rango del tipo DATE de MySQL. {@link Date#valueOf(LocalDate)} no admite años
     * fuera de ese rango y daría otra fecha: con {@code LocalDate.MIN} a {@code LocalDate.MAX} se pediría
     * un intervalo invertido y la agenda saldría vacía, a diferencia del repositorio en memoria (PX-1).
     * Ninguna cita guardada puede estar fuera del rango, así que el resultado no cambia.
     */
    private static LocalDate enRangoMySql(LocalDate fecha) {
        if (fecha.isBefore(PRIMER_DIA_MYSQL)) {
            return PRIMER_DIA_MYSQL;
        }
        return fecha.isAfter(ULTIMO_DIA_MYSQL) ? ULTIMO_DIA_MYSQL : fecha;
    }

    @Override
    public Optional<Cita> buscarPorId(String id) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_POR_ID)) {

            statement.setString(1, id);

            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }

                return Optional.of(convertirCita(resultado));
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar la cita.", e);
        }
    }

    @Override
    public int contar() {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CONTAR_CITAS);
             ResultSet resultado = statement.executeQuery()) {
            resultado.next();
            return resultado.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar las citas.", e);
        }
    }

    @Override
    public Map<EstadoCita, Integer> contarPorEstado() {
        Map<EstadoCita, Integer> resultado = new EnumMap<>(EstadoCita.class);
        for (EstadoCita estado : EstadoCita.values()) {
            resultado.put(estado, 0);
        }
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CONTAR_POR_ESTADO);
             ResultSet filas = statement.executeQuery()) {
            while (filas.next()) {
                resultado.put(EstadoCita.valueOf(filas.getString("estado")), filas.getInt("cantidad"));
            }
            return resultado;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar las citas por estado.", e);
        }
    }

    @Override
    public void actualizar(Cita cita) {
        Objects.requireNonNull(cita, "La cita es obligatoria");

        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(ACTUALIZAR_CITA)) {

            statement.setString(1, cita.idSolicitud());
            statement.setString(2, cita.dniPaciente());
            statement.setString(3, cita.tipoPrueba());
            statement.setTimestamp(4, Timestamp.valueOf(cita.fechaHora()));
            statement.setString(5, cita.sala());
            statement.setString(6, cita.estado().name());
            statement.setString(7, cita.motivoCambio());
            statement.setInt(8, cita.numReprogramaciones());
            statement.setString(9, cita.id());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo actualizar la cita.", e);
        }
    }

    @Override
    public boolean registrarRealizacion(Cita citaRealizada, RealizacionPrueba realizacion) {
        Objects.requireNonNull(citaRealizada, "La cita es obligatoria");
        Objects.requireNonNull(realizacion, "La realización es obligatoria");
        if (!citaRealizada.id().equals(realizacion.idCita())
                || citaRealizada.estado() != EstadoCita.REALIZADA) {
            throw new IllegalArgumentException("Los datos de realización no corresponden a la cita.");
        }

        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int actualizadas;
                try (PreparedStatement statement = connection.prepareStatement(REGISTRAR_REALIZACION)) {
                    statement.setString(1, EstadoCita.REALIZADA.name());
                    statement.setString(2, citaRealizada.id());
                    statement.setString(3, EstadoCita.ASIGNADA.name());
                    statement.setString(4, EstadoCita.CONFIRMADA.name());
                    actualizadas = statement.executeUpdate();
                }

                if (actualizadas != 1) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(INSERTAR_REALIZACION)) {
                    statement.setString(1, realizacion.idCita());
                    statement.setString(2, realizacion.incidencias());
                    statement.executeUpdate();
                }
                connection.commit();
                return true;
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo registrar la realización de la prueba.", e);
        }
    }

    @Override
    public Optional<RealizacionPrueba> buscarRealizacionPorCita(String idCita) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_REALIZACION_POR_CITA)) {
            statement.setString(1, idCita);
            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                return Optional.of(new RealizacionPrueba(
                        resultado.getString("id_cita"), resultado.getString("incidencias")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar la realización de la prueba.", e);
        }
    }

    @Override
    public boolean existeCitaEn(String sala, LocalDateTime fechaHora) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(EXISTE_CITA)) {

            statement.setString(1, sala);
            statement.setTimestamp(2, Timestamp.valueOf(fechaHora));

            try (ResultSet resultado = statement.executeQuery()) {
                resultado.next();
                return resultado.getInt(1) > 0;
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo comprobar la disponibilidad de la sala.", e);
        }
    }

    @Override
    public boolean existeSolapamiento(String sala, LocalDateTime inicio, Duration duracion,
                                      String idCitaExcluida) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(EXISTE_SOLAPAMIENTO)) {

            // Como todas duran lo mismo, otra cita se solapa si empieza
            // entre inicio - duracion e inicio + duracion (sin incluir los extremos).
            statement.setString(1, sala);
            statement.setString(2, idCitaExcluida);
            statement.setTimestamp(3, Timestamp.valueOf(inicio.plus(duracion)));
            statement.setTimestamp(4, Timestamp.valueOf(inicio.minus(duracion)));

            try (ResultSet resultado = statement.executeQuery()) {
                resultado.next();
                return resultado.getInt(1) > 0;
            }

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo comprobar la disponibilidad de la sala.", e);
        }
    }

    private Cita convertirCita(ResultSet resultado) throws SQLException {
        return new Cita(
                resultado.getString("id"),
                resultado.getString("id_solicitud"),
                resultado.getString("dni_paciente"),
                resultado.getString("tipo_prueba"),
                resultado.getTimestamp("fecha_hora").toLocalDateTime(),
                resultado.getString("sala"),
                convertirEstado(resultado.getString("estado")),
                resultado.getString("motivo_cambio"),
                resultado.getInt("num_reprogramaciones"));
    }

    /** Un estado que no conoce el enum es un dato corrupto de la base de datos (PF-11). */
    private static EstadoCita convertirEstado(String estado) {
        try {
            return EstadoCita.valueOf(estado);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalStateException("Estado de cita desconocido en la base de datos: " + estado, e);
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
            throw new IllegalStateException(
                    "Debe configurarse la variable de entorno " + nombre + ".");
        }
        return valor;
    }
}
