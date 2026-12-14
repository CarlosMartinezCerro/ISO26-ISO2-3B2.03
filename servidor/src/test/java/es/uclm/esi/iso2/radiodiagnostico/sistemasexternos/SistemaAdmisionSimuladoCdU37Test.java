package es.uclm.esi.iso2.radiodiagnostico.sistemasexternos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/** Pruebas del sistema de admisión simulado del CdU37 (unidad SS del diseño de pruebas). */
@DisplayName("CdU37 · Sistema de admisión simulado")
class SistemaAdmisionSimuladoCdU37Test {

    @ParameterizedTest(name = "{0} · cita {1} el {2} → {3}")
    @CsvSource({
            "SS-EU-01, CITA-1,  2027-03-15T10:00, EP-20270315-CITA-1",
            "SS-VL-01, CITA-25, 2027-01-01T00:00, EP-20270101-CITA-25",
            "SS-VL-02, C,       2027-12-31T23:59, EP-20271231-C",
    })
    @DisplayName("SS · el número de episodio lleva el día de la cita y su código")
    void episodio(String id, String cita, String cuando, String esperado) {
        Admision admision = new Admision(cita, "12345678Z", "Radiografía", "SALA-1", LocalDateTime.parse(cuando),
                LocalDateTime.parse(cuando), null);
        assertEquals(esperado, new SistemaAdmisionSimulado().registrar(admision), id);
    }

    @Test
    @DisplayName("SS-CE-01 · sin admisión → NullPointerException")
    void sinAdmision() {
        assertThrows(NullPointerException.class, () -> new SistemaAdmisionSimulado().registrar(null));
    }
}
