# CdU3 · Solicitar cambio de cita: diseño de las pruebas

Requisito: CdU3 · Solicitar cambio de cita.

Metodología: técnicas de T.4, Gestión de Testing. Diseño de pruebas unitarias; no se modifica código de producción.

**Alcance acordado:** incluir `cargarCitas` y `solicitarCambio`. Para `cargarCitas` solo se prueban las reglas nuevas del controlador cliente (validación del DNI, filtrado y presentación); no se repite el test de la consulta HTTP ni el recorrido reutilizado del servidor. Para `solicitarCambio` se cubre el comportamiento nuevo de cliente a servidor hasta los repositorios.

Los tests detectados no contienen clases CdU3. La suite futura tendrá una clase `XxxCdU3Test` por clase de producción probada, en el mismo paquete, con `@Nested` por técnica y casos de `@CsvFileSource` en `src/test/resources/cdu3/`.

## Convenciones

- Identificadores: `SC` servicio de cambio; `CP` controlador servidor; `RG`/`RB` repositorio MySQL (guardar/buscar); `MG`/`MB` repositorio en memoria; `CH` cliente HTTP; `CC` controlador cliente `cargarCitas`; `CS` controlador cliente `solicitarCambio`; `VA` ventana `obtenerDatos`; `VM` ventana `mostrarCitas`; `VB`/`VS` enlaces de botones.
- `EU`: each use; `PW`: pairwise; `VL`: valores límite; `DC`: cobertura de decisiones; `MC`: MC/DC; `PF`: posible fallo por conjetura de errores.
- Los IDs `*-PW-nn` corresponden a la fila `nn` de la semilla con el mismo prefijo. En cada pareja modelo/semilla, PICT debe confirmar que la semilla cubre todos los pares.
- Para el servicio se fija el reloj en `H = 2026-12-02T12:00:00Z`. Las fechas y horas indicadas como `H±...` son `LocalDateTime` en UTC. El reloj se usa solo donde la producción ya permite inyectarlo.
- `∅` significa `null`; `␣` significa un espacio; `␣...␣` indica espacios en los extremos.

## 1. Pseudocódigo de las unidades

### 1.1 `ServicioCambioCitasImpl.solicitarCambio` (SC)

```text
validar idCita y dniPaciente: null/blanco -> DatosCambioInvalidosException
validar datos: null -> DatosCambioInvalidosException
validar datos.dniPaciente y motivo: null/blanco -> DatosCambioInvalidosException
motivo.length > 500 -> DatosCambioInvalidosException
fechaHoraPropuesta null o no futura respecto del reloj -> DatosCambioInvalidosException
recortar id y DNI; DNI de datos no coincide ignorando mayúsculas -> DatosCambioInvalidosException
buscar cita por id y filtrar por DNI; no existe/no pertenece -> CitaNoEncontradaException
cita pasada o estado distinto de ASIGNADA/CONFIRMADA -> CambioNoSolicitableException
hay una solicitud PENDIENTE para la cita -> CambioNoSolicitableException
propuesta igual a fecha/hora actual -> DatosCambioInvalidosException
crear solicitud PENDIENTE, guardar y devolverla
```

### 1.2 `ControladorCambioCitas.solicitarCambio` (CP)

```text
datos null -> DatosCambioInvalidosException local
si no, llamar servicio.solicitarCambio(idCita, datos.dniPaciente, datos)
éxito -> ResultadoCambioCita(correcto=true, mensaje, id)
DatosCambioInvalidosException/CambioNoSolicitableException/CitaNoEncontradaException
    -> ResultadoCambioCita(correcto=false, mensaje de excepción, null)
IllegalStateException -> ResultadoCambioCita(false, mensaje genérico, null)
otras RuntimeException -> propagar
```

### 1.3 Repositorios de solicitudes de cambio (RG/RB/MG/MB)

```text
guardar(solicitud) -> persistir
buscarPorCita(idCita) -> lista de solicitudes para esa cita, vacía si no hay
```

El repositorio MySQL traduce `SQLException` a `IllegalStateException`. El de memoria guarda en mapa por ID y consulta por ID de cita.

### 1.4 `ClienteCambioCitasHttp.solicitarCambio` (CH)

```text
codificar id en la ruta y enviar POST JSON a /citas/{id}/cambios
HTTP 201 o 400 + cuerpo no vacío -> deserializar ResultadoCambioCita (JSON literal null puede dar null)
otro estado o cuerpo vacío -> ErrorComunicacionException
IOException/JSON mal formado -> ErrorComunicacionException
InterruptedException -> restaurar flag de interrupción y ErrorComunicacionException
URL inválida al construir la URI -> ErrorComunicacionException
```

### 1.5 `ControladorSolicitarCambioCitaImpl` (cliente)

