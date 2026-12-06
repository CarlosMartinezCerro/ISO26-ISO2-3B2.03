package es.uclm.esi.iso2.radiodiagnostico.vista;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vista de escritorio (JavaFX, D-008) del CdU9. No contiene lógica: todo lo decide el controlador.
 * Cada pregunta se responde con un desplegable de 1 (muy mal) a 5 (muy bien).
 */
public class VentanaResponderEncuesta extends GridPane implements VistaResponderEncuesta {

    public static final String TITULO = "Radiodiagnóstico - CdU9: Responder encuesta de satisfacción";
    static final List<Integer> VALORES = List.of(1, 2, 3, 4, 5);
    static final String ESTILO_EXITO = "-fx-text-fill: #1b6e20;";
    static final String ESTILO_ERROR = "-fx-text-fill: #b00020;";

    private final TextField campoCita = new TextField();
    private final TextField campoDni = new TextField();
    private final ComboBox<Integer> comboAtencion = combo("comboAtencion");
    private final ComboBox<Integer> comboPuntualidad = combo("comboPuntualidad");
    private final ComboBox<Integer> comboInstalaciones = combo("comboInstalaciones");
    private final ComboBox<Integer> comboInformacion = combo("comboInformacion");
    private final TextArea areaComentario = new TextArea();
    private final Button botonEnviar = new Button("Enviar encuesta");
    private final Label etiquetaEstado = new Label();

    public VentanaResponderEncuesta() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoCita.setId("campoCita");
        campoDni.setId("campoDni");
        areaComentario.setId("areaComentario");
        botonEnviar.setId("botonEnviar");
        etiquetaEstado.setId("etiquetaEstado");

        campoCita.setPromptText("Código de la cita");
        campoDni.setPromptText("12345678Z");
        areaComentario.setPromptText("Comentario (opcional, hasta 500 caracteres)");
        areaComentario.setPrefRowCount(4);
        areaComentario.setWrapText(true);
        botonEnviar.setDefaultButton(true);
        etiquetaEstado.setWrapText(true);
        etiquetaEstado.setMaxWidth(420);

        addRow(0, new Label("Cita:"), campoCita);
        addRow(1, new Label("DNI:"), campoDni);
        addRow(2, new Label("Atención recibida:"), comboAtencion);
        addRow(3, new Label("Puntualidad:"), comboPuntualidad);
        addRow(4, new Label("Instalaciones:"), comboInstalaciones);
        addRow(5, new Label("Información recibida:"), comboInformacion);
        addRow(6, new Label("Comentario:"), areaComentario);
        add(botonEnviar, 1, 7);
        add(etiquetaEstado, 0, 8, 2, 1);
    }

    private static ComboBox<Integer> combo(String id) {
        ComboBox<Integer> combo = new ComboBox<>(FXCollections.observableArrayList(VALORES));
        combo.setId(id);
        combo.setPromptText("1 (muy mal) - 5 (muy bien)");
        return combo;
    }

    /** Conecta el botón con la acción del controlador. */
    public void alPulsarEnviar(Runnable accion) {
        botonEnviar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerIdCita() {
        return recortado(campoCita.getText());
    }

    @Override
    public String obtenerDniPaciente() {
        return recortado(campoDni.getText());
    }

    @Override
    public Integer obtenerAtencion() {
        return comboAtencion.getValue();
    }

    @Override
    public Integer obtenerPuntualidad() {
        return comboPuntualidad.getValue();
    }

    @Override
    public Integer obtenerInstalaciones() {
        return comboInstalaciones.getValue();
    }

    @Override
    public Integer obtenerInformacion() {
        return comboInformacion.getValue();
    }

    @Override
    public String obtenerComentario() {
        String texto = areaComentario.getText();
        return texto == null ? "" : texto;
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
        campoCita.clear();
        comboAtencion.setValue(null);
        comboPuntualidad.setValue(null);
        comboInstalaciones.setValue(null);
        comboInformacion.setValue(null);
        areaComentario.clear();
    }

    private static String recortado(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
