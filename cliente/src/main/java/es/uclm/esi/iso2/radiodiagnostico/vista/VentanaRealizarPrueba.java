package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import java.time.format.DateTimeFormatter;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Interfaz JavaFX para que el médico consulte una cita y registre su realización. */
public class VentanaRealizarPrueba extends GridPane implements VistaRealizarPrueba {
    public static final String TITULO = "Radiodiagnóstico - CdU20: Registrar realización de prueba";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final TextField campoIdCita = new TextField();
    private final TextArea campoIncidencias = new TextArea();
    private final Button botonBuscar = new Button("Buscar cita");
    private final Button botonRegistrar = new Button("Registrar realización");
    private final Label datosCita = new Label("Busque una cita para comprobar sus datos.");
    private final Label mensaje = new Label();
    private boolean citaRealizada;

    public VentanaRealizarPrueba() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);
        campoIdCita.setId("campoIdCita");
        campoIncidencias.setId("campoIncidencias");
        botonBuscar.setId("botonBuscarCita");
        botonRegistrar.setId("botonRegistrarRealizacion");
        mensaje.setId("mensajeRealizacion");
        campoIdCita.setPromptText("Identificador de la cita");
        campoIncidencias.setPromptText("Incidencias (opcional)");
        campoIncidencias.setPrefRowCount(3);
        botonRegistrar.setDisable(true);
        addRow(0, new Label("Cita:"), campoIdCita, botonBuscar);
        add(datosCita, 0, 1, 3, 1);
        addRow(2, new Label("Incidencias:"), campoIncidencias);
        add(botonRegistrar, 1, 3);
        add(mensaje, 0, 4, 3, 1);
    }

    public void alPulsarBuscar(Runnable accion) {
        botonBuscar.setOnAction(event -> accion.run());
    }

    public void alPulsarRegistrar(Runnable accion) {
        botonRegistrar.setOnAction(event -> accion.run());
    }

    @Override
    public String obtenerIdCita() {
        return campoIdCita.getText();
    }

    @Override
    public String obtenerIncidencias() {
        String texto = campoIncidencias.getText();
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    @Override
    public void mostrarCita(CitaPaciente cita) {
        datosCita.setText("Paciente: " + cita.dniPaciente() + " · Prueba: " + cita.tipoPrueba()
                + " · Fecha: " + cita.fechaHora().format(FORMATO_FECHA) + " · Sala: " + cita.sala()
                + " · Estado: " + cita.estado());
        citaRealizada = "REALIZADA".equals(cita.estado());
        botonRegistrar.setDisable(citaRealizada);
        mensaje.setText("");
    }

    @Override
    public void mostrarExito(String texto) {
        mensaje.setText(texto);
    }

    @Override
    public void mostrarError(String texto) {
        mensaje.setText(texto);
    }

    @Override
    public void setEnvioEnCurso(boolean enCurso) {
        botonRegistrar.setDisable(enCurso || citaRealizada);
        botonBuscar.setDisable(enCurso);
    }
}
