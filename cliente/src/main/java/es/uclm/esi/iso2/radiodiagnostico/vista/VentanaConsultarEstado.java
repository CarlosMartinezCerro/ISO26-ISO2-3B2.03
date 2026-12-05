package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudMedico;
import java.time.LocalDate;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Vista de escritorio (JavaFX, D-008) del CdU14. No contiene lógica: todo lo decide el controlador. */
public class VentanaConsultarEstado extends VBox implements VistaConsultarEstado, VistaGestionarSolicitudes {

    /** Opción del filtro que equivale a no filtrar por estado. */
    static final String TODOS = "Todos";

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    /** El mismo formato que el CdU26: STRICT para rechazar fechas imposibles (31/02) y con la era actual fijada. */
    private static final DateTimeFormatter FORMATO_DIA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);

    public static final String TITULO = "Radiodiagnóstico - CdU14: Consultar estado de solicitudes y agenda";

    private final TextField campoMedico = new TextField();
    private final ComboBox<String> campoEstado = new ComboBox<>();
    private final Button botonSolicitudes = new Button("Consultar solicitudes");
    private final TableView<SolicitudMedico> tablaSolicitudes = new TableView<>();
    private final Button botonCancelarSolicitud = new Button("Cancelar solicitud seleccionada");
    private final DatePicker campoDesde = new DatePicker();
    private final DatePicker campoHasta = new DatePicker();
    private final Button botonAgenda = new Button("Consultar agenda");
    private final TableView<CitaPaciente> tablaAgenda = new TableView<>();
    private Runnable accionCancelar = () -> { };
    private Runnable accionActualizarSolicitudes = () -> { };

    public VentanaConsultarEstado() {
        super(10);
        setPadding(new Insets(16));

        campoMedico.setId("campoMedico");
        campoEstado.setId("campoEstado");
        botonSolicitudes.setId("botonSolicitudes");
        tablaSolicitudes.setId("tablaSolicitudes");
        botonCancelarSolicitud.setId("botonCancelarSolicitud");
        campoDesde.setId("campoDesde");
        campoHasta.setId("campoHasta");
        botonAgenda.setId("botonAgenda");
        tablaAgenda.setId("tablaAgenda");

        tablaSolicitudes.getColumns().add(columna("Solicitud", SolicitudMedico::id));
        tablaSolicitudes.getColumns().add(columna("Origen", SolicitudMedico::origen));
        tablaSolicitudes.getColumns().add(columna("Paciente", SolicitudMedico::dniPaciente));
        tablaSolicitudes.getColumns().add(columna("Tipo de prueba", SolicitudMedico::tipoPrueba));
        tablaSolicitudes.getColumns().add(columna("Prioridad", SolicitudMedico::prioridad));
        tablaSolicitudes.getColumns().add(columna("Fecha prevista", solicitud -> solicitud.fechaPrevista() == null
                ? "" : FORMATO_DIA.format(solicitud.fechaPrevista())));
        tablaSolicitudes.getColumns().add(columna("Estado", SolicitudMedico::estado));
        tablaSolicitudes.getSelectionModel().selectedItemProperty().addListener((observable, anterior, seleccionada) ->
                botonCancelarSolicitud.setDisable(seleccionada == null
                        || !"PENDIENTE".equals(seleccionada.estado())));
        botonCancelarSolicitud.setDisable(true);
        botonCancelarSolicitud.setOnAction(evento -> accionCancelar.run());
        tablaSolicitudes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaSolicitudes.setPrefHeight(200);

        tablaAgenda.getColumns().add(columna("Fecha", cita -> cita.fechaHora().format(FORMATO_FECHA_HORA)));
        tablaAgenda.getColumns().add(columna("Sala", CitaPaciente::sala));
        tablaAgenda.getColumns().add(columna("Tipo de prueba", CitaPaciente::tipoPrueba));
        tablaAgenda.getColumns().add(columna("Paciente", CitaPaciente::dniPaciente));
        tablaAgenda.getColumns().add(columna("Estado", CitaPaciente::estado));
        tablaAgenda.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaAgenda.setPrefHeight(200);

        campoMedico.setPromptText("00000001R");
        campoMedico.setPrefColumnCount(12);
        campoMedico.setOnAction(evento -> botonSolicitudes.fire());
        campoEstado.getItems().setAll(TODOS, "PENDIENTE", "CITADA", "CANCELADA");
        campoEstado.setValue(TODOS);
        for (DatePicker campo : List.of(campoDesde, campoHasta)) {
            campo.setConverter(new ConversorFecha());
            campo.setPromptText("dd/mm/aaaa");
        }

        HBox solicitudes = new HBox(10, new Label("DNI del médico:"), campoMedico,
                new Label("Estado:"), campoEstado, botonSolicitudes);
        HBox agenda = new HBox(10, new Label("Desde:"), campoDesde, new Label("Hasta:"), campoHasta, botonAgenda);
        agenda.setPadding(new Insets(10, 0, 0, 0));
        for (HBox fila : List.of(solicitudes, agenda)) {
            fila.setAlignment(Pos.CENTER_LEFT);
            // Que ninguna etiqueta ni botón se recorte aunque la ventana sea estrecha.
            fila.getChildren().forEach(nodo -> ((Region) nodo).setMinWidth(Region.USE_PREF_SIZE));
        }

        getChildren().addAll(solicitudes, tablaSolicitudes, botonCancelarSolicitud, agenda, tablaAgenda);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarSolicitudes(Runnable accion) {
        botonSolicitudes.setOnAction(evento -> accion.run());
    }

    public void alPulsarAgenda(Runnable accion) {
        botonAgenda.setOnAction(evento -> accion.run());
    }

    public void alPulsarCancelarSolicitud(Runnable accion) {
        accionCancelar = accion;
    }

    public SolicitudMedico solicitudSeleccionada() {
        return tablaSolicitudes.getSelectionModel().getSelectedItem();
    }

    public void alActualizarSolicitudes(Runnable accion) {
        accionActualizarSolicitudes = accion;
    }

    @Override
    public String obtenerDniMedico() {
        return campoMedico.getText().trim();
    }

    @Override
    public String obtenerEstado() {
        String estado = campoEstado.getValue();
        return estado == null || TODOS.equals(estado) ? null : estado;
    }

    @Override
    public void mostrarSolicitudes(List<SolicitudMedico> solicitudes) {
        tablaSolicitudes.getItems().setAll(solicitudes);
    }

    @Override
    public LocalDate obtenerDesde() {
        return fechaEscrita(campoDesde);
    }

    @Override
    public LocalDate obtenerHasta() {
        return fechaEscrita(campoHasta);
    }

    @Override
    public void mostrarAgenda(List<CitaPaciente> citas) {
        tablaAgenda.getItems().setAll(citas);
    }

    /**
     * Fecha del selector, también si se ha escrito a mano y no se ha pulsado Intro.
     * El {@link ConversorFecha} devuelve null si el texto no es una fecha: no lanza excepciones.
     */
    private static LocalDate fechaEscrita(DatePicker campo) {
        String texto = campo.getEditor().getText();
        if (texto != null && !texto.isBlank()) {
            return campo.getConverter().fromString(texto.trim());
        }
        return campo.getValue();
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Consultar estado y agenda", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Consultar estado y agenda", mensaje);
    }

    @Override
    public boolean confirmarCancelacion(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.YES, ButtonType.NO);
        alerta.setTitle("Cancelar solicitud");
        alerta.setHeaderText(null);
        return alerta.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    @Override
    public void mostrarResultado(String mensaje) {
        mostrarMensaje(mensaje);
    }

    @Override
    public void actualizarSolicitudes() {
        accionActualizarSolicitudes.run();
    }

    @Override
    public void establecerCancelacionEnCurso(boolean enCurso) {
        SolicitudMedico seleccionada = solicitudSeleccionada();
        botonCancelarSolicitud.setDisable(enCurso || seleccionada == null
                || !"PENDIENTE".equals(seleccionada.estado()));
    }

    private static <T> TableColumn<T, String> columna(String titulo, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        return columna;
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    /** Conversor del selector: dd/MM/yyyy estricto, sin depender del idioma del sistema (como el CdU26). */
    private static final class ConversorFecha extends StringConverter<LocalDate> {
        @Override
        public String toString(LocalDate fecha) {
            return fecha == null ? "" : FORMATO_DIA.format(fecha);
        }

        @Override
        public LocalDate fromString(String texto) {
            if (texto == null || texto.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(texto.trim(), FORMATO_DIA);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
    }
}
