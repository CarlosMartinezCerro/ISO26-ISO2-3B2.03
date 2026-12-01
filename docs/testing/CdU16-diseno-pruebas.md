# CdU16 · Crear informe y cargar antecedentes: diseño de las pruebas

## Alcance y criterio

Esta fase cubre únicamente los dos flujos indicados en la fase 0:

1. **Crear informe:** formulario → controlador cliente → cliente HTTP → ruta REST → controlador servidor → servicio → historial clínico.
2. **Cargar antecedentes:** formulario → controlador cliente → cliente HTTP → ruta REST → controlador servidor → servicio → historial clínico; la respuesta se presenta mediante `VistaCrearInforme.cargarAntecedentes`.

Se probarán las clases de cada capa que implementan ese flujo. No existe un repositorio específico de informes: el servicio depende directamente del contrato `HistorialClinico`. Se excluyen listar/consultar informes, otras rutas y operaciones ajenas al CdU16. La fase no modifica código de producción.

Como oráculo provisional se usa el contrato observable en la implementación actual. Las dudas que podrían cambiar ese oráculo quedan enumeradas al final; no se presupone una regla de negocio que no esté expresada en el código o en `Refactor.md`.

## 1. Unidades, variables y dependencias

| Unidad | Método | Variables de entrada | Salidas observables, incluidas excepciones | Dependencias que simular/controlar |
|---|---|---|---|---|
| `ServicioInformeImpl` (servidor) | `crearInforme(Informe)` | Informe y sus campos: DNI paciente, especialidad, consulta actual, diagnóstico, fecha; resultado de archivar | Informe archivado; `DatosInformeInvalidosException`; `DniPacienteInvalidoException`; `HistorialClinicoNoDisponibleException` propagada | `HistorialClinico`; comprobar que `archivar` se llama solo con datos válidos |
| `ServicioInformeImpl` (servidor) | `obtenerAntecedentes(Informe)` | Informe, DNI paciente, especialidad; respuesta/error del historial | Informe devuelto por el historial; `DatosInformeInvalidosException`; `DniPacienteInvalidoException`; `HistorialClinicoNoDisponibleException` propagada | `HistorialClinico`; comprobar argumento y llamada/no llamada |
| `ControladorInforme` (servidor) | `crearInforme(Informe)`, `obtenerAntecedentes(Informe)` | Informe (incluido `null`) | Retorno del servicio o la misma excepción propagada | `ServicioInforme` |
| `RutasInforme` (servidor) | Handler POST `/informes` (`crearInforme`) | Cuerpo JSON `DatosCreacionInforme`; valores requeridos, campos opcionales, estado devuelto/lanzado por controlador | Estado y cuerpo JSON: `201`/`ResultadoCreacionInforme`; `400` ante petición/datos inválidos; `503` ante historial no disponible o `IllegalStateException`. El parseo del cuerpo también puede ser inválido | Javalin en puerto efímero; `ControladorInforme` |
| `RutasInforme` (servidor) | Handler GET `/informes/antecedentes` (`obtenerAntecedentes`) | Query `dniPaciente`, `especialidad`; informe devuelto/lanzado por controlador | Estado y cuerpo JSON: `200`/`ResultadoAntecedentes`; `400` ante parámetros/datos inválidos; `503` ante historial no disponible o `IllegalStateException` | Javalin en puerto efímero; `ControladorInforme` |
| `ClienteInformesHttp` (cliente) | `crearInforme(DatosCreacionInforme)` | DTO (también `null`), cuerpo/estado HTTP, respuesta JSON | `ResultadoCreacionInforme`; `ErrorComunicacionException` por E/S, interrupción o JSON no deserializable. No comprueba expresamente el estado HTTP antes de leer el cuerpo | `HttpClient` falso o servidor HTTP local controlado |
| `ClienteInformesHttp` (cliente) | `obtenerAntecedentes(String, String)` | DNI, especialidad, estado/cuerpo HTTP | `ResultadoAntecedentes`; `IllegalArgumentException` si DNI o especialidad son nulos/blancos; `ErrorComunicacionException` por E/S, interrupción o JSON no deserializable. No comprueba expresamente el estado HTTP antes de leer el cuerpo | `HttpClient` falso o servidor HTTP local controlado |
| `ControladorCrearInformeImpl` (cliente) | `crearInforme()` | Informe que devuelve la vista; resultado del cliente | Sin retorno. Error por informe `null`; éxito y limpieza si `correcto`; mensaje de rechazo si no; error genérico si `ErrorComunicacionException`. Un resultado `null` del cliente causaría `NullPointerException` no capturada | Dobles de `VistaCrearInforme` y `ClienteInformes` |
| `ControladorCrearInformeImpl` (cliente) | `consultarAntecedentes(dni, especialidad)` | DNI, especialidad y resultado/error del cliente | Sin retorno. En éxito, carga antecedentes y habilita campos; en datos inválidos/rechazo/error, deshabilita y muestra error. Un resultado `null` causaría `NullPointerException` no capturada | Dobles de `VistaCrearInforme` y `ClienteInformes` |
| `VentanaCrearInforme` (cliente) | `obtenerInforme()` | Valores de campos: DNI paciente, especialidad, consulta actual, diagnóstico, fecha y campos opcionales | `Informe` o `null`; no declara excepciones. El alta se fija a `false` | JavaFX inicializado; completar/leer campos y fecha |
| `VentanaCrearInforme` (cliente) | `cargarAntecedentes(antecedentes, historialEspecialidad)` | Dos cadenas, cada una nullable | Efecto en los dos campos de texto: `null` se convierte en cadena vacía; no declara excepciones | JavaFX inicializado |
| `VentanaCrearInforme` (cliente) | `obtenerDniPaciente()`, `obtenerEspecialidad()` | Texto de cada campo | Cadena recortada con `trim`; no declara excepciones | JavaFX inicializado |

