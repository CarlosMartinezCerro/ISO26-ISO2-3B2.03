package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Registro append-only de una actividad funcional. No contiene cuerpos ni datos clínicos. */
public record EventoAuditoria(
        String id,
        String idOperacion,
        Instant instante,
        String actor,
        String rolActor,
        String accion,
        String recurso,
        String idRecurso,
        ResultadoAuditoria resultado,
        String detalle) {

    public EventoAuditoria {
        obligatorio(id, "El id del evento es obligatorio", 36);
        obligatorio(idOperacion, "El id de operación es obligatorio", 36);
        Objects.requireNonNull(instante, "El instante es obligatorio");
        obligatorio(accion, "La acción es obligatoria", 100);
        obligatorio(recurso, "El recurso es obligatorio", 100);
        Objects.requireNonNull(resultado, "El resultado es obligatorio");
        opcional(actor, "El actor", 255);
        opcional(rolActor, "El rol del actor", 80);
        opcional(idRecurso, "El id del recurso", 255);
        opcional(detalle, "El detalle", 500);
    }

    public static EventoAuditoria crear(String idOperacion, Instant instante, ActorAuditoria actor,
                                        String accion, String recurso, String idRecurso,
                                        ResultadoAuditoria resultado, String detalle) {
        return new EventoAuditoria(UUID.randomUUID().toString(), idOperacion, instante,
                actor == null ? null : actor.identificador(), actor == null ? null : actor.rol(),
                accion, recurso, idRecurso, resultado, detalle);
    }

    private static void obligatorio(String valor, String mensaje, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        if (valor.length() > maximo) {
            throw new IllegalArgumentException("El campo supera " + maximo + " caracteres.");
        }
    }

    private static void opcional(String valor, String campo, int maximo) {
        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " supera " + maximo + " caracteres.");
        }
    }
}
