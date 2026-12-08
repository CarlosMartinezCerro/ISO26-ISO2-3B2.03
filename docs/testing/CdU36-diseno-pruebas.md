# CdU36 · Generar estadísticas (RF-28): diseño de las pruebas

Diseño de pruebas unitarias con técnicas de T.4 (Gestión de Testing, ISO II). Referencia de estructura y notación: `CdU22-diseno-pruebas.md`.

## 1. Alcance y pseudocódigo observado

Las clases de estadísticas no tienen repositorios propios: `ServicioEstadisticasImpl` compone cinco servicios existentes. Se prueban las implementaciones con dobles de esos servicios; las rutas se verifican con una instancia de Javalin de prueba porque el manejador es privado.

### 1.1 `ServicioEstadisticasImpl`

```text
constructor(pacientes, solicitudesDiagnosticas, solicitudesSeguimiento, citas, encuestas)
    si cualquiera es null -> NullPointerException

getEstadisticas()
    consultar cada servicio; capturar RuntimeException por subsistema y añadir su aviso
    leer mapa de prioridades diagnósticas y de seguimiento
    si ambos mapas son null -> solicitudesPorPrioridad = null
    si no -> para cada prioridad, sumar ambos valores; mapa/clave/valor ausente aporta 0
    leer total y recuento por estado de citas; estado/valor ausente aporta 0
    leer puntuaciones por médico y media; si falla cualquiera, registrar aviso y dejar ambos vacíos/nulos
    devolver Estadisticas con todos los resultados y avisos
```

Los métodos privados `combinarPrioridades`, `valor` y `registrarAviso` no se invocan directamente: sus efectos se comprueban mediante `getEstadisticas`.

### 1.2 Controladores y ruta

```text
ControladorEstadisticas(servicio)
    si servicio es null -> NullPointerException

getEstadisticas()
    intentar obtener estadísticas
    mensaje = "Estadísticas generadas." si avisos es null o vacío
              "Estadísticas generadas con avisos." en otro caso
    devolver resultado correcto
    ante RuntimeException -> registrar error y devolver ResultadoEstadisticas.error(...)

RutasEstadisticas(controlador)
    si controlador es null -> NullPointerException

registrar(app)
    registrar GET /estadisticas

GET /estadisticas
    llamar al controlador
    devolver JSON y HTTP 200 si correcto; HTTP 500 si no correcto
```

### 1.3 Cliente HTTP, controlador del cliente y ventana

```text
ClienteEstadisticasHttp(url, http)
    validar no nulos; quitar barras finales de la URL

getEstadisticas()
    enviar GET a url + "/estadisticas"
    deserializar JSON
    si resultado/mensaje es null o mensaje está en blanco -> ErrorComunicacionException
    IllegalArgumentException -> ErrorComunicacionException (dirección inválida)
    IOException -> ErrorComunicacionException
    InterruptedException -> volver a marcar el hilo interrumpido y lanzar ErrorComunicacionException

ControladorEstadisticasImpl(vista, cliente)
    validar no nulos

cargarEstadisticas()
    vista.mostrarCargando(true)
    pedir resultado al cliente
    resultado null -> error de conexión
    resultado correcto y estadísticas no null -> mostrar estadísticas
    en otro caso -> mensaje del resultado, o error de conexión si null/blanco
    ErrorComunicacionException -> error de conexión
    siempre -> vista.mostrarCargando(false)

VentanaEstadisticas
    alPulsarGenerar(accion): al pulsar el botón, ejecutar accion
    mostrarCargando(boolean): deshabilitar/habilitar botón y actualizar etiqueta
    mostrarEstadisticas(datos): actualizar etiquetas, prioridades, puntuaciones y avisos
    mostrarError(texto): abrir alerta modal
```

## 2. Unidades, variables y dobles

Los identificadores son `unidad-criterio-número`: `SE` servicio de estadísticas; `SC` constructor del servicio; `CS` controlador servidor; `RC` ruta; `CH` cliente HTTP; `CC` controlador cliente; `VE` ventana; `DT` records. Criterios: `EU` each use, `PW` pairwise, `DC` cobertura de decisiones, `MC` MC/DC y `PF` posible fallo.

| Unidad / método | Variables que influyen | Salidas observables | Dobles / entorno |
|---|---|---|---|
| SC · constructor | cinco servicios inyectados | instancia o `NullPointerException` indicando dependencia obligatoria | servicios sustitutos no nulos |
| SE · `getEstadisticas` | respuestas de pacientes (P), solicitudes diagnósticas (D), seguimiento (S), citas (C), encuestas (E); mapas/listas; excepciones de cada servicio | `Estadisticas`; avisos por subsistema; mapas combinados o null; ausencias convertidas a cero | dobles de `ServicioPacientes`, `ServicioSolicitudes`, `ServicioSolicitudSeguimiento`, `ServicioCitas`, `ServicioEncuestas` |
| CS · constructor | `ServicioEstadisticas` | instancia o `NullPointerException` | servicio no nulo |
| CS · `getEstadisticas` | respuesta del servicio, avisos de la estadística; posible `RuntimeException` | `ResultadoEstadisticas` correcto con mensaje según avisos, o de error | doble de `ServicioEstadisticas` |
| RC · constructor | `ControladorEstadisticas` | instancia o `NullPointerException` | controlador no nulo |
| RC · `registrar` y GET | app Javalin; resultado del controlador | registro de GET; estado HTTP y JSON | doble de controlador y Javalin de prueba. No se prueba directamente el método privado |
| CH · constructores | URL, `HttpClient` | instancia o `NullPointerException` | `HttpClient` sustituido |
| CH · `getEstadisticas` | validez de URL; respuesta HTTP/cuerpo; `IOException`; `InterruptedException` | resultado deserializado o `ErrorComunicacionException`; restauración de interrupción | `HttpClient`/`HttpResponse<String>` falsos |
| CC · constructor | `VistaEstadisticas`, `ClienteEstadisticas` | instancia o `NullPointerException` | ambos dobles |
| CC · `cargarEstadisticas` | resultado null/correcto/incorrecto; presencia de estadísticas; mensaje null/blanco/texto; error de comunicación | llamadas a vista y orden de carga; mostrar datos/error; excepción inesperada propagada, pero `mostrarCargando(false)` en `finally` | dobles de vista y cliente |
| VE · constructor | entorno JavaFX | árbol de componentes inicializado | JavaFX toolkit |
| VE · `alPulsarGenerar` | `Runnable` | la acción se ejecuta al pulsar el botón | JavaFX toolkit y acción contadora |
| VE · `mostrarCargando` | booleano | estado `disable` del botón y texto de etiqueta | JavaFX toolkit |
| VE · `mostrarEstadisticas` | contadores, mapa de prioridades, lista de médicos, media y avisos | texto/render de las etiquetas; `NullPointerException` si el argumento es null | JavaFX toolkit; inspección del árbol de nodos |
| VE · `mostrarError` | mensaje | alerta modal | JavaFX toolkit y mecanismo de cierre del diálogo. Se propone no bloquear la suite automatizada; ver dudas |
| DT · constructores compactos de `Estadisticas` servidor/cliente | mapa, listas de médicos y avisos | copias inmutables; null permitido para cada colección; `NullPointerException` si una colección no admite null interno | no requiere doble |
| DT · `ResultadoEstadisticas.error` servidor | mensaje | resultado false, mensaje conservado y estadísticas null | no requiere doble |

