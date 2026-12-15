package es.uclm.esi.iso2.radiodiagnostico.vista;

import es.uclm.esi.iso2.radiodiagnostico.rol.PermisoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolPermisos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Vista de escritorio (JavaFX, D-008) del CdU34. No contiene lógica: todo lo decide el controlador. */
public class VentanaConfigurarRoles extends VBox implements VistaConfigurarRoles {

    public static final String TITULO = "Radiodiagnóstico - CdU34: Configurar roles y permisos";

    private final ComboBox<RolPermisos> comboRol = new ComboBox<>();
    private final VBox casillas = new VBox(6);
    private final List<CheckBox> permisos = new ArrayList<>();
    private final Button botonGuardar = new Button("Guardar permisos");
    private final Button botonRestablecer = new Button("Restablecer por defecto");

    public VentanaConfigurarRoles() {
        setPadding(new Insets(16));
        setSpacing(10);

        comboRol.setId("comboRol");
        casillas.setId("casillasPermisos");
        botonGuardar.setId("botonGuardarPermisos");
        botonRestablecer.setId("botonRestablecerPermisos");

        comboRol.setPromptText("Elija un rol");
        comboRol.setConverter(new ConversorRol());

        getChildren().addAll(
                new HBox(10, new Label("Rol:"), comboRol),
                new Label("Permisos:"),
                casillas,
                new HBox(10, botonGuardar, botonRestablecer));
    }

    /**
     * El controlador se engancha aquí (la vista no lo conoce). Se escucha el valor de la lista y no su evento
     * de acción, porque ese evento depende de que la lista ya se esté mostrando en pantalla.
     */
    public void alCambiarRol(Runnable accion) {
        comboRol.valueProperty().addListener((observable, antes, ahora) -> accion.run());
    }

    public void alPulsarGuardar(Runnable accion) {
        botonGuardar.setOnAction(evento -> accion.run());
    }

    public void alPulsarRestablecer(Runnable accion) {
        botonRestablecer.setOnAction(evento -> accion.run());
    }

    @Override
    public void mostrarRoles(List<RolPermisos> roles, List<PermisoDisponible> catalogo) {
        permisos.clear();
        casillas.getChildren().clear();
        for (PermisoDisponible permiso : catalogo) {
            CheckBox casilla = new CheckBox(permiso.descripcion());
            casilla.setId("permiso_" + permiso.codigo());
            casilla.setUserData(permiso.codigo());
            permisos.add(casilla);
            casillas.getChildren().add(casilla);
        }
        comboRol.getItems().setAll(roles);
        comboRol.getSelectionModel().clearSelection();
    }

    @Override
    public String obtenerRolSeleccionado() {
        RolPermisos elegido = comboRol.getValue();
        return elegido == null ? null : elegido.rol();
    }

    @Override
    public void marcarPermisos(List<String> codigos) {
        Set<String> marcados = new HashSet<>(codigos);
        for (CheckBox casilla : permisos) {
            casilla.setSelected(marcados.contains((String) casilla.getUserData()));
        }
    }

    @Override
    public List<String> obtenerPermisosMarcados() {
        List<String> marcados = new ArrayList<>();
        for (CheckBox casilla : permisos) {
            if (casilla.isSelected()) {
                marcados.add((String) casilla.getUserData());
            }
        }
        return marcados;
    }

    @Override
    public void mostrarExito(String mensaje) {
        mostrarDialogo(Alert.AlertType.INFORMATION, "Permisos guardados", mensaje);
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

    /** En la lista se ve el nombre del rol («Médico»), no su código. */
    private static final class ConversorRol extends StringConverter<RolPermisos> {
        @Override
        public String toString(RolPermisos rol) {
            return rol == null ? "" : rol.nombre();
        }

        @Override
        public RolPermisos fromString(String texto) {
            return null;
        }
    }
}
