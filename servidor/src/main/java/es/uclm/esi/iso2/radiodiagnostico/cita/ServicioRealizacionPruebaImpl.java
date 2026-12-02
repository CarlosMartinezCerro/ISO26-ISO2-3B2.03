package es.uclm.esi.iso2.radiodiagnostico.cita;

import java.util.Objects;

public class ServicioRealizacionPruebaImpl implements ServicioRealizacionPrueba {
    private final CitaRepositorio repositorio;

    public ServicioRealizacionPruebaImpl(CitaRepositorio repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio es obligatorio");
    }

    @Override
    public Cita buscarCita(String idCita) {
        validarId(idCita);
        return repositorio.buscarPorId(idCita)
                .orElseThrow(() -> new CitaNoEncontradaException("No existe la cita indicada."));
    }

    @Override
    public Cita registrarRealizacion(String idCita, DatosRealizacionPrueba datos) {
        validarId(idCita);
        Cita cita = buscarCita(idCita);
        if (!permiteRealizacion(cita.estado())) {
            throw new EstadoCitaNoRealizableException("La cita no está en un estado que permita registrar su realización.");
        }

        String incidencias = datos == null ? null : datos.incidencias();
        Cita realizada = new Cita(cita.id(), cita.idSolicitud(), cita.dniPaciente(), cita.tipoPrueba(),
                cita.fechaHora(), cita.sala(), EstadoCita.REALIZADA);
        if (!repositorio.registrarRealizacion(realizada, new RealizacionPrueba(idCita, incidencias))) {
            Cita estadoActual = repositorio.buscarPorId(idCita)
                    .orElseThrow(() -> new CitaNoEncontradaException("No existe la cita indicada."));
            if (!permiteRealizacion(estadoActual.estado())) {
                throw new EstadoCitaNoRealizableException("La cita no está en un estado que permita registrar su realización.");
            }
            throw new IllegalStateException("No se pudo registrar la realización de la prueba.");
        }
        return realizada;
    }

    private static void validarId(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new DatosRealizacionInvalidosException("El identificador de la cita es obligatorio.");
        }
    }

    private static boolean permiteRealizacion(EstadoCita estado) {
        return estado == EstadoCita.ASIGNADA || estado == EstadoCita.CONFIRMADA;
    }
}
