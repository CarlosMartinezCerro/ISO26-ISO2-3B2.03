package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.Hueco;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/** Vista de escritorio (JavaFX, D-008) del CdU31. No contiene lógica: todo lo decide el controlador. */
public class VentanaGestionarHuecos extends GridPane implements VistaGestionarHuecos {

    public static final String TITULO = "Radiodiagnóstico - CdU31: Gestionar huecos de agenda";

    /** Texto de la etiqueta de agenda cuando no hay ninguna en pantalla. */
    static final String SIN_AGENDA = "Sin agenda consultada.";

    /** Mismo formato estricto que el CdU28: rechaza fechas imposibles (31/02). */
    private static final DateTimeFormatter FORMATO_DIA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final TextField campoMedico = new TextField();
    private final TextField campoFecha = new TextField();
    private final TextField campoMotivo = new TextField();
    private final Button botonConsultar = new Button("Consultar huecos");
    private final Button botonBloquear = new Button("Bloquear hueco");
    private final Button botonDesbloquear = new Button("Desbloquear hueco");
    private final Label etiquetaAgenda = new Label(SIN_AGENDA);
    private final TableView<Hueco> tablaHuecos = new TableView<>();

    public VentanaGestionarHuecos() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoMedico.setId("campoMedicoHuecos");
        campoFecha.setId("campoFechaHuecos");
        campoMotivo.setId("campoMotivoBloqueo");
        botonConsultar.setId("botonConsultarHuecos");
        botonBloquear.setId("botonBloquearHueco");
        botonDesbloquear.setId("botonDesbloquearHueco");
        etiquetaAgenda.setId("etiquetaAgendaHuecos");
        tablaHuecos.setId("tablaHuecos");

        campoMedico.setPromptText("00000001R");
        campoFecha.setPromptText("dd/mm/aaaa");
        campoMotivo.setPromptText("Mantenimiento de la sala");

        tablaHuecos.getColumns().add(columna("Hora", hueco -> hueco.horaInicio().format(FORMATO_HORA)
                + "-" + hueco.horaFin().format(FORMATO_HORA)));
        tablaHuecos.getColumns().add(columna("Estado", Hueco::estado));
        tablaHuecos.getColumns().add(columna("Detalle", VentanaGestionarHuecos::detalle));
        tablaHuecos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaHuecos.setPrefHeight(260);

        addRow(0, new Label("DNI del médico:"), campoMedico);
        addRow(1, new Label("Fecha:"), campoFecha);
        add(botonConsultar, 1, 2);
        add(etiquetaAgenda, 0, 3, 2, 1);
        add(tablaHuecos, 0, 4, 2, 1);
        addRow(5, new Label("Motivo del bloqueo:"), campoMotivo);
        add(new HBox(10, botonBloquear, botonDesbloquear), 1, 6);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    public void alPulsarBloquear(Runnable accion) {
        botonBloquear.setOnAction(evento -> accion.run());
    }

    public void alPulsarDesbloquear(Runnable accion) {
        botonDesbloquear.setOnAction(evento -> accion.run());
    }

    /** Cita que ocupa el hueco o motivo del bloqueo; vacío si está libre. */
    static String detalle(Hueco hueco) {
        if (hueco.idCita() != null) {
            return "Cita " + hueco.idCita();
        }
        return hueco.motivo() == null ? "" : hueco.motivo();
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

    @Override
    public Hueco obtenerHuecoSeleccionado() {
        return tablaHuecos.getSelectionModel().getSelectedItem();
    }

    @Override
    public String obtenerMotivo() {
        return texto(campoMotivo.getText());
    }

    @Override
    public void mostrarHuecos(AgendaMedico agenda, List<Hueco> huecos) {
        if (agenda == null) {
            limpiarHuecos();
            return;
        }
        List<Hueco> lista = huecos == null ? List.of() : huecos;
        long libres = lista.stream().filter(Hueco::estaLibre).count();
        etiquetaAgenda.setText("Agenda de " + agenda.dniMedico() + " el " + FORMATO_DIA.format(agenda.fecha())
                + ": " + agenda.horaInicio().format(FORMATO_HORA) + "-" + agenda.horaFin().format(FORMATO_HORA)
                + " en " + agenda.sala() + " (" + libres + " de " + lista.size() + " huecos libres).");
        tablaHuecos.getItems().setAll(lista);
        // Tras bloquear o desbloquear se limpia el motivo para no reutilizarlo sin querer.
        campoMotivo.clear();
    }

    @Override
    public void limpiarHuecos() {
        etiquetaAgenda.setText(SIN_AGENDA);
        tablaHuecos.getItems().clear();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, mensaje);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static <T> TableColumn<T, String> columna(String titulo, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        return columna;
    }

    private void mostrarDialogo(Alert.AlertType tipo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle("Gestionar huecos de agenda");
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
