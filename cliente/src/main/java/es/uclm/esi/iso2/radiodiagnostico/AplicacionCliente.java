
package es.uclm.esi.iso2.radiodiagnostico;

import java.util.List;
import java.util.concurrent.ForkJoinPool;

import es.uclm.esi.iso2.radiodiagnostico.admision.ClienteAdmisionesHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteAgendaMedicoHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCambioCitasHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitasHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCancelacionCitasPacienteHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteCitasHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteConfirmacionCitasHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteConsultaEstadoHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteHuecosAgendaHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteRealizacionPruebaHttp;
import es.uclm.esi.iso2.radiodiagnostico.cita.ClienteReprogramacionCitasHttp;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ClienteConfiguracionHttp;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAltaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAltaPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAsignarCita;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAsignarCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorBajaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorBajaPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelarCita;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelarCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelarCitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelarCitaPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorComunicarIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorComunicarIncidenciaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfigurarParametros;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfigurarParametrosImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfigurarRoles;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfigurarRolesImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfirmarCita;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfirmarCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarEstado;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarEstadoImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarImagen;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarImagenImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultarSeguimientosImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCrearImagen;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCrearImagenImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCrearInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEstadisticasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEstadisticasMedicoImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGenerarInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGenerarInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarAgenda;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarAgendaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarHuecos;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarHuecosImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarListaEsperaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarPrioridadesImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionarSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGuardarImagenLocal;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGuardarImagenLocalImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGuardarInformeLocal;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGuardarInformeLocalImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorHistorialPruebasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorModificarPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorModificarPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificar;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificarImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificarInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificarInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorRealizarPruebaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorRegistrarAdmision;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorRegistrarAdmisionImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorReprogramarCita;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorReprogramarCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorResponderEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorResponderEncuestaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitarCambioCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitarPruebaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitarSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitarSeguimientoImpl;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ClienteEncuestasHttp;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticasHttp;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ClienteEstadisticasMedicoHttp;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ClienteIncidenciasHttp;
import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenImagenesLocalJson;
import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenInformesLocalJson;
import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteConsultaImagenesHttp;
import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteHistorialPruebasHttp;
import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteImagenesHttp;
import es.uclm.esi.iso2.radiodiagnostico.informe.ClienteInformesHttp;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ClienteInformesOperativosHttp;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ClienteNotificacionInformeHttp;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ClienteNotificacionesHttp;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ClienteModificacionPacientesHttp;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ClientePacientesHttp;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ClienteSeguimientosHttp;
import es.uclm.esi.iso2.radiodiagnostico.rol.ClienteRolesHttp;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionPrioridadesHttp;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteGestionSolicitudesHttp;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteListaEsperaHttp;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ClienteSolicitudesHttp;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaAltaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaAsignarCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaBajaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaCancelarCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaCancelarCitaPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaComunicarIncidencia;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConfigurarParametros;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConfigurarRoles;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConfirmarCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConsultarCitas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConsultarEstado;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConsultarImagen;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConsultarInforme;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaConsultarSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaCrearImagen;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaCrearInforme;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGestionarAgenda;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGestionarHuecos;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGestionarListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGestionarPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGuardarImagenLocal;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaGuardarInformeLocal;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaModificarPaciente;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaNotificar;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaNotificarInforme;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaRealizarPrueba;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaRegistrarAdmision;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaReprogramarCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaResponderEncuesta;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaSolicitarCambioCita;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaSolicitarPrueba;
import es.uclm.esi.iso2.radiodiagnostico.vista.VentanaSolicitarSeguimiento;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

/**
 * Aplicación JavaFX del cliente: muestra un menú con los casos de uso y,
 * al elegir uno, crea su vista, modelo y controlador y los conecta.
 *
 * <p>La dirección del servidor se lee de la variable de entorno {@code SERVIDOR_URL}
 * (por defecto {@code http://localhost:7070}). Hasta que exista el inicio de sesión, el médico
 * que consulta imágenes (CdU19) se lee de {@code MEDICO} (por defecto {@code MED-001}).
 *
 * <p>Arranque: {@code mvn -pl cliente javafx:run}.
 */
public class AplicacionCliente extends Application {

    public static final String URL_POR_DEFECTO = "http://localhost:7070";
    public static final String TITULO = "Radiodiagnóstico";
    private static final String HOJA_ESTILOS = "/es/uclm/esi/iso2/radiodiagnostico/estilos-radiodiagnostico.css";

