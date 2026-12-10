package es.uclm.esi.iso2.radiodiagnostico.informe;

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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * CdU39 (D-028): guarda el informe como JSON con la misma estructura que
 * {@link DatosCreacionInforme}, para que en el futuro pueda enviarse tal cual a
 * {@code POST /informes}.
 */
public class AlmacenInformesLocalJson implements AlmacenInformesLocal {

    static final String EXTENSION = ".json";

    // PX-1: fechas como "aaaa-mm-dd" y no como [aaaa,mm,dd].
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public Path guardar(DatosCreacionInforme datos, Path destino) {
        Objects.requireNonNull(datos, "Los datos del informe son obligatorios");
        if (destino == null) {
            throw new ErrorGuardadoLocalException("No se ha indicado dónde guardar el informe.", null);
        }
        Path fichero = rutaFinal(destino);
        comprobarDestino(fichero);
        byte[] contenido = serializar(datos, fichero);

        // PX-3: se escribe en un temporal de la misma carpeta y luego se mueve encima del
        // destino; si algo falla, el fichero anterior no queda a medias.
        Path temporal = null;
        try {
            temporal = Files.createTempFile(fichero.getParent(), ".informe-", ".tmp");
            Files.write(temporal, contenido);
            mover(temporal, fichero);
            return fichero;
        } catch (IOException | InvalidPathException | SecurityException excepcion) {
            throw new ErrorGuardadoLocalException(
                    "No se pudo guardar el informe en " + fichero + ": " + motivo(excepcion), excepcion);
        } finally {
            borrarSinFallar(temporal);
        }
    }

    /** PX-4 y PX-6: ruta absoluta con la extensión {@code .json}; una ruta mal escrita es un error controlado. */
    static Path rutaFinal(Path destino) {
        try {
            Path absoluta = destino.toAbsolutePath().normalize();
            Path nombre = absoluta.getFileName();
            // PX-11: la carpeta se comprueba con el destino elegido, antes de añadir la extensión; si no,
            // una carpeta «informes» acabaría en un fichero hermano «informes.json».
            if (nombre == null || Files.isDirectory(absoluta)) {
                throw new ErrorGuardadoLocalException(
                        "No se pudo guardar el informe en " + absoluta + ": la ruta elegida es una carpeta.", null);
            }
            return conExtension(absoluta, nombre.toString());
        } catch (InvalidPathException | IOError | SecurityException excepcion) {
            throw new ErrorGuardadoLocalException(
                    "No se pudo guardar el informe en " + destino + ": la ruta no es válida.", excepcion);
        }
    }

    private static Path conExtension(Path ruta, String nombre) {
        if (nombre.toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
            return ruta;
        }
        return ruta.resolveSibling(nombre + EXTENSION);
    }

    /** PX-7: el destino no puede ser una carpeta y su carpeta tiene que existir. */
    private static void comprobarDestino(Path fichero) {
        if (Files.isDirectory(fichero)) {
            throw new ErrorGuardadoLocalException(
                    "No se pudo guardar el informe en " + fichero + ": la ruta elegida es una carpeta.", null);
        }
        Path carpeta = fichero.getParent();
        if (carpeta == null || !Files.isDirectory(carpeta)) {
            throw new ErrorGuardadoLocalException(
                    "No se pudo guardar el informe en " + fichero + ": la carpeta no existe.", null);
        }
    }

    private byte[] serializar(DatosCreacionInforme datos, Path fichero) {
        try {
            // PX-2: UTF-8 explícito, sin depender de la codificación por defecto del sistema.
            return json.writeValueAsString(datos).getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException excepcion) {
            throw new ErrorGuardadoLocalException(
                    "No se pudo guardar el informe en " + fichero + ": los datos no se pueden convertir a JSON.",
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

    private static String motivo(Exception excepcion) {
        if (excepcion instanceof AccessDeniedException) {
            return "no hay permiso para escribir en esa ruta.";
        }
        if (excepcion instanceof FileSystemException sistema && sistema.getReason() != null) {
            return sistema.getReason();
        }
        if (excepcion instanceof InvalidPathException) {
            return "la ruta no es válida.";
        }
        if (excepcion instanceof SecurityException) {
            return "no hay permiso para escribir en esa ruta.";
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
            // Si no se puede borrar el temporal, el informe ya está guardado o el error ya se ha notificado.
        }
    }
}
