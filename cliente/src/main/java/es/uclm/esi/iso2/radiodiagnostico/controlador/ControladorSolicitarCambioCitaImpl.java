package es.uclm.esi.iso2.radiodiagnostico.controlador;

import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.cita.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.cita.ResultadoCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaSolicitarCambioCita;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Consumer;

public class ControladorSolicitarCambioCitaImpl implements ControladorSolicitarCambioCita {

    private final VistaSolicitarCambioCita vista;
    private final ClienteCitas clienteCitas;
    private final ClienteCambioCitas clienteCambios;
    private final Executor ejecutor;
    private final Consumer<Runnable> publicarEnVista;
    private boolean enviando;

    public ControladorSolicitarCambioCitaImpl(VistaSolicitarCambioCita vista,
                                              ClienteCitas clienteCitas,
                                              ClienteCambioCitas clienteCambios) {
        this(vista, clienteCitas, clienteCambios,
                ForkJoinPool.commonPool(), javafx.application.Platform::runLater);
    }

    public ControladorSolicitarCambioCitaImpl(VistaSolicitarCambioCita vista,
                                              ClienteCitas clienteCitas,
                                              ClienteCambioCitas clienteCambios,
                                              Executor ejecutor,
                                              Consumer<Runnable> publicarEnVista) {
        this.vista = Objects.requireNonNull(vista, "La vista es obligatoria");
        this.clienteCitas = Objects.requireNonNull(clienteCitas, "El cliente de citas es obligatorio");
        this.clienteCambios = Objects.requireNonNull(clienteCambios, "El cliente de cambios es obligatorio");
        this.ejecutor = Objects.requireNonNull(ejecutor, "El ejecutor es obligatorio");
        this.publicarEnVista = Objects.requireNonNull(publicarEnVista, "El publicador es obligatorio");
    }

    @Override
    public void cargarCitas() {
        String dniPaciente = vista.obtenerDniPaciente();
        if (dniPaciente == null || dniPaciente.isBlank()) {
            vista.mostrarError("Indica el DNI del paciente.");
            return;
        }
        ejecutor.execute(() -> {
            try {
                LocalDateTime ahora = LocalDateTime.now();
                List<CitaPaciente> citas = clienteCitas.consultarCitas(dniPaciente.trim()).stream()
                        .filter(cita -> cita.fechaHora() != null && cita.fechaHora().isAfter(ahora))
                        .filter(cita -> "ASIGNADA".equals(cita.estado())
                                || "CONFIRMADA".equals(cita.estado()))
                        .toList();
                publicarEnVista.accept(() -> vista.mostrarCitas(citas));
            } catch (ErrorComunicacionException e) {
                publicarEnVista.accept(() -> vista.mostrarError(e.getMessage()));
            }
        });
    }

    @Override
    public void solicitarCambio() {
        if (enviando) {
            return;
        }
        CitaPaciente cita = vista.obtenerCita();
        DatosCambioCita datos = vista.obtenerDatos();
        if (cita == null || datos == null) {
            vista.mostrarError("Selecciona una cita e indica la fecha, hora y motivo.");
            return;
        }
        if (!cita.dniPaciente().equalsIgnoreCase(datos.dniPaciente())) {
            vista.mostrarError("Carga las citas del mismo DNI indicado en la solicitud.");
            return;
        }

        enviando = true;
        ejecutor.execute(() -> {
            try {
                ResultadoCambioCita resultado = clienteCambios.solicitarCambio(cita.id(), datos);
                publicarEnVista.accept(() -> {
                    if (resultado == null) {
                        vista.mostrarError("El servidor no ha devuelto ninguna respuesta.");
                    } else if (resultado.correcto()) {
                        vista.mostrarExito(resultado.mensaje() + " Identificador: "
                                + resultado.idSolicitudCambio() + ".");
                    } else {
                        vista.mostrarError(resultado.mensaje());
                    }
                    enviando = false;
                });
            } catch (ErrorComunicacionException e) {
                publicarEnVista.accept(() -> {
                    vista.mostrarError(e.getMessage());
                    enviando = false;
                });
            }
        });
    }
}