```text
cargarCitas:
    DNI null/blanco -> mostrar error y no consultar
    consultarCitas(DNI recortado)
    mantener solo fechaHora no null y futura, y estado ASIGNADA o CONFIRMADA
    publicar lista en la vista
    ErrorComunicacionException -> publicar su mensaje como error

solicitarCambio:
    si ya enviando -> no hacer nada
    leer cita y datos; alguno null -> mostrar error y no enviar
    DNI de cita distinto del DNI de datos -> mostrar error y no enviar
    enviar clienteCambios.solicitarCambio(id, datos)
    respuesta null -> error; correcto -> éxito con mensaje e ID; rechazo -> error
    ErrorComunicacionException -> mostrar mensaje de error
    al publicar el resultado, liberar enviando
```

### 1.6 `VentanaSolicitarCambioCita` (VA/VM/VB/VS)

```text
obtenerDatos:
    DNI o motivo null/blanco -> null
    fecha escrita -> parse estricto d/M/uuuu; sin texto -> valor del DatePicker
    fecha ausente o inválida -> null
    hora -> parse estricto H:mm; error -> null
    devolver DNI/motivo recortados y fechaHora combinada

mostrarCitas(lista) -> sustituir los elementos y limpiar selección
alPulsarCargar/ alPulsarSolicitar(accion) -> ejecutar accion al pulsar el botón correspondiente
```

## 2. Unidades incluidas y exclusiones

| Módulo | Clase/método | Unidad | Dobles |
|---|---|---|---|
| servidor | `ServicioCambioCitasImpl.solicitarCambio` | SC, método crítico | `CitaRepositorio`, `SolicitudCambioCitaRepositorio`; `Clock.fixed` |
| servidor | `ControladorCambioCitas.solicitarCambio` | CP | `ServicioCambioCitas` |
| servidor | `SolicitudCambioCitaRepositorioMySql.guardar` / `buscarPorCita` | RG / RB | `DataSource`, `Connection`, `PreparedStatement`, `ResultSet` |
| servidor | `SolicitudCambioCitaRepositorioEnMemoria.guardar` / `buscarPorCita` | MG / MB | Ninguno |
| cliente | `ClienteCambioCitasHttp.solicitarCambio` | CH | `HttpClient` y respuestas `HttpResponse` falsos |
| cliente | `ControladorSolicitarCambioCitaImpl.cargarCitas` | CC | Vista falsa, `ClienteCitas` falso, executor y publicador síncronos |
| cliente | `ControladorSolicitarCambioCitaImpl.solicitarCambio` | CS | Vista falsa, `ClienteCambioCitas` falso, executor/publicador controlados |
| cliente | `VentanaSolicitarCambioCita.obtenerDatos` | VA | Toolkit JavaFX; campos de la ventana |
| cliente | `VentanaSolicitarCambioCita.mostrarCitas` | VM | Toolkit JavaFX |
| cliente | `alPulsarCargar` / `alPulsarSolicitar` | VB / VS | Toolkit JavaFX; acción contadora |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces, records de datos/resultados, enums y excepciones sin lógica propia | Se usan como entradas, salidas y oráculos; no tienen comportamiento que probar aisladamente. |
| `RutasCambioCitas` y su método privado de petición | La deserialización, códigos HTTP y registro de ruta requieren Javalin/HTTP; son integración, no pruebas unitarias T.4. No se incluye una suite de rutas en esta fase. |
| `RutasCitas`, `ControladorCitas.consultarCitas`, `ServicioCitasImpl.buscarCitasPorPaciente`, `CitaRepositorio.buscarPorDniPaciente` y `ClienteCitasHttp.consultarCitas` | Cadena reutilizada para recuperar citas. No probarla de nuevo; en CC se sustituye `ClienteCitas` y se comprueba solo la lógica nueva de filtrado. |
| `mostrarError`, `mostrarExito` y el diálogo privado | `Alert.showAndWait()` bloquea esperando interacción humana. El controlador se comprueba con vista falsa y se verifica el mensaje enviado a esa vista. |
| Constructor/maquetación general de la ventana y `AplicacionCliente` | Maquetación y cableado global no son reglas funcionales de CU3; sí se comprueba que cada callback de botón se ejecuta una vez. |
| Constructores de repositorios MySQL sin `DataSource` | Dependen de variables de entorno del proceso. Se prueba el constructor con `DataSource` inyectado y nulo. |

## 3. Variables que influyen en cada unidad

