package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/** Repositorio de encuestas en MySQL (D-010). Tabla {@code encuesta} de schema.sql. */
public class EncuestaRepositorioMySql implements EncuestaRepositorio {

    private static final String COLUMNAS = "id, id_cita, dni_paciente, atencion, puntualidad, instalaciones, "
            + "informacion, comentario, fecha_respuesta";
    private static final String INSERTAR = "INSERT INTO encuesta (" + COLUMNAS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String BUSCAR_POR_CITA = "SELECT " + COLUMNAS + " FROM encuesta WHERE id_cita = ?";
    private static final String BUSCAR_TODAS = "SELECT " + COLUMNAS + " FROM encuesta ORDER BY fecha_respuesta DESC";
    private static final String CONTAR = "SELECT COUNT(*) FROM encuesta";

    private final DataSource dataSource;

    public EncuestaRepositorioMySql() {
        this(dataSourceDesdeEntorno());
    }

    public EncuestaRepositorioMySql(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "El DataSource es obligatorio");
    }

    @Override
    public void guardar(Encuesta encuesta) {
        Objects.requireNonNull(encuesta, "La encuesta es obligatoria");
        try (var conexion = dataSource.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(INSERTAR)) {
            sentencia.setString(1, encuesta.id());
            sentencia.setString(2, encuesta.idCita());
            sentencia.setString(3, encuesta.dniPaciente());
            sentencia.setInt(4, encuesta.atencion());
            sentencia.setInt(5, encuesta.puntualidad());
            sentencia.setInt(6, encuesta.instalaciones());
            sentencia.setInt(7, encuesta.informacion());
            sentencia.setString(8, encuesta.comentario());
            sentencia.setTimestamp(9, Timestamp.valueOf(encuesta.fechaRespuesta()));
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo guardar la encuesta.", e);
        }
    }

    @Override
    public Optional<Encuesta> buscarPorCita(String idCita) {
        try (var conexion = dataSource.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(BUSCAR_POR_CITA)) {
            sentencia.setString(1, idCita);
            try (ResultSet filas = sentencia.executeQuery()) {
                return filas.next() ? Optional.of(leer(filas)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo buscar la encuesta.", e);
        }
    }

    @Override
    public List<Encuesta> buscarTodas() {
        try (var conexion = dataSource.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(BUSCAR_TODAS);
             ResultSet filas = sentencia.executeQuery()) {
            List<Encuesta> encuestas = new ArrayList<>();
            while (filas.next()) {
                encuestas.add(leer(filas));
            }
            return encuestas;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron buscar las encuestas.", e);
        }
    }

    @Override
    public int contar() {
        try (var conexion = dataSource.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(CONTAR);
             ResultSet filas = sentencia.executeQuery()) {
            return filas.next() ? filas.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron contar las encuestas.", e);
        }
    }

    private static Encuesta leer(ResultSet fila) throws SQLException {
        return new Encuesta(fila.getString("id"), fila.getString("id_cita"), fila.getString("dni_paciente"),
                fila.getInt("atencion"), fila.getInt("puntualidad"), fila.getInt("instalaciones"),
                fila.getInt("informacion"), fila.getString("comentario"),
                fila.getTimestamp("fecha_respuesta").toLocalDateTime());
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