`Informe`, los DTO y los resultados REST son valores usados como entradas/salidas; sus constructores de record no requieren una unidad de prueba separada para este diseño. Sí se comprueba su contenido en las pruebas de las unidades anteriores.

## 2. Variables y clases de equivalencia

Las clases se numeran por variable y se reutilizan en las capas que reciben el mismo dato. `V` e `I` en los modelos PICT representan una clase válida y una inválida; las variantes concretas de nulo/vacío/espacios se prueban además mediante casos específicos.

### 2.1 Crear informe

| Variable | Clases válidas | Clases inválidas |
|---|---|---|
| C1. Informe/cuerpo | C1-V1: informe/DTO JSON no nulo y deserializable | C1-I1: `null`; C1-I2: JSON mal formado o cuerpo no deserializable |
| C2. DNI paciente | C2-V1: texto no blanco; C2-V2: DNI con espacios externos (la ruta recorta) | C2-I1: `null`; C2-I2: vacío; C2-I3: solo espacios |
| C3. Especialidad | C3-V1: texto no blanco; C3-V2: texto con espacios externos | C3-I1: `null`; C3-I2: vacío; C3-I3: solo espacios |
| C4. Consulta actual | C4-V1: texto no blanco; C4-V2: texto con espacios externos | C4-I1: `null`; C4-I2: vacío; C4-I3: solo espacios |
| C5. Diagnóstico | C5-V1: texto no blanco; C5-V2: texto con espacios externos | C5-I1: `null`; C5-I2: vacío; C5-I3: solo espacios |
| C6. Fecha | C6-V1: `LocalDate` válida | C6-I1: `null` en objeto/DTO; C6-I2: texto de fecha mal formado en JSON/UI; C6-I3: fecha imposible como `31/02/2025` en UI |
| C7. Resultado del historial | C7-V1: archiva/delega y devuelve un informe | C7-I1: `HistorialClinicoNoDisponibleException`; C7-I2: `IllegalStateException` donde la ruta lo traduce |
| C8. DNI médico | C8-V1: texto no blanco; C8-V2: ausente/blanco, tratado como opcional por la ruta | C8-I1: dato ausente/mal formado. El servicio no valida este DNI; el historial simulado sí lo exige al archivar |
| C9. Campos opcionales | C9-V1: informados; C9-V2: vacíos; C9-V3: `null` en JSON/DTO | No hay rechazo definido por la ruta para motivo, antecedentes, historial de especialidad, pruebas, tratamiento o anamnesis |
| C10. Alta | C10-V1: `true`; C10-V2: `false`; C10-V3: ausente/null en DTO REST | C10-I1: tipo JSON incompatible |
| C11. Origen del DNI en DTO servidor | C11-V1: `dniPaciente` directo; C11-V2: `paciente.dni` anidado | C11-I1: ambos ausentes/blancos. Si ambos están informados prevalece el DNI directo |
| C12. Respuesta HTTP | C12-V1: JSON de resultado deserializable | C12-I1: cuerpo vacío/mal formado; C12-I2: fallo de E/S; C12-I3: interrupción |

