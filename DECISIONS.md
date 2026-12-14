# Decisiones del proyecto

## D-031 · CdU38: cuentas, credenciales y sesiones autenticadas

- **Fecha:** 10/12/2026 · **Contexto:** los casos de uso requieren una identidad confiable compartida entre peticiones y hoy el servidor no dispone de altas de cuentas ni de login.
- **Decisión:** las cuentas se almacenan en MySQL en la tabla `cuenta`, separadas de los registros funcionales y vinculadas por `dni_funcional` al `Rol` existente. Las contraseñas usan PBKDF2-HMAC-SHA256 con salt aleatorio y coste configurable, nunca texto plano. La primera cuenta solo se provisiona mediante las variables de entorno `AUTH_BOOTSTRAP_ID`, `AUTH_BOOTSTRAP_PASSWORD`, `AUTH_BOOTSTRAP_DNI` y `AUTH_BOOTSTRAP_ROLE`; no hay credenciales de demostración ni registro público.
- Las sesiones son tokens aleatorios de 256 bits en cookie `HttpOnly`, `SameSite=Lax`, `Secure` bajo HTTPS y duración fija de 30 minutos. El servidor conserva solo el digest del token y elimina sesiones expiradas al acceder; cerrar sesión invalida el token.
- Las peticiones modificadoras que aportan `Origin` o `Referer` deben ser del mismo origen; se rechazan con `403` si no coinciden. Los clientes nativos pueden omitir esas cabeceras.
- La autorización se consulta en cada petición mediante la misma instancia de `ServicioRoles` de CdU34. La auditoría obtiene actor y rol de esa sesión (CdU35). Los permisos CdU34 siguen siendo en memoria según la decisión existente.
- El cliente comparte un único `HttpClient` con `CookieManager` para toda la aplicación.
- **Consecuencias y límites:** ejecutar `schema.sql` en instalaciones existentes para crear `cuenta`; no hay migración de cuentas anteriores porque no existían credenciales. Si falta MySQL, la autenticación falla cerrada. La sesión se guarda en memoria del proceso, por lo que reiniciar servidor cierra todas las sesiones y no se admite despliegue distribuido sin almacenamiento compartido. El mapa de permisos por rutas necesita mantenerse al incorporar endpoints.

## D-001 · Agente para implementar

Fecha: 13/10 · It. 0 · Acta: 13/10
...

## D-002 · Estructura Maven multimódulo

Fecha: 19/10 · It. 0 · Acta: 19/10 · Issue: #12
Contexto: hay dos aplicaciones, servidor y
cliente, en un mismo repositorio.
Decisión: pom padre radiodiagnostico con dos
módulos: servidor y cliente.
Alternativas: dos repositorios; un solo módulo.
Motivo: un mvn verify construye todo y las
versiones se fijan una vez en el padre.
Consecuencias: cada módulo con su versión; al
cambiar la del padre, actualizar <parent>.
...

## D-003 · Prioridad casos de uso

Fecha: 23/10 · It. 0 · Acta: 23/10 · Issue: #4
Contexto: necesitamos un orden de prioridad para
los casos de uso.
Decisión: Asignaremos valores de prioridad del
1 al 4 siendo 1 el mas prioritario y 4 el menos.
Alternativas: asignar valores del 1 al 5

## D-004 · Organización de grupos funcionales

Fecha: 30/10 · It. 0 · Acta: 30/10 · Issue: #8

**Contexto:** necesitamos decidir cómo organizar los grupos de trabajo del proyecto, teniendo en cuenta las funciones que desempeñan el cliente y el servidor.

**Decisión:** Como hemos observado que tanto el cliente como el servidor realizan las mismas funciones, hemos decidido organizar los grupos de trabajo en función de las funcionalidades del sistema, creando así grupos funcionales en lugar de separarlos por cliente y servidor.

**Alternativas:** organizar los grupos diferenciando entre cliente y servidor.

## D-005 · Definición de la línea base

Fecha: 03/10 · It. 0 · Acta: · Issue:
**Contexto:** necesitamos concretar como vamos a organizar el trabajo.
**Decisión:** - Cada caso de uso será realizado por una persona - En un día vamos a poder realizar varios casos de uso - La jornada laboral será de 40 horas(8 horas/día durante 5 días)
**Alternativas:**

## D-006 · Reutilización del paquete informe para imágenes

Fecha: 17/11 · It. 2 · Acta: · Issue: CdU19
**Contexto:** el CdU17 (crear imagen) y el CdU19 (consultar imagen) trabajan con las mismas imágenes.
**Decisión:** - El CdU19 amplía las clases del paquete `informe` del CdU17 (Imagen, ImagenRepositorio, ServicioImagenes, ControladorImagenes) en lugar de crear otras. - En el cliente se usa una interfaz separada (`ClienteConsultaImagenes`) para no obligar al CdU17 a implementar métodos que no usa.
**Alternativas:** paquete `imagen` propio para el CdU19 (descartado: duplicaba Imagen y el repositorio).

## D-007 · Organización de paquetes: MVC por bloques funcionales

Fecha: 18/11 · It. 2 · Acta: 5 · Issue:
**Contexto:** cada miembro estaba organizando el código de una forma distinta (por capas en el CdU10, un paquete por caso de uso en el CdU22, es.uclm.radiodiagnostico.modelo en el CdU16), lo que provocaba duplicados y conflictos al integrar en develop. El enunciado pide "paquetizar" las clases, aplicar MVC y comunicar los módulos a través de interfaces.
**Decisión:** - Paquete base es.uclm.esi.iso2.radiodiagnostico en cliente y servidor. - Vista y controlador en paquetes comunes: vista/ (cliente) y controlador/ (cliente y servidor). - El modelo se agrupa por bloques funcionales, no por caso de uso: cita/, paciente/, prueba/, informe/, administracion/. - Cada bloque expone interfaces (ServicioX, XRepositorio, ClienteX, VistaX) y las implementaciones se inyectan por constructor. - Se toma como referencia la estructura del CdU25.
**Alternativas:** organización por capas (dominio/negocio/persistencia), descartada por mezclar en un mismo paquete clases de casos de uso no relacionados; un paquete por caso de uso, descartada porque duplica entidades como Cita o Imagen.

## D-008 · Tecnología para la interfaz gráfica

Fecha: 18/11 · It. 0 · Acta: 5 · Issue:

**Contexto:** necesitamos elegir una tecnología para desarrollar las interfaces gráficas del sistema, permitiendo la interacción de los usuarios con la aplicación.

**Decisión:** utilizaremos JavaFX para implementar las interfaces gráficas de la aplicación cliente.

**Alternativas:**

- Java Swing.
- JavaFX.
- Aplicación web.

**Motivo:** JavaFX permite desarrollar interfaces gráficas utilizando Java y facilita la separación entre la presentación y la lógica de la aplicación.

**Consecuencias:**

- Las interfaces gráficas se implementarán mediante JavaFX.
- La lógica de presentación se mantendrá separada de la lógica de negocio.
- El módulo cliente incorporará las dependencias necesarias para utilizar JavaFX.

---

## D-009 · Comunicación entre cliente y servidor mediante API REST

Fecha: 18/11 · It. 0 · Acta: 5 · Issue:

**Contexto:** necesitamos establecer un mecanismo de comunicación entre los módulos cliente y servidor que permita intercambiar información y mantener ambos módulos desacoplados.

**Decisión:** utilizaremos una API REST basada en HTTP para la comunicación entre cliente y servidor, intercambiando información mediante JSON y apoyada de javalin.

**Alternativas:**

- Comunicación mediante sockets Java.
- Comunicación mediante API REST.

**Motivo:** REST permite separar la implementación del cliente de la del servidor, facilitando el mantenimiento y la evolución independiente de ambos módulos.

**Consecuencias:**

