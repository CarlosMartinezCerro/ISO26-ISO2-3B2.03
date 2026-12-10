package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.util.Objects;
import java.util.Optional;

public final class ServicioAutenticacionImpl implements ServicioAutenticacion {
    private final CuentaRepositorio repositorio;
    private final HashContrasenas hashes;
    public ServicioAutenticacionImpl(CuentaRepositorio repositorio, HashContrasenas hashes) {
        this.repositorio = Objects.requireNonNull(repositorio); this.hashes = Objects.requireNonNull(hashes);
    }
    @Override public Optional<IdentidadAutenticada> autenticar(String id, char[] clave) {
        if (id == null || clave == null || id.isBlank() || id.length() > 100 || clave.length == 0 || clave.length > 1024) return Optional.empty();
        Cuenta cuenta = repositorio.buscar(id.trim()).orElse(null);
        boolean valida = hashes.verificar(clave, cuenta);
        if (!valida || !cuenta.habilitada()) return Optional.empty();
        return Optional.of(new IdentidadAutenticada(cuenta.identificador(), cuenta.dniFuncional(), cuenta.rol()));
    }
}
