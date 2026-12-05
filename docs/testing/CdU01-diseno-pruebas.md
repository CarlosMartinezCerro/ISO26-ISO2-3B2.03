# CdU01 · Consultar cita: diseño de las pruebas

Requisito: RF-01, consultar las citas del paciente identificado. Este documento diseña las pruebas unitarias con las técnicas indicadas para T.4 en el encargo y sigue la organización del diseño CdU22. La especificación de T.4 adjunta no pudo extraerse en esta sesión; por ello no atribuyo al PDF reglas adicionales a las técnicas solicitadas.

## Alcance y convenciones

La operación de consulta entrega las citas asociadas al DNI guardado en la sesión del paciente. No modifica citas. El contrato visible en el código es `GET /citas`, respuesta JSON con la lista de citas (200), sesión ausente o en blanco (401), y error de consulta (500). El cliente convierte los objetos en `CitaPaciente`; el controlador actualiza la vista y muestra un mensaje si la lista está vacía.

Se siguen los identificadores por unidad y técnica usados en CdU22: `EU` (each use), `PW` (pairwise), `VL` (valores límite), `CJ` (conjetura de errores), `DC` (cobertura de decisiones) y `MC` (MC/DC). `ClienteCitasHttp.consultarCitas` tiene tres factores (respuesta/estado, cuerpo y transporte), así que usa pairwise y dispone de modelo PICT y semilla. En las unidades con hasta dos variables se aplica each use. Los escenarios HTTP se parametrizarán en la Fase 2 con los CSV del módulo cliente, siguiendo el patrón del repositorio.

### Unidades a probar y exclusiones

| Módulo | Clase y método(s) | Código | Frontera y dependencias que se sustituyen |
|---|---|---|---|
| servidor | `CitaRepositorioEnMemoria.buscarPorDniPaciente` | RM | Sin dependencia externa; se prepara la colección con citas de varios DNIs. |
| servidor | `CitaRepositorioMySql.buscarPorDniPaciente` / constructor con `DataSource` | RQ / RC | `DataSource`, conexión, sentencia preparada y `ResultSet` mediante dobles JDBC; el constructor recibe un `DataSource` falso. |
| servidor | `ServicioCitasImpl.buscarCitasPorPaciente` / constructores | SP / SC | `CitaRepositorio` falso; constructor con reloj usa `Clock.fixed`, constructor de dos argumentos verifica dependencias requeridas. |
| servidor | `ControladorCitas.consultarCitas` / constructor | CP / PC | `ServicioCitas` falso; el constructor recibe un servicio falso. |
| servidor | `RutasCitas.registrar` → GET `/citas` | RT (integración, no unidad) | Javalin, controlador, sesión y HTTP. Ya existe `RutasCitasTest`/`RutasCitasErrorTest`; se conservan como pruebas de ruta, como CdU22 excluye las rutas de sus unidades. |
| cliente | `ClienteCitasHttp.consultarCitas` / constructor con HTTP inyectado | CH / CU | Servidor HTTP falso local del JDK, patrón de `ClienteCitasHttpTest`; controla código y cuerpo. `HttpClient` real de JDK para validar constructor no nulo; no se usa red externa. |
| cliente | `ControladorConsultarCitasImpl.consultarCitas` | CC | `ClienteCitas` y `VistaConsultarCitas` falsos, conforme a los dobles manuales existentes. |
| cliente | `VentanaConsultarCitas.mostrarCitas`, `alPulsarConsultar` | VA, VB | JavaFX y callback controlados. `mostrarCitas` se comprueba observando las filas de la tabla; el botón debe invocar una acción. |

No se vuelven a probar los métodos CdU25 de `ServicioCitasImpl`, `ControladorCitas`, `RutasCitas` y `ClienteCitasHttp`. Se excluyen interfaces, records sin lógica y clases de arranque. `VentanaConsultarCitas.mostrarMensaje` y `mostrarError` abren diálogos modales; siguiendo la exclusión de diálogos bloqueantes de CdU22, se comprueba la llamada mediante la vista falsa en `CC`, no se abre el diálogo real en esta unidad. El constructor y la maquetación estática de la ventana quedan fuera: no expresan una regla funcional de CdU01.

## 1. Variables de entrada y salida

