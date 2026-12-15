# CdU35 · Matriz de cobertura de auditoría HTTP

Revisión correctiva de RF-26. La matriz se contrasta con los registradores reales de `Servidor.main` y se ejecuta en `MatrizRutasAuditoriaCdU35Test`, que instancia los bloques `Rutas...` de producción, inicia Javalin y envía una petición HTTP real por cada fila. Los controladores se sustituyen por dobles porque aquí se verifica el contrato transversal de auditoría, no la lógica funcional de los otros casos de uso.

Cada petición reconocida crea dos eventos inmutables con el mismo `idOperacion`: `INICIADA` antes del handler y el resultado HTTP después. Las respuestas HTTP menores que 400 se clasifican `EXITOSA`, 400–499 como `RECHAZADA` y 500 o superior como `ERROR`. La matriz comprueba también recurso e identificador, identidad desconocida, ausencia de datos del cuerpo clínico y exactamente dos eventos.

## Inventario completo

| ID | Registrador | Método | Ruta concreta de prueba | Acción | Recurso | ID de recurso |
|---|---|---:|---|---|---|---|
| RT-01 | RutasAgendaMedico | GET | `/medicos/MED-7/agenda/2026-12-01` | CONSULTAR_AGENDA | AGENDA | `MED-7/2026-12-01` |
| RT-02 | RutasAgendaMedico | PUT | `/medicos/MED-7/agenda/2026-12-01` | DEFINIR_AGENDA | AGENDA | `MED-7/2026-12-01` |
| RT-03 | RutasAgendaMedico | DELETE | `/medicos/MED-7/agenda/2026-12-01` | CERRAR_AGENDA | AGENDA | `MED-7/2026-12-01` |
| RT-04 | RutasCambioCitas | POST | `/citas/CIT-1/cambios` | SOLICITAR_CAMBIO_CITA | CITA | CIT-1 |
| RT-05 | RutasCancelacionCitas | POST | `/citas/CIT-1/cancelacion` | CANCELAR_CITA | CITA | CIT-1 |
| RT-06 | RutasCancelacionCitasPaciente | POST | `/citas/CIT-1/cancelacion-paciente` | CANCELAR_CITA | CITA | CIT-1 |
| RT-07 | RutasCitas | GET | `/solicitudes/pendientes` | CONSULTAR_SOLICITUDES_PENDIENTES | SOLICITUD | — |
| RT-08 | RutasCitas | POST | `/citas` | ASIGNAR_CITA | CITA | — |
| RT-09 | RutasCitas | GET | `/citas` | CONSULTAR_CITAS | CITA | — |
| RT-10 | RutasConfirmacionCitas | POST | `/citas/CIT-1/confirmacion` | CONFIRMAR_CITA | CITA | CIT-1 |
| RT-11 | RutasConsultaEstado | GET | `/medicos/MED-7/solicitudes` | CONSULTAR_SOLICITUDES_MEDICO | SOLICITUD | MED-7 |
| RT-12 | RutasConsultaEstado | GET | `/agenda` | CONSULTAR_AGENDA | AGENDA | — |
| RT-13 | RutasConsultaSeguimientos | GET | `/seguimientos` | CONSULTAR_SEGUIMIENTOS | SEGUIMIENTO | — |
| RT-14 | RutasEncuestas | POST | `/citas/CIT-1/encuesta` | RESPONDER_ENCUESTA | ENCUESTA | CIT-1 |
| RT-15 | RutasGestionPrioridades | GET | `/solicitudes/prioridades` | CONSULTAR_PRIORIDADES_SOLICITUDES | SOLICITUD | — |
| RT-16 | RutasGestionPrioridades | PUT | `/solicitudes/SOL-1/prioridad` | CAMBIAR_PRIORIDAD_SOLICITUD | SOLICITUD | SOL-1 |
| RT-17 | RutasGestionSolicitudes | POST | `/medicos/MED-7/solicitudes/SOL-1/cancelacion` | CANCELAR_SOLICITUD | SOLICITUD | SOL-1 |
| RT-18 | RutasGestionSolicitudes | POST | `/medicos/MED-7/seguimientos/SEG-1/repeticiones/REP-1/cancelacion` | CANCELAR_REPETICION_SEGUIMIENTO | SEGUIMIENTO | REP-1 |
| RT-19 | RutasHistorialPruebas | GET | `/historial` | CONSULTAR_HISTORIAL_PRUEBAS | PRUEBA | — |
| RT-20 | RutasImagenes | POST | `/imagenes` | CREAR_IMAGEN | IMAGEN | — |
| RT-21 | RutasImagenes | GET | `/pacientes/PAC-1/imagenes` | CONSULTAR_IMAGENES_PACIENTE | IMAGEN | PAC-1 |
| RT-22 | RutasImagenes | GET | `/imagenes/IMG-1` | CONSULTAR_IMAGEN | IMAGEN | IMG-1 |
| RT-23 | RutasIncidencias | POST | `/pacientes/PAC-1/incidencias` | COMUNICAR_INCIDENCIA | INCIDENCIA | PAC-1 |
| RT-24 | RutasIncidencias | GET | `/pacientes/PAC-1/incidencias` | CONSULTAR_INCIDENCIAS | INCIDENCIA | PAC-1 |
| RT-25 | RutasInforme | POST | `/informes` | CREAR_INFORME | INFORME | — |
| RT-26 | RutasInforme | GET | `/informes/antecedentes` | CONSULTAR_ANTECEDENTES | INFORME | — |
| RT-27 | RutasInforme | GET | `/informes` | CONSULTAR_INFORMES | INFORME | — |
| RT-28 | RutasInforme | GET | `/informes/INF-1` | CONSULTAR_INFORME | INFORME | INF-1 |
| RT-29 | RutasListaEspera | GET | `/solicitudes/resumenes` | CONSULTAR_LISTA_ESPERA | SOLICITUD | — |
| RT-30 | RutasListaEspera | POST | `/solicitudes/prioridad` | CAMBIAR_PRIORIDAD_SOLICITUD | SOLICITUD | — |
| RT-31 | RutasModificacionPacientes | GET | `/pacientes/PAC-1` | CONSULTAR_PACIENTE | PACIENTE | PAC-1 |
| RT-32 | RutasModificacionPacientes | PUT | `/pacientes/PAC-1` | MODIFICAR_PACIENTE | PACIENTE | PAC-1 |
| RT-33 | RutasNotificaciones | POST | `/notificaciones` | ENVIAR_NOTIFICACION | NOTIFICACION | — |
| RT-34 | RutasNotificaciones | GET | `/pacientes/PAC-1/notificaciones` | CONSULTAR_NOTIFICACIONES | NOTIFICACION | PAC-1 |
| RT-35 | RutasNotificacionInforme | POST | `/informes/INF-1/notificaciones` | ENVIAR_NOTIFICACION | NOTIFICACION | INF-1 |
| RT-36 | RutasPacientes | POST | `/pacientes` | REGISTRAR_PACIENTE | PACIENTE | — |
| RT-37 | RutasPacientes | DELETE | `/pacientes/PAC-1` | ELIMINAR_PACIENTE | PACIENTE | PAC-1 |
| RT-38 | RutasRealizacionPrueba | GET | `/citas/CIT-1` | CONSULTAR_CITA | CITA | CIT-1 |
| RT-39 | RutasRealizacionPrueba | POST | `/citas/CIT-1/realizacion` | REGISTRAR_REALIZACION_PRUEBA | PRUEBA | CIT-1 |
| RT-40 | RutasReprogramacionCitas | GET | `/citas/busqueda` | CONSULTAR_CITAS | CITA | — |
| RT-41 | RutasReprogramacionCitas | POST | `/citas/CIT-1/reprogramacion` | REPROGRAMAR_CITA | CITA | CIT-1 |
| RT-42 | RutasRoles | GET | `/roles` | CONSULTAR_ROLES | ROL | — |
| RT-43 | RutasRoles | PUT | `/roles/ADMINISTRADOR/permisos` | CONFIGURAR_PERMISOS | ROL | ADMINISTRADOR |
| RT-44 | RutasRoles | DELETE | `/roles/ADMINISTRADOR/permisos` | RESTABLECER_PERMISOS | ROL | ADMINISTRADOR |
| RT-45 | RutasSolicitudes | GET | `/pruebas-disponibles` | CONSULTAR_PRUEBAS_DISPONIBLES | PRUEBA | — |
| RT-46 | RutasSolicitudes | POST | `/solicitudes` | SOLICITAR_PRUEBA | SOLICITUD | — |
| RT-47 | RutasSolicitudSeguimiento | POST | `/seguimientos` | SOLICITAR_SEGUIMIENTO | SEGUIMIENTO | — |
| RT-48 | RutasAuditoria | GET | `/auditoria` | CONSULTAR_AUDITORIA | AUDITORIA | — |

