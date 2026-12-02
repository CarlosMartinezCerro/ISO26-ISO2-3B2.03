# CdU18 · Consultar informes: diseño de las pruebas

Requisito: RF-12, consultar los informes de un paciente y visualizar el detalle de
uno de ellos. Metodología: ISO II, T.4 Gestión de Testing. Este documento
corresponde exclusivamente a la Fase 1 de diseño.

La operación denominada `consultarInforme` en el requisito se implementa en el
código mediante dos operaciones: `listarInformes`, que obtiene los resúmenes, y
`obtenerInforme`, que obtiene el detalle del informe seleccionado.

Los casos no prueban getters ni setters. En particular, `obtenerDniPaciente()` y
`obtenerInformeSeleccionado()` de la vista solo se utilizan como entradas de
dobles en las pruebas del controlador; no se consideran unidades independientes.
No hay setters explícitos en las clases incluidas.

## 1. Unidades incluidas

| Módulo | Clase | Métodos a probar | Código |
|---|---|---|---|
| servidor | `ServicioInformeImpl` | `listarInformes`, `obtenerInforme` y constructor | SI / SC |
| servidor | `ControladorInforme` | `listarInformes`, `obtenerInforme` y constructor | CS / CC |
| servidor | `RutasInforme` | registro de rutas y respuestas de GET `/informes` y GET `/informes/{idInforme}` | RI |
| servidor | `HistorialClinicoSimulado` | `getInformes`, `getInforme` | HS |
| cliente | `ClienteInformesHttp` | `listarInformes`, `obtenerInforme` y constructores | HI / HC |
| cliente | `ControladorConsultarInformeImpl` | `listarInformes`, `obtenerInforme` y constructor | CI / CN |
| cliente | `VentanaConsultarInforme` | `mostrarInformes`, `mostrarInforme`, `mostrarMensaje`, `mostrarError`, acciones de listar y seleccionar | VI |

Las interfaces, los records `InformeResumen` e `InformeRespuesta` y las
excepciones no tienen lógica propia que justifique una unidad separada. Se usan
como entradas y salidas.

### Dependencias simuladas

| Unidad | Dependencia |
|---|---|
| SI | Doble de `HistorialClinico` |
| CS | Doble de `ServicioInforme` |
| RI | Doble de `ControladorInforme` y contexto HTTP/Javalin |
| HS | Fichero de persistencia temporal o doble de acceso al fichero |
| HI | `HttpClient` y `HttpResponse<String>` falsos |
| CI | Dobles de `VistaConsultarInforme` y `ClienteInformes` |
| VI | JavaFX inicializado, `Stage`, tabla y eventos |

## 2. Pseudocódigo observable

### 2.1 `ServicioInformeImpl`

```text
listarInformes(dni)
    si dni es null o está en blanco
        lanzar DniPacienteInvalidoException
    devolver historialClinico.getInformes(dni)

obtenerInforme(id)
    si id <= 0
        lanzar InformeNoEncontradoException
    devolver historialClinico.getInforme(id)
```

### 2.2 `ControladorInforme`

```text
constructor(servicio)
    si servicio es null -> NullPointerException

listarInformes(dni)
    devolver servicio.listarInformes(dni)

obtenerInforme(id)
    devolver servicio.obtenerInforme(id)
```

### 2.3 `RutasInforme`

```text
GET /informes
    dni <- queryParam("dniPaciente")
    si dni es null o está en blanco
        responder 400 con {correcto:false, mensaje}
    intentar devolver controlador.listarInformes(dni.trim())
        responder 200 con la lista
    si datos/DNI inválidos
        responder 400
    si historial no disponible o IllegalStateException
        responder 503

GET /informes/{idInforme}
    intentar convertir pathParam a long
        si falla -> responder 400
    si id <= 0 -> responder 400
    intentar obtener el informe
        si existe -> responder 200 con InformeRespuesta
        si no existe -> responder 404
    si datos inválidos -> responder 400
    si historial no disponible o IllegalStateException -> responder 503
```