| Unidad | Variables de entrada / estado relevante | Salidas observables (incluidas excepciones) |
|---|---|---|
| RM | DNI consultado `D`; lista interna `L` con citas cuyos DNIs pueden coincidir o no | Lista inmutable con las citas cuyo `dniPaciente` coincide exactamente; lista vacía. Con elementos internos nulos o `dniPaciente` nulo puede propagarse `NullPointerException` por el acceso `cita.dniPaciente().equals(D)`. |
| RQ | DNI `D`; respuesta JDBC `J` (cero, una o varias filas) o fallo JDBC `F` | Lista en orden ascendente de `fecha_hora`; lista vacía; `IllegalStateException` con `SQLException` como causa. |
| SP | DNI `D`; respuesta del repositorio `R` (lista) o excepción; dependencias inyectadas en constructores | El mismo resultado devuelto por `buscarPorDniPaciente(D)`; propagación de la excepción; constructor válido crea instancia y dependencias nulas producen `NullPointerException`. |
| CP | DNI `D`; respuesta del servicio `S` (lista) o excepción; servicio inyectado en constructor | El mismo resultado devuelto por `buscarCitasPorPaciente(D)`; propagación de la excepción; servicio null produce `NullPointerException`. |
| SC | `solicitudes`, `citas`, `reloj` según constructor | Instancia; `NullPointerException` si una dependencia obligatoria es null. |
| PC | `servicio` | Instancia; `NullPointerException` si es null. |
| RC | `dataSource` | Instancia; `NullPointerException` si es null. |
| CU | `urlServidor`, `http` | Instancia; `NullPointerException` si cualquiera es null. |
| RT | `dniPaciente` de sesión `A`; resultado del controlador o excepción `IllegalStateException` | HTTP 200 y lista JSON; HTTP 401 y JSON de error; HTTP 500 y JSON de error. |
| CH | Configuración `U` (URL base, HTTP); respuesta HTTP `H` (estado/cuerpo); resultado de transporte `F`; URL y HTTP del constructor | GET a `/citas`; lista `CitaPaciente`; `ErrorComunicacionException` por 401, otro estado distinto de 200, `IOException`, interrupción o cuerpo JSON no interpretable (esta última entra por la rama `IOException`). La interrupción conserva el flag. JSON `null` se deserializa como `null`; URL o HTTP null en constructor producen `NullPointerException`. |
| CC | Respuesta del cliente `C` (lista no vacía, vacía, `null` o excepción `ErrorComunicacionException`) | `mostrarCitas(C)`; además `mostrarMensaje("No tienes citas programadas.")` si vacía; `mostrarError(...)` ante error de comunicación. `NullPointerException` si el cliente devuelve `null` (se muestra primero a la vista y luego se evalúa `isEmpty`). |
| VA | Lista de citas para presentar `C` | Tabla con las filas y columnas visibles (ID, tipo, fecha, sala, estado); no devuelve valor. Excepciones de JavaFX si se invoca sin inicializar el toolkit, por lo que la preparación debe usar el fixture JavaFX existente. |
| VB | Callback `accion` | El callback se ejecuta una vez al pulsar el botón; no devuelve valor. Si `accion` es `null`, el comportamiento depende de JavaFX y no es una entrada alcanzable por el flujo normal. |

## 2. Clases de equivalencia

Se usa `D1 = "12345678Z"`, `D2 = "00000000T"`. Ambos respetan el formato y letra de control de DNI. Las citas de ejemplo tienen fecha-hora distinta para permitir comprobar orden y conversión.

### RM, SP y CP · búsqueda por DNI

| Variable | Clase | Valores representativos |
|---|---|---|
| DNI | CE-RM/SP/CP-1, válida con coincidencias | D1; la colección/repositorio/servicio devuelve una cita de D1. |
| DNI | CE-RM/SP/CP-2, válida sin coincidencias | DNI válido no presente, p. ej. `00000001R`; resultado vacío. |
| DNI | CE-RM/SP/CP-3, distinta de otros pacientes | D1 con citas de D1 y D2; devuelve solo las de D1. |
| DNI | CE-RM/SP/CP-4, valor nulo o en blanco | `null`, `""`, `" "`; el método no valida el DNI. En memoria el resultado observable es vacío para estas entradas si los objetos guardados son válidos. La respuesta SQL depende de la consulta parametrizada; no se presume validación no documentada. |
| Repositorio/servicio | CE-SP/CP-5, error | `IllegalStateException`; debe propagarse y no convertirse en lista vacía. |

