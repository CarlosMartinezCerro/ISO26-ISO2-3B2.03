package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import io.javalin.http.Context;
import java.util.Optional;

/** Adaptador al contexto de identidad de servidor; CdU38 deberá proporcionar su implementación. */
@FunctionalInterface
public interface ProveedorIdentidadAuditoria {
    Optional<ActorAuditoria> obtener(Context contexto);
}
