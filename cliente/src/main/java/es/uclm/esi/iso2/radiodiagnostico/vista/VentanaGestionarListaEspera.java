package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ResumenSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.TipoSolicitud;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

public class VentanaGestionarListaEspera extends BorderPane implements VistaGestionarListaEspera {

    public static final String TITULO = "Radiodiagnóstico - CU29: Gestionar lista de espera";

    private final TableView<ResumenSolicitud> tablaResumen = new TableView<>();
    private final ComboBox<PrioridadSolicitud> comboPrioridad = new ComboBox<>();
    private final Button botonActualizar = new Button("Actualizar prioridad");
    private final Button botonRecargar = new Button("Recargar");
    private Consumer<ResumenSolicitud> alSeleccionar = solicitud -> { };

    public VentanaGestionarListaEspera() {
        setPadding(new Insets(16));

        tablaResumen.setId("tablaResumen");
        comboPrioridad.setId("comboPrioridad");
        botonActualizar.setId("botonActualizar");
        botonRecargar.setId("botonRecargar");
        comboPrioridad.getItems().setAll(PrioridadSolicitud.values());

        tablaResumen.getColumns().add(columna("Tipo", solicitud ->
                solicitud.tipo() == TipoSolicitud.DIAGNOSTICA ? "Diagnóstica" : "Seguimiento"));
        tablaResumen.getColumns().add(columna("Solicitud", ResumenSolicitud::idSolicitud));
        tablaResumen.getColumns().add(columna("Paciente", ResumenSolicitud::dniPaciente));
        tablaResumen.getColumns().add(columna("Tipo de prueba", ResumenSolicitud::tipoPrueba));
        tablaResumen.getColumns().add(columna("Prioridad", solicitud ->
                solicitud.prioridad().toString()));
        tablaResumen.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaResumen.setPrefHeight(300);
        tablaResumen.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionada) -> alSeleccionar.accept(seleccionada));

        HBox controles = new HBox(10, comboPrioridad, botonActualizar, botonRecargar);
        controles.setPadding(new Insets(10, 0, 0, 0));
        controles.setAlignment(Pos.CENTER_LEFT);
        setCenter(tablaResumen);
        setBottom(controles);
    }

    public void alPulsarActualizar(Runnable accion) {
        botonActualizar.setOnAction(evento -> accion.run());
    }

    public void alPulsarRecargar(Runnable accion) {
        botonRecargar.setOnAction(evento -> accion.run());
    }

    public void alSeleccionarSolicitud(Consumer<ResumenSolicitud> accion) {
        alSeleccionar = Objects.requireNonNull(accion, "La acción de selección es obligatoria");
    }

    @Override
    public void mostrarSolicitudes(List<ResumenSolicitud> solicitudes) {
        tablaResumen.getItems().setAll(solicitudes);
    }

    @Override
    public ResumenSolicitud obtenerSolicitudSeleccionada() {
        return tablaResumen.getSelectionModel().getSelectedItem();
    }

    @Override
    public PrioridadSolicitud obtenerPrioridadSeleccionada() {
        return comboPrioridad.getValue();
    }

    @Override
    public void mostrarPrioridad(PrioridadSolicitud prioridad) {
        comboPrioridad.setValue(prioridad);
    }

    @Override
    public void establecerEnviando(boolean enviando) {
        botonActualizar.setDisable(enviando);
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Prioridad actualizada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo actualizar la prioridad", mensaje);
    }

    private static TableColumn<ResumenSolicitud, String> columna(
            String titulo, Function<ResumenSolicitud, String> valor) {
        TableColumn<ResumenSolicitud, String> columna = new TableColumn<>(titulo);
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