Las entradas ejecutables están en [`matriz-rutas-auditoria.csv`](../../servidor/src/test/resources/cdu35/matriz-rutas-auditoria.csv); la prueba compara cada fila contra las rutas Javalin registradas por las clases anteriores.

## Fallos, duplicados y rutas no funcionales

- En las 48 rutas funcionales verificadas se esperan dos eventos por petición y un único identificador de operación compartido. La prueba falla si no hay pareja, si hay duplicados o si un parámetro de ruta anidada produce recurso/ID incorrectos.
- `/health` se añade solo como ruta sintética no funcional para comprobar que una ruta que no pertenece a los recursos auditables no genera eventos. El servidor actual no declara una ruta de salud de producción.
- Una URL sin coincidencia con una ruta registrada no pasa por los hooks `beforeMatched/afterMatched`; por tanto, un 404 de enrutamiento no produce evento. Las rutas que sí existen y responden 4xx/5xx sí guardan resultado final.
- Fallo del evento inicial: respuesta 503 y `skipRemainingHandlers`; el handler no se ejecuta ni hay evento final huérfano. Evidencia: `RutasAuditoriaCdU35Test.auditoriaNoDisponibleBloqueaOperacion` y `FiltroAuditoriaHttpTest.fallaInicioCierraRuta`.
- Fallo del evento final: respuesta 503 explica que el resultado de negocio puede haberse aplicado; el evento inicial permanece y no se reintenta la operación. Evidencia: `FiltroAuditoriaHttpTest.fallaFinalExplicaEstadoPosible`.
- La identidad se captura una vez desde `ProveedorIdentidadAuditoria` y se reutiliza en ambos eventos. Los parámetros `actor`/`rol` de la URL no se convierten en identidad: `RutasAuditoriaCdU35Test.identidadConfiableSeCapturaUnaVez` verifica proveedor, actor de ambos eventos y consulta autorizada.
- El cliente valida también el código HTTP: una respuesta fuera de 2xx no puede presentarse como éxito aunque el JSON tenga `correcto=true`. Los 400/401/403/503 preservan el mensaje seguro del servidor y los estados de error con cuerpo inválido usan mensajes genéricos. Evidencia: `ClienteAuditoriaHttpTest.respuestasHttpDeErrorNoSePresentanComoExito`, `estadoHttpPrimaSobreElCuerpo` y casos de JSON/transporte mal formado.