### RQ · repositorio MySQL

| Variable | Clase | Valores representativos |
|---|---|---|
| Resultado JDBC | CE-RQ-1, ninguna fila | Lista vacía. |
| Resultado JDBC | CE-RQ-2, una fila | Una cita correctamente mapeada. |
| Resultado JDBC | CE-RQ-3, varias filas | Citas ordenadas por fecha según el `ORDER BY fecha_hora`. |
| Operación JDBC | CE-RQ-4, fallo al obtener conexión/preparar/ejecutar/leer | `SQLException`, traducida a `IllegalStateException` con la excepción original como causa. |

### CH · cliente HTTP

| Variable | Clase | Valores representativos |
|---|---|---|
| Respuesta HTTP | CE-CH-1, éxito con datos | Estado 200 y array JSON con una cita. |
| Respuesta HTTP | CE-CH-2, éxito sin datos | Estado 200 y `[]`. |
| Respuesta HTTP | CE-CH-3, no autenticado | Estado 401; `ErrorComunicacionException` con mensaje de no autenticación. |
| Respuesta HTTP | CE-CH-4, error HTTP | Estado distinto de 200/401, p. ej. 500; `ErrorComunicacionException`. |
| Cuerpo | CE-CH-5, formato inválido o incompleto | Texto vacío, texto que no es JSON, objeto donde se espera array, fecha-hora no interpretable; `ErrorComunicacionException` causada por el error de lectura JSON. |
| Transporte | CE-CH-6, error de red | `IOException`; `ErrorComunicacionException`. |
| Transporte | CE-CH-7, interrupción | `InterruptedException`; `ErrorComunicacionException` y flag de interrupción restaurado. |
| Cuerpo | CE-CH-8, JSON `null` | Jackson devuelve `null`; el contrato no declara si debe aceptarse o rechazarse. Se registra como posible defecto, no como resultado funcional aprobado. |

### CC · controlador de cliente

| Variable | Clase | Valores representativos |
|---|---|---|
| Respuesta del cliente | CE-CC-1, lista con citas | Lista de una o más citas; se entrega a la vista. |
| Respuesta del cliente | CE-CC-2, lista vacía | `List.of()`; se entrega a la vista y se muestra el mensaje de lista vacía. |
| Respuesta del cliente | CE-CC-3, fallo de comunicación | `ErrorComunicacionException`; no se presenta resultado como éxito y se muestra error. |
| Respuesta del cliente | CE-CC-4, null | Posible respuesta mal formada; el código actual acaba propagando `NullPointerException`. Pendiente de decidir si el contrato permite `null` (el cliente debería validar si no). |

### VA y VB · ventana

| Variable | Clase | Valores representativos |
|---|---|---|
| Lista de citas | CE-VA-1, vacía | `List.of()`; tabla sin filas. |
| Lista de citas | CE-VA-2, una cita | Una cita con todos los campos; una fila muestra los cinco valores presentados. |
| Lista de citas | CE-VA-3, varias citas | Dos citas; número y orden de filas igual al de entrada. |
| Callback | CE-VB-1, callback válido | Runnable que incrementa un contador; un clic produce una invocación. |

### SC, PC, RC y CU · constructores incluidos en el alcance

| Variable | Clase | Valores representativos |
|---|---|---|
| Dependencias `solicitudes`, `citas`, `reloj`, `servicio`, `dataSource`, `urlServidor`, `http` | CE-CONS-1, válida | Objetos no nulos; instancia creada. |
| Cada dependencia obligatoria | CE-CONS-2, inválida | `null` en una dependencia cada vez; `NullPointerException`. |

En `ServicioCitasImpl`, comprobar el constructor de tres argumentos con sus tres dependencias nulas de forma aislada y el de dos argumentos con los dos repositorios. En `ClienteCitasHttp`, comprobar `urlServidor` e `http`; no se infiere que el constructor valide el formato de URL, porque usa `URI.create` al consultar.

