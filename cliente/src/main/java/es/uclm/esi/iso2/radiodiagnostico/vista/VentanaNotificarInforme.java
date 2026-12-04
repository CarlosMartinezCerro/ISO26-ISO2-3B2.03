package es.uclm.esi.iso2.radiodiagnostico.vista;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vista de escritorio (JavaFX, D-008) del CdU7. No contiene lógica: todo lo decide el controlador.
 * El resultado se muestra en una etiqueta (en verde si ha ido bien y en rojo si no).
 */
public class VentanaNotificarInforme extends GridPane implements VistaNotificarInforme {

    public static final String TITULO = "Radiodiagnóstico - CdU7: Notificar informe";
    static final String ESTILO_EXITO = "-fx-text-fill: #1b6e20;";
    static final String ESTILO_ERROR = "-fx-text-fill: #b00020;";

    private final TextField campoInforme = new TextField();
    private final ComboBox<String> comboCanal =
            new ComboBox<>(FXCollections.observableArrayList(VentanaNotificar.CANALES));
    private final Button botonNotificar = new Button("Avisar al paciente");
    private final Label etiquetaEstado = new Label();

    public VentanaNotificarInforme() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoInforme.setId("campoInforme");
        comboCanal.setId("comboCanal");
        botonNotificar.setId("botonNotificar");
        etiquetaEstado.setId("etiquetaEstado");

        campoInforme.setPromptText("Número del informe");
        comboCanal.setPromptText("Elija canal");
        comboCanal.setButtonCell(new CeldaCanal());
        comboCanal.setCellFactory(lista -> new CeldaCanal());
        botonNotificar.setDefaultButton(true);
        etiquetaEstado.setWrapText(true);
        etiquetaEstado.setMaxWidth(420);

        addRow(0, new Label("Informe nº:"), campoInforme);
        addRow(1, new Label("Canal:"), comboCanal);
        add(botonNotificar, 1, 2);
        add(etiquetaEstado, 0, 3, 2, 1);
    }

    /** Conecta el botón con la acción del controlador. */
    public void alPulsarNotificar(Runnable accion) {
        botonNotificar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerIdInforme() {
        String texto = campoInforme.getText();
        return texto == null ? "" : texto.trim();
    }

    @Override
    public String obtenerCanal() {
        return comboCanal.getValue();
    }

    @Override
    public void mostrarExito(String mensaje) {
        etiquetaEstado.setStyle(ESTILO_EXITO);
        etiquetaEstado.setText(mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        etiquetaEstado.setStyle(ESTILO_ERROR);
        etiquetaEstado.setText(mensaje);
    }

    @Override
    public void limpiar() {
        campoInforme.clear();
    }

    private static final class CeldaCanal extends ListCell<String> {
        @Override
        protected void updateItem(String canal, boolean vacia) {
            super.updateItem(canal, vacia);
            setText(vacia || canal == null ? null : VentanaNotificar.descripcion(canal));
        }
    }
}
