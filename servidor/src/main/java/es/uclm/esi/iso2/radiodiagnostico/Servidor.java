
package es.uclm.esi.iso2.radiodiagnostico;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.AgendaMedicoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.BloqueoHuecoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.BloqueoHuecoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioHuecosAgendaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasHuecosAgenda;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.AuditoriaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.AuditoriaRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.AuditoriaRepositorioNoDisponible;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ProveedorIdentidadAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.auditoria.ServicioAuditoriaImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioAgendaMedicoImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAuditoria;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAgendaMedico;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.CancelacionRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasInformesOperativos;
import es.uclm.esi.iso2.radiodiagnostico.informeoperativo.ServicioInformesOperativosImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.CitaRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCambioCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConfirmacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCitaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCitaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.cita.SolicitudCambioCitaRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCancelacionCitasPacienteImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitas;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConfirmacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioConsultaEstadoImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasConsultaEstado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioReprogramacionCitasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.cita.ServicioRealizacionPruebaImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasEstadisticas;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.EncuestaRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestasImpl;
import es.uclm.esi.iso2.radiodiagnostico.encuesta.ServicioEncuestas;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfirmacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorImagenes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasNotificacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorPacientes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.controlador.Rutas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCancelacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCancelacionCitasPaciente;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasListaEspera;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasGestionPrioridades;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CambioPrioridadRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CambioPrioridadRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.CambioPrioridadRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionPrioridadesImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasCambioCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasConfirmacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasRealizacionPrueba;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasHistorialPruebas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasImagenes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasInforme;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasModificacionPacientes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorRoles;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasRoles;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasPacientes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasReprogramacionCitas;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConsultaSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasConsultaSeguimientos;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasGestionSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.informe.ImagenRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioHistorialPruebasImpl;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioImagenesImpl;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInforme;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.informe.SistemaPacsSimulado;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioListaEsperaImpl;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.NotificacionRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.PasarelaNotificacionesSimulada;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionesImpl;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificaciones;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionInformeImpl;
import es.uclm.esi.iso2.radiodiagnostico.notificacion.ServicioNotificacionCitaImpl;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.IncidenciaRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.incidencia.ServicioIncidenciasImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasIncidencias;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientes;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioModificacionPacientesImpl;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.rol.RolRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRoles;
import es.uclm.esi.iso2.radiodiagnostico.rol.ServicioRolesImpl;
import es.uclm.esi.iso2.radiodiagnostico.paciente.ServicioPacientesImpl;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.CatalogoTiposPruebaConfigurable;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ParametrosSistema;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ServicioConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ServicioConfiguracionImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.prueba.RegistroMedicosSimulado;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioConsultaSeguimientoImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimiento;
import es.uclm.esi.iso2.radiodiagnostico.prueba.ServicioSolicitudSeguimientoImpl;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.prueba.SolicitudSeguimientoRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.HistorialClinicoSimulado;
import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.SistemaAdmisionSimulado;
import es.uclm.esi.iso2.radiodiagnostico.admision.AdmisionRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.admision.ServicioAdmisionImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorAdmisiones;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasAdmisiones;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioMySql;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioSolicitudes;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.ServicioGestionSolicitudesImpl;
import es.uclm.esi.iso2.radiodiagnostico.controlador.ControladorEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.controlador.RutasEstadisticasMedico;
import es.uclm.esi.iso2.radiodiagnostico.estadisticas.ServicioEstadisticasMedicoImpl;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

/**
 * Punto de entrada del servidor: monta la API REST (D-009) e inyecta las dependencias.
 *
 * <p>Variables de entorno:
 * <ul>
 *   <li>{@code PUERTO}: puerto HTTP (por defecto 7070).</li>
 *   <li>{@code MYSQL_URL}, {@code MYSQL_USER}, {@code MYSQL_PASSWORD}: conexión a MySQL (D-010).
 *       Si no se define {@code MYSQL_URL}, los pacientes, las citas y las imágenes se guardan en memoria.</li>
 * </ul>
 *
 * <p>Las solicitudes (CdU25) están en memoria, con solicitudes de ejemplo, hasta que exista el
 * CdU12 (solicitar prueba).
 */
