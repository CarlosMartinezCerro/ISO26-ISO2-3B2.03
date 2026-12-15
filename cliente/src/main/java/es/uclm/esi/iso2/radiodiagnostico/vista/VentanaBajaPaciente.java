package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.paciente.DatosPaciente;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Vista JavaFX del caso de uso de baja de paciente. */
public class VentanaBajaPaciente extends GridPane implements VistaBajaPaciente {

    public static final String TITULO = "Radiodiagnóstico - CU24: Dar de baja paciente";
    private static final DateTimeFormatter FORMATO_FECHA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);

    private final TextField campoDniBaja = new TextField();
    private final Button botonBuscar = new Button("Buscar");
    private final TextField campoDniPaciente = new TextField();
    private final TextField campoNombre = new TextField();
    private final TextField campoApellidos = new TextField();
    private final TextField campoFechaNacimiento = new TextField();
    private final TextField campoTelefono = new TextField();
    private final Button botonDarDeBaja = new Button("Dar de baja");

    private String dniPacienteMostrado;
    private boolean pacienteMostrado;

    public VentanaBajaPaciente() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDniBaja.setId("campoDniBaja");
        botonBuscar.setId("botonBuscarPacienteBaja");
        campoDniPaciente.setId("campoDniPacienteBaja");
        campoNombre.setId("campoNombrePacienteBaja");
        campoApellidos.setId("campoApellidosPacienteBaja");
        campoFechaNacimiento.setId("campoFechaPacienteBaja");
        campoTelefono.setId("campoTelefonoPacienteBaja");
        botonDarDeBaja.setId("botonDarDeBaja");

        campoDniBaja.setPromptText("12345678Z");
        campoDniPaciente.setEditable(false);
        campoNombre.setEditable(false);
        campoApellidos.setEditable(false);
        campoFechaNacimiento.setEditable(false);
        campoTelefono.setEditable(false);
        botonDarDeBaja.setDisable(true);
        campoDniBaja.textProperty().addListener((observable, anterior, nuevo) -> {
            if (pacienteMostrado && (nuevo == null
                    || !nuevo.trim().equalsIgnoreCase(dniPacienteMostrado))) {
                pacienteMostrado = false;
                botonDarDeBaja.setDisable(true);
            }
        });

        addRow(0, new Label("DNI:"), campoDniBaja, botonBuscar);
        add(new Label("Datos del paciente (solo lectura)"), 0, 1, 3, 1);
        addRow(2, new Label("DNI:"), campoDniPaciente);
        addRow(3, new Label("Nombre:"), campoNombre);
        addRow(4, new Label("Apellidos:"), campoApellidos);
        addRow(5, new Label("Fecha de nacimiento:"), campoFechaNacimiento);
        addRow(6, new Label("Teléfono:"), campoTelefono);
        add(botonDarDeBaja, 1, 7);
    }

    public void alPulsarBuscar(Runnable accion) {
        botonBuscar.setOnAction(evento -> accion.run());
    }

    public void alPulsarDarDeBaja(Runnable accion) {
        botonDarDeBaja.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDni() {
        String dni = campoDniBaja.getText();
        if (dni == null || dni.trim().isEmpty()) {
            return null;
        }
        return dni.trim();
    }

    @Override
    public void mostrarPaciente(DatosPaciente paciente) {
        dniPacienteMostrado = paciente.dni();
        pacienteMostrado = true;
        campoDniPaciente.setText(paciente.dni());
        campoNombre.setText(paciente.nombre());
        campoApellidos.setText(paciente.apellidos());
        campoFechaNacimiento.setText(paciente.fechaNacimiento() == null
                ? "" : FORMATO_FECHA.format(paciente.fechaNacimiento()));
        campoTelefono.setText(paciente.telefono() == null ? "" : paciente.telefono());
        botonDarDeBaja.setDisable(false);
    }

    @Override
    public void limpiarPaciente() {
        dniPacienteMostrado = null;
        pacienteMostrado = false;
        campoDniPaciente.clear();
        campoNombre.clear();
        campoApellidos.clear();
        campoFechaNacimiento.clear();
        campoTelefono.clear();
        botonDarDeBaja.setDisable(true);
    }

    @Override
    public void limpiar() {
        limpiarPaciente();
        campoDniBaja.clear();
    }

    @Override
    public boolean confirmarBaja(DatosPaciente paciente) {
        ButtonType confirmar = new ButtonType("Confirmar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Está seguro de que desea dar de baja al paciente con DNI " + paciente.dni() + "?");
        alerta.setTitle("Confirmar baja de paciente");
        alerta.setHeaderText(null);
        alerta.getButtonTypes().setAll(confirmar, cancelar);
        return alerta.showAndWait().filter(confirmar::equals).isPresent();
    }

    @Override
    public void establecerEnviando(boolean enviando) {
        campoDniBaja.setDisable(enviando);
        botonBuscar.setDisable(enviando);
        campoDniPaciente.setDisable(enviando);
        campoNombre.setDisable(enviando);
        campoApellidos.setDisable(enviando);
        campoFechaNacimiento.setDisable(enviando);
        campoTelefono.setDisable(enviando);
        botonDarDeBaja.setDisable(enviando || !pacienteMostrado);
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Paciente dado de baja", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo completar la operación", mensaje);
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
