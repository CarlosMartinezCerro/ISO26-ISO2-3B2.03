package es.uclm.esi.iso2.radiodiagnostico.controlador;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenInformesLocal;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorGuardadoLocalException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGuardarInformeLocal;

/**
 * CdU39 (D-0XX): guarda en un fichero local un informe que no se puede enviar al servidor.
 * Los campos obligatorios son los del CdU16 (SU-5).
 */
public class ControladorGuardarInformeLocalImpl implements ControladorGuardarInformeLocal {

    static final String PREFIJO_NOMBRE = "informe-local-";
    static final String MENSAJE_FALTAN = "Faltan campos obligatorios: ";
    static final String MENSAJE_FECHA = "La fecha no tiene un formato válido (dd/mm/aaaa).";
    static final String MENSAJE_GUARDADO = "Informe guardado en ";
    static final String MENSAJE_ERROR = "No se pudo guardar el informe.";
    static final String MENSAJE_RUTA = "No se pudo guardar el informe: la ruta elegida no es válida.";

    private final VistaGuardarInformeLocal vista;
    private final AlmacenInformesLocal almacen;

    public ControladorGuardarInformeLocalImpl(VistaGuardarInformeLocal vista, AlmacenInformesLocal almacen) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.almacen = Objects.requireNonNull(almacen, "El almacén es obligatorio");
    }

    @Override
    public void guardarInforme() {
        DatosCreacionInforme datos = normalizar(vista.obtenerDatos());

        // A2: hay texto en la fecha pero no se ha podido interpretar.
        String textoFecha = vista.obtenerTextoFecha();
        if (datos.fecha() == null && textoFecha != null && !textoFecha.isBlank()) {
            vista.mostrarError(MENSAJE_FECHA);
            return;
        }
        // A1: faltan campos obligatorios; no se abre el diálogo.
        List<String> faltan = camposQueFaltan(datos);
        if (!faltan.isEmpty()) {
            vista.mostrarError(MENSAJE_FALTAN + String.join(", ", faltan) + ".");
            return;
        }
        // A3: el médico cancela; no se escribe nada y no hay mensaje (SU-7).
        Path destino;
        try {
            destino = vista.elegirDestino(nombreSugerido(datos));
        } catch (InvalidPathException excepcion) {
            // PX-6: la ruta devuelta por el diálogo no se puede representar.
            vista.mostrarError(MENSAJE_RUTA);
            return;
        }
        if (destino == null) {
            return;
        }
        try {
            Path guardado = almacen.guardar(datos, destino);
            vista.mostrarExito(MENSAJE_GUARDADO + guardado);
            vista.limpiar();
        } catch (ErrorGuardadoLocalException excepcion) {
            // A5: se conserva el formulario (SU-8).
            String mensaje = excepcion.getMessage();
            vista.mostrarError(mensaje == null || mensaje.isBlank() ? MENSAJE_ERROR : mensaje);
        }
    }

    /** SU-9: sin datos personales en el nombre. */
    static String nombreSugerido(DatosCreacionInforme datos) {
        return PREFIJO_NOMBRE + datos.fecha() + ".json";
    }

    /** PX-5: textos recortados y nunca null; alta siempre false (SU-5). */
    static DatosCreacionInforme normalizar(DatosCreacionInforme datos) {
        if (datos == null) {
            return new DatosCreacionInforme("", "", "", "", "", "", "", "", false, null, "", "", "");
        }
        return new DatosCreacionInforme(
                recortar(datos.dniMedico()),
                recortar(datos.dniPaciente()),
                recortar(datos.especialidad()),
                recortar(datos.motivoConsulta()),
                recortar(datos.consultaActual()),
                recortar(datos.diagnostico()),
                recortar(datos.pruebas()),
                recortar(datos.tratamiento()),
                false,
                datos.fecha(),
                recortar(datos.anamnesis()),
                recortar(datos.antecedentes()),
                recortar(datos.historialEspecialidad()));
    }

    static List<String> camposQueFaltan(DatosCreacionInforme datos) {
        List<String> faltan = new ArrayList<>();
        anadirSiVacio(faltan, datos.dniMedico(), "DNI del médico");
        anadirSiVacio(faltan, datos.dniPaciente(), "DNI del paciente");
        anadirSiVacio(faltan, datos.especialidad(), "especialidad");
        anadirSiVacio(faltan, datos.consultaActual(), "consulta actual");
        anadirSiVacio(faltan, datos.diagnostico(), "diagnóstico");
        if (datos.fecha() == null) {
            faltan.add("fecha");
        }
        return faltan;
    }

    private static void anadirSiVacio(List<String> faltan, String valor, String campo) {
        if (valor.isEmpty()) {
            faltan.add(campo);
        }
    }

    private static String recortar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
