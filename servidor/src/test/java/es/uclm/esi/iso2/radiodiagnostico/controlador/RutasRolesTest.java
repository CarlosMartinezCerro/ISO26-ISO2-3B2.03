package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.radiodiagnostico.Servidor;
import es.uclm.esi.iso2.radiodiagnostico.rol.Permiso;
import es.uclm.esi.iso2.radiodiagnostico.rol.PermisosPorDefecto;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import io.javalin.Javalin;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.EnumSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CdU34: prueba de integración de {@code GET /roles} y {@code PUT} y {@code DELETE /roles/{rol}/permisos}. */
class RutasRolesTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private RolRepositorioEnMemoria roles;
    private Javalin app;

    @BeforeEach
    void arrancarServidor() {
        roles = new RolRepositorioEnMemoria();
        app = Servidor.crear(new RutasRoles(new ControladorRoles(new ServicioRolesImpl(roles)))).start(0);
    }

    @AfterEach
    void pararServidor() {
        app.stop();
    }

    @Test
    void consultarDevuelve200ConLosRolesYElCatalogo() throws Exception {
        HttpResponse<String> respuesta = enviar("GET", "/roles", null);

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("\"rol\":\"PERSONAL_ADMINISTRATIVO\""));
        assertTrue(respuesta.body().contains("\"codigo\":\"AUDITAR_ACCESOS\""));
    }

    @Test
    void configurarDevuelve200YGuardaLosPermisos() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "/roles/medico/permisos",
                "{\"permisos\":[\"CONSULTAR_CITAS\",\"SOLICITAR_PRUEBAS\"]}");

        assertEquals(200, respuesta.statusCode());
        assertEquals(EnumSet.of(Permiso.CONSULTAR_CITAS, Permiso.SOLICITAR_PRUEBAS), roles.permisos(Rol.MEDICO));
    }

    @Test
    void configurarConPermisoInexistenteDevuelve400() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "/roles/MEDICO/permisos", "{\"permisos\":[\"VOLAR\"]}");

        assertEquals(400, respuesta.statusCode());
        assertTrue(respuesta.body().contains("No existe el permiso VOLAR."));
    }

    @Test
    void configurarSinListaOConCuerpoMalFormadoDevuelve400() throws Exception {
        assertEquals(400, enviar("PUT", "/roles/MEDICO/permisos", "{}").statusCode());
        HttpResponse<String> mal = enviar("PUT", "/roles/MEDICO/permisos", "esto no es json");
        assertEquals(400, mal.statusCode());
        assertTrue(mal.body().contains(RutasRoles.PETICION_MAL_FORMADA));
        assertEquals(PermisosPorDefecto.de(Rol.MEDICO), roles.permisos(Rol.MEDICO));
    }

    @Test
    void configurarRolInexistenteDevuelve404() throws Exception {
        assertEquals(404, enviar("PUT", "/roles/JEFE/permisos", "{\"permisos\":[]}").statusCode());
    }

    @Test
    void quitarAlAdministradorLaGestionDeRolesDevuelve409() throws Exception {
        HttpResponse<String> respuesta = enviar("PUT", "/roles/ADMINISTRADOR/permisos", "{\"permisos\":[]}");

        assertEquals(409, respuesta.statusCode());
        assertTrue(roles.permisos(Rol.ADMINISTRADOR).contains(Permiso.GESTIONAR_ROLES_Y_PERMISOS));
    }

    @Test
    void restablecerDevuelve200YVuelveALosPermisosPorDefecto() throws Exception {
        roles.guardar(Rol.MEDICO, EnumSet.noneOf(Permiso.class));

        HttpResponse<String> respuesta = enviar("DELETE", "/roles/MEDICO/permisos", null);

        assertEquals(200, respuesta.statusCode());
        assertFalse(roles.permisos(Rol.MEDICO).isEmpty());
        assertEquals(PermisosPorDefecto.de(Rol.MEDICO), roles.permisos(Rol.MEDICO));
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo)
            throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return http.send(peticion, HttpResponse.BodyHandlers.ofString());
    }
}
