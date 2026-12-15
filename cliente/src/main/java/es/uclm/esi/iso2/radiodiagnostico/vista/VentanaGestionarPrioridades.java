package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.DatosCambioPrioridad;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/** Vista de escritorio (JavaFX, D-008) del CdU30. No contiene lógica: todo lo decide el controlador. */
public class VentanaGestionarPrioridades extends BorderPane implements VistaGestionarPrioridades {

    /** Opción del filtro que equivale a no filtrar por prioridad. */
    static final String TODAS = "Todas";

    private static final List<String> PRIORIDADES = List.of("URGENTE", "PREFERENTE", "ORDINARIO");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static final String TITULO = "Radiodiagnóstico - CdU30: Gestionar prioridades";

    private final ComboBox<String> campoFiltro = new ComboBox<>();
    private final Button botonConsultar = new Button("Consultar");
    private final TableView<SolicitudPrueba> tablaSolicitudes = new TableView<>();
    private final ComboBox<String> campoPrioridad = new ComboBox<>();
    private final TextField campoMotivo = new TextField();
    private final Button botonCambiar = new Button("Cambiar prioridad");

    public VentanaGestionarPrioridades() {
        setPadding(new Insets(16));

        campoFiltro.setId("campoFiltro");
        botonConsultar.setId("botonConsultar");
        tablaSolicitudes.setId("tablaSolicitudes");
        campoPrioridad.setId("campoPrioridad");
        campoMotivo.setId("campoMotivo");
        botonCambiar.setId("botonCambiar");

        tablaSolicitudes.getColumns().add(columna("Solicitud", SolicitudPrueba::id));
        tablaSolicitudes.getColumns().add(columna("Paciente", SolicitudPrueba::dniPaciente));
        tablaSolicitudes.getColumns().add(columna("Tipo de prueba", SolicitudPrueba::tipoPrueba));
        tablaSolicitudes.getColumns().add(columna("Prioridad", SolicitudPrueba::prioridad));
        tablaSolicitudes.getColumns().add(columna("Fecha de solicitud", solicitud -> solicitud.fechaSolicitud() == null
                ? "" : solicitud.fechaSolicitud().format(FORMATO_FECHA)));
        tablaSolicitudes.getColumns().add(columna("Estado", SolicitudPrueba::estado));
        tablaSolicitudes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaSolicitudes.setPrefHeight(260);

        campoFiltro.getItems().add(TODAS);
        campoFiltro.getItems().addAll(PRIORIDADES);
        campoFiltro.setValue(TODAS);
        campoPrioridad.getItems().setAll(PRIORIDADES);
        campoPrioridad.setPromptText("Nueva prioridad");
        campoMotivo.setPromptText("Motivo del cambio");
        campoMotivo.setPrefColumnCount(24);

        HBox filtro = new HBox(10, new Label("Prioridad:"), campoFiltro, botonConsultar);
        filtro.setPadding(new Insets(0, 0, 10, 0));
        HBox cambio = new HBox(10, new Label("Nueva prioridad:"), campoPrioridad,
                new Label("Motivo:"), campoMotivo, botonCambiar);
        cambio.setPadding(new Insets(10, 0, 0, 0));
        for (HBox fila : List.of(filtro, cambio)) {
            fila.setAlignment(Pos.CENTER_LEFT);
            // Que ninguna etiqueta ni botón se recorte aunque la ventana sea estrecha.
            fila.getChildren().forEach(nodo -> ((Region) nodo).setMinWidth(Region.USE_PREF_SIZE));
        }

        setTop(filtro);
        setCenter(tablaSolicitudes);
        setBottom(cambio);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    public void alPulsarCambiar(Runnable accion) {
        botonCambiar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerFiltro() {
        String filtroElegido = campoFiltro.getValue();
        return filtroElegido == null || TODAS.equals(filtroElegido) ? null : filtroElegido;
    }

    @Override
    public void mostrarSolicitudes(List<SolicitudPrueba> solicitudes) {
        tablaSolicitudes.getItems().setAll(solicitudes);
    }

    /** @return los datos del cambio, o null si falta la solicitud, la nueva prioridad o el motivo */
    @Override
    public DatosCambioPrioridad obtenerDatosCambio() {
        SolicitudPrueba solicitud = tablaSolicitudes.getSelectionModel().getSelectedItem();
        String prioridad = campoPrioridad.getValue();
        String motivo = campoMotivo.getText().trim();
        if (solicitud == null || prioridad == null || motivo.isEmpty()) {
            return null;
        }
        return new DatosCambioPrioridad(solicitud.id(), prioridad, motivo);
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Gestionar prioridades", mensaje);
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Prioridad cambiada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Gestionar prioridades", mensaje);
    }

    private static TableColumn<SolicitudPrueba, String> columna(
            String titulo, Function<SolicitudPrueba, String> valor) {
        TableColumn<SolicitudPrueba, String> columna = new TableColumn<>(titulo);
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
