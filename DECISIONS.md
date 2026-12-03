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

## D-020 – Gestión y cancelación de solicitudes pendientes por parte del médico

Fecha: 03/12 · It. 4 · Acta: · Issue: #130

### Contexto

El CdU15, asociado al RF-10, amplía la consulta de solicitudes y agendas contemplada en el CdU14, permitiendo al médico gestionar el estado de sus propias solicitudes.

El enunciado establece que el médico debe poder gestionar y consultar el estado de sus solicitudes y las agendas de realización disponibles, pero no concreta qué operaciones de modificación debe permitir el sistema. Por ello, se adopta una interpretación funcional acotada: permitir al médico cancelar sus solicitudes que todavía estén pendientes de cita.

Esta funcionalidad debe respetar la separación de responsabilidades con el personal administrativo, que se encarga de la asignación y cancelación de citas, la gestión de las agendas y la lista de espera.

### Decisión

1. El médico podrá cancelar únicamente las solicitudes que le pertenezcan y que todavía estén pendientes de cita. No se permitirá eliminar físicamente las solicitudes, sino cambiar su estado para conservar su histórico.
2. Para las solicitudes de pruebas diagnósticas (`SolicitudPrueba`), solo se permitirá la transición de estado `PENDIENTE` a `CANCELADA`. Las solicitudes que ya estén citadas o canceladas no podrán cancelarse mediante este caso de uso.
3. Para las solicitudes de seguimiento, se considerará cada repetición (`RepeticionSeguimiento`) como una solicitud independiente, siguiendo el criterio establecido en D-019. Se añadirá el estado `CANCELADA` a `EstadoRepeticionSeguimiento` y solo se permitirá cancelar las repeticiones que estén en estado `PENDIENTE_CITA`. Las repeticiones que ya estén citadas no podrán cancelarse mediante el CdU15.
4. El sistema deberá comprobar que el médico que solicita la operación es el propietario de la solicitud. Para ello, se utilizará el DNI del médico y el mecanismo de validación disponible en `RegistroMedicos`, siguiendo el criterio aplicado en el CdU13. Esta comprobación no sustituye a un futuro sistema de autenticación.
5. Las solicitudes diagnósticas deberán almacenar el DNI del médico que las ha creado. Por tanto, se ampliará el modelo `SolicitudPrueba` y su persistencia en base de datos, y se adaptará el CdU12 para registrar dicha información al crear una solicitud. No se atribuirán solicitudes existentes a médicos sin disponer de información fiable sobre su autoría.
6. El CdU15 no permitirá modificar la prioridad de las solicitudes, asignar o cancelar citas, ni modificar la agenda de realización. Estas operaciones corresponden a los casos de uso de gestión administrativa.
7. La agenda y el estado de las citas seguirán siendo consultables mediante el CdU14. La cancelación de una solicitud pendiente no deberá modificar citas existentes, puesto que únicamente se permitirá cuando todavía no se haya asignado una cita.

### Consecuencias

- Se conservará el histórico de solicitudes y repeticiones canceladas.
- Será necesario actualizar el modelo, los repositorios, los servicios y la persistencia de las solicitudes diagnósticas para incorporar el médico responsable.
- Se deberá ampliar `EstadoRepeticionSeguimiento` con el estado `CANCELADA`.
- El cliente deberá permitir iniciar la cancelación desde la consulta de solicitudes, solicitar confirmación al médico y actualizar el listado tras completar la operación.
- # Se mantendrá la separación entre la gestión de solicitudes del médico y la gestión administrativa de citas, agendas y listas de espera.

## D-020 · CdU15: gestionar y cancelar solicitudes propias pendientes

Fecha: 03/12 · It. 4 · Issue: #130 (#132, #133)

**Contexto:**

El CdU15, asociado al RF-10, amplía la consulta de solicitudes y agendas contemplada en el CdU14, permitiendo al médico gestionar el estado de sus propias solicitudes.