    @Override
    public void start(Stage ventana) {
        String url = urlServidor();

                List<GrupoMenu> grupos = crearGruposMenu(url);

                VBox menu = new VBox(18);
                menu.setId("mainMenu");
                menu.setPadding(new Insets(28));
                Label tituloMenu = new Label(TITULO);
                tituloMenu.getStyleClass().add("page-title");
                Label subtituloMenu = new Label("Gestión de pacientes, citas y diagnóstico por imagen");
                subtituloMenu.getStyleClass().add("page-subtitle");
                menu.getChildren().addAll(tituloMenu, subtituloMenu);
                grupos.forEach(grupo -> menu.getChildren().add(grupo.panel));

                ScrollPane desplazamiento = new ScrollPane(menu);
                desplazamiento.setFitToWidth(true);
                desplazamiento.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                desplazamiento.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                desplazamiento.getStyleClass().add("menu-scroll");

                ventana.setTitle(TITULO);
                ventana.setMinWidth(720);
                ventana.setMinHeight(560);
                Scene escenaMenu = new Scene(desplazamiento, 1050, 780);
                aplicarEstilos(escenaMenu);
                var clienteAuth = new es.uclm.esi.iso2.radiodiagnostico.autenticacion.ClienteAutenticacionHttp(url);
                javafx.scene.control.TextField identificador = new javafx.scene.control.TextField();
                identificador.setId("loginIdentificador");
                identificador.setPromptText("Identificador de usuario");
                javafx.scene.control.PasswordField contrasena = new javafx.scene.control.PasswordField();
                contrasena.setId("loginContrasena");
                contrasena.setPromptText("Contraseña");
                javafx.scene.control.Label error = new javafx.scene.control.Label();
                javafx.scene.control.Button entrar = new javafx.scene.control.Button("Iniciar sesión");
                entrar.setId("loginButton");
                entrar.setDefaultButton(true);
                entrar.setOnAction(evento -> {
                        entrar.setDisable(true);
                        error.setText("Conectando…");
                        char[] secreto = contrasena.getText().toCharArray();
                        contrasena.clear();
                        java.util.concurrent.CompletableFuture.supplyAsync(() -> clienteAuth.iniciar(identificador.getText(), secreto))
                                        .whenComplete((identidad, fallo) -> {
                                                java.util.Arrays.fill(secreto, '\0');
                                                javafx.application.Platform.runLater(() -> {
                                                        entrar.setDisable(false);
                                                        if (fallo != null) {
                                                                Throwable causa = fallo.getCause() == null ? fallo : fallo.getCause();
                                                                error.setText(causa.getMessage());
                                                        } else {
                                                                filtrarMenu(grupos, identidad.permisos());
                                                                menu.getChildren().removeIf(nodo -> "authHeader".equals(nodo.getId()));
                                                                javafx.scene.control.Button salir = new javafx.scene.control.Button("Cerrar sesión");
                                                                salir.getStyleClass().add("button-secondary");
                                                                salir.setOnAction(e -> java.util.concurrent.CompletableFuture.runAsync(() -> {
                                                                        try { clienteAuth.cerrar(); }
                                                                        finally { javafx.application.Platform.runLater(() -> ventana.setScene(escenaLogin(identificador, contrasena, error, entrar))); }
                                                                }));
                                                                Label etiquetaIdentidad = new Label(identidad.identificador() + " · " + identidad.rol());
                                                                etiquetaIdentidad.getStyleClass().add("auth-identity");
                                                                HBox cabecera = new HBox(12, etiquetaIdentidad, salir);
                                                                cabecera.setId("authHeader");
                                                                cabecera.getStyleClass().add("auth-header");
                                                                menu.getChildren().add(2, cabecera);
                                                                ventana.setScene(escenaMenu);
                                                        }
                                                });
                                        });
                });
                VBox login = pantallaLogin(identificador, contrasena, error, entrar);
                Scene escenaLoginInicial = new Scene(login, 420, 340);
                aplicarEstilos(escenaLoginInicial);
                es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.alExpirar(() ->
                                javafx.application.Platform.runLater(() -> {
                                        if (ventana.isShowing()) {
                                                es.uclm.esi.iso2.radiodiagnostico.ClienteHttpCompartido.limpiarCookies();
                                                error.setText("La sesión ha expirado. Inicia sesión de nuevo.");
                                                ventana.setScene(escenaLogin(identificador, contrasena, error, entrar));
                                        }
                                }));
                ventana.setScene(escenaLoginInicial);
                ventana.show();
        }

