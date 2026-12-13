package es.uclm.esi.iso2.radiodiagnostico;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
