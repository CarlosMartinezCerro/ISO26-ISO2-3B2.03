package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.util.Optional;

public interface CuentaRepositorio extends AutoCloseable {
    Optional<Cuenta> buscar(String identificador);
    void guardarSiNoExiste(Cuenta cuenta);

    @Override
    default void close() {
    }
}