- El servidor expondrá los servicios mediante una API REST.
- El cliente realizará peticiones HTTP al servidor.
- Los datos intercambiados se representarán mediante JSON.
- Los contratos de comunicación deberán estar definidos para garantizar la compatibilidad entre ambos módulos.

---

## D-010 · Sistema gestor de bases de datos

Fecha: 18/11 · It. 0 · Acta:5 · Issue:

**Contexto:** el sistema necesita almacenar y gestionar de forma persistente la información relacionada con pacientes, citas, pruebas diagnósticas y demás datos necesarios para su funcionamiento.

**Decisión:** utilizaremos MySQL como sistema gestor de bases de datos del proyecto.

**Alternativas:**

- MySQL.
- PostgreSQL.
- Apache Derby.

**Motivo:** se ha seleccionado MySQL como tecnología de almacenamiento persistente para centralizar la información del sistema y permitir su acceso desde el servidor.

**Consecuencias:**

- El servidor será responsable de gestionar las conexiones con la base de datos.
- El acceso a los datos se realizará desde la capa de persistencia.
- Se utilizarán las dependencias y configuraciones necesarias para conectar Java con MySQL.
- El cliente no accederá directamente a la base de datos.

---

## D-011 · Arreglo versionado

Fecha: 30/11 · It. 2 · Acta:7 · Issue: #88

**Contexto:** Hasta este punto hemos tenido errores al seguir el Semantic Versioning por lo que se corregirá

**Decisión:** Se ignoran las verisones anteriores y se toman las nuevas versiones como punto inicial para realizar un correcto versionado a partir de ahora

**Motivo:** Inconsistencias en el versionado

**Consecuencias:**

- El componente del servidor estará en la v0.12.0 porque se han implementado 12 funcionalidades.
- El componente del cliente estará en la v0.12.0 porque se han implementado 12 funcionalidades.
- El sistema en la primera release tendra la versión v0.1.0.

---

## D-015 · Reutilización del bloque prueba del CdU13 en el CdU11

Fecha: 22/11 · It. 2 · Acta: 21/11 · Issue: #64 (#62, #63)

**Contexto:** el CdU11 (consultar prueba de seguimiento periódica) consulta las mismas pruebas de seguimiento que crea el CdU13 (solicitar prueba de seguimiento periódica). Además valida el DNI igual que el CdU10 (consultar historial de pruebas).

**Decisión:**

- El CdU11 no crea entidades ni repositorios nuevos: reutiliza las clases del paquete `prueba` del CdU13 (`SolicitudSeguimiento`, `PeriodicidadSeguimiento`, `RepeticionSeguimiento`) y llama a `ServicioSolicitudSeguimiento.buscarPorPaciente()`.
- Solo añade un resumen para la consulta (`SeguimientoPeriodico`), su servicio (`ServicioConsultaSeguimiento`), su controlador y la ruta `GET /seguimientos`, que comparte ruta con el `POST /seguimientos` del CdU13.
- En el cliente reutiliza del CdU13 `ClienteSeguimientosHttp` (se le añade el método `consultarSeguimientos`, GET), `RepeticionSeguimiento`, `PrioridadSeguimiento` y `ErrorComunicacionException` del paquete `prueba`. La consulta tiene su propia interfaz, `ClienteConsultaSeguimientos`, que `ClienteSeguimientosHttp` implementa junto a `ClienteSeguimientos`, para no obligar a los dobles de prueba del CdU13 a implementar la consulta.
- Reutiliza del CdU10 la excepción `DniPacienteInvalidoException` (servidor) y el mensaje de sin conexión del controlador del historial (cliente).
- En `Servidor.main` el CdU11 y el CdU13 comparten la misma instancia de `ServicioSolicitudSeguimiento`, para que lo que se solicita aparezca en la consulta.

**Alternativas:** un repositorio propio de seguimientos para el CdU11 (descartada: duplicaba datos y no vería lo creado en el CdU13); añadir el GET dentro de `RutasSolicitudSeguimiento` (descartada: mezclaba dos casos de uso en una clase y provocaba conflictos al integrar).

**Consecuencias:**

- La rama del CdU11 parte de la del CdU13 y debe integrarse en `develop` después de ella.
- Si el CdU13 cambia `SolicitudSeguimiento` o `ServicioSolicitudSeguimiento`, hay que revisar `ServicioConsultaSeguimientoImpl`.

---

## D-016 · Cancelar una cita: estados y motivo

Fecha: 02/12 · It. 3 · Acta: [COMPLETAR] · Issue: #110 (#111, #112)

**Contexto:** el CdU27 cancela citas asignadas por el CdU25. El enunciado no dice qué pasa con la solicitud de la prueba, pero pide informes operativos de cancelaciones (RF-23).

**Decisión:**

- La cita no se borra: pasa a `CANCELADA`, y su solicitud también.
- Solo se cancelan citas `ASIGNADA` o `CONFIRMADA` que no hayan pasado (una `REALIZADA` del CdU20 no se puede cancelar).
- El motivo es obligatorio (máximo 200 caracteres) y se guarda en un registro de cancelaciones con la fecha.
- Una cita cancelada deja libre la sala a esa hora (`existeCitaEn` no la cuenta).
- Todo o nada: si falla guardar la solicitud o el registro, la cita vuelve a su estado.

**Alternativas:** borrar la cita (descartada: se pierden los datos para los informes); volver la solicitud a `PENDIENTE` para citarla otra vez (descartada de momento: obliga a cambiar el CdU25 y `schema.sql`, porque el id de la cita y `id_solicitud` son únicos; para cambiar la fecha ya está el CdU26).

**Motivo:** conservar el historial para los informes y no romper el CdU25.

**Consecuencias:**

- `EstadoCita` y `EstadoSolicitud` tienen el valor `CANCELADA`.
- El registro de cancelaciones está en memoria; cuando se haga el informe de cancelaciones habrá que pasarlo a MySQL.
- Queda pendiente decidir si el límite de 200 caracteres cuenta los emojis como uno (PX-1).

---

## D-017 · Política de versionado de módulos y releases

Fecha: 02/12 · It. 3 · Acta: [COMPLETAR] · Issue: [COMPLETAR]

**Contexto:** después de D-011 cada miembro subía la versión de los módulos a su manera y al integrar en `develop` había números repetidos o que iban hacia atrás. Hace falta una regla común para lo que queda de proyecto.

**Decisión:**

- Los módulos `servidor` y `cliente` suben una versión _minor_ por cada caso de uso integrado en `develop` (0.16.0 → 0.17.0 → 0.18.0...), siempre en `-SNAPSHOT` y siempre hacia delante.
- Antes de cambiar la versión, cada responsable comprueba en `develop` cuál es la última y usa la siguiente.
- El POM padre (`radiodiagnostico`) solo cambia al hacer una release: v0.1.0 (primera release) y v1.0.0 (entrega final, 15/12).
- Cada release se hace con una rama `release/x.y.z` desde `develop`, se integra en `main` con PR, se etiqueta `vx.y.z` y después `main` se integra en `develop`.
- Los `pom.xml` los cambia a mano el responsable del caso de uso, no el agente.

**Alternativas:** versionar el sistema completo por iteración (descartada: varios casos de uso por iteración se integran en días distintos); dejar que cada uno elija (descartada: es lo que provocó los conflictos).

**Motivo:** que la versión de cada módulo refleje cuántas funcionalidades tiene y evitar conflictos al integrar.

**Consecuencias:**

- Si dos ramas cogen el mismo número, la que se integra después sube al siguiente al resolver el conflicto.
- El número de versión se indica en la wiki (Implementación por caso de uso) y en la PR.

---

## D-018 · Replanificación de las iteraciones 3 a 7

Fecha: 02/12 · It. 3 · Acta: [COMPLETAR] · Issue: [COMPLETAR]

