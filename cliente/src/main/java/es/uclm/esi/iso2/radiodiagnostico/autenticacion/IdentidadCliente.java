package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

public record IdentidadCliente(String identificador, String dniFuncional, String rol,
                               java.util.Set<String> permisos) { }
