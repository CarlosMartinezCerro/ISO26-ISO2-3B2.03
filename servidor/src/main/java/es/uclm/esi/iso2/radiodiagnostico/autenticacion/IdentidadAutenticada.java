package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;

/** Identidad confiable derivada exclusivamente de la sesión del servidor. */
public record IdentidadAutenticada(String identificador, String dniFuncional, Rol rol) { }