**Contexto:** según la planificación (PlanificacionPUD, Totalv2) la It3 tenía que acabar el 18/11 y la It7 el 10/12. Llevamos retraso acumulado desde la It2 y la entrega final es el 15/12.

**Decisión:**

- Se mantienen el contenido y el responsable de cada caso de uso; solo cambian las fechas de cierre:

| Iteración     | Fecha prevista | Nueva fecha       |
| ------------- | -------------- | ----------------- |
| It3           | 18/11          | 02/12 (miércoles) |
| It4           | 23/11          | 04/12 (viernes)   |
| It5           | 30/11          | 06/12 (domingo)   |
| It6           | 04/12          | 09/12 (miércoles) |
| It7           | 10/12          | [COMPLETAR]       |
| It8 / entrega | 14/12 – 15/12  | 15/12             |

- Carlos y Ana no tienen caso de uso en la It7.
- Las horas reales se siguen imputando por caso de uso en la wiki (Imputaciones) y la desviación se refleja en la página Replanificación.

**Alternativas:** reducir el alcance quitando casos de uso de prioridad 3 y 4 (descartada de momento: se revisará si la It6 tampoco llega a tiempo).

**Motivo:** llegar al 15/12 con todos los casos de uso asignados sin cambiar la entrega final.

**Consecuencias:**

- Las iteraciones quedan más cortas (2–3 días): cada PR debe estar aprobada antes de la fecha de su iteración.
- Si una iteración se retrasa, hay que actualizar esta tabla y la página Replanificación.

---

## D-019 · CdU14: de qué solicitudes ve el médico su estado

Fecha: 02/12 · It. 4 · Acta: · Issue: #

**Contexto:** el CdU14 (RF-10) pide que el médico consulte el estado de sus solicitudes. Las solicitudes de seguimiento del CdU13 guardan el médico (`dniMedico`), pero las solicitudes diagnósticas del CdU12 (`SolicitudPrueba` y la tabla `solicitud`) no lo guardan, y el CdU12 identifica al paciente con sesión, no al médico.

**Decisión:**

- El médico se identifica con su DNI y se comprueba con `RegistroMedicos`, como en el CdU13 (`UsuarioNoMedicoException` si no es médico).
- Por ahora solo se muestran las solicitudes de seguimiento del médico: cada repetición es una solicitud. Se buscan con un método nuevo, `SolicitudSeguimientoRepositorio.buscarPorMedico` (solo en memoria, que es la única implementación que existe).
- Estado de cada repetición: PENDIENTE_CITA se muestra como PENDIENTE y CITADA como CITADA. El filtro usa `EstadoSolicitud` (PENDIENTE, CITADA, CANCELADA).
- Las solicitudes diagnósticas no aparecen hasta que el CdU12 guarde el médico. Queda un `TODO(CdU12)` en `ServicioConsultaEstadoImpl`.
- No se cambian `schema.sql` ni el CdU12.
- La agenda de realización son las citas ASIGNADA y CONFIRMADA entre dos fechas (ambas incluidas), ordenadas por fecha y hora. Se busca con `CitaRepositorio.buscarEntreFechas` (en memoria y MySQL).

**Alternativas:**

- Añadir `dni_medico` a la tabla `solicitud` y a `SolicitudPrueba` (descartada de momento: obliga a cambiar el esquema y el CdU12, que hoy no conoce al médico).
- Que el médico indique también el DNI de un paciente y ver las solicitudes de ese paciente (descartada: añade un dato que el requisito no pide y las solicitudes no serían "suyas").

**Motivo:** cumplir RF-10 con lo que ya guarda el sistema, sin inventar reglas ni romper el CdU12.

**Consecuencias:**

- Si el CdU12 pasa a guardar el médico, hay que añadir las solicitudes diagnósticas en `ServicioConsultaEstadoImpl` (y una búsqueda por médico en `SolicitudRepositorio`).
- Cuando las solicitudes de seguimiento pasen a MySQL, la versión MySQL del repositorio tendrá que implementar `buscarPorMedico`.
- En `Servidor.main`, el CdU13, el CdU11 y el CdU14 comparten el mismo repositorio de solicitudes de seguimiento.

## D-020 · CdU15: gestionar y cancelar solicitudes propias pendientes

Fecha: 03/12 · It. 4 · Issue: #130 (#132, #133)

**Contexto:** el CdU15, asociado al RF-10, amplía la consulta de solicitudes y agendas del CdU14 para que el médico gestione sus propias solicitudes. El enunciado no concreta las operaciones de modificación; se adopta el alcance acotado de cancelar solicitudes propias que sigan pendientes de cita. La asignación y cancelación de citas, las agendas y las listas de espera corresponden al personal administrativo.

**Decisión:**

1. La cancelación cambia el estado y conserva el historial; no elimina físicamente la solicitud.
2. Para solicitudes diagnósticas (`SolicitudPrueba`) solo se permite `PENDIENTE → CANCELADA`. Las solicitudes citadas o ya canceladas no se pueden cancelar mediante CdU15.
3. Cada repetición (`RepeticionSeguimiento`) se trata como una solicitud independiente, siguiendo D-019. Solo se permite `PENDIENTE_CITA → CANCELADA`; las repeticiones citadas no se pueden cancelar. Cancelar una repetición no cambia las demás ni la solicitud de seguimiento completa.
4. El sistema valida que el DNI corresponda a un médico registrado y que sea propietario de la solicitud, reutilizando `RegistroMedicos` como en CdU13. Esto no sustituye al futuro inicio de sesión.
5. Las solicitudes diagnósticas nuevas guardan el DNI del médico creador. CdU12 recibe explícitamente ese DNI y lo valida con `RegistroMedicos` antes de persistir la solicitud.
6. Para solicitudes históricas sin autoría fiable, `dni_medico` permanece `NULL`; no se asigna un médico arbitrariamente.
7. CdU15 no cambia prioridades, no asigna ni cancela citas y no modifica agendas de realización; esas acciones siguen siendo administrativas.
8. La agenda y el estado de las citas continúan consultándose mediante CdU14. Cancelar una solicitud pendiente no modifica citas existentes.
9. Las rutas responden `200` al completar la operación, `400` ante datos o petición incorrectos, `403` ante médico no autorizado o solicitud ajena, `404` ante recurso inexistente, `409` ante un estado incompatible y `500` ante un error interno o de persistencia.
10. La interfaz de CdU15 se integra en la consulta del CdU14, sin crear una segunda ventana. Permite iniciar la cancelación, pedir confirmación y actualizar la lista después de completarla.

**Relación con D-019:** esta decisión posterior amplía D-019. CdU14 incluye las solicitudes diagnósticas cuando CdU12 guarda el médico responsable. Las repeticiones canceladas se conservan como historial y dejan de contar como pendientes. Los registros históricos sin propietario no aparecen como solicitudes propias.

**Motivo:** permitir al médico gestionar las solicitudes que todavía no tienen cita, conservar su historial y respetar las responsabilidades administrativas.

**Consecuencias:**

- `SolicitudPrueba`, sus repositorios y servicios incluyen el médico responsable; se actualizan `schema.sql` y el flujo de creación de CdU12.
- `dni_medico` es nullable para conservar registros históricos. Las bases de datos existentes deben aplicar la migración:

  `ALTER TABLE solicitud ADD COLUMN dni_medico VARCHAR(255) NULL;`

- `EstadoRepeticionSeguimiento` incluye `CANCELADA`.
- CdU14 muestra las solicitudes diagnósticas del médico y sus estados, además de conservar como historial las repeticiones canceladas.
- No se modifican los POM en la rama del caso de uso; el responsable aplica D-017 manualmente al integrar CdU15.


## D-021 · CdU28: agenda del médico para un día

Fecha: 04/12 · It. 4 · Issue: #PADRE