`ServicioEstadisticas`, `ClienteEstadisticas`, `ControladorEstadisticas` y `VistaEstadisticas` son interfaces sin lógica. `PuntuacionMedia` y `PuntuacionMedico` son records de datos con accesores generados; no se prueban directamente. `ErrorComunicacionException` solo conserva mensaje y causa. Los tipos del servidor y del cliente con el mismo nombre son distintos; se construyen usando el paquete correspondiente.

En `VentanaEstadisticas.mostrarEstadisticas`, las variables de entrada que se inspeccionan son: `numPacientes`, `numSolicitudesDiagnosticas`, `numSolicitudesSeguimiento`, `solicitudesPorPrioridad`, `numCitas`, `citasAsignadas`, `citasConfirmadas`, `citasRealizadas`, `citasCanceladas`, `puntuacionesMedicos` (incluye DNI y las cinco valoraciones por médico), `puntuacionMedia` (incluye las cinco valoraciones y número de encuestas) y `avisos`. Se consideran salidas las etiquetas de texto, número de filas de médicos y texto de avisos.

## 3. Clases de equivalencia, límites y conjeturas

### 3.1 Servicios que alimentan las estadísticas

Para cada servicio se emplean dos clases para pairwise: `OK` (respuesta normal) y `FALLO` (lanza `RuntimeException`). Los siguientes valores se ejercitan además en each use para cubrir salidas distintas que esa abstracción binaria no representa.

| Variable | Clase de equivalencia numerada | Valor representativo | Técnica | Oráculo |
|---|---|---|---|---|
| Recuentos P, D, S, C | `CNT-CE-1`: cero; `CNT-CE-2`: positivo; `CNT-CE-3`: valor máximo representable | `0`; `1`; `Integer.MAX_VALUE` | CE, VL ligera | Se conservan sin modificación |
| Recuentos P, D, S, C | `CNT-CE-4`: negativo sospechoso | `-1` | CJ | La implementación lo conserva; el contrato no define validación |
| Mapa de prioridades | `PRI-CE-1`: completo, no nulo; `PRI-CE-2`: vacío o clave ausente; `PRI-CE-3`: mapa null; `PRI-CE-4`: valor null | ceros/positivos para `URGENTE`, `PREFERENTE`, `ORDINARIO`; `{}`; null; `{URGENTE:null}` | CE, CJ | suma claves iguales; valor/clave ausente aporta 0; mapa null activa aviso |
| Mapas de prioridades D y S | `PRI-CE-5`: ambos null; `PRI-CE-6`: uno null | null/null; null/mapa completo | CE | null sólo si ambos mapas son null; si sólo uno lo es, el otro aporta sus valores |
| Mapa de estados de citas | `EST-CE-1`: completo; `EST-CE-2`: vacío/estado ausente; `EST-CE-3`: null | valores para `ASIGNADA`, `CONFIRMADA`, `REALIZADA`, `CANCELADA`; `{}`; null | CE, CJ | estado ausente aporta 0; mapa null activa aviso |
| Lista de médicos | `ENC-CE-1`: vacía; `ENC-CE-2`: no vacía; `ENC-CE-3`: null; `ENC-CE-4`: elemento null | `[]`; lista de `PuntuacionMedico`; null; `[null]` | CE, CJ | vacío válido; null activa aviso; elemento null produce NPE al copiar el DTO |
| Puntuación media | `MED-CE-1`: presente; `MED-CE-2`: null | cinco valores `Double` y recuento; null | CE, CJ | null activa aviso de encuestas |
| Cada valoración `Double` | `VAL-CE-1`: null; `VAL-CE-2`: dentro de 1–5; `VAL-CE-3`: fuera de rango/no finita | null; 1.0/5.0; 0.0/6.0/`NaN`/infinito | CE, CJ | se conserva; esta capa no valida el rango |
| Respuesta de cada servicio | `SRV-CE-1`: respuesta; `SRV-CE-2`: `RuntimeException` | datos válidos; `IllegalStateException` | CE, CJ | añade aviso del subsistema que falla y sigue con los demás |

Límite ligero: para un contador, `0` y `1` representan ausencia/presencia de actividad; no se recorre el intervalo entero. Se incluye `Integer.MAX_VALUE` para comprobar que la capa no normaliza valores, no para afirmar que sea un volumen de negocio permitido.

### 3.2 Entradas de controladores, HTTP y ventana