    static List<GrupoMenu> crearGruposMenu(String url) {
        return List.of(
                grupoMenu("Pacientes y admisión",
                        botonMenu("CdU22 · Dar de alta paciente",
                                () -> abrirAltaPaciente(url)),
                        botonMenu("CdU23 · Modificar paciente",
                                () -> abrirModificarPaciente(url)),
                        botonMenu("CU24 · Dar de baja paciente",
                                () -> abrirBajaPaciente(url)),
                        botonMenu("CdU37 · Registrar admisión",
                                () -> abrirRegistrarAdmision(url))),
                grupoMenu("Citas y agendas",
                        botonMenu("CU1 · Consultar citas",
                                () -> abrirConsultarCitas(url)),
                        botonMenu("CU3 · Solicitar cambio de cita",
                                () -> abrirSolicitarCambioCita(url)),
                        botonMenu("CdU2 · Confirmar cita",
                                () -> abrirConfirmarCita(url)),
                        botonMenu("CdU25 · Asignar cita solicitada",
                                () -> abrirAsignarCita(url)),
                        botonMenu("CdU26 · Reprogramar cita",
                                () -> abrirReprogramarCita(url)),
                        botonMenu("CdU27 · Cancelar cita solicitada",
                                () -> abrirCancelarCita(url)),
                        botonMenu("CdU28 · Gestionar agenda médico",
                                () -> abrirGestionarAgenda(url)),
                        botonMenu("CdU31 · Gestionar huecos de agenda",
                                () -> abrirGestionarHuecos(url)),
                        botonMenu("CdU14 · Consultar estado y agenda",
                                () -> abrirConsultarEstado(url)),
                        botonMenu("CdU4 · Cancelar mi cita",
                                () -> abrirCancelarCitaPaciente(url)),
                        botonMenu("CU29 · Gestionar lista de espera",
                                () -> abrirGestionarListaEspera(url)),
                        botonMenu("CdU30 · Gestionar prioridades",
                                () -> abrirGestionarPrioridades(url))),
                grupoMenu("Pruebas e imágenes",
                        botonMenu("CdU17 · Crear imagen",
                                () -> abrirCrearImagen(url)),
                        botonMenu("CdU40 · Guardar imagen local",
                                () -> abrirGuardarImagenLocal()),
                        botonMenu("CdU19 · Consultar imagen",
                                () -> abrirConsultarImagen(url, medico())),
                        botonMenu("CdU13 · Solicitar prueba de seguimiento",
                                () -> abrirSolicitarSeguimiento(url)),
                        botonMenu("CdU20 · Registrar realización de prueba",
                                () -> abrirRealizarPrueba(url)),
                        botonMenu("CU12 · Solicitar prueba diagnóstica",
                                () -> abrirSolicitarPrueba(url)),
                        botonMenu("CdU11 · Consultar pruebas de seguimiento",
                                () -> abrirConsultarSeguimientos(url)),
                        botonMenu("CdU10 · Consultar pruebas históricas",
                                () -> abrirHistorialPruebas(url))),
                grupoMenu("Informes y notificaciones",
                        botonMenu("CdU32 · Generar informes operativos",
                                () -> abrirInformesOperativos(url)),
                        botonMenu("CdU · Crear informe",
                                () -> abrirCrearInforme(url)),
                        botonMenu("CU18 · Consultar informe",
                                () -> abrirConsultarInforme(url)),
                        botonMenu("CdU5 · Notificar",
                                () -> abrirNotificar(url)),
                        botonMenu("CdU7 · Notificar informe",
                                () -> abrirNotificarInforme(url)),
                        botonMenu("CdU8 · Comunicar incidencia",
                                () -> abrirComunicarIncidencia(url)),
                        botonMenu("CdU9 · Responder encuesta de satisfacción",
                                () -> abrirResponderEncuesta(url)),
                        botonMenu("CdU39 · Guardar informe local",
                                AplicacionCliente::abrirGuardarInformeLocal)),
                grupoMenu("Administración y supervisión",
                        botonMenu("CdU34 · Configurar roles y permisos",
                                () -> abrirConfigurarRoles(url)),
                        botonMenu("CdU33 · Configurar parámetros",
                                () -> abrirConfigurarParametros(url)),
                        botonMenu("CU36 · Generar estadísticas",
                                () -> abrirEstadisticas(url)),
                        botonMenu("CdU21 · Consultar estadísticas de mis solicitudes",
                                () -> abrirEstadisticasMedico(url))));
    }

    private static Scene escenaLogin(javafx.scene.control.TextField identificador,
            javafx.scene.control.PasswordField contrasena, javafx.scene.control.Label error,
            javafx.scene.control.Button entrar) {
        Scene escena = new Scene(pantallaLogin(identificador, contrasena, error, entrar), 420, 340);
        aplicarEstilos(escena);
        return escena;
    }

    private static VBox pantallaLogin(javafx.scene.control.TextField identificador,
            javafx.scene.control.PasswordField contrasena, javafx.scene.control.Label error,
            javafx.scene.control.Button entrar) {
        VBox formulario = new VBox(12,
                new Label("Radiodiagnóstico · Iniciar sesión"), identificador, contrasena, entrar, error);
        formulario.setPadding(new Insets(28));
        formulario.setMaxWidth(360);
        formulario.getStyleClass().add("login-panel");
        formulario.getChildren().get(0).getStyleClass().add("page-title");
        error.getStyleClass().add("status-message");

        VBox pantalla = new VBox(formulario);
        pantalla.setAlignment(Pos.CENTER);
        pantalla.setFillWidth(false);
        pantalla.getStyleClass().add("login-screen");
        return pantalla;
    }

        private static void aplicarEstilos(Scene escena) {
                escena.getStylesheets().add(AplicacionCliente.class.getResource(HOJA_ESTILOS).toExternalForm());
        }

