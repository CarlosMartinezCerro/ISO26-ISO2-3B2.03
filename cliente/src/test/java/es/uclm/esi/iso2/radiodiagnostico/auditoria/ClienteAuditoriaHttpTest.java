package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CdU35 - ClienteAuditoriaHttp")
class ClienteAuditoriaHttpTest {
    private static final FiltrosAuditoriaCliente SIN_FILTROS =
            new FiltrosAuditoriaCliente(null, null, null, null, null, null, 0, 25);

    @Test
    @DisplayName("CH-EU-01: envia filtros codificados de forma asincrona y deserializa la pagina")
    void consultaPagina() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.cuerpo = "{\"correcto\":true,\"mensaje\":\"ok\",\"pagina\":{\"eventos\":[],\"total\":0,\"pagina\":0,\"tamanoPagina\":25}}";
        ClienteAuditoriaHttp cliente = new ClienteAuditoriaHttp("http://localhost:7070/", http);
        FiltrosAuditoriaCliente filtros = new FiltrosAuditoriaCliente(null, null,
                "CONSULTAR INFORME", null, null, "admin 1", 0, 25);

        ResultadoConsultaAuditoriaCliente resultado = cliente.consultar(filtros).join();

        assertTrue(resultado.correcto());
        assertEquals(0, resultado.pagina().total());
        HttpRequest request = http.peticiones.getFirst();
        assertEquals("GET", request.method());
        assertTrue(request.uri().getRawQuery().contains("accion=CONSULTAR+INFORME"));
        assertTrue(request.uri().getRawQuery().contains("actor=admin+1"));
        assertFalse(http.envioSincrono);
    }

    @ParameterizedTest(name = "CH-CE-01[{index}]: HTTP {0} conserva el error funcional")
    @CsvSource({
            "401, Se requiere identidad",
            "403, No tiene permiso",
            "400, Formato de filtro invalido",
            "503, Auditoria no disponible"
    })
    void respuestasHttpDeErrorNoSePresentanComoExito(int codigo, String mensaje) {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.codigo = codigo;
        http.cuerpo = "{\"correcto\":false,\"mensaje\":\"" + mensaje + "\",\"pagina\":null}";

        ResultadoConsultaAuditoriaCliente resultado =
                new ClienteAuditoriaHttp("http://localhost", http).consultar(SIN_FILTROS).join();

        assertFalse(resultado.correcto());
        assertEquals(mensaje, resultado.mensaje());
        assertEquals(null, resultado.pagina());
    }

    @Test
    @DisplayName("CH-CE-04: un HTTP 503 nunca se presenta como éxito aunque el JSON diga correcto")
    void estadoHttpPrimaSobreElCuerpo() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.codigo = 503;
        http.cuerpo = "{\"correcto\":true,\"mensaje\":\"ok\",\"pagina\":{\"eventos\":[],\"total\":0,\"pagina\":0,\"tamanoPagina\":25}}";

        ResultadoConsultaAuditoriaCliente resultado =
                new ClienteAuditoriaHttp("http://localhost", http).consultar(SIN_FILTROS).join();

        assertFalse(resultado.correcto());
        assertEquals("El servicio de auditoria no esta disponible.", resultado.mensaje());
        assertEquals(null, resultado.pagina());
    }

    @Test
    @DisplayName("CH-CE-02: respuesta JSON mal formada genera error de comunicacion")
    void jsonMalFormado() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.cuerpo = "no es json";

        var fallo = assertThrows(java.util.concurrent.CompletionException.class,
                () -> new ClienteAuditoriaHttp("http://localhost", http).consultar(SIN_FILTROS).join());
        assertInstanceOf(ErrorComunicacionAuditoriaException.class, fallo.getCause());
    }

    @Test
    @DisplayName("CH-CE-03: fallo de transporte completa la consulta como error")
    void errorDeTransporte() {
        HttpClientFalsoCdU35 http = new HttpClientFalsoCdU35();
        http.fallo = new IOException("offline");

        var fallo = assertThrows(java.util.concurrent.CompletionException.class,
                () -> new ClienteAuditoriaHttp("http://localhost", http).consultar(SIN_FILTROS).join());
        assertInstanceOf(ErrorComunicacionAuditoriaException.class, fallo.getCause());
    }
}
