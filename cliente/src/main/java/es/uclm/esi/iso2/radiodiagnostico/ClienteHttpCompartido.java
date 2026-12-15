package es.uclm.esi.iso2.radiodiagnostico;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;

/** Transporte HTTP único para que la cookie de sesión se comparta entre los clientes funcionales. */
public final class ClienteHttpCompartido {
    private static volatile Runnable alExpirar = () -> { };
    private static final CookieManager COOKIE_JAR = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private static final HttpClient INSTANCIA = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .cookieHandler(COOKIE_JAR)
            .build();
    private ClienteHttpCompartido() { }
    public static HttpClient instancia() { return INSTANCIA; }
    public static void limpiarCookies() { COOKIE_JAR.getCookieStore().removeAll(); }
    public static void alExpirar(Runnable accion) { alExpirar = accion == null ? () -> { } : accion; }
    public static <T> java.net.http.HttpResponse<T> enviar(HttpClient http,
            java.net.http.HttpRequest request, java.net.http.HttpResponse.BodyHandler<T> handler)
            throws java.io.IOException, InterruptedException {
        var response = http.send(request, handler);
        if (response.statusCode() == 401 && !"/auth/login".equals(request.uri().getPath())) alExpirar.run();
        return response;
    }
}
