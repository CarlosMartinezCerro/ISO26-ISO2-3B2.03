package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.informe.PruebaHistorica;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/**
 * Vista JavaFX del CdU10 · Consultar pruebas históricas (D-008). Muestra en una tabla las pruebas
 * realizadas y solicitadas del paciente. No contiene lógica de negocio: todo lo decide el
 * controlador.
 */
public class VentanaHistorialPruebas extends GridPane implements VistaHistorialPruebas {

    public static final String TITULO = "Radiodiagnóstico - Consultar pruebas históricas";
    /** Texto de la fecha de una prueba solicitada que aún no se ha realizado. */
    static final String SIN_FECHA = "Pendiente";
    /** Texto de un dato que no existe (sin estado). */
    static final String SIN_DATO = "-";

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TextField campoDni = new TextField();
    private final Button botonConsultar = new Button("Consultar historial");
    private final Button botonLimpiar = new Button("Limpiar");
    private final TableView<PruebaHistorica> tablaPruebas = new TableView<>();

    public VentanaHistorialPruebas() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDni.setId("campoDniHistorial");
        campoDni.setPromptText("DNI del paciente");
        botonConsultar.setId("botonConsultarHistorial");
        botonConsultar.setDefaultButton(true);
        botonLimpiar.setId("botonLimpiarHistorial");
        botonLimpiar.setOnAction(evento -> limpiar());
        tablaPruebas.setId("tablaHistorial");

        agregarColumna("ID prueba", PruebaHistorica::idPrueba);
        agregarColumna("Tipo", PruebaHistorica::tipoPrueba);
        agregarColumna("Estado", (PruebaHistorica p) -> textoEstado(p.estado()));
        agregarColumna("Informe", PruebaHistorica::idInforme);
        agregarColumna("Ref. PACS", PruebaHistorica::referenciaPacs);
        agregarColumna("Fecha", (PruebaHistorica p) -> fecha(p.fecha()));
        tablaPruebas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaPruebas.setPlaceholder(new Label("Sin pruebas"));
        tablaPruebas.setPrefHeight(300);

        add(new HBox(10, new Label("DNI paciente:"), campoDni, botonConsultar, botonLimpiar), 0, 0);
        add(tablaPruebas, 0, 1);
        setPrefWidth(760);
    }

    public void alPulsarBuscar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDniPaciente() {
        return campoDni.getText() == null ? "" : campoDni.getText().trim();
    }

    @Override
    public void mostrarPruebas(List<PruebaHistorica> pruebas) {
        tablaPruebas.setItems(FXCollections.observableArrayList(pruebas));
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Consulta de historial", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Error en la consulta", mensaje);
    }

    @Override
    public void limpiar() {
        campoDni.clear();
        tablaPruebas.setItems(FXCollections.observableArrayList());
    }

    /** Pasa "REALIZADA" o "PENDIENTE" a "Realizada" o "Pendiente". */
    static String textoEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return SIN_DATO;
        }
        String texto = estado.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    /** Fecha y hora como dd/MM/yyyy HH:mm; una prueba sin fecha aún no se ha realizado. */
    static String fecha(LocalDateTime fecha) {
        return fecha == null ? SIN_FECHA : fecha.format(FORMATO_FECHA);
    }

    private void agregarColumna(String titulo, Function<PruebaHistorica, String> valor) {
        TableColumn<PruebaHistorica, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        tablaPruebas.getColumns().add(columna);
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