        private static GrupoMenu grupoMenu(String titulo, Button... opciones) {
                SVGPath icono = new SVGPath();
                icono.setContent(iconoMenu(titulo));
                icono.getStyleClass().add("section-icon");
                Label encabezado = new Label(titulo, icono);
                encabezado.getStyleClass().add("section-title");
                FlowPane contenedor = new FlowPane(10, 10);
                contenedor.getStyleClass().add("menu-options");
                for (Button opcion : opciones) {
                        opcion.getStyleClass().add("menu-option");
                        opcion.setPrefWidth(300);
                        opcion.setMinHeight(62);
                        opcion.setWrapText(true);
                        contenedor.getChildren().add(opcion);
                }
                VBox panel = new VBox(12, encabezado, contenedor);
                panel.getStyleClass().add("menu-section");
                return new GrupoMenu(panel, contenedor, List.of(opciones));
        }

        private static String iconoMenu(String titulo) {
                return switch (titulo) {
                        case "Pacientes y admisión" -> "M9 0 H15 V9 H24 V15 H15 V24 H9 V15 H0 V9 H9 Z";
                        case "Citas y agendas" -> "M3 3 H7 V6 H17 V3 H21 V22 H3 Z M5 9 H9 V12 H5 Z M11 9 H15 V12 H11 Z M17 9 H19 V12 H17 Z";
                        case "Pruebas e imágenes" -> "M2 3 H22 V21 H2 Z M4 17 L9 12 L12 15 L16 10 L20 16 V19 H4 Z";
                        case "Informes y notificaciones" -> "M5 2 H15 L20 7 V22 H5 Z M15 2 V7 H20 M8 11 H17 M8 15 H17 M8 19 H15";
                        case "Administración y supervisión" -> "M10 1 H14 L15 4 L18 3 L21 6 L20 9 L23 11 V15 L20 16 L21 19 L18 22 L15 21 L14 24 H10 L9 21 L6 22 L3 19 L4 16 L1 15 V11 L4 9 L3 6 L6 3 L9 4 Z M8 13 A4 4 0 1 0 16 13 A4 4 0 1 0 8 13";
                        default -> throw new IllegalArgumentException("Categoría de menú desconocida: " + titulo);
                };
        }

        static void filtrarMenu(List<GrupoMenu> grupos, java.util.Set<String> permisos) {
                for (GrupoMenu grupo : grupos) {
                        List<Button> autorizadas = grupo.opciones.stream()
                                        .filter(opcion -> opcionAutorizada(opcion.getText(), permisos))
                                        .toList();
                        grupo.contenedor.getChildren().setAll(autorizadas);
                        grupo.panel.setVisible(!autorizadas.isEmpty());
                        grupo.panel.setManaged(!autorizadas.isEmpty());
                }
        }

        static boolean opcionAutorizada(String texto, java.util.Set<String> permisos) {
                return permisos.contains(permisoMenu(texto));
        }

        static final class GrupoMenu {
                final VBox panel;
                final FlowPane contenedor;
                final List<Button> opciones;

                private GrupoMenu(VBox panel, FlowPane contenedor, List<Button> opciones) {
                        this.panel = panel;
                        this.contenedor = contenedor;
                        this.opciones = opciones;
                }
        }

    static String permisoMenu(String texto) {
        if (texto.startsWith("CdU22") || texto.startsWith("CdU23") || texto.startsWith("CU24")
                || texto.startsWith("CdU5") || texto.startsWith("CdU7")) return "GESTIONAR_PACIENTES";
        if (texto.startsWith("CdU34")) return "GESTIONAR_ROLES_Y_PERMISOS";
        if (texto.startsWith("CdU17") || texto.startsWith("CdU40")
                || texto.startsWith("CdU · Crear informe")) return "CREAR_INFORMES_E_IMAGENES";
        if (texto.startsWith("CdU19") || texto.startsWith("CU18")) return "CONSULTAR_INFORMES_E_IMAGENES";
        if (texto.startsWith("CU1")) return "CONSULTAR_CITAS";
        if (texto.startsWith("CU3") || texto.startsWith("CdU2") || texto.startsWith("CdU4")
                || texto.startsWith("CdU9")) return "GESTIONAR_CITAS_PROPIAS";
        if (texto.startsWith("CdU13") || texto.startsWith("CU12")) return "SOLICITAR_PRUEBAS";
        if (texto.startsWith("CdU20")) return "REGISTRAR_REALIZACION";
        if (texto.startsWith("CdU11") || texto.startsWith("CdU10")) return "CONSULTAR_HISTORIAL";
        if (texto.startsWith("CdU25") || texto.startsWith("CdU26") || texto.startsWith("CdU27")) return "GESTIONAR_CITAS";
        if (texto.startsWith("CdU28") || texto.startsWith("CU29") || texto.startsWith("CdU30")) return "GESTIONAR_AGENDAS";
        if (texto.startsWith("CdU14")) return "GESTIONAR_SOLICITUDES";
        if (texto.startsWith("CdU21")) return "CONSULTAR_ESTADISTICAS";
        if (texto.startsWith("CdU8")) return "GESTIONAR_CITAS_PROPIAS";
        if (texto.startsWith("CdU33")) return "CONFIGURAR_PARAMETROS";
        if (texto.startsWith("CU36") || texto.startsWith("CdU32")) return
                texto.startsWith("CdU32") ? "GENERAR_INFORMES_OPERATIVOS" : "CONSULTAR_ESTADISTICAS";
        if (texto.startsWith("CdU37")) return "GESTIONAR_PACIENTES";
        if (texto.startsWith("CdU35")) return "AUDITAR_ACCESOS";
        return "__NO_DISPONIBLE__";
    }