| Unidad | Entradas | Estado/dependencias | Salidas y excepciones |
|---|---|---|---|
| SC | `idCita`, argumento `dniPaciente`, `datos.dniPaciente`, `motivo`, `fechaHoraPropuesta` | Hora actual; cita localizada/propietario/fecha/estado; solicitudes existentes; fallos de repositorio | `SolicitudCambioCita` guardada; `DatosCambioInvalidosException`, `CitaNoEncontradaException`, `CambioNoSolicitableException` o `IllegalStateException` de persistencia |
| CP | `idCita`, `datos` | Respuesta/excepción del servicio | `ResultadoCambioCita`; excepciones anteriores convertidas a `correcto=false`; `IllegalStateException` genérica; otra excepción propagada |
| RG / RB | Solicitud; `idCita` | Resultado/estado JDBC | Guardado; lista de resultados; `NullPointerException` al guardar null; `IllegalStateException` por SQL |
| MG / MB | Solicitud; `idCita` | Contenido actual del mapa | Guardado; lista, incluida vacía; `NullPointerException` al guardar null |
| CH | `idCita`, `datos` | URL base; respuesta/status/cuerpo; error de red/interrupción | `ResultadoCambioCita` (el JSON literal `null` puede deserializar a null); `ErrorComunicacionException` |
| CC | DNI obtenido de vista | Lista devuelta por `ClienteCitas` o `ErrorComunicacionException`; fecha/hora actual; estado/fecha de cada cita | `mostrarCitas(lista filtrada)` o `mostrarError`; no declara excepciones |
| CS | cita seleccionada; datos leídos | `enviando`; respuesta del cliente de cambios | Mensaje de éxito/error; cliente no invocado para precondiciones incumplidas o envío en curso |
| VA | texto DNI, motivo, fecha editor/valor DatePicker, hora | Estado de los controles JavaFX | `DatosCambioCita` o `null`; `DateTimeParseException` se captura |
| VM | lista de citas | selección actual | elementos sustituidos y selección limpiada; no declara excepciones |
| VB / VS | `Runnable` | evento de pulsación | ejecución del callback una vez por pulsación |

Los constructores probados reciben las dependencias inyectadas: si una dependencia obligatoria es null, la salida esperada es `NullPointerException` (SC, CP, CH y controlador cliente). El cliente HTTP también valida la URL y el `HttpClient`; el controlador cliente valida vista, ambos clientes, executor y publicador.

## 4. Clases de equivalencia, límites y conjetura de errores

### 4.1 Valores de referencia

| Código | Valor |
|---|---|
| H | `2026-12-02T12:00:00` según `Clock.fixed` |
| ID1 / ID2 / ID3 / ID4 | `"CITA-1"` / `" CITA-1 "` / null / `""` o espacios |
| D1 / D2 / D3 / D4 | `"12345678Z"` / `" 12345678z "` / null o blanco / DNI distinto |
| C1 / C2 | Cita futura propia `ASIGNADA` / futura propia `CONFIRMADA` |
| C3 / C4 / C5 / C6 | No existe / DNI propietario distinto / cita pasada / estado null |
| P1 / P2 / P3 / P4 / P5 | `H+1h` / `H` / `H-1h` / null / fecha futura igual a la cita |
| M1 / M2 / M3 / M4 | `"Necesito cambiar la cita"` / espacios / 500 caracteres / 501 caracteres |
| R1 / R2 / R3 | Sin solicitud pendiente / una pendiente / error de lectura o guardado del repositorio |

### 4.2 Particiones de equivalencia

| Variable | Válidas | Inválidas |
|---|---|---|
| `idCita`, argumento `dniPaciente` y `datos.dniPaciente` (SC) | Texto no blanco; se recortan extremos. El DNI del cuerpo debe coincidir con el argumento ignorando mayúsculas. | null, vacío, solo espacios; DNI del cuerpo diferente. En el controlador servidor, el argumento se obtiene del mismo campo del cuerpo; el desacuerdo solo se puede generar al probar el servicio directamente. |
| Motivo (SC) | No blanco; longitudes 1–500; se recorta al guardar. | null, vacío, solo espacios, longitud 501 o superior |
| Propuesta (SC) | No null, estrictamente futura y distinta de la fecha/hora de la cita | null, pasada, igual a H, o igual a la cita actual |
| Cita (SC) | Existe, pertenece al paciente, futura y `ASIGNADA` o `CONFIRMADA` | No existe, otro propietario, pasada o estado null/no admitido |
| Solicitudes existentes (SC) | Ninguna pendiente para la cita | Al menos una pendiente |
| DNI de carga (CC) | No null/no blanco; se recorta antes de consultar | null o blanco; no debe consultar |
| Respuesta de carga (CC) | Lista (incluida vacía); solo fechas futuras no null con estado `ASIGNADA`/`CONFIRMADA` aparecen | Cita pasada, fecha null, estado distinto/null: se filtra; `ErrorComunicacionException`: mensaje en vista |
| Precondiciones de solicitud (CS) | Cita y datos presentes; DNIs iguales ignorando mayúsculas | Cita/datos null o DNIs distintos |
| Respuesta de cambio (CS/CH) | 201/400 con objeto JSON de resultado | null, estado HTTP no aceptado, cuerpo vacío/mal formado, I/O, interrupción; JSON literal null deserializa a null |
| DNI/motivo en ventana (VA) | No blancos; se devuelven recortados | null/blanco |
| Fecha/hora en ventana (VA) | Fecha válida por DatePicker o texto estricto `d/M/uuuu`; hora válida `H:mm` | Fecha ausente/imposible o hora ausente/mal formada |

### 4.3 Valores límite