### 2.2 Cargar antecedentes

| Variable | Clases válidas | Clases inválidas |
|---|---|---|
| A1. DNI paciente | A1-V1: texto no blanco; A1-V2: espacios externos | A1-I1: `null`; A1-I2: vacío; A1-I3: solo espacios |
| A2. Especialidad | A2-V1: texto no blanco; A2-V2: espacios externos | A2-I1: `null`; A2-I2: vacío; A2-I3: solo espacios |
| A3. Resultado del historial/cliente | A3-V1: antecedente correcto, con textos informados o nulos | A3-I1: rechazo con `correcto=false`; A3-I2: historial no disponible/`IllegalStateException`; A3-I3: respuesta HTTP vacía o JSON mal formado |
| A4. Textos cargados en vista | A4-V1: ambas cadenas informadas | A4-I1: antecedentes nulos; A4-I2: historial de especialidad nulo; A4-I3: ambas nulas |

La implementación solo valida que DNI y especialidad no sean nulos/blancos; no valida el formato del DNI ni que la especialidad pertenezca a un catálogo.

## 3. Valores límite

Se usa **variante ligera**: probar los extremos que ejercitan cada frontera o decisión, sin recorrer alfabetos ni longitudes extensas que el código no limita.

| Variable | Valores límite propuestos | Motivo |
|---|---|---|
| Textos requeridos | `null`, `""`, `" "`, `" X "`, `"X"` | Distingue nulo, vacío, blanco, recorte en rutas/vista y mínimo texto no blanco |
| Fecha en objeto | `null`; `LocalDate.of(2024, 2, 29)`; `LocalDate.of(2025, 2, 28)` | Nulo contra válida; frontera de año bisiesto y fin de febrero |
| Fecha como texto de UI | `"29/02/2024"`, `"29/02/2023"`, `"31/02/2025"`, `" 01/03/2025 "` y formato `"2025-03-01"` | Fecha bisiesta válida, día imposible y formatos/espacios distintos |
| Query/cuerpo HTTP | valor con espacios y caracteres reservados (`" Radiología & RX "`) | Comprueba recorte/codificación y evita confundir el separador `&` con otro parámetro |
| Campos opcionales | `null`, vacío y texto con espacios | Aclara la normalización de la ruta y la conservación/recorte al crear |
| Respuesta HTTP | `200` con JSON, `400`/`503` con JSON, cuerpo vacío y JSON inválido | Verifica que el cliente observa el cuerpo/estado y transforma fallos de deserialización/red |

No se fijan límites máximos de longitud porque no hay una restricción de longitud en estas clases.

## 4. Conjetura de errores

1. Informe o resultado `null` en cada frontera; verificar el comportamiento actual y no dar por hecho que se transforma en un mensaje de error.
2. DNI/especialidad nulos, vacíos y de solo espacios; DNI con espacios externos.
3. Campos requeridos de creación ausentes individualmente y simultáneamente; comprobar qué validación tiene prioridad.
4. Fecha JSON mal formada, fecha vacía, fecha imposible (`31/02`) y fecha válida bisiesta.
5. JSON vacío, JSON mal formado, objeto `null`, tipos JSON incorrectos y respuesta HTTP vacía/mal formada.
6. Respuesta con `correcto=false`, `mensaje=null`, datos de antecedentes `null` o ambos textos de antecedentes `null`.
7. El historial lanza cada excepción documentada; comprobar si se propaga desde el servicio, se convierte en estado HTTP en las rutas y se muestra en el controlador cliente.
8. `HttpClient.send` falla con `IOException` o `InterruptedException`; en interrupción se verifica que el flag del hilo queda restaurado y se limpia al terminar el test.
9. Estado HTTP no exitoso con un cuerpo que sí es JSON válido. La implementación actual de `crearInforme` y `obtenerAntecedentes` deserializa el cuerpo sin comprobar el estado.
10. DNI médico ausente: la ruta lo trata como opcional, pero `HistorialClinicoSimulado.archivar` lo exige. Se marca como duda de especificación, no se presupone una corrección.