### 2.4 `ClienteInformesHttp`

```text
listarInformes(dni)
    si dni es null o está en blanco -> IllegalArgumentException
    enviar GET /informes?dniPaciente=<valor codificado y recortado>
    si estado != 200 -> ErrorComunicacionException
    deserializar lista de InformeResumen
    IOException -> ErrorComunicacionException
    InterruptedException -> restaurar interrupción y lanzar ErrorComunicacionException

obtenerInforme(id)
    si id <= 0 -> IllegalArgumentException
    enviar GET /informes/<id>
    si estado == 404 -> devolver null
    si estado != 200 -> ErrorComunicacionException
    deserializar InformeRespuesta
    IOException -> ErrorComunicacionException
    InterruptedException -> restaurar interrupción y lanzar ErrorComunicacionException
```

### 2.5 `ControladorConsultarInformeImpl`

```text
listarInformes()
    dni <- vista.obtenerDniPaciente()
    si dni es null o está en blanco
        vista.mostrarError("El DNI del paciente es obligatorio.")
        terminar
    intentar
        informes <- cliente.listarInformes(dni.trim())
        vista.mostrarInformes(informes)
        si informes está vacío
            vista.mostrarMensaje("No hay informes para este paciente.")
    si ErrorComunicacionException o IllegalArgumentException
        vista.mostrarError(mensaje)

obtenerInforme()
    resumen <- vista.obtenerInformeSeleccionado()
    si resumen es null
        vista.mostrarError("Seleccione un informe.")
        terminar
    intentar
        informe <- cliente.obtenerInforme(resumen.id())
        si informe es null
            vista.mostrarError("El informe seleccionado ya no está disponible.")
        si no
            vista.mostrarInforme(informe)
    si ErrorComunicacionException o IllegalArgumentException
        vista.mostrarError(mensaje)
```

## 3. Variables y clases de equivalencia

| Unidad | Variables relevantes |
|---|---|
| SI-listar | DNI: nulo, vacío, blanco o válido; respuesta del historial: lista vacía, lista con datos o excepción |
| SI-obtener | ID: negativo, cero o positivo; respuesta del historial: informe o `InformeNoEncontradoException`/fallo externo |
| CS | DNI/ID y respuesta o excepción del servicio |
| RI-listar | Query ausente/blanca/válida; salida del controlador |
| RI-obtener | Path no numérico, no positivo o válido; salida del controlador |
| HI-listar | DNI inválido/válido; HTTP: 200 válido, estado distinto, JSON inválido, E/S o interrupción |
| HI-obtener | ID inválido/válido; HTTP: 200 válido, 404, estado distinto, JSON inválido, E/S o interrupción |
| CI-listar | DNI ausente/válido; cliente: lista vacía, lista con datos o excepción |
| CI-obtener | Selección ausente/válida; cliente: detalle, `null` o excepción |
| VI | Lista vacía/con datos, informe con valores nulos/completos, acción registrada/no registrada, clic simple/doble y fila vacía |

## 4. Valores límite y conjetura de errores

Se usa la variante ligera de valores límite: se prueban el límite, el valor
inmediatamente anterior y el inmediatamente posterior cuando el dominio tiene
un límite definido. Para textos se cubren `null`, cadena vacía, un espacio y un
valor válido con espacios externos.

| Variable | Valores de prueba | Técnica |
|---|---|---|
| DNI | `null`, `""`, `" "`, `" 87654321B "` | CE, VL, CJ |
| ID | `-1`, `0`, `1`, `Long.MAX_VALUE` | CE, VL, CJ |
| lista | `[]`, un elemento, varios elementos | CE |
| respuesta HTTP | 200 con JSON válido, 200 vacío, 200 JSON mal formado, 404, 400, 500 | CE, CJ |
| path | `"abc"`, `""`, `"0"`, `"-1"`, `"1"`, espacios externos | CE, VL, CJ |
| selección | `null`, resumen con ID válido, resumen con ID no disponible | CE, CJ |
| informe | todos los campos nulos, todos completos, fecha nula y fecha válida | CE, CJ |