Se usa **variante pesada** para motivo y hora de negocio, porque existen umbral explícito de 500 caracteres y comparación estricta con el instante actual. Para formatos de entrada se usa **variante ligera**, cubriendo valores representativos válidos/inválidos sin probar cada combinación de formato.

| Variable | Valores de prueba | Oráculo |
|---|---|---|
| Longitud del motivo | 0, 1, 499, 500, 501 | 0/blanco inválido; 1–500 válido; 501 inválido |
| Fecha/hora propuesta | `H-1ns`, `H`, `H+1ns`; cita a `H`, `H+1ns`; propuesta igual a la cita futura | La propuesta debe ser estrictamente posterior a H; la cita debe ser futura; la propuesta no puede igualar la cita |
| Filtrado de citas en CC | cita exactamente ahora, `H-1min`, `H+1min`, fecha null | Solo `isAfter(ahora)` y fecha no null |
| Fecha de ventana | `31/02/2027`, `29/02/2028`, `29/02/2027`, texto con espacios, campo vacío con DatePicker seleccionado | Fecha imposible retorna null; bisiesto válido se acepta; espacios extremos se recortan |
| Hora de ventana | `0:00`, `9:30`, `23:59`, `24:00`, `9:60`, `9.30`, vacío | `H:mm` estricto; acepta los tres primeros y rechaza el resto |
| ID en URL HTTP | ID simple y con espacios/caracteres reservados | ID especial codificado como segmento de ruta; espacio como `%20`, no `+` |

### 4.4 Conjetura de errores (PF)

| Caso | Entrada sospechosa | Resultado esperado / punto a observar |
|---|---|---|
| PF-01 | null, vacío, espacios, tabulador o salto de línea en identificadores, DNI o motivo | Validación de datos del servicio; no acceder a repositorios |
| PF-02 | motivo de 500/501 caracteres, Unicode y espacios al final | límite 500 inclusive; motivo recortado al crear la solicitud |
| PF-03 | `31/02/2027`, fecha en formato `dd-MM-yyyy`, `24:00`, `9:60`, `9.30` en la ventana | `obtenerDatos()` devuelve null y no crea DTO |
| PF-04 | fecha propuesta/cita pasada, exacta a H, un nanosegundo futura, y propuesta igual a cita | Comparaciones estrictas y orden de validaciones |
| PF-05 | cita con fecha null, estado null, no encontrada o de otro paciente | No encontrada/otro propietario: `CitaNoEncontradaException`; estado null: `CambioNoSolicitableException`; fecha null: no debería admitirse, pero el código actual produciría `NullPointerException` y la especificación no define su respuesta (caso ⚠ pendiente de decisión) |
| PF-06 | ya existe solicitud pendiente; respuesta del repositorio vacía | Rechazo solo cuando hay una pendiente; si no, guardar una solicitud |
| PF-07 | respuesta HTTP 201/400 vacía, JSON mal formado, JSON literal `null`, objeto incompleto o estado distinto | Vacío/mal formado/estado distinto: `ErrorComunicacionException`; JSON literal `null` puede producir resultado null y se debe manejar en CS; el objeto incompleto no tiene validación explícita y queda como duda |
| PF-08 | `IOException`, `InterruptedException`, URL inválida; ID con espacios | Error comunicado; el hilo queda interrumpido en el caso de `InterruptedException`; comprobar codificación |
| PF-09 | carga sin citas, solo citas excluibles, estado desconocido/null o fecha null | Mostrar lista vacía o solo las citas elegibles; no alterar la consulta HTTP reutilizada |
| PF-10 | doble pulsación mientras la primera petición sigue pendiente | Una sola llamada al cliente; tras la respuesta se libera el indicador `enviando` |
| PF-11 | `ClienteCitas.consultarCitas` devuelve null | El contrato de `ClienteCitas` no documenta null. La implementación actual intentaría ejecutar `stream()` y no lo convierte en mensaje de error; se deja como duda de especificación/posible defecto, no se disfraza como éxito |

## 5. Combinación de variables

Se aplica **pairwise** en las unidades con más de dos factores que interactúan. Cada use y conjetura de errores complementan PICT para cubrir los valores aislados y las ramas excepcionales. Las combinaciones principales tienen modelo y semilla:

| Unidad | Factores PICT | Modelo/semilla |
|---|---|---|
| SC | elegibilidad de cita, propuesta futura distinta/igual, DNI coincidente/no coincidente, historial sin/con pendiente | `CdU3-SC.pict.txt` / `CdU3-SC.semilla.txt` |
| CP | ID válido/blanco, datos válidos/null/inválidos, respuesta del servicio OK/dominio/ISE | `CdU3-CP.pict.txt` / `CdU3-CP.semilla.txt` |
| CC | DNI válido/blanco, fecha futura/no aplicable, estado permitido/no permitido, cliente normal/ErrorCom | `CdU3-CC.pict.txt` / `CdU3-CC.semilla.txt` |
| CS | cita seleccionada/null, datos válidos/null, DNI igual/distinto, respuesta OK/rechazo/null/ErrorCom, envío libre/ocupado | `CdU3-CS.pict.txt` / `CdU3-CS.semilla.txt` |
| CH | URL válida/inválida, estado 201/400/otro, cuerpo válido/vacío/mal formado, ID simple/especial | `CdU3-CH.pict.txt` / `CdU3-CH.semilla.txt` |
| VA | DNI válido/blanco, motivo válido/blanco, fecha DatePicker/texto/imposible/ausente, hora válida/mal formada/ausente | `CdU3-VA.pict.txt` / `CdU3-VA.semilla.txt` |