## 5. Combinación de variables

### 5.1 Pairwise

Se usan tres modelos PICT y sus semillas:

- [`CdU16-CI.pict.txt`](CdU16-CI.pict.txt) / [`CdU16-CI.semilla.txt`](CdU16-CI.semilla.txt): variables requeridas y resultado del historial al crear en el servicio servidor. Ocho filas cubren los cuatro pares de valores de cada par de factores.
- [`CdU16-CA.pict.txt`](CdU16-CA.pict.txt) / [`CdU16-CA.semilla.txt`](CdU16-CA.semilla.txt): DNI, especialidad y resultado del historial para obtener antecedentes.
- [`CdU16-VA.pict.txt`](CdU16-VA.pict.txt) / [`CdU16-VA.semilla.txt`](CdU16-VA.semilla.txt): campos requeridos que determinan si `VentanaCrearInforme.obtenerInforme()` crea un `Informe`.

Los modelos reducen la combinación de factores binarios. Los tests adicionales de clases nulo/vacío/espacios, JSON, HTTP, límites de fecha y precedencia no se sustituyen por pairwise. Las rutas y clientes HTTP reciben esos mismos datos de contrato, por lo que sus casos específicos cubren además sus transformaciones y respuestas propias.

### 5.2 Each use y pruebas específicas

- Métodos de delegación de `ControladorInforme`: una llamada normal, un retorno distintivo y propagación de cada excepción representativa.
- `ControladorCrearInformeImpl`: informe nulo, resultado correcto, rechazo, fallo de comunicación; para antecedentes, entrada inválida, respuesta correcta, rechazo y fallo.
- Cliente HTTP: solicitud válida y cada salida de comunicación/deserialización. Para consulta de antecedentes, cada parámetro nulo/blanco y una petición con caracteres reservados.
- `VentanaCrearInforme.cargarAntecedentes`: combinación de ambas cadenas informadas, cada cadena nula por separado y ambas nulas; para los dos getters, texto vacío/espacios y texto con espacios extremos.
- Rutas: cuerpo/query válidos, cada requerido inválido, formato de petición inválido y traducción de cada familia de excepciones a su estado HTTP.

## 6. Condiciones compuestas y MC/DC

Cada fila cambia una condición atómica manteniendo las otras falsas (o, en el caso base, mantiene todos los campos válidos). Las excepciones de servicio son salidas y se comprueba también que el historial no sea llamado cuando una precondición falla.

### 6.1 `ServicioInformeImpl.crearInforme`

Decisión DNI: `dni == null || dni.isBlank()`.

| Caso | DNI null | DNI blanco | Resultado de la decisión |
|---|---:|---:|---:|
| CI-M1 | F | F | F |
| CI-M2 | V | F (no se evalúa) | V |
| CI-M3 | F | V | V |

Decisión datos obligatorios: `especialidad ausente || consultaActual ausente || diagnostico ausente || fecha == null`.

| Caso | Especialidad ausente | Consulta ausente | Diagnóstico ausente | Fecha null | Decisión |
|---|---:|---:|---:|---:|---:|
| CI-M4 | F | F | F | F | F |
| CI-M5 | V | F | F | F | V |
| CI-M6 | F | V | F | F | V |
| CI-M7 | F | F | V | F | V |
| CI-M8 | F | F | F | V | V |

`ausente` en los tres textos significa que se ensaya por separado `null` y `isBlank()`. Para cada operador `||`, un caso de cada tipo demuestra la independencia de esa condición.

### 6.2 `ServicioInformeImpl.obtenerAntecedentes`

| Caso | Informe null | DNI ausente | Especialidad ausente | Salida |
|---|---:|---:|---:|---|
| CA-M1 | F | F | F | Delegación |
| CA-M2 | V | F | F | `DatosInformeInvalidosException` |
| CA-M3 | F | V | F | `DniPacienteInvalidoException` |
| CA-M4 | F | F | V | `DatosInformeInvalidosException` |