    private static void abrirAuditoria(String url) {
        var vista = new es.uclm.esi.iso2.radiodiagnostico.vista.VentanaAuditoria();
        var controlador = new es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAuditoriaImpl(
                vista, new es.uclm.esi.iso2.radiodiagnostico.auditoria.ClienteAuditoriaHttp(url));
        vista.alPulsarConsultar(controlador::consultar);
        vista.alPulsarAnterior(controlador::anterior);
        vista.alPulsarSiguiente(controlador::siguiente);
        abrir(es.uclm.esi.iso2.radiodiagnostico.vista.VentanaAuditoria.TITULO, vista);
    }

    private static void abrirAltaPaciente(String url) {
        VentanaAltaPaciente vista = new VentanaAltaPaciente();

        ControladorAltaPaciente controlador =
                new ControladorAltaPacienteImpl(
                        vista,
                        new ClientePacientesHttp(url));

        vista.alPulsarAlta(controlador::darDeAlta);

        abrir(VentanaAltaPaciente.TITULO, vista);
    }

    private static void abrirInformesOperativos(String url) {
        VentanaInformesOperativos vista = new VentanaInformesOperativos();

        ControladorGenerarInforme controlador =
                new ControladorGenerarInformeImpl(
                        vista,
                        new ClienteInformesOperativosHttp(url));

        vista.alPulsarGenerar(controlador::generar);

        abrir(VentanaInformesOperativos.TITULO, vista);
    }

    private static void abrirConfigurarRoles(String url) {
        VentanaConfigurarRoles vista = new VentanaConfigurarRoles();

        ControladorConfigurarRoles controlador =
                new ControladorConfigurarRolesImpl(
                        vista,
                        new ClienteRolesHttp(url));

        vista.alCambiarRol(controlador::seleccionarRol);
        vista.alPulsarGuardar(controlador::guardar);
        vista.alPulsarRestablecer(controlador::restablecer);

        abrir(VentanaConfigurarRoles.TITULO, vista);
        controlador.cargar();
    }

    private static void abrirModificarPaciente(String url) {
        VentanaModificarPaciente vista = new VentanaModificarPaciente();

        ControladorModificarPaciente controlador =
                new ControladorModificarPacienteImpl(
                        vista,
                        new ClienteModificacionPacientesHttp(url));

        vista.alPulsarBuscar(controlador::buscar);
        vista.alPulsarGuardar(controlador::guardar);

        abrir(VentanaModificarPaciente.TITULO, vista);
    }

    private static void abrirBajaPaciente(String url) {
        VentanaBajaPaciente vista = new VentanaBajaPaciente();
        ControladorBajaPaciente controlador = new ControladorBajaPacienteImpl(
                vista,
                new ClienteModificacionPacientesHttp(url),
                new ClientePacientesHttp(url));

        vista.alPulsarBuscar(controlador::buscar);
        vista.alPulsarDarDeBaja(controlador::darDeBaja);

        abrir(VentanaBajaPaciente.TITULO, vista);
    }

    private static void abrirGuardarImagenLocal() {
        VentanaGuardarImagenLocal vista = new VentanaGuardarImagenLocal();

        ControladorGuardarImagenLocal controlador =
                new ControladorGuardarImagenLocalImpl(
                        vista,
                        new AlmacenImagenesLocalJson());

        vista.alPulsarGuardar(controlador::guardarImagen);

        abrir(VentanaGuardarImagenLocal.TITULO, vista);
    }

    private static void abrirCrearImagen(String url) {
        VentanaCrearImagen vista = new VentanaCrearImagen();

        ControladorCrearImagen controlador =
                new ControladorCrearImagenImpl(
                        vista,
                        new ClienteImagenesHttp(url));

        vista.alPulsarCrear(controlador::crearImagen);

        abrir(VentanaCrearImagen.TITULO, vista);
    }

    private static void abrirConsultarImagen(String url, String idMedico) {
        VentanaConsultarImagen vista = new VentanaConsultarImagen();
        ControladorConsultarImagen controlador =
                new ControladorConsultarImagenImpl(vista, new ClienteConsultaImagenesHttp(url), idMedico);
        vista.alPulsarBuscar(controlador::buscarImagenes);
        vista.alPulsarVer(controlador::verImagen);
        abrir(VentanaConsultarImagen.TITULO, vista);
    }

    private static void abrirAsignarCita(String url) {
        VentanaAsignarCita vista = new VentanaAsignarCita();
        ControladorAsignarCita controlador =
                new ControladorAsignarCitaImpl(vista, new ClienteCitasHttp(url));
        vista.alPulsarAsignar(controlador::asignarCita);
        vista.alPulsarRecargar(controlador::cargarSolicitudes);
        abrir(VentanaAsignarCita.TITULO, vista);
        controlador.cargarSolicitudes();
    }