## Datos sensibles e inmutabilidad

Los eventos contienen metadatos de operación y un detalle fijo con el código HTTP; no se copian cuerpo, query completa, diagnóstico, informe, imagen, token, cookie ni mensaje de excepción. La prueba de matriz inyecta `SENTINEL-CLINICO` en el cuerpo y confirma que no aparece en los detalles.

La aplicación solo expone `guardar` (INSERT) y consultas. No hay endpoints de modificación/borrado ni se actualiza el evento inicial: inicio y resultado final son filas nuevas relacionadas por `id_operacion`. `schema.sql` declara clave primaria, campos obligatorios e índices de instante, operación, actor y acción/recurso. Esta garantía es de la aplicación; una cuenta MySQL con `UPDATE`/`DELETE` aún podría alterar filas. La restricción efectiva requiere conceder al usuario de aplicación permisos `SELECT` e `INSERT` sobre `evento_auditoria` y negar `UPDATE`/`DELETE`.

## Identidad y acceso de consulta

La integración de `Servidor.main` usa un proveedor vacío hasta CdU38: actor y rol quedan desconocidos y `/auditoria` devuelve 401. Una identidad fiable sin `AUDITAR_ACCESOS` recibe 403; una identidad con permiso puede consultar. El servicio verifica rol y permiso antes de consultar el repositorio. No se crea identidad provisional ni se acepta identidad enviada por el cliente.

