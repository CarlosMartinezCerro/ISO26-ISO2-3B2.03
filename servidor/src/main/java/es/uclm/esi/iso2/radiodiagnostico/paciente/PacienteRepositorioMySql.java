package es.uclm.esi.iso2.radiodiagnostico.paciente;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

public class PacienteRepositorioMySql implements PacienteRepositorio {

    private static final String INSERTAR_PACIENTE = """
            INSERT INTO paciente (dni, nombre, apellidos, fecha_nacimiento, telefono)
            VALUES (?, ?, ?, ?, ?)
            """;
    private static final String BUSCAR_PACIENTE_POR_DNI = """
            SELECT dni, nombre, apellidos, fecha_nacimiento, telefono
            FROM paciente
            WHERE dni = ?
            """;

    private static final String ACTUALIZAR_PACIENTE = """
            UPDATE paciente
            SET nombre = ?, apellidos = ?, fecha_nacimiento = ?, telefono = ?
            WHERE dni = ?
            """;
    private static final String ELIMINAR_PACIENTE = "DELETE FROM paciente WHERE dni = ?";
    private static final String CONTAR_PACIENTES = "SELECT COUNT(*) FROM paciente";

    private final DataSource dataSource;

    public PacienteRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public PacienteRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(Paciente paciente) {
        Objects.requireNonNull(paciente, "El paciente es obligatorio");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERTAR_PACIENTE)) {
            statement.setString(1, paciente.dni());
            statement.setString(2, paciente.nombre());
            statement.setString(3, paciente.apellidos());
            statement.setDate(4, Date.valueOf(paciente.fechaNacimiento()));
            statement.setString(5, paciente.telefono());
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new PacienteDuplicadoException(
                        "Ya existe un paciente con el DNI " + paciente.dni() + ".");
            }
            throw new IllegalStateException("No se pudo guardar el paciente.", e);
        }
    }

    @Override
    public Optional<Paciente> buscarPorDni(String dni) {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(BUSCAR_PACIENTE_POR_DNI)) {
            statement.setString(1, dni);
            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Paciente(
                        resultado.getString("dni"),
                        resultado.getString("nombre"),
                        resultado.getString("apellidos"),
                        resultado.getDate("fecha_nacimiento").toLocalDate(),
                        resultado.getString("telefono")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar el paciente.", e);
        }
    }

    @Override
    public void actualizar(Paciente paciente) {
        Objects.requireNonNull(paciente, "El paciente es obligatorio");
        int filas;
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(ACTUALIZAR_PACIENTE)) {
            statement.setString(1, paciente.nombre());
            statement.setString(2, paciente.apellidos());
            statement.setDate(3, Date.valueOf(paciente.fechaNacimiento()));
            statement.setString(4, paciente.telefono());
            statement.setString(5, paciente.dni());
            filas = statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo modificar el paciente.", e);
        }
        if (filas == 0) {
            throw new PacienteNoEncontradoException(
                    "No existe ningún paciente con el DNI " + paciente.dni() + ".");
        }
    }

    @Override
    public boolean eliminar(String dni) {
        Objects.requireNonNull(dni, "El DNI es obligatorio");
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(ELIMINAR_PACIENTE)) {
            statement.setString(1, dni);
            return statement.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new PacienteConDatosAsociadosException(
                    "No se ha podido dar de baja al paciente porque tiene datos asociados.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo eliminar el paciente.", e);
        }
    }

    @Override
    public int contar() {
        try (var connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CONTAR_PACIENTES);
             ResultSet resultado = statement.executeQuery()) {
            resultado.next();
            return resultado.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar los pacientes.", e);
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
