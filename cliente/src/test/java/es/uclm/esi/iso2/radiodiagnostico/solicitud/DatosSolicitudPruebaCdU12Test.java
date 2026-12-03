package es.uclm.esi.iso2.radiodiagnostico.solicitud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DatosSolicitudPruebaCdU12Test {

    @Test
    @DisplayName("DS-EU-01: conserva médico, tipo y prioridad de la solicitud")
    void conservaDatosDeSolicitudConMedico() {
        DatosSolicitudPrueba datos = new DatosSolicitudPrueba("00000001R", "TAC", "URGENTE");

        assertEquals("00000001R", datos.dniMedico());
        assertEquals("TAC", datos.tipoPrueba());
        assertEquals("URGENTE", datos.prioridad());
    }

    @Test
    @DisplayName("DS-CE-01: el constructor de compatibilidad deja el médico sin informar")
    void constructorDeCompatibilidadNoAsignaMedico() {
        DatosSolicitudPrueba datos = new DatosSolicitudPrueba("TAC", "ORDINARIO");

        assertNull(datos.dniMedico());
        assertEquals("TAC", datos.tipoPrueba());
        assertEquals("ORDINARIO", datos.prioridad());
    }
}