Las decisiones de texto usan los mismos pares `null`/blanco que en CI. Al ser decisiones secuenciales, una entrada con varias precondiciones inválidas debe comprobar la prioridad observable: informe, DNI y especialidad.

### 6.3 Rutas: guardas de petición

Para cada llamada a `textoAusente(texto)`, MC/DC de `texto == null || texto.isBlank()`:

| Caso | Texto null | Texto blanco | Salida |
|---|---:|---:|---|
| RG-M1 | F | F | Se acepta esa variable |
| RG-M2 | V | F (no evaluado) | Se rechaza |
| RG-M3 | F | V | Se rechaza |

En crear se aplica a DNI paciente, especialidad, consulta actual y diagnóstico; además `fecha == null`. En antecedentes se aplica a DNI y especialidad. Se toma un caso de ausencia por campo para comprobar el estado `400` y que no se invoque al controlador.

### 6.4 `ControladorCrearInformeImpl.consultarAntecedentes`

Decisión: `dni == null || dni.isBlank() || especialidad == null || especialidad.isBlank()`.

| Caso | DNI null | DNI blanco | Especialidad null | Especialidad blanca | Resultado |
|---|---:|---:|---:|---:|---|
| CC-M1 | F | F | F | F | Se consulta al cliente |
| CC-M2 | V | F | F | F | Error local; cliente no invocado |
| CC-M3 | F | V | F | F | Error local; cliente no invocado |
| CC-M4 | F | F | V | F | Error local; cliente no invocado |
| CC-M5 | F | F | F | V | Error local; cliente no invocado |

Después de la consulta, `resultado.correcto()` se cubre en sus dos salidas: éxito (carga y habilita) y rechazo (deshabilita y muestra mensaje).

### 6.5 `VentanaCrearInforme.obtenerInforme` y `cargarAntecedentes`

Decisión de obligatorios: `DNI paciente vacío || especialidad vacía || consulta actual vacía || diagnóstico vacío`; si es falsa, una segunda decisión rechaza `fecha == null`.

| Caso | DNI vacío | Especialidad vacía | Consulta vacía | Diagnóstico vacío | Salida de la primera decisión |
|---|---:|---:|---:|---:|---|
| VF-M1 | F | F | F | F | Se valida fecha |
| VF-M2 | V | F | F | F | `null` |
| VF-M3 | F | V | F | F | `null` |
| VF-M4 | F | F | V | F | `null` |
| VF-M5 | F | F | F | V | `null` |

| Caso | Fecha parseable/no vacía | Salida |
|---|---:|---|
| VF-M6 | V | Se construye `Informe` |
| VF-M7 | F | `null` |

Para `cargarAntecedentes`, las dos expresiones `valor == null ? "" : valor` se ejercitan independientemente: base con dos textos, cada uno nulo por separado y ambos nulos. Se comprueba cada campo, no solo el estado final conjunto.

## 7. Casos de prueba

Los IDs de las semillas PICT se corresponden con las filas CI-PW, SA-PW y VF-PW. Las postcondiciones incluyen interacciones o efectos de vista además del valor/estado retornado.

### 7.1 Servicio, controlador y rutas servidor

