# CdU15 – Diseño de pruebas (RF-10)

## Alcance y fuentes

Se verifica la cancelación lógica de solicitudes propias pendientes y la conservación del resto de
sus datos. Para seguimiento se cancela únicamente la repetición seleccionada. No se prueban la
asignación ni la cancelación de citas.

La búsqueda del Tema 4 en los archivos del repositorio no encontró el PDF ni una guía local. El
diseño aplica las convenciones JUnit 5 ya usadas en docs/testing/CdU12-diseno-pruebas.md,
CdU13-diseno-pruebas.md y CdU20-diseno-pruebas.md. No se atribuyen al Tema 4 técnicas que no
puedan verificarse aquí.

## Métodos y oráculos

| Clase / método | Entradas | Salida observable | Dependencias |
|---|---|---|---|
| ServicioGestionSolicitudesImpl.cancelarSolicitud | DNI médico, id | Estado CANCELADA o excepción de datos, médico, recurso, propiedad o estado; error de persistencia propagado | SolicitudRepositorio, RegistroMedicos |
| ServicioGestionSolicitudesImpl.cancelarRepeticionSeguimiento | DNI médico, id seguimiento, id repetición | Repetición CANCELADA, las demás y la solicitud intactas; excepción de datos, médico, recurso, propiedad o estado; fallo de persistencia propagado | SolicitudSeguimientoRepositorio, RegistroMedicos |
| SolicitudRepositorioEnMemoria.buscarPorMedico | DNI médico | Solo solicitudes del médico; registros con propietario null quedan excluidos | Ninguna |
| SolicitudRepositorioEnMemoria.cancelarPendiente | id, DNI médico | true y transición única, o false sin mutar el estado | Ninguna |
| SolicitudRepositorioMySql.cancelarPendiente | id, DNI médico | true si la actualización condicional afecta una fila; false en otro caso; IllegalStateException si falla SQL | DataSource |
| RutasGestionSolicitudes | path params y estado guardado | 200, 400, 403, 404, 409 o 500 con JSON ResultadoGestionSolicitudes | Javalin, controlador, servicio |
| ServicioConsultaSeguimientoImpl | DNI y repeticiones | La repetición cancelada sigue en el histórico, pero no determina la siguiente fecha | Servicio de solicitudes, Clock |
| ClienteGestionSolicitudesHttp | DNI e identificadores | Resultado HTTP válido; ErrorComunicacionException para rechazos, respuesta mal formada o transporte | HttpClient, servidor local de prueba |
| ControladorGestionarSolicitudesImpl | médico, ids y estado visto por CdU14 | Solo confirma y envía estados cancelables; refresca tras éxito y conserva el listado en error | Cliente de gestión, vista de prueba |

## Clases de equivalencia

**Médico:** válido y registrado; desconocido; ausente o en blanco. La validación funcional usa el
RegistroMedicos ya existente. El DNI no se trata como prueba de autenticación.

**Propiedad:** DNI que coincide con el propietario; DNI de otro médico; propietario histórico
desconocido (null). Los dos últimos casos no permiten cancelar.

**Solicitud diagnóstica:** PENDIENTE (cancelable), CITADA y CANCELADA (no cancelables), id
existente/inexistente. Las identificaciones son cadenas sin límite numérico especificado; no se
aplica valores límite numéricos. null, cadena vacía y espacios son entradas inválidas comprobadas
por clases de equivalencia y conjetura de errores, no valores límite.

**Repetición:** PENDIENTE_CITA (cancelable), CITADA y CANCELADA (no cancelables), repetición
existente/inexistente y seguimiento existente/inexistente. El oráculo compara tanto la repetición
seleccionada como las no seleccionadas.

**Comunicación:** 200 JSON correcto; 4xx con mensaje; 5xx sin detalle interno; cuerpo vacío o JSON
mal formado; transporte fallido. Un 200 sin resultado correcto tampoco se interpreta como éxito.

## Valores límite y combinación

No se han definido máximos, mínimos ni intervalos numéricos para DNIs o identificadores; no se
aplica la técnica de valores límite a esos campos. Los estados se cubren mediante sus clases de
equivalencia.

