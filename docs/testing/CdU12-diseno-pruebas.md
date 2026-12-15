# CdU12 · Solicitar prueba diagnóstica: diseño de pruebas

Requisito de referencia: CU12, solicitar una prueba diagnóstica. Diseño basado en las técnicas de T.4 reflejadas en el diseño CdU22 del repositorio: clases de equivalencia, valores límite, conjetura de errores, combinatoria pairwise y cobertura de decisiones.

## 1. Alcance y unidades

Se prueban las clases con lógica propia que intervienen en la solicitud. `RutasSolicitudesTest` ya comprueba el recorrido HTTP del servidor; se conserva como prueba de integración y no se duplica como prueba unitaria. No se prueba la asignación de cita, la realización de la prueba ni la consulta de resultados.

| Módulo | Unidad | Métodos dentro del alcance | Código |
|---|---|---|---|
| servidor | `ServicioSolicitudesImpl` | constructor, `solicitar`, `listarPruebasDisponibles` | SC, SP, SL |
| servidor | `ControladorSolicitudes` | constructor, `solicitar`, `pruebasDisponibles` | CC, CP, CL |
| servidor | `SolicitudRepositorioMySql` | constructor con `DataSource`, `guardar` | RC, RG |
| servidor | `SolicitudRepositorioEnMemoria` | `guardar`, lectura posterior con `buscarPorId` / `buscarPorPaciente` | MG |
| cliente | `ClienteSolicitudesHttp` | constructor inyectado, `solicitar`, `obtenerPruebasDisponibles` | HC, HS, HL |
| cliente | `ControladorSolicitarPruebaImpl` | constructor inyectado, `solicitar`, `cargarPruebas` | CCli, CS, CLi |
| cliente | `VentanaSolicitarPrueba` | `mostrarPruebas`, getters, `establecerEnviando`, `alPulsarSolicitar` | VM |

Los privados se cubren desde el método público que los ejecuta. Interfaces y records no tienen lógica propia. Los cuadros JavaFX modales (`mostrarExito`/`mostrarError`) se dejan fuera del unitario por su bloqueo interactivo; el controlador se verifica con una vista falsa. El constructor predeterminado del repositorio, que lee el entorno, queda fuera para que las pruebas no dependan del equipo.

## 2. Contratos y pseudocódigo observado

### SP · `ServicioSolicitudesImpl.solicitar`

```text
si dniPaciente es null o blank -> DatosSolicitudInvalidosException
si datos es null -> DatosSolicitudInvalidosException
si tipoPrueba es null o blank -> DatosSolicitudInvalidosException
tipo <- tipoPrueba.trim()
si tipo no está en CatalogoPruebas -> DatosSolicitudInvalidosException
si prioridad es null -> DatosSolicitudInvalidosException
solicitud <- (id SOL-UUID, dniPaciente.trim(), tipo, prioridad, PENDIENTE)
repositorio.guardar(solicitud)
devolver solicitud
```

La excepción `IllegalStateException` de persistencia se propaga. No se considera éxito si `guardar` falla.

### CP · `ControladorSolicitudes.solicitar`

Invoca el servicio y convierte su respuesta en `ResultadoSolicitud(true, mensaje, id, estado)`. Convierte `DatosSolicitudInvalidosException` en resultado `correcto=false`, con mensaje y sin identificador/estado. Otras excepciones se propagan para que la ruta las traduzca a HTTP 500.

### RG · `SolicitudRepositorioMySql.guardar`

Rechaza `null` con `NullPointerException`; escribe los cinco campos en el INSERT. `SQLException` se convierte en `IllegalStateException` con causa.

### HS · `ClienteSolicitudesHttp.solicitar`

Envía POST `/solicitudes`, JSON con `tipoPrueba` y `prioridad`. Parsea 201 y 400 como `ResultadoSolicitud`; 401 y los demás estados producen `ErrorComunicacionException`. Fallo de E/S o JSON produce excepción de comunicación. Una interrupción vuelve a marcar el hilo interrumpido.

### CS · `ControladorSolicitarPruebaImpl.solicitar`

