package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ClienteInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.FormatoInformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ResultadoInformeOperativo;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaInformesOperativos;
import java.time.LocalDate;
import java.util.Objects;

/**
 * CdU32 · Generar informes operativos (MVC, D-007). Solo comprueba que hay dos fechas; el resto de reglas
 * (orden de las fechas, periodo máximo) las comprueba el servidor (D-029).
 */
public class ControladorGenerarInformeImpl implements ControladorGenerarInforme {

    static final String MENSAJE_SIN_CONEXION =
            "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
    static final String MENSAJE_SIN_FECHAS = "Indique las fechas desde y hasta (dd/mm/aaaa).";

    private final VistaInformesOperativos vista;
    private final ClienteInformesOperativos cliente;

    public ControladorGenerarInformeImpl(VistaInformesOperativos vista, ClienteInformesOperativos cliente) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.cliente = Objects.requireNonNull(cliente, "El cliente es obligatorio");
    }

    @Override
    public void generar() {
        LocalDate desde = vista.obtenerDesde();
        LocalDate hasta = vista.obtenerHasta();
        if (desde == null || hasta == null) {
            vista.limpiar();
            vista.mostrarError(MENSAJE_SIN_FECHAS);
            return;
        }
        ResultadoInformeOperativo resultado;
        try {
            resultado = cliente.generar(desde, hasta);
        } catch (ErrorComunicacionException e) {
            resultado = null;
        }
        if (resultado == null) {
            vista.limpiar();
            vista.mostrarError(MENSAJE_SIN_CONEXION);
        } else if (!resultado.correcto() || resultado.informe() == null) {
            vista.limpiar();
            vista.mostrarError(resultado.mensaje());
        } else {
            vista.mostrarInforme(FormatoInformeOperativo.texto(resultado.informe()), resultado.mensaje());
        }
    }
}