public final class Servidor {

    public static final int PUERTO_POR_DEFECTO = 7070;

    /**
     * Tamaño máximo de una petición. Se amplía para permitir el envío
     * de imágenes médicas en Base64.
     */
    static final long TAMANO_MAXIMO_PETICION = 30L * 1024 * 1024;

    private Servidor() {
    }

    public static void main(String[] args) {
        // Un único repositorio de pacientes: los que se dan de alta (CdU22) son los que se notifican (CdU5).
        PacienteRepositorio pacientes = repositorioPacientes();
        // CdU33 (D-026): una sola configuración, la que leen el CdU12, el CdU13, el CdU26 y el CdU28.
        ServicioConfiguracion configuracion = new ServicioConfiguracionImpl(repositorioParametros());
        // CdU14: el médico consulta las mismas solicitudes de seguimiento que crea el CdU13.
        SolicitudSeguimientoRepositorio repositorioSeguimientos =
        new SolicitudSeguimientoRepositorioEnMemoria();
        ServicioSolicitudSeguimiento seguimientos = servicioSeguimientos(repositorioSeguimientos, configuracion);

        // Un único repositorio de citas para todos los casos de uso de citas
        // (CdU1 consultar, CdU25 asignar, CdU2 confirmar...), para que vean las mismas citas.
        CitaRepositorio citas = repositorioCitas();
        // CdU28 y CdU31: las mismas agendas; los huecos bloqueados (CdU31) los respetan también la
        // asignación (CdU25) y la reprogramación (CdU26) de citas (PX-3, D-028).
        AgendaMedicoRepositorio agendas = new AgendaMedicoRepositorioEnMemoria();
        BloqueoHuecoRepositorio bloqueos = new BloqueoHuecoRepositorioEnMemoria();
        RolRepositorio repositorioRoles = new RolRepositorioEnMemoria();
        ServicioRoles roles = new ServicioRolesImpl(repositorioRoles);
        es.uclm.esi.iso2.radiodiagnostico.autenticacion.GestorSesiones sesiones =
                new es.uclm.esi.iso2.radiodiagnostico.autenticacion.GestorSesiones();
        es.uclm.esi.iso2.radiodiagnostico.autenticacion.CuentaRepositorio cuentas =
                System.getenv("MYSQL_URL") == null || System.getenv("MYSQL_URL").isBlank()
                        ? new es.uclm.esi.iso2.radiodiagnostico.autenticacion.CuentaRepositorioNoDisponible()
                        : new es.uclm.esi.iso2.radiodiagnostico.autenticacion.CuentaRepositorioMySql();
        provisionarCuentaInicial(cuentas);
        es.uclm.esi.iso2.radiodiagnostico.autenticacion.ProveedorIdentidadSesion proveedorSesion =
                new es.uclm.esi.iso2.radiodiagnostico.autenticacion.ProveedorIdentidadSesion(sesiones);
        AuditoriaRepositorio auditoriaRepositorio = repositorioAuditoria();
        ServicioAuditoria auditoria = new ServicioAuditoriaImpl(auditoriaRepositorio, roles);
        // CdU38 proporciona la identidad autenticada de la sesión a la auditoría.
        ProveedorIdentidadAuditoria identidadAuditoria = proveedorSesion;
        SolicitudRepositorio solicitudes = repositorioSolicitudes();
        ServicioSolicitudes servicioSolicitudes = new ServicioSolicitudesImpl(solicitudes, new RegistroMedicosSimulado(),
                java.time.Clock.systemDefaultZone(), configuracion);
        ServicioPacientes servicioPacientes = new ServicioPacientesImpl(pacientes);
        ServicioCitas servicioCitas = servicioCitas(solicitudes, citas, bloqueos);
        ServicioEncuestas servicioEncuestas = new ServicioEncuestasImpl(
                citas, solicitudes, repositorioEncuestas());
        SolicitudCambioCitaRepositorio cambios = repositorioCambios();
        // Las mismas imágenes para el CdU17/CdU19 y para el historial del CdU10.
        ImagenRepositorio imagenes = repositorioImagenes();
        // CdU27 (administrativo) y CdU4 (paciente) cancelan con el mismo servicio, para que sigan las
        // mismas reglas (D-016) y sus cancelaciones queden en el mismo registro.
        // CdU32: el informe operativo lee las mismas cancelaciones que registran el CdU27/CdU4 (y las agendas de arriba).
        CancelacionRepositorio registroCancelaciones = new CancelacionRepositorioEnMemoria();
        ServicioCancelacionCitas cancelacion = new ServicioCancelacionCitasImpl(citas, solicitudes,
                registroCancelaciones);
        // Los mismos informes para el CdU de informes y para el CdU7 (notificar informe).
        ServicioInforme informes = new ServicioInformeImpl(new HistorialClinicoSimulado());
        // El mismo servicio de notificaciones se reutiliza por CdU5, CdU6 y CdU7.
        ServicioNotificaciones notificaciones = new ServicioNotificacionesImpl(
                pacientes, repositorioNotificaciones(), new PasarelaNotificacionesSimulada());
        crear(
                new es.uclm.esi.iso2.radiodiagnostico.autenticacion.RutasAutenticacion(
                        new es.uclm.esi.iso2.radiodiagnostico.autenticacion.ServicioAutenticacionImpl(
                                cuentas, new es.uclm.esi.iso2.radiodiagnostico.autenticacion.HashContrasenas()),
                        sesiones, roles),
                new RutasPacientes(new ControladorPacientes(
                        servicioPacientes)),
                // CdU8: el paciente comunica incidencias; se comprueban los mismos pacientes (CdU22)
                // y las mismas citas (CdU25) que usa el resto de casos de uso.
                new RutasIncidencias(new ControladorIncidencias(new ServicioIncidenciasImpl(
                        new IncidenciaRepositorioEnMemoria(), pacientes, citas))),
                // CdU23: consultar y modificar un paciente.
                new RutasModificacionPacientes(new ControladorModificacionPacientes(
                        new ServicioModificacionPacientesImpl(pacientes))),
                // CdU32: informes operativos de ocupación de agendas, tiempos de espera y cancelaciones.
                new RutasInformesOperativos(new ControladorInformesOperativos(
                        new ServicioInformesOperativosImpl(agendas, citas, solicitudes,
                                registroCancelaciones, configuracion))),
                // CdU34: configurar roles y permisos.
                new RutasRoles(new ControladorRoles(
                        roles)),

                new RutasImagenes(new ControladorImagenes(
                        new ServicioImagenesImpl(
                                imagenes,
                                new SistemaPacsSimulado()))),

                new RutasInforme(new ControladorInforme(informes)),

                new RutasSolicitudSeguimiento(new ControladorSolicitudSeguimiento(seguimientos)),

                new RutasConsultaSeguimientos(new ControladorConsultaSeguimientos(
                        new ServicioConsultaSeguimientoImpl(seguimientos))),

                new RutasGestionSolicitudes(new ControladorGestionSolicitudes(
                        new ServicioGestionSolicitudesImpl(solicitudes, repositorioSeguimientos,
                                new RegistroMedicosSimulado()))),

                new RutasCitas(new ControladorCitas(servicioCitas)),

                new RutasCambioCitas(new ControladorCambioCitas(
                        new ServicioCambioCitasImpl(
                                citas, cambios, java.time.Clock.systemDefaultZone()))),

                new RutasConfirmacionCitas(new ControladorConfirmacionCitas(
                        new ServicioConfirmacionCitasImpl(citas))),

                new RutasReprogramacionCitas(new ControladorReprogramacionCitas(
                        new ServicioReprogramacionCitasImpl(citas, java.time.Clock.systemDefaultZone(),
                                new ServicioNotificacionCitaImpl(notificaciones), configuracion, bloqueos))),
                // CdU27: mismas citas y solicitudes que el CdU25, para cancelar lo que se ha asignado.
                new RutasCancelacionCitas(new ControladorCancelacionCitas(cancelacion)),
                // CdU4: el paciente cancela una de sus citas.
                new RutasCancelacionCitasPaciente(new ControladorCancelacionCitasPaciente(
                        new ServicioCancelacionCitasPacienteImpl(citas, cancelacion))),
                new RutasRealizacionPrueba(new ControladorRealizacionPrueba(
                        new ServicioRealizacionPruebaImpl(citas))),
                // CdU14: mismas citas y mismas solicitudes de seguimiento que el resto de casos de uso.
                new RutasConsultaEstado(new ControladorConsultaEstado(
                        new ServicioConsultaEstadoImpl(repositorioSeguimientos, solicitudes, citas,
                                new RegistroMedicosSimulado()))),

                // CdU28: agendas de los médicos sobre las mismas citas, para ver y proteger las ya asignadas.
                new RutasAgendaMedico(new ControladorAgendaMedico(
                        new ServicioAgendaMedicoImpl(agendas, citas,
                                new RegistroMedicosSimulado(), java.time.Clock.systemDefaultZone(), configuracion))),

                // CdU31: huecos de las mismas agendas del CdU28.
                new RutasHuecosAgenda(new ControladorHuecosAgenda(
                        new ServicioHuecosAgendaImpl(agendas, citas, bloqueos,
                                new RegistroMedicosSimulado()))),

                // CdU37: admisión de los pacientes que llegan a su cita (RF-27), con los mismos pacientes
                // (CdU22) y citas (CdU25) que el resto y el sistema de admisión simulado (D-030).
                new RutasAdmisiones(new ControladorAdmisiones(new ServicioAdmisionImpl(
                        citas, pacientes, new AdmisionRepositorioEnMemoria(), new SistemaAdmisionSimulado()))),

                new RutasSolicitudes(new ControladorSolicitudes(
                        new ServicioSolicitudesImpl(solicitudes, new RegistroMedicosSimulado(),
                                java.time.Clock.systemDefaultZone(), configuracion))),

                // CdU33: parámetros del sistema (D-026).
                new RutasConfiguracion(new ControladorConfiguracion(configuracion)),

                new RutasListaEspera(new ControladorListaEspera(
                        new ServicioListaEsperaImpl(servicioSolicitudes, seguimientos))),

                // CdU30: las mismas solicitudes que crea el CdU12 y cita el CdU25.
                new RutasGestionPrioridades(new ControladorGestionPrioridades(
                        new ServicioGestionPrioridadesImpl(solicitudes, repositorioCambiosPrioridad()))),

                new RutasHistorialPruebas(new ControladorHistorialPruebas(
                        new ServicioHistorialPruebasImpl(imagenes, solicitudes))),

                // CdU5: mismo repositorio de pacientes que el CdU22.
                new RutasNotificaciones(new ControladorNotificaciones(notificaciones)),

                // CdU7: avisa al paciente de su informe con el servicio de notificaciones del CdU5.
                new RutasNotificacionInforme(new ControladorNotificacionInforme(
                        new ServicioNotificacionInformeImpl(informes, notificaciones))),

                // CdU9: el paciente responde la encuesta de una de sus citas realizadas (mismas citas que el CdU20).
                new RutasEncuestas(new ControladorEncuestas(
                        servicioEncuestas)),

                new RutasAuditoria(new ControladorAuditoria(auditoria), auditoria, identidadAuditoria),
                        
                new RutasEstadisticas(new ControladorEstadisticas(
                        new ServicioEstadisticasImpl(servicioPacientes, servicioSolicitudes, seguimientos,
                                servicioCitas, servicioEncuestas))),

                // CdU21: el médico consulta las estadísticas de sus solicitudes, con las mismas solicitudes,
                // citas y seguimientos que el resto de casos de uso.
                new RutasEstadisticasMedico(new ControladorEstadisticasMedico(
                        new ServicioEstadisticasMedicoImpl(solicitudes, citas, repositorioSeguimientos,
                                new RegistroMedicosSimulado())))
        ).start(puerto());
    }