| Variable | Clase de equivalencia numerada | Valor representativo | Oráculo |
|---|---|---|---|
| Dependencias de constructores | `DEP-CE-1`: presente; `DEP-CE-2`: ausente (una cada vez) | objeto / null | instancia / `NullPointerException` |
| Avisos del servidor | `AV-CE-1`: null; `AV-CE-2`: vacío; `AV-CE-3`: con elemento | null; `[]`; `["aviso"]` | mensaje simple / simple / con avisos |
| Servicio del controlador | `SER-CE-1`: devuelve estadísticas; `SER-CE-2`: lanza; `SER-CE-3`: devuelve null | DTO; `RuntimeException`; null | resultado correcto / resultado de error |
| Resultado del controlador cliente | `RES-CE-1`: null; `RES-CE-2`: correcto con estadísticas; `RES-CE-3`: correcto sin estadísticas; `RES-CE-4`: incorrecto | resultados representativos | error de conexión / mostrar estadísticas / error de conexión / mostrar mensaje |
| Mensaje de resultado | `MSG-CE-1`: texto; `MSG-CE-2`: vacío; `MSG-CE-3`: espacios; `MSG-CE-4`: null | `"rechazado"`; `""`; `"  "`; null | se muestra texto o se usa mensaje de conexión |
| URL | `URL-CE-1`: base; `URL-CE-2`: barra final; `URL-CE-3`: barras múltiples; `URL-CE-4`: inválida/sin esquema | `http://localhost:7070`, `/`, `///`, URI no HTTP | ruta `/estadisticas`; dirección no usable se traduce a `ErrorComunicacionException` |
| Respuesta HTTP | `HTTP-CE-1`: JSON correcto; `HTTP-CE-2`: resultado incorrecto; `HTTP-CE-3`: vacío/malformado; `HTTP-CE-4`: null; `HTTP-CE-5`: propiedades desconocidas; `HTTP-CE-6`: mensaje null/blanco | cuerpos JSON equivalentes | DTO o `ErrorComunicacionException` según validación |
| Transporte HTTP | `NET-CE-1`: respuesta; `NET-CE-2`: `IOException`; `NET-CE-3`: `InterruptedException` | respuesta; E/S; interrupción | resultado / excepción traducida / excepción traducida y flag restaurado |
| Contenido de ventana | `UI-CE-1`: cero; `UI-CE-2`: positivo; `UI-CE-3`: null; `UI-CE-4`: colección vacía; `UI-CE-5`: con datos | contadores, mapas, puntuaciones y avisos | formateo según métodos auxiliares |
| Acción del botón | `ACT-CE-1`: acción; `ACT-CE-2`: null | acción contadora / null | acción una vez / NPE al pulsar |
| Mensaje de error | `ERR-CE-1`: texto; `ERR-CE-2`: vacío; `ERR-CE-3`: null | `"error"`; `""`; null | contenido se pasa a la alerta; tratamiento visual no definido |

Los límites de URL son estructurales (sin barra, con barra, varias barras) y no de longitud: no hay límite de longitud especificado. El transporte con interrupción se prueba como caso aislado para evitar que el estado interrumpido contamine otros tests.

## 4. Each use y pairwise

### 4.1 `ServicioEstadisticasImpl`

Para cada servicio, each use separa las salidas normal y de fallo. Casos mínimos adicionales:

| Id | Técnica | Entradas (servicios distintos de los indicados: OK) | Resultado esperado | Postcondición |
|---|---|---|---|---|
| SE-EU-01 | EU | P, D, S, C y E con respuestas completas; todos los recuentos en 0 | DTO con ceros, mapas correspondientes, sin avisos | dobles no modificados |
| SE-EU-02 | EU/VL | Recuentos 1; prioridades D={URGENTE:2}, S={URGENTE:3}; estados de cita completos | recuentos conservados; URGENTE=5; cada estado conservado | mapa y listas resultantes son copias inmutables |
| SE-EU-03 | EU/CJ | mapa D vacío y S con una prioridad; estados de cita vacío | mapa de prioridades con valores ausentes a 0; estados a 0 | no se altera ningún mapa de entrada |
| SE-EU-04 | EU | mapa D null y S presente | mapa combinado del S | D se registra con aviso; se mantiene dato de S |
| SE-EU-05 | EU/MC | mapas D y S ambos null | prioridades null | ambos avisos permanecen en la lista |
| SE-EU-06 | EU/CJ | solo pacientes lanza `RuntimeException` | aviso `AVISO_PACIENTES`; otros resultados disponibles | los demás servicios siguen consultándose |
| SE-EU-07 | EU/CJ | solo solicitudes diagnósticas lanza | aviso diagnóstico; recuento y mapa diagnósticos null; el resto se procesa | los demás servicios siguen consultándose |
| SE-EU-08 | EU/CJ | solo seguimiento lanza | aviso seguimiento; otros subsistemas disponibles | los demás servicios siguen consultándose |
| SE-EU-09a | EU/CJ | `getNumCitas` lanza | aviso citas; campos de citas null | los demás servicios siguen consultándose |
| SE-EU-09b | EU/CJ | `getEstadosCitas` lanza después de devolver el total | aviso citas; se conserva `numCitas` y recuentos por estado null | los demás servicios siguen consultándose |
| SE-EU-10a/b | EU/CJ | falla por separado cada getter de encuestas | aviso encuestas, lista vacía y media null | no se filtra dato parcial de encuestas |
| SE-EU-10c/d | EU/CJ | lista de médicos null / media null, de uno en uno | aviso encuestas, lista vacía y media null | no se filtra dato parcial de encuestas |
| SE-EU-11a/b | EU/CJ | mapa de prioridades de diagnóstico / seguimiento retorna null, de uno en uno | aviso del subsistema afectado; no se propaga excepción | otro subsistema de prioridades sigue disponible |
| SE-EU-12 | EU/CJ | un valor de mapa es null o una clave no está | se aporta 0 a la suma/recuento | mapa de entrada intacto |
| SE-EU-13 | EU/PW | un servicio falla y otro devuelve datos no triviales | aviso del fallido y dato del otro | cada subsistema conserva aislamiento |
| SE-EU-14 | EU/CJ | mapa de estados de citas null después de un total válido | aviso de citas; `numCitas` se conserva y los recuentos por estado quedan null | no se propaga excepción |
| SE-EU-15 | PF | lista de encuestas contiene un elemento null | `NullPointerException` al copiar la lista al construir `Estadisticas` | no se devuelve un DTO parcial |
| SE-EU-16 | CJ | contador del servicio de pacientes devuelve -1 | -1 se conserva; la clase no valida el rango | resultado mantiene el dato suministrado |
| SE-EU-17 | PF/VL | D={URGENTE:`Integer.MAX_VALUE`}, S={URGENTE:1} | la suma actual produce `Integer.MIN_VALUE`; comportamiento pendiente de decisión | mapas de entrada no modificados |

`SE-PW-01..08` usa los factores `P`, `D`, `S`, `C`, `E` (normal/fallo), según `CdU36-SE.pict.txt`. En este modelo `FALLO` significa que falla la primera consulta de cada subsistema (`getNumSolicitudes`, `getNumCitas` o `getPuntuacionesMedicos`), por lo que su recuento queda null. Cada fila comprueba avisos y que los subsistemas no fallidos siguen informando datos. Es una combinación **pairwise**, no un sustituto de los casos each use: null, mapa incompleto, excepciones de getters secundarios y estados no se codifican en los dos niveles.

