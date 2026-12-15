package es.uclm.esi.iso2.radiodiagnostico.rol;

import java.util.List;

/** Cuerpo del {@code PUT /roles/{rol}/permisos} del CdU34: los códigos de los permisos que tendrá el rol. */
public record DatosPermisosRol(List<String> permisos) {
}
