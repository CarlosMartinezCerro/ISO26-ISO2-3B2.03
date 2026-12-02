package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCambioCita;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

public class VentanaSolicitarCambioCita extends GridPane implements VistaSolicitarCambioCita {

    public static final String TITULO = "Radiodiagnóstico - Solicitar cambio de cita";
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_CITA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TextField campoDni = new TextField();
    private final Button botonCargar = new Button("Cargar citas");
    private final ComboBox<CitaPaciente> comboCitas = new ComboBox<>();
    private final DatePicker campoFecha = new DatePicker();
    private final TextField campoHora = new TextField();
    private final TextArea campoMotivo = new TextArea();
    private final Button botonSolicitar = new Button("Solicitar cambio");

    public VentanaSolicitarCambioCita() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDni.setId("dniPaciente");
        botonCargar.setId("botonCargarCitas");
        comboCitas.setId("citasDisponibles");
        campoFecha.setId("fechaPropuesta");
        campoHora.setId("horaPropuesta");
        campoMotivo.setId("motivoCambio");
        botonSolicitar.setId("botonSolicitarCambio");

        campoDni.setPromptText("DNI del paciente");
        campoFecha.setPromptText("dd/mm/aaaa");
        campoFecha.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return fecha == null ? "" : FORMATO_FECHA.format(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                return texto == null || texto.isBlank()
                        ? null : LocalDate.parse(texto.trim(), FORMATO_FECHA);
            }
        });
        campoHora.setPromptText("09:30");
        campoMotivo.setPromptText("Motivo de la solicitud");
        campoMotivo.setPrefRowCount(3);
        comboCitas.setMaxWidth(Double.MAX_VALUE);
        comboCitas.setConverter(new StringConverter<>() {
            @Override
            public String toString(CitaPaciente cita) {
                return cita == null ? "" : cita.id() + " · " + cita.tipoPrueba()
                        + " · " + FORMATO_CITA.format(cita.fechaHora());
            }

            @Override
            public CitaPaciente fromString(String texto) {
                return comboCitas.getItems().stream()
                        .filter(cita -> toString(cita).equals(texto))
                        .findFirst().orElse(null);
            }
        });

        addRow(0, new Label("DNI:"), campoDni, botonCargar);
        addRow(1, new Label("Cita:"), comboCitas);
        addRow(2, new Label("Nueva fecha:"), campoFecha, new Label("Hora:"), campoHora);
        addRow(3, new Label("Motivo:"), campoMotivo);
        add(botonSolicitar, 1, 4);
    }

    public void alPulsarCargar(Runnable accion) {
        botonCargar.setOnAction(evento -> accion.run());
    }

    public void alPulsarSolicitar(Runnable accion) {
        botonSolicitar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDniPaciente() {
        return campoDni.getText();
    }

    @Override
    public void mostrarCitas(List<CitaPaciente> citas) {
        comboCitas.getItems().setAll(citas);
        comboCitas.getSelectionModel().clearSelection();
        comboCitas.setValue(null);
    }

    @Override
    public CitaPaciente obtenerCita() {
        return comboCitas.getValue();
    }

    @Override
    public DatosCambioCita obtenerDatos() {
        String dni = obtenerDniPaciente();
        String motivo = campoMotivo.getText();
        if (dni == null || dni.isBlank() || motivo == null || motivo.isBlank()) {
            return null;
        }
        LocalDate fecha;
        try {
            String fechaTexto = campoFecha.getEditor().getText();
            fecha = fechaTexto == null || fechaTexto.isBlank()
                    ? campoFecha.getValue()
                    : LocalDate.parse(fechaTexto.trim(), FORMATO_FECHA);
            if (fecha == null) {
                return null;
            }
            LocalTime hora = LocalTime.parse(campoHora.getText().trim(), FORMATO_HORA);
            return new DatosCambioCita(dni.trim(), fecha.atTime(hora), motivo.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Solicitud registrada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo solicitar el cambio", mensaje);
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