| ID | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| CI-PW01 | Pairwise | DNI/especialidad/consulta/diagnóstico/fecha válidos; historial OK | Informe devuelto | `archivar` llamado una vez con el informe |
| CI-PW02 | Pairwise | DNI válido; consulta y fecha inválidas; otros según semilla; historial falla | `DatosInformeInvalidosException` | No se llama a `archivar` |
| CI-PW03 | Pairwise | DNI válido; especialidad y diagnóstico inválidos; historial falla | `DatosInformeInvalidosException` | No se llama a `archivar` |
| CI-PW04 | Pairwise | DNI válido; los otros requeridos inválidos; historial OK | `DatosInformeInvalidosException` | No se llama a `archivar` |
| CI-PW05 | Pairwise | DNI inválido; otros según semilla; historial OK | `DniPacienteInvalidoException` | No se llama a `archivar` |
| CI-PW06 | Pairwise | DNI inválido; consulta/diagnóstico inválidos; historial falla | `DniPacienteInvalidoException` | No se llama a `archivar` |
| CI-PW07 | Pairwise | DNI y especialidad inválidos; otros según semilla | `DniPacienteInvalidoException` | No se llama a `archivar`; se verifica prioridad DNI |
| CI-PW08 | Pairwise | DNI y otros inválidos según semilla; historial falla | `DniPacienteInvalidoException` | No se llama a `archivar` |
| CI-E01 | Clases de equivalencia/MC/DC | Informe `null` | `DatosInformeInvalidosException` | Sin llamada al historial |
| CI-E02 | Clases de equivalencia/MC/DC | DNI `null` | `DniPacienteInvalidoException` | Sin llamada al historial |
| CI-E03 | Clases de equivalencia | DNI `""` y `" "` en ejecuciones separadas | `DniPacienteInvalidoException` | Sin llamada al historial |
| CI-E04 | MC/DC | Un campo cada vez: especialidad, consulta, diagnóstico `null`/blanco; fecha `null` | `DatosInformeInvalidosException` | Sin llamada al historial |
| CI-E05 | Each use | Todos válidos; `archivar` lanza `HistorialClinicoNoDisponibleException` | Se propaga la misma excepción | Una llamada al historial |
| CI-E06 | Each use | Informe válido; `archivar` devuelve informe distinto con ID | Devuelve el objeto/valor que retorna el historial | Argumento delegado preserva los datos |
| CI-E07 | Prioridad | DNI y otros campos obligatorios inválidos a la vez | `DniPacienteInvalidoException` | No se llama al historial |
| CI-L01–13 | Valores límite | Para DNI, especialidad, consulta, diagnóstico: `null`, vacío y blanco; para fecha: null | DNI inválido → `DniPacienteInvalidoException`; otro requerido inválido → `DatosInformeInvalidosException` | El historial no se invoca |
| SA-PW01 | Pairwise | DNI y especialidad válidos; historial responde OK | Informe actualizado | `getAntecedentes` llamado una vez |
| SA-PW02 | Pairwise | DNI válido, especialidad inválida; historial falla según semilla | `DatosInformeInvalidosException` | No se llama a `getAntecedentes` |
| SA-PW03 | Pairwise | DNI inválido, especialidad válida; historial falla según semilla | `DniPacienteInvalidoException` | No se llama a `getAntecedentes` |
| SA-PW04 | Pairwise | DNI y especialidad inválidos; historial OK según semilla | `DniPacienteInvalidoException` | Se verifica prioridad DNI; no se llama al historial |
| SA-E01 | Each use | DNI/especialidad válidos; historial lanza `HistorialClinicoNoDisponibleException` | Se propaga la excepción | Una llamada a `getAntecedentes` |
| SA-E02 | Clases de equivalencia | Informe `null`; DNI nulo/vacío/blanco; especialidad nula/vacía/blanca en ejecuciones separadas | Informe nulo/especialidad inválida → `DatosInformeInvalidosException`; DNI inválido → `DniPacienteInvalidoException` | Sin llamada al historial |
| SA-E03 | Each use | DNI y especialidad válidos; historial devuelve informe con dos antecedentes | Informe actualizado | El servicio devuelve el valor delegado |
| SA-L01–07 | Valores límite | Informe null; DNI/especialidad null, vacío y blanco | Informe null/especialidad inválida → `DatosInformeInvalidosException`; DNI inválido → `DniPacienteInvalidoException` | Sin llamada al historial |
| CS-E01 | Each use | Servicio devuelve un objeto centinela al crear | El controlador devuelve el mismo objeto | `ServicioInforme.crearInforme` invocado una vez |
| CS-E02 | Each use | Servicio devuelve informe con antecedentes | El controlador devuelve el mismo objeto | `ServicioInforme.obtenerAntecedentes` invocado una vez |
| CS-E03 | Conjetura | Servicio lanza cada excepción de dominio, en llamadas separadas | La misma excepción se propaga | El controlador no la transforma |
| CS-E04 | Each use | Entrada nula y retorno nulo del servicio | El controlador devuelve null | Delegación realizada con la misma entrada |
| RI-E01 | Each use | POST con JSON válido y controlador devuelve informe | HTTP `201`, `correcto=true`, respuesta con campos del informe | Controlador llamado con valores normalizados |
| RI-E02 | Clases de equivalencia | POST con cuerpo mal formado o fecha JSON inválida | HTTP `400`, `correcto=false` | Controlador no invocado |
| RI-E03 | MC/DC | DNI paciente nulo/vacío/blanco; especialidad, consulta, diagnóstico o fecha ausentes, uno por caso | HTTP `400` | Controlador no invocado |
| RI-E04 | Clases de equivalencia | Cuerpo JSON `null` | HTTP `400` | Controlador no invocado |
| RI-E05 | Each use | DNI directo ausente y `paciente.dni` válido; caso adicional con ambos DNI | `201`; prima `dniPaciente` directo cuando ambos existen | Informe contiene el DNI elegido |
| RI-E06 | Each use | Opcionales nulos, alta nula, DNI médico ausente | Según código: opcionales `""`, alta `false`, médico `""`; respuesta `201` si controlador acepta | Informe del controlador contiene normalización |
| RI-E07 | Each use | Controlador lanza `DatosInformeInvalidosException` o `DniPacienteInvalidoException` | HTTP `400`, resultado incorrecto con mensaje | Sin resultado de informe |
| RI-E08 | Each use | Controlador lanza `HistorialClinicoNoDisponibleException` o `IllegalStateException` | HTTP `503`, mensaje de sistema no disponible | Excepción traducida por la ruta |
| RI-E09 | Conjetura | Controlador devuelve `null` sin excepción | Según código: HTTP `201`, `correcto=true`, `informe=null` | Caso para confirmar si este resultado es aceptable |
| RA-E01 | Each use | GET sin DNI o sin especialidad (incluye blanco) | HTTP `400`, resultado incorrecto | Controlador no invocado |
| RA-E02 | Each use | GET con parámetros válidos; controlador retorna informe con antecedentes | HTTP `200`, valores en `ResultadoAntecedentes` | Informe creado para delegado con DNI/especialidad recortados |
| RA-E03 | Each use | Controlador lanza excepción de datos o DNI inválido | HTTP `400` | Resultado incorrecto y campos antecedentes nulos |
| RA-E04 | Each use | Controlador lanza historial no disponible o `IllegalStateException` | HTTP `503` | Resultado incorrecto y mensaje de indisponibilidad |
| RA-E05 | Conjetura | Controlador devuelve `null` | Error de ejecución no traducido por el handler (esperable como HTTP `500` en Javalin) | Registrar como comportamiento a confirmar |

