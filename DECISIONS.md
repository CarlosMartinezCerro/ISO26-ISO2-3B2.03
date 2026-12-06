# Decisiones del proyecto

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


## D-023 · CdU8: incidencias comunicadas por el paciente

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