    /** Provisionamiento opt-in; jamás se crean credenciales predeterminadas. */
    private static void provisionarCuentaInicial(
            es.uclm.esi.iso2.radiodiagnostico.autenticacion.CuentaRepositorio cuentas) {
        String id = System.getenv("AUTH_BOOTSTRAP_ID");
        String clave = System.getenv("AUTH_BOOTSTRAP_PASSWORD");
        String dni = System.getenv("AUTH_BOOTSTRAP_DNI");
        String codigoRol = System.getenv("AUTH_BOOTSTRAP_ROLE");
        if (id == null && clave == null && dni == null && codigoRol == null) return;
        if (id == null || id.isBlank() || clave == null || clave.isBlank() || dni == null || dni.isBlank()
                || codigoRol == null || codigoRol.isBlank()) {
            throw new IllegalStateException("Defina AUTH_BOOTSTRAP_ID, AUTH_BOOTSTRAP_PASSWORD, AUTH_BOOTSTRAP_DNI y AUTH_BOOTSTRAP_ROLE.");
        }
        var rol = es.uclm.esi.iso2.radiodiagnostico.rol.Rol.desdeCodigo(codigoRol)
                .orElseThrow(() -> new IllegalStateException("AUTH_BOOTSTRAP_ROLE no es válido."));
        var hashes = new es.uclm.esi.iso2.radiodiagnostico.autenticacion.HashContrasenas();
        char[] secreto = clave.toCharArray();
        try {
            String salt = hashes.nuevoSalt();
            cuentas.guardarSiNoExiste(new es.uclm.esi.iso2.radiodiagnostico.autenticacion.Cuenta(
                    id.trim(), hashes.calcular(secreto, salt), salt, dni.trim(), rol, true));
        } finally { java.util.Arrays.fill(secreto, '\0'); }
    }

