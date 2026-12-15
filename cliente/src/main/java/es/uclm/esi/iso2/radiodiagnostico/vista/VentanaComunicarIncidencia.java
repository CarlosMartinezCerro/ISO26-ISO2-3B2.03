package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.incidencia.DatosIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.Incidencia;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/** Vista de escritorio (JavaFX, D-008) del CdU8. No contiene lógica: todo lo decide el controlador. */
public class VentanaComunicarIncidencia extends GridPane implements VistaComunicarIncidencia {

    public static final String TITULO = "Radiodiagnóstico - CdU8: Comunicar incidencia";

    /** Tipos admitidos por el servidor (D-023). */
    static final List<String> TIPOS = List.of("CITA", "PRUEBA", "ATENCION", "OTRA");

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TextField campoDni = new TextField();
    private final ComboBox<String> comboTipo = new ComboBox<>(FXCollections.observableArrayList(TIPOS));
    private final TextField campoCita = new TextField();
    private final TextArea campoDescripcion = new TextArea();
    private final Button botonEnviar = new Button("Enviar incidencia");
    private final Button botonConsultar = new Button("Ver mis incidencias");
    private final TableView<Incidencia> tablaIncidencias = new TableView<>();

    public VentanaComunicarIncidencia() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDni.setId("campoDniIncidencia");
        comboTipo.setId("comboTipoIncidencia");
        campoCita.setId("campoCitaIncidencia");
        campoDescripcion.setId("campoDescripcionIncidencia");
        botonEnviar.setId("botonEnviarIncidencia");
        botonConsultar.setId("botonConsultarIncidencias");
        tablaIncidencias.setId("tablaIncidencias");

        campoDni.setPromptText("12345678Z");
        campoCita.setPromptText("Opcional; obligatorio si el tipo es CITA");
        campoDescripcion.setPromptText("Describa la incidencia (máximo 500 caracteres)");
        campoDescripcion.setPrefRowCount(4);
        campoDescripcion.setWrapText(true);

        tablaIncidencias.getColumns().add(columna("Código", Incidencia::id));
        tablaIncidencias.getColumns().add(columna("Fecha", i -> i.fechaHora() == null ? "" : i.fechaHora().format(FORMATO)));
        tablaIncidencias.getColumns().add(columna("Tipo", Incidencia::tipo));
        tablaIncidencias.getColumns().add(columna("Cita", i -> i.idCita() == null ? "" : i.idCita()));
        tablaIncidencias.getColumns().add(columna("Descripción", Incidencia::descripcion));
        tablaIncidencias.getColumns().add(columna("Estado", Incidencia::estado));
        tablaIncidencias.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaIncidencias.setPrefHeight(200);

        addRow(0, new Label("DNI:"), campoDni);
        addRow(1, new Label("Tipo:"), comboTipo);
        addRow(2, new Label("Código de la cita:"), campoCita);
        addRow(3, new Label("Descripción:"), campoDescripcion);
        add(new HBox(10, botonEnviar, botonConsultar), 1, 4);
        add(tablaIncidencias, 0, 5, 2, 1);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarEnviar(Runnable accion) {
        botonEnviar.setOnAction(evento -> accion.run());
    }

    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDni() {
        return texto(campoDni.getText());
    }

    @Override
    public DatosIncidencia obtenerDatos() {
        String dni = obtenerDni();
        String tipo = texto(comboTipo.getValue());
        String descripcion = texto(campoDescripcion.getText());
        String cita = texto(campoCita.getText());
        if (dni.isEmpty() || tipo.isEmpty() || descripcion.isEmpty()) {
            return null;
        }
        return new DatosIncidencia(dni, tipo, descripcion, cita.isEmpty() ? null : cita);
    }

    @Override
    public void mostrarIncidencias(List<Incidencia> incidencias) {
        tablaIncidencias.getItems().setAll(incidencias == null ? List.of() : incidencias);
    }

    @Override
    public void limpiarFormulario() {
        campoDescripcion.clear();
        campoCita.clear();
        comboTipo.setValue(null);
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
        alerta.setTitle("Comunicar incidencia");
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
