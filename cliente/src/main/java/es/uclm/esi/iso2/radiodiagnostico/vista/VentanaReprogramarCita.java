package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.cita.CitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.DatosReprogramacionCita;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.CanalNotificacion;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.function.Function;
import javafx.util.StringConverter;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/** Vista de escritorio (JavaFX, D-008) del CdU26. No contiene lógica: todo lo decide el controlador. */
public class VentanaReprogramarCita extends BorderPane implements VistaReprogramarCita {

    /**
     * Admite la hora con uno o dos dígitos: "9:30" y "09:30". STRICT para rechazar "24:00",
     * que con el resolvedor por defecto se leería como las 00:00 del mismo día (PX-8).
     */
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    /** STRICT para rechazar fechas imposibles (31/02, PX-1); con yyyy exige una era y se fija la actual. */
    private static final DateTimeFormatter FORMATO_DIA = new DateTimeFormatterBuilder()
            .appendPattern("dd/MM/yyyy")
            .parseDefaulting(ChronoField.ERA, IsoEra.CE.getValue())
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT);

    public static final String TITULO = "Radiodiagnóstico - CdU26: Reprogramar cita";

    private final TextField campoBusqueda = new TextField();
    private final Button botonBuscar = new Button("Buscar");
    private final TableView<CitaPaciente> tablaCitas = new TableView<>();
    private final DatePicker campoFecha = new DatePicker();
    private final TextField campoHora = new TextField();
    private final TextField campoMotivo = new TextField();
    private final ComboBox<CanalNotificacion> campoCanal = new ComboBox<>();
    private final Button botonReprogramar = new Button("Reprogramar");

    public VentanaReprogramarCita() {
        setPadding(new Insets(16));

        campoBusqueda.setId("campoBusqueda");
        botonBuscar.setId("botonBuscar");
        tablaCitas.setId("tablaCitas");
        campoFecha.setId("campoFecha");
        campoHora.setId("campoHora");
        campoMotivo.setId("campoMotivo");
        campoCanal.setId("campoCanal");
        botonReprogramar.setId("botonReprogramar");

        tablaCitas.getColumns().add(columna("Cita", CitaPaciente::id));
        tablaCitas.getColumns().add(columna("Paciente", CitaPaciente::dniPaciente));
        tablaCitas.getColumns().add(columna("Tipo de prueba", CitaPaciente::tipoPrueba));
        tablaCitas.getColumns().add(columna("Fecha", cita -> cita.fechaHora().format(FORMATO_FECHA)));
        tablaCitas.getColumns().add(columna("Sala", CitaPaciente::sala));
        tablaCitas.getColumns().add(columna("Estado", CitaPaciente::estado));
        tablaCitas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaCitas.setPrefHeight(260);

        campoBusqueda.setPromptText("CITA-SOL-001 o 12345678Z");
        campoBusqueda.setPrefColumnCount(20);
        campoBusqueda.setOnAction(evento -> botonBuscar.fire());
        campoFecha.setConverter(new ConversorFecha());
        campoFecha.setPromptText("dd/mm/aaaa");
        campoHora.setPromptText("09:30");
        campoHora.setPrefColumnCount(5);
        campoMotivo.setPromptText("Motivo del cambio");
        campoMotivo.setPrefColumnCount(20);
        campoCanal.getItems().setAll(CanalNotificacion.values());
        campoCanal.setPromptText("Seleccione el canal");
        campoCanal.setConverter(new StringConverter<>() {
            @Override
            public String toString(CanalNotificacion canal) {
                return canal == CanalNotificacion.APLICACION ? "Aplicación" : canal == null ? "" : "SMS";
            }

            @Override
            public CanalNotificacion fromString(String texto) {
                if (texto == null) {
                    return null;
                }
                return texto.equalsIgnoreCase("SMS") ? CanalNotificacion.SMS
                        : texto.equalsIgnoreCase("Aplicación") ? CanalNotificacion.APLICACION : null;
            }
        });

        HBox busqueda = new HBox(10, new Label("Código de cita o DNI:"), campoBusqueda, botonBuscar);
        busqueda.setPadding(new Insets(0, 0, 10, 0));
        HBox datos = new HBox(10, new Label("Nueva fecha:"), campoFecha, new Label("Hora:"), campoHora,
                new Label("Motivo:"), campoMotivo, new Label("Canal:"), campoCanal, botonReprogramar);
        datos.setPadding(new Insets(10, 0, 0, 0));
        for (HBox fila : List.of(busqueda, datos)) {
            fila.setAlignment(Pos.CENTER_LEFT);
            // Que ninguna etiqueta ni botón se recorte ("Fec...") aunque la ventana sea estrecha.
            fila.getChildren().forEach(nodo -> ((Region) nodo).setMinWidth(Region.USE_PREF_SIZE));
        }

        setTop(busqueda);
        setCenter(tablaCitas);
        setBottom(datos);
    }

    /** El controlador se engancha aquí a los botones (la vista no lo conoce). */
    public void alPulsarBuscar(Runnable accion) {
        botonBuscar.setOnAction(evento -> accion.run());
    }

    public void alPulsarReprogramar(Runnable accion) {
        botonReprogramar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerTextoBusqueda() {
        return campoBusqueda.getText().trim();
    }

    @Override
    public void mostrarCitas(List<CitaPaciente> citas) {
        tablaCitas.getItems().setAll(citas);
    }

    /** @return los datos introducidos, o null si falta la cita, la fecha o el motivo, o la hora está mal escrita */
    @Override
    public DatosReprogramacionCita obtenerDatos() {
        CitaPaciente cita = tablaCitas.getSelectionModel().getSelectedItem();
        LocalDate fecha = fechaEscrita();
        String motivo = campoMotivo.getText().trim();
        CanalNotificacion canal = campoCanal.getValue();
        if (cita == null || fecha == null || motivo.isEmpty() || canal == null) {
            return null;
        }
        try {
            LocalTime hora = LocalTime.parse(campoHora.getText().trim(), FORMATO_HORA);
            return new DatosReprogramacionCita(cita.id(), fecha.atTime(hora), motivo, canal);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Fecha del selector, también si se ha escrito a mano y no se ha pulsado Intro.
     * El {@link ConversorFecha} devuelve null si el texto no es una fecha: no lanza excepciones.
     */
    private LocalDate fechaEscrita() {
        String texto = campoFecha.getEditor().getText();
        if (texto != null && !texto.isBlank()) {
            return campoFecha.getConverter().fromString(texto.trim());
        }
        return campoFecha.getValue();
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Cita reprogramada", mensaje);
    }

    @Override
    public void mostrarAviso(String mensaje) {
        mostrarDialogo(Alert.AlertType.WARNING, "Cita reprogramada", mensaje);
    }

    @Override
    public void mostrarError(String mensaje) {
        mostrarDialogo(Alert.AlertType.ERROR, "Reprogramar cita", mensaje);
    }

    private static TableColumn<CitaPaciente, String> columna(
            String titulo, Function<CitaPaciente, String> valor) {
        TableColumn<CitaPaciente, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        return columna;
    }

    private void mostrarDialogo(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    /** Conversor del selector: dd/MM/yyyy estricto, sin depender del idioma del sistema. */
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