## 3. Valores límite

Variante **ligera**: las entradas de búsqueda son identificadores textuales sin longitud mínima/máxima definida por estos métodos; no hay umbrales numéricos de dominio que justifiquen variante pesada. Se comprueban los límites entre las particiones observables.

| Unidad | Límite / valores adyacentes | Oráculo |
|---|---|---|
| RM, SP, CP | Número de coincidencias: 0 / 1 / 2 filas | Lista vacía, una cita, dos citas coincidentes; en ningún caso incluir citas de otro DNI. |
| RQ | Filas JDBC: 0 / 1 / 2 | Igual que arriba; con dos filas, fechas ordenadas. |
| CH | Estado HTTP de éxito 200; valores de clase contigua 199 y 201, además 401 (clase especial) | Solo 200 se deserializa como lista. 401 identifica la sesión no autenticada; 199/201 generan error genérico según la condición actual `statusCode() != 200`. |
| CH | Cuerpo vacío frente a JSON mínimo válido `[]` | Cuerpo vacío genera `ErrorComunicacionException`; `[]` genera lista vacía. |
| VA | Cardinalidad de filas: 0 / 1 / 2 | Tabla con exactamente la misma cardinalidad. |

El número HTTP es un límite del código de respuesta aceptado, no una regla numérica del dominio. No se asigna significado funcional a códigos distintos de 200 y 401 salvo el error genérico previsto por la implementación.

## 4. Conjetura de errores

| ID de conjetura | Unidad | Entrada | Resultado esperado / observación |
|---|---|---|---|
| CJ-01 | RM | DNI `null`, vacío o solo espacios | Sin coincidencias; no debe devolver datos de otros pacientes. Se contrasta el comportamiento y queda pendiente determinar si debe rechazarse la entrada directa. |
| CJ-02 | RM | Lista con cita cuyo campo DNI es `null` | `NullPointerException` por la implementación actual. Datos de cita incompletos no deberían aparecer en el almacenamiento normal; se conserva como robustez interna, no requisito. |
| CJ-03 | RQ | `SQLException` al obtener conexión y al ejecutar/leer | `IllegalStateException`, causa igual a la SQLException y sin resultado parcial. |
| CJ-04 | RQ | `fecha_hora` JDBC nula o datos de columna incorrectos | Se documenta como dato persistido mal formado; el comportamiento depende de la conversión `Timestamp.toLocalDateTime`/`EstadoCita.valueOf`; posible excepción no traducida si no es `SQLException`. No se trata como dato funcional válido. |
| CJ-05 | CH | HTTP 200 con cuerpo vacío o solo espacios | `ErrorComunicacionException`; nunca lista vacía silenciosa. |
| CJ-06 | CH | HTTP 200 con JSON inválido, objeto en vez de array, campo de fecha inválido | `ErrorComunicacionException` debida al parseo. |
| CJ-07 | CH | HTTP 200 con `null` JSON | El código devuelve `null`. Posible fallo de contrato; la especificación no aclara el caso. |
| CJ-08 | CH | Estado 401 con cuerpo vacío o mal formado | El cliente detecta 401 antes de leer JSON y lanza `ErrorComunicacionException` de autenticación. |
| CJ-09 | CH | Respuesta 500 con JSON aparentemente válido | Debe prevalecer el estado HTTP; `ErrorComunicacionException`, sin tratar el cuerpo como resultado. |
| CJ-10 | CH | `IOException` / hilo interrumpido | Error de comunicación; en interrupción el hilo conserva su flag. |
| CJ-11 | CC | El cliente lanza `ErrorComunicacionException` | La vista recibe error; no se llama a `mostrarCitas` ni a `mostrarMensaje`. |
| CJ-12 | CC | Cliente devuelve `null` | El código actual llama `mostrarCitas(null)` y luego lanza `NullPointerException`. Posible defecto que requiere decisión sobre la respuesta nula. |
| CJ-13 | VB | Callback válido y acción de pulsación | Debe ejecutarse una vez, sin llamadas duplicadas. |

## 5. Combinación de entradas

