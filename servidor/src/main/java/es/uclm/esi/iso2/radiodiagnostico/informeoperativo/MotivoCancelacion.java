package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** Un motivo de cancelación (CdU27, CdU4) y cuántas citas del periodo se cancelaron por él (CdU32). */
public record MotivoCancelacion(String motivo, int veces) {
}
