package es.uclm.esi.iso2.radiodiagnostico.auditoria;

public record ResultadoConsultaAuditoriaCliente(boolean correcto, String mensaje,
                                                PaginaAuditoriaCliente pagina) { }
