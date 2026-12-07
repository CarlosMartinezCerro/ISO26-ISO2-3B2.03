package es.uclm.esi.iso2.radiodiagnostico.encuesta;

import es.uclm.esi.iso2.radiodiagnostico.cita.Cita;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaNoEncontradaException;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.EstadoCita;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/** Implementación del CdU9: comprueba la encuesta y la cita, y la guarda una sola vez por cita. */
public class ServicioEncuestasImpl implements ServicioEncuestas {

    static final int VALORACION_MINIMA = 1;
    static final int VALORACION_MAXIMA = 5;
    static final int MAXIMO_COMENTARIO = 500;

    private final CitaRepositorio citas;
    private final EncuestaRepositorio encuestas;
    private final Clock reloj;

    public ServicioEncuestasImpl(CitaRepositorio citas, EncuestaRepositorio encuestas) {
        this(citas, encuestas, Clock.systemDefaultZone());
    }

    public ServicioEncuestasImpl(CitaRepositorio citas, EncuestaRepositorio encuestas, Clock reloj) {
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.encuestas = Objects.requireNonNull(encuestas, "El repositorio de encuestas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public Encuesta responder(String idCita, DatosEncuesta datos) {
        if (datos == null) {
            throw new DatosEncuestaInvalidosException("Faltan los datos de la encuesta.");
        }
        // Se comprueban todos los datos antes de buscar la cita, para no revelar si existe (como el CdU4).
        String id = obligatorio(idCita, "código de la cita");
        String dni = obligatorio(datos.dniPaciente(), "DNI del paciente");
        int atencion = valoracion(datos.atencion(), "atención recibida");
        int puntualidad = valoracion(datos.puntualidad(), "puntualidad");
        int instalaciones = valoracion(datos.instalaciones(), "instalaciones");
        int informacion = valoracion(datos.informacion(), "información recibida");
        String comentario = comentario(datos.comentario());

        // Una cita de otro paciente se trata igual que una que no existe.
        Cita cita = citas.buscarPorId(id)
                .filter(c -> dni.equalsIgnoreCase(c.dniPaciente()))
                .orElseThrow(() -> new CitaNoEncontradaException("No existe la cita " + id + " para este paciente."));
        if (cita.estado() != EstadoCita.REALIZADA) {
            throw new EncuestaNoDisponibleException(
                    "Solo se puede responder la encuesta de una prueba ya realizada.");
        }
        if (encuestas.buscarPorCita(cita.id()).isPresent()) {
            throw new EncuestaYaRespondidaException("Ya ha respondido la encuesta de la cita " + cita.id() + ".");
        }
        Encuesta encuesta = new Encuesta(String.format("ENC-%03d", encuestas.contar() + 1), cita.id(),
                cita.dniPaciente(), atencion, puntualidad, instalaciones, informacion, comentario,
                LocalDateTime.now(reloj));
        encuestas.guardar(encuesta);
        return encuesta;
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DatosEncuestaInvalidosException("El campo " + campo + " es obligatorio.");
        }
        return valor.trim();
    }

    private static int valoracion(Integer valor, String pregunta) {
        if (valor == null) {
            throw new DatosEncuestaInvalidosException("Responda a la pregunta de " + pregunta + ".");
        }
        if (valor < VALORACION_MINIMA || valor > VALORACION_MAXIMA) {
            throw new DatosEncuestaInvalidosException(
                    "La valoración de " + pregunta + " debe estar entre 1 y 5.");
        }
        return valor;
    }

    /** El comentario es opcional: vacío o en blanco se guarda como {@code null}. */
    private static String comentario(String comentario) {
        if (comentario == null || comentario.isBlank()) {
            return null;
        }
        // PF-1: se mide el comentario ya recortado, que es el que se guarda.
        String recortado = comentario.trim();
        if (recortado.length() > MAXIMO_COMENTARIO) {
            throw new DatosEncuestaInvalidosException(
                    "El comentario no puede tener más de " + MAXIMO_COMENTARIO + " caracteres.");
        }
        return recortado;
    }
}
