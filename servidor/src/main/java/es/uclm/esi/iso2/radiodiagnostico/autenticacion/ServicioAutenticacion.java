package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import java.util.Optional;

public interface ServicioAutenticacion {
    Optional<IdentidadAutenticada> autenticar(String identificador, char[] contrasena);
}