**Contexto:** el CdU28 (RF-19) pide que el personal administrativo gestione las agendas de los médicos para cada día. Hasta ahora el sistema no guarda ninguna agenda: las citas (CdU25) tienen sala y hora, pero no médico, y el CdU14 llama «agenda» a la lista de citas entre dos fechas.

**Decisión:**

1. La agenda de un médico para un día es su franja (hora de inicio y de fin) y la sala en la que pasa consulta. Un médico tiene como mucho una agenda por día: guardarla otra vez la modifica.
2. El administrativo puede **definir** (crear o modificar), **consultar** y **cerrar** la agenda de un médico para un día.
3. El médico se comprueba con `RegistroMedicos`, como en el CdU13, CdU14 y CdU15 (`UsuarioNoMedicoException` si no es médico). El DNI se compara sin espacios y en mayúsculas.
4. La franja tiene que estar dentro del horario del servicio del CdU26 (`Cita.HORA_APERTURA` 08:00 y `Cita.HORA_CIERRE` 20:00, `FueraDeHorarioException`), con inicio antes que fin y en tramos de la duración de una cita (`Cita.DURACION`, 30 min).
5. La sala es obligatoria y tiene como mucho 50 caracteres (se quitan los espacios de los extremos).
6. No se pueden definir ni cerrar agendas de días pasados; sí se pueden consultar.
7. Dos médicos no pueden tener el mismo día agendas solapadas en la misma sala (sin distinguir mayúsculas). Que una acabe cuando empieza la otra no es solaparse.
8. Las citas de una agenda son las de su sala que empiezan y terminan dentro de su franja. Al modificar una agenda no se puede dejar fuera ninguna cita `ASIGNADA` o `CONFIRMADA` que estuviera dentro; tampoco se puede cerrar si tiene alguna. Las `CANCELADA` y `REALIZADA` no cuentan.
9. Al consultar se devuelven la agenda y sus citas que no estén canceladas, ordenadas por hora.
10. API REST: `GET`, `PUT` y `DELETE /medicos/{dniMedico}/agenda/{fecha}` (fecha `aaaa-mm-dd`; cuerpo del `PUT` `{"horaInicio","horaFin","sala"}` con horas `HH:mm`). Responde `200`, `400` (datos o formato), `403` (no es médico), `404` (sin agenda ese día), `409` (solapamiento o citas que quedarían fuera) o `500` (error interno), siempre con `{"correcto","mensaje","agenda","citas"}`, como en el CdU15 (D-020).
11. Las agendas se guardan en memoria (`AgendaMedicoRepositorioEnMemoria`), como las cancelaciones del CdU27. No se cambia `schema.sql`.

**Alternativas:**

- Añadir el médico a cada cita (`dni_medico` en la tabla `cita`): descartada de momento porque obliga a cambiar el CdU25, el CdU26 y `schema.sql`.
- Varias franjas por médico y día (mañana y tarde): descartada por ahora; se puede ampliar en el CdU31 (huecos de agenda).
- Borrar las citas al cerrar la agenda: descartada; para eso están el CdU27 (cancelar) y el CdU26 (reprogramar).

**Motivo:** cumplir RF-19 reutilizando lo que ya existe (horario y duración del CdU26, citas del CdU25, médicos del CdU13) sin romper los casos de uso anteriores, y dejar preparado el CdU31.

**Consecuencias:**

- El CdU31 (gestionar huecos de agenda) calculará los huecos como los tramos de la agenda sin cita.
- Pendiente de decisión del equipo: guardar las agendas en MySQL y que el CdU25 y el CdU26 comprueben que la sala tiene agenda a esa hora.
- `Servidor.main` usa para el CdU28 el mismo repositorio de citas que el resto de casos de uso.


## D-022 · CdU6: notificación asociada a la reprogramación de una cita

Fecha: 06/12 · It. 5 · Acta: 8 · Issue: #158 (#159, #160)

**Contexto:** el CdU6 (RF-2) permite notificar al paciente cuando se modifica la fecha de una cita. El proyecto ya dispone del servicio genérico de notificaciones del CdU5, que admite los canales SMS y APLICACION y el tipo `CITA`. Además, el CdU26 contiene el punto de integración para notificar al paciente después de reprogramar una cita.

Es necesario distinguir el resultado de la reprogramación del resultado del envío de la notificación. Una cita puede haberse reprogramado correctamente aunque posteriormente no se pueda confirmar o registrar la notificación.

**Decisión:**

1. El CdU6 se integrará en el flujo de reprogramación del CdU26. La notificación se intentará únicamente después de que la cita se haya actualizado correctamente.
2. Se reutilizará el servicio genérico del CdU5 (`ServicioNotificaciones`), utilizando `TipoNotificacion.CITA`, los canales ya existentes y el repositorio compartido. No se creará un sistema de notificaciones paralelo.
3. La respuesta del servidor se ampliará para incluir un resultado explícito de la notificación, independiente del resultado de la reprogramación. El cliente no deberá deducir el estado de la notificación interpretando únicamente el texto del mensaje.
4. Si la cita queda reprogramada correctamente, el servidor responderá `200 OK`, tanto si la notificación se confirma y registra como si no se puede confirmar o registrar.
5. Se reservará `400 Bad Request` para los casos en los que la reprogramación de la cita sea rechazada.
6. Cuando no se pueda confirmar o registrar la notificación, la cita permanecerá reprogramada. El sistema informará de esta circunstancia sin afirmar que la notificación no se ha entregado, ya que el resultado del envío puede ser incierto.
7. El cliente mostrará de forma diferenciada el resultado de la reprogramación y el resultado de la notificación, evitando comunicar un fallo global cuando la cita sí haya sido reprogramada.
8. La interfaz del CdU26 se ampliará para permitir seleccionar el canal de notificación (SMS o APLICACION) y mostrar el resultado de ambas operaciones. Se reutilizará la pantalla de reprogramación existente, evitando duplicar el flujo funcional.
9. Las notificaciones confirmadas y registradas aparecerán en el historial del paciente del CdU5.
10. Se mantendrá la compatibilidad con los casos de uso CdU5, CdU7 y CdU26.

**Alternativas:**

- Considerar fallida toda la operación cuando falle la notificación: descartada, porque podría dejar al usuario creyendo que la cita no se ha reprogramado cuando sí se ha actualizado.
- Revertir la reprogramación si falla el envío: descartada, porque la notificación es una operación posterior y no debe deshacer una modificación de cita ya realizada.
- Mantener únicamente un mensaje textual sin un campo específico para la notificación: descartada, porque el cliente tendría que inferir el resultado a partir del contenido del mensaje.
- Responder con `400 Bad Request` cuando falle la notificación: descartada, porque ese código se reserva para una reprogramación rechazada.

**Motivo:** separar correctamente las dos operaciones y sus resultados, mantener la consistencia de las citas y evitar comunicar al usuario un estado de entrega que el sistema no puede garantizar.

**Consecuencias:**

- Se ampliará el resultado de reprogramación para transportar explícitamente el estado de la notificación.
- Se adaptarán los contratos compartidos entre cliente y servidor del CdU26.
- El servicio de reprogramación coordinará la actualización de la cita y el intento de notificación.
- La interfaz permitirá seleccionar el canal y distinguir el resultado de la cita del resultado del aviso.
- Se incorporarán pruebas para reprogramación correcta con notificación confirmada, notificación no confirmada o no registrada, reprogramación rechazada y errores de persistencia.
- El historial del CdU5 seguirá mostrando las notificaciones que hayan quedado registradas.
- No se modificará el esquema de base de datos ni se creará una tabla adicional para el CdU6, salvo que durante el diseño se detecte una necesidad que requiera una nueva decisión del equipo.


## D-023 · Ejecución de pruebas JavaFX en integración continua mediante Xvfb