    private static void abrirConfigurarParametros(String url) {
        VentanaConfigurarParametros vista = new VentanaConfigurarParametros();
        ControladorConfigurarParametros controlador =
                new ControladorConfigurarParametrosImpl(vista, new ClienteConfiguracionHttp(url));
        vista.alPulsarGuardarHorario(controlador::cambiarHorario);
        vista.alPulsarRestablecer(controlador::restablecerHorario);
        vista.alPulsarGuardarTipo(controlador::modificarTipoPrueba);
        vista.alPulsarAlta(controlador::darDeAltaTipoPrueba);
        controlador.cargar();
        abrir(VentanaConfigurarParametros.TITULO, vista);
    }

    /** CdU39 (D-033): solo cliente, no necesita la URL del servidor. */
    private static void abrirGuardarInformeLocal() {
        VentanaGuardarInformeLocal vista = new VentanaGuardarInformeLocal();
        ControladorGuardarInformeLocal controlador =
                new ControladorGuardarInformeLocalImpl(vista, new AlmacenInformesLocalJson());
        vista.alPulsarGuardar(controlador::guardarInforme);
        abrir(VentanaGuardarInformeLocal.TITULO, vista);
    }

    private static void abrirGestionarPrioridades(String url) {
        VentanaGestionarPrioridades vista = new VentanaGestionarPrioridades();
        ControladorGestionarPrioridades controlador =
                new ControladorGestionarPrioridadesImpl(vista, new ClienteGestionPrioridadesHttp(url));
        vista.alPulsarConsultar(controlador::consultarPendientes);
        vista.alPulsarCambiar(controlador::cambiarPrioridad);
        controlador.consultarPendientes();
        abrir(VentanaGestionarPrioridades.TITULO, vista);
    }

    private static void abrirGestionarListaEspera(String url) {
        VentanaGestionarListaEspera vista = new VentanaGestionarListaEspera();
        ControladorGestionarListaEspera controlador =
                new ControladorGestionarListaEsperaImpl(vista, new ClienteListaEsperaHttp(url));
        vista.alPulsarActualizar(controlador::setPrioridad);
        vista.alPulsarRecargar(controlador::cargarSolicitudPendientes);
        vista.alSeleccionarSolicitud(controlador::seleccionarSolicitud);
        controlador.cargarSolicitudPendientes();
        abrir(VentanaGestionarListaEspera.TITULO, vista);
    }

    private static void abrirReprogramarCita(String url) {
        VentanaReprogramarCita vista = new VentanaReprogramarCita();
        ControladorReprogramarCita controlador =
                new ControladorReprogramarCitaImpl(vista, new ClienteReprogramacionCitasHttp(url));
        vista.alPulsarBuscar(controlador::buscarCitas);
        vista.alPulsarReprogramar(controlador::reprogramarCita);
        abrir(VentanaReprogramarCita.TITULO, vista);
    }

    private static void abrirConsultarEstado(String url) {
        VentanaConsultarEstado vista = new VentanaConsultarEstado();
        ControladorConsultarEstado controlador =
                new ControladorConsultarEstadoImpl(vista, new ClienteConsultaEstadoHttp(url));
        ControladorGestionarSolicitudes gestor = new ControladorGestionarSolicitudesImpl(
                vista, new ClienteGestionSolicitudesHttp(url));
        vista.alPulsarSolicitudes(controlador::consultarSolicitudes);
        vista.alPulsarAgenda(controlador::consultarAgenda);
        vista.alActualizarSolicitudes(controlador::consultarSolicitudes);
        vista.alPulsarCancelarSolicitud(() -> {
            var solicitud = vista.solicitudSeleccionada();
            if (solicitud == null) {
                return;
            }
            String dniMedico = vista.obtenerDniMedico();
            if (esSolicitudSeguimiento(solicitud.origen())) {
                gestor.cancelarRepeticionSeguimiento(dniMedico, solicitud.idSeguimiento(),
                        solicitud.id(), solicitud.estado());
            } else {
                gestor.cancelarSolicitud(dniMedico, solicitud.id(), solicitud.estado());
            }
        });
        abrir(VentanaConsultarEstado.TITULO, vista);
    }

    private static boolean esSolicitudSeguimiento(String origen) {
        return "SEGUIMIENTO".equals(origen);
    }

    private static void abrirCrearInforme(String url) {
        VentanaCrearInforme vista = new VentanaCrearInforme();

        ControladorCrearInformeImpl controlador =
                new ControladorCrearInformeImpl(
                        vista,
                        new ClienteInformesHttp(url));

        vista.alPulsarCargarAntecedentes(
                () -> controlador.consultarAntecedentes(
                        vista.obtenerDniPaciente(),
                        vista.obtenerEspecialidad()));

        vista.alPulsarCrear(controlador::crearInforme);

        abrir(VentanaCrearInforme.TITULO, vista);
    }