| Id | Técnica | P | D | S | C | E | Resultado esperado / postcondición |
|---|---|---|---|---|---|---|---|
| SE-PW-01 | PW | OK | OK | OK | OK | OK | sin avisos; todos los datos conservados |
| SE-PW-02 | PW | OK | OK | FALLO | OK | FALLO | avisos de seguimiento y encuestas; datos P/D/C disponibles |
| SE-PW-03 | PW | OK | FALLO | OK | FALLO | OK | avisos de diagnóstico y citas; datos P/S/E disponibles |
| SE-PW-04 | PW | OK | FALLO | FALLO | FALLO | FALLO | avisos de D/S/C/E; pacientes disponibles |
| SE-PW-05 | PW | FALLO | OK | OK | FALLO | FALLO | avisos de P/C/E; datos D/S disponibles |
| SE-PW-06 | PW | FALLO | OK | FALLO | FALLO | OK | avisos de P/S/C; datos D/E disponibles |
| SE-PW-07 | PW | FALLO | FALLO | OK | OK | FALLO | avisos de P/D/E; datos S/C disponibles |
| SE-PW-08 | PW | FALLO | FALLO | FALLO | OK | OK | avisos de P/D/S; datos C/E disponibles |

### 4.2 Controlador de servidor y rutas

| Id | Técnica | Unidad | Entrada | Resultado esperado | Postcondición |
|---|---|---|---|---|---|
| SC-EU-01 | EU | constructor del servicio | cinco dependencias no null | instancia | dependencias no modificadas |
| SC-EU-02..06 | EU/CJ | constructor del servicio | hacer null una dependencia diferente en cada caso | `NullPointerException` identificando la dependencia | no se crea instancia |

`SC-PW-01..08` comprueba pares de dependencias presentes/null. Si hay una o más dependencias null, el oráculo es `NullPointerException`; con todas presentes se construye el servicio.

| Id | Técnica | P | D | S | C | E | Resultado / postcondición |
|---|---|---|---|---|---|---|---|
| SC-PW-01 | PW | PRESENTE | PRESENTE | PRESENTE | PRESENTE | PRESENTE | instancia creada |
| SC-PW-02 | PW | PRESENTE | PRESENTE | NULL | PRESENTE | NULL | `NullPointerException`; no se crea instancia |
| SC-PW-03 | PW | PRESENTE | NULL | PRESENTE | NULL | PRESENTE | `NullPointerException`; no se crea instancia |
| SC-PW-04 | PW | PRESENTE | NULL | NULL | NULL | NULL | `NullPointerException`; no se crea instancia |
| SC-PW-05 | PW | NULL | PRESENTE | PRESENTE | NULL | NULL | `NullPointerException`; no se crea instancia |
| SC-PW-06 | PW | NULL | PRESENTE | NULL | NULL | PRESENTE | `NullPointerException`; no se crea instancia |
| SC-PW-07 | PW | NULL | NULL | PRESENTE | PRESENTE | NULL | `NullPointerException`; no se crea instancia |
| SC-PW-08 | PW | NULL | NULL | NULL | PRESENTE | PRESENTE | `NullPointerException`; no se crea instancia |

| Id | Técnica | Unidad | Entrada | Resultado esperado | Postcondición |
|---|---|---|---|---|---|
| CS-EU-01 | EU | constructor | servicio presente | instancia | servicio no modificado |
| CS-EU-02 | EU/CJ | constructor | servicio null | `NullPointerException` | no se crea instancia |
| CS-EU-03a | EU/MC | `getEstadisticas` | estadística con avisos null | correcto; `"Estadísticas generadas."` | estadística se conserva en resultado |
| CS-EU-03b | EU/MC | `getEstadisticas` | estadística con avisos vacío | correcto; `"Estadísticas generadas."` | estadística se conserva en resultado |
| CS-EU-04 | EU/DC | `getEstadisticas` | estadística con avisos | correcto; `"Estadísticas generadas con avisos."` | estadística se conserva en resultado |
| CS-EU-05 | EU/CJ | `getEstadisticas` | servicio lanza `RuntimeException` | `ResultadoEstadisticas.error(ERROR_ESTADISTICAS)` | excepción no se propaga |
| CS-EU-06 | EU/PF | `getEstadisticas` | servicio devuelve null | `ResultadoEstadisticas.error(ERROR_ESTADISTICAS)` por NPE capturada | excepción no se propaga |
| RC-EU-01 | EU | constructor | controlador presente | instancia | controlador no modificado |
| RC-EU-02 | EU/CJ | constructor | controlador null | `NullPointerException` | no se crea instancia |
| RC-EU-03 | EU/DC | ruta | resultado correcto | GET registrado; HTTP 200 y JSON con el resultado | una petición GET produce una respuesta |
| RC-EU-04 | EU/DC | ruta | resultado incorrecto | GET registrado; HTTP 500 y JSON con el resultado | una petición GET produce una respuesta |
| RC-EU-05 | EU/CJ | `registrar(null)` | `NullPointerException` al registrar el GET | no se registra ruta |
| RC-PF-01 | PF | controlador devuelve null | NPE al consultar `correcto`; Javalin responde error 500 | no se serializa resultado |

La ruta sólo asigna estado y serializa; no contiene decisiones adicionales. La comprobación de extremo a extremo del registro requiere levantar la app de prueba en memoria y enviar GET; no se debe confundir con una prueba unitaria de la lógica del controlador.

### 4.3 Cliente HTTP

