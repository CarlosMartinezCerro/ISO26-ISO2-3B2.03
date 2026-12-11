package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.security.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** PBKDF2-HMAC-SHA256 con salt aleatorio por cuenta. */
public final class HashContrasenas {
    private final int iteraciones;
    public HashContrasenas() { this(Integer.getInteger("radiodiagnostico.auth.iteraciones", 210_000)); }
    public HashContrasenas(int iteraciones) {
        if (iteraciones < 100_000) throw new IllegalArgumentException("El coste debe ser al menos 100000 iteraciones.");
        this.iteraciones = iteraciones;
    }
    public String nuevoSalt() { byte[] b = new byte[16]; new SecureRandom().nextBytes(b); return Base64.getEncoder().encodeToString(b); }
    public String calcular(char[] secreto, String salt) {
        PBEKeySpec spec = new PBEKeySpec(secreto, Base64.getDecoder().decode(salt), iteraciones, 256);
        try { return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded()); }
        catch (GeneralSecurityException e) { throw new IllegalStateException("No se pudo verificar la credencial.", e); }
        finally { spec.clearPassword(); }
    }
    public boolean verificar(char[] secreto, Cuenta cuenta) {
        if (cuenta == null) { calcular(secreto, "AAAAAAAAAAAAAAAAAAAAAA=="); return false; }
        return MessageDigest.isEqual(calcular(secreto, cuenta.sal()).getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                cuenta.hashContrasena().getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }
}