En cada modelo, las particiones más específicas (null, longitud, excepción de transporte, cada estado de cita) se cubren por each use, VL o PF, no se multiplican artificialmente en PICT. El ID de fila de la semilla es el ID de caso `*-PW-nn`.

## 6. Cobertura de decisiones y MC/DC

Se cubren las decisiones compuestas con MC/DC. `T`/`F` representan verdadero/falso; `—` indica que la condición no se evalúa por cortocircuito.

### 6.1 SC · texto obligatorio: `valor == null || valor.isBlank()`

| Caso | null | blank | Decisión |
|---|---:|---:|---:|
| SC-MC-01 | T | — | T |
| SC-MC-02 | F | T | T |
| SC-MC-03 | F | F | F |

Se ejecuta con el helper para `idCita`, DNI, DNI de datos y motivo; para el motivo se comprueba además la regla de longitud.

### 6.2 SC · cita solicitable: `noFutura || (noAsignada && noConfirmada)`

| Caso | noFutura | noAsignada | noConfirmada | Decisión |
|---|---:|---:|---:|---:|
| SC-MC-04 | F | F | T | F |
| SC-MC-05 | T | F | T | T |
| SC-MC-06 | F | T | F | F |
| SC-MC-07 | F | T | T | T |

`noFutura` representa `!cita.fechaHora().isAfter(ahora)`, por lo que también incluye una cita exactamente en el instante actual. MC/DC se alcanza con pares 04/05 (fecha), 04/07 (noAsignada) y 06/07 (noConfirmada). El estado null permite la combinación T/T aunque el enum actual solo tenga `ASIGNADA` y `CONFIRMADA`.

### 6.3 CC · fecha y estado de cita

| Decisión | Caso | Condición 1 | Condición 2 | Resultado |
|---|---|---:|---:|---:|
| `fecha != null && fecha.isAfter(ahora)` | CC-MC-01 | F | — | F |
| | CC-MC-02 | T | F | F |
| | CC-MC-03 | T | T | T |
| `"ASIGNADA".equals(estado) || "CONFIRMADA".equals(estado)` | CC-MC-04 | T | F | T |
| | CC-MC-05 | F | T | T |
| | CC-MC-06 | F | F | F |

### 6.4 CS · precondición `cita == null || datos == null`

| Caso | cita null | datos null | Decisión |
|---|---:|---:|---:|
| CS-MC-01 | T | F | T |
| CS-MC-02 | F | T | T |
| CS-MC-03 | F | F | F |

### 6.5 VA · campos obligatorios

Decisión: `dni == null || dni.isBlank() || motivo == null || motivo.isBlank()`.

| Caso | DNI null | DNI blank | Motivo null | Motivo blank | Decisión |
|---|---:|---:|---:|---:|---:|
| VA-MC-01 | T | — | F | F | T |
| VA-MC-02 | F | T | F | F | T |
| VA-MC-03 | F | F | T | — | T |
| VA-MC-04 | F | F | F | T | T |
| VA-MC-05 | F | F | F | F | F |

## 7. Tabla de casos