| Id | Técnica | Unidad | Entrada | Resultado esperado | Postcondición |
|---|---|---|---|---|---|
| CH-EU-01a | EU | constructor de un parámetro | URL válida sin barra | instancia con `HttpClient` por defecto | URL base conservada |
| CH-EU-01b | EU | constructor de dos parámetros | URL válida sin barra y HTTP presente | instancia | URL base conservada |
| CH-EU-02 | EU/VL | constructor | URL con una o varias barras finales | instancia; se elimina el sufijo de barras | ruta final sin barras duplicadas |
| CH-EU-03 | EU/CJ | constructor | URL null | `NullPointerException` | no se crea instancia |
| CH-EU-04 | EU/CJ | constructor | HTTP null | `NullPointerException` | no se crea instancia |
| CH-EU-05 | EU | `getEstadisticas` | cuerpo JSON de éxito válido | GET a `/estadisticas`; DTO correcto | se realiza exactamente un GET |
| CH-EU-06 | EU | `getEstadisticas` | cuerpo JSON de resultado incorrecto con mensaje | DTO incorrecto conservado | cuerpo de respuesta no modificado |
| CH-EU-07 | EU/CJ | `getEstadisticas` | cuerpo vacío, JSON malformado o no JSON | `ErrorComunicacionException` con causa de E/S/deserialización | no se devuelve resultado parcial |
| CH-EU-08 | EU/CJ | `getEstadisticas` | cuerpo literal `null` | `ErrorComunicacionException` (respuesta no válida) | no se devuelve resultado |
| CH-EU-09 | EU/CJ | `getEstadisticas` | resultado sin mensaje, mensaje null o blanco | `ErrorComunicacionException` (respuesta no válida) | no se devuelve resultado |
| CH-EU-10 | EU | `getEstadisticas` | respuesta incluye propiedad desconocida | DTO válido; desconocidos ignorados | los campos conocidos se conservan |
| CH-EU-11 | EU/CJ | `getEstadisticas` | `IOException` | `ErrorComunicacionException`, causa preservada | se libera el intento de petición |
| CH-EU-12 | EU/CJ | `getEstadisticas` | `InterruptedException` | `ErrorComunicacionException`; hilo queda interrumpido | limpiar la interrupción en teardown del test |
| CH-EU-13 | EU/CJ | `getEstadisticas` | URL sin esquema o URI inválida al construir petición | `ErrorComunicacionException` de dirección inválida | `HttpClient.send` no se invoca |
| CH-MC-01..04 | MC/DC | cuerpo con resultado null / mensaje null / mensaje blanco / mensaje válido, de uno en uno | error de comunicación para las tres primeras formas; DTO para la última | ningún resultado inválido se devuelve |

`CH-PW-01..04` varía URL (válida/sin esquema), transporte (respuesta/fallo) y cuerpo (válido/no válido). Con URL inválida no se consume la respuesta del doble; se conserva el caso para verificar que el fallo de URI precede a `HttpClient.send`.

| Id | Técnica | URL | Transporte | Cuerpo | Resultado esperado / postcondición |
|---|---|---|---|---|---|
| CH-PW-01 | PW | VALIDA | RESPUESTA | VALIDO | resultado deserializado; se invoca HTTP una vez |
| CH-PW-02 | PW | VALIDA | FALLO | NO_VALIDO | `ErrorComunicacionException`; fallo de transporte tiene precedencia |
| CH-PW-03 | PW | SIN_ESQUEMA | RESPUESTA | NO_VALIDO | error de dirección; HTTP no se invoca |
| CH-PW-04 | PW | SIN_ESQUEMA | FALLO | VALIDO | error de dirección; no se consume el fallo del transporte |

### 4.4 Controlador del cliente

| Id | Técnica | Entrada del cliente / preparación de vista | Oráculo | Postcondición |
|---|---|---|---|---|
| CC-EU-01 | EU | constructor con vista y cliente presentes | instancia | dependencias no modificadas |
| CC-EU-02 | EU/CJ | vista null o cliente null, de uno en uno | `NullPointerException` | no se crea instancia |
| CC-EU-03 | EU/DC | resultado correcto y estadísticas presentes | carga true, mostrar estadísticas, carga false | orden exacto: iniciar, mostrar, detener |
| CC-EU-04 | EU/DC | resultado incorrecto con mensaje | carga true, mostrar error con ese mensaje, carga false | formulario/vista no recibe estadísticas |
| CC-EU-05a/b/c | EU/MC | resultado incorrecto con mensaje null / vacío / espacios, uno por caso | error con `MENSAJE_SIN_CONEXION`; carga false | carga siempre detenida |
| CC-EU-06 | EU/CJ | resultado null | error con `MENSAJE_SIN_CONEXION`; carga false | carga siempre detenida |
| CC-EU-07 | EU/MC | resultado correcto pero estadísticas null | error con `MENSAJE_SIN_CONEXION`; carga false | no se muestran datos |
| CC-EU-08 | EU/CJ | cliente lanza `ErrorComunicacionException` | error de conexión; carga false | excepción traducida a la vista |
| CC-EU-09 | EU/CJ | cliente lanza otra `RuntimeException` | excepción propagada; carga false por `finally` | carga siempre detenida |
| CC-PW-01..04 | PW | combinación de booleano correcto, estadísticas presentes/null y mensaje texto/blanco según `CdU36-CC.pict.txt` | verificar la rama elegida y el orden de llamadas; cubre respuestas contradictorias | carga false en todas las rutas que entran al `try` |

| Id | Técnica | correcto | estadísticas | mensaje | Resultado / postcondición |
|---|---|---|---|---|---|
| CC-PW-01 | PW | SI | PRESENTES | TEXTO | muestra estadísticas; mensaje ignorado; termina carga |
| CC-PW-02 | PW | SI | NULL | BLANCO | error de conexión; termina carga |
| CC-PW-03 | PW | NO | PRESENTES | BLANCO | error de conexión; no muestra estadísticas |
| CC-PW-04 | PW | NO | NULL | TEXTO | muestra el mensaje de rechazo; no muestra estadísticas |

### 4.5 Ventana

