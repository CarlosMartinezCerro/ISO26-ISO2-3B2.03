package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import java.io.Console;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Provisionamiento manual y exclusivo para entornos locales de desarrollo. */
public final class ProvisionadorCuentasDemo {
    static final String URL_MYSQL_PREDETERMINADA = "jdbc:mysql://localhost:3306/radiodiagnostico";
    private static final List<CuentaDemo> CUENTAS = List.of(
            new CuentaDemo("demo.paciente", "CdU38-Paciente!", "DEMO-PACIENTE-CDU38", Rol.PACIENTE),
            new CuentaDemo("demo.medico", "CdU38-Medico!", "00000001R", Rol.MEDICO),
            new CuentaDemo("demo.administrativo", "CdU38-Administrativo!", "DEMO-ADMINISTRATIVO-CDU38",
                    Rol.PERSONAL_ADMINISTRATIVO),
            new CuentaDemo("demo.administrador", "CdU38-Administrador!", "DEMO-ADMINISTRADOR-CDU38",
                    Rol.ADMINISTRADOR));

    private ProvisionadorCuentasDemo() {
    }

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Este provisionador requiere una consola interactiva. Ejecútelo desde una terminal compatible.");
            return;
        }
        ejecutar(new ConsolaTerminal(console),
                (url, usuario, contrasena) -> DriverManager.getConnection(
                        url, usuario, new String(contrasena)),
                CuentaRepositorioMySql::conCredenciales,
                new HashContrasenas(), System.out, System.err);
    }

    static void ejecutar(ConsolaDesarrollo consola, ConexionMySql conexionMySql,
                         FabricaRepositorio fabricaRepositorio, HashContrasenas hashes,
                         PrintStream salida, PrintStream error) {
        if (consola == null) {
            error.println("Este provisionador requiere una consola interactiva. Ejecútelo desde una terminal compatible.");
            return;
        }
        Objects.requireNonNull(conexionMySql, "El conector MySQL es obligatorio");
        Objects.requireNonNull(fabricaRepositorio, "La fábrica de repositorios es obligatoria");
        Objects.requireNonNull(hashes, "El generador de hashes es obligatorio");
        Objects.requireNonNull(salida, "La salida es obligatoria");
        Objects.requireNonNull(error, "La salida de errores es obligatoria");

        String url = consola.leerLinea("URL JDBC MySQL [" + URL_MYSQL_PREDETERMINADA + "]: ");
        if (url == null) {
            error.println("No se pudo leer la URL. No se ha modificado la base de datos.");
            return;
        }
        url = url.isBlank() ? URL_MYSQL_PREDETERMINADA : url.trim();

        String usuario = consola.leerLinea("Usuario MySQL: ");
        if (usuario == null) {
            error.println("No se pudo leer el usuario. No se ha modificado la base de datos.");
            return;
        }
        char[] contrasena = consola.leerContrasena("Contraseña MySQL: ");
        if (contrasena == null) {
            error.println("No se pudo leer la contraseña. No se ha modificado la base de datos.");
            return;
        }

        try {
            String confirmacion = consola.leerLinea(
                    "Escriba exactamente DESARROLLO para confirmar: ");
            if (!"DESARROLLO".equals(confirmacion)) {
                salida.println("Confirmación no válida. No se ha modificado la base de datos.");
                return;
            }

            try (Connection ignored = conexionMySql.conectar(url, usuario, contrasena)) {
                salida.println("Conexión a MySQL comprobada.");
            } catch (SQLException e) {
                error.println("No se pudo conectar a MySQL; no se ha creado ninguna cuenta. "
                        + "Compruebe la URL, el usuario, la contraseña y que el servidor esté accesible.");
                return;
            }

            try (CuentaRepositorio repositorio = fabricaRepositorio.crear(url, usuario, contrasena)) {
                provisionar(repositorio, hashes, salida);
            } catch (IllegalStateException e) {
                error.println("No se pudo completar el provisionamiento: " + e.getMessage());
            }
        } finally {
            Arrays.fill(contrasena, '\0');
        }
    }

    static void provisionar(CuentaRepositorio repositorio, HashContrasenas hashes, PrintStream salida) {
        Objects.requireNonNull(repositorio, "El repositorio de cuentas es obligatorio");
        Objects.requireNonNull(hashes, "El generador de hashes es obligatorio");
        Objects.requireNonNull(salida, "La salida es obligatoria");

        for (CuentaDemo demo : CUENTAS) {
            if (repositorio.buscar(demo.identificador()).isPresent()) {
                salida.println("La cuenta " + demo.identificador() + " ya existe; no se ha modificado.");
                continue;
            }

            char[] secreto = demo.contrasena().toCharArray();
            Cuenta cuenta;
            try {
                String sal = hashes.nuevoSalt();
                cuenta = new Cuenta(demo.identificador(), hashes.calcular(secreto, sal), sal,
                        demo.dniFuncional(), demo.rol(), true);
            } finally {
                Arrays.fill(secreto, '\0');
            }

            repositorio.guardarSiNoExiste(cuenta);
            Cuenta persistida = repositorio.buscar(demo.identificador())
                    .orElseThrow(() -> new IllegalStateException(
                            "No se encontró la cuenta después de intentar provisionarla: " + demo.identificador()));
            if (persistida.hashContrasena().equals(cuenta.hashContrasena())
                    && persistida.sal().equals(cuenta.sal())) {
                salida.println("Cuenta " + demo.identificador() + " creada con rol " + demo.rol() + ".");
            } else {
                salida.println("La cuenta " + demo.identificador()
                        + " ya existe; no se ha modificado.");
            }
        }
    }

    interface ConsolaDesarrollo {
        String leerLinea(String prompt);

        char[] leerContrasena(String prompt);
    }

    @FunctionalInterface
    interface ConexionMySql {
        Connection conectar(String url, String usuario, char[] contrasena) throws SQLException;
    }

    @FunctionalInterface
    interface FabricaRepositorio {
        CuentaRepositorio crear(String url, String usuario, char[] contrasena);
    }

    private record ConsolaTerminal(Console consola) implements ConsolaDesarrollo {
        @Override
        public String leerLinea(String prompt) {
            return consola.readLine("%s", prompt);
        }

        @Override
        public char[] leerContrasena(String prompt) {
            return consola.readPassword("%s", prompt);
        }
    }

    private record CuentaDemo(String identificador, String contrasena, String dniFuncional, Rol rol) {
    }
}
