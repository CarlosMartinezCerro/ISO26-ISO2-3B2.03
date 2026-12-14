package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import io.javalin.http.Context;
import java.util.Optional;

/** Adaptador al contexto de identidad de servidor proporcionada por CdU38. */
@FunctionalInterface
public interface ProveedorIdentidadAuditoria {
    Optional<ActorAuditoria> obtener(Context contexto);
}