| Id | Técnica | Unidad / entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| VE-EU-01 | EU | constructor | componentes principales presentes; botón con id `botonGenerarEstadisticas` | ventana lista para interacción |
| VE-EU-02a | EU | registrar acción y pulsar botón | acción ejecutada exactamente una vez | acción sólo se ejecuta por evento |
| VE-EU-02b | CJ | registrar null y pulsar botón | `NullPointerException` al ejecutar la lambda | error sólo ocurre al pulsar |
| VE-EU-03 | EU/DC | `mostrarCargando(true)` | botón deshabilitado y etiqueta `"Generando estadísticas..."` | estado visible como cargando |
| VE-EU-04 | EU/DC | `mostrarCargando(false)` | botón habilitado y etiqueta vacía | estado visible como inactivo |
| VE-EU-05 | EU | estadísticas completas | etiquetas incluyen recuentos, suma de solicitudes, prioridades y puntuaciones con dos decimales (`Locale.ROOT`) | contenido reemplazado por la estadística actual |
| VE-EU-06 | EU/MC | contadores diagnósticos/seguimiento null, individualmente | total `"No disponible"` | resto del contenido actualizado |
| VE-EU-07 | EU/DC | mapa de prioridades null | `"No disponible"`; vacío o claves ausentes muestran valores como 0 | resto del contenido actualizado |
| VE-EU-08 | EU/MC | lista de puntuaciones null/vacía | texto `"No hay puntuaciones disponibles."` | no se generan filas de médico |
| VE-EU-09 | EU | lista con varios médicos | una etiqueta por médico; valores null se muestran `"No disponible"` | una fila por elemento de entrada |
| VE-EU-10 | EU/DC | media null | `"No disponible"` | resto del contenido actualizado |
| VE-EU-11 | EU/MC | avisos null/vacíos/con texto | etiqueta vacía / texto `Avisos:` con mensajes | aviso previo se sustituye |
| VE-EU-12 | PF | parámetro `Estadisticas` null | `NullPointerException` al intentar acceder a los campos | no hay actualización completa |
| VE-PW-01..08 | PW | contadores presentes/null, mapa presente/null, médicos con/sin filas, media presente/null, avisos sin/con | combinaciones de `CdU36-VE.pict.txt`; inspeccionar ramas de presentación | cada sección refleja su entrada y no altera el DTO |
| VE-EU-13 | EU | mensaje de error con ventana de prueba | alerta de error se crea con título, encabezado y texto; requiere cerrar diálogo | diálogo cerrado al terminar la prueba |

| Id | Técnica | contadores | prioridades | médicos | media | avisos | Resultado / postcondición |
|---|---|---|---|---|---|---|---|
| VE-PW-01 | PW | PRESENTES | PRESENTES | CON_PUNTUACIONES | PRESENTE | SIN_AVISOS | renderiza valores completos |
| VE-PW-02 | PW | PRESENTES | PRESENTES | SIN_PUNTUACIONES | NULL | CON_AVISOS | muestra vacío de médicos, media no disponible y avisos |
| VE-PW-03 | PW | PRESENTES | NULL | CON_PUNTUACIONES | NULL | SIN_AVISOS | prioridades y media no disponibles; médicos visibles |
| VE-PW-04 | PW | PRESENTES | NULL | SIN_PUNTUACIONES | PRESENTE | CON_AVISOS | prioridades no disponibles; puntuación media y avisos visibles |
| VE-PW-05 | PW | NULL | PRESENTES | CON_PUNTUACIONES | NULL | CON_AVISOS | total no disponible; conserva las demás secciones |
| VE-PW-06 | PW | NULL | PRESENTES | SIN_PUNTUACIONES | PRESENTE | SIN_AVISOS | total no disponible; media visible |
| VE-PW-07 | PW | NULL | NULL | CON_PUNTUACIONES | PRESENTE | CON_AVISOS | contadores/prioridades no disponibles; médicos, media y avisos visibles |
| VE-PW-08 | PW | NULL | NULL | SIN_PUNTUACIONES | NULL | SIN_AVISOS | se muestran los marcadores de datos no disponibles |

| Id | Técnica | Condiciones | Resultado esperado | Postcondición |
|---|---|---|---|---|
| VE-MC-01 | MC/DC | diagnóstico null; seguimiento presente | total `"No disponible"` | se actualizan las demás etiquetas |
| VE-MC-02 | MC/DC | diagnóstico presente; seguimiento null | total `"No disponible"` | se actualizan las demás etiquetas |
| VE-MC-03 | MC/DC | diagnóstico y seguimiento presentes | total es su suma | se actualizan las demás etiquetas |
| VE-MC-04 | MC/DC | lista de médicos null | texto de ausencia | no se generan filas de médicos |
| VE-MC-05 | MC/DC | lista de médicos vacía | texto de ausencia | no se generan filas de médicos |
| VE-MC-06 | MC/DC | lista de médicos no vacía | fila por puntuación | no aparece texto de ausencia |
| VE-MC-07 | MC/DC | avisos null | etiqueta vacía | se limpian avisos anteriores |
| VE-MC-08 | MC/DC | lista de avisos vacía | etiqueta vacía | se limpian avisos anteriores |
| VE-MC-09 | MC/DC | lista de avisos con elemento | etiqueta con `Avisos:` | avisos renderizados |

| VE-EU-14 | PF/VL | solicitudes diagnósticas `Integer.MAX_VALUE`; seguimiento 1 | la suma actual produce `Integer.MIN_VALUE`; comportamiento pendiente de decisión | no se modifica el DTO de origen |

Para los límites de formato se usa `0`, `1` y valores null; para puntuaciones `0.0`, `1.0`, `5.0`, `NaN` e infinito comprueban sólo el formateo, no una regla de dominio. El cálculo total con valores grandes puede desbordar `int`; no se asigna oráculo de negocio sin confirmación.

### 4.6 Records con lógica explícita

| Id | Técnica | Unidad | Entrada | Resultado esperado | Postcondición |
|---|---|---|---|---|---|
| DT-EU-01 | EU | `Estadisticas` servidor y cliente | colecciones completas | colección recibida copiada; mutación posterior de la original no altera el record | copia inmutable; intento de mutación lanza `UnsupportedOperationException` |
| DT-EU-02 | EU | `Estadisticas` servidor y cliente | mapa/lista/avisos null | null se conserva | record creado |
| DT-EU-03 | CJ | `Estadisticas` servidor y cliente | colección con elemento/clave/valor null | `NullPointerException` de `Map.copyOf`/`List.copyOf` | no se crea record |
| DT-EU-04 | EU | `ResultadoEstadisticas.error` servidor | mensaje cualquiera, incluso null | correcto=false, mensaje conservado y estadísticas=null | retorno coherente de error |

`DT-PW-01..04` varía presencia/null de las tres colecciones copiadas por el constructor de `Estadisticas`; el resto de campos usa valores de referencia y se conserva.

| Id | Técnica | Prioridades | Puntuaciones | Avisos | Resultado / postcondición |
|---|---|---|---|---|---|
| DT-PW-01 | PW | PRESENTE | PRESENTE | PRESENTE | las tres colecciones se copian |
| DT-PW-02 | PW | PRESENTE | NULL | NULL | prioridades copiada; las otras dos siguen null |
| DT-PW-03 | PW | NULL | PRESENTE | NULL | puntuaciones copiadas; prioridades y avisos siguen null |
| DT-PW-04 | PW | NULL | NULL | PRESENTE | avisos copiados; las otras dos siguen null |

