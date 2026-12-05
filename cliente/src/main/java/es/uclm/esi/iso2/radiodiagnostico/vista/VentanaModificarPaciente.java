package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosModificacionPaciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import java.time.LocalDate;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

/** Vista de escritorio (JavaFX, D-008) del CdU23. No contiene lógica: todo lo decide el controlador. */
public class VentanaModificarPaciente extends GridPane implements VistaModificarPaciente {

    public static final String TITULO = "Radiodiagnóstico - CdU23: Modificar paciente";
    private static final DateTimeFormatter FORMATO_FECHA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);

    private final TextField campoDni = new TextField();
    private final Button botonBuscar = new Button("Buscar");
    private final TextField campoNombre = new TextField();
    private final TextField campoApellidos = new TextField();
    private final DatePicker campoFechaNacimiento = new DatePicker();
    private final TextField campoTelefono = new TextField();
    private final Button botonGuardar = new Button("Guardar cambios");

    public VentanaModificarPaciente() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDni.setId("campoDniModificar");
        botonBuscar.setId("botonBuscarPaciente");
        campoNombre.setId("campoNombreModificar");
        campoApellidos.setId("campoApellidosModificar");
        campoFechaNacimiento.setId("campoFechaModificar");
        campoTelefono.setId("campoTelefonoModificar");
        botonGuardar.setId("botonGuardarPaciente");

        campoDni.setPromptText("12345678Z");
        campoTelefono.setPromptText("Opcional, 9 dígitos");
        campoFechaNacimiento.setPromptText("dd/mm/aaaa");
        campoFechaNacimiento.setConverter(new ConversorFecha());

        addRow(0, new Label("DNI:"), campoDni, botonBuscar);
        addRow(1, new Label("Nombre:"), campoNombre);
        addRow(2, new Label("Apellidos:"), campoApellidos);
        addRow(3, new Label("Fecha de nacimiento:"), campoFechaNacimiento);
        addRow(4, new Label("Teléfono:"), campoTelefono);
        add(botonGuardar, 1, 5);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarBuscar(Runnable accion) {
        botonBuscar.setOnAction(evento -> accion.run());
    }

    public void alPulsarGuardar(Runnable accion) {
        botonGuardar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDni() {
        String dni = texto(campoDni.getText());
        return dni.isEmpty() ? null : dni;
    }

    @Override
    public DatosModificacionPaciente obtenerDatos() {
        String nombre = texto(campoNombre.getText());
        String apellidos = texto(campoApellidos.getText());
        String textoFecha = texto(campoFechaNacimiento.getEditor().getText());
        if (nombre.isEmpty() || apellidos.isEmpty() || textoFecha.isEmpty()) {
            return null;
        }
        LocalDate fechaNacimiento;
        try {
            fechaNacimiento = LocalDate.parse(textoFecha, FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
        return new DatosModificacionPaciente(nombre, apellidos, fechaNacimiento,
                texto(campoTelefono.getText()));
    }

    @Override
    public void mostrarPaciente(DatosPaciente paciente) {
        campoDni.setText(paciente.dni());
        campoNombre.setText(paciente.nombre());
        campoApellidos.setText(paciente.apellidos());
        campoFechaNacimiento.setValue(paciente.fechaNacimiento());
        campoFechaNacimiento.getEditor().setText(
                paciente.fechaNacimiento() == null ? "" : FORMATO_FECHA.format(paciente.fechaNacimiento()));
        campoTelefono.setText(paciente.telefono() == null ? "" : paciente.telefono());
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Paciente modificado", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo completar la operación", mensaje);
    }

    @Override
    public void limpiar() {
        campoDni.clear();
        campoNombre.clear();
        campoApellidos.clear();
        campoFechaNacimiento.setValue(null);
        campoFechaNacimiento.getEditor().clear();
        campoTelefono.clear();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    /** Muestra y lee las fechas como dd/mm/aaaa, sea cual sea el idioma del sistema. */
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
