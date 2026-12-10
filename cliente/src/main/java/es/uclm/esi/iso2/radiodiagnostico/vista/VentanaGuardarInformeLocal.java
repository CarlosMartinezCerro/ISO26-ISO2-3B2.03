package es.uclm.esi.iso2.radiodiagnostico.vista;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Objects;
import java.util.function.Function;

import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

/**
 * Vista de escritorio (JavaFX, D-008) del CdU39 (D-0XX). No contiene lógica: todo lo
 * decide el controlador. Todos los campos están activos porque no se consulta al servidor.
 */
public class VentanaGuardarInformeLocal extends VBox implements VistaGuardarInformeLocal {

    public static final String TITULO = "Radiodiagnóstico - CdU39: Guardar informe local";
    static final String DESCRIPCION_FILTRO = "Informe (*.json)";
    // PX-8: STRICT (con uuuu) rechaza los días que no existen en lugar de corregirlos (29/02/2026 no es 28/02).
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final TextField campoDniMedico = new TextField();
    private final TextField campoDniPaciente = new TextField();
    private final TextField campoEspecialidad = new TextField();
    private final TextField campoMotivoConsulta = new TextField();
    private final TextArea campoAntecedentes = crearArea();
    private final TextArea campoHistorialEspecialidad = crearArea();
    private final TextArea campoConsultaActual = crearArea();
    private final TextArea campoDiagnostico = crearArea();
    private final TextArea campoPruebas = crearArea();
    private final TextArea campoTratamiento = crearArea();
    private final TextArea campoAnamnesis = crearArea();
    private final DatePicker campoFecha = new DatePicker(LocalDate.now());
    private final ConversorFecha conversor = new ConversorFecha();
    private final Button botonGuardar = new Button("Guardar en fichero…");

    /** Abre el diálogo de guardado; las pruebas lo sustituyen para no abrir el FileChooser. */
    private Function<String, File> selectorDestino = this::abrirSelector;

    public VentanaGuardarInformeLocal() {
        setSpacing(10);
        setPadding(new Insets(16));

        GridPane formulario = new GridPane();
        formulario.setHgap(10);
        formulario.setVgap(8);

        campoDniMedico.setId("campoDniMedico");
        campoDniPaciente.setId("campoDniPaciente");
        campoEspecialidad.setId("campoEspecialidad");
        campoMotivoConsulta.setId("campoMotivoConsulta");
        campoAntecedentes.setId("campoAntecedentes");
        campoHistorialEspecialidad.setId("campoHistorialEspecialidad");
        campoConsultaActual.setId("campoConsultaActual");
        campoDiagnostico.setId("campoDiagnostico");
        campoPruebas.setId("campoPruebas");
        campoTratamiento.setId("campoTratamiento");
        campoAnamnesis.setId("campoAnamnesis");
        campoFecha.setId("campoFecha");
        botonGuardar.setId("botonGuardarInformeLocal");

        campoDniMedico.setPromptText("DNI del médico");
        campoDniPaciente.setPromptText("DNI del paciente");
        campoEspecialidad.setPromptText("Especialidad");
        campoMotivoConsulta.setPromptText("Motivo de consulta");
        campoFecha.setPromptText("dd/mm/aaaa");
        campoFecha.setConverter(conversor);
        campoFecha.getEditor().textProperty().addListener((propiedad, antes, ahora) -> reponerTextoNoValido(ahora));

        int fila = 0;
        agregarCampo(formulario, fila++, "DNI del médico:", campoDniMedico);
        agregarCampo(formulario, fila++, "DNI del paciente:", campoDniPaciente);
        agregarCampo(formulario, fila++, "Especialidad:", campoEspecialidad);
        agregarCampo(formulario, fila++, "Motivo de consulta:", campoMotivoConsulta);
        agregarCampo(formulario, fila++, "Antecedentes:", campoAntecedentes);
        agregarCampo(formulario, fila++, "Historial de la especialidad:", campoHistorialEspecialidad);
        agregarCampo(formulario, fila++, "Consulta actual:", campoConsultaActual);
        agregarCampo(formulario, fila++, "Diagnóstico:", campoDiagnostico);
        agregarCampo(formulario, fila++, "Pruebas:", campoPruebas);
        agregarCampo(formulario, fila++, "Tratamiento:", campoTratamiento);
        agregarCampo(formulario, fila++, "Anamnesis:", campoAnamnesis);
        agregarCampo(formulario, fila++, "Fecha:", campoFecha);
        formulario.add(botonGuardar, 1, fila + 1);
        botonGuardar.setDefaultButton(true);

        ScrollPane desplazamiento = new ScrollPane(formulario);
        desplazamiento.setFitToWidth(true);
        VBox.setVgrow(desplazamiento, Priority.ALWAYS);
        getChildren().add(desplazamiento);
    }