Se aplica pairwise a `CH`, cuyo modelo de tres factores está en `CdU01-CH.pict.txt` y cuya semilla inicial está en `CdU01-CH.semilla.txt`. Se mantiene each use para las unidades restantes. En CH, se combinan estado HTTP, clase de cuerpo y transporte, excluyendo combinaciones imposibles: sin respuesta HTTP no existen estado ni cuerpo. Los demás valores se combinan con una entrada representativa de cada clase, manteniendo aislados los fallos:

- RM: DNI coincidente/no coincidente y conjunto de citas con mismo/distinto DNI.
- RQ: cantidad de filas y estado de JDBC (correcto/error); cada escenario conserva fija la consulta por DNI.
- CH: estado HTTP, cuerpo y transporte se prueban como escenarios separados para no combinar causas de error independientes. El caso 401 usa cuerpo arbitrario para verificar que no se intenta parsearlo.
- CC: respuesta normal/no vacía, vacía, excepción y respuesta `null` en casos separados.
- VA/VB: cardinalidad de lista y pulsación en pruebas separadas.

La semilla conserva los casos funcionales base; los errores de transporte no reciben un estado HTTP ficticio. La cobertura de pares se describe a continuación para contrastarla al ejecutar PICT en la Fase 2.

La semilla cubre todos los pares factibles: los 15 pares `estado × cuerpo` con transporte HTTP, y los pares `N_A × N_A` con cada uno de los dos fallos de transporte. La matriz corresponde a `CH-PW-01` a `CH-PW-15` (cada combinación de estado/cuerpo una vez); `CH-PW-16` representa `IOException` y `CH-PW-17` representa `InterruptedException`. Oráculos: estado 200 con `CITAS` → lista; estado 200 con `LISTA_VACIA` → lista vacía; estado 200 con `VACIO`, `MALFORMADO` o `JSON_NULL` → error de parseo salvo `JSON_NULL`, que devuelve null y queda como posible defecto; 401 → error de no autenticación independientemente del cuerpo; 500 → error con estado HTTP independientemente del cuerpo; transportes IO/interrupción → error de comunicación, restaurando el flag para la interrupción. Los casos pairwise ya recogen CE y CJ equivalentes y no se duplicarán en la Fase 2.

## 6. Condiciones compuestas: decisiones y MC/DC

### RT · autorización de la ruta GET `/citas`

La ruta evalúa `A || B`, donde `A = dniPaciente == null` y `B = dniPaciente.isBlank()`. Es una decisión de ruta/integración, excluida de las unidades JUnit por seguir el alcance de CdU22, pero se especifica para revisar las pruebas de ruta existentes. MC/DC requiere que cada condición pueda cambiar por sí misma el resultado de la decisión:

| Caso | A: DNI nulo | B: DNI en blanco | Decisión `A || B` | Resultado esperado |
|---|---:|---:|---:|---|
| RT-MC-01 | V | — | V | HTTP 401; controlador no llamado. |
| RT-MC-02 | F | V | V | HTTP 401; controlador no llamado. |
| RT-MC-03 | F | F | F | Se llama al controlador con el DNI; HTTP 200 si no falla. |

`—` indica que B no se evalúa por cortocircuito. RT-MC-01 frente a RT-MC-03 muestra independencia de A; RT-MC-02 frente a RT-MC-03, independencia de B. Revisar si `RutasCitasErrorTest` existente cubre los tres vectores; si falta alguno, su incorporación corresponde a pruebas de ruta en Fase 2 (no a un test unitario de Javalin).

### CC · mensaje para lista vacía

`citas.isEmpty()` es una decisión simple (una condición), por lo que cobertura de decisión se satisface con ambos resultados:

| Caso | `citas.isEmpty()` | Salida |
|---|---:|---|
| CC-DC-01 | F | `mostrarCitas(lista)`; no llamar `mostrarMensaje`. |
| CC-DC-02 | V | `mostrarCitas(lista vacía)` y `mostrarMensaje("No tienes citas programadas.")`. |

El `catch (ErrorComunicacionException)` es una selección de flujo por tipo de excepción; se cubre con un caso de cliente correcto y otro que lanza esa excepción. No es una condición booleana compuesta.

## 7. Casos de prueba y oráculos

`= existente` señala que hay un caso actual relacionado, no necesariamente el oráculo completo. La Fase 2 deberá agregar tests CdU01 dedicados según convención `*CdU01Test`, sin alterar tests existentes.