Ignora una segunda solicitud mientras hay un envío activo. Si tipo o prioridad son null/blank, presenta error sin invocar cliente. En otro caso activa el estado de envío, envía ambos valores y presenta éxito con mensaje, ID y estado si el resultado es correcto; presenta error para un resultado fallido o una excepción de comunicación. Finalmente libera el estado de envío.

## 3. Variables y clases de equivalencia

### SP

| Variable | Válidas | Inválidas |
|---|---|---|
| paciente `dniPaciente` | P1: DNI no vacío; P2: DNI con espacios extremos (se recorta) | P3: null; P4: vacío; P5: espacios |
| objeto `datos` | D1: objeto con campos | D2: null |
| tipo de prueba | T1: cada miembro del catálogo; T2: miembro con espacios extremos (se recorta) | T3: null; T4: vacío; T5: espacios; T6: texto fuera del catálogo; T7: diferencia de mayúsculas no coincidente |
| prioridad | R1: cada valor de `PrioridadSolicitud` | R2: null |
| repositorio | B1: guardar finaliza | B2: `guardar` lanza `IllegalStateException` |
| repositorio al construir | C1: no null | C2: null |

Oráculo válido: una solicitud se devuelve y persiste asociada al DNI recortado y a la prueba recortada, con prioridad recibida y estado `PENDIENTE`; ID no nulo con prefijo `SOL-`. Oráculo inválido: excepción específica y no se guarda. Fallo B2: se propaga y no se devuelve resultado de éxito.

### CP, RG, MG

| Unidad / variable | Válida | Inválida / error |
|---|---|---|
| CP: respuesta servicio | C1: devuelve solicitud; C2: devuelve catálogo | C3: `DatosSolicitudInvalidosException`; C4: `IllegalStateException` (propaga) |
| RG: solicitud | S1: solicitud completa de SP | S2: null |
| RG: JDBC | J1: `executeUpdate` normal | J2: conexión/preparación/ejecución lanza `SQLException` |
| constructor repositorio | D1: `DataSource` no null | D2: null |
| MG: guardar | M1: solicitud completa | M2: null (el comportamiento depende de la implementación de mapa; se registra como conjetura) |

### HC, HS, HL

| Variable | Válidas | Inválidas / error |
|---|---|---|
| URL base | U1: URI HTTP local válida, con o sin barras finales | U2: null; U3: URI mal formada (se comprueba al invocar) |
| datos de solicitud | Q1: tipo y prioridad con contenido; Q2: null (conjetura: Jackson serializa `null`) | Q3: campos null/blank; el servidor puede responder 400 |
| respuesta POST | H1: HTTP 201 JSON de éxito | H2: HTTP 400 JSON de rechazo; H3: HTTP 401; H4: HTTP 500/otro; H5: cuerpo vacío o JSON mal formado |
| respuesta GET | G1: HTTP 200 lista JSON | G2: HTTP no 200; G3: cuerpo vacío/mal formado |
| transporte | N1: respuesta | N2: `IOException`; N3: `InterruptedException` |
| `HttpClient` inyectado | I1: no null | I2: null |

### CCli, CS, CLi, VM

| Unidad / variable | Válida | Inválida / error |
|---|---|---|
| vista | V1: tipo y prioridad seleccionados | V2: tipo null/vacío/blanco; V3: prioridad null/vacía/blanca |
| resultado de cliente | R1: correcto con ID/estado | R2: `correcto=false`; R3: `ErrorComunicacionException` |
| carga del catálogo | L1: lista válida | L2: excepción de comunicación |
| envío en curso | E1: false | E2: true (no debe duplicar llamada) |
| executor/publicador | X1: no null, ejecutor inmediato o controlado | X2: null en constructor |
| ventana: catálogo | W1: lista de pruebas | W2: lista vacía |
| ventana: callback | A1: acción no null | A2: null (conjetura; no hay regla de contrato) |

## 4. Valores límite y conjetura de errores

Variante **ligera**: se prueban los límites definidos por el propio contrato o dominio, y un representante adyacente cuando existe; no se inventan longitudes máximas para DNI ni nombres porque el caso no las define.