    private static void abrirConsultarCitas(String url) {
        VentanaConsultarCitas vista = new VentanaConsultarCitas();

        ControladorConsultarCitas controlador =
                new ControladorConsultarCitasImpl(
                        vista,
                        new ClienteCitasHttp(url));

        vista.alPulsarConsultar(controlador::consultarCitas);

        abrir("Radiodiagnóstico - Consultar citas", vista);
    }

    private static void abrirSolicitarCambioCita(String url) {
        VentanaSolicitarCambioCita vista = new VentanaSolicitarCambioCita();
        ControladorSolicitarCambioCitaImpl controlador =
                new ControladorSolicitarCambioCitaImpl(
                        vista,
                        new ClienteCitasHttp(url),
                        new ClienteCambioCitasHttp(url),
                        ForkJoinPool.commonPool(),
                        Platform::runLater);
        vista.alPulsarCargar(controlador::cargarCitas);
        vista.alPulsarSolicitar(controlador::solicitarCambio);
        abrir(VentanaSolicitarCambioCita.TITULO, vista);
    }
  
    private static void abrirNotificar(String url) {
        VentanaNotificar vista = new VentanaNotificar();

        ControladorNotificar controlador =
                new ControladorNotificarImpl(
                        vista,
                        new ClienteNotificacionesHttp(url));

        vista.alPulsarEnviar(controlador::notificar);
        vista.alPulsarHistorial(controlador::verHistorial);

        abrir(VentanaNotificar.TITULO, vista);
    }

    private static void abrirNotificarInforme(String url) {
        VentanaNotificarInforme vista = new VentanaNotificarInforme();

        ControladorNotificarInforme controlador =
                new ControladorNotificarInformeImpl(
                        vista,
                        new ClienteNotificacionInformeHttp(url));

        vista.alPulsarNotificar(controlador::notificar);

        abrir(VentanaNotificarInforme.TITULO, vista);
    }

    private static void abrirConsultarInforme(String url) {
        VentanaConsultarInforme vista = new VentanaConsultarInforme();

        ControladorConsultarInforme controlador =
                new ControladorConsultarInformeImpl(
                        vista,
                        new ClienteInformesHttp(url));

        vista.alPulsarListar(controlador::listarInformes);
        vista.alSeleccionarInforme(controlador::obtenerInforme);

        abrir(VentanaConsultarInforme.TITULO, vista);
    }

    private static void abrirSolicitarSeguimiento(String url) {
        VentanaSolicitarSeguimiento vista = new VentanaSolicitarSeguimiento();

        ControladorSolicitarSeguimiento controlador =
                new ControladorSolicitarSeguimientoImpl(
                        vista,
                        new ClienteSeguimientosHttp(url));

        vista.alPulsarSolicitar(controlador::solicitar);

        abrir(VentanaSolicitarSeguimiento.TITULO, vista);
    }
  
    private static void abrirConfirmarCita(String url) {
        VentanaConfirmarCita vista = new VentanaConfirmarCita();

        ControladorConfirmarCita controlador =
                new ControladorConfirmarCitaImpl(
                        vista,
                        new ClienteConfirmacionCitasHttp(url));

        vista.alPulsarConfirmar(controlador::confirmarCita);

        abrir(VentanaConfirmarCita.TITULO, vista);
    }

    private static void abrirRealizarPrueba(String url) {
        VentanaRealizarPrueba vista = new VentanaRealizarPrueba();
        ControladorRealizarPruebaImpl controlador = new ControladorRealizarPruebaImpl(
                vista, new ClienteRealizacionPruebaHttp(url));
        vista.alPulsarBuscar(controlador::buscarCita);
        vista.alPulsarRegistrar(controlador::registrarRealizacion);
        abrir(VentanaRealizarPrueba.TITULO, vista);
    }

    private static void abrirHistorialPruebas(String url) {
        VentanaHistorialPruebas vista = new VentanaHistorialPruebas();
        ControladorHistorialPruebas controlador =
                new ControladorHistorialPruebasImpl(vista, new ClienteHistorialPruebasHttp(url));
        vista.alPulsarBuscar(controlador::consultarPruebasHistoricas);
        abrir(VentanaHistorialPruebas.TITULO, vista);
    }

    private static void abrirSolicitarPrueba(String url) {
        VentanaSolicitarPrueba vista = new VentanaSolicitarPrueba();
        ControladorSolicitarPruebaImpl controlador = new ControladorSolicitarPruebaImpl(
                vista, new ClienteSolicitudesHttp(url));
        vista.alPulsarSolicitar(controlador::solicitar);
        controlador.cargarPruebas();
        abrir(VentanaSolicitarPrueba.TITULO, vista);
    }

    private static void abrirConsultarSeguimientos(String url) {
        VentanaConsultarSeguimientos vista = new VentanaConsultarSeguimientos();

        ControladorConsultarSeguimientos controlador =
                new ControladorConsultarSeguimientosImpl(
                        vista,
                        new ClienteSeguimientosHttp(url));

        vista.alPulsarConsultar(controlador::consultarSeguimientos);

        abrir(VentanaConsultarSeguimientos.TITULO, vista);
    }

