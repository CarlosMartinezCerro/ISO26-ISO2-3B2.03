package es.uclm.esi.iso2.radiodiagnostico.cita;

/** Cuerpo de {@code POST /medicos/{dniMedico}/agenda/{fecha}/huecos/{hora}/bloqueo} (CdU31). */
public record DatosBloqueoHueco(String motivo) {
}
