package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.time.Instant;

/** Proyección segura del evento para la tabla de consulta. */
public record EventoAuditoriaCliente(String id, String idOperacion, Instant instante, String actor,
                                     String rolActor, String accion, String recurso, String idRecurso,
                                     String resultado, String detalle) { }
