package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU17, unidades YG y YC, con JDBC simulado con Mockito. Diseño: docs/testing/CdU17-diseno-pruebas.md
 * (4.4, 6.3 y 7.3). Solo están los casos que no cubre (o cubre en parte) {@link ImagenRepositorioMySqlTest}.
 */
@DisplayName("CdU17 · ImagenRepositorioMySql")
class ImagenRepositorioMySqlCdU17Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 18, 10, 0);
    private static final byte[] CONTENIDO = {1, 2, 3};
    private static final Imagen G1 = imagen("pacs-test/IMG-001");
    private static final Imagen G2 = imagen(null);

    private DataSource dataSource;
    private Connection conexion;
    private PreparedStatement sentencia;
    private ResultSet filas;
    private ImagenRepositorioMySql repositorio;

    @BeforeEach
    void crearRepositorio() throws SQLException {
        dataSource = mock(DataSource.class);
        conexion = mock(Connection.class);
        sentencia = mock(PreparedStatement.class);
        filas = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(conexion);
        when(conexion.prepareStatement(anyString())).thenReturn(sentencia);
        when(sentencia.executeQuery()).thenReturn(filas);
        when(sentencia.executeUpdate()).thenReturn(1);
        repositorio = new ImagenRepositorioMySql(dataSource);
    }

    @Nested
    @DisplayName("YG y YC · Each use")
    class EachUse {

        @Test
        @DisplayName("YC-EU-01: la tabla está vacía")
        void contarCero() throws SQLException {
            when(filas.next()).thenReturn(true);
            when(filas.getInt(1)).thenReturn(0);

            assertEquals(0, repositorio.contar());
        }

        @Test
        @DisplayName("YC-EU-02: 998 imágenes (el test actual usa otro valor)")
        void contarNovecientasNoventaYOcho() throws SQLException {
            when(filas.next()).thenReturn(true);
            when(filas.getInt(1)).thenReturn(998);

            assertEquals(998, repositorio.contar());
        }

        @Test
        @DisplayName("YG-PW-04: imagen sin referencia del PACS")
        void guardarSinReferencia() throws SQLException {
            repositorio.guardar(G2);

            verify(sentencia).setString(1, "IMG-001");
            verify(sentencia).setString(2, "INF-001");
            verify(sentencia).setString(3, "12345678Z");
            verify(sentencia).setString(4, "MED-001");
            verify(sentencia).setString(5, "Radiografía");
            verify(sentencia).setString(6, "torax.dcm");
            verify(sentencia).setBytes(7, CONTENIDO);
            verify(sentencia).setTimestamp(8, Timestamp.valueOf(FECHA));
            verify(sentencia).setString(9, null);
            verify(sentencia).executeUpdate();
        }
    }

    @Nested
    @DisplayName("YG · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("Fallos de la base de datos al guardar")
        @CsvSource({"YG-PW-03, G1, B3", "YG-PW-05, G2, B2", "YG-PW-06, G2, B3"})
        void falloAlGuardarPairwise(String id, String imagen, String fallo) throws SQLException {
            SQLException causa = new SQLException("Conexión perdida");
            if (fallo.equals("B2")) {
                when(sentencia.executeUpdate()).thenThrow(causa);
            } else {
                when(dataSource.getConnection()).thenThrow(causa);
            }

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> repositorio.guardar(imagen.equals("G1") ? G1 : G2), id);
            assertSame(causa, error.getCause(), id);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Imagen null: no se pide conexión")
        @CsvSource({"YG-PW-08, B2", "YG-PW-09, B3"})
        void imagenNulaPairwise(String id, String fallo) throws SQLException {
            if (fallo.equals("B2")) {
                when(sentencia.executeUpdate()).thenThrow(new SQLException("Conexión perdida"));
            } else {
                when(dataSource.getConnection()).thenThrow(new SQLException("Conexión perdida"));
            }

            assertThrows(NullPointerException.class, () -> repositorio.guardar(null), id);
            verify(dataSource, never()).getConnection();
        }
    }

    private static Imagen imagen(String referencia) {
        return new Imagen("IMG-001", "INF-001", "12345678Z", "MED-001", "Radiografía", "torax.dcm",
                CONTENIDO, FECHA, referencia);
    }
}