### 7.1 SC · servicio

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| SC-EU-01 | EU | C1, R1, P1, M1, DNI coincidente | Solicitud pendiente devuelta | `guardar` recibe una solicitud con cita/DNI/fecha/motivo normalizados |
| SC-EU-02 | EU | C2 con datos válidos | Solicitud pendiente devuelta | Igual que EU-01 |
| SC-EU-03 | EU/CJ | ID3 / ID4 | `DatosCambioInvalidosException` | No se consulta ni guarda |
| SC-EU-04 | EU/CJ | Argumento `dniPaciente` null/blanco (llamada directa al servicio) | `DatosCambioInvalidosException` | No se consulta ni guarda |
| SC-EU-05 | EU/CJ | `datos == null` | `DatosCambioInvalidosException` | No se consulta ni guarda |
| SC-EU-06 | EU/CJ | DNI del cuerpo null/blanco o distinto | `DatosCambioInvalidosException` | No se busca cita ni se guarda |
| SC-EU-07 | EU/CJ | motivo null/blanco | `DatosCambioInvalidosException` | No se guarda |
| SC-VL-01 | VL | M3 (500 chars) | Éxito | Se guarda motivo recortado de 500 chars |
| SC-VL-02 | VL/PF | M4 (501 chars) | `DatosCambioInvalidosException` | No se guarda |
| SC-VL-03 | VL | P3, P2, P1 como propuesta | Pasada/igual a H: `DatosCambioInvalidosException`; futura: continúa validación | No guardar si no futura |
| SC-EU-08 | EU/CJ | Cita C3 o C4 | `CitaNoEncontradaException` | No se guarda |
| SC-EU-09 | EU/CJ | Cita C5 o C6 | `CambioNoSolicitableException` | No se guarda |
| SC-EU-10 | EU | Cita futura con solicitud R2 | `CambioNoSolicitableException` | No se añade otra solicitud |
| SC-EU-11 | EU/CJ | Propuesta P5, futura e igual a la cita | `DatosCambioInvalidosException` | No se guarda |
| SC-EU-12 | CJ | R3 al buscar o guardar | `IllegalStateException` | No se devuelve solicitud de éxito |
| SC-PW-01 | PW | Seed SC fila 01: elegible/futura-distinta/DNI igual/libre | Éxito | Una solicitud pendiente |
| SC-PW-02 | PW | Seed SC fila 02: elegible/igual/DNI distinto/pendiente | `DatosCambioInvalidosException` por DNI | No se guarda |
| SC-PW-03 | PW | Seed SC fila 03: no elegible/futura-distinta/DNI igual/pendiente | `CambioNoSolicitableException` | No se guarda |
| SC-PW-04 | PW | Seed SC fila 04: no elegible/igual/DNI distinto/libre | `DatosCambioInvalidosException` por DNI, antes de buscar cita | No se guarda |
| SC-PW-05 | PW | Seed SC fila 05: elegible/futura-distinta/DNI distinto/libre | `DatosCambioInvalidosException` | No se guarda |
| SC-PW-06 | PW | Seed SC fila 06: elegible/igual/DNI igual/libre | `DatosCambioInvalidosException` por propuesta igual | No se guarda |

### 7.2 CP · controlador servidor

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| CP-EU-01 | EU | Datos válidos; servicio devuelve solicitud | `correcto=true`, mensaje de pendiente e ID de solicitud | Se delega una vez con ID y datos recibidos |
| CP-EU-02 | EU | Servicio lanza cada excepción de dominio | `correcto=false`, mismo mensaje y sin ID | No propaga excepción de dominio |
| CP-EU-03 | EU | Servicio lanza `IllegalStateException` | `correcto=false`, mensaje genérico, sin ID | No se exponen detalles internos |
| CP-EU-04 | CJ | Datos null | `correcto=false`, mensaje de datos obligatorios | Servicio no invocado |
| CP-EU-05 | CJ | Servicio lanza excepción inesperada | La excepción se propaga | No se convierte en éxito |
| CP-PW-01..09 | PW | Filas 01..09 de semilla CP | Aplicar primero datos null (mensaje de validación); en los demás casos mapear OK/dominio/ISE a los oráculos de EU-01/02/03 | Verificar ID/DNI enviados y llamada o no llamada según datos |

### 7.3 RG/RB/MG/MB · repositorios de solicitudes

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| MG-EU-01 | EU | Guardar S1 y buscar por su cita | Lista con S1 | La solicitud permanece en el repositorio |
| MB-EU-01 | EU | Buscar ID de cita inexistente | Lista vacía | Sin cambios |
| MG-EU-02 | CJ | Guardar null | `NullPointerException` | No se guarda |
| RG-EU-01 | EU | JDBC normal al guardar S1 | Sin excepción; INSERT con los 8 campos | Sentencia y conexión cerradas |
| RG-EU-02 | CJ | Guardar null | `NullPointerException` antes de abrir conexión | Sin interacción JDBC |
| RG-EU-03 | CJ | Falla SQL en conexión/INSERT | `IllegalStateException` con causa `SQLException` | Recursos abiertos cerrados |
| RB-EU-01 | EU | Consulta devuelve cero filas | Lista vacía | Sentencia y conexión cerradas |
| RB-EU-02 | EU | Consulta devuelve una o más filas | Lista reconstruida con valores y estado correctos | Sentencia y conexión cerradas |
| RB-EU-03 | CJ | Falla SQL en SELECT | `IllegalStateException` con causa | Recursos abiertos cerrados |

