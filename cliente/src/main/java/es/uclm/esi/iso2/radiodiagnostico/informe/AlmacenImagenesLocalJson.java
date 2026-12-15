package es.uclm.esi.iso2.radiodiagnostico.informe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOError;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;

/**
 * CdU40 (D-032): guarda la imagen como JSON con la misma estructura que {@link DatosImagen} (el contenido en
 * Base64), para que en el futuro pueda enviarse tal cual a {@code POST /imagenes} (CdU17). Sigue el mismo
 * esquema que el guardado local de informes del CdU39.
 */
public class AlmacenImagenesLocalJson implements AlmacenImagenesLocal {

    static final String EXTENSION = ".json";

    private final ObjectMapper json = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public Path guardar(DatosImagen datos, Path destino) {
        Objects.requireNonNull(datos, "Los datos de la imagen son obligatorios");
        if (destino == null) {
            throw new ErrorGuardadoImagenLocalException("No se ha indicado dónde guardar la imagen.", null);
        }
        Path fichero = rutaFinal(destino);
        comprobarCarpeta(fichero);
        byte[] contenido = serializar(datos, fichero);

        // Se escribe en un temporal de la misma carpeta y luego se mueve encima del destino: si algo falla,
        // el fichero anterior no queda a medias.
        Path temporal = null;
        try {
            temporal = Files.createTempFile(fichero.getParent(), ".imagen-", ".tmp");
            Files.write(temporal, contenido);
            mover(temporal, fichero);
            return fichero;
        } catch (IOException | InvalidPathException | SecurityException excepcion) {
            throw new ErrorGuardadoImagenLocalException(
                    "No se pudo guardar la imagen en " + fichero + ": " + motivo(excepcion), excepcion);
        } finally {
            borrarSinFallar(temporal);
        }
    }

    /** Ruta absoluta con la extensión {@code .json}; una carpeta o una ruta mal escrita es un error controlado. */
    static Path rutaFinal(Path destino) {
        try {
            Path absoluta = destino.toAbsolutePath().normalize();
            Path nombre = absoluta.getFileName();
            // La carpeta se comprueba con el destino elegido, antes de añadir la extensión: si no, una
            // carpeta «imagenes» acabaría en un fichero hermano «imagenes.json».
            if (nombre == null || Files.isDirectory(absoluta)) {
                throw new ErrorGuardadoImagenLocalException(
                        "No se pudo guardar la imagen en " + absoluta + ": la ruta elegida es una carpeta.", null);
            }
            if (nombre.toString().toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
                return absoluta;
            }
            return absoluta.resolveSibling(nombre + EXTENSION);
        } catch (InvalidPathException | IOError | SecurityException excepcion) {
            throw new ErrorGuardadoImagenLocalException(
                    "No se pudo guardar la imagen en " + destino + ": la ruta no es válida.", excepcion);
        }
    }

    /** El destino (ya con la extensión) no puede ser una carpeta y su carpeta tiene que existir. */
    private static void comprobarCarpeta(Path fichero) {
        if (Files.isDirectory(fichero)) {
            throw new ErrorGuardadoImagenLocalException(
                    "No se pudo guardar la imagen en " + fichero + ": la ruta elegida es una carpeta.", null);
        }
        Path carpeta = fichero.getParent();
        if (carpeta == null || !Files.isDirectory(carpeta)) {
            throw new ErrorGuardadoImagenLocalException(
                    "No se pudo guardar la imagen en " + fichero + ": la carpeta no existe.", null);
        }
    }

    private byte[] serializar(DatosImagen datos, Path fichero) {
        try {
            // UTF-8 explícito, sin depender de la codificación por defecto del sistema.
            return json.writeValueAsString(datos).getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException excepcion) {
            throw new ErrorGuardadoImagenLocalException(
                    "No se pudo guardar la imagen en " + fichero + ": los datos no se pueden convertir a JSON.",
                    excepcion);
        }
    }

    private static void mover(Path origen, Path destino) throws IOException {
        try {
            Files.move(origen, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException excepcion) {
            Files.move(origen, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static String motivo(Exception excepcion) {
        if (excepcion instanceof AccessDeniedException || excepcion instanceof SecurityException) {
            return "no hay permiso para escribir en esa ruta.";
        }
        if (excepcion instanceof InvalidPathException) {
            return "la ruta no es válida.";
        }
        if (excepcion instanceof FileSystemException sistema && sistema.getReason() != null) {
            return sistema.getReason();
        }
        String mensaje = excepcion.getMessage();
        return mensaje == null || mensaje.isBlank() ? excepcion.getClass().getSimpleName() : mensaje;
    }

    private static void borrarSinFallar(Path temporal) {
        if (temporal == null) {
            return;
        }
        try {
            Files.deleteIfExists(temporal);
        } catch (IOException | SecurityException excepcion) {
            // Si no se puede borrar el temporal, la imagen ya está guardada o el error ya se ha notificado.
        }
    }
}
