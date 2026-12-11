package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.util.Optional;

/** Fail-closed cuando no se ha configurado persistencia de credenciales. */
public final class CuentaRepositorioNoDisponible implements CuentaRepositorio {
    private IllegalStateException error() { return new IllegalStateException("La autenticación requiere configurar MySQL mediante MYSQL_URL."); }
    @Override public Optional<Cuenta> buscar(String identificador) { throw error(); }
    @Override public void guardarSiNoExiste(Cuenta cuenta) { throw error(); }
}