| Unidad | Límite / error | Valor de prueba | Oráculo |
|---|---|---|---|
| SP paciente | campo obligatorio ausente, vacío, espacios | null, `""`, `"   "` | Rechazo; repositorio no invocado |
| SP prueba | catálogo y valores adyacentes | primera y última prueba listada; cadena vacía; texto no listado; espacios alrededor de una disponible | Disponibles aceptadas; vacía/no listada rechazadas; espacios extremos normalizados |
| SP prioridad | extremo del enum y null | cada enum; null | Enum aceptado; null rechazado |
| SP salida | límite estructural de ID/estado | ID con `SOL-`; estado inicial | ID no vacío y `PENDIENTE` |
| RG JDBC | respuesta de ejecución | 1; `SQLException` | completar sin excepción; envolver en `IllegalStateException` |
| HS HTTP | límites de estado | 201, 400, 401, 500 | 201/400 parseados; 401/500 error de comunicación |
| CS | campos y secuencia | null, `""`, espacios; solicitud pendiente y segunda invocación | Sin llamada si falta campo; una sola llamada si ya envía |
| HTTP JSON | cuerpo | vacío, texto no JSON, objeto incompleto | `ErrorComunicacionException` o resultado mal formado: comportamiento a confirmar por Jackson/contrato |
| URI / callback | valores límite no especificados | URI inválida; acción null | Conjetura de errores, sin fijar requisito funcional |

Conjeturas adicionales: tipo con mayúsculas distintas; datos DTO null; respuesta JSON `null`; JSON con `correcto` omitido; interrupción del hilo; fallo del ejecutor/publicador. Solo se fijarán como oráculo los comportamientos expresos del código/contrato; los no definidos quedan anotados en dudas.

## 5. Combinatoria

Se usa **each use** para las variables con pocas clases, y **pairwise** para las cinco variables que intervienen en SP: paciente, objeto datos, tipo, prioridad y resultado de persistencia. El modelo y la semilla están en `CdU12-SP.pict.txt` y `CdU12-SP.semilla.txt`. Se mantienen casos dirigidos separados para null del objeto `datos` (no permite observar sus campos), límites y decisiones. Como en CdU22, no se usa el operador PICT `~`, pues también interesa que aparezcan pares de valores inválidos.

## 6. Condiciones compuestas: cobertura de decisiones

| Decisión | Condiciones | Tabla de verdad | Casos que cubren las salidas |
|---|---|---|---|
| SP-D1 DNI paciente obligatorio | A: DNI null; B: DNI blank | A B → rechazo: 1 0→1, 0 1→1, 0 0→0 | SP-DC-01, 02, 03 |
| SP-D2 tipo obligatorio | A: tipo null; B: tipo blank | 1 0→1, 0 1→1, 0 0→0 | SP-DC-04, 05, 06 |
| SP-D3 controlador cliente: datos completos | A: tipo null/blank; B: prioridad null/blank | 1 0→rechazo, 0 1→rechazo, 0 0→continuar | CS-DC-01, 02, 03 |
| HS-D1 estado HTTP aceptado | A: código 201; B: código 400 | 1 0→parsear, 0 1→parsear, 0 0→error | HS-DC-01, 02, 03 |

La tabla de cada decisión cambia una condición cada vez respecto de la fila base, por lo que satisface cobertura de decisiones y muestra la independencia de cada condición. Para errores del `HttpClient` y respuestas mal formadas no hay una decisión booleana compuesta equivalente; se cubren como clases de equivalencia/conjetura.

## 7. Casos de prueba propuestos

Los casos existentes se reutilizarán o ampliarán en Fase 2 manteniendo el oráculo completo. Los ID identifican el comportamiento, no obligan a duplicar el test que ya cubre la misma entrada.

