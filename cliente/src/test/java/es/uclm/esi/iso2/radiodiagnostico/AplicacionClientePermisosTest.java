package es.uclm.esi.iso2.radiodiagnostico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class AplicacionClientePermisosTest {
    @Test
    void menuAsociaCdU32InformeOperativo() {
        assertEquals("GENERAR_INFORMES_OPERATIVOS",
                AplicacionCliente.permisoMenu("CdU32 · Generar informes operativos"));
    }

    @Test
    void menuAsociaCdU37GestionPacientes() {
        assertEquals("GESTIONAR_PACIENTES",
                AplicacionCliente.permisoMenu("CdU37 · Registrar admisión"));
    }

    @Test
    void menuMuestraOpcionesSoloConPermisoAsociado() {
        assertTrue(AplicacionCliente.opcionAutorizada(
                "CdU37 · Registrar admisión", Set.of("GESTIONAR_PACIENTES")));
        assertFalse(AplicacionCliente.opcionAutorizada(
                "CdU37 · Registrar admisión", Set.of("CONSULTAR_CITAS")));
        assertFalse(AplicacionCliente.opcionAutorizada(
                "Opción desconocida", Set.of("GESTIONAR_PACIENTES")));
    }
}
