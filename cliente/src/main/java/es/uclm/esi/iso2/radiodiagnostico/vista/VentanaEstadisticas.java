package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.Estadisticas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedia;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.PuntuacionMedico;
import java.util.Locale;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class VentanaEstadisticas extends VBox implements VistaEstadisticas {

    public static final String TITULO = "CU36 · Generar estadísticas";

    private final Button botonGenerarEstadisticas = new Button("Generar estadísticas");
    private final Label etiquetaCarga = new Label();
    private final VBox contenido = new VBox(6);
    private final Label etiquetaAvisos = new Label();

    public VentanaEstadisticas() {
        setPadding(new Insets(16));
        setSpacing(10);
        botonGenerarEstadisticas.setId("botonGenerarEstadisticas");
        contenido.setId("contenidoEstadisticas");
        etiquetaAvisos.setId("avisosEstadisticas");
        etiquetaAvisos.setWrapText(true);
        etiquetaAvisos.setStyle("-fx-text-fill: #8a5a00;");
        ScrollPane desplazamiento = new ScrollPane(contenido);
        desplazamiento.setFitToWidth(true);
        desplazamiento.setPrefViewportHeight(480);
        VBox.setVgrow(desplazamiento, Priority.ALWAYS);
        getChildren().addAll(botonGenerarEstadisticas, etiquetaCarga, desplazamiento, etiquetaAvisos);
    }

    public void alPulsarGenerar(Runnable accion) {
        botonGenerarEstadisticas.setOnAction(evento -> accion.run());
    }

    @Override
    public void mostrarEstadisticas(Estadisticas estadisticas) {
        contenido.getChildren().clear();
        contenido.getChildren().add(new Label("Pacientes: " + valor(estadisticas.numPacientes())));
        contenido.getChildren().add(new Label("Solicitudes diagnósticas: "
                + valor(estadisticas.numSolicitudesDiagnosticas())));
        contenido.getChildren().add(new Label("Solicitudes de seguimiento: "
                + valor(estadisticas.numSolicitudesSeguimiento())));
        contenido.getChildren().add(new Label("Total de solicitudes: " + totalSolicitudes(estadisticas)));
        contenido.getChildren().add(new Label("Solicitudes por prioridad: "
                + prioridades(estadisticas.solicitudesPorPrioridad())));
        contenido.getChildren().add(new Label("Citas: " + valor(estadisticas.numCitas())));
        contenido.getChildren().add(new Label("Citas asignadas: " + valor(estadisticas.citasAsignadas())));
        contenido.getChildren().add(new Label("Citas confirmadas: " + valor(estadisticas.citasConfirmadas())));
        contenido.getChildren().add(new Label("Citas realizadas: " + valor(estadisticas.citasRealizadas())));
        contenido.getChildren().add(new Label("Citas canceladas: " + valor(estadisticas.citasCanceladas())));

        contenido.getChildren().add(crearGraficoSolicitudesPorPrioridad(estadisticas.solicitudesPorPrioridad()));
        contenido.getChildren().add(crearGraficoCitasAsignadasConfirmadas(
                estadisticas.citasAsignadas(), estadisticas.citasConfirmadas()));

        contenido.getChildren().add(new Label("Puntuaciones medias por médico:"));
        if (estadisticas.puntuacionesMedicos() == null || estadisticas.puntuacionesMedicos().isEmpty()) {
            contenido.getChildren().add(new Label("No hay puntuaciones disponibles."));
        } else {
            for (PuntuacionMedico puntuacion : estadisticas.puntuacionesMedicos()) {
                contenido.getChildren().add(new Label(String.format(Locale.ROOT,
                        "%s — atención: %s, puntualidad: %s, instalaciones: %s, información: %s, global: %s (%d)",
                        puntuacion.dniMedico(), valor(puntuacion.atencion()), valor(puntuacion.puntualidad()),
                        valor(puntuacion.instalaciones()), valor(puntuacion.informacion()),
                        valor(puntuacion.global()), puntuacion.numEncuestas())));
            }
        }
        contenido.getChildren().add(crearGraficoPuntuacionesGlobales(estadisticas.puntuacionesMedicos()));
        contenido.getChildren().add(new Label("Puntuación media global: "
                + puntuacionMedia(estadisticas.puntuacionMedia())));

        if (estadisticas.avisos() == null || estadisticas.avisos().isEmpty()) {
            etiquetaAvisos.setText("");
        } else {
            etiquetaAvisos.setText("Avisos:\n" + String.join("\n", estadisticas.avisos()));
        }
    }

    @Override
    public void mostrarCargando(boolean cargando) {
        botonGenerarEstadisticas.setDisable(cargando);
        etiquetaCarga.setText(cargando ? "Generando estadísticas..." : "");
    }

    @Override
    public void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(TITULO);
        alerta.setHeaderText("No se han podido generar las estadísticas");
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private static PieChart crearGraficoSolicitudesPorPrioridad(Map<String, Integer> prioridades) {
        int urgente = prioridades == null ? 0 : prioridades.getOrDefault("URGENTE", 0);
        int preferente = prioridades == null ? 0 : prioridades.getOrDefault("PREFERENTE", 0);
        int ordinario = prioridades == null ? 0 : prioridades.getOrDefault("ORDINARIO", 0);

        PieChart grafico = new PieChart(FXCollections.observableArrayList(
                new PieChart.Data("Urgente (" + urgente + ")", urgente),
                new PieChart.Data("Preferente (" + preferente + ")", preferente),
                new PieChart.Data("Ordinario (" + ordinario + ")", ordinario)));
        grafico.setId("graficoSolicitudesPrioridad");
        grafico.setTitle("Solicitudes por prioridad");
        grafico.setLegendVisible(true);
        grafico.setLabelsVisible(false);
        grafico.setClockwise(true);
        grafico.setPrefHeight(280);
        grafico.setMinHeight(280);
        return grafico;
    }

    private static PieChart crearGraficoCitasAsignadasConfirmadas(Integer asignadas, Integer confirmadas) {
        int valorAsignadas = asignadas == null ? 0 : asignadas;
        int valorConfirmadas = confirmadas == null ? 0 : confirmadas;

        PieChart grafico = new PieChart(FXCollections.observableArrayList(
                new PieChart.Data("Asignadas (" + valorAsignadas + ")", valorAsignadas),
                new PieChart.Data("Confirmadas (" + valorConfirmadas + ")", valorConfirmadas)));
        grafico.setId("graficoCitasAsignadasConfirmadas");
        grafico.setTitle("Citas asignadas frente a confirmadas");
        grafico.setLegendVisible(true);
        grafico.setLabelsVisible(false);
        grafico.setClockwise(true);
        grafico.setPrefHeight(280);
        grafico.setMinHeight(280);
        return grafico;
    }

    private static BarChart<String, Number> crearGraficoPuntuacionesGlobales(
            java.util.List<PuntuacionMedico> puntuacionesMedicos) {
        CategoryAxis ejeX = new CategoryAxis();
        ejeX.setLabel("Médico");
        NumberAxis ejeY = new NumberAxis();
        ejeY.setLabel("Puntuación global");
        ejeY.setAutoRanging(false);
        ejeY.setLowerBound(0);
        ejeY.setUpperBound(5);
        ejeY.setTickUnit(1);

        BarChart<String, Number> grafico = new BarChart<>(ejeX, ejeY);
        grafico.setId("graficoPuntuacionesGlobales");
        grafico.setTitle("Puntuaciones globales por médico");
        grafico.setLegendVisible(false);
        grafico.setAnimated(false);
        grafico.setPrefHeight(320);
        grafico.setMinHeight(320);

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Global");
        if (puntuacionesMedicos != null) {
            for (PuntuacionMedico puntuacion : puntuacionesMedicos) {
                String medico = puntuacion.dniMedico() == null ? "Desconocido" : puntuacion.dniMedico();
                double global = puntuacion.global() == null ? 0.0 : puntuacion.global();
                serie.getData().add(new XYChart.Data<>(medico, global));
            }
        }
        grafico.getData().add(serie);
        return grafico;
    }

    private static String totalSolicitudes(Estadisticas estadisticas) {
        Integer diagnosticas = estadisticas.numSolicitudesDiagnosticas();
        Integer seguimiento = estadisticas.numSolicitudesSeguimiento();
        return diagnosticas == null || seguimiento == null
                ? "No disponible"
                : Integer.toString(diagnosticas + seguimiento);
    }

    private static String prioridades(Map<String, Integer> prioridades) {
        if (prioridades == null) {
            return "No disponible";
        }
        return "URGENTE: " + valor(prioridades.getOrDefault("URGENTE", 0))
                + ", PREFERENTE: " + valor(prioridades.getOrDefault("PREFERENTE", 0))
                + ", ORDINARIO: " + valor(prioridades.getOrDefault("ORDINARIO", 0));
    }

    private static String puntuacionMedia(PuntuacionMedia puntuacion) {
        if (puntuacion == null) {
            return "No disponible";
        }
        return String.format(Locale.ROOT,
                "atención: %s, puntualidad: %s, instalaciones: %s, información: %s, global: %s (%d encuestas)",
                valor(puntuacion.atencion()), valor(puntuacion.puntualidad()), valor(puntuacion.instalaciones()),
                valor(puntuacion.informacion()), valor(puntuacion.global()), puntuacion.numEncuestas());
    }

    private static String valor(Integer valor) {
        return valor == null ? "No disponible" : Integer.toString(valor);
    }

    private static String valor(Double valor) {
        return valor == null ? "No disponible" : String.format(Locale.ROOT, "%.2f", valor);
    }
}