Fecha: 06/12 · It. 5 · Acta: 8 · Issue: pendiente de seguimiento.

**Contexto:** el proyecto utiliza JavaFX para las interfaces gráficas y dispone de pruebas automatizadas de las ventanas y componentes visuales. Sin embargo, el workflow de GitHub Actions ejecuta Maven en un entorno Ubuntu sin pantalla gráfica.

La clase `JavaFxEnTests` intenta iniciar JavaFX y, cuando no dispone de un entorno gráfico, utiliza las asunciones de JUnit 5 para omitir las pruebas de las vistas. Esto provoca que parte de los tests del cliente no se ejecuten en GitHub Actions y que los resultados de cobertura de la integración continua no reflejen toda la cobertura que se puede obtener ejecutando las pruebas en un entorno gráfico.

**Decisión:**

1. Se utilizará Xvfb (X Virtual Framebuffer) para proporcionar una pantalla virtual al entorno Ubuntu de GitHub Actions.
2. El workflow `.github/workflows/maven.yml` instalará Xvfb antes de ejecutar las pruebas.
3. La ejecución de Maven se realizará dentro de la pantalla virtual mediante `xvfb-run -a mvn -B verify`.
4. Se mantendrá la ejecución completa de `mvn verify`, sin desactivar ni omitir globalmente las pruebas JavaFX.
5. Se conservará el mecanismo de seguridad de `JavaFxEnTests` para los entornos en los que JavaFX no esté disponible. La utilización de Xvfb en CI deberá evitar que las pruebas se omitan simplemente por la ausencia de una pantalla gráfica.
6. Se revisarán los resultados de GitHub Actions para comprobar que las pruebas de las vistas JavaFX se ejecutan y que los informes de JaCoCo reflejan su cobertura.
7. No se considerará que una prueba ha sido ejecutada correctamente por el simple hecho de que no haya provocado un fallo: se comprobarán los recuentos de pruebas ejecutadas, omitidas y fallidas.

**Alternativas:**

- Mantener la ejecución de Maven sin pantalla gráfica: descartada, porque provoca que las pruebas JavaFX se omitan en el entorno de integración continua.
- Desactivar las asunciones de los tests para forzar su ejecución: descartada, porque JavaFX seguiría sin disponer de un entorno gráfico y las pruebas podrían bloquearse o fallar.
- Ejecutar únicamente las pruebas no gráficas en GitHub Actions: descartada, porque dejaría sin verificar automáticamente las vistas JavaFX.

**Motivo:** conseguir que la integración continua ejecute también las pruebas de interfaz gráfica, proporcionando resultados de pruebas y cobertura más representativos del estado real del proyecto.

**Consecuencias:**

- Se modificará `.github/workflows/maven.yml` para instalar y utilizar Xvfb.
- Las pruebas JavaFX podrán ejecutarse en el entorno Ubuntu de GitHub Actions sin necesitar una pantalla física.
- Los informes de pruebas y cobertura de JaCoCo podrán incluir el código de las vistas que actualmente se omite por falta de entorno gráfico.
- Se mantendrá la compatibilidad con la ejecución local de los tests, tanto en entornos con pantalla gráfica como en entornos sin ella.
- La configuración será transversal a los módulos y casos de uso, no exclusiva del CdU6.
- Se comprobará el comportamiento del workflow después de integrar la modificación.

## D-023.2 · CdU8: incidencias comunicadas por el paciente

Fecha: 06/12 · It. 5 · Issue: #169

**Contexto:** el CdU8 (RF-05) pide que los pacientes puedan comunicar incidencias. Hasta ahora el sistema no guarda ninguna incidencia, y el paciente no tiene inicio de sesión: en los demás casos de uso del paciente (CdU1, CdU2, CdU4) se identifica con su DNI.

**Decisión:**

1. Una incidencia tiene un código (`INC-1`, `INC-2`...), el DNI del paciente, un tipo, una descripción, opcionalmente el código de la cita a la que se refiere, la fecha y hora en que se comunica y un estado. Toda incidencia nueva queda `ABIERTA`.
2. Los tipos son `CITA`, `PRUEBA`, `ATENCION` y `OTRA` (sin distinguir mayúsculas). Para el tipo `CITA` el código de la cita es obligatorio; para los demás es opcional.
3. La descripción es obligatoria y tiene como mucho 500 caracteres (se quitan los espacios de los extremos).
4. El paciente tiene que estar dado de alta (`PacienteRepositorio`, CdU22; `PacienteNoEncontradoException`, CdU23). El DNI se compara sin espacios y en mayúsculas.
5. Si se indica una cita, tiene que existir y ser del paciente. Una cita de otro paciente se trata igual que una que no existe (`CitaNoEncontradaException`), como en el CdU2 y el CdU4.
6. Primero se comprueban todos los datos y después el paciente y la cita, para no revelar si un DNI está registrado a quien manda datos incompletos.
7. El paciente puede consultar sus incidencias, de la más reciente a la más antigua.
8. API REST: `POST /pacientes/{dniPaciente}/incidencias` con `{"tipo","descripcion","idCita"}` (idCita opcional) y `GET /pacientes/{dniPaciente}/incidencias`. Responde `200`, `400` (datos), `404` (paciente o cita no encontrados) o `500` (error interno), siempre con `{"correcto","mensaje","incidencias"}`, como el CdU15 (D-020) y el CdU28 (D-021).
9. Las incidencias se guardan en memoria (`IncidenciaRepositorioEnMemoria`), como las cancelaciones del CdU27 y las agendas del CdU28. No se cambia `schema.sql`.

**Alternativas:**

- Texto libre sin tipo: descartada, porque el tipo permite clasificar las incidencias y exigir la cita cuando hace falta.
- Que el personal revise y cierre las incidencias en este mismo caso de uso: descartada, porque RF-05 solo habla de que el paciente las comunique; queda para otro caso de uso.

**Motivo:** cumplir RF-05 reutilizando los pacientes y las citas que ya existen, con las mismas reglas de privacidad que el CdU2 y el CdU4.

**Consecuencias:**

- Pendiente de decisión del equipo: guardar las incidencias en MySQL y que el personal pueda revisarlas y cerrarlas.
- `Servidor.main` usa para el CdU8 los mismos repositorios de pacientes y citas que el resto de casos de uso.

## D-024 · CdU34: roles y permisos

Fecha: 06/12 · It. 5 · Issue: #164

**Contexto:** el CdU34 (RF-25) pide que los administradores gestionen roles y permisos. Hasta ahora el sistema no tiene usuarios con rol: cada caso de uso comprueba lo suyo (por ejemplo, `RegistroMedicos` en el CdU13, CdU14, CdU15 y CdU28). El inicio de sesión es el CdU38 (It. 7).

**Decisión:**

1. Los roles son los actores del diagrama de casos de uso: `PACIENTE`, `MEDICO`, `PERSONAL_ADMINISTRATIVO` y `ADMINISTRADOR`. Son fijos: no se crean ni se borran roles.
2. Un permiso agrupa los casos de uso de un bloque funcional, por ejemplo `GESTIONAR_PACIENTES` (CdU22, CdU23 y baja), `GESTIONAR_CITAS` (CdU25, CdU26 y CdU27) o `GESTIONAR_ROLES_Y_PERMISOS` (CdU34). Hay 17 permisos.
3. Cada rol arranca con los permisos de sus casos de uso (`PermisosPorDefecto`). El médico tiene también los del paciente, porque en el diagrama hereda de él.
4. El administrador puede **consultar** todos los roles, **sustituir** los permisos de un rol y **restablecer** un rol a sus permisos por defecto.
5. El rol y los permisos se indican por su código, sin distinguir mayúsculas y sin los espacios de los extremos. Los permisos repetidos cuentan una vez. Un rol puede quedarse sin permisos.
6. El administrador no puede perder el permiso `GESTIONAR_ROLES_Y_PERMISOS`, porque nadie podría volver a dárselo.
7. API REST: `GET /roles`, `PUT /roles/{rol}/permisos` (cuerpo `{"permisos": [...]}`) y `DELETE /roles/{rol}/permisos`. Responde `200`, `400` (datos o formato), `404` (el rol no existe), `409` (el administrador perdería la gestión de roles) o `500` (error interno), siempre con `{"correcto","mensaje","roles","permisos"}`, como el CdU28 (D-021).
8. Los permisos se guardan en memoria (`RolRepositorioEnMemoria`), como las agendas del CdU28. No se cambia `schema.sql`.
9. `ServicioRoles.tienePermiso(rol, permiso)` queda disponible para que el CdU38 compruebe los permisos al iniciar sesión.

