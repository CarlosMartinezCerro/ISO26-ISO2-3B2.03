package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

/** Un motivo de cancelación y cuántas citas del periodo se cancelaron por él (CdU32). */
public record MotivoCancelacion(String motivo, int veces) {
}