| ID | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| RM-EU-01 | Each use | D1; dos citas D1 y una D2 | Lista con las dos citas D1 en orden de inserción. | La colección permanece igual. |
| RM-EU-02 | Each use | DNI no almacenado | Lista vacía. | No hay modificación. |
| RM-CJ-01 | Conjetura de errores | DNI `null`, vacío y espacios, casos separados | Lista vacía conforme a implementación en memoria; anotar contrato pendiente para entrada directa. | No hay modificación. |
| RQ-EU-01 | Each use | Una fila JDBC D1 | Lista contiene la cita mapeada en todos sus campos. | Consulta ligada al DNI D1. |
| RQ-EU-02 | Each use | ResultSet sin filas | Lista vacía. | Se cierra ResultSet, sentencia y conexión. |
| RQ-EU-03 | Each use | Dos filas con fechas desordenadas desde el doble | La lista respeta el orden por fecha declarado por SQL (`ORDER BY fecha_hora`). | Recursos JDBC cerrados. |
| RQ-CJ-01 | Conjetura de errores | Fallo JDBC al adquirir conexión o ejecutar/leer | `IllegalStateException`; causa es la SQLException. | Recursos abiertos se cierran cuando procede. |
| SP-EU-01 | Each use | D1; repositorio devuelve lista fija | Retorna la lista del repositorio y se invoca una vez con D1. | No cambia almacenamiento. |
| SP-CJ-01 | Conjetura de errores | Repositorio lanza `IllegalStateException` | Se propaga la misma excepción. | No hay falsa lista de éxito. |
| CP-EU-01 | Each use | D1; servicio devuelve lista fija | Devuelve esa lista y llama al servicio con D1. | No hay mutación. |
| CP-CJ-01 | Conjetura de errores | Servicio lanza `IllegalStateException` | Se propaga; el controlador no inventa resultado. | No hay mutación. |
| RT-MC-01 | MC/DC (ruta existente) | Sesión DNI `null` | HTTP 401, error JSON; controlador no llamado. | No se consulta el servicio. |
| RT-MC-02 | MC/DC (ruta existente) | Sesión DNI `" "` | HTTP 401, error JSON; controlador no llamado. | No se consulta el servicio. |
| RT-MC-03 | MC/DC (ruta existente) | Sesión DNI D1 | HTTP 200, JSON de citas del D1. | Controlador recibe D1. |
| CH-EU-01 | Each use | 200 con array de una cita | GET `/citas`; lista con campos/fecha convertidos correctamente. | No cambia el servidor. |
| CH-EU-02 | Each use | 200 con `[]` | Lista vacía. | No cambia el servidor. |
| CH-EU-03 | Each use | 401 | `ErrorComunicacionException` de paciente no autenticado. | No se devuelve lista. |
| CH-EU-04 | Each use | 500 | `ErrorComunicacionException` con estado 500. | No se devuelve lista. |
| CH-CJ-01 | Conjetura de errores | 200 y cuerpo vacío/no JSON/objeto JSON | `ErrorComunicacionException`; cuerpo no se acepta como lista válida. | No se devuelve lista. |
| CH-CJ-02 | Conjetura de errores | 200 y fecha mal formada en cita | `ErrorComunicacionException` causada por error de parseo. | No se devuelve lista parcial. |
| CH-CJ-03 | Conjetura de errores | JSON `null` | El código actual devuelve `null`; marcar como posible defecto de contrato, decisión pendiente. | No hay una lista válida confirmada. |
| CH-CJ-04 | Conjetura de errores | Servidor falso responde 500; respuesta 401 con cuerpo inválido | Error de comunicación correspondiente al estado; no se intenta deserializar. | No se devuelve lista. |
| CH-CJ-05 | Conjetura de errores | Servidor inaccesible | `ErrorComunicacionException` causada por `IOException`. | No se devuelve lista. |
| CH-CJ-06 | Conjetura de errores | Interrupción del hilo | `ErrorComunicacionException`; flag de interrupción permanece activo. | Hilo continúa marcado interrumpido. |
| CH-PW-01 | Pairwise | HTTP 200 + `CITAS` + HTTP | Lista de citas deserializadas. | Sin cambios en servidor. |
| CH-PW-02 | Pairwise | HTTP 200 + `LISTA_VACIA` + HTTP | Lista vacía. | Sin cambios en servidor. |
| CH-PW-03 | Pairwise | HTTP 200 + `VACIO` + HTTP | `ErrorComunicacionException` por parseo. | No se devuelve lista. |
| CH-PW-04 | Pairwise | HTTP 200 + `MALFORMADO` + HTTP | `ErrorComunicacionException` por parseo. | No se devuelve lista. |
| CH-PW-05 | Pairwise | HTTP 200 + `JSON_NULL` + HTTP | Devuelve null; posible defecto pendiente. | No hay lista confirmada. |
| CH-PW-06 | Pairwise | HTTP 401 + `CITAS` + HTTP | `ErrorComunicacionException` de autenticación. | No se deserializa el cuerpo. |
| CH-PW-07 | Pairwise | HTTP 401 + `LISTA_VACIA` + HTTP | `ErrorComunicacionException` de autenticación. | No se deserializa el cuerpo. |
| CH-PW-08 | Pairwise | HTTP 401 + `VACIO` + HTTP | `ErrorComunicacionException` de autenticación. | No se deserializa el cuerpo. |
| CH-PW-09 | Pairwise | HTTP 401 + `MALFORMADO` + HTTP | `ErrorComunicacionException` de autenticación. | No se deserializa el cuerpo. |
| CH-PW-10 | Pairwise | HTTP 401 + `JSON_NULL` + HTTP | `ErrorComunicacionException` de autenticación. | No se deserializa el cuerpo. |
| CH-PW-11 | Pairwise | HTTP 500 + `CITAS` + HTTP | `ErrorComunicacionException` con estado 500. | No se devuelve lista. |
| CH-PW-12 | Pairwise | HTTP 500 + `LISTA_VACIA` + HTTP | `ErrorComunicacionException` con estado 500. | No se devuelve lista. |
| CH-PW-13 | Pairwise | HTTP 500 + `VACIO` + HTTP | `ErrorComunicacionException` con estado 500. | No se deserializa el cuerpo. |
| CH-PW-14 | Pairwise | HTTP 500 + `MALFORMADO` + HTTP | `ErrorComunicacionException` con estado 500. | No se deserializa el cuerpo. |
| CH-PW-15 | Pairwise | HTTP 500 + `JSON_NULL` + HTTP | `ErrorComunicacionException` con estado 500. | No se deserializa el cuerpo. |
| CH-PW-16 | Pairwise | `N_A` + `N_A` + `IOException` | `ErrorComunicacionException` causada por IO. | No se devuelve lista. |
| CH-PW-17 | Pairwise | `N_A` + `N_A` + `InterruptedException` | `ErrorComunicacionException`; hilo queda interrumpido. | Flag de interrupción restaurado. |
| CC-DC-01 | Decisión | Cliente devuelve una cita | Vista recibe la lista; no mensaje de vacío ni error. | Consultas al cliente = 1. |
| CC-DC-02 | Decisión | Cliente devuelve lista vacía | Vista recibe lista vacía y el mensaje de vacío exacto. | Consultas al cliente = 1. |
| CC-CJ-01 | Conjetura de errores | Cliente lanza `ErrorComunicacionException` | Vista recibe el error previsto; no recibe lista ni mensaje de vacío. | No se afirma éxito. |
| CC-CJ-02 | Conjetura de errores | Cliente devuelve `null` | `NullPointerException` actual tras `mostrarCitas(null)`; posible defecto pendiente. | No se presenta confirmación de consulta vacía. |
| SC-EU-01 | Each use | Dependencias no nulas | Cada constructor de `ServicioCitasImpl` crea instancia. | Dependencias conservadas. |
| SC-CJ-01 | Conjetura de errores | `solicitudes`, `citas` o `reloj` nulo, uno por caso | `NullPointerException`. | No se crea instancia válida. |
| PC-EU-01 | Each use | Servicio no nulo | `ControladorCitas` se crea. | Servicio conservado. |
| PC-CJ-01 | Conjetura de errores | Servicio nulo | `NullPointerException`. | No se crea instancia válida. |
| RC-EU-01 | Each use | `DataSource` no nulo | `CitaRepositorioMySql` se crea. | DataSource conservado. |
| RC-CJ-01 | Conjetura de errores | `DataSource` nulo | `NullPointerException`. | No se crea instancia válida. |
| CU-EU-01 | Each use | URL y `HttpClient` no nulos | `ClienteCitasHttp` se crea. | Se pueden enviar consultas al endpoint base. |
| CU-CJ-01 | Conjetura de errores | URL nula | `NullPointerException`. | No se crea instancia válida. |
| CU-CJ-02 | Conjetura de errores | `HttpClient` nulo | `NullPointerException`. | No se crea instancia válida. |
| VA-EU-01 | Each use | Lista vacía | Tabla vacía. | No modifica la lista de entrada. |
| VA-EU-02 | Each use | Una cita con campos definidos | Una fila; valores de ID, tipo, fecha `dd/MM/yyyy HH:mm`, sala y estado visibles. | La vista refleja la entrada. |
| VA-EU-03 | Each use | Dos citas | Dos filas en orden de entrada. | La vista refleja ambas entradas. |
| VB-EU-01 | Each use | Callback contador; pulsar el botón | Contador pasa de 0 a 1. | Acción conectada una vez. |