**Alternativas:**

- Roles que el administrador pueda crear y borrar: descartada; los roles salen de los actores y el resto de casos de uso cuentan con ellos.
- Un permiso por cada caso de uso (unos 40): descartada; la ventana quedaría demasiado larga y los casos de uso de un mismo bloque siempre van juntos.
- Guardar los permisos en MySQL: pendiente de decisión del equipo, igual que las agendas del CdU28.

**Motivo:** cumplir RF-25 sin tocar los casos de uso anteriores y dejar preparado el CdU38.

**Consecuencias:**

- El CdU38 asignará un rol a cada usuario al iniciar sesión y usará `tienePermiso` para dejarle entrar a cada caso de uso.
- Si se reinicia el servidor, los roles vuelven a sus permisos por defecto.


## D-025 · CdU35: auditoría de actividades y accesos a datos clínicos

Fecha: 07/12 · It. 7 · RF-26.

**Contexto:** el CdU35 requiere registrar accesos y operaciones funcionales relevantes sobre información clínica y permitir su consulta a administradores autorizados. CdU34 define `AUDITAR_ACCESOS`, pero el inicio de sesión de CdU38 todavía no está implementado en esta iteración. Las operaciones de negocio usan repositorios MySQL independientes y no comparten una transacción con la auditoría.

**Decisión:**

1. Los eventos se guardarán de forma persistente en MySQL, en una tabla propia, con identificador, instante UTC, actor y rol cuando una fuente de identidad de confianza los proporcione, acción, recurso, identificador del recurso cuando corresponda, resultado y detalle técnico breve no clínico. Las consultas se ordenan de forma determinista y usan paginación acotada.
2. Los eventos serán de solo inserción desde la aplicación. La API no expondrá edición ni borrado. No se guardarán cuerpos de peticiones, diagnósticos, informes, imágenes, credenciales, cookies ni tokens.
3. La identidad solo podrá proceder de un proveedor de identidad del servidor. Mientras CdU38 no lo integre, se guardará como desconocida; no se inferirá a partir del DNI, rol o cualquier otro campo enviado por el cliente.
4. La consulta de auditoría exigirá una identidad autenticada y que `ServicioRoles.tienePermiso(rol, AUDITAR_ACCESOS)` sea verdadero. Hasta que CdU38 proporcione esa identidad, la ruta responderá `401` y la consulta desde la interfaz quedará pendiente; no se crea un mecanismo de autenticación alternativo.
5. Se guardará un evento de inicio antes de ejecutar una operación auditada y un evento final inmutable con resultado `EXITOSA`, `RECHAZADA` o `ERROR` cuando termine. Si no se puede guardar el inicio, la operación no se ejecuta y se responde `503`. Si falla el evento final, se responde `503` indicando que el resultado de negocio puede haberse aplicado y debe comprobarse antes de repetirlo. La auditoría y la operación de negocio no son atómicas; no se afirmará que un cambio se revirtió.
6. El acceso a los datos de auditoría y los filtros se validan en el servidor. Los filtros de fecha se interpretan como instantes ISO-8601; página desde cero y tamaño limitado entre 1 y 100. No se incorporan valores de filtros al SQL salvo mediante parámetros.
7. El permiso `AUDITAR_ACCESOS` ya existente en D-024 se reutiliza sin modificar los roles por defecto.

**Alternativas:**

- Tratar un DNI o rol del JSON como identidad: descartada, porque el cliente podría atribuir acciones a otra persona o elevar permisos.
- Permitir la consulta antes de CdU38: descartada, porque hoy no se puede distinguir a un administrador autenticado.
- Ignorar fallos de persistencia de auditoría: descartada, porque expondría datos o aceptaría operaciones sin la traza exigida.
- Actualizar o borrar el evento inicial para fijar su resultado final: descartada, porque los eventos deben ser inmutables; se añade un evento final vinculado a la misma operación.
- Afirmar atomicidad entre el evento y el cambio clínico: descartada, porque los repositorios actuales abren sus propias conexiones.

**Motivo:** dejar constancia útil sin atribuciones falsas, proteger la lectura de la auditoría y explicitar los límites de consistencia del diseño existente.

**Consecuencias:**

- Se añade una tabla de auditoría y una migración `CREATE TABLE IF NOT EXISTS` para bases existentes.
- CdU38 deberá adaptar su identidad autenticada al proveedor del servidor y a la visibilidad de la opción en el cliente antes de habilitar la consulta.
- Ante fallo al guardar el evento final, el cliente recibirá un error explícito con resultado de negocio potencialmente incierto; se debe consultar el recurso antes de repetir una operación.
- Las pruebas comprobarán persistencia, filtros, orden, paginación, denegación sin identidad y por falta de permiso, y los fallos de persistencia antes y después de la operación.


## D-026 · CdU33: configurar parámetros

- **Fecha:** 08/12/2026 · **Responsable:** Roberto
- **Contexto:** RF-24 habla de tipos de prueba, protocolos, horarios, políticas de citación y prioridades. Hoy el horario son constantes de `Cita` (con un `TODO(CdU33)`) y los tipos de prueba están duplicados en dos catálogos (`CatalogoPruebas` del CdU12 y `CatalogoTiposPruebaSimulado` del CdU13). Los protocolos y las políticas de citación no existen.
- **Decisión:**
  - Son configurables el **horario de citación** (apertura, cierre y duración: 10, 15, 20, 30 o 60 min) y el **catálogo de tipos de prueba** (alta, disponible o no, admite seguimiento).
  - Hay un único catálogo para el CdU12 y el CdU13.
  - Los demás casos de uso leen los valores a través de `ParametrosSistema`, cuyos valores por defecto son los actuales (08:00-20:00, 30 min y los 5 tipos).
  - Los cambios no son retroactivos.
  - No se puede dejar el catálogo sin ningún tipo disponible.
  - Quedan fuera las prioridades (el enum se guarda en la base de datos), los protocolos, las políticas de citación y las longitudes máximas (dependen del tamaño de las columnas).
  - Rutas: `/parametros`, `/parametros/horario` y `/parametros/tipos-prueba`.
- **Consecuencias:** nuevas tablas `parametro_horario` y `tipo_prueba` en `schema.sql`. El CdU25 sigue sin comprobar el horario (pendiente).

## D-027 · CdU30: gestionar prioridades

- **Fecha:** 05/12/2026 · **Responsable:** Roberto
- **Contexto:** el CdU29 ya lista las solicitudes pendientes y cambia su prioridad, pero sin motivo, sin comprobar el estado y sin registro. Las solicitudes no guardaban ninguna fecha.
- **Decisión:**
  - El CdU30 (RF-21) solo gestiona solicitudes diagnósticas PENDIENTES; los seguimientos siguen en el CdU29.
  - Motivo obligatorio (máximo 200 caracteres). Se rechaza si la solicitud no está PENDIENTE o si la prioridad es la misma.
  - Cada cambio se registra en `cambio_prioridad` (memoria y MySQL), en una operación de todo o nada.
  - Se añade `fechaSolicitud` a `SolicitudPrueba` (`fecha_solicitud` NULL) para ordenar por antigüedad.
  - El cambio es atómico (`SolicitudRepositorio.cambiarPrioridadPendiente`).
  - Se corrige `SolicitudPrueba.conPrioridad`, que perdía el `dniMedico`.
  - Rutas: `GET /solicitudes/prioridades` y `PUT /solicitudes/{idSolicitud}/prioridad`.
