package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;

/** Contrato visual de la consulta de auditoría. */
public interface VistaAuditoria {
    FiltrosAuditoriaCliente filtros(int pagina, int tamanoPagina);
    void mostrarPagina(PaginaAuditoriaCliente pagina);
    void mostrarError(String mensaje);
    void mostrarCargando(boolean cargando);
    void alPulsarConsultar(Runnable accion);
    void alPulsarAnterior(Runnable accion);
    void alPulsarSiguiente(Runnable accion);
}
