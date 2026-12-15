package es.uclm.esi.iso2.radiodiagnostico.paciente;

/** Respuesta del servidor tras intentar dar de baja a un paciente. */
public record ResultadoBaja(boolean correcto, String mensaje) {

    public static ResultadoBaja error(String mensaje) {
        return new ResultadoBaja(false, mensaje);
    }
}