### 7.4 CC · `cargarCitas` (solo comportamiento nuevo)

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| CC-EU-01 | EU | DNI null | Mensaje `"Indica el DNI del paciente."` | Cliente no llamado |
| CC-EU-02 | EU/CJ | DNI vacío o espacios | Mismo error que EU-01 | Cliente no llamado |
| CC-EU-03 | EU | DNI con espacios y lista con citas elegibles/no elegibles | Consulta recibe DNI recortado; vista recibe solo fecha futura y `ASIGNADA`/`CONFIRMADA` | Conserva orden relativo de las elegibles |
| CC-EU-04 | EU | Una cita futura `ASIGNADA` | Vista recibe la cita | Una sola consulta |
| CC-EU-05 | EU | Una cita futura `CONFIRMADA` | Vista recibe la cita | Una sola consulta |
| CC-EU-06 | EU/PF | Pasada, fecha null, estado distinto/null | No aparecen en la lista | No se modifica la lista del cliente |
| CC-EU-07 | EU | Lista vacía | Vista recibe lista vacía | No se presenta error |
| CC-EU-08 | EU | Cliente lanza `ErrorComunicacionException` | Vista recibe el mensaje de la excepción | No se presenta lista de éxito |
| CC-PW-01 | PW | Seed CC fila 01 | Vista recibe cita futura permitida | Cliente consultado con DNI |
| CC-PW-02 | PW | Seed CC fila 02 | DNI válido; se muestra error de comunicación | No lista de éxito |
| CC-PW-03 | PW | Seed CC fila 03 | DNI blanco: error de DNI obligatorio | Cliente no llamado |
| CC-PW-04 | PW | Seed CC fila 04 | Error DNI obligatorio, sin llamada al cliente | Ninguna lista publicada |
| CC-PW-05 | PW | Seed CC fila 05 | Cita no permitida excluida | Se muestra lista vacía |
| CC-PW-06 | PW | Seed CC fila 06 | Cita sin fecha futura excluida | Se muestra lista vacía |

En CC-PW-02 el error de comunicación tiene precedencia y la cita/fecha no se procesa porque no se recibe lista. En CC-PW-03/04 el DNI blanco detiene la operación antes de llamar al cliente. Se usan listas unitarias en PICT; CC-EU-03 verifica el filtrado conjunto de varias citas.

### 7.5 CS · `solicitarCambio` del controlador cliente

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| CS-EU-01 | EU | Sin cita seleccionada o datos null | Mensaje de selección/datos obligatorios | Cliente de cambio no llamado |
| CS-EU-02 | EU | DNI de cita y datos distintos ignorando mayúsculas | Mensaje de cargar citas con mismo DNI | Cliente no llamado |
| CS-EU-03 | EU | Cita/datos válidos; resultado correcto con ID | Mensaje de éxito incluye mensaje e identificador | Cliente llamado una vez; se libera `enviando` al publicar |
| CS-EU-04 | EU | Resultado correcto=false | Vista muestra mensaje del resultado | Se libera `enviando` |
| CS-EU-05 | CJ | Cliente devuelve null | Mensaje `"El servidor no ha devuelto ninguna respuesta."` | Se libera `enviando` |
| CS-EU-06 | EU | Cliente lanza `ErrorComunicacionException` | Vista muestra el mensaje de la excepción | Se libera `enviando` |
| CS-EU-07 | PF | Primera llamada pendiente; pulsar de nuevo | Segunda pulsación no delega ni muestra otro resultado | Exactamente una llamada |
| CS-PW-01..10 | PW | Filas 01..10 de semilla CS | Aplicar orden de guardas: envío ocupado; cita/datos ausentes; DNI distinto; después resultado OK/rechazo/null/ErrorCom | Comprobar llamadas y presentación según primera guarda aplicable |

### 7.6 CH · cliente HTTP

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| CH-EU-01 | EU | HTTP 201 + JSON correcto | Devuelve el resultado JSON | POST a `/citas/{id}/cambios` |
| CH-EU-02 | EU | HTTP 400 + JSON correcto | Devuelve resultado de rechazo | 400 se trata como respuesta funcional |
| CH-EU-03 | PF | HTTP 500/otro estado | `ErrorComunicacionException` con código | No devuelve resultado |
| CH-EU-04 | CJ | Cuerpo null/vacío | `ErrorComunicacionException` de respuesta vacía | No devuelve resultado |
| CH-EU-05 | CJ | JSON mal formado | `ErrorComunicacionException` de comunicación | No devuelve resultado |
| CH-EU-06 | CJ | I/O / interrupción | `ErrorComunicacionException`; interrupción repone flag | No devuelve resultado |
| CH-EU-07 | CJ | URL inválida | `ErrorComunicacionException` | No se envía petición |
| CH-EU-08 | EU | ID con espacio y URL acabada en `/` | URI sin doble slash y path con `%20` | Petición POST tiene Content-Type JSON |
| CH-PW-01..09 | PW | Filas 01..09 de semilla CH | 201/400 solo devuelven resultado con JSON válido; otros estados, cuerpo vacío/mal formado o URL inválida lanzan `ErrorComunicacionException` | Comprobar método, URI, cabecera y que no se acepte respuesta vacía |

