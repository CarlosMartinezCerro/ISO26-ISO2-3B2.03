package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.estadisticas.EstadisticasSolicitudesMedico;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vista de escritorio (JavaFX, D-008) del CdU21. No contiene lógica de negocio: el controlador decide qué se
 * muestra; la ventana solo da formato a los números (con un decimal y «—» si no hay dato).
 */
public class VentanaEstadisticasMedico extends GridPane implements VistaEstadisticasMedico {

    public static final String TITULO = "Radiodiagnóstico - CdU21: Consultar estadísticas de mis solicitudes";
    static final String ESTILO_EXITO = "-fx-text-fill: #1b6e20;";
    static final String ESTILO_ERROR = "-fx-text-fill: #b00020;";
    static final String SIN_DATO = "—";

    private final TextField campoDni = new TextField();
    private final DatePicker selectorDesde = new DatePicker();
    private final DatePicker selectorHasta = new DatePicker();
    private final Button botonConsultar = new Button("Consultar");
    private final Label etiquetaEstado = new Label();
    private final Label etiquetaSolicitudes = new Label();
    private final Label etiquetaEspera = new Label();
    private final Label etiquetaRecursos = new Label();
    private final Label etiquetaAdherencia = new Label();

    public VentanaEstadisticasMedico() {
        setPadding(new Insets(16));
        setHgap(10);
        setVgap(10);

        campoDni.setId("campoDni");
        selectorDesde.setId("selectorDesde");
        selectorHasta.setId("selectorHasta");
        botonConsultar.setId("botonConsultar");
        etiquetaEstado.setId("etiquetaEstado");
        etiquetaSolicitudes.setId("etiquetaSolicitudes");
        etiquetaEspera.setId("etiquetaEspera");
        etiquetaRecursos.setId("etiquetaRecursos");
        etiquetaAdherencia.setId("etiquetaAdherencia");

        campoDni.setPromptText("00000001R");
        selectorDesde.setPromptText("Desde el principio");
        selectorHasta.setPromptText("Hasta hoy");
        botonConsultar.setDefaultButton(true);
        for (Label etiqueta : new Label[] {etiquetaEstado, etiquetaSolicitudes, etiquetaEspera, etiquetaRecursos,
            etiquetaAdherencia}) {
            etiqueta.setWrapText(true);
            etiqueta.setMaxWidth(460);
        }

        addRow(0, new Label("DNI del médico:"), campoDni);
        addRow(1, new Label("Desde:"), selectorDesde);
        addRow(2, new Label("Hasta:"), selectorHasta);
        add(botonConsultar, 1, 3);
        add(etiquetaEstado, 0, 4, 2, 1);
        addRow(5, new Label("Solicitudes:"), etiquetaSolicitudes);
        addRow(6, new Label("Tiempo de espera:"), etiquetaEspera);
        addRow(7, new Label("Uso de recursos:"), etiquetaRecursos);
        addRow(8, new Label("Adherencia al seguimiento:"), etiquetaAdherencia);
    }

    /** Conecta el botón con la acción del controlador. */
    public void alPulsarConsultar(Runnable accion) {
        botonConsultar.setOnAction(evento -> accion.run());
    }

    @Override
    public String obtenerDniMedico() {
        String texto = campoDni.getText();
        return texto == null ? "" : texto.trim();
    }

    @Override
    public LocalDate obtenerDesde() {
        return selectorDesde.getValue();
    }

    @Override
    public LocalDate obtenerHasta() {
        return selectorHasta.getValue();
    }

    @Override
    public void mostrarEstadisticas(String mensaje, EstadisticasSolicitudesMedico e) {
        etiquetaEstado.setStyle(ESTILO_EXITO);
        etiquetaEstado.setText(mensaje);
        etiquetaSolicitudes.setText(textoSolicitudes(e));
        etiquetaEspera.setText(textoEspera(e));
        etiquetaRecursos.setText(textoRecursos(e));
        etiquetaAdherencia.setText(textoAdherencia(e));
    }

    @Override
    public void mostrarError(String mensaje) {
        etiquetaEstado.setStyle(ESTILO_ERROR);
        etiquetaEstado.setText(mensaje);
        etiquetaSolicitudes.setText("");
        etiquetaEspera.setText("");
        etiquetaRecursos.setText("");
        etiquetaAdherencia.setText("");
    }

    static String textoSolicitudes(EstadisticasSolicitudesMedico e) {
        return e.solicitudes() + " (pendientes " + e.pendientes() + ", citadas " + e.citadas() + ", canceladas "
                + e.canceladas() + ")";
    }

    static String textoEspera(EstadisticasSolicitudesMedico e) {
        if (e.citasConEspera() == 0 || e.esperaMediaDias() == null) {
            return SIN_DATO;
        }
        return "media " + decimal(e.esperaMediaDias()) + " días (mínimo " + e.esperaMinimaDias() + ", máximo "
                + e.esperaMaximaDias() + ") en " + e.citasConEspera() + " citas";
    }

    static String textoRecursos(EstadisticasSolicitudesMedico e) {
        if (e.citasPorTipoPrueba().isEmpty()) {
            return SIN_DATO;
        }
        return "por prueba: " + lista(e.citasPorTipoPrueba()) + "; por sala: " + lista(e.citasPorSala())
                + "; realizadas: " + e.citasRealizadas();
    }

    static String textoAdherencia(EstadisticasSolicitudesMedico e) {
        if (e.repeticionesVencidas() == 0 || e.adherenciaPorcentaje() == null) {
            return SIN_DATO;
        }
        return decimal(e.adherenciaPorcentaje()) + " % (" + e.repeticionesCitadas() + " de "
                + e.repeticionesVencidas() + " repeticiones citadas)";
    }

    private static String lista(Map<String, Integer> mapa) {
        return new TreeMap<>(mapa).entrySet().stream()
                .map(entrada -> entrada.getKey() + " " + entrada.getValue())
                .collect(Collectors.joining(", "));
    }

    private static String decimal(double valor) {
        return String.format(Locale.ROOT, "%.1f", valor).replace('.', ',');
    }
}
