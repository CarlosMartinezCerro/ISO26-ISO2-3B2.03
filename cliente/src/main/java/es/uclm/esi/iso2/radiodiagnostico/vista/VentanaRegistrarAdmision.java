package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.admision.Admision;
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

/** Vista de escritorio (JavaFX, D-008) del CdU37. No contiene lógica: todo lo decide el controlador. */
public class VentanaRegistrarAdmision extends GridPane implements VistaRegistrarAdmision {

    public static final String TITULO = "Radiodiagnóstico - CdU37: Registrar admisión";

    /** Texto de la etiqueta cuando no se ha consultado ningún día. */
    static final String SIN_CONSULTA = "Sin admisiones consultadas.";

    /** Mismo formato estricto que el CdU28 y el CdU31: rechaza fechas imposibles (31/02). */
    static final DateTimeFormatter FORMATO_DIA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final TextField campoCita = new TextField();
    private final TextField campoDni = new TextField();
    private final TextField campoFecha = new TextField();
    private final Button botonRegistrar = new Button("Registrar admisión");
    private final Button botonConsultar = new Button("Consultar admisiones");
    private final Label etiquetaDia = new Label(SIN_CONSULTA);
    private final TableView<Admision> tablaAdmisiones = new TableView<>();

    public VentanaRegistrarAdmision() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoCita.setId("campoCitaAdmision");
        campoDni.setId("campoDniAdmision");
        campoFecha.setId("campoFechaAdmisiones");
        botonRegistrar.setId("botonRegistrarAdmision");
        botonConsultar.setId("botonConsultarAdmisiones");
        etiquetaDia.setId("etiquetaDiaAdmisiones");
        tablaAdmisiones.setId("tablaAdmisiones");

        campoCita.setPromptText("CITA-1");
        campoDni.setPromptText("12345678Z");
        campoFecha.setPromptText("dd/mm/aaaa");
        // Lo normal es consultar las admisiones de hoy.
        campoFecha.setText(FORMATO_DIA.format(LocalDate.now()));

        tablaAdmisiones.getColumns().add(columna("Hora", a -> a.fechaHoraCita().format(FORMATO_HORA)));
        tablaAdmisiones.getColumns().add(columna("Cita", Admision::idCita));
        tablaAdmisiones.getColumns().add(columna("Paciente", Admision::dniPaciente));
        tablaAdmisiones.getColumns().add(columna("Prueba", Admision::tipoPrueba));
        tablaAdmisiones.getColumns().add(columna("Sala", Admision::sala));
        tablaAdmisiones.getColumns().add(columna("Llegada", a -> a.fechaHoraLlegada().format(FORMATO_HORA)));
        tablaAdmisiones.getColumns().add(columna("Episodio", Admision::numeroEpisodio));
        tablaAdmisiones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaAdmisiones.setPrefHeight(260);

        addRow(0, new Label("Código de la cita:"), campoCita);
        addRow(1, new Label("DNI del paciente:"), campoDni);
        add(botonRegistrar, 1, 2);
        addRow(3, new Label("Admisiones del día:"), campoFecha);
        add(botonConsultar, 1, 4);
        add(etiquetaDia, 0, 5, 2, 1);
        add(tablaAdmisiones, 0, 6, 2, 1);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarRegistrar(Runnable accion) {
        botonRegistrar.setOnAction(evento -> accion.run());
    }

    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerIdCita() {
        return texto(campoCita.getText());
    }

    @Override
    public String obtenerDniPaciente() {
        return texto(campoDni.getText());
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
    public void mostrarAdmisiones(LocalDate fecha, List<Admision> admisiones) {
        List<Admision> lista = admisiones == null ? List.of() : admisiones;
        String dia = fecha == null ? "" : FORMATO_DIA.format(fecha);
        campoFecha.setText(dia);
        etiquetaDia.setText(lista.size() == 1
                ? "1 admisión el " + dia + "."
                : lista.size() + " admisiones el " + dia + ".");
        tablaAdmisiones.getItems().setAll(lista);
    }

    @Override
    public void limpiarFormulario() {
        campoCita.clear();
        campoDni.clear();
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
        alerta.setTitle("Registrar admisión");
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