    public void alPulsarGuardar(Runnable accion) {
        botonGuardar.setOnAction(evento -> accion.run());
    }

    /** Para las pruebas: sustituye el diálogo por una función que devuelve el fichero elegido (o null). */
    void usarSelectorDestino(Function<String, File> selector) {
        selectorDestino = Objects.requireNonNull(selector, "El selector es obligatorio");
    }

    @Override
    public DatosCreacionInforme obtenerDatos() {
        return new DatosCreacionInforme(
                campoDniMedico.getText(),
                campoDniPaciente.getText(),
                campoEspecialidad.getText(),
                campoMotivoConsulta.getText(),
                campoConsultaActual.getText(),
                campoDiagnostico.getText(),
                campoPruebas.getText(),
                campoTratamiento.getText(),
                false,
                obtenerFecha(),
                campoAnamnesis.getText(),
                campoAntecedentes.getText(),
                campoHistorialEspecialidad.getText());
    }

    @Override
    public String obtenerTextoFecha() {
        return campoFecha.getEditor().getText();
    }

    @Override
    public Path elegirDestino(String nombreSugerido) {
        return rutaElegida(selectorDestino.apply(nombreSugerido));
    }

    /** Separado del diálogo para poder probarlo sin abrir el selector de ficheros. */
    static Path rutaElegida(File fichero) {
        // PX-6: si la ruta no es válida, toPath lanza InvalidPathException y la trata el controlador.
        return fichero == null ? null : fichero.toPath();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Informe guardado", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo guardar el informe", mensaje);
    }

    @Override
    public void limpiar() {
        campoDniMedico.clear();
        campoDniPaciente.clear();
        campoEspecialidad.clear();
        campoMotivoConsulta.clear();
        campoAntecedentes.clear();
        campoHistorialEspecialidad.clear();
        campoConsultaActual.clear();
        campoDiagnostico.clear();
        campoPruebas.clear();
        campoTratamiento.clear();
        campoAnamnesis.clear();
        // PX-9: setValue no repinta el campo si el valor ya era hoy y el texto no se había confirmado.
        LocalDate hoy = LocalDate.now();
        campoFecha.setValue(hoy);
        campoFecha.getEditor().setText(FORMATO_FECHA.format(hoy));
        campoDniMedico.requestFocus();
    }

    private File abrirSelector(String nombreSugerido) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar informe local");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter(DESCRIPCION_FILTRO, "*.json"));
        selector.setInitialFileName(nombreSugerido);
        File carpetaPersonal = new File(System.getProperty("user.home", "."));
        if (carpetaPersonal.isDirectory()) {
            selector.setInitialDirectory(carpetaPersonal);
        }
        return selector.showSaveDialog(getScene() == null ? null : getScene().getWindow());
    }

    private LocalDate obtenerFecha() {
        String texto = campoFecha.getEditor().getText().trim();
        if (texto.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto, FORMATO_FECHA);
        } catch (DateTimeParseException excepcion) {
            return null;
        }
    }

    private static TextArea crearArea() {
        TextArea area = new TextArea();
        area.setWrapText(true);
        area.setPrefRowCount(2);
        return area;
    }

    private static void agregarCampo(GridPane formulario, int fila, String etiqueta, Control campo) {
        formulario.add(new Label(etiqueta), 0, fila);
        formulario.add(campo, 1, fila);
        GridPane.setFillWidth(campo, true);
        GridPane.setHgrow(campo, Priority.ALWAYS);
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    /**
     * PX-10: al confirmar un texto que no es una fecha, el valor queda null y el skin de JavaFX vacía el
     * campo sin consultar el conversor. Aquí se repone lo escrito en ese mismo evento, para que el
     * controlador pueda avisar de que la fecha está mal escrita (A2) y el médico no pierda lo que escribió.
     */
    private void reponerTextoNoValido(String ahora) {
        String pendiente = conversor.textoNoValido;
        if (ahora.isEmpty() && pendiente != null && campoFecha.getValue() == null) {
            campoFecha.getEditor().setText(pendiente);
        }
    }

    /** JavaFX lo usa al confirmar el campo de fecha (por ejemplo, al perder el foco al pulsar el botón). */
    private static final class ConversorFecha extends StringConverter<LocalDate> {

        /** El último texto no válido confirmado; solo vale durante el evento que lo confirmó (PX-10). */
        private String textoNoValido;

        @Override
        public String toString(LocalDate fecha) {
            return fecha == null ? "" : FORMATO_FECHA.format(fecha);
        }

        @Override
        public LocalDate fromString(String texto) {
            textoNoValido = null;
            if (texto == null || texto.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(texto.trim(), FORMATO_FECHA);
            } catch (DateTimeParseException excepcion) {
                textoNoValido = texto;
                Platform.runLater(() -> textoNoValido = null);
                return null;
            }
        }
    }
}