    /**
     * Servicio de seguimientos del CdU13. El CdU11 consulta esta misma instancia: si cada caso de
     * uso creara la suya, las solicitudes registradas no aparecerían en la consulta.
     */
    private static ServicioSolicitudSeguimiento servicioSeguimientos(
                SolicitudSeguimientoRepositorio repositorio, ParametrosSistema parametros) {
        return new ServicioSolicitudSeguimientoImpl(
                repositorio,
                // CdU33: el catálogo configurado sustituye al simulado (D-026).
                new CatalogoTiposPruebaConfigurable(parametros),
                new RegistroMedicosSimulado());
        }

    /**
     * Crea la aplicación con pacientes e informes.
     * La utilizan los tests del CdU22 y del CU16.
     */
    public static Javalin crear(ServicioPacientes servicioPacientes) {
        return crear(
                servicioPacientes,
                new ServicioInformeImpl(new HistorialClinicoSimulado()));
    }

    /**
     * Crea la aplicación con pacientes e informes.
     */
    public static Javalin crear(
            ServicioPacientes servicioPacientes,
            ServicioInforme servicioInforme) {

        return crear(
                new RutasPacientes(
                        new ControladorPacientes(servicioPacientes)),
                new RutasInforme(
                        new ControladorInforme(servicioInforme)));
    }

