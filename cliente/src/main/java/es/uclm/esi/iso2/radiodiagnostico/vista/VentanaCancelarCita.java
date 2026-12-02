package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.DatosCancelacionCita;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Vista de escritorio (JavaFX, D-008) del CdU27. No contiene lógica: todo lo decide el controlador. */
public class VentanaCancelarCita extends GridPane implements VistaCancelarCita {

    public static final String TITULO = "Radiodiagnóstico - CdU27: Cancelar cita solicitada";

    private final TextField campoCita = new TextField();
    private final TextArea campoMotivo = new TextArea();
    private final Button botonCancelar = new Button("Cancelar cita");

    public VentanaCancelarCita() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoCita.setId("campoCitaCancelar");
        campoMotivo.setId("campoMotivo");
        botonCancelar.setId("botonCancelarCita");

        campoCita.setPromptText("CITA-SOL-001");
        campoMotivo.setPromptText("Motivo de la cancelación (obligatorio)");
        campoMotivo.setPrefRowCount(3);
        campoMotivo.setWrapText(true);

        addRow(0, new Label("Código de la cita:"), campoCita);
        addRow(1, new Label("Motivo:"), campoMotivo);
        add(botonCancelar, 1, 2);
    }

    /** El controlador se engancha aquí al botón (la vista no lo conoce). */
    public void alPulsarCancelar(Runnable accion) {
        botonCancelar.setOnAction(evento -> accion.run());
    }

    @Override
    public DatosCancelacionCita obtenerDatos() {
        String idCita = texto(campoCita.getText());
        String motivo = texto(campoMotivo.getText());
        if (idCita.isEmpty() || motivo.isEmpty()) {
            return null;
        }
        return new DatosCancelacionCita(idCita, motivo);
    }

    @Override
    public boolean confirmarCancelacion(String idCita) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Seguro que quiere cancelar la cita " + idCita + "? No se puede deshacer.",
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
