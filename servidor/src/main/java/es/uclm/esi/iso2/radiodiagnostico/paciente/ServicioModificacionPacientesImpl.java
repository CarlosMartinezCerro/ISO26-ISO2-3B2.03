package es.uclm.esi.iso2.radiodiagnostico.paciente;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * CdU23 · Modificar paciente. Los mensajes y reglas de validación son los mismos que en
 * {@link ServicioPacientesImpl} (CdU22), para que el alta y la modificación se comporten igual.
 */
public class ServicioModificacionPacientesImpl implements ServicioModificacionPacientes {

    private static final Pattern FORMATO_TELEFONO = Pattern.compile("\\d{9}");

    private final PacienteRepositorio repositorio;
    private final Clock reloj;

    public ServicioModificacionPacientesImpl(PacienteRepositorio repositorio) {
        this(repositorio, Clock.systemDefaultZone());
    }

    public ServicioModificacionPacientesImpl(PacienteRepositorio repositorio, Clock reloj) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Paciente consultar(String dni) {
        return buscar(normalizarDni(dni));
    }

    @Override
    public Paciente modificar(String dni, DatosModificacionPaciente datos) {
        String dniNormalizado = normalizarDni(dni);
        if (datos == null) {
            throw new DatosInvalidosException("Los datos del paciente son obligatorios.");
        }
        validarTexto(datos.nombre(), "nombre");
        validarTexto(datos.apellidos(), "apellidos");
        if (datos.fechaNacimiento() == null) {
            throw new DatosInvalidosException("El campo fechaNacimiento es obligatorio.");
        }
        validarFechaNacimiento(datos.fechaNacimiento());
        String telefono = normalizarTelefono(datos.telefono());

        // Se comprueban los datos antes que la existencia, igual que en el alta.
        buscar(dniNormalizado);

        Paciente modificado = new Paciente(dniNormalizado, datos.nombre().trim(),
                datos.apellidos().trim(), datos.fechaNacimiento(), telefono);
        repositorio.actualizar(modificado);
        return modificado;
    }

    private Paciente buscar(String dni) {
        return repositorio.buscarPorDni(dni).orElseThrow(() ->
                new PacienteNoEncontradoException("No existe ningún paciente con el DNI " + dni + "."));
    }

    private static String normalizarDni(String dni) {
        validarTexto(dni, "dni");
        return dni.trim().toUpperCase(Locale.ROOT);
    }

    private static void validarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosInvalidosException("El campo " + campo + " es obligatorio.");
        }
    }

    private void validarFechaNacimiento(LocalDate fechaNacimiento) {
        if (fechaNacimiento.isAfter(LocalDate.now(reloj))) {
            throw new DatosInvalidosException("El campo fechaNacimiento no puede ser posterior a hoy.");
        }
    }

    private static String normalizarTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) {
            return null;
        }
        String limpio = telefono.trim();
        if (!FORMATO_TELEFONO.matcher(limpio).matches()) {
            throw new DatosInvalidosException("El campo telefono debe tener 9 dígitos.");
        }
        return limpio;
    }
}