El enunciado no concreta qué operaciones de modificación debe permitir el sistema. Por ello, se adopta una interpretación funcional acotada: permitir cancelar las solicitudes propias que todavía estén pendientes de cita.

Esta funcionalidad debe respetar la separación de responsabilidades con el personal administrativo, que se encarga de la asignación y cancelación de citas, la gestión de las agendas y la lista de espera.

**Decisión:**

1. El médico podrá cancelar únicamente las solicitudes que le pertenezcan y que todavía estén pendientes de cita. No se eliminarán físicamente los registros, sino que se cambiará su estado para conservar el histórico.

2. Para las solicitudes diagnósticas (`SolicitudPrueba`), solo se permitirá la transición `PENDIENTE → CANCELADA`. Las solicitudes citadas o ya canceladas no podrán cancelarse mediante este caso de uso.

3. Para las solicitudes de seguimiento, cada repetición (`RepeticionSeguimiento`) se considerará una solicitud independiente, siguiendo D-019. Se añadirá el estado `CANCELADA` a `EstadoRepeticionSeguimiento` y solo se permitirá la transición `PENDIENTE_CITA → CANCELADA`. Cancelar una repetición no cancelará la solicitud de seguimiento completa ni sus otras repeticiones.

4. El sistema comprobará que el DNI indicado corresponde a un médico válido y que este es el propietario de la solicitud. Se reutilizará `RegistroMedicos`, siguiendo el criterio aplicado en el CdU13. Esta comprobación no sustituye a un futuro sistema de autenticación.

5. Las nuevas solicitudes diagnósticas almacenarán el DNI del médico responsable. El CdU12 recibirá explícitamente dicho DNI y lo validará con `RegistroMedicos` antes de guardar la solicitud.

6. Las solicitudes históricas cuyo médico responsable no pueda determinarse conservarán ese dato como `NULL`. No se atribuirán arbitrariamente a ningún médico.

7. El CdU15 no permitirá modificar prioridades, asignar o cancelar citas ni modificar agendas de realización. Estas operaciones corresponden a los casos de uso administrativos.

8. La agenda y el estado de las citas seguirán siendo consultables mediante el CdU14. La cancelación de una solicitud pendiente no modificará citas existentes.

9. Las rutas de cancelación devolverán:
   - `200`: operación completada.
   - `400`: datos o petición incorrectos.
   - `403`: médico no autorizado o solicitud ajena.
   - `404`: recurso inexistente.
   - `409`: estado incompatible con la cancelación.
   - `500`: error interno o de persistencia.

10. El CdU15 ampliará la interfaz de consulta del CdU14 cuando esté integrada, sin crear una segunda ventana de consulta.

**Relación con D-019:**

Esta decisión posterior amplía el alcance de D-019: las solicitudes diagnósticas podrán mostrarse cuando el CdU12 almacene el médico responsable. Las repeticiones canceladas se conservarán como histórico y dejarán de contabilizarse como pendientes.

Los registros históricos sin propietario conocido no aparecerán como solicitudes propias de ningún médico.

**Motivo:**

Permitir al médico gestionar las solicitudes que todavía no tienen cita, comprobar su propiedad y conservar el histórico sin interferir en las responsabilidades administrativas.

**Consecuencias:**

- `SolicitudPrueba`, sus repositorios y servicios deberán incluir el médico responsable.
- Se actualizarán `schema.sql` y el flujo de creación del CdU12.
- La columna `dni_medico` será nullable para conservar los registros históricos.
- Las bases de datos existentes requerirán añadir la columna mediante:

  `ALTER TABLE solicitud ADD COLUMN dni_medico VARCHAR(255) NULL;`

- `EstadoRepeticionSeguimiento` incluirá `CANCELADA`.
- El CdU14 mostrará las solicitudes diagnósticas del médico y sus estados, además de conservar las repeticiones canceladas como histórico.
- No se modificarán los POM en la rama del caso de uso. El responsable aplicará D-017 manualmente al integrar el CdU15.
