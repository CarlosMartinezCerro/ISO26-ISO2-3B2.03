package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CdU19, unidad RD: {@link RespuestaListadoImagenes#de} y {@link ResumenImagen#de}, lo que viaja en el
 * listado. Diseño: docs/testing/CdU19-diseno-pruebas.md.
 */
@DisplayName("CdU19 · RespuestaListadoImagenes")
class RespuestaListadoImagenesCdU19Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 2, 9, 0);

    @Test
    @DisplayName("RD-EU-01: el listado copia los datos de cada imagen sin el contenido ni el médico")
    void conImagenes() {
        Imagen imagen = new Imagen("IMG-002", "INF-002", "12345678Z", "MED-001", "TAC", "craneo.dcm",
                new byte[] {9, 9}, FECHA, "pacs://x");

        RespuestaListadoImagenes respuesta = RespuestaListadoImagenes.de(
                new ResultadoListadoImagenes(true, "1 imagen(es) encontradas.", List.of(imagen)));

        assertEquals(new RespuestaListadoImagenes(true, "1 imagen(es) encontradas.",
                List.of(new ResumenImagen("IMG-002", "INF-002", "TAC", FECHA, "craneo.dcm"))), respuesta);
    }

    @Test
    @DisplayName("RD-EU-02: un rechazo se copia con la lista vacía")
    void rechazo() {
        RespuestaListadoImagenes respuesta = RespuestaListadoImagenes.de(
                new ResultadoListadoImagenes(false, "El campo médico es obligatorio.", List.of()));

        assertEquals(new RespuestaListadoImagenes(false, "El campo médico es obligatorio.", List.of()), respuesta);
    }
}
