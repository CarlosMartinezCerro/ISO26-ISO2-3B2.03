package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import es.uclm.esi.iso2.radiodiagnostico.prueba.CatalogoTiposPrueba;
import java.util.Objects;

/**
 * El catálogo configurado (CdU33, D-026) visto como el {@link CatalogoTiposPrueba} del CdU13, que sustituye
 * a {@code CatalogoTiposPruebaSimulado} en {@code Servidor.main} sin cambiar el código del CdU13.
 * Un tipo desactivado no se puede pedir: para el CdU13 es como si no existiera.
 */
public class CatalogoTiposPruebaConfigurable implements CatalogoTiposPrueba {

    private final ParametrosSistema parametros;

    public CatalogoTiposPruebaConfigurable(ParametrosSistema parametros) {
        this.parametros = Objects.requireNonNull(parametros, "Los parámetros son obligatorios");
    }

    @Override
    public boolean existe(String tipoPrueba) {
        return tipoPrueba != null && parametros.tiposPrueba().stream()
                .anyMatch(tipo -> tipo.disponible() && tipo.seLlama(tipoPrueba));
    }

    @Override
    public boolean admiteSeguimiento(String tipoPrueba) {
        return tipoPrueba != null && parametros.tiposPrueba().stream()
                .anyMatch(tipo -> tipo.disponible() && tipo.admiteSeguimiento() && tipo.seLlama(tipoPrueba));
    }
}
