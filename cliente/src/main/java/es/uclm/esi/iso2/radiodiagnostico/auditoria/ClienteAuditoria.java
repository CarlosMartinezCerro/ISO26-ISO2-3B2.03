package es.uclm.esi.iso2.radiodiagnostico.auditoria;

import java.util.concurrent.CompletableFuture;

/** Asynchronous client for audit event queries. */
public interface ClienteAuditoria {
    CompletableFuture<ResultadoConsultaAuditoriaCliente> consultar(FiltrosAuditoriaCliente filtros);
}