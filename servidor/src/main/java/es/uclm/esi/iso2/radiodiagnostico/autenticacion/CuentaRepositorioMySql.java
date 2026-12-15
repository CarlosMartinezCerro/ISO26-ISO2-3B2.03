package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import java.sql.*;
import java.util.Optional;

/** Repositorio JDBC. Obtiene la configuración de conexión de MYSQL_URL/USER/PASSWORD. */
public final class CuentaRepositorioMySql implements CuentaRepositorio {
    private final String url;
    private final String usuario;
    private final char[] contrasena;

    public CuentaRepositorioMySql() {
        this(System.getenv("MYSQL_URL"), System.getenv("MYSQL_USER"), System.getenv("MYSQL_PASSWORD"));
    }

    public CuentaRepositorioMySql(String url, String usuario, String contrasena) {
        validarUrl(url);
        this.url = url;
        this.usuario = usuario == null ? "" : usuario;
        this.contrasena = contrasena == null ? new char[0] : contrasena.toCharArray();
    }

    public static CuentaRepositorioMySql conCredenciales(String url, String usuario, char[] contrasena) {
        return new CuentaRepositorioMySql(url, usuario, contrasena);
    }

    private CuentaRepositorioMySql(String url, String usuario, char[] contrasena) {
        validarUrl(url);
        this.url = url;
        this.usuario = usuario == null ? "" : usuario;
        this.contrasena = contrasena == null ? new char[0] : contrasena.clone();
    }

    private static void validarUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("MYSQL_URL es obligatoria para autenticación.");
        }
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, usuario, new String(contrasena));
    }

    @Override public void close() { java.util.Arrays.fill(contrasena, '\0'); }

    @Override public Optional<Cuenta> buscar(String identificador) {
        String sql = "SELECT identificador, hash_contrasena, sal, dni_funcional, rol, habilitada FROM cuenta WHERE identificador = ?";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, identificador);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(new Cuenta(r.getString("identificador"), r.getString("hash_contrasena"),
                        r.getString("sal"), r.getString("dni_funcional"), Rol.valueOf(r.getString("rol")),
                        r.getBoolean("habilitada")));
            }
        } catch (SQLException e) { throw new IllegalStateException("No se pudo consultar la cuenta.", e); }
    }

    @Override public void guardarSiNoExiste(Cuenta cuenta) {
        String sql = "INSERT IGNORE INTO cuenta (identificador, hash_contrasena, sal, dni_funcional, rol, habilitada) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, cuenta.identificador()); p.setString(2, cuenta.hashContrasena()); p.setString(3, cuenta.sal());
            p.setString(4, cuenta.dniFuncional()); p.setString(5, cuenta.rol().name()); p.setBoolean(6, cuenta.habilitada());
            p.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("No se pudo provisionar la cuenta inicial.", e); }
    }
}
