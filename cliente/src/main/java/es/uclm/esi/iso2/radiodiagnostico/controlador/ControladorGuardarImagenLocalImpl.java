package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenImagenesLocal;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorGuardadoImagenLocalException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGuardarImagenLocal;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * CdU40 (D-032): guarda en un fichero local una imagen que no se puede enviar al servidor (CdU17 sin conexión).
 * Comprueba las mismas reglas que el servidor en el CdU17, para que el fichero se pueda enviar más adelante.
 */
public class ControladorGuardarImagenLocalImpl implements ControladorGuardarImagenLocal {

    static final String PREFIJO_NOMBRE = "imagen-local-";
    static final List<String> FORMATOS_PERMITIDOS = List.of(".dcm", ".png", ".jpg", ".jpeg");
    static final String MENSAJE_FALTAN = "Faltan campos obligatorios: ";
    static final String MENSAJE_DNI = "El DNI del paciente no es válido.";
    static final String MENSAJE_ILEGIBLE = "No se pudo leer el fichero de la imagen.";
    static final String MENSAJE_VACIO = "El fichero de la imagen está vacío.";
    static final String MENSAJE_FORMATO = "Formato no permitido. Use uno de estos: .dcm, .png, .jpg, .jpeg.";
    static final String MENSAJE_GUARDADO = "Imagen guardada en ";
    static final String MENSAJE_ERROR = "No se pudo guardar la imagen.";
    static final String MENSAJE_RUTA = "No se pudo guardar la imagen: la ruta elegida no es válida.";

    private static final String LETRAS_DNI = "TRWAGMYFPDXBNJZSQVHLCKE";

    private final VistaGuardarImagenLocal vista;
    private final AlmacenImagenesLocal almacen;
    private final Clock reloj;

    public ControladorGuardarImagenLocalImpl(VistaGuardarImagenLocal vista, AlmacenImagenesLocal almacen) {
        this(vista, almacen, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar el nombre propuesto. */
    public ControladorGuardarImagenLocalImpl(VistaGuardarImagenLocal vista, AlmacenImagenesLocal almacen,
            Clock reloj) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.almacen = Objects.requireNonNull(almacen, "El almacén es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public void guardarImagen() {
        DatosImagen datos = normalizar(vista.obtenerDatos());

        String error = validar(datos);
        if (error != null) {
            vista.mostrarError(error);
            return;
        }
        Path destino;
        try {
            destino = vista.elegirDestino(nombreSugerido());
        } catch (InvalidPathException excepcion) {
            vista.mostrarError(MENSAJE_RUTA);
            return;
        }
        // El médico cancela el diálogo: no se escribe nada y no hay mensaje.
        if (destino == null) {
            return;
        }
        try {
            Path guardado = almacen.guardar(datos, destino);
            vista.mostrarExito(MENSAJE_GUARDADO + guardado + ".");
            vista.limpiar();
        } catch (ErrorGuardadoImagenLocalException excepcion) {
            // Se conserva el formulario para poder intentarlo en otra ruta.
            String mensaje = excepcion.getMessage();
            vista.mostrarError(mensaje == null || mensaje.isBlank() ? MENSAJE_ERROR : mensaje);
        }
    }

    /** Sin datos personales en el nombre (RGPD), como en el CdU39. */
    String nombreSugerido() {
        return PREFIJO_NOMBRE + LocalDate.now(reloj) + ".json";
    }

    /** @return el primer error, o null si la imagen se puede guardar */
    static String validar(DatosImagen datos) {
        List<String> faltan = new ArrayList<>();
        anadirSiVacio(faltan, datos.idInforme(), "informe");
        anadirSiVacio(faltan, datos.dniPaciente(), "DNI del paciente");
        anadirSiVacio(faltan, datos.idMedico(), "médico");
        anadirSiVacio(faltan, datos.tipoPrueba(), "tipo de prueba");
        anadirSiVacio(faltan, datos.nombreFichero(), "fichero");
        if (!faltan.isEmpty()) {
            return MENSAJE_FALTAN + String.join(", ", faltan) + ".";
        }
        if (!dniValido(datos.dniPaciente())) {
            return MENSAJE_DNI;
        }
        if (datos.contenido() == null) {
            return MENSAJE_ILEGIBLE;
        }
        if (datos.contenido().length == 0) {
            return MENSAJE_VACIO;
        }
        String nombre = datos.nombreFichero().toLowerCase(Locale.ROOT);
        if (FORMATOS_PERMITIDOS.stream().noneMatch(formato -> nombre.endsWith(formato)
                && !nombre.substring(0, nombre.length() - formato.length()).isBlank())) {
            return MENSAJE_FORMATO;
        }
        return null;
    }

    /** Textos recortados y nunca null; el nombre del fichero y su contenido se dejan como vienen. */
    static DatosImagen normalizar(DatosImagen datos) {
        if (datos == null) {
            return new DatosImagen("", "", "", "", "", null);
        }
        return new DatosImagen(recortar(datos.idInforme()), recortar(datos.dniPaciente()),
                recortar(datos.idMedico()), recortar(datos.tipoPrueba()), recortar(datos.nombreFichero()),
                datos.contenido());
    }

    /** 8 dígitos y la letra de control correcta, como en el CdU17 y el CdU22. */
    static boolean dniValido(String dni) {
        if (!dni.matches("\\d{8}[A-Za-z]")) {
            return false;
        }
        int numero = Integer.parseInt(dni.substring(0, 8));
        return Character.toUpperCase(dni.charAt(8)) == LETRAS_DNI.charAt(numero % 23);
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
