package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU9, unidades RM ({@link EncuestaRepositorioEnMemoria}) y RS ({@link EncuestaRepositorioMySql}). El
 * repositorio MySQL se prueba con una base de datos falsa hecha con {@link Proxy} (dobles manuales), que guarda
 * las filas en una lista y puede fallar con {@link SQLException}. Diseño: docs/testing/CdU9-diseno-pruebas.md.
 */
@DisplayName("CdU9 · Repositorios de encuestas")
class EncuestaRepositorioCdU9Test {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 1, 9, 0);

    static Encuesta encuesta(String id, String cita, LocalDateTime fecha, String comentario) {
        return new Encuesta(id, cita, "12345678Z", 1, 2, 4, 5, comentario, fecha);
    }

    // ------------------------------------------------------------------ RM

    @Nested
    @DisplayName("RM · En memoria")
    class EnMemoria {

        @Test
        @DisplayName("RM-EU-01: vacío")
        void vacio() {
            EncuestaRepositorioEnMemoria r = new EncuestaRepositorioEnMemoria();
            assertEquals(0, r.contar());
            assertEquals(Optional.empty(), r.buscarPorCita("CIT-001"));
            assertEquals(List.of(), r.buscarTodas());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RM-EU-02 a RM-EU-04: buscar por cita")
        @CsvSource({"RM-EU-02, CIT-001, true", "RM-EU-03, cit-001, true", "RM-EU-04, CIT-002, false"})
        void buscarPorCita(String id, String cita, boolean encontrada) {
            EncuestaRepositorioEnMemoria r = new EncuestaRepositorioEnMemoria();
            r.guardar(encuesta("ENC-001", "CIT-001", T0, null));
            assertEquals(encontrada, r.buscarPorCita(cita).isPresent(), id);
        }

        @Test
        @DisplayName("RM-EU-05: todas, de la más reciente a la más antigua, y contar")
        void todas() {
            EncuestaRepositorioEnMemoria r = new EncuestaRepositorioEnMemoria();
            r.guardar(encuesta("ENC-001", "CIT-001", T0, null));
            r.guardar(encuesta("ENC-002", "CIT-002", T0.plusDays(2), null));
            r.guardar(encuesta("ENC-003", "CIT-003", T0.plusDays(1), null));
            assertEquals(List.of("ENC-002", "ENC-003", "ENC-001"),
                    r.buscarTodas().stream().map(Encuesta::id).toList());
            assertEquals(3, r.contar());
        }

        @Test
        @DisplayName("RM-EU-06: guardar null")
        void guardarNull() {
            assertThrows(NullPointerException.class, () -> new EncuestaRepositorioEnMemoria().guardar(null));
        }
    }

    // ------------------------------------------------------------------ RS

    @Nested
    @DisplayName("RS · MySQL")
    class MySql {

        @Test
        @DisplayName("RS-EU-01: guardar escribe todas las columnas")
        void guardar() {
            BaseFalsa bd = new BaseFalsa();
            new EncuestaRepositorioMySql(bd.dataSource()).guardar(encuesta("ENC-001", "CIT-001", T0, "Bien"));
            assertEquals(1, bd.filas.size());
            Map<Integer, Object> p = bd.ultimosParametros;
            assertEquals(List.of("ENC-001", "CIT-001", "12345678Z", 1, 2, 4, 5, "Bien", Timestamp.valueOf(T0)),
                    List.of(p.get(1), p.get(2), p.get(3), p.get(4), p.get(5), p.get(6), p.get(7), p.get(8), p.get(9)));
            assertTrue(bd.ultimaSql.startsWith("INSERT INTO encuesta"));
        }

        @Test
        @DisplayName("RS-EU-02: guardar con comentario null")
        void guardarSinComentario() {
            BaseFalsa bd = new BaseFalsa();
            new EncuestaRepositorioMySql(bd.dataSource()).guardar(encuesta("ENC-001", "CIT-001", T0, null));
            assertEquals(null, bd.ultimosParametros.get(8));
        }

        @Test
        @DisplayName("RS-EU-03 y 04: buscar por cita, encontrada y no encontrada")
        void buscarPorCita() {
            BaseFalsa bd = new BaseFalsa();
            EncuestaRepositorioMySql r = new EncuestaRepositorioMySql(bd.dataSource());
            r.guardar(encuesta("ENC-001", "CIT-001", T0, "Bien"));
            assertEquals(Optional.of(encuesta("ENC-001", "CIT-001", T0, "Bien")), r.buscarPorCita("CIT-001"));
            assertEquals(Optional.empty(), r.buscarPorCita("CIT-002"));
        }

        @Test
        @DisplayName("RS-EU-05 y 06: todas y contar (0 y 2)")
        void todasYContar() {
            BaseFalsa bd = new BaseFalsa();
            EncuestaRepositorioMySql r = new EncuestaRepositorioMySql(bd.dataSource());
            assertEquals(0, r.contar());
            assertEquals(List.of(), r.buscarTodas());
            r.guardar(encuesta("ENC-001", "CIT-001", T0, null));
            r.guardar(encuesta("ENC-002", "CIT-002", T0.plusDays(1), null));
            assertEquals(2, r.contar());
            assertEquals(2, r.buscarTodas().size());
            assertTrue(bd.ultimaSql.contains("COUNT") || bd.ultimaSql.contains("ORDER BY fecha_respuesta DESC"));
        }

        @Test
        @DisplayName("RS-EU-07: contar sin filas en el resultado devuelve 0")
        void contarSinFilas() {
            BaseFalsa bd = new BaseFalsa();
            bd.contarSinFilas = true;
            assertEquals(0, new EncuestaRepositorioMySql(bd.dataSource()).contar());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("RS-EU-08 a RS-EU-11: la base de datos falla → IllegalStateException")
        @CsvSource({"RS-EU-08, guardar", "RS-EU-09, buscarPorCita", "RS-EU-10, buscarTodas", "RS-EU-11, contar"})
        void falla(String id, String operacion) {
            BaseFalsa bd = new BaseFalsa();
            bd.falla = true;
            EncuestaRepositorioMySql r = new EncuestaRepositorioMySql(bd.dataSource());
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> {
                switch (operacion) {
                    case "guardar" -> r.guardar(encuesta("ENC-001", "CIT-001", T0, null));
                    case "buscarPorCita" -> r.buscarPorCita("CIT-001");
                    case "buscarTodas" -> r.buscarTodas();
                    default -> r.contar();
                }
            }, id);
            assertInstanceOf(SQLException.class, e.getCause(), id);
        }

        @Test
        @DisplayName("RS-EU-12: guardar null y DataSource null")
        void nulos() {
            assertThrows(NullPointerException.class,
                    () -> new EncuestaRepositorioMySql(new BaseFalsa().dataSource()).guardar(null));
            assertThrows(NullPointerException.class, () -> new EncuestaRepositorioMySql((DataSource) null));
        }
    }

    /** Base de datos falsa: interpreta las cuatro sentencias del repositorio sobre una lista de filas. */
    static final class BaseFalsa {
        final List<Map<String, Object>> filas = new ArrayList<>();
        Map<Integer, Object> ultimosParametros;
        String ultimaSql;
        boolean falla;
        boolean contarSinFilas;

        DataSource dataSource() {
            return (DataSource) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {DataSource.class},
                    (proxy, metodo, args) -> switch (metodo.getName()) {
                        case "getConnection" -> {
                            if (falla) {
                                throw new SQLException("BD caída");
                            }
                            yield conexion();
                        }
                        case "getLogWriter" -> new PrintWriter(System.out);
                        case "getParentLogger" -> Logger.getGlobal();
                        default -> null;
                    });
        }

        private Connection conexion() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Connection.class},
                    (proxy, metodo, args) -> switch (metodo.getName()) {
                        case "prepareStatement" -> sentencia((String) args[0]);
                        default -> null;
                    });
        }

        private PreparedStatement sentencia(String sql) {
            ultimaSql = sql;
            Map<Integer, Object> parametros = new HashMap<>();
            ultimosParametros = parametros;
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {PreparedStatement.class}, (proxy, metodo, args) -> {
                        String n = metodo.getName();
                        if (n.startsWith("set")) {
                            parametros.put((Integer) args[0], args[1]);
                            return null;
                        }
                        if (n.equals("executeUpdate")) {
                            Map<String, Object> fila = new HashMap<>();
                            String[] columnas = {"id", "id_cita", "dni_paciente", "atencion", "puntualidad",
                                "instalaciones", "informacion", "comentario", "fecha_respuesta"};
                            for (int i = 0; i < columnas.length; i++) {
                                fila.put(columnas[i], parametros.get(i + 1));
                            }
                            filas.add(fila);
                            return 1;
                        }
                        if (n.equals("executeQuery")) {
                            if (sql.contains("COUNT")) {
                                return resultado(contarSinFilas ? List.of() : List.of(Map.of("1", filas.size())));
                            }
                            if (sql.contains("WHERE id_cita")) {
                                return resultado(filas.stream()
                                        .filter(f -> f.get("id_cita").equals(parametros.get(1))).toList());
                            }
                            return resultado(filas);
                        }
                        return null;
                    });
        }

        private ResultSet resultado(List<Map<String, Object>> datos) {
            int[] i = {-1};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {ResultSet.class},
                    (proxy, metodo, args) -> switch (metodo.getName()) {
                        case "next" -> ++i[0] < datos.size();
                        case "getString" -> (String) datos.get(i[0]).get((String) args[0]);
                        case "getInt" -> args[0] instanceof Integer
                                ? (Integer) datos.get(i[0]).get("1")
                                : (Integer) datos.get(i[0]).get((String) args[0]);
                        case "getTimestamp" -> (Timestamp) datos.get(i[0]).get((String) args[0]);
                        default -> null;
                    });
        }
    }
}
