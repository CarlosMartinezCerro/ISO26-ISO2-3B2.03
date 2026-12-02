package es.uclm.esi.iso2.radiodiagnostico.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba el cliente HTTP del CdU27 con un {@link HttpClientFalso}, sin red. */
class ClienteCancelacionCitasHttpTest {

    private static final DatosCancelacionCita DATOS =
            new DatosCancelacionCita("CITA-SOL-001", "Avería del equipo");

    private HttpClientFalso http;
    private ClienteCancelacionCitas cliente;

    @BeforeEach
    void crearCliente() {
        http = new HttpClientFalso();
        cliente = new ClienteCancelacionCitasHttp("http://localhost:7070/", http);
    }

    @Test
    void enviaElMotivoALaRutaDeLaCita() {
        http.cuerpo = "{\"correcto\":true,\"mensaje\":\"Cita CITA-SOL-001 cancelada.\"}";

        ResultadoCancelacion resultado = cliente.cancelarCita(DATOS);

        assertEquals(new ResultadoCancelacion(true, "Cita CITA-SOL-001 cancelada."), resultado);
        assertEquals("POST", http.peticiones.get(0).method());
        assertEquals("/citas/CITA-SOL-001/cancelacion", http.peticiones.get(0).uri().getRawPath());
        assertEquals("{\"motivo\":\"Avería del equipo\"}", http.cuerpos.get(0));
    }

    @Test
    void codificaLosEspaciosDelCodigo() {
        assertEquals("/citas/CITA%20SOL/cancelacion", ClienteCancelacionCitasHttp.ruta("CITA SOL"));
    }

    @Test
    void rechazoDelServidorSeDevuelveComoResultado() {
        http.codigo = 400;
        http.cuerpo = "{\"correcto\":false,\"mensaje\":\"La cita CITA-SOL-001 ya está cancelada.\"}";

        ResultadoCancelacion resultado = cliente.cancelarCita(DATOS);

        assertEquals(new ResultadoCancelacion(false, "La cita CITA-SOL-001 ya está cancelada."), resultado);
    }

    @Test
    void falloDeRedLanzaErrorComunicacion() {
        http.falloRed = new IOException("Conexión rechazada");

        assertThrows(ErrorComunicacionException.class, () -> cliente.cancelarCita(DATOS));
    }

    @Test
    void cuerpoNullLanzaErrorComunicacion() {
        http.cuerpo = "null";

        assertThrows(ErrorComunicacionException.class, () -> cliente.cancelarCita(DATOS));
    }

    @Test
    void cuerpoMalFormadoLanzaErrorComunicacion() {
        http.cuerpo = "<html>error</html>";

        assertThrows(ErrorComunicacionException.class, () -> cliente.cancelarCita(DATOS));
    }

    @Test
    void urlSinEsquemaLanzaErrorComunicacion() {
        ClienteCancelacionCitas malConfigurado = new ClienteCancelacionCitasHttp("localhost:7070", http);

        assertThrows(ErrorComunicacionException.class, () -> malConfigurado.cancelarCita(DATOS));
    }
}