- **Consecuencias:** las instalaciones MySQL existentes deben ejecutar el `ALTER TABLE` y crear `cambio_prioridad`.
## D-028 · CdU31: huecos de agenda y huecos bloqueados

Fecha: 08/12 · It. 6 · Issue: #198

**Contexto:** el CdU31 (RF-22) pide que el personal administrativo gestione los huecos de agenda. El CdU28 (D-021) ya guarda la agenda de cada médico para un día (franja y sala), y en sus consecuencias dejó dos cosas para el CdU31: calcular los huecos y que el CdU25 y el CdU26 comprueben la agenda (PX-3).

**Decisión:**

1. Un hueco es un tramo de la agenda de la duración de una cita (`Cita.DURACION`, 30 min), empezando en la hora de inicio de la agenda.
2. Cada hueco está LIBRE, OCUPADO (se solapa con una cita no cancelada de la agenda, aunque no empiece a su hora) o BLOQUEADO (el administrativo lo ha bloqueado con un motivo).
3. El administrativo puede consultar los huecos de una agenda, bloquear un hueco libre y desbloquear uno bloqueado. No se puede bloquear un hueco con cita ni uno ya bloqueado.
4. Las validaciones son las del CdU28: médico con `RegistroMedicos`, DNI sin espacios y en mayúsculas, no se bloquea ni desbloquea en días pasados (sí se consulta). La hora tiene que ser el inicio de un hueco de la agenda. El motivo es obligatorio y tiene como mucho 200 caracteres.
5. PX-3 del CdU28: el CdU25 (asignar cita) y el CdU26 (reprogramar) rechazan una cita que se solape con un hueco bloqueado de su sala. La excepción `HuecoBloqueadoException` hereda de `HuecoOcupadoException`, así que sus controladores responden igual que con un hueco ocupado sin cambiarlos. Sus constructores anteriores siguen funcionando, sin bloqueos.
6. API REST: `GET /medicos/{dniMedico}/agenda/{fecha}/huecos`, y `POST` y `DELETE /medicos/{dniMedico}/agenda/{fecha}/huecos/{hora}/bloqueo` (cuerpo del `POST` `{"motivo"}`, hora `HH:mm`). Responde `200`, `400`, `403`, `404` (sin agenda), `409` (hueco ocupado, ya bloqueado o no bloqueado) o `500`, siempre con `{"correcto","mensaje","agenda","huecos"}`, como el CdU28.
7. Los bloqueos se guardan en memoria (`BloqueoHuecoRepositorioEnMemoria`), como las agendas del CdU28. `Servidor.main` comparte el mismo repositorio de agendas entre el CdU28 y el CdU31, y el mismo de bloqueos entre el CdU31, el CdU25 y el CdU26.

**Alternativas:**

- Exigir que haya agenda para asignar o reprogramar una cita: descartada de momento porque cambia el comportamiento del CdU25 y del CdU26 y sus pruebas; queda para el equipo.
- Guardar los huecos libres en vez de calcularlos: descartada, porque se desincronizarían al asignar, cancelar o reprogramar citas.
- Una excepción nueva para el hueco bloqueado en el CdU25 y el CdU26: descartada, porque obligaría a tocar sus controladores.

**Motivo:** cumplir RF-22 reutilizando la agenda del CdU28 y cerrar el PX-3 tocando lo mínimo el código de otros casos de uso.

**Consecuencias:**

- El CdU25 y el CdU26 tienen un constructor nuevo con el repositorio de bloqueos (cambio revisado con Ana y Roberto en la PR).
- Pendiente del equipo: guardar agendas y bloqueos en MySQL y decidir si cerrar una agenda (CdU28) borra sus bloqueos.


## D-029 · CdU32: informes operativos

Fecha: 08/12 · It. 6 · RF-23

**Contexto:** el CdU32 (RF-23) pide informes operativos sobre ocupación de agendas, tiempos de espera y cancelaciones. Los datos ya existen:
- las agendas del CdU28;
- las citas de los CdU25, CdU26, CdU27 y CdU4 (las canceladas no se borran);
- la fecha de las solicitudes del CdU12/CdU30;
- el registro de cancelaciones del CdU27.

**Decisión:**

1. El informe se pide para un periodo entre dos fechas, ambas incluidas, de como mucho 366 días. Las fechas van en formato `aaaa-mm-dd`.
2. **Ocupación:** cada agenda del periodo se divide en huecos de 30 minutos (`Cita.DURACION`), redondeando hacia abajo. Un hueco está ocupado si tiene una cita no cancelada que empieza y termina dentro de la franja, en la misma sala (`AgendaMedico.contiene`). El porcentaje nunca pasa del 100 %. Las agendas salen ordenadas por día, sala y médico.
3. **Tiempo de espera:** son los días entre la fecha de la solicitud y el día de la cita, para las citas no canceladas del periodo. Si la solicitud no existe o no tiene fecha (solicitudes anteriores al CdU30), la cita se cuenta aparte como «sin fecha». Una espera negativa, que sería un dato erróneo, cuenta como 0.
4. **Cancelaciones:** son las citas canceladas sobre el total de citas del periodo, de cualquier estado. Los motivos se sacan del registro de cancelaciones de las citas del periodo, agrupados por texto sin los espacios de los extremos, con «Sin motivo» si está vacío y ordenados de más a menos veces.
5. Los porcentajes y la media llevan un decimal. Si no hay nada que contar valen 0, sin dividir por cero.
6. **API REST:** `GET /informes-operativos?desde=...&hasta=...` responde `200`, `400` (fechas) o `500` (error interno), siempre con `{"correcto","mensaje","informe"}`, como el CdU34 (D-024).
7. El informe solo lee datos. Para que vea lo mismo que el resto de casos de uso, `Servidor` comparte un único repositorio de agendas (CdU28) y uno de cancelaciones (CdU27/CdU4).
8. El cliente muestra el informe como texto. `FormatoInformeOperativo` está separado de la ventana para poder probarlo sin JavaFX.

**Alternativas:**

- Guardar los informes generados: descartada, porque se pueden volver a generar en cualquier momento a partir de los datos.
- Exportar a PDF o CSV: queda fuera de RF-23. El texto se puede copiar desde la ventana.

**Motivo:** cumplir RF-23 reutilizando los datos que ya guardan otros casos de uso, sin tocar sus reglas.

**Consecuencias:**

- Cuando esté el CdU38, solo podrá generar informes quien tenga el permiso `GENERAR_INFORMES_OPERATIVOS` (D-024).
- Las agendas y las cancelaciones siguen en memoria, así que al reiniciar el servidor el informe empieza vacío.




## D-030 · CdU37: registrar admisión

Fecha: 10/12 · It. 7 · Issue: #207

**Contexto:** el CdU37 sale del RF-27 («integrarse con otros sistemas hospitalarios: SSO, HCE, admisión, RIS/PACS»). En el acta se dejó apuntado que no estaba clara la integración con el sistema de admisión. El proyecto ya trata los sistemas externos con una interfaz y una implementación simulada: `HistorialClinico` (paquete `sistemasexternos`) y `SistemaPacs` (CdU17).

**Decisión:**

