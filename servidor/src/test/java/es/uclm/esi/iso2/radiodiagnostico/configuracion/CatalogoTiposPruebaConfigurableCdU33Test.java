package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU33, unidad AT. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.4, 6.4, 8 y 9.6).
 * Catálogo por defecto con TAC desactivado, salvo en AT-EU-03 (TAC disponible).
 */
@DisplayName("CdU33 · CatalogoTiposPruebaConfigurable")
class CatalogoTiposPruebaConfigurableCdU33Test {

    private static ParametrosSistema parametros(boolean tacDisponible) {
        List<TipoPrueba> tipos = TipoPrueba.POR_DEFECTO.stream()
                .map(tipo -> tipo.nombre().equals("TAC") ? new TipoPrueba("TAC", true, tacDisponible) : tipo)
                .toList();
        return new ParametrosSistema() {
            @Override
            public HorarioCitacion horario() {
                return HorarioCitacion.POR_DEFECTO;
            }

            @Override
            public List<TipoPrueba> tiposPrueba() {
                return tipos;
            }
        };
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("AT-EU-01 a AT-EU-06")
    @CsvSource(delimiter = '|', nullValues = "null", value = {
            "AT-EU-01 = AT-DC-01 (true) = AT-DC-02 (true) = AT-MC-03 | Ecografía | false | true | true",
            "AT-EU-02 = AT-DC-02 (false) | radiografía | false | true | false",
            "AT-EU-03 | ' TAC ' | true | true | true",
            "AT-EU-04 = AT-MC-02 | TAC | false | false | false",
            "AT-EU-05 | Densitometría | false | false | false",
            "AT-EU-06 = AT-DC-01 (false) = AT-MC-01 | null | false | false | false"})
    void existeYAdmiteSeguimiento(String id, String nombre, boolean tacDisponible, boolean existe, boolean admite) {
        CatalogoTiposPruebaConfigurable catalogo = new CatalogoTiposPruebaConfigurable(parametros(tacDisponible));

        assertEquals(existe, catalogo.existe(nombre), id + ": existe");
        assertEquals(admite, catalogo.admiteSeguimiento(nombre), id + ": admiteSeguimiento");
    }

    @Test
    @DisplayName("AT-EU-07 · Posible fallo PX-1: «Ecografia» es el tipo «Ecografía»")
    void posibleFalloPx1() {
        CatalogoTiposPruebaConfigurable catalogo = new CatalogoTiposPruebaConfigurable(parametros(false));

        assertEquals(true, catalogo.existe("Ecografia"), "AT-EU-07: existe");
        assertEquals(true, catalogo.admiteSeguimiento("Ecografia"), "AT-EU-07: admiteSeguimiento");
    }

    @Test
    @DisplayName("AT-EU-08: los parámetros son obligatorios")
    void parametrosObligatorios() {
        assertThrows(NullPointerException.class, () -> new CatalogoTiposPruebaConfigurable(null));
    }
}