No se ha aplicado pairwise: los factores relevantes son combinaciones restringidas por propiedad y
estado, y las clases relevantes se cubren directamente en pruebas independientes. No se afirma
cobertura MC/DC: las condiciones del servicio son validaciones secuenciales, no una decisión booleana
compuesta con condiciones independientes.

## Casos ejecutables

| ID | Técnica / clase | Datos concretos | Oráculo y postcondición |
|---|---|---|---|
| SG-EU-01 | Each use / servicio | Médico 00000001R, SOL-1 propia PENDIENTE | Se conserva SOL-1, paciente, médico, tipo y prioridad; estado final CANCELADA |
| SG-CE-01 | Equivalencia / propiedad | Médico 00000001R, solicitud propiedad de 00000002W | SolicitudAjenaException; no cambia el estado |
| SG-CE-02 | Equivalencia / estado y repetición | CITADA, CANCELADA; después repetir cancelación de una solicitud cancelada | Conflicto de estado; no se cambia el histórico |
| SG-CE-03 | Equivalencia / errores | Médico no registrado, id SOL-404, id en blanco | Excepción correspondiente; ningún registro nuevo |
| SG-EU-02 | Each use / repetición | SEG-1, SEG-1-1 y SEG-1-2, ambas pendientes | Solo SEG-1-1 queda cancelada; SEG-1-2 y la cabecera se conservan |
| SG-CE-04 | Equivalencia / propiedad y existencia | Médico ajeno, seguimiento inexistente, repetición inexistente y luego operación repetida | Propiedad/recurso/estado rechazados; no se mutan otras repeticiones |
| SG-EG-01 | Conjetura de errores | Repetición citada e id de repetición en blanco | Se rechazan; no hay transición |
| SG-EG-02 | Conjetura de errores / persistencia | Repositorio de seguimiento que lanza IllegalStateException al guardar | El error se propaga; el servicio no presenta éxito |
| RM-EU-01 | Each use / memoria | Propia M-1; histórica sin médico | La búsqueda por M-1 devuelve solo la propia |
| RM-EU-02 | Each use / memoria | Pendiente S-1, médico MED-1; segundo intento | Primer intento true; segundo false; registro retenido como CANCELADA |
| RG15-EU-02 | Each use / MySQL | SOL-1, médico 00000001R; UPDATE afecta una fila | La consulta incluye condición id+médico+PENDIENTE; parámetros de estado y propietario correctos |
| RM-EU-03 | Each use / MySQL | Buscar por médico 00000001R | Recupera la solicitud y el propietario guardado |
| RM-EG-01 | Conjetura / MySQL | `DataSource` lanza `SQLException` en búsqueda/cancelación | `IllegalStateException`; ningún éxito falso |
| RT-EU-01 | Each use / API | POST de cancelación a solicitud propia pendiente | 200; JSON correcto y estado persistido CANCELADA |
| RT-EU-02 | Each use / API | POST de cancelación a SEG-1-1 con dos repeticiones pendientes | 200; solo SEG-1-1 cambia a CANCELADA |
| RT-CE-01 | Equivalencia / API | Médico desconocido, id inexistente, solicitud ajena, estado citado | 403, 404, 403 y 409 respectivamente; nunca 200 |
| RT-EG-01 | Conjetura / API | El repositorio falla al cambiar el estado | 500 genérico; el error interno no llega al cliente |
| RT-EG-02 | Conjetura / controlador servidor | Servicio ausente al construir controlador | Se rechaza el objeto incompleto con NullPointerException |
| SC-EU-01 | Each use / consulta | Repetición futura marcada CANCELADA | Continúa en el resultado histórico; proximaFecha=null, estado general FINALIZADO |
| CH-EU-01 | Each use / HTTP | POST solicitud propia con ids válidos | Usa la ruta exacta y devuelve mensaje de confirmación |
| CH-EU-02 | Each use / HTTP | POST para repetición SEG-1-2 | La ruta conserva seguimiento y repetición seleccionados |
| CH-CE-01 | Equivalencia / HTTP | Respuesta 409 con JSON y mensaje | ErrorComunicacionException con el mensaje del servidor |
| CH-EG-01 | Conjetura / HTTP | DNI vacío | Error local antes de enviar |
| CH-EG-02 | Conjetura / HTTP | HTTP 500 con detalle interno y HTTP 200 vacío | Error genérico para 500; respuesta vacía no se interpreta como éxito |
| CH-EG-03 | Conjetura / HTTP | HTTP 200 con cuerpo JSON `null` | ErrorComunicacionException; no se produce NullPointerException ni éxito |
| CH-CE-02 | Equivalencia / HTTP | HTTP 200 con `correcto=false` y mensaje | ErrorComunicacionException con el mensaje; no se devuelve resultado de éxito |
| CH-CE-03 | Equivalencia / HTTP | HTTP 409 con mensaje en blanco | ErrorComunicacionException con código 409 como detalle |
| CH-CE-04 | Equivalencia / HTTP | HTTP 409 con `mensaje=null` | ErrorComunicacionException con código 409 como detalle |
| CH-EG-04 | Conjetura / HTTP | URL inválida, servidor inaccesible e interrupción | Cada error se traduce a ErrorComunicacionException; se conserva el indicador de interrupción |
| CH-EG-05 | Conjetura / HTTP | Identificador de solicitud null | ErrorComunicacionException antes de enviar |
| CH-PW-01 | Combinación de identificadores / HTTP | DNI `MED 1`, seguimiento `SEG/1`, repetición `REP 1/2` | Cada valor se codifica como un único segmento de ruta sin alterar los separadores |
| CC-EU-01 | Each use / controlador cliente | Estado PENDIENTE, confirmación afirmativa, respuesta 200 | Envía una vez, informa éxito y refresca el listado |
| CC-CE-01 | Equivalencia / controlador cliente | Solicitud/repetición con estado CITADA | No pide confirmación ni invoca el cliente HTTP |
| VB-CdU15-01 | Each use / vista JavaFX | Seleccionar una solicitud PENDIENTE y pulsar cancelar | El botón está habilitado e invoca una vez la acción configurada |
| VB-CdU15-02 | Equivalencia / vista JavaFX | Sin selección; después seleccionar una solicitud CITADA | El botón permanece deshabilitado |
| VB-CdU15-03 | Each use / vista JavaFX | Solicitud PENDIENTE seleccionada; activar y desactivar cancelación en curso | El botón se deshabilita durante el envío y vuelve a habilitarse al terminar |
| VB-CdU15-04 | Each use / vista JavaFX | Registrar y ejecutar acción de actualización | La acción del controlador se ejecuta una vez |
| AC-CdU15-01 | Each use / integración JavaFX | Pulsar la entrada CdU14 del menú de la aplicación | Se abre la `VentanaConsultarEstado` compartida, que contiene las acciones de CdU15 |

### Integración con CdU14 y CdU15

La interfaz CdU15 se integra en `VentanaConsultarEstado` del CdU14, sin crear una segunda ventana. El servicio de consulta combina solicitudes diagnósticas con repeticiones de seguimiento. Cada fila de seguimiento incluye el identificador de su solicitud padre para invocar el contrato de cancelación existente. La ventana presenta las filas sin cita como `PENDIENTE`; el servidor valida de nuevo el estado de dominio.

La implementación de SolicitudSeguimientoRepositorio disponible es en memoria; no hay tabla ni
repositorio MySQL para seguimientos que CdU15 pueda ampliar sin anticipar otra parte del modelo.
Las pruebas verifican el almacenamiento con el repositorio existente y errores al guardar. La
persistencia MySQL comprobada aquí es la de solicitudes diagnósticas.


## Integración CdU38
Las rutas de gestión bajo /medicos/{dniMedico}/... rechazan con 403 cualquier DNI distinto al de la sesión y consultan GESTIONAR_SOLICITUDES en el servidor. Las pruebas del servicio de propiedad no sustituyen una prueba HTTP con sesión autenticada.