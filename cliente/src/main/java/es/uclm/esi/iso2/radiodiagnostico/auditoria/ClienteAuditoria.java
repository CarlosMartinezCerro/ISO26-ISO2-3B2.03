package es.uclm.esi.iso2.radiodiagnostico.auditoria;

/** Cliente para consultar eventos de auditoría. */
public interface ClienteAuditoria {
    ResultadoConsultaAuditoriaCliente consultar(FiltrosAuditoriaCliente filtros);
}