| ID | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| SP-EU-01 | Each use | DNI válido, TAC, prioridad válida, repo normal | Solicitud con `SOL-…`, DNI/prueba/prioridad recibidos y `PENDIENTE` | Se guardó exactamente una solicitud y se recupera por ID/paciente |
| SP-EU-02 | Clases equivalencia | DNI con espacios y tipo con espacios | Acepta y devuelve ambos valores recortados | Repositorio recibe valores normalizados |
| SP-EU-03 | Clases equivalencia | DNI null | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-04 | Clases equivalencia | DNI vacío | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-05 | Clases equivalencia | DNI espacios | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-06 | Clases equivalencia | datos null | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-07 | Clases equivalencia | tipo null | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-08 | Clases equivalencia | tipo vacío o espacios | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-09 | Clases equivalencia | tipo no disponible | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-10 | Each use | cada tipo devuelto por catálogo | Acepta el tipo | Solicitud guardada una vez |
| SP-EU-11 | Each use | prioridad null | `DatosSolicitudInvalidosException` | No guardado |
| SP-EU-12 | Each use | cada valor del enum de prioridad | Acepta valor | Prioridad persistida sin alteración |
| SP-EU-13 | Conjetura de errores | repo falla al guardar | `IllegalStateException` propagada | No hay confirmación de solicitud |
| SP-DC-01 | Decisiones | DNI null; después validar DNI normal con no null | Rechazo en primer caso; continuación en segundo | Sin guardar el inválido |
| SP-DC-02 | Decisiones | DNI no null pero blank | Rechazo | Sin guardar |
| SP-DC-03 | Decisiones | DNI y demás datos válidos | Continúa | Guardado |
| SP-PW-01.. | Pairwise | filas del modelo SP | Oráculo determinado por la primera validación que falla; éxito solo si todos son válidos y repo normal | No guardar ante rechazo; un guardado en éxito |
| CP-EU-01 | Each use | servicio devuelve solicitud | `correcto=true`, mensaje, ID y estado coherentes | Servicio invocado una vez |
| CP-EU-02 | Each use | servicio lanza `DatosSolicitudInvalidosException` | `correcto=false`, mensaje preservado, ID/estado null | Sin éxito comunicado |
| CP-EU-03 | Conjetura | servicio lanza `IllegalStateException` | Propaga excepción | Ruta puede responder error; controlador no confirma éxito |
| RG-EU-01 | Each use | solicitud completa y JDBC exitoso | `guardar` termina normalmente y asigna cinco parámetros correctos | `executeUpdate` invocado una vez |
| RG-EU-02 | Conjetura | `DataSource` falla con `SQLException` | `IllegalStateException` con causa SQL | Sin retorno normal |
| RG-EU-03 | Clases equivalencia | solicitud null | `NullPointerException` | No conexión/SQL |
| HC-EU-01 | Each use | POST 201 con respuesta JSON válida | DTO correcto con ID y estado | POST a `/solicitudes`, JSON incluye tipo/prioridad |
| HC-EU-02 | Each use | POST 400 con JSON válido | DTO con `correcto=false` | No se transforma en éxito |
| HC-EU-03 | Clases equivalencia | HTTP 401 | `ErrorComunicacionException` de autenticación | Sin resultado exitoso |
| HC-EU-04 | Clases equivalencia | HTTP 500/otro | `ErrorComunicacionException` | Sin resultado exitoso |
| HC-EU-05 | Conjetura | IOException | `ErrorComunicacionException` | Causa conservada |
| HC-EU-06 | Conjetura | JSON vacío/mal formado en respuesta aceptada | `ErrorComunicacionException` | No se devuelve éxito |
| HL-EU-01 | Each use | GET 200 con lista JSON | lista recibida | GET a `/pruebas-disponibles` |
| HL-EU-02 | Clases equivalencia | GET no 200 o JSON inválido | `ErrorComunicacionException` | No mostrar catálogo parcial |
| HL-CE-01 | Equivalencia / catálogo HTTP | GET 503 con JSON | `ErrorComunicacionException` con mensaje de catálogo | No se presenta catálogo |
| HL-EG-01 | Conjetura / catálogo HTTP | GET 200 con JSON mal formado | `ErrorComunicacionException` con mensaje de respuesta inválida | No se devuelve lista |
| HS-EG-03 | Conjetura / transporte HTTP | Servidor inaccesible durante GET | `ErrorComunicacionException` de comunicación | No se presenta catálogo ni resultado exitoso |
| HS-EG-04 | Conjetura / transporte HTTP | Hilo interrumpido durante GET | `ErrorComunicacionException`; indicador de interrupción preservado | No se presenta catálogo ni resultado exitoso |
| HS-DC-01 | Decisiones | HTTP 201 | parsea respuesta | Resultado del cuerpo |
| HS-DC-02 | Decisiones | HTTP 400 | parsea respuesta | Resultado de rechazo |
| HS-DC-03 | Decisiones | HTTP 500 | error comunicación | No resultado |
| CS-EU-01 | Each use | valores completos y resultado correcto | vista muestra mensaje, ID, estado; acaba envío | `establecerEnviando(true)` y luego false |
| CS-EU-02 | Each use | resultado `correcto=false` | vista muestra error, sin éxito | envío finalizado |
| CS-EU-03 | Each use | tipo null/vacío/blanco | error de datos sin llamar cliente | sin activar envío |
| CS-EU-04 | Each use | prioridad null/vacía/blanca | error de datos sin llamar cliente | sin activar envío |
| CS-EU-05 | Conjetura | cliente lanza `ErrorComunicacionException` | vista muestra mensaje de error, sin éxito | envío finalizado |
| CS-EU-06 | Pairwise | envío en curso y segundo intento | no duplica llamada | una tarea pendiente |
| CS-CE-03 | Equivalencia / datos obligatorios | DNI del médico null, vacío o solo espacios; tipo y prioridad válidos | error de datos antes de enviar | cliente no invocado; botón no queda en envío |
| CLi-EU-01 | Each use | lista disponible | se muestra en vista | una carga |
| CLi-EU-02 | Conjetura | error de comunicación al cargar | vista muestra error | no se presenta catálogo como éxito |
| VM-EU-01 | Each use | catálogo de dos tipos | selector contiene tipos y selección limpia | catálogo reemplazado |
| VM-EU-02 | Each use | estado enviando true/false | botón deshabilitado/habilitado | estado reflejado |
| VM-EU-03 | Each use | selección usuario y callback | getters devuelven selecciones; al pulsar ejecuta acción una vez | una llamada a acción |
| DS-EU-01 | Each use / DTO cliente | DNI `00000001R`, tipo `TAC`, prioridad `URGENTE` | Los tres accesores conservan los valores | DTO asociado al médico esperado |
| DS-CE-01 | Equivalencia / compatibilidad DTO | Constructor de dos argumentos, tipo `TAC`, prioridad `ORDINARIO` | DNI queda null y el resto conserva sus valores | No se inventa médico para llamadas antiguas |

