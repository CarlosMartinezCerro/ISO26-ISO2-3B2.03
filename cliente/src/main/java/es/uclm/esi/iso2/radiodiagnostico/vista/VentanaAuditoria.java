package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.auditoria.EventoAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.FiltrosAuditoriaCliente;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.PaginaAuditoriaCliente;
import java.time.Instant;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Pantalla de filtros y paginación del historial de auditoría. No decide permisos localmente. */
public class VentanaAuditoria extends GridPane implements VistaAuditoria {
    public static final String TITULO = "Radiodiagnóstico - CdU35: Auditoría";
    private final TextField desde = new TextField();
    private final TextField hasta = new TextField();
    private final TextField actor = new TextField();
    private final ComboBox<String> accion = new ComboBox<>();
    private final ComboBox<String> recurso = new ComboBox<>();
    private final ComboBox<String> resultado = new ComboBox<>();
    private final Button consultar = new Button("Consultar");
    private final Button anterior = new Button("Anterior");
    private final Button siguiente = new Button("Siguiente");
    private final Label paginaLabel = new Label("Sin resultados");
    private final TableView<EventoAuditoriaCliente> tabla = new TableView<>();
    private long total;
    private int paginaActual;
    private int tamanoPagina = 25;

    public VentanaAuditoria() {
        setPadding(new Insets(16));
        setHgap(8);
        setVgap(8);
        desde.setPromptText("Desde (ISO-8601)");
        hasta.setPromptText("Hasta (ISO-8601)");
        actor.setPromptText("Actor");
        desde.setId("auditoriaDesde");
        hasta.setId("auditoriaHasta");
        actor.setId("auditoriaActor");
        accion.setId("auditoriaAccion");
        recurso.setId("auditoriaRecurso");
        resultado.setId("auditoriaResultado");
        consultar.setId("auditoriaConsultar");
        anterior.setId("auditoriaAnterior");
        siguiente.setId("auditoriaSiguiente");
        accion.getItems().addAll("", "REGISTRAR_REALIZACION_PRUEBA", "REPROGRAMAR_CITA",
                "CANCELAR_REPETICION_SEGUIMIENTO", "CANCELAR_SOLICITUD", "CANCELAR_CITA",
                "SOLICITAR_CAMBIO_CITA", "CONFIRMAR_CITA", "CAMBIAR_PRIORIDAD_SOLICITUD",
                "CONSULTAR_PRIORIDADES_SOLICITUDES", "CONSULTAR_SOLICITUDES_PENDIENTES",
                "CONSULTAR_LISTA_ESPERA", "CONSULTAR_PRUEBAS_DISPONIBLES", "RESPONDER_ENCUESTA",
                "CONSULTAR_AGENDA", "DEFINIR_AGENDA", "CERRAR_AGENDA", "CONSULTAR_ROLES", "CONFIGURAR_PERMISOS",
                "RESTABLECER_PERMISOS", "CONSULTAR_INCIDENCIAS", "COMUNICAR_INCIDENCIA",
                "CONSULTAR_NOTIFICACIONES", "ENVIAR_NOTIFICACION", "CREAR_INFORME", "CREAR_IMAGEN",
                "REGISTRAR_PACIENTE", "CONSULTAR_PACIENTE", "MODIFICAR_PACIENTE", "ELIMINAR_PACIENTE",
                "ASIGNAR_CITA", "CONSULTAR_CITAS", "SOLICITAR_PRUEBA", "CONSULTAR_SEGUIMIENTOS",
                "SOLICITAR_SEGUIMIENTO", "CONSULTAR_HISTORIAL_PRUEBAS", "CONSULTAR_INFORMES",
                "CONSULTAR_ANTECEDENTES", "CONSULTAR_IMAGENES_PACIENTE", "CONSULTAR_INFORME",
                "CONSULTAR_IMAGEN", "CONSULTAR_CITA", "CONSULTAR_SOLICITUDES_MEDICO", "CONSULTAR_AUDITORIA",
                "CONSULTAR", "CREAR_O_REGISTRAR", "MODIFICAR", "ELIMINAR");
        recurso.getItems().addAll("", "AUDITORIA", "PACIENTE", "CITA", "SOLICITUD", "PRUEBA", "INFORME",
                "IMAGEN", "ROL", "ENCUESTA", "NOTIFICACION", "INCIDENCIA", "AGENDA", "SEGUIMIENTO");        resultado.getItems().addAll("", "INICIADA", "EXITOSA", "RECHAZADA", "ERROR");
        accion.getSelectionModel().selectFirst();
        recurso.getSelectionModel().selectFirst();
        resultado.getSelectionModel().selectFirst();
        crearColumnas();
        add(new Label("Desde"), 0, 0); add(desde, 1, 0);
        add(new Label("Hasta"), 2, 0); add(hasta, 3, 0);
        add(new Label("Acción"), 0, 1); add(accion, 1, 1);
        add(new Label("Recurso"), 2, 1); add(recurso, 3, 1);
        add(new Label("Resultado"), 0, 2); add(resultado, 1, 2);
        add(new Label("Actor"), 2, 2); add(actor, 3, 2);
        add(consultar, 0, 3); add(tabla, 0, 4, 4, 1);
        add(anterior, 0, 5); add(paginaLabel, 1, 5); add(siguiente, 2, 5);
        anterior.setDisable(true);
        siguiente.setDisable(true);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void crearColumnas() {
        agregarColumna("Fecha", evento -> evento.instante() == null ? "" : evento.instante().toString());
        agregarColumna("Actor", evento -> evento.actor() == null ? "Desconocido" : evento.actor());
        agregarColumna("Rol", evento -> evento.rolActor() == null ? "Desconocido" : evento.rolActor());
        agregarColumna("Acción", EventoAuditoriaCliente::accion);
        agregarColumna("Recurso", EventoAuditoriaCliente::recurso);
        agregarColumna("ID recurso", evento -> evento.idRecurso() == null ? "" : evento.idRecurso());
        agregarColumna("Resultado", EventoAuditoriaCliente::resultado);
        agregarColumna("Detalle", evento -> evento.detalle() == null ? "" : evento.detalle());
    }

    private void agregarColumna(String titulo, java.util.function.Function<EventoAuditoriaCliente, String> valor) {
        TableColumn<EventoAuditoriaCliente, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new SimpleStringProperty(valor.apply(celda.getValue())));
        tabla.getColumns().add(columna);
    }