    private static void abrirCancelarCita(String url) {
        VentanaCancelarCita vista = new VentanaCancelarCita();

        ControladorCancelarCita controlador =
                new ControladorCancelarCitaImpl(
                        vista,
                        new ClienteCancelacionCitasHttp(url));

        vista.alPulsarCancelar(controlador::cancelarCita);

        abrir(VentanaCancelarCita.TITULO, vista);
    }

    private static void abrirComunicarIncidencia(String url) {
        VentanaComunicarIncidencia vista = new VentanaComunicarIncidencia();

        ControladorComunicarIncidencia controlador =
                new ControladorComunicarIncidenciaImpl(
                        vista,
                        new ClienteIncidenciasHttp(url));

        vista.alPulsarEnviar(controlador::comunicarIncidencia);
        vista.alPulsarConsultar(controlador::consultarIncidencias);

        abrir(VentanaComunicarIncidencia.TITULO, vista);
    }

    private static void abrirRegistrarAdmision(String url) {
        VentanaRegistrarAdmision vista = new VentanaRegistrarAdmision();

        ControladorRegistrarAdmision controlador =
                new ControladorRegistrarAdmisionImpl(
                        vista,
                        new ClienteAdmisionesHttp(url));

        vista.alPulsarRegistrar(controlador::registrarAdmision);
        vista.alPulsarConsultar(controlador::consultarAdmisiones);

        abrir(VentanaRegistrarAdmision.TITULO, vista);
    }

    private static void abrirGestionarHuecos(String url) {
        VentanaGestionarHuecos vista = new VentanaGestionarHuecos();

        ControladorGestionarHuecos controlador =
                new ControladorGestionarHuecosImpl(
                        vista,
                        new ClienteHuecosAgendaHttp(url));

        vista.alPulsarConsultar(controlador::consultarHuecos);
        vista.alPulsarBloquear(controlador::bloquearHueco);
        vista.alPulsarDesbloquear(controlador::desbloquearHueco);

        abrir(VentanaGestionarHuecos.TITULO, vista);
    }

    private static void abrirGestionarAgenda(String url) {
        VentanaGestionarAgenda vista = new VentanaGestionarAgenda();

        ControladorGestionarAgenda controlador =
                new ControladorGestionarAgendaImpl(
                        vista,
                        new ClienteAgendaMedicoHttp(url));

        vista.alPulsarConsultar(controlador::consultarAgenda);
        vista.alPulsarGuardar(controlador::guardarAgenda);
        vista.alPulsarCerrar(controlador::cerrarAgenda);

        abrir(VentanaGestionarAgenda.TITULO, vista);
    }

    private static void abrirCancelarCitaPaciente(String url) {
        VentanaCancelarCitaPaciente vista = new VentanaCancelarCitaPaciente();

        ControladorCancelarCitaPaciente controlador =
                new ControladorCancelarCitaPacienteImpl(
                        vista,
                        new ClienteCancelacionCitasPacienteHttp(url));

        vista.alPulsarCancelar(controlador::cancelarCita);

        abrir(VentanaCancelarCitaPaciente.TITULO, vista);
    }

    private static void abrirResponderEncuesta(String url) {
        VentanaResponderEncuesta vista = new VentanaResponderEncuesta();

        ControladorResponderEncuesta controlador =
                new ControladorResponderEncuestaImpl(
                        vista,
                        new ClienteEncuestasHttp(url));

        vista.alPulsarEnviar(controlador::enviar);

        abrir(VentanaResponderEncuesta.TITULO, vista);
    }

    private static void abrirEstadisticas(String url) {
        VentanaEstadisticas vista = new VentanaEstadisticas();
        ControladorEstadisticasImpl controlador = new ControladorEstadisticasImpl(
                vista, new ClienteEstadisticasHttp(url));
        vista.alPulsarGenerar(controlador::cargarEstadisticas);
        abrir(VentanaEstadisticas.TITULO, vista);
    }

    private static void abrirEstadisticasMedico(String url) {
        VentanaEstadisticasMedico vista = new VentanaEstadisticasMedico();

        ControladorEstadisticasMedico controlador =
                new ControladorEstadisticasMedicoImpl(
                        vista,
                        new ClienteEstadisticasMedicoHttp(url));

        vista.alPulsarConsultar(controlador::consultar);

        abrir(VentanaEstadisticasMedico.TITULO, vista);
    }

    private static Button botonMenu(String texto, Runnable accion) {
        Button boton = new Button(texto);
        boton.setMaxWidth(Double.MAX_VALUE);
        boton.setOnAction(evento -> accion.run());
        return boton;
    }

    private static void abrir(String titulo, Parent vista) {
        Stage ventana = new Stage();
        ventana.setTitle(titulo);
                Scene escena = new Scene(vista);
                aplicarEstilos(escena);
                ventana.setScene(escena);
        ventana.show();
    }

    private static String medico() {
        String medico = System.getenv("MEDICO");
        return medico == null || medico.isBlank() ? "MED-001" : medico;
    }

    private static String urlServidor() {
        String url = System.getenv("SERVIDOR_URL");

        return url == null || url.isBlank()
                ? URL_POR_DEFECTO
                : url;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
