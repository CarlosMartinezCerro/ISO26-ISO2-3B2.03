package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CdU35 · ClienteAuditoriaHttp")
class ClienteAuditoriaHttpTest {
    @Test
    @DisplayName("CH-EU-01: consulta los filtros codificados y deserializa la página")
    void consultaPagina() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.cuerpo = "{\"correcto\":true,\"mensaje\":\"ok\",\"pagina\":{\"eventos\":[],\"total\":0,\"pagina\":0,\"tamanoPagina\":25}}";
        ClienteAuditoriaHttp cliente = new ClienteAuditoriaHttp("http://localhost:7070/", http);
        FiltrosAuditoriaCliente filtros = new FiltrosAuditoriaCliente(null, null,
                "CONSULTAR INFORME", null, null, "admin 1", 0, 25);

        ResultadoConsultaAuditoriaCliente resultado = cliente.consultar(filtros);

        assertTrue(resultado.correcto());
        assertEquals(0, resultado.pagina().total());
        HttpRequest request = http.peticiones.getFirst();
        assertEquals("GET", request.method());
        assertTrue(request.uri().getRawQuery().contains("accion=CONSULTAR+INFORME"));
        assertTrue(request.uri().getRawQuery().contains("actor=admin+1"));
    }

    @Test
    @DisplayName("CH-CE-01: conserva el rechazo HTTP del servidor como error de dominio")
    void respuesta401NoEsExito() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.codigo = 401;
        http.cuerpo = "{\"correcto\":false,\"mensaje\":\"Se requiere identidad\",\"pagina\":null}";
        ResultadoConsultaAuditoriaCliente resultado = new ClienteAuditoriaHttp("http://localhost", http)
                .consultar(new FiltrosAuditoriaCliente(null, null, null, null, null, null, 0, 25));

        assertEquals(false, resultado.correcto());
        assertEquals("Se requiere identidad", resultado.mensaje());
    }

    @Test
    @DisplayName("CH-CE-02: respuesta JSON mal formada genera error de comunicación")
    void jsonMalFormado() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.cuerpo = "no es json";
        ClienteAuditoriaHttp cliente = new ClienteAuditoriaHttp("http://localhost", http);

        assertThrows(ErrorComunicacionAuditoriaException.class, () -> cliente.consultar(
                new FiltrosAuditoriaCliente(null, null, null, null, null, null, 0, 25)));
    }

    @Test
    @DisplayName("CH-CE-03: fallo de red se muestra como fallo")
    void errorDeTransporte() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.fallo = new IOException("offline");
        ClienteAuditoriaHttp cliente = new ClienteAuditoriaHttp("http://localhost", http);
        assertThrows(ErrorComunicacionAuditoriaException.class,
                () -> cliente.consultar(new FiltrosAuditoriaCliente(null, null, null, null, null, null, 0, 25)));
    }
}