Los oráculos de orden en RM se basan en el orden del stream de la lista; en RQ se basan en el `ORDER BY` SQL. Ninguno implica ordenar el resultado en el servicio/controlador.

## 8. Cobertura existente a contrastar en Fase 2

- `ServicioCitasImplTest.permiteConsultarCitasDeUnPaciente` ya comprueba filtrado básico usando repositorio en memoria, pero no cubre todas las equivalencias ni los errores de delegación.
- `ClienteCitasHttpTest.ConsultarCitasCU1` ya prueba respuesta con datos, lista vacía, estado HTTP erróneo y parte de la deserialización. Debe revisarse su sección completa para no duplicar casos idénticos y añadir solo oráculos que falten.
- `ControladorConsultarCitasImplTest` cubre lista con cita, lista vacía y error de comunicación con dobles manuales, aunque no comprueba todas las interacciones negativas ni la salida `null`.
- `RutasCitasTest.ConsultarCitasCU1` verifica el camino de sesión autenticada; `RutasCitasErrorTest` verifica error/no autenticación. Revisar si distingue DNI nulo y blanco para completar RT-MC.
- No se identificaron tests CdU01 específicos para los métodos de búsqueda de `CitaRepositorioEnMemoria` y `CitaRepositorioMySql`, ni para la presentación/callback de `VentanaConsultarCitas`.

