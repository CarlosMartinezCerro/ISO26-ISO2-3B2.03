package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCitaPaciente;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Vista de escritorio (JavaFX, D-008) del CdU4. No contiene lógica: todo lo decide el controlador. */
public class VentanaCancelarCitaPaciente extends GridPane implements VistaCancelarCitaPaciente {

    public static final String TITULO = "Radiodiagnóstico - CdU4: Cancelar cita";

    private final TextField campoCita = new TextField();
    private final TextField campoDni = new TextField();
    private final TextArea campoMotivo = new TextArea();
    private final Button botonCancelar = new Button("Cancelar mi cita");

    public VentanaCancelarCitaPaciente() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoCita.setId("campoCitaPaciente");
        campoDni.setId("campoDniPaciente");
        campoMotivo.setId("campoMotivoPaciente");
        botonCancelar.setId("botonCancelarCitaPaciente");

        campoCita.setPromptText("CITA-SOL-001");
        campoDni.setPromptText("12345678Z");
        campoMotivo.setPromptText("Motivo de la cancelación (obligatorio)");
        campoMotivo.setPrefRowCount(3);
        campoMotivo.setWrapText(true);

        addRow(0, new Label("Código de la cita:"), campoCita);
        addRow(1, new Label("Su DNI:"), campoDni);
        addRow(2, new Label("Motivo:"), campoMotivo);
        add(botonCancelar, 1, 3);
    }

    /** El controlador se engancha aquí al botón (la vista no lo conoce). */
    public void alPulsarCancelar(Runnable accion) {
        botonCancelar.setOnAction(evento -> accion.run());
    }

    @Override
    public DatosCancelacionCitaPaciente obtenerDatos() {
        String idCita = texto(campoCita.getText());
        String dni = texto(campoDni.getText());
        String motivo = texto(campoMotivo.getText());
        if (idCita.isEmpty() || dni.isEmpty() || motivo.isEmpty()) {
            return null;
        }
        return new DatosCancelacionCitaPaciente(idCita, dni, motivo);
    }

    @Override
    public boolean confirmarCancelacion(String idCita) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que quiere cancelar su cita " + idCita + "? No se puede deshacer.",
                ButtonType.YES, ButtonType.NO);
        alerta.setTitle("Cancelar cita");
        alerta.setHeaderText(null);
        return alerta.showAndWait().filter(ButtonType.YES::equals).isPresent();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Cita cancelada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "No se pudo cancelar", mensaje);
    }

    @Override
    public void limpiar() {
        campoCita.clear();
        campoDni.clear();
        campoMotivo.clear();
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
}
