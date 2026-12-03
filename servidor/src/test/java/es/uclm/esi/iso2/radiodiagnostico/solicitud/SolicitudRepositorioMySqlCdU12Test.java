package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class SolicitudRepositorioMySqlCdU12Test {
    @Nested class EachUse {
        @Test @DisplayName("RG-EU-01")
        void guardaLosSeisCamposDeLaSolicitud() throws Exception {
            DataSource ds = mock(DataSource.class); Connection c = mock(Connection.class); PreparedStatement p = mock(PreparedStatement.class);
            when(ds.getConnection()).thenReturn(c); when(c.prepareStatement(anyString())).thenReturn(p);
            new SolicitudRepositorioMySql(ds).guardar(solicitud());
            verify(p).setString(1, "SOL-1"); verify(p).setString(2, "12345678A");
            verify(p).setString(3, "00000001R"); verify(p).setString(4, "TAC");
            verify(p).setString(5, "URGENTE"); verify(p).setString(6, "PENDIENTE");
            verify(p).executeUpdate();
        }

        @Test @DisplayName("RG15-EU-02")
        void cancelaSoloSiLaSolicitudSiguePendienteYEsPropia() throws Exception {
            DataSource ds = mock(DataSource.class); Connection c = mock(Connection.class);
            PreparedStatement p = mock(PreparedStatement.class);
            when(ds.getConnection()).thenReturn(c); when(c.prepareStatement(anyString())).thenReturn(p);
            when(p.executeUpdate()).thenReturn(1);

            assertTrue(new SolicitudRepositorioMySql(ds).cancelarPendiente("SOL-1", "00000001R"));

            verify(p).setString(1, "CANCELADA"); verify(p).setString(2, "SOL-1");
            verify(p).setString(3, "00000001R"); verify(p).setString(4, "PENDIENTE");
        }
    }

    @Nested class Pairwise {
        @ParameterizedTest(name = "RG-PW-{index}")
        @CsvFileSource(resources = "/cdu12/jdbc-fallos.csv", numLinesToSkip = 0)
        void erroresDeConexionYEjecucionSeEnvolveran(String puntoFallo) throws Exception {
            DataSource ds = mock(DataSource.class); Connection c = mock(Connection.class); PreparedStatement p = mock(PreparedStatement.class);
            SQLException causa = new SQLException("fallo " + puntoFallo);
            if (puntoFallo.equals("CONEXION")) when(ds.getConnection()).thenThrow(causa);
            else { when(ds.getConnection()).thenReturn(c); when(c.prepareStatement(anyString())).thenReturn(p); when(p.executeUpdate()).thenThrow(causa); }
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> new SolicitudRepositorioMySql(ds).guardar(solicitud()));
            assertSame(causa, e.getCause());
        }
    }

    @Nested class ErrorGuessing {
        @Test @DisplayName("RG-PF-01")
        void rechazaSolicitudNulaSinAbrirConexion() throws Exception {
            DataSource ds = mock(DataSource.class);
            assertThrows(NullPointerException.class, () -> new SolicitudRepositorioMySql(ds).guardar(null));
            verifyNoInteractions(ds);
        }
    }

    private static SolicitudPrueba solicitud() { return new SolicitudPrueba("SOL-1", "12345678A", "00000001R", "TAC", PrioridadSolicitud.URGENTE, EstadoSolicitud.PENDIENTE); }
}