## 8. Cobertura existente y dudas

Ya existen pruebas de servicio (camino válido, tipo vacío, tipo no disponible y fallo de persistencia), controlador cliente (éxito, obligatorios, comunicación, duplicado) y cliente HTTP (éxito con cookie y HTTP 500). Se comprobará la cobertura exacta de oráculo en Fase 2; no se asume que esos casos cubran los nuevos casos límite o decisiones.

Dudas no resueltas por el contrato observado:

1. ¿La comparación del tipo debe distinguir mayúsculas? El catálogo actual usa coincidencia exacta tras `trim()`.
2. ¿Se valida el formato del DNI del paciente o basta con que la sesión aporte un valor no blank? Actualmente solo se comprueba null/blank.
3. ¿Qué debe hacer el cliente si recibe HTTP 201/400 con JSON vacío, `null` o incompleto? Jackson puede devolver null o un DTO incompleto; el código no valida todos esos casos.
4. ¿Debe `guardar` en MySQL sobrescribir una solicitud con ID duplicado? El SQL usa `ON DUPLICATE KEY UPDATE`; no se infiere que esa sea una regla funcional.
5. ¿Se considera prueba “no disponible” solo una cadena fuera del catálogo actual? No se ha encontrado una regla de disponibilidad dinámica.
6. La descripción de CU12 no define reglas de prioridad, formatos de identificador ni longitud de campos; el diseño no los inventa.



## Integración CdU38
El formulario identifica al paciente destinatario y deja de pedir el DNI del médico. En la API de producción, RutasSolicitudes toma dniMedico exclusivamente de IdentidadAutenticada, reemplaza el valor del JSON y exige el permiso SOLICITAR_PRUEBAS. El médico debe estar autenticado; el identificador funcional del paciente sigue siendo un dato de destino de la solicitud.