    /**
     * Crea la aplicación con las rutas de pacientes y citas.
     */
    public static Javalin crear(
            ServicioPacientes servicioPacientes,
            ServicioCitas servicioCitas) {

        return crear(
                new RutasPacientes(
                        new ControladorPacientes(servicioPacientes)),
                new RutasCitas(
                        new ControladorCitas(servicioCitas)));
    }

    /**
     * Crea la aplicación con los bloques de rutas indicados,
     * sin arrancarla.
     */
    public static Javalin crear(Rutas... rutas) {
        ObjectMapper json = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(json, false));
            config.http.maxRequestSize = TAMANO_MAXIMO_PETICION;
        });

        for (Rutas bloque : rutas) {
            bloque.registrar(app);
        }

        return app;
    }

    private static ServicioCitas servicioCitas(SolicitudRepositorio solicitudes,
                                                CitaRepositorio citas,
                                                BloqueoHuecoRepositorio bloqueos) {
        return new ServicioCitasImpl(
                solicitudes,
                citas,
                java.time.Clock.systemDefaultZone(),
                bloqueos
        );
    }

    private static CitaRepositorio repositorioCitas() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: las citas se guardarán en memoria."
            );
            return new CitaRepositorioEnMemoria();
        }

        return new CitaRepositorioMySql();
    }

    private static PacienteRepositorio repositorioPacientes() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: los pacientes se guardarán en memoria."
            );
            return new PacienteRepositorioEnMemoria();
        }

        return new PacienteRepositorioMySql();
    }

    private static ImagenRepositorio repositorioImagenes() {
        String url = System.getenv("MYSQL_URL");
        if (url == null || url.isBlank()) {
            System.err.println("MYSQL_URL no está definida: las imágenes se guardarán en memoria.");
            return new ImagenRepositorioEnMemoria();
        }
        return new ImagenRepositorioMySql();
    }

    private static SolicitudRepositorio repositorioSolicitudes() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: las solicitudes se guardarán en memoria."
            );
            return new SolicitudRepositorioEnMemoria();
        }

        return new SolicitudRepositorioMySql();
    }

    /** CdU5: las notificaciones van a MySQL (D-010) si está configurado. */
    private static NotificacionRepositorio repositorioNotificaciones() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: las notificaciones se guardarán en memoria."
            );
            return new NotificacionRepositorioEnMemoria();
        }

        return new NotificacionRepositorioMySql();
    }
  
    private static SolicitudCambioCitaRepositorio repositorioCambios() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: las solicitudes de cambio se guardarán en memoria.");
            return new SolicitudCambioCitaRepositorioEnMemoria();
        }

        return new SolicitudCambioCitaRepositorioMySql();
    }

    /** CdU30: el registro de cambios de prioridad va a MySQL (D-010) si está configurado. */
    private static CambioPrioridadRepositorio repositorioCambiosPrioridad() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: los cambios de prioridad se guardarán en memoria.");
            return new CambioPrioridadRepositorioEnMemoria();
        }

        return new CambioPrioridadRepositorioMySql();
    }

    /** CdU9: las encuestas van a MySQL (D-010) si está configurado. */
    private static EncuestaRepositorio repositorioEncuestas() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: las encuestas se guardarán en memoria."
            );
            return new EncuestaRepositorioEnMemoria();
        }

        return new EncuestaRepositorioMySql();
    }

    /** CdU33: los parámetros van a MySQL (D-010) si está configurado. */
    private static ParametrosRepositorio repositorioParametros() {
        String url = System.getenv("MYSQL_URL");

        if (url == null || url.isBlank()) {
            System.err.println(
                    "MYSQL_URL no está definida: los parámetros se guardarán en memoria.");
            return new ParametrosRepositorioEnMemoria();
        }

        return new ParametrosRepositorioMySql();
    }

    private static AuditoriaRepositorio repositorioAuditoria() {
        String url = System.getenv("MYSQL_URL");
        if (url == null || url.isBlank()) {
            System.err.println("MYSQL_URL no está definida: las operaciones auditadas se rechazarán.");
            return new AuditoriaRepositorioNoDisponible();
        }
        return new AuditoriaRepositorioMySql();
    }

    private static int puerto() {
        String puerto = System.getenv("PUERTO");

        return puerto == null || puerto.isBlank()
                ? PUERTO_POR_DEFECTO
                : Integer.parseInt(puerto);
    }
}