## 9. Dudas de comportamiento que la especificación no aclara

1. ¿El contrato del cliente acepta un cuerpo JSON `null`, o debe considerarse respuesta mal formada y transformarse en `ErrorComunicacionException`?
2. ¿`ControladorConsultarCitasImpl` debe tolerar un `null` retornado por una implementación de `ClienteCitas`, o el contrato de esa interfaz garantiza siempre lista no nula?
3. ¿La consulta directa al servicio/repositorio debe validar DNI nulo o en blanco, o la validación de sesión en `RutasCitas` es suficiente?
4. ¿Qué política funcional se espera si la base contiene campos de cita inconsistentes (estado no reconocido, timestamp nulo)? El contrato actual solo define error ante `SQLException`.
5. ¿Las pruebas de MC/DC de la condición de sesión deben añadirse en la Fase 2 dentro de los tests de ruta existentes, aunque no sean pruebas unitarias? El diseño CdU22 excluye rutas del conjunto unitario, pero el encargo requiere decisiones/MC/DC y esa decisión tiene dos condiciones.

## 10. Dudas metodológicas o de alcance para confirmar

La petición original identifica el caso como `CdU<01>` y `RF-<01>`; se ha interpretado como **CdU01 · Consultar cita (RF-01)**, que corresponde al CU1 existente en código. El PDF T.4 adjunto no fue legible desde las herramientas disponibles en esta sesión; el documento aplica las técnicas explícitamente pedidas en el encargo y el formato de `CdU22-diseno-pruebas.md`. Si T.4 prescribe una variante concreta de límites o cobertura distinta a la descrita por el encargo, habrá que ajustar el diseño antes de la Fase 2.