## 5. Cobertura de decisiones y MC/DC

Cada decisión debe tener al menos una salida true y otra false. En las condiciones compuestas se usa MC/DC cuando la condición se puede aislar. Las filas pueden reutilizar casos `EU`/`PW`.

### 5.1 Servicio

| Decisión | true | false |
|---|---|---|
| Constructor: cada dependencia `== null` | `SC-EU-02..06`, una null cada vez | `SC-EU-01` |
| Captura de fallo de cada subsistema | `SE-EU-06..09`, `SE-EU-10a/b` | `SE-EU-01` |
| Prioridades ambas null (`A && B`) | `SE-MC-01` | `SE-MC-02` / `SE-MC-03` |
| Mapa pasado a `valor` es null | `SE-EU-04` o mapa null de estados | `SE-EU-02` |
| Valor de mapa para clave es null/ausente | `SE-EU-03` | `SE-EU-02` |
| Lista/valor encuesta requerido es null | `SE-EU-10c/d` | `SE-EU-01` |

Tabla MC/DC para `prioridadesDiagnosticas == null && prioridadesSeguimiento == null`:

| Caso | Diagnósticas null (A) | Seguimiento null (B) | Decisión | Resultado |
|---|---:|---:|---:|---|
| SE-MC-01 | sí | sí | true | mapa combinado null |
| SE-MC-02 | no | sí | false | mapa de diagnósticas más ceros |
| SE-MC-03 | sí | no | false | mapa de seguimiento más ceros |

### 5.2 Controladores y HTTP

| Decisión compuesta | Casos true/false | Tabla de verdad MC/DC |
|---|---|---|
| CS: `avisos == null || avisos.isEmpty()` | `CS-EU-03a/b` true; `CS-EU-04` false | A=null → true (B no se evalúa); A=no, B=vacío → true; A=no, B=no vacío → false |
| CC: `resultado.correcto() && resultado.estadisticas() != null` | `CC-EU-03` true; `CC-EU-07`/`CC-PW` false | correcto sí + estadísticas presentes → true; correcto no + presentes → false; correcto sí + null → false |
| CC: `mensaje == null || mensaje.isBlank()` | `CC-EU-05a/b/c` true; `CC-EU-04` false | mensaje null → true (B no se evalúa); texto blanco → true; texto no blanco → false |
| CH: `resultado == null || mensaje == null || mensaje.isBlank()` | `CH-EU-08..09` true; `CH-EU-05` false | A resultado null → true; A no, B mensaje null → true; A/B no, C blanco → true; A/B/C no → false |

Las dos primeras condiciones compuestas `A || B` requieren tres filas porque Java evalúa con cortocircuito. En la condición del cliente HTTP, el resultado null impide evaluar los accesores posteriores; se usa el valor «no evaluado».

Tablas de verdad para los casos MC/DC compuestos:

| Unidad / caso | A | B | C | Decisión | Oráculo |
|---|---|---|---|---|---|
| CS-MC-01 | `avisos == null`: sí | no evaluado | — | true | mensaje simple |
| CS-MC-02 | no | `avisos.isEmpty()`: sí | — | true | mensaje simple |
| CS-MC-03 | no | no | — | false | mensaje con avisos |
| CC-MC-01 (`correcto && estadisticas != null`) | correcto: sí | estadísticas presentes: sí | — | true | `mostrarEstadisticas` |
| CC-MC-02 | correcto: no | presentes: sí | — | false | `mostrarError` |
| CC-MC-03 | correcto: sí | presentes: no | — | false | `mostrarError` |
| CC-MC-04 (`mensaje == null || mensaje.isBlank()`) | null: sí | no evaluado | — | true | error de conexión |
| CC-MC-05 | no | blanco: sí | — | true | error de conexión |
| CC-MC-06 | no | blanco: no | — | false | mensaje recibido |
| CH-MC-01 (`resultado == null || mensaje == null || mensaje.isBlank()`) | resultado null: sí | no evaluado | no evaluado | true | error de comunicación |
| CH-MC-02 | no | mensaje null: sí | no evaluado | true | error de comunicación |
| CH-MC-03 | no | no | mensaje blanco: sí | true | error de comunicación |
| CH-MC-04 | no | no | mensaje blanco: no | false | DTO devuelto |

En `ControladorEstadisticasImpl`, `CC-MC-02` usa un resultado incorrecto con estadísticas presentes para aislar la primera condición; `CC-MC-03` usa correcto con estadísticas null para aislar la segunda. Los casos `CC-EU-05a/b/c`, `CC-EU-07` y `CC-PW` reutilizan las filas indicadas.

### 5.3 Ventana

| Decisión | Casos true | Casos false | MC/DC |
|---|---|---|---|
| Total: diagnóstico null `||` seguimiento null | `VE-EU-06` | `VE-EU-05` | diagnostico null / seguimiento presente; diagnóstico presente / seguimiento null; ambos presentes |
| Médicos null `||` vacíos | `VE-EU-08` | `VE-EU-09` | lista null; lista vacía; lista no vacía |
| Avisos null `||` vacíos | `VE-EU-11` | `VE-EU-05` | avisos null; vacíos; con elementos |
| Prioridades null | `VE-EU-07` | `VE-EU-05` | decisión simple |
| Media null | `VE-EU-10` | `VE-EU-05` | decisión simple |

No hay decisiones de validación en `alPulsarGenerar` ni en `mostrarCargando`. Los recorridos de los estados individuales de cita/prioridad se cubren con mapa completo, vacío y claves ausentes.

## 6. Casos de decisión y postcondiciones

