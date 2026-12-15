package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import static org.junit.jupiter.api.Assertions.*;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAutenticacion;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import java.util.*;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import io.javalin.Javalin;
import org.junit.jupiter.api.Test;

class AutenticacionCdU38Test {
    @Test void loginMantieneCookieAutorizaYLogoutInvalida() throws Exception {
        HashContrasenas hashes = new HashContrasenas(100_000);
        String salt = hashes.nuevoSalt(); char[] clave = "clave-segura".toCharArray();
        Cuenta cuenta = new Cuenta("medico", hashes.calcular(clave, salt), salt, "00000001R", Rol.MEDICO, true);
        CuentaRepositorio repo = new CuentaRepositorio() {
            public Optional<Cuenta> buscar(String id) { return "medico".equals(id) ? Optional.of(cuenta) : Optional.empty(); }
            public void guardarSiNoExiste(Cuenta c) { throw new UnsupportedOperationException(); }
        };
        GestorSesiones sesiones = new GestorSesiones();
        ServicioRoles roles = new ServicioRolesImpl(new RolRepositorioEnMemoria());
        Javalin app = Javalin.create();
        new RutasAutenticacion(new ServicioAutenticacionImpl(repo, hashes), sesiones, roles).registrar(app);
        app.post("/solicitudes", ctx -> ctx.status(201).result("ok"));
        app.start(0);
        try {
            CookieManager jar = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            HttpClient http = HttpClient.newBuilder().cookieHandler(jar).build();
            String base = "http://localhost:" + app.port();
            HttpResponse<String> sinSesion = http.send(HttpRequest.newBuilder(URI.create(base + "/auth/sesion")).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(401, sinSesion.statusCode());
            HttpResponse<String> origenAjeno = http.send(HttpRequest.newBuilder(URI.create(base + "/auth/login"))
                    .header("Origin", "https://sitio-ajeno.example")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}")).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(403, origenAjeno.statusCode());
            HttpRequest login = HttpRequest.newBuilder(URI.create(base + "/auth/login"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"identificador\":\"medico\",\"contrasena\":\"clave-segura\"}")).build();
            HttpResponse<String> acceso = http.send(login, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, acceso.statusCode());
            String cookie = acceso.headers().firstValue("Set-Cookie").orElseThrow();
            assertTrue(cookie.contains("HttpOnly")); assertTrue(cookie.contains("SameSite=Lax"));
            assertTrue(acceso.body().contains("SOLICITAR_PRUEBAS"));
            assertFalse(jar.getCookieStore().getCookies().isEmpty(), "El cliente HTTP debe conservar la cookie de sesión.");
            HttpResponse<String> solicitud = http.send(HttpRequest.newBuilder(URI.create(base + "/solicitudes"))
                    .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(201, solicitud.statusCode());
            HttpResponse<String> sinPermiso = http.send(HttpRequest.newBuilder(URI.create(base + "/parametros"))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(403, sinPermiso.statusCode());
            HttpResponse<String> recursoAjeno = http.send(HttpRequest.newBuilder(
                    URI.create(base + "/medicos/00000002W/solicitudes")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(403, recursoAjeno.statusCode());
            HttpResponse<String> cierre = http.send(HttpRequest.newBuilder(URI.create(base + "/auth/logout"))
                    .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(204, cierre.statusCode());
            HttpResponse<String> expirada = http.send(HttpRequest.newBuilder(URI.create(base + "/auth/sesion")).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(401, expirada.statusCode());
        } finally { app.stop(); }
    }

    @Test void sesionExpiraDespuesDeTreintaMinutos() {
        RelojMutable reloj = new RelojMutable(Instant.parse("2026-12-11T12:00:00Z"));
        GestorSesiones sesiones = new GestorSesiones(reloj);
        IdentidadAutenticada identidad = new IdentidadAutenticada("u1", "dni1", Rol.PACIENTE);
        String token = sesiones.crear(identidad);

        assertEquals(identidad, sesiones.obtener(token).orElseThrow());
        reloj.avanzar(Duration.ofMinutes(31));
        assertTrue(sesiones.obtener(token).isEmpty());
    }

    @Test void credencialesValidasInvalidasYCuentaDeshabilitada() {
        HashContrasenas hashes = new HashContrasenas(100_000);
        char[] secreto = "clave-segura".toCharArray();
        String salt = hashes.nuevoSalt();
        assertNotEquals(salt, hashes.nuevoSalt());
        assertThrows(IllegalArgumentException.class, () -> new HashContrasenas(99_999));
        Cuenta valida = new Cuenta("medico-1", hashes.calcular(secreto, salt), salt, "DNI-1", Rol.MEDICO, true);
        Cuenta deshabilitada = new Cuenta("inactiva", hashes.calcular(secreto, salt), salt, "DNI-2", Rol.PACIENTE, false);
        Map<String, Cuenta> cuentas = Map.of(valida.identificador(), valida, deshabilitada.identificador(), deshabilitada);
        ServicioAutenticacion servicio = new ServicioAutenticacionImpl(new CuentaRepositorio() {
            public Optional<Cuenta> buscar(String id) { return Optional.ofNullable(cuentas.get(id)); }
            public void guardarSiNoExiste(Cuenta cuenta) { throw new UnsupportedOperationException(); }
        }, hashes);

        assertEquals("DNI-1", servicio.autenticar(" medico-1 ", secreto).orElseThrow().dniFuncional());
        assertTrue(servicio.autenticar("medico-1", "incorrecta".toCharArray()).isEmpty());
        assertTrue(servicio.autenticar("inexistente", secreto).isEmpty());
        assertTrue(servicio.autenticar("inactiva", secreto).isEmpty());
        assertTrue(servicio.autenticar(" ", secreto).isEmpty());
        assertTrue(servicio.autenticar("medico-1", new char[0]).isEmpty());
        assertNotEquals(new String(secreto), valida.hashContrasena());
    }

    private static final class RelojMutable extends Clock {
        private Instant instante;
        RelojMutable(Instant instante) { this.instante = instante; }
        void avanzar(Duration duracion) { instante = instante.plus(duracion); }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return instante; }
    }

    @Test void sesionesSonAisladasRecuperablesEInvalidables() {
        GestorSesiones sesiones = new GestorSesiones();
        IdentidadAutenticada usuario1 = new IdentidadAutenticada("u1", "dni1", Rol.MEDICO);
        IdentidadAutenticada usuario2 = new IdentidadAutenticada("u2", "dni2", Rol.PACIENTE);
        String t1 = sesiones.crear(usuario1), t2 = sesiones.crear(usuario2);
        assertNotEquals(t1, t2);
        assertEquals(usuario1, sesiones.obtener(t1).orElseThrow());
        assertEquals(usuario2, sesiones.obtener(t2).orElseThrow());
        sesiones.invalidar(t1);
        assertTrue(sesiones.obtener(t1).isEmpty());
        assertEquals(usuario2, sesiones.obtener(t2).orElseThrow());
        assertTrue(sesiones.obtener(null).isEmpty());
    }
}
