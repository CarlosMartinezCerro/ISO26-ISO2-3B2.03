package es.uclm.esi.iso2.radiodiagnostico.incidencia;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorio;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Implementación del CdU8 (D-023). */
public class ServicioIncidenciasImpl implements ServicioIncidencias {

    private final IncidenciaRepositorio incidencias;
    private final PacienteRepositorio pacientes;
    private final CitaRepositorio citas;
    private final Clock reloj;

    public ServicioIncidenciasImpl(IncidenciaRepositorio incidencias, PacienteRepositorio pacientes,
                                   CitaRepositorio citas) {
        this(incidencias, pacientes, citas, Clock.systemDefaultZone());
    }

    /** El reloj se inyecta para poder comprobar la fecha de la incidencia en las pruebas. */
    public ServicioIncidenciasImpl(IncidenciaRepositorio incidencias, PacienteRepositorio pacientes,
                                   CitaRepositorio citas, Clock reloj) {
        this.incidencias = Objects.requireNonNull(incidencias, "El repositorio de incidencias es obligatorio");
        this.pacientes = Objects.requireNonNull(pacientes, "El repositorio de pacientes es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Incidencia comunicarIncidencia(String dniPaciente, String tipo, String descripcion, String idCita) {
        // Primero todos los datos y después el paciente y la cita, como en el CdU4: así no se revela
        // si un DNI o una cita existen a quien manda datos incompletos.
        String dni = dni(dniPaciente);
        TipoIncidencia tipoIncidencia = tipo(tipo);
        String texto = descripcion(descripcion);
        String cita = idCita == null || idCita.isBlank() ? null : idCita.trim();
        if (tipoIncidencia == TipoIncidencia.CITA && cita == null) {
            throw new DatosIncidenciaInvalidosException(
                    "Para una incidencia de tipo CITA hay que indicar el código de la cita.");
        }

        comprobarPaciente(dni);
        if (cita != null) {
            // Una cita de otro paciente se trata igual que una que no existe (CdU2, CdU4).
            citas.buscarPorId(cita)
                    .filter(c -> dni.equalsIgnoreCase(c.dniPaciente()))
                    .orElseThrow(() -> new CitaNoEncontradaException(
                            "No existe la cita " + cita + " para este paciente."));
        }

        Incidencia incidencia = new Incidencia(incidencias.nuevoId(), dni, tipoIncidencia, texto, cita,
                LocalDateTime.now(reloj), EstadoIncidencia.ABIERTA);
        incidencias.guardar(incidencia);
        return incidencia;
    }

    @Override
    public List<Incidencia> consultarIncidencias(String dniPaciente) {
        String dni = dni(dniPaciente);
        comprobarPaciente(dni);
        return incidencias.buscarPorPaciente(dni).stream()
                .sorted(Comparator.comparing(Incidencia::fechaHora).reversed())
                .toList();
    }

    /** El DNI se guarda como en el CdU22: sin espacios y en mayúsculas. */
    private static String dni(String dniPaciente) {
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new DatosIncidenciaInvalidosException("El campo dniPaciente es obligatorio.");
        }
        return dniPaciente.trim().toUpperCase(Locale.ROOT);
    }

    private static TipoIncidencia tipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            throw new DatosIncidenciaInvalidosException("El campo tipo es obligatorio.");
        }
        try {
            return TipoIncidencia.valueOf(tipo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DatosIncidenciaInvalidosException("El tipo debe ser uno de "
                    + Arrays.toString(TipoIncidencia.values()) + ".");
        }
    }

    private static String descripcion(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            throw new DatosIncidenciaInvalidosException("El campo descripcion es obligatorio.");
        }
        String texto = descripcion.trim();
        if (texto.length() > LONGITUD_MAXIMA_DESCRIPCION) {
            throw new DatosIncidenciaInvalidosException("La descripción no puede tener más de "
                    + LONGITUD_MAXIMA_DESCRIPCION + " caracteres.");
        }
        return texto;
    }

    private void comprobarPaciente(String dni) {
        if (pacientes.buscarPorDni(dni).isEmpty()) {
            throw new PacienteNoEncontradoException("No existe ningún paciente con el DNI " + dni + ".");
        }
    }
}