### 7.2 Cliente HTTP, controlador cliente y ventana

| ID | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| HC-E01 | Each use | DTO válido; servidor responde JSON `ResultadoCreacionInforme` | Resultado deserializado | POST `/informes` con JSON y `Content-Type: application/json` |
| HC-E02 | Conjetura | DTO `null` | No hay validación previa; serializa `null` y retorna/deserializa la respuesta recibida | Registrar petición enviada |
| HC-E03 | Conjetura | Respuesta de creación vacía o JSON inválido | `ErrorComunicacionException` | Causa de deserialización conservada |
| HC-E04 | Conjetura | Estado no 2xx con JSON válido | Resultado deserializado igualmente según código | No se afirma que el estado se valide |
| HC-E05 | Conjetura | Fallo `IOException`/`InterruptedException` | `ErrorComunicacionException`; interrupción restaura flag | No se pierde causa; limpiar flag en teardown |
| HA-E01 | Each use | DNI y especialidad válidos; respuesta JSON válida | `ResultadoAntecedentes` deserializado | GET con parámetros URL codificados |
| HA-E02 | MC/DC/clases de equivalencia | Cada parámetro nulo, vacío y blanco | `IllegalArgumentException` | No se envía petición |
| HA-E03 | Valores límite | Valores con espacios externos y `&` | Respuesta deserializada | Query contiene valores recortados y correctamente codificados |
| HA-E04 | Conjetura | Respuesta vacía/JSON mal formado, fallo E/S o interrupción | `ErrorComunicacionException` | Causa y flag de interrupción verificables |
| HA-E05 | Conjetura | Estado no 2xx con JSON válido | Resultado deserializado igualmente según código | Caso distingue parseo del estado HTTP |
| CC-E01 | Each use | La vista devuelve informe `null` | `mostrarError` con mensaje de obligatorios | Cliente no invocado |
| CC-E02 | Each use | Informe válido; cliente devuelve `correcto=true` | `mostrarExito(mensaje)` | Cliente recibe DTO equivalente; `limpiar` una vez |
| CC-E03 | Each use | Informe válido; cliente devuelve `correcto=false` | `mostrarError(mensaje)` | No se limpia la vista |
| CC-E04 | Each use | Cliente lanza `ErrorComunicacionException` | Error genérico de conexión | No se propaga la excepción |
| CC-E05 | Conjetura | Cliente devuelve resultado `null` | `NullPointerException` no capturada según implementación | No hay limpieza/error normal |
| CA-E01 | Each use | Entradas válidas y respuesta correcta con dos textos informados | `cargarAntecedentes(a,h)` y habilitar `true` | Se carga y habilita una vez |
| CA-E02 | Each use | DNI/especialidad nulos o blancos por separado | Error de obligatorios y habilitar `false` | Cliente no invocado |
| CA-E03 | Each use | Cliente devuelve `correcto=false` | Mostrar mensaje del resultado y habilitar `false` | No se carga contenido |
| CA-E04 | Each use | Cliente lanza `ErrorComunicacionException` o `IllegalArgumentException` | Mostrar mensaje de excepción y habilitar `false` | Excepción no se propaga |
| CA-E05 | Conjetura | Cliente devuelve resultado `null` | `NullPointerException` no capturada según implementación | No se realiza carga normal |
| VF-PW01–08 | Pairwise | Valores `V/I` de DNI, especialidad, consulta, diagnóstico y fecha según semilla | Solo VF-PW01 construye informe; el resto devuelve `null` | Campos informados se recortan en el informe |
| VF-E01 | MC/DC | Cada obligatorio `null`/blanco en ejecuciones separadas | `obtenerInforme()` devuelve `null` | No se requiere mostrar alerta |
| VF-E02 | Valores límite/conjetura | Fecha vacía, formato incorrecto, `31/02/2025`, `29/02/2024`, `29/02/2023` | Se compara contra el oráculo Java descrito abajo; registrar si fecha imposible se normaliza | Fecha válida se conserva; casos imposibles se resuelven como duda de especificación |
| VF-E03 | Each use | Campos obligatorios válidos, opcionales vacíos/con espacios | `Informe` con obligatorios recortados; opcionales recortados; alta `false` | Contenido del `Informe` comprobado campo a campo |
| VF-E04 | Each use | DNI/especialidad vacíos, con espacios y con texto rodeado por espacios | Getter devuelve valor recortado | No modifica otros campos |
| VF-E05 | Each use | Antecedentes e historial informados | Ambos campos muestran el valor recibido | No se modifica la cadena informada |
| VF-E06 | Clases de equivalencia | Antecedentes nulos, historial nulo, ambos nulos | El/los campo(s) correspondiente(s) quedan vacíos | Se verifica cada campo por separado |