Conjeturas adicionales:

- JSON de lista con forma de objeto en lugar de array.
- JSON de detalle con campos desconocidos o ausentes.
- Respuesta HTTP sin cuerpo.
- `IOException` durante `HttpClient.send`.
- `InterruptedException`, comprobando que se restaura la interrupción.
- Fallo del historial clínico.
- Excepción inesperada del controlador.
- Clic doble, clic sobre fila vacía y acción no registrada.

## 5. Combinación de variables

Todos los métodos tienen como máximo dos variables independientes de entrada
que afectan a la decisión observable. Por tanto se usa **each use** y no se
generan modelos PICT en esta fase. No se combinan getters ni setters: los
métodos de acceso de la vista son únicamente valores proporcionados por los
dobles.

### Casos each use

| ID | Unidad | Entrada | Resultado esperado | Postcondición |
|---|---|---|---|---|
| SI-EU-01 | SI-listar | DNI válido, historial con lista | Devuelve la misma lista | Una llamada a `getInformes` |
| SI-EU-02 | SI-listar | DNI nulo/vacío/blanco | `DniPacienteInvalidoException` | Historial no invocado |
| SI-EU-03 | SI-obtener | ID positivo existente | Devuelve el informe | Una llamada a `getInforme` |
| SI-EU-04 | SI-obtener | ID cero o negativo | `InformeNoEncontradoException` | Historial no invocado |
| SI-EU-05 | SI-obtener | ID positivo inexistente | Propaga `InformeNoEncontradoException` | Una llamada al historial |
| CS-EU-01 | CS | Servicio devuelve lista/detalle | Devuelve el mismo valor | Delegación exacta |
| CS-EU-02 | CS | Servicio lanza excepción | Propaga la misma excepción | No la transforma |
| RI-EU-01 | RI-listar | DNI válido, controlador devuelve lista | HTTP 200 y lista JSON | DNI recortado al delegar |
| RI-EU-02 | RI-obtener | ID válido, controlador devuelve informe | HTTP 200 y detalle JSON | Conversión a `InformeRespuesta` |
| HI-EU-01 | HI-listar | DNI válido, HTTP 200 con lista | Lista deserializada | GET con DNI codificado |
| HI-EU-02 | HI-obtener | ID válido, HTTP 200 con detalle | Detalle deserializado | GET al ID solicitado |
| HI-EU-03 | HI-obtener | ID válido, HTTP 404 | `null` | No se deserializa como detalle |
| CI-EU-01 | CI-listar | DNI válido, lista con datos | Muestra la lista | Cliente llamado una vez |
| CI-EU-02 | CI-listar | DNI válido, lista vacía | Muestra lista y mensaje informativo | Cliente llamado una vez |
| CI-EU-03 | CI-obtener | Resumen seleccionado, detalle existente | Muestra el detalle | Cliente llamado con el ID |
| CI-EU-04 | CI-obtener | Resumen seleccionado, cliente devuelve `null` | Muestra error de no disponibilidad | No muestra detalle |
| VI-EU-01 | VI | Lista con fecha válida y nula | Formatea fecha válida y vacío para nula | Selección reiniciada |
| VI-EU-02 | VI | Detalle completo y detalle con nulos | Muestra detalle; nulos como vacío | Oculta tabla y muestra detalle |

## 6. Condiciones compuestas y MC/DC

### 6.1 Validación del DNI en `listarInformes`

Decisión: `dni == null || dni.isBlank()`.

| Caso | DNI null | DNI blanco | Resultado |
|---|---:|---:|---|
| SI-MC-01 | F | F | Se consulta el historial |
| SI-MC-02 | V | — | `DniPacienteInvalidoException` |
| SI-MC-03 | F | V | `DniPacienteInvalidoException` |

### 6.2 Validación del ID en `obtenerInforme`

