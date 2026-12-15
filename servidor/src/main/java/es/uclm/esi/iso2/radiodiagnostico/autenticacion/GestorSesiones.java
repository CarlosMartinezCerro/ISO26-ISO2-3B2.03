package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Sesiones opacas en memoria; solo se conserva el digest del identificador de cookie. */
public final class GestorSesiones {
    public static final String COOKIE = "RDSESSION";
    public static final Duration DURACION = Duration.ofMinutes(30);
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final SecureRandom aleatorio = new SecureRandom();
    private final Clock reloj;

    public GestorSesiones() { this(Clock.systemUTC()); }

    public GestorSesiones(Clock reloj) { this.reloj = Objects.requireNonNull(reloj); }
    private record Sesion(IdentidadAutenticada identidad, Instant expira) { }
    public String crear(IdentidadAutenticada identidad) {
        byte[] bytes = new byte[32]; aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(digest(token), new Sesion(identidad, Instant.now(reloj).plus(DURACION)));
        return token;
    }
    public Optional<IdentidadAutenticada> obtener(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String key = digest(token); Sesion s = sesiones.get(key);
        if (s == null) return Optional.empty();
        if (!s.expira().isAfter(Instant.now(reloj))) { sesiones.remove(key, s); return Optional.empty(); }
        return Optional.of(s.identidad());
    }
    public void invalidar(String token) { if (token != null) sesiones.remove(digest(token)); }
    private static String digest(String s) {
        try { return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}
