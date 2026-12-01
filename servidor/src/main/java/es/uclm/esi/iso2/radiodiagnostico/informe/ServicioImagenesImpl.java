package es.uclm.esi.iso2.radiodiagnostico.informe;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ServicioImagenesImpl implements ServicioImagenes {

    private static final String LETRAS_DNI = "TRWAGMYFPDXBNJZSQVHLCKE";
    static final List<String> FORMATOS_PERMITIDOS = List.of(".dcm", ".png", ".jpg", ".jpeg");

    private final ImagenRepositorio imagenes;
    private final SistemaPacs pacs;
    private final Clock reloj;

    public ServicioImagenesImpl(ImagenRepositorio imagenes, SistemaPacs pacs) {
        this(imagenes, pacs, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder probar la fecha de creación. */
    public ServicioImagenesImpl(ImagenRepositorio imagenes, SistemaPacs pacs, Clock reloj) {
        this.imagenes = Objects.requireNonNull(imagenes, "El repositorio de imágenes es obligatorio");
        this.pacs = Objects.requireNonNull(pacs, "El sistema PACS es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Imagen crearImagen(DatosImagen datos) {
        validar(datos);

        String id = String.format("IMG-%03d", imagenes.contar() + 1);
        Imagen sinArchivar = new Imagen(id, datos.idInforme(), datos.dniPaciente(), datos.idMedico(),
                datos.tipoPrueba(), datos.nombreFichero(), datos.contenido(),
                LocalDateTime.now(reloj), null);

        String referencia = pacs.archivar(sinArchivar);
        if (referencia == null || referencia.isBlank()) {
            throw new PacsNoDisponibleException("El PACS no ha devuelto la referencia de la imagen.");
        }
        Imagen imagen = new Imagen(id, datos.idInforme(), datos.dniPaciente(), datos.idMedico(),
                datos.tipoPrueba(), datos.nombreFichero(), datos.contenido(),
                sinArchivar.fechaCreacion(), referencia);
        imagenes.guardar(imagen);
        return imagen;
    }

    @Override
    public List<Imagen> listarImagenesDeInforme(String idInforme) {
        return imagenes.buscarPorInforme(idInforme);
    }

    @Override
    public List<Imagen> listarImagenesPaciente(String idMedico, String dniPaciente) {
        obligatorio(idMedico, "médico");
        obligatorio(dniPaciente, "paciente");
        // PF-1: se recortan los espacios, igual que en el resto de casos de uso.
        String medico = idMedico.trim();
        String dni = dniPaciente.trim();
        return imagenes.buscarPorPaciente(dni).stream()
                .filter(imagen -> medico.equals(imagen.idMedico()))
                .sorted(Comparator.comparing(Imagen::fechaCreacion).reversed())
                .toList();
    }

    @Override
    public Imagen consultarImagen(String idMedico, String idImagen) {
        obligatorio(idMedico, "médico");
        obligatorio(idImagen, "imagen");
        // PF-1: se recortan los espacios, igual que en el resto de casos de uso.
        String medico = idMedico.trim();
        String id = idImagen.trim();
        Imagen imagen = imagenes.buscarPorId(id)
                .orElseThrow(() -> new ImagenNoEncontradaException(
                        "No existe la imagen " + id + "."));
        if (!medico.equals(imagen.idMedico())) {
            throw new AccesoDenegadoException(
                    "La imagen " + id + " no pertenece a un paciente de este médico.");
        }
        return imagen;
    }

    private void validar(DatosImagen datos) {
        if (datos == null) {
            throw new DatosImagenInvalidosException("No se han recibido los datos de la imagen.");
        }
        obligatorio(datos.idInforme(), "informe");
        obligatorio(datos.dniPaciente(), "paciente");
        obligatorio(datos.idMedico(), "médico");
        obligatorio(datos.tipoPrueba(), "tipo de prueba");
        obligatorio(datos.nombreFichero(), "fichero");
        if (!dniValido(datos.dniPaciente())) {
            throw new DatosImagenInvalidosException("El DNI del paciente no es válido.");
        }
        if (datos.contenido() == null || datos.contenido().length == 0) {
            throw new DatosImagenInvalidosException("El fichero de la imagen está vacío.");
        }
        String nombre = datos.nombreFichero().toLowerCase(Locale.ROOT);
        if (FORMATOS_PERMITIDOS.stream().noneMatch(formato -> tieneNombreYFormato(nombre, formato))) {
            throw new DatosImagenInvalidosException(
                    "Formato no permitido. Use uno de estos: " + String.join(", ", FORMATOS_PERMITIDOS) + ".");
        }
    }

    /** El nombre acaba en el formato y tiene algo delante (PF-3: no vale solo ".png"). */
    private static boolean tieneNombreYFormato(String nombre, String formato) {
        return nombre.endsWith(formato)
                && !nombre.substring(0, nombre.length() - formato.length()).isBlank();
    }

    /** 8 dígitos y la letra de control correcta, como en el alta de paciente (CdU22). */
    private static boolean dniValido(String dni) {
        if (!dni.matches("\\d{8}[A-Za-z]")) {
            return false;
        }
        int numero = Integer.parseInt(dni.substring(0, 8));
        return Character.toUpperCase(dni.charAt(8)) == LETRAS_DNI.charAt(numero % 23);
    }

    private void obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosImagenInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }
}