| Id | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| SE-EU-01 | EU/DC | todos los servicios normales y colecciones completas | estadísticas completas sin avisos | dependencias no modificadas |
| SE-EU-06..08, SE-EU-09a/b, SE-EU-10a/b | EU/DC | una excepción independiente por subsistema | aviso correspondiente | consulta continúa para los otros subsistemas |
| SE-MC-01..03 | MC/DC | combinaciones de mapas null de §5.1 | null sólo si ambos mapas son null | mapa resultante no se modifica después |
| CS-EU-03a/b, CS-EU-04 | EU/DC | avisos null/vacíos frente a no vacíos | mensaje simple frente a mensaje con avisos | resultado correcto y conserva estadísticas |
| CS-EU-05..06 | EU/DC | servicio lanza o devuelve null | resultado de error con constante de error | no propaga excepción |
| RC-EU-03..04 | EU/DC | controlador responde correcto / incorrecto | 200 / 500 | cuerpo JSON serializado |
| CH-MC-01..04 | MC/DC | resultado/mensaje nulos, blanco o válido | error de comunicación / resultado válido | el hilo no queda interrumpido salvo caso `InterruptedException` |
| CC-MC-01..06 | MC/DC | correcto/estadísticas/mensaje combinados | muestra o muestra error | siempre se apaga indicador de carga |
| VE-MC-01..09 | MC/DC | campos null/no null descritos en §5.3 | total/filas/avisos correctos | componentes actualizados sin reemplazar resultado |
| DT-EU-01..03 | EU/DC | colecciones null / presentes / con elemento null | null se conserva / copia creada / NPE | modificar origen no modifica record |

## 7. Posibles fallos y dudas del contrato

Los siguientes casos son conjeturas para comprobar el comportamiento implementado. No se cambia producción en esta fase.

| Código | Posible fallo / incertidumbre | Resultado que se propone como oráculo | Casos |
|---|---|---|---|
| PF-1 | El mapa de estados de citas es null tras obtener el total | aviso de citas; se conserva `numCitas`, los recuentos por estado quedan null | SE-EU-14 |
| PF-2 | Un mapa contiene valor null para una prioridad/estado | que se interprete como cero, igual que una clave ausente | SE-EU-12 |
| PF-3 | Encuestas retorna lista null o media null | aviso de encuestas, lista vacía y media null | SE-EU-10c/d |
| PF-4 | La media se obtiene después de una lista de médicos correcta, pero falla | no entregar una lista parcial; dejar ambos campos en estado de error | SE-EU-10b |
| PF-5 | El servicio de pacientes devuelve recuento negativo | no hay regla de dominio aquí; conservar el valor y dejarlo señalado para decisión | SE-EU-16 |
| PF-6 | `ClienteEstadisticasHttp` no verifica el código HTTP | se deserializa el cuerpo; no se debe esperar que un 4xx/5xx genere error por sí solo | CH-EU-06..07 |
| PF-7 | JSON con `"correcto": true` pero `estadisticas` null | el cliente HTTP devuelve DTO; el controlador cliente presenta error de conexión | CH-EU-05, CC-EU-07 |
| PF-8 | La ventana recibe null como argumento completo | NPE; ninguna especificación define mensaje alternativo | VE-EU-12 |
| PF-9 | `Runnable` null en la ventana | al pulsar, NPE; no hay validación en el método de registro | VE-EU-02b |
| PF-10 | Desbordamiento al sumar solicitudes o prioridades (`int`) | Java puede desbordar; hace falta decidir si el comportamiento actual se acepta | VE-EU-14; SE-EU-17 |
| PF-11 | Doble de `ServicioEstadisticas` devuelve `Estadisticas` null al controlador servidor | NPE atrapada y resultado de error | CS-EU-06 |
| PF-12 | Una ruta recibe respuesta null del controlador | el código intenta acceder a `correcto()`; se espera fallo de serialización/ejecución, no contrato HTTP definido | RC-PF-01 |

### Hallazgos de Fase 2

| Código | Casos | Evidencia | Propuesta pendiente |
|---|---|---|---|
| ⚠ PX-1 | VE-EU-07a/b | Con mapa de prioridades vacío o parcial, la ventana muestra `"No disponible"` para claves ausentes; el oráculo del diseño espera `0`. | Confirmar si los valores ausentes deben mostrarse como cero; si se confirma, corregir la presentación en Fase 3. |

### Dudas a resolver antes de convertir estos oráculos en tests

1. ¿Un servicio puede devolver recuentos negativos, puntuaciones fuera de 1–5, `NaN` o infinito, o deben considerarse datos inválidos?
2. ¿La consulta de citas debe tratar un mapa null como aviso recuperable igual que ya se hace con los otros subsistemas?
3. Si `getPuntuacionesMedicos()` funciona y `getPuntuacionMedia()` falla, ¿se desea descartar la lista válida o conservarla?
4. ¿Debe `ClienteEstadisticasHttp` rechazar respuestas HTTP no 2xx? El comportamiento actual sólo valida el cuerpo.
5. ¿Qué respuesta debe dar la ruta ante un `ResultadoEstadisticas` null? ¿Debe ser HTTP 500 con JSON de error?
6. ¿Se acepta el desbordamiento de `int` al sumar solicitudes, o debe evitarse?
7. ¿Se prueban las alertas JavaFX con diálogo modal automatizado, o se excluye `mostrarError` de unitarias y se deja para prueba manual/integración?
8. ¿La palabra "válido" para `URL` incluye una URI sin esquema HTTP/HTTPS? `URI.create` permite algunas URI que luego no admite `HttpRequest`.
9. ¿Se exige que las colecciones de `Estadisticas` rechacen null internos, como hace hoy `Map.copyOf`/`List.copyOf`?

## 8. PICT

Se incluyen modelos y semillas en esta carpeta. El each use es complementario y conserva las clases de equivalencia que se han agrupado para pairwise.

- `pict CdU36-SE.pict.txt` y `pict CdU36-SE.pict.txt /e:CdU36-SE.semilla.txt`
- `pict CdU36-SC.pict.txt` y `pict CdU36-SC.pict.txt /e:CdU36-SC.semilla.txt`
- `pict CdU36-CH.pict.txt` y `pict CdU36-CH.pict.txt /e:CdU36-CH.semilla.txt`
- `pict CdU36-CC.pict.txt` y `pict CdU36-CC.pict.txt /e:CdU36-CC.semilla.txt`
- `pict CdU36-VE.pict.txt` y `pict CdU36-VE.pict.txt /e:CdU36-VE.semilla.txt`
- `pict CdU36-DT.pict.txt` y `pict CdU36-DT.pict.txt /e:CdU36-DT.semilla.txt`

Las semillas proponen filas pairwise; la comprobación con PICT debe confirmar que no faltan pares antes de generar los CSV de la Fase 2. Se crean modelos para los constructores/records con más de dos variables (`SC`, `DT`) y para los métodos de más variables; no se añade un modelo a métodos con una o dos variables.
