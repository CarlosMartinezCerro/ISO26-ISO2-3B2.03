package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosAgendaMedico;
import java.time.LocalDate;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/** Vista de escritorio (JavaFX, D-008) del CdU28. No contiene lógica: todo lo decide el controlador. */
public class VentanaGestionarAgenda extends GridPane implements VistaGestionarAgenda {

    public static final String TITULO = "Radiodiagnóstico - CdU28: Gestionar agenda médico";

    /** Texto de la etiqueta de agenda cuando no hay ninguna en pantalla. */
    static final String SIN_AGENDA = "Sin agenda consultada.";

    /** Mismo formato que el CdU14 y el CdU26: estricto para rechazar fechas imposibles (31/02). */
    private static final DateTimeFormatter FORMATO_DIA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final TextField campoMedico = new TextField();
    private final TextField campoFecha = new TextField();
    private final TextField campoHoraInicio = new TextField();
    private final TextField campoHoraFin = new TextField();
    private final TextField campoSala = new TextField();
    private final Button botonConsultar = new Button("Consultar agenda");
    private final Button botonGuardar = new Button("Guardar agenda");
    private final Button botonCerrar = new Button("Cerrar agenda del día");
    private final Label etiquetaAgenda = new Label(SIN_AGENDA);
    private final TableView<CitaPaciente> tablaCitas = new TableView<>();

    public VentanaGestionarAgenda() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoMedico.setId("campoMedicoAgenda");
        campoFecha.setId("campoFechaAgenda");
        campoHoraInicio.setId("campoHoraInicio");
        campoHoraFin.setId("campoHoraFin");
        campoSala.setId("campoSalaAgenda");
        botonConsultar.setId("botonConsultarAgenda");
        botonGuardar.setId("botonGuardarAgenda");
        botonCerrar.setId("botonCerrarAgenda");
        etiquetaAgenda.setId("etiquetaAgenda");
        tablaCitas.setId("tablaCitasAgenda");

        campoMedico.setPromptText("00000001R");
        campoFecha.setPromptText("dd/mm/aaaa");
        campoHoraInicio.setPromptText("09:00");
        campoHoraFin.setPromptText("14:00");
        campoSala.setPromptText("SALA-1");

        tablaCitas.getColumns().add(columna("Hora", cita -> cita.fechaHora().format(FORMATO_HORA)));
        tablaCitas.getColumns().add(columna("Cita", CitaPaciente::id));
        tablaCitas.getColumns().add(columna("Paciente", CitaPaciente::dniPaciente));
        tablaCitas.getColumns().add(columna("Tipo de prueba", CitaPaciente::tipoPrueba));
        tablaCitas.getColumns().add(columna("Estado", CitaPaciente::estado));
        tablaCitas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCitas.setPrefHeight(220);

        addRow(0, new Label("DNI del médico:"), campoMedico);
        addRow(1, new Label("Fecha:"), campoFecha);
        addRow(2, new Label("Hora de inicio:"), campoHoraInicio);
        addRow(3, new Label("Hora de fin:"), campoHoraFin);
        addRow(4, new Label("Sala:"), campoSala);
        add(new HBox(10, botonConsultar, botonGuardar, botonCerrar), 1, 5);
        add(etiquetaAgenda, 0, 6, 2, 1);
        add(tablaCitas, 0, 7, 2, 1);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    public void alPulsarGuardar(Runnable accion) {
        botonGuardar.setOnAction(evento -> accion.run());
    }

    public void alPulsarCerrar(Runnable accion) {
        botonCerrar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDniMedico() {
        return texto(campoMedico.getText());
    }

    @Override
    public LocalDate obtenerFecha() {
        String fecha = texto(campoFecha.getText());
        if (fecha.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(fecha, FORMATO_DIA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Las horas se envían tal cual: el formato HH:mm y el horario los comprueba el servidor (D-021). */
    @Override
    public DatosAgendaMedico obtenerDatosAgenda() {
        String dni = obtenerDniMedico();
        LocalDate fecha = obtenerFecha();
        String inicio = texto(campoHoraInicio.getText());
        String fin = texto(campoHoraFin.getText());
        String sala = texto(campoSala.getText());
        if (dni.isEmpty() || fecha == null || inicio.isEmpty() || fin.isEmpty() || sala.isEmpty()) {
            return null;
        }
        return new DatosAgendaMedico(dni, fecha, inicio, fin, sala);
    }

    @Override
    public boolean confirmarCierre(String dniMedico, LocalDate fecha) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que quiere cerrar la agenda de " + dniMedico + " del " + FORMATO_DIA.format(fecha) + "?",
                ButtonType.YES, ButtonType.NO);
        alerta.setTitle("Cerrar agenda");
        alerta.setHeaderText(null);
        return alerta.showAndWait().filter(ButtonType.YES::equals).isPresent();
    }

    @Override
    public void mostrarAgenda(AgendaMedico agenda, List<CitaPaciente> citas) {
        if (agenda == null) {
            limpiarAgenda();
            return;
        }
        etiquetaAgenda.setText("Agenda de " + agenda.dniMedico() + " el " + FORMATO_DIA.format(agenda.fecha())
                + ": " + agenda.horaInicio().format(FORMATO_HORA) + "-" + agenda.horaFin().format(FORMATO_HORA)
                + " en " + agenda.sala() + " (" + (citas == null ? 0 : citas.size()) + " cita(s)).");
        // Se rellenan los campos con la agenda guardada para poder modificarla.
        campoHoraInicio.setText(agenda.horaInicio().format(FORMATO_HORA));
        campoHoraFin.setText(agenda.horaFin().format(FORMATO_HORA));
        campoSala.setText(agenda.sala());
        tablaCitas.getItems().setAll(citas == null ? List.of() : citas);
    }

    @Override
    public void limpiarAgenda() {
        etiquetaAgenda.setText(SIN_AGENDA);
        tablaCitas.getItems().clear();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Gestionar agenda", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Gestionar agenda", mensaje);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static <T> TableColumn<T, String> columna(String titulo, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        return columna;
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