## Persistencia y migración

`buscar` y `contar` construyen la misma cláusula WHERE y enlazan valores con `PreparedStatement`; el orden es determinista (`instante_utc DESC, id DESC`), con límite y offset. La consulta de página usa ahora una conexión, una transacción `REPEATABLE_READ`, y ejecuta filas y total bajo la misma vista de lectura. Errores SQL revierten la transacción y se comunican como `ErrorAuditoriaException`. Las pruebas usan dobles JDBC, sin servidor MySQL externo.

`CREATE TABLE IF NOT EXISTS` permite ejecutar el esquema varias veces y crear la tabla en una instalación nueva. No migra ni reconcilia una tabla preexistente con estructura antigua: `IF NOT EXISTS` omite el DDL si ya existe. Si la tabla se hubiera desplegado previamente con otra estructura, hace falta una migración `ALTER TABLE` versionada; no se puede afirmar que el esquema actual migre automáticamente bases existentes.

## Dependencias y límites conocidos

- CdU38 debe proporcionar una identidad autenticada fiable y conectar la visibilidad/navegación de auditoría en la aplicación. La consulta queda cerrada con 401 en la configuración actual.
- La consulta HTTP del cliente usa `sendAsync`; el controlador aplica los resultados en el hilo JavaFX y bloquea consultas/navegación duplicadas mientras hay una petición.
- El cliente distingue los errores funcionales HTTP del fallo de transporte y no muestra como éxito un cuerpo que contradiga el estado HTTP.
- No se afirma atomicidad entre operación de negocio y eventos: son escrituras distintas. Si falla el evento final, el endpoint devuelve incertidumbre explícita para evitar que el cliente interprete un éxito o reintente automáticamente.

## Resultado de la validación

Validación final ejecutada desde la raíz con `mvn clean verify` el 8 de diciembre de 2026: `BUILD SUCCESS`. Maven reportó 3510 pruebas en `servidor` (0 fallos, 0 errores, 17 omitidas preexistentes) y 2571 en `cliente` (0 fallos, 0 errores, 0 omitidas). La matriz aportó 49 ejecuciones: 48 rutas funcionales y una ruta sintética no funcional.

JaCoCo reportó cobertura global de líneas de 84,77 % en `servidor` (3418/4032) y 85,47 % en `cliente` (4146/4851). En las clases principales del CdU35: `FiltroAuditoriaHttp` 93,0 % (159/171 líneas); `RutasAuditoria` 89,7 % (26/29); `AuditoriaRepositorioMySql` 84,4 % (92/109); cliente `ClienteAuditoriaHttp` 79,4 % (50/63); `ControladorAuditoriaImpl` 84,1 % (53/63); `VentanaAuditoria` 83,3 % (90/108). Las tres comprobaciones JaCoCo globales del servidor y cliente se cumplieron. El chequeo adicional legado de CdU22 sigue avisando por `ControladorAltaPacienteImpl` (68 % líneas y 50 % ramas); no pertenece al CdU35 y no se cambió su regla.

Maven conserva el aviso preexistente por dos declaraciones de `maven-surefire-plugin` en el POM raíz. Los tests del CdU35 que inicializan JavaFX también pueden emitir el aviso de configuración de JavaFX cargada desde un módulo sin nombre; no causó fallos ni omisiones adicionales.