1. Registrar admisión es registrar que un paciente ha llegado a su cita: el personal administrativo indica el código de la cita y el DNI del paciente.
2. Validaciones, en este orden: cita y DNI obligatorios (sin espacios; el DNI en mayúsculas), paciente dado de alta (CdU22), cita que existe y es de ese paciente (una cita de otro paciente se trata como si no existiera, como en el CdU2, CdU4 y CdU8), cita ASIGNADA o CONFIRMADA y de hoy, y sin admisión previa.
3. La admisión se comunica al sistema de admisión del hospital con la interfaz `SistemaAdmision` (paquete `sistemasexternos`), que devuelve un número de episodio. Mientras no haya integración real se usa `SistemaAdmisionSimulado` (`EP-aaaammdd-cita`), igual que el PACS simulado. Si no responde o no da número, no se guarda nada.
4. La admisión no cambia el estado de la cita, para no tocar el CdU20 (registrar realización), que solo acepta citas ASIGNADA o CONFIRMADA.
5. Se pueden consultar las admisiones de un día, ordenadas por la hora de la cita.
6. API REST: `POST /admisiones` (cuerpo `{"idCita","dniPaciente"}`) y `GET /admisiones?fecha=aaaa-mm-dd`. Responde `200`, `400` (datos), `404` (paciente o cita), `409` (cita no admisible o ya admitida), `503` (sistema de admisión no disponible) o `500`, siempre con `{"correcto","mensaje","admision","admisiones"}`.
7. Las admisiones se guardan en memoria (`AdmisionRepositorioEnMemoria`), como las agendas del CdU28 y los bloqueos del CdU31. El guardado comprueba y guarda a la vez (`guardarSiNoExiste`), para que dos administrativos no admitan la misma cita.

**Alternativas:**

- Añadir un estado `ADMITIDA` a la cita: descartada, porque el CdU20 dejaría de aceptar las citas admitidas.
- Admitir al paciente sin cita (alta en el sistema de admisión): descartada; para eso está el CdU22.
- Dejar admitir citas de otros días: descartada; la admisión es la llegada del paciente.

**Motivo:** cumplir la parte de admisión del RF-27 reutilizando pacientes, citas y el patrón de sistemas externos simulados, sin cambiar otros casos de uso.

**Consecuencias:**

- Pendiente del equipo: guardar las admisiones en MySQL (PX-1) y qué hacer en el sistema real si se guarda dos veces o falla el guardado después de avisar al hospital (PX-2 y PX-3).
- Cuando esté el CdU38, solo podrá registrar admisiones el personal administrativo.


## D-031. Provisionamiento interactivo de cuentas de demostración para CdU38

Fecha: 12/12 · It. 7 · Issue:

**Contexto**: Para facilitar las pruebas del inicio de sesión (CdU38) y de los distintos roles del sistema, es necesario disponer de cuentas de demostración. Se busca que cualquier miembro del equipo pueda crearlas en su propia base de datos de desarrollo sin modificar el código ni configurar manualmente credenciales de conexión.

**Decisión**: Se implementará un provisionador independiente del arranque habitual del servidor que permita crear cuatro cuentas de demostración, una por cada rol del sistema: PACIENTE, MEDICO, PERSONAL_ADMINISTRATIVO y ADMINISTRADOR.

El provisionador solicitará interactivamente los datos de conexión a MySQL (URL JDBC, usuario y contraseña), ocultando la contraseña durante su introducción cuando la consola lo permita. Antes de realizar cualquier operación, exigirá una confirmación explícita del entorno de desarrollo mediante la introducción de la palabra DESARROLLO.

Las cuentas se crearán utilizando el mecanismo PBKDF2 existente para generar las sales y los hashes de las contraseñas. El proceso será idempotente: si una cuenta ya existe, no se sobrescribirán ni modificarán sus datos.

**Justificación**: Esta solución facilita la preparación de entornos locales y las pruebas de los cuatro roles, evita introducir credenciales de demostración automáticamente en instalaciones reales y permite que los integrantes del equipo utilicen el provisionador sin modificar el código fuente ni almacenar credenciales de MySQL en el proyecto.
  
  
## D-032 · CdU40: guardar imagen local

Fecha: 11/12 · It. 7 · RF-11

**Contexto:** el CdU17 (Crear imagen) necesita el servidor para guardar la imagen. Si no hay conexión, el médico pierde lo que ha preparado. El CdU40 es el equivalente para imágenes del CdU39 (Guardar informe local).

**Decisión:**
1. Caso de uso solo de cliente: no hay rutas REST ni cambios en el servidor ni en `schema.sql`.
2. Ventana propia «CdU40 · Guardar imagen local», con los mismos campos que la del CdU17 (informe, DNI del paciente, médico, tipo de prueba e imagen). No se modifica la ventana del CdU17.
3. Antes de guardar se comprueban las mismas reglas que el servidor aplica en el CdU17: campos obligatorios, DNI con letra de control, fichero no vacío y formato `.dcm`, `.png`, `.jpg` o `.jpeg`. Así el fichero se puede enviar más adelante sin que lo rechacen.
4. La imagen se guarda como JSON en UTF-8 con la estructura de `DatosImagen` (el contenido en Base64), para poder enviarla en el futuro a `POST /imagenes`.
5. La ruta se elige con `FileChooser`, con el nombre propuesto `imagen-local-<fecha>.json`, sin datos personales (RGPD). Si falta, se añade la extensión `.json`.
6. Se escribe en un temporal de la misma carpeta y se mueve sobre el destino, para no dejar a medias un fichero anterior. Si falla, se conserva el formulario.
7. En el menú, el CdU40 necesita el mismo permiso que el CdU17: `CREAR_INFORMES_E_IMAGENES` (D-024, CdU38).
8. Clases:
   - paquete `informe`: `AlmacenImagenesLocal`/`AlmacenImagenesLocalJson` y `ErrorGuardadoImagenLocalException`;
   - `ControladorGuardarImagenLocal(Impl)`;
   - `VistaGuardarImagenLocal`/`VentanaGuardarImagenLocal`.

**Alternativas descartadas:**
- Copiar solo el fichero de la imagen: se perderían el informe, el paciente y el médico.
- Integrarlo en la ventana del CdU17: obliga a modificar otro caso de uso.
- Reutilizar las clases del CdU39: todavía no está en `develop` y su almacén es solo para informes.

**Fuera de alcance:** cargar o reenviar al servidor una imagen guardada en local.


## D-033 · CdU39: guardar informe local

- **Fecha:** 10/12/2026 · **Responsable:** Roberto
- **Contexto:** el CdU16 (Crear informe), en su alternativa A5 (sin conexión con el servidor), deja pendiente guardar el informe en local. No hay especificación propia del CdU39; sale de ese A5 y de RF-11.
- **Decisión:**
  - Caso de uso solo de cliente: no hay rutas REST ni cambios en el servidor ni en `schema.sql`.
  - Ventana propia «CdU39 · Guardar informe local» con los campos del CdU16; los antecedentes se escriben a mano. No se modifica la ventana del CdU16.
  - El informe se guarda como JSON en UTF-8 con la estructura de `DatosCreacionInforme` (fechas `aaaa-mm-dd`), para poder enviarlo en el futuro a `POST /informes`.
  - La ruta se elige con `FileChooser`; nombre propuesto `informe-local-<fecha>.json`, sin datos personales (RGPD). Si falta, se añade la extensión `.json`.
  - Se escribe en un temporal de la misma carpeta y se mueve sobre el destino. La sobrescritura la confirma el diálogo del sistema.
  - La fecha se lee con `dd/MM/uuuu` estricto (`ResolverStyle.STRICT`), y una fecha mal escrita se conserva en el campo.
  - Quedan fuera cargar o reenviar al servidor un informe guardado en local.
- **Consecuencias:** no hay cambios en el servidor ni en la base de datos. El CdU16 y otras ventanas con su propio `ConversorFecha` pueden tener los fallos de fecha corregidos aquí (PX-8 y PX-10).