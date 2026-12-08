package es.uclm.esi.iso2.radiodiagnostico.vista;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Vista de escritorio (JavaFX, D-008) del CdU32. No contiene lógica: todo lo decide el controlador. */
public class VentanaInformesOperativos extends VBox implements VistaInformesOperativos {

    public static final String TITULO = "Radiodiagnóstico - CdU32: Generar informes operativos";

    /** dd/mm/aaaa estricto: 31/02/2026 no es una fecha. */
    private static final DateTimeFormatter FORMATO_FECHA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/uuuu")
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);

    private final DatePicker campoDesde = new DatePicker();
    private final DatePicker campoHasta = new DatePicker();
    private final Button botonGenerar = new Button("Generar informe");
    private final Label etiquetaMensaje = new Label();
    private final TextArea areaInforme = new TextArea();

    public VentanaInformesOperativos() {
        setPadding(new Insets(16));
        setSpacing(10);

        campoDesde.setId("campoDesdeInforme");
        campoHasta.setId("campoHastaInforme");
        botonGenerar.setId("botonGenerarInforme");
        etiquetaMensaje.setId("etiquetaMensajeInforme");
        areaInforme.setId("areaInforme");

        for (DatePicker campo : new DatePicker[] {campoDesde, campoHasta}) {
            campo.setConverter(new ConversorFecha());
            campo.setPromptText("dd/mm/aaaa");
        }
        areaInforme.setEditable(false);
        areaInforme.setPrefRowCount(24);
        areaInforme.setPrefColumnCount(80);

        getChildren().addAll(
                new HBox(10, new Label("Desde:"), campoDesde, new Label("Hasta:"), campoHasta, botonGenerar),
                etiquetaMensaje,
                areaInforme);
    }

    /** El controlador se engancha aquí (la vista no lo conoce). */
    public void alPulsarGenerar(Runnable accion) {
        botonGenerar.setOnAction(evento -> accion.run());
    }

    @Override
    public LocalDate obtenerDesde() {
        return leer(campoDesde);
    }

    @Override
    public LocalDate obtenerHasta() {
        return leer(campoHasta);
    }

    @Override
    public void mostrarInforme(String texto, String mensaje) {
        areaInforme.setText(texto);
        etiquetaMensaje.setText(mensaje);
    }

    @Override
    public void limpiar() {
        areaInforme.setText("");
        etiquetaMensaje.setText("");
    }

    @Override
    public void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setTitle("No se pudo generar el informe");
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    /** Se lee el texto escrito y no el valor, que JavaFX solo actualiza al pulsar Intro o cambiar de campo. */
    private static LocalDate leer(DatePicker campo) {
        String texto = campo.getEditor().getText();
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static final class ConversorFecha extends StringConverter<LocalDate> {
        @Override
        public String toString(LocalDate fecha) {
            return fecha == null ? "" : FORMATO_FECHA.format(fecha);
        }

        @Override
        public LocalDate fromString(String texto) {
            if (texto == null || texto.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(texto.trim(), FORMATO_FECHA);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
    }
}