Decisión: `id <= 0`.

| Caso | ID <= 0 | Resultado |
|---|---:|---|
| SI-MC-04 | F | Se consulta el historial |
| SI-MC-05 | V | `InformeNoEncontradoException` |

### 6.3 Validación de entrada en la ruta de listado

Decisión: `dni == null || dni.isBlank()`.

| Caso | DNI null | DNI blanco | Resultado |
|---|---:|---:|---|
| RI-MC-01 | F | F | Se delega y responde 200/503/400 según salida |
| RI-MC-02 | V | — | Responde 400 sin delegar |
| RI-MC-03 | F | V | Responde 400 sin delegar |

### 6.4 Validación de entrada en el controlador cliente

Decisión: `dniPaciente == null || dniPaciente.isBlank()`.

| Caso | DNI null | DNI blanco | Resultado |
|---|---:|---:|---|
| CI-MC-01 | F | F | Se llama al cliente |
| CI-MC-02 | V | — | Error en la vista, sin llamada |
| CI-MC-03 | F | V | Error en la vista, sin llamada |

La selección del informe usa una única condición (`resumen == null`) y se cubre
con los casos CI-EU-03 y CI-EU-04.

## 7. Tabla consolidada de casos

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| SI-EU-01..05 | CE/CJ | DNI e ID válidos e inválidos y respuestas externas | Lista, informe o excepción correspondiente | Historial llamado solo cuando procede |
| SI-MC-01..05 | MC/DC | Nulo, blanco, positivo y no positivo | Decisiones de validación cubiertas | Sin llamadas en entradas inválidas |
| CS-EU-01..02 | Each use | Retorno y excepción del servicio | Delegación sin transformación | Misma instancia o excepción |
| RI-EU-01..02 | Each use | Query/path válidos y salidas correctas | HTTP 200 con JSON | Parámetros normalizados |
| RI-MC-01..03 | MC/DC | DNI ausente o válido | 400 o delegación | No se delega con DNI inválido |
| RI-CJ-01..06 | CJ | Path mal formado, estados 400/404/503 y fallos | Estado y cuerpo de error contractuales | No se propagan errores controlados |
| HI-EU-01..03 | Each use | Respuestas 200 y 404 | Lista, detalle o `null` | Petición GET correcta |
| HI-CJ-01..08 | CJ | JSON vacío/mal formado, estado no 2xx, E/S e interrupción | `ErrorComunicacionException` | Interrupción restaurada cuando procede |
| CI-EU-01..04 | Each use | Lista, selección, `null` y errores del cliente | Actualización o error en la vista | Cliente llamado solo con datos válidos |
| CI-MC-01..03 | MC/DC | DNI nulo, blanco y válido | Validación completa | Sin llamada para DNI inválido |
| VI-EU-01..02 | Each use/CJ | Lista y detalles con valores nulos y válidos | Tabla/detalle renderizados | Estado visual coherente |

## 8. Dudas de especificación

1. ¿La lista de informes debe aparecer ordenada por ID, fecha o en el orden del
   historial clínico?
2. ¿Un DNI con espacios externos debe aceptarse en el cliente HTTP y en la ruta,
   o solo normalizarse en el controlador?
3. ¿Una lista vacía debe considerarse respuesta correcta con mensaje o debe
   producir un estado HTTP distinto?
4. ¿Qué cuerpo JSON deben devolver exactamente los estados 400, 404 y 503?
5. ¿Un HTTP 404 debe convertirse siempre en `null` en `ClienteInformesHttp`?
6. ¿Qué debe ocurrir si el servidor responde 200 con un cuerpo vacío o con JSON
   válido pero incompleto?
7. ¿Debe capturarse una excepción inesperada del controlador cliente o debe
   propagarse?
8. ¿La selección de la tabla se realiza con un clic o con doble clic? La
   implementación actual define clic simple.
9. ¿Los getters de la vista deben probarse en una fase distinta? Han sido
   excluidos expresamente de este diseño junto con cualquier setter.
