package es.uclm.esi.iso2.radiodiagnostico.autenticacion;

import es.uclm.esi.iso2.radiodiagnostico.rol.Permiso;
import es.uclm.esi.iso2.radiodiagnostico.rol.Rol;
import java.util.Set;

/** Perfil expuesto al cliente, con permisos efectivos consultados en CdU34 en cada lectura. */
public record PerfilSesion(String identificador, String dniFuncional, Rol rol, Set<Permiso> permisos) { }
