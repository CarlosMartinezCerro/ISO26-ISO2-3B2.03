package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Vista de escritorio (JavaFX, D-008) del CdU33. No contiene lógica: todo lo decide el controlador. */
public class VentanaConfigurarParametros extends VBox implements VistaConfigurarParametros {

    /** Las mismas duraciones que admite el servidor (SU-4). */
    static final List<Integer> DURACIONES = List.of(10, 15, 20, 30, 60);

    /** «9:30» y «09:30»; STRICT para rechazar «24:00», como en el CdU26 (PX-8). */
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT);

    public static final String TITULO = "Radiodiagnóstico - CdU33: Configurar parámetros";

    private final TextField campoApertura = new TextField();
    private final TextField campoCierre = new TextField();
    private final ComboBox<Integer> campoDuracion = new ComboBox<>();
    private final Button botonGuardarHorario = new Button("Guardar horario");
    private final Button botonRestablecer = new Button("Restablecer");
    private final TableView<TipoPrueba> tablaTipos = new TableView<>();
    private final CheckBox campoDisponible = new CheckBox("Disponible");
    private final CheckBox campoSeguimiento = new CheckBox("Admite seguimiento");
    private final Button botonGuardarTipo = new Button("Guardar tipo");
    private final TextField campoNombre = new TextField();
    private final CheckBox campoSeguimientoNuevo = new CheckBox("Admite seguimiento");
    private final Button botonAlta = new Button("Dar de alta");

    public VentanaConfigurarParametros() {
        super(10);
        setPadding(new Insets(16));

        campoApertura.setId("campoApertura");
        campoCierre.setId("campoCierre");
        campoDuracion.setId("campoDuracion");
        botonGuardarHorario.setId("botonGuardarHorario");
        botonRestablecer.setId("botonRestablecer");
        tablaTipos.setId("tablaTipos");
        campoDisponible.setId("campoDisponible");
        campoSeguimiento.setId("campoSeguimiento");
        botonGuardarTipo.setId("botonGuardarTipo");
        campoNombre.setId("campoNombre");
        campoSeguimientoNuevo.setId("campoSeguimientoNuevo");
        botonAlta.setId("botonAlta");

        campoApertura.setPromptText("08:00");
        campoApertura.setPrefColumnCount(5);
        campoCierre.setPromptText("20:00");
        campoCierre.setPrefColumnCount(5);
        campoDuracion.getItems().setAll(DURACIONES);
        campoNombre.setPromptText("Nombre del tipo de prueba");
        campoNombre.setPrefColumnCount(20);

        tablaTipos.getColumns().add(columna("Tipo de prueba", TipoPrueba::nombre));
        tablaTipos.getColumns().add(columna("Admite seguimiento", tipo -> tipo.admiteSeguimiento() ? "Sí" : "No"));
        tablaTipos.getColumns().add(columna("Disponible", tipo -> tipo.disponible() ? "Sí" : "No"));
        tablaTipos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaTipos.setPrefHeight(200);
        // Al elegir un tipo, las casillas muestran sus valores actuales para cambiarlos.
        tablaTipos.getSelectionModel().selectedItemProperty().addListener((observable, anterior, tipo) -> {
            if (tipo != null) {
                campoDisponible.setSelected(tipo.disponible());
                campoSeguimiento.setSelected(tipo.admiteSeguimiento());
            }
        });

        HBox horario = new HBox(10, new Label("Apertura:"), campoApertura, new Label("Cierre:"), campoCierre,
                new Label("Duración de las citas (min):"), campoDuracion, botonGuardarHorario, botonRestablecer);
        HBox cambioTipo = new HBox(10, new Label("Tipo seleccionado:"), campoDisponible, campoSeguimiento,
                botonGuardarTipo);
        HBox altaTipo = new HBox(10, new Label("Nuevo tipo:"), campoNombre, campoSeguimientoNuevo, botonAlta);
        for (HBox fila : List.of(horario, cambioTipo, altaTipo)) {
            fila.setAlignment(Pos.CENTER_LEFT);
            // Que ninguna etiqueta ni botón se recorte aunque la ventana sea estrecha.
            fila.getChildren().forEach(nodo -> ((Region) nodo).setMinWidth(Region.USE_PREF_SIZE));
        }

        getChildren().addAll(new Label("Horario de citación"), horario, new Label("Catálogo de tipos de prueba"),
                tablaTipos, cambioTipo, altaTipo);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarGuardarHorario(Runnable accion) {
        botonGuardarHorario.setOnAction(evento -> accion.run());
    }

    public void alPulsarRestablecer(Runnable accion) {
        botonRestablecer.setOnAction(evento -> accion.run());
    }

    public void alPulsarGuardarTipo(Runnable accion) {
        botonGuardarTipo.setOnAction(evento -> accion.run());
    }

    public void alPulsarAlta(Runnable accion) {
        botonAlta.setOnAction(evento -> accion.run());
    }

    @Override
    public void mostrarParametros(HorarioCitacion horario, List<TipoPrueba> tiposPrueba) {
        campoApertura.setText(horario == null ? "" : horario.apertura().format(FORMATO_HORA));
        campoCierre.setText(horario == null ? "" : horario.cierre().format(FORMATO_HORA));
        campoDuracion.setValue(horario == null ? null : horario.duracionMinutos());
        tablaTipos.getItems().setAll(tiposPrueba);
    }

    @Override
    public DatosHorario obtenerHorario() {
        LocalTime apertura = hora(campoApertura.getText());
        LocalTime cierre = hora(campoCierre.getText());
        Integer duracion = campoDuracion.getValue();
        if (apertura == null || cierre == null || duracion == null) {
            return null;
        }
        return new DatosHorario(apertura, cierre, duracion);
    }

    @Override
    public DatosTipoPrueba obtenerNuevoTipo() {
        String nombre = campoNombre.getText().trim();
        return nombre.isEmpty() ? null : new DatosTipoPrueba(nombre, campoSeguimientoNuevo.isSelected(), null);
    }

    @Override
    public DatosTipoPrueba obtenerCambioTipo() {
        TipoPrueba tipo = tablaTipos.getSelectionModel().getSelectedItem();
        return tipo == null ? null
                : new DatosTipoPrueba(tipo.nombre(), campoSeguimiento.isSelected(), campoDisponible.isSelected());
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Parámetros guardados", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Configurar parámetros", mensaje);
    }

    /** La hora escrita, o null si está vacía o mal escrita. */
    private static LocalTime hora(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : LocalTime.parse(texto.trim(), FORMATO_HORA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static TableColumn<TipoPrueba, String> columna(String titulo, Function<TipoPrueba, String> valor) {
        TableColumn<TipoPrueba, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        return columna;
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