    @Override public FiltrosAuditoriaCliente filtros(int pagina, int tamanoPagina) {
        this.tamanoPagina = tamanoPagina;
        return new FiltrosAuditoriaCliente(parsear(desde.getText()), parsear(hasta.getText()),
                texto(accion.getValue()), texto(recurso.getValue()), texto(resultado.getValue()),
                texto(actor.getText()), pagina, tamanoPagina);
    }

    private static Instant parsear(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return Instant.parse(valor.trim());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Las fechas deben usar formato ISO-8601, por ejemplo 2026-12-07T10:00:00Z.");
        }
    }

    private static String texto(String valor) { return valor == null || valor.isBlank() ? null : valor.trim(); }

    @Override public void mostrarPagina(PaginaAuditoriaCliente pagina) {
        if (pagina == null) {
            tabla.setItems(FXCollections.observableArrayList());
            total = 0;
            paginaActual = 0;
            paginaLabel.setText("Sin resultados");
            anterior.setDisable(true);
            siguiente.setDisable(true);
            return;
        }
        List<EventoAuditoriaCliente> eventos = pagina.eventos();
        tabla.setItems(FXCollections.observableArrayList(eventos));
        total = pagina.total();
        paginaActual = pagina.pagina();
        tamanoPagina = pagina.tamanoPagina();
        long paginas = Math.max(1, (total + tamanoPagina - 1) / tamanoPagina);
        paginaLabel.setText("Página " + (paginaActual + 1) + " de " + paginas + " · " + total + " eventos");
        anterior.setDisable(paginaActual == 0);
        siguiente.setDisable(((long) paginaActual + 1) * tamanoPagina >= total);
    }

    @Override public void mostrarCargando(boolean cargando) {
        consultar.setDisable(cargando);
        anterior.setDisable(cargando || paginaActual == 0);
        siguiente.setDisable(cargando || ((long) paginaActual + 1) * tamanoPagina >= total);
        if (cargando) {
            tabla.setItems(FXCollections.observableArrayList());
            paginaLabel.setText("Consultando...");
        }
    }
    @Override public void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Consulta de auditoría");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    @Override public void alPulsarConsultar(Runnable accion) { consultar.setOnAction(e -> accion.run()); }
    @Override public void alPulsarAnterior(Runnable accion) { anterior.setOnAction(e -> accion.run()); }
    @Override public void alPulsarSiguiente(Runnable accion) { siguiente.setOnAction(e -> accion.run()); }

    public TableView<EventoAuditoriaCliente> tabla() { return tabla; }
    public Button botonConsultar() { return consultar; }
    public Button botonAnterior() { return anterior; }
    public Button botonSiguiente() { return siguiente; }
    public Label etiquetaPagina() { return paginaLabel; }
}
