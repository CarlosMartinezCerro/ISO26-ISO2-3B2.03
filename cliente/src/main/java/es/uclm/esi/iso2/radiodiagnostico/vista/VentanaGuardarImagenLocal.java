package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosImagen;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

/**
 * Vista de escritorio (JavaFX, D-008) del CdU40. Tiene los mismos campos que la del CdU17 y, en vez de enviar
 * la imagen al servidor, la guarda en un fichero. No contiene lógica: todo lo decide el controlador.
 */
public class VentanaGuardarImagenLocal extends GridPane implements VistaGuardarImagenLocal {

    public static final String TITULO = "Radiodiagnóstico - CdU40: Guardar imagen local";
    static final String SIN_FICHERO = "Ningún fichero seleccionado";
    static final String DESCRIPCION_FILTRO = "Imagen guardada en local (*.json)";

    private final TextField campoInforme = new TextField();
    private final TextField campoPaciente = new TextField();
    private final TextField campoMedico = new TextField();
    private final ComboBox<String> comboTipoPrueba = new ComboBox<>();
    private final Label etiquetaFichero = new Label(SIN_FICHERO);
    private final Button botonSeleccionar = new Button("Seleccionar imagen...");
    private final Button botonGuardar = new Button("Guardar en fichero...");
    private Path ficheroSeleccionado;

    /** Abre el diálogo para elegir la imagen; las pruebas lo sustituyen para no abrir el FileChooser. */
    private UnaryOperator<File> selectorImagen = sinUso -> abrirSelectorImagen();
    /** Abre el diálogo de guardado; las pruebas lo sustituyen para no abrir el FileChooser. */
    private Function<String, File> selectorDestino = this::abrirSelectorDestino;

    public VentanaGuardarImagenLocal() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoInforme.setId("campoInformeLocal");
        campoPaciente.setId("campoPacienteLocal");
        campoMedico.setId("campoMedicoLocal");
        comboTipoPrueba.setId("comboTipoPruebaLocal");
        etiquetaFichero.setId("etiquetaFicheroLocal");
        botonSeleccionar.setId("botonSeleccionarLocal");
        botonGuardar.setId("botonGuardarImagenLocal");

        campoInforme.setPromptText("INF-001");
        campoPaciente.setPromptText("12345678Z");
        campoMedico.setPromptText("MED-001");
        comboTipoPrueba.getItems().addAll(
                "Radiografía", "Ecografía", "Mamografía", "TAC", "Resonancia magnética");
        comboTipoPrueba.getSelectionModel().selectFirst();

        addRow(0, new Label("Informe:"), campoInforme);
        addRow(1, new Label("DNI paciente:"), campoPaciente);
        addRow(2, new Label("Médico:"), campoMedico);
        addRow(3, new Label("Tipo de prueba:"), comboTipoPrueba);
        addRow(4, botonSeleccionar, etiquetaFichero);
        add(botonGuardar, 1, 5);

        botonSeleccionar.setOnAction(evento -> {
            File fichero = selectorImagen.apply(null);
            if (fichero != null) {
                seleccionarFichero(fichero.toPath());
            }
        });
    }

    /** El controlador se engancha aquí al botón (la vista no lo conoce). */
    public void alPulsarGuardar(Runnable accion) {
        botonGuardar.setOnAction(evento -> accion.run());
    }

    /** Para las pruebas: sustituye los diálogos de ficheros. */
    void usarSelectores(UnaryOperator<File> imagen, Function<String, File> destino) {
        selectorImagen = Objects.requireNonNull(imagen);
        selectorDestino = Objects.requireNonNull(destino);
    }

    /** Separado del diálogo para poder probarlo sin abrir el selector de ficheros. */
    void seleccionarFichero(Path fichero) {
        ficheroSeleccionado = fichero;
        etiquetaFichero.setText(fichero.getFileName().toString());
    }

    @Override
    public DatosImagen obtenerDatos() {
        String nombre = null;
        byte[] contenido = null;
        if (ficheroSeleccionado != null) {
            nombre = ficheroSeleccionado.getFileName().toString();
            try {
                contenido = Files.readAllBytes(ficheroSeleccionado);
            } catch (IOException | SecurityException e) {
                contenido = null;
            }
        }
        return new DatosImagen(campoInforme.getText(), campoPaciente.getText(), campoMedico.getText(),
                comboTipoPrueba.getValue(), nombre, contenido);
    }

    @Override
    public Path elegirDestino(String nombreSugerido) {
        File destino = selectorDestino.apply(nombreSugerido);
        return destino == null ? null : destino.toPath();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Imagen guardada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo guardar la imagen", mensaje);
    }

    @Override
    public void limpiar() {
        campoInforme.clear();
        campoPaciente.clear();
        campoMedico.clear();
        comboTipoPrueba.getSelectionModel().selectFirst();
        ficheroSeleccionado = null;
        etiquetaFichero.setText(SIN_FICHERO);
        campoInforme.requestFocus();
    }

    private File abrirSelectorImagen() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Seleccionar imagen médica");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Imágenes médicas (*.dcm, *.png, *.jpg, *.jpeg)", "*.dcm", "*.png", "*.jpg", "*.jpeg"));
        return selector.showOpenDialog(getScene() == null ? null : getScene().getWindow());
    }

    private File abrirSelectorDestino(String nombreSugerido) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar imagen en local");
        selector.setInitialFileName(nombreSugerido);
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter(DESCRIPCION_FILTRO, "*.json"));
        return selector.showSaveDialog(getScene() == null ? null : getScene().getWindow());
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