Para `VentanaCrearInforme.obtenerFecha`, `DateTimeFormatter.ofPattern("dd/MM/yyyy")` se usa sin fijar explícitamente `ResolverStyle`. La expectativa de rechazo de fechas imposibles debe validarse en ejecución; no se equipara automáticamente una fecha imposible con un parseo fallido.

Los identificadores individuales de filas CSV son subcasos de estas entradas de la tabla: `CI-L01–13` de CI-E02–04; `SA-L01–07` de SA-E02; `CS-EX01–04` de CS-E03; `RI-E03-*` de RI-E03; `RI-E07-*`, `RI-E08-*`, `RA-E03-*` y `RA-E04-*` de sus respectivos estados; `HC-PW01–08` y `CC-PW01–08` de la conversión de datos; `HC-R01–03` y `HA-R01–03` de las respuestas HTTP; `CA-A02-*` de CA-E02; `VF-F01–05` de VF-E02, `VF-A01–04` de VF-E06, `VF-G01–03` de VF-E04 y `VF-MC1–5` de la decisión sobre campos obligatorios.

## Implementación
La fase 2 implementó seis suites JUnit 5 parametrizadas con CSV de prueba: tres en servidor y tres en cliente, con 175 casos en total. Las suites pasan; no hay fallos PX registrados. La fase 3 no aplicó correcciones, pues no quedaron fallos PX pendientes para decidir. Las dudas de especificación enumeradas arriba siguen pendientes de decisión del equipo.