### 7.7 VA/VM/VB/VS · ventana

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| VA-EU-01 | EU | DNI/motivo válidos, fecha de DatePicker y hora válida | DTO con DNI/motivo recortados y fecha/hora correctas | No muestra diálogo |
| VA-EU-02 | EU | Fecha escrita válida, hora `9:30` | DTO esperado | Texto y valor de fecha no se combinan dos veces |
| VA-EU-03 | EU/CJ | DNI o motivo vacío/blanco | null | No construye DTO |
| VA-EU-04 | EU/CJ | Fecha ausente o `31/02/2027` | null | No se propaga `DateTimeParseException` |
| VA-EU-05 | EU/CJ | Hora vacía, `24:00`, `9:60` o `9.30` | null | No se construye DTO |
| VA-VL-01 | VL | Fecha bisiesta `29/02/2028` y hora `23:59` | DTO correcto | Conserva día/hora |
| VA-PW-01..12 | PW | Filas 01..12 de semilla VA | Si DNI/motivo faltan, fecha falta/es imposible u hora inválida: null; solo texto/DatePicker válido + hora válida + DNI/motivo válidos produce DTO | El oráculo respeta el orden de validación |
| VM-EU-01 | EU | Lista con dos citas | La vista muestra ambas en el orden recibido | La selección previa se limpia |
| VM-EU-02 | EU | Lista vacía | No quedan citas | Selección vacía |
| VB-EU-01 | EU | Registrar callback y pulsar cargar | Callback se ejecuta una vez | No ejecuta el callback de solicitar |
| VS-EU-01 | EU | Registrar callback y pulsar solicitar | Callback se ejecuta una vez | No ejecuta el callback de cargar |

### 7.8 Constructores

| ID | Técnica | Entradas | Oráculo | Postcondición |
|---|---|---|---|---|
| SC-CN-01..03 | EU/CJ | Repositorio de citas, repositorio de cambios o `Clock` null (uno cada vez) | `NullPointerException` | No se crea el servicio |
| CP-CN-01 | EU/CJ | Servicio null | `NullPointerException` | No se crea el controlador |
| RG-CN-01 | EU/CJ | `DataSource` null | `NullPointerException` | No se abre conexión |
| CH-CN-01..02 | EU/CJ | URL o `HttpClient` null (uno cada vez) | `NullPointerException` | No se crea el cliente |
| CS-CN-01..05 | EU/CJ | Vista, cliente citas, cliente cambios, executor o publicador null (uno cada vez) | `NullPointerException` | No se crea el controlador cliente |

### Oráculos resumidos de las semillas pairwise

| Unidad/filas | Regla para calcular el resultado |
|---|---|
| SC-PW-01..06 | Primero validar DNI de cuerpo; después existencia/propiedad; luego elegibilidad de cita; después pendiente; finalmente igualdad de propuesta. Éxito solo si ninguna regla rechaza. |
| CP-PW-01..09 | `datos == null` siempre produce rechazo local. Con datos presentes: OK produce resultado correcto; excepción de dominio conserva su mensaje; ISE produce mensaje genérico. |
| CC-PW-01..06 | DNI vacío se detiene antes del cliente; error de cliente se presenta como error; con lista, solo se incluye cita con fecha futura y estado permitido. |
| CS-PW-01..10 | El primer control aplicable es `enviando`, datos/cita ausentes, DNI distinto; luego se muestra el resultado del cliente. |
| CH-PW-01..09 | URL inválida o estado no aceptado falla antes de deserializar; HTTP 201/400 requiere cuerpo no vacío y JSON legible. |
| VA-PW-01..12 | Campos obligatorios faltantes invalidan; si están, fecha/hora deben parsearse; si todo es válido se devuelve el DTO normalizado. |

## 8. Dudas pendientes de especificación

1. ¿La propuesta debe ser siempre futura y diferente de la cita actual, y se permite cualquier distancia temporal o existe un plazo mínimo/máximo?
2. ¿El límite de 500 caracteres del motivo es requisito funcional o solo una decisión de implementación?
3. ¿El personal administrativo puede consultar citas mediante cualquier DNI o debe existir autenticación/autorización para CU3?
4. ¿Qué estados de cita se consideran válidos para solicitar cambio? El enum actual solo define `ASIGNADA` y `CONFIRMADA`; los estados futuros no se pueden ensayar como valores normales.
5. ¿Una respuesta vacía/mal formada del servidor debe mostrarse con un texto específico? El cliente HTTP convierte esos casos en `ErrorComunicacionException`.
6. ¿Qué debe hacer `cargarCitas` si el cliente devuelve null? El contrato actual devuelve una lista, pero no especifica ese caso.
7. El controlador cliente toma `LocalDateTime.now()` directamente y no permite fijar reloj. ¿Se acepta probar solo fechas claramente pasadas/futuras, sin un caso exacto al instante límite?
8. ¿La comparación de fechas se realiza en hora local del servidor o en una zona horaria acordada? `LocalDateTime` no incluye zona.
9. ¿Al recargar citas se debe conservar alguna selección? La ventana actual la limpia; se asume que sí debe limpiarse para evitar enviar un cambio para una cita anterior.
10. ¿Debe rechazarse un JSON de respuesta incompleto? Jackson puede crear un `ResultadoCambioCita` con valores por defecto/null; actualmente no se valida la completitud del objeto.

