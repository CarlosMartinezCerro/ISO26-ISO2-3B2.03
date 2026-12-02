# CdU20 · Registrar realización de prueba (Req11) — diseño de pruebas

## 1. Referencias y criterio

Diseño basado en `T4_Gestion_Testing_guia_para_Codex.md`, que resume T.4: clases de equivalencia (págs. 31–32), límites y conjetura de errores (33–35), cobertura (21–30) y combinación each use/pairwise (41–46). Se aplican caja negra para entradas/salidas, caja blanca para las decisiones reales y criterio MINIMAX. Cada caso de este documento tiene entradas, precondiciones, oráculo y postcondición. Las excepciones se consideran salidas.

La guía indica que prevalece el PDF original. La guía se recibió como fuente legible y se usa aquí como referencia concreta; si el profesorado interpreta algún punto de otro modo, habrá que contrastarlo con el PDF.

No se amplía el comportamiento del CdU20: los registros son por cita, `incidencias` es opcional, el servicio permite estados `ASIGNADA` y `CONFIRMADA`, y el resultado es `REALIZADA`. No se inventan límites de longitud ni reglas clínicas.

## 2. Unidades, alcance y tipo de prueba

| Unidad                          | Métodos bajo prueba                                                              | Nivel y colaboradores                                                                                                                                                            |
| ------------------------------- | -------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ServicioRealizacionPruebaImpl` | Constructor; `buscarCita`; `registrarRealizacion`                                | Unitaria con `CitaRepositorio` controlado. Se puede usar el repositorio en memoria solo en los casos de estado integrado explícitamente identificados.                           |
| `CitaRepositorioEnMemoria`      | `registrarRealizacion`; `buscarRealizacionPorCita`                               | Unitaria, sin dependencias externas. Afirmar tanto la lista de citas como el mapa observable mediante su API.                                                                    |
| `CitaRepositorioMySql`          | Constructor con `DataSource`; `registrarRealizacion`; `buscarRealizacionPorCita` | Unitaria con dobles JDBC Mockito; no usa BBDD real.                                                                                                                              |
| `ControladorRealizacionPrueba`  | Constructor; `buscarCita`; `registrarRealizacion`                                | Excluido justificadamente: los dos métodos de operación solo delegan y propagan el valor/excepción del servicio, sin lógica propia. No se confunde con `RutasRealizacionPrueba`. |
| `RutasRealizacionPrueba`        | Constructor; `registrar(Javalin)` y flujos GET/POST                              | Integración HTTP porque levanta Javalin y usa peticiones HTTP reales locales. Se conserva separada de pruebas unitarias.                                                         |
| `ClienteRealizacionPruebaHttp`  | Constructores; `buscarCita`; `registrarRealizacion`                              | Unitaria con `HttpClientFalso`; además se conservan las pruebas con servidor HTTP local como integración del contrato HTTP.                                                      |
| `ControladorRealizarPruebaImpl` | Constructor; `buscarCita`; `registrarRealizacion`                                | Unitaria con vista y cliente falsos.                                                                                                                                             |
| `VentanaRealizarPrueba`         | Getters, renderizado, callbacks y estado de envío                                | Prueba de la unidad JavaFX con `JavaFxEnTests`; no levanta servidor ni integra el cliente HTTP.                                                                                  |

Interfaces y records (`DatosRealizacionPrueba`, `RealizacionPrueba`) no tienen lógica propia que justifique unidad de prueba separada. Las rutas no sustituyen pruebas del servicio/controlador; el cliente HTTP con servidor local no sustituye pruebas con `HttpClientFalso`.

## 3. Pseudocódigo y contratos por método

### 3.1 Servidor

**`ServicioRealizacionPruebaImpl(CitaRepositorio)`**: exige repositorio no nulo; `null` produce `NullPointerException`.

**`buscarCita(idCita)`**: valida `idCita != null && !idCita.isBlank()`; busca por id; si no existe lanza `CitaNoEncontradaException`; si existe devuelve la cita.

**`registrarRealizacion(idCita, datos)`**: valida id; busca cita; permite solo `ASIGNADA` o `CONFIRMADA`; extrae `datos.incidencias()` o usa `null` si `datos == null`; construye una copia con estado `REALIZADA`; solicita el registro al repositorio. Si el repositorio devuelve `false`, vuelve a consultar: ausencia produce `CitaNoEncontradaException`, estado ahora no elegible produce `EstadoCitaNoRealizableException`, y si sigue elegible produce `IllegalStateException`. Una excepción del repositorio se propaga.

Entradas: id, DTO opcional, cita/estado y respuesta del repositorio. Salidas: cita encontrada/realizada o las excepciones anteriores. Postcondición válida: el registro y la cita se asocian al mismo id, la cita queda `REALIZADA` y las incidencias se conservan tal cual o como `null`.

**`CitaRepositorioEnMemoria.registrarRealizacion(citaRealizada, realizacion)`**: rechaza objetos nulos con `NullPointerException` e ids distintos con `IllegalArgumentException`; busca la cita original y devuelve `false` si falta, si su estado no permite realización o si ya hay una realización; si es válida, sustituye la cita por una `REALIZADA`, asocia la realización y devuelve `true`. El método no valida el estado de `citaRealizada`; MySQL sí valida que sea `REALIZADA`. Esta diferencia queda como duda del contrato común.

**`buscarRealizacionPorCita(id)`**: devuelve `Optional.of(registro)` si está en el mapa y `Optional.empty()` si no.

**`CitaRepositorioMySql(DataSource)`**: exige DataSource no nulo. **Constructor por defecto** obtiene configuración del entorno y se deja fuera de pruebas que requieran entorno externo; no se necesita para la unidad funcional.

**`registrarRealizacion(citaRealizada, realizacion)`**: exige ambos objetos, mismo id y estado de la cita `REALIZADA`; abre conexión, desactiva autocommit, actualiza solo citas en estado `ASIGNADA`/`CONFIRMADA`; si el UPDATE no cambia una fila, hace rollback y devuelve `false`; si cambia una, inserta la realización y hace commit. Cualquier `SQLException` causa rollback (si el rollback falla se añade como suppressed) y termina como `IllegalStateException`; try-with-resources cierra conexión y statements.

**`buscarRealizacionPorCita(id)`**: ejecuta SELECT; sin fila devuelve `Optional.empty()`, con fila devuelve la realización; SQLException produce `IllegalStateException`; los recursos se cierran.

**`ControladorRealizacionPrueba`**: constructor valida servicio no nulo. `buscarCita` y `registrarRealizacion` devuelven directamente el resultado de su método de servicio, propagando excepciones. Por ser una delegación sin decisiones observables propias, se documenta exclusión de tests unitarios.

**`RutasRealizacionPrueba`**: constructor valida controlador no nulo. Registra GET `/citas/{idCita}` y POST `/citas/{idCita}/realizacion`. GET correcto → 200; POST correcto → 201; JSON de petición no interpretable → 400; cita ausente → 404; datos inválidos/estado no realizable → 400; resto de excepciones → 500. Los casos con Javalin son integración.

### 3.2 Cliente

**`ClienteRealizacionPruebaHttp(urlServidor, http)`**: requiere URL y `HttpClient` no nulos, recorta barras finales. La construcción de URI ocurre al crear la petición, no al construir el cliente.

**`buscarCita(id)`**: exige id no nulo ni blanco; GET `/citas/{id}`; solo acepta 200; convierte JSON a `CitaPaciente`.

**`registrarRealizacion(id, datos)`**: la misma validación de id; POST `/citas/{id}/realizacion`; convierte `datos == null` a DTO con `incidencias=null`; solo acepta 201. En ambos métodos, otro estado produce `ErrorComunicacionException` (usa `error` JSON si existe); JSON vacío/no interpretable produce `ErrorComunicacionException`; `IOException` se envuelve; `InterruptedException` restaura el flag del hilo y se envuelve. Una URI inválida puede lanzar `IllegalArgumentException` durante la petición antes de `enviar`.

**`ControladorRealizarPruebaImpl(vista, cliente)`**: ambos colaboradores obligatorios. `buscarCita` valida id; si es válido lo recorta, consulta y muestra cita; `ErrorComunicacionException` limpia selección y muestra error. `registrarRealizacion` ignora reentrada; exige cita seleccionada y el mismo id en formulario; marca envío; manda incidencias; éxito actualiza cita y muestra confirmación; error de comunicación muestra su mensaje o mensaje genérico si es null; `finally` restaura estado de envío.

**`VentanaRealizarPrueba`**: `obtenerIdCita` entrega el texto; `obtenerIncidencias` devuelve `null` si vacío/blanco y texto recortado en otro caso. `mostrarCita` presenta paciente, prueba, fecha, sala y estado; deshabilita registrar si el estado es `REALIZADA`. Los callbacks ejecutan acciones conectadas. `setEnvioEnCurso(true)` deshabilita ambos botones; al terminar se habilitan según el estado de cita.

## 4. Clases de equivalencia y valores seleccionados

Las clases siguientes son disjuntas. Se enumeran por variable y método; cuando una entrada es un colaborador, sus salidas se tratan como valores del dominio del método.

### 4.1 Servicio

| Variable                                          | Clases y representantes                                                                                                                                                                                                                                                    | Tipo                                                                                                                     |
| ------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ | --- | -------------------------------------- |
| `idCita` en `buscarCita` y `registrarRealizacion` | ID-1: `null`; ID-2: cadena vacía; ID-3: cadena no vacía formada solo por espacios; ID-4: cadena no blanca. Representantes: `null`, `""`, `"   "`, `"cita-1"`. ID-4 puede identificar cita existente o inexistente, que se separa como clase del resultado del repositorio. | ID-1..3 inválidas por la condición real `null                                                                            |     | isBlank`; ID-4 válida sintácticamente. |
| Cita buscada                                      | C-1: repositorio devuelve cita; C-2: no existe.                                                                                                                                                                                                                            | Válida / ausencia con salida `CitaNoEncontradaException`.                                                                |
| `estado` de cita                                  | E-1: `ASIGNADA`; E-2: `CONFIRMADA`; E-3: `REALIZADA`.                                                                                                                                                                                                                      | E-1/E-2 elegibles; E-3 no elegible según el enum actual.                                                                 |
| `datos`/incidencias                               | I-1: DTO nulo; I-2: DTO con `incidencias=null`; I-3: incidencias `""`; I-4: solo espacios; I-5: texto no blanco.                                                                                                                                                           | El servicio no valida ni normaliza este valor. No se inventa una clase inválida funcional; se documenta su conservación. |
| Resultado del repositorio en el registro          | P-1: `true`; P-2: `false` y la cita sigue elegible; P-3: `false` y ya no existe; P-4: `false` y el estado cambió a no elegible; P-5: excepción de persistencia.                                                                                                            | Respuestas controladas por doble; salidas conforme al pseudocódigo. P-2..4 exploran la segunda consulta.                 |

### 4.2 Repositorio en memoria

| Variable                | Clases y representantes                                                                                                                 | Salida                                                                                                                                                                                                                      |
| ----------------------- | --------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `citaRealizada`         | M-1: no nula, estado `REALIZADA`, id coincidente; M-2: `null`; M-3: no nula, id distinto; M-4: no nula, estado distinto de `REALIZADA`. | M-1 entrada habitual; M-2 `NullPointerException`; M-3 `IllegalArgumentException`. Para M-4 el requisito no define si se acepta: memoria no valida este estado y MySQL sí; se documenta como duda, no como oráculo aprobado. |
| `realizacion`           | R-1: no nula, id coincidente, incidencias nulas; R-2: no nula, id coincidente, texto; R-3: `null`; R-4: no nula, id distinto.           | R-1/R-2 permitidas; R-3 `NullPointerException`; R-4 `IllegalArgumentException`.                                                                                                                                             |
| Cita persistida         | C-1: existe y `ASIGNADA`; C-2: existe y `CONFIRMADA`; C-3: existe y `REALIZADA`; C-4: no existe.                                        | C-1/C-2 guardan; C-3/C-4 devuelven `false`.                                                                                                                                                                                 |
| Realización ya asociada | D-1: no existe; D-2: ya existe.                                                                                                         | D-1 puede guardar; D-2 devuelve `false`.                                                                                                                                                                                    |

### 4.3 Repositorio MySQL

| Variable                | Clases y representantes                                                                                                                                           | Salida                                                                                         |
| ----------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| Argumentos del registro | SQL-1: cita `REALIZADA`, IDs iguales, ambos objetos no nulos; SQL-2: cita nula; SQL-3: realización nula; SQL-4: IDs distintos; SQL-5: estado cita no `REALIZADA`. | SQL-1 continúa; SQL-2/3 `NullPointerException`; SQL-4/5 `IllegalArgumentException`.            |
| Resultado UPDATE        | U-1: una fila; U-2: cero filas.                                                                                                                                   | U-1 continúa a INSERT; U-2 rollback y `false`.                                                 |
| Operación JDBC          | J-1: todas correctas; J-2: SQLException en UPDATE; J-3: SQLException en INSERT; J-4: SQLException al adquirir conexión; J-5: SQLException al buscar.              | J-1 commit/resultado normal; J-2..5 `IllegalStateException`, rollback si se abrió transacción. |
| Resultado SELECT        | Q-1: una fila; Q-2: sin filas.                                                                                                                                    | `Optional` con dato / vacío.                                                                   |

### 4.4 Cliente HTTP

| Variable             | Clases y representantes                                                                                                    | Salida                                                                                        |
| -------------------- | -------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| Id                   | HI-1: `null`; HI-2: `""`; HI-3: `"   "`; HI-4: no blanco `"cita-1"`; HI-5: no blanco con espacios exteriores `" cita-1 "`. | HI-1..3 `IllegalArgumentException`; HI-4/5 forman URI con id recortado.                       |
| Operación            | O-1: GET; O-2: POST.                                                                                                       | Método/ruta/código esperado: GET `/citas/cita-1`, 200; POST `/citas/cita-1/realizacion`, 201. |
| Clase de estado HTTP | H-1: esperado para operación; H-2: no esperado. Representantes concretos: GET 200/201; POST 201/200.                       | H-1 parsea body; H-2 `ErrorComunicacionException`.                                            |
| Body de respuesta    | B-1: JSON válido con fecha ISO válida; B-2: vacío; B-3: JSON mal formado; B-4: objeto JSON con fecha no interpretable.     | B-1 devuelve cita; B-2..4 `ErrorComunicacionException`.                                       |
| Transporte           | T-1: respuesta; T-2: `IOException`; T-3: `InterruptedException`.                                                           | T-1 procesa respuesta; T-2 envuelve; T-3 restaura interrupción y envuelve.                    |
| Error HTTP           | EH-1: JSON con `error`; EH-2: body no JSON/vacío.                                                                          | Mensaje extraído / mensaje por código HTTP, siempre excepción.                                |

### 4.5 Controlador cliente y ventana

| Unidad/variable                   | Clases y valores representantes                                                                                                         | Resultado                                                                                      |
| --------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `buscarCita`, id de vista         | B-1: null; B-2: vacío; B-3: espacios; B-4: id no blanco existente.                                                                      | B-1..3 error sin llamada; B-4 cliente llamado con `trim()`, cita visible.                      |
| `buscarCita`, cliente             | BC-1: devuelve cita; BC-2: lanza `ErrorComunicacionException`.                                                                          | BC-1 conserva selección; BC-2 limpia selección y muestra error.                                |
| `registrarRealizacion`, selección | RS-1: sin búsqueda/selección; RS-2: cita seleccionada e id coincide; RS-3: id vacío/null/distinto tras búsqueda; RS-4: envío ya activo. | RS-1/3/4 no realizan llamada; RS-2 intenta registro.                                           |
| Registro cliente                  | RC-1: devuelve cita `REALIZADA`; RC-2: error con mensaje; RC-3: error con mensaje nulo.                                                 | RC-1 éxito y cita actualizada; RC-2 error; RC-3 mensaje genérico; siempre se restablece envío. |
| Incidencias del formulario        | FI-1: null/vacío/blanco; FI-2: texto rodeado por espacios.                                                                              | Controlador remite valor de la vista; ventana traduce FI-1 a null y recorta FI-2.              |
| Ventana, cita                     | VC-1: `ASIGNADA`; VC-2: `CONFIRMADA`; VC-3: `REALIZADA`.                                                                                | VC-1/2 permiten registrar; VC-3 deshabilita.                                                   |
| Envío                             | VE-1: no activo; VE-2: activo.                                                                                                          | VE-2 deshabilita buscar y registrar; VE-1 los habilita salvo cita realizada.                   |

## 5. Valores límite

Se elige variante **ligera** solo donde hay frontera identificable; no se fuerza variante para dominios categóricos sin orden.

| Variable                                     | Límite y valores de prueba                                                                                                                                                           | Decisión                                                                                                                        |
| -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------- |
| Id `String` del servicio/controlador/cliente | La especificación no define longitud mínima o máxima. `null`, `""`, `" "` y `"cita-1"` son representantes de clases de equivalencia/conjetura, no límites de longitud.               | No aplica valores límite numéricos ni se inventa longitud.                                                                      |
| Incidencias `String`                         | No hay longitud ni formato máximo definidos. `null`, vacío, blanco y texto son representantes de clases, no fronteras de longitud.                                                   | No aplica valores límite; comprobar opcionalidad/conservación.                                                                  |
| Estado de cita                               | Enum categórico de tres estados, sin orden definido.                                                                                                                                 | No aplica variante ligera/pesada. Se cubren todos los valores existentes.                                                       |
| Resultado JDBC/factores booleanos            | `executeUpdate` tiene frontera observable de 0 frente a 1 fila: valores de prueba 0 y 1; además 2 filas para comprobar el contrato `actualizadas != 1` si se mantiene ese camino.    | Variante ligera para frontera discreta cero/una; no se inventa un máximo de filas.                                              |
| Estado HTTP esperado                         | Clases contractuales: esperado exacto o inesperado. Vecindad numérica de los códigos esperados: GET 199/200/201; POST 200/201/202.                                                   | Variante ligera alrededor del código exacto esperado; códigos de otras clases pueden añadirse como conjetura si no son vecinos. |
| Fecha en JSON                                | Formato ISO de `LocalDateTime`, sin rango funcional especificado. Caso válido `2026-11-30T10:00:00`; fecha imposible o formato inválido pertenece a conjetura, no a límite de rango. | No se inventan fechas mínimas/máximas.                                                                                          |

## 6. Conjetura de errores

| Riesgo y caso de entrada                 | Unidad                                       | Resultado esperado                                                                                                  |
| ---------------------------------------- | -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------- |
| Id `null`, vacío y espacios              | Servicio, cliente HTTP y controlador cliente | Excepción/aviso definido por cada unidad; ninguna llamada ni éxito.                                                 |
| Cita no encontrada                       | Servicio y rutas                             | `CitaNoEncontradaException` / HTTP 404.                                                                             |
| Cita con estado no elegible              | Servicio, memoria y rutas                    | `EstadoCitaNoRealizableException` / `false` en memoria / HTTP 400.                                                  |
| Doble envío/realización duplicada        | Memoria y controlador cliente                | No se crea un segundo registro; la reentrada no produce segundo POST.                                               |
| Persistencia false o SQL exception       | Servicio, JDBC, rutas                        | No se confirma éxito; excepción/rollback/HTTP 500 según capa.                                                       |
| JSON vacío, mal formado o fecha inválida | Cliente HTTP; JSON POST mal formado en rutas | `ErrorComunicacionException` / HTTP 400.                                                                            |
| IOException e InterruptedException       | Cliente HTTP                                 | Excepción de comunicación; conservar flag de interrupción en el segundo caso.                                       |
| Error HTTP con JSON/no JSON              | Cliente HTTP                                 | Mensaje del servidor cuando está disponible; si no, código HTTP; nunca cita exitosa.                                |
| Incidencias nulas, vacías o espacios     | Servicio, HTTP y ventana                     | Se conservan en cliente/servidor salvo la normalización explícita de la ventana; no se presupone rechazo funcional. |

## 7. Decisiones y coberturas

### 7.1 Validación de id en servidor y controlador cliente

Expresión real: `id == null || id.isBlank()`. A=`id == null`; B=`id.isBlank()` (B solo se evalúa si A es falsa). Salida de decisión: inválido.

| Caso               |   A |           B | Decisión | Cobertura                         |
| ------------------ | --: | ----------: | -------: | --------------------------------- |
| S-EU-05 `null`     |   V | No evaluada | Inválido | A verdadera y decisión verdadera  |
| S-EU-06 `""`       |   F |           V | Inválido | B verdadera                       |
| S-EU-07 `"   "`    |   F |           V | Inválido | Representante adicional de blanco |
| S-EU-01 `"cita-1"` |   F |           F |   Válido | A/B falsas y decisión falsa       |

Se cubren decisiones y condiciones (DCC) con S-EU-05/06/01. No se afirma MC/DC: por el cortocircuito no existe valor de B para `id == null`; no se puede demostrar independencia de A fijando B en una pareja alcanzable.

### 7.2 Elegibilidad de estado en el servicio

Expresión real: `estado == ASIGNADA || estado == CONFIRMADA`. A=`ASIGNADA`; B=`CONFIRMADA`; decisión elegible.

| Estado                |   A |   B |                                       Elegible | Caso         |
| --------------------- | --: | --: | ---------------------------------------------: | ------------ |
| `ASIGNADA`            |   V |   F |                                              V | S-EU-01      |
| `CONFIRMADA`          |   F |   V |                                              V | S-EU-02      |
| `REALIZADA`           |   F |   F |                                              F | S-EU-09      |
| combinación A=V y B=V |   — |   — | Imposible: un enum no puede ser dos constantes | No se genera |

Las tres filas alcanzables cubren decisiones, condiciones y DCC. También demuestran MC/DC: S-EU-01 frente a S-EU-09 aísla A; S-EU-02 frente a S-EU-09 aísla B, manteniendo la otra falsa.

### 7.3 Repositorio en memoria

Expresión real: `encontrada.isEmpty() || !permiteRealizacion(estado) || realizaciones.containsKey(id)`. A=ausencia; B=estado no elegible; C=ya existe realización; decisión=rechazar.

|   A |           B |           C |                                             Rechaza | Estado de alcanzabilidad                                                               |
| --: | ----------: | ----------: | --------------------------------------------------: | -------------------------------------------------------------------------------------- |
|   V | No evaluada | No evaluada |                                                   V | RM-CJ-01: cita ausente                                                                 |
|   F |           V | No evaluada |                                                   V | RM-CJ-02/03: cita no elegible; también es el estado tras registrar por esta API        |
|   F |           F |           F |                                                   F | RM-EU-01: cita elegible, sin registro                                                  |
|   F |           F |           V | No alcanzable por las operaciones públicas actuales | Para que el mapa contenga registro, este mismo repositorio pone la cita en `REALIZADA` |

Se cubren decisión verdadera/falsa y los valores alcanzables de A/B. C solo se evalúa falsa en el estado alcanzable elegible/no registrado; su valor verdadero queda enmascarado por B en el duplicado normal. No se afirma cobertura completa de condiciones, MCC ni MC/DC: no se fuerza un estado imposible para declarar independencia. El caso duplicado comprueba el rechazo observable, pero no demuestra que la tercera condición sea la causa.

### 7.4 Validación de id coincidente en `ControladorRealizarPruebaImpl`

Expresión real: `idFormulario == null || !citaSeleccionada.id().equals(idFormulario.trim())`. A=`idFormulario == null`; B=`id no coincide` (B solo se evalúa cuando A es falsa). Salida: impedir POST e invalidar selección.

| Caso                      |   A |           B | Decisión |
| ------------------------- | --: | ----------: | -------: |
| CC-CJ-08, formulario null |   V | No evaluada | Rechazar |
| CC-CJ-02, id distinto     |   F |           V | Rechazar |
| CC-EU-02, id igual        |   F |           F | Permitir |

Estas filas dan decisiones y condiciones (DCC). No se afirma MC/DC por el cortocircuito y la ausencia de B cuando A es verdadera.

### 7.5 Respuesta HTTP del cliente

Expresión real: `peticion.method().equals("GET") ? 200 : 201`; la decisión selecciona el código esperado. GET→200 y POST→201 son las dos ramas; se prueban ambas. No es una condición booleana compuesta ni procede una tabla MC/DC. La condición de aceptación del estado es igualdad exacta del código esperado; el par esperado/inesperado se prueba por operación.

## 8. Estrategia de combinación y modelos

Se usa **each use** para valores categóricos con pocos niveles y caminos de cada clase. Se usa **pairwise** para las interacciones con tres factores del servicio y del cliente HTTP. Las restricciones del modelo son explícitas; una combinación no aplicable no cuenta como cubierta.

### 8.1 Servicio (`CdU20-SR`)

Factores: estado inicial (`ASIGNADA`, `CONFIRMADA`, `REALIZADA`), incidencias (`NULA`, `TEXTO`) y respuesta simulada del repositorio (`EXITO`, `FALSE_ELEGIBLE`, `FALSE_AUSENTE`, `FALSE_ESTADO`, `EXCEPCION`, `NO_INVOCADO`). Restricción: `REALIZADA` implica `NO_INVOCADO`; `ASIGNADA`/`CONFIRMADA` implican cualquiera de las cinco respuestas invocadas. La existencia inicial, ids nulos/blancos y la ausencia inicial se prueban aparte porque enmascaran los otros factores.

La semilla `CdU20-SR.semilla.txt` tiene 17 filas. Verificación de pares: para cada estado elegible aparecen ambas incidencias con cada uno de los cinco resultados invocados; para `REALIZADA` aparecen ambas incidencias con `NO_INVOCADO`. Por tanto quedan cubiertos estado×incidencias, estado×resultado e incidencias×resultado para todos los pares permitidos. La prueba no interpreta el producto completo como válido.

En las dos combinaciones con estado `REALIZADA`, el servicio rechaza antes de leer las incidencias; son entradas válidas como pares del modelo, pero ese factor queda enmascarado en esa rama. La lectura y conservación de incidencias se observa en los casos con estados elegibles.

### 8.2 Cliente HTTP (`CdU20-CH`)

Factores: operación (`GET`, `POST`), clase de status (`ESPERADO`, `NO_ESPERADO`) y body (`VALIDO`, `VACIO`, `MALFORMADO`, `FECHA_INVALIDA`). No hay combinaciones imposibles: status esperado se traduce a 200 para GET y 201 para POST; no esperado a 201 para GET y 200 para POST. La semilla tiene ocho filas y cubre los 2×2 pares de operación×status, los 2×4 pares operación×body y los 2×4 pares status×body. IOException/interrupción son casos de error guessing separados, no respuestas HTTP de PICT.

## 9. Casos de prueba

Los IDs son individuales y estables para que cada fila tenga un oráculo concreto. `Cita válida` significa cita `cita-1`, paciente `12345678A`, prueba `RM`, fecha `2026-11-30T10:00`, sala `Sala 1`. Salvo indicación, base limpia antes del caso.

### 9.1 Servicio

| ID      | Técnica          | Entradas y precondición                                                          | Oráculo                              | Postcondición                                                                     |
| ------- | ---------------- | -------------------------------------------------------------------------------- | ------------------------------------ | --------------------------------------------------------------------------------- |
| S-CT-01 | Clases inválidas | Construir servicio con repositorio null                                          | `NullPointerException`               | Objeto no construido                                                              |
| S-EU-01 | Each use         | Cita `ASIGNADA`; id `cita-1`; datos null                                         | Devuelve cita `REALIZADA`            | Repositorio contiene cita `REALIZADA` y realización id `cita-1`, incidencias null |
| S-EU-02 | Each use         | Cita `CONFIRMADA`; incidencias `"Retraso"`                                       | Devuelve cita `REALIZADA`            | Realización asociada y texto conservado                                           |
| S-EU-03 | Each use         | `buscarCita("cita-1")`, cita existente                                           | Devuelve cita igual a la almacenada  | Sin mutación                                                                      |
| S-EU-04 | Clases inválidas | `buscarCita("no-existe")`                                                        | `CitaNoEncontradaException`          | Sin nueva cita ni realización                                                     |
| S-BU-01 | Clases inválidas | `buscarCita(null)`                                                               | `DatosRealizacionInvalidosException` | Repositorio no consultado                                                         |
| S-BU-02 | Clases inválidas | `buscarCita("")`                                                                 | `DatosRealizacionInvalidosException` | Repositorio no consultado                                                         |
| S-BU-03 | Clases inválidas | `buscarCita("   ")`                                                              | `DatosRealizacionInvalidosException` | Repositorio no consultado                                                         |
| S-EU-05 | Clases inválidas | registrar con id `null`                                                          | `DatosRealizacionInvalidosException` | No consulta/actualiza repositorio                                                 |
| S-EU-06 | Clases inválidas | registrar con id `""`                                                            | `DatosRealizacionInvalidosException` | Sin persistencia                                                                  |
| S-EU-07 | Clases inválidas | registrar con id `"   "`                                                         | `DatosRealizacionInvalidosException` | Sin persistencia                                                                  |
| S-EU-08 | Clases inválidas | id válido pero cita ausente                                                      | `CitaNoEncontradaException`          | Sin realización                                                                   |
| S-EU-09 | Clases inválidas | Cita `REALIZADA`                                                                 | `EstadoCitaNoRealizableException`    | Sin segundo registro                                                              |
| S-EU-10 | Error guessing   | Estado elegible; repositorio devuelve false y segunda búsqueda sigue elegible    | `IllegalStateException`              | No se devuelve cita como éxito                                                    |
| S-EU-11 | Error guessing   | Estado elegible; repositorio devuelve false y segunda búsqueda no encuentra cita | `CitaNoEncontradaException`          | No se devuelve éxito                                                              |
| S-EU-12 | Error guessing   | Estado elegible; false y segunda búsqueda devuelve `REALIZADA`                   | `EstadoCitaNoRealizableException`    | No se confirma registro en la respuesta                                           |
| S-EU-13 | Error guessing   | Estado elegible; `registrarRealizacion` lanza `IllegalStateException`            | Excepción propagada                  | No se devuelve cita como éxito                                                    |
| S-EU-14 | Each use         | Cita ASIGNADA; `DatosRealizacionPrueba("")`; repositorio guarda                  | Devuelve cita REALIZADA              | Incidencia vacía se conserva como cadena vacía; no se transforma en null          |
| S-EU-15 | Each use         | Cita CONFIRMADA; incidencias `"   "`; repositorio guarda                         | Devuelve cita REALIZADA              | Espacios se conservan; el servicio no aplica `trim` ni rechazo                    |

Cada fila pairwise es un caso individual. Para el `false` del repositorio, el doble devuelve para la segunda búsqueda: cita elegible en `FALSE_ELEGIBLE`, empty en `FALSE_AUSENTE` y `REALIZADA` en `FALSE_ESTADO`.

| ID       | Técnica  | Entradas concretas y precondición                                                | Oráculo                           | Postcondición                                     |
| -------- | -------- | -------------------------------------------------------------------------------- | --------------------------------- | ------------------------------------------------- |
| SR-PW-01 | Pairwise | `cita-1`, ASIGNADA, incidencias null, persistencia true                          | Devuelve cita REALIZADA           | Una llamada de registro; respuesta asociada al id |
| SR-PW-02 | Pairwise | `cita-1`, ASIGNADA, `Retraso`, persistencia false; segunda búsqueda elegible     | `IllegalStateException`           | Sin éxito devuelto                                |
| SR-PW-03 | Pairwise | `cita-1`, ASIGNADA, incidencias null, persistencia false; segunda búsqueda empty | `CitaNoEncontradaException`       | Sin éxito devuelto                                |
| SR-PW-04 | Pairwise | `cita-1`, ASIGNADA, `Retraso`, persistencia false; segunda búsqueda REALIZADA    | `EstadoCitaNoRealizableException` | Sin éxito devuelto                                |
| SR-PW-05 | Pairwise | `cita-1`, ASIGNADA, incidencias null, registro lanza `IllegalStateException`     | Propaga `IllegalStateException`   | Sin cita de éxito                                 |
| SR-PW-06 | Pairwise | `cita-1`, ASIGNADA, `Retraso`, persistencia true                                 | Devuelve cita REALIZADA           | Incidencia remitida tal cual                      |
| SR-PW-07 | Pairwise | `cita-1`, ASIGNADA, incidencias null, false; segunda búsqueda elegible           | `IllegalStateException`           | Sin éxito devuelto                                |
| SR-PW-08 | Pairwise | `cita-1`, ASIGNADA, `Retraso`, false; segunda búsqueda empty                     | `CitaNoEncontradaException`       | Sin éxito devuelto                                |
| SR-PW-09 | Pairwise | `cita-1`, ASIGNADA, incidencias null, false; segunda búsqueda REALIZADA          | `EstadoCitaNoRealizableException` | Sin éxito devuelto                                |
| SR-PW-10 | Pairwise | `cita-1`, ASIGNADA, `Retraso`, registro lanza `IllegalStateException`            | Propaga `IllegalStateException`   | Sin cita de éxito                                 |
| SR-PW-11 | Pairwise | `cita-1`, CONFIRMADA, `Retraso`, persistencia true                               | Devuelve cita REALIZADA           | Incidencia remitida tal cual                      |
| SR-PW-12 | Pairwise | `cita-1`, CONFIRMADA, incidencias null, false; segunda búsqueda elegible         | `IllegalStateException`           | Sin éxito devuelto                                |
| SR-PW-13 | Pairwise | `cita-1`, CONFIRMADA, `Retraso`, false; segunda búsqueda empty                   | `CitaNoEncontradaException`       | Sin éxito devuelto                                |
| SR-PW-14 | Pairwise | `cita-1`, CONFIRMADA, incidencias null, false; segunda búsqueda REALIZADA        | `EstadoCitaNoRealizableException` | Sin éxito devuelto                                |
| SR-PW-15 | Pairwise | `cita-1`, CONFIRMADA, `Retraso`, registro lanza `IllegalStateException`          | Propaga `IllegalStateException`   | Sin cita de éxito                                 |
| SR-PW-16 | Pairwise | `cita-1`, REALIZADA, incidencias null; repositorio no invocado                   | `EstadoCitaNoRealizableException` | Sin nuevo registro                                |
| SR-PW-17 | Pairwise | `cita-1`, REALIZADA, `Retraso`; repositorio no invocado                          | `EstadoCitaNoRealizableException` | Sin nuevo registro                                |

### 9.2 Repositorio en memoria

| ID       | Técnica        | Entradas y precondición                                                     | Oráculo                    | Postcondición                                                             |
| -------- | -------------- | --------------------------------------------------------------------------- | -------------------------- | ------------------------------------------------------------------------- |
| RM-EU-01 | Each use       | Cita almacenada ASIGNADA; citaRealizada REALIZADA misma id; incidencia null | `true`                     | Cita recuperada REALIZADA; búsqueda de realización devuelve registro null |
| RM-EU-02 | Each use       | Igual con estado inicial CONFIRMADA e incidencia `"Retraso"`                | `true`                     | Cita y realización asociadas; incidencia exacta                           |
| RM-EU-03 | Each use       | Consultar id con realización existente                                      | `Optional` con registro    | Contiene id e incidencia previamente guardados                            |
| RM-EU-04 | Each use       | Consultar id sin realización                                                | `Optional.empty()`         | Estado sin cambios                                                        |
| RM-CJ-01 | Error guessing | Cita realizada de id `desconocida`, sin cita original                       | `false`                    | No hay cita ni registro nuevos                                            |
| RM-CJ-02 | Error guessing | Cita original REALIZADA, sin registro en mapa                               | `false`                    | Cita permanece sin nueva realización                                      |
| RM-CJ-03 | Error guessing | Registrar por segunda vez una cita ya realizada                             | `false`                    | Primer registro no se reemplaza                                           |
| RM-CJ-04 | Error guessing | `citaRealizada=null`                                                        | `NullPointerException`     | Sin mutación                                                              |
| RM-CJ-05 | Error guessing | `realizacion=null`                                                          | `NullPointerException`     | Sin mutación                                                              |
| RM-CJ-06 | Error guessing | Id de citaRealizada distinto de id de realización                           | `IllegalArgumentException` | Sin mutación                                                              |

### 9.3 Repositorio MySQL (dobles JDBC)

| ID        | Técnica          | Entradas y precondición                                | Oráculo                                                | Postcondición                            |
| --------- | ---------------- | ------------------------------------------------------ | ------------------------------------------------------ | ---------------------------------------- |
| SQL-CT-01 | Clases inválidas | Constructor con `DataSource=null`                      | `NullPointerException`                                 | No se abre conexión                      |
| SQL-EU-01 | Each use         | UPDATE=1, INSERT=1                                     | `true`; autocommit false; parámetros esperados; commit | Statements y conexión cerrados           |
| SQL-EU-02 | Each use         | SELECT devuelve fila id `cita-1`, incidencia `Retraso` | `Optional` con realización                             | ResultSet, statement y conexión cerrados |
| SQL-EU-03 | Each use         | SELECT sin fila                                        | `Optional.empty()`                                     | Recursos cerrados                        |
| SQL-CJ-01 | Error guessing   | UPDATE=0                                               | `false`; rollback; no INSERT ni commit                 | Transacción revertida                    |
| SQL-CJ-02 | Error guessing   | SQLException en UPDATE                                 | `IllegalStateException`; rollback                      | No commit; conexión liberada             |
| SQL-CJ-03 | Error guessing   | UPDATE=1, SQLException en INSERT                       | `IllegalStateException`; rollback                      | No commit; conexión liberada             |
| SQL-CJ-04 | Error guessing   | SQLException al obtener conexión                       | `IllegalStateException`                                | Sin statement/commit                     |
| SQL-CJ-05 | Error guessing   | SQLException durante SELECT                            | `IllegalStateException`                                | Recursos cerrados                        |
| SQL-CJ-06 | Clases inválidas | cita null                                              | `NullPointerException`                                 | No se abre conexión                      |
| SQL-CJ-07 | Clases inválidas | realización null                                       | `NullPointerException`                                 | No se abre conexión                      |
| SQL-CJ-08 | Clases inválidas | ids incompatibles                                      | `IllegalArgumentException`                             | No se abre conexión                      |
| SQL-CJ-09 | Clases inválidas | cita con estado distinto de REALIZADA                  | `IllegalArgumentException`                             | No se abre conexión                      |

### 9.4 Controlador servidor excluido

No se propone caso unitario: `CP.buscarCita` y `CP.registrarRealizacion` son delegaciones de una línea al servicio. Constructor solo aplica `requireNonNull`, sin comportamiento de CdU. La integración vía rutas se prueba aparte y el servicio tiene su propia unidad. Esta exclusión evita duplicar el mismo oráculo sin aportar cobertura de lógica adicional.

### 9.5 Rutas HTTP (integración)

| ID       | Técnica                     | Entradas y precondición                                                     | Oráculo                                       | Postcondición                        |
| -------- | --------------------------- | --------------------------------------------------------------------------- | --------------------------------------------- | ------------------------------------ |
| RT-CT-01 | Clases inválidas            | Construir rutas con controlador null                                        | `NullPointerException`                        | Objeto no construido                 |
| RT-EU-01 | Integración HTTP / each use | GET `/citas/cita-1`, existe cita                                            | 200 y JSON de cita con id y estado originales | Repositorio no cambia                |
| RT-EU-02 | Integración HTTP / each use | POST ruta de realización, JSON `{"incidencias":"Retraso"}`, estado ASIGNADA | 201 y JSON de cita REALIZADA                  | Cita y realización persistidas       |
| RT-CJ-01 | Integración HTTP            | GET cita inexistente                                                        | 404 y error JSON                              | Sin cambio de datos                  |
| RT-CJ-02 | Integración HTTP            | POST body `{`                                                               | 400                                           | Cita sigue ASIGNADA; sin realización |
| RT-CJ-03 | Integración HTTP            | POST cita REALIZADA                                                         | 400                                           | Sin segundo registro                 |
| RT-CJ-04 | Integración HTTP            | POST cita inexistente con JSON válido                                       | 404                                           | Sin realización                      |
| RT-CJ-05 | Integración HTTP            | POST; persistencia lanza excepción                                          | 500 y mensaje genérico                        | No se presenta éxito                 |

### 9.6 Cliente HTTP aislado e integración

**Unitarias con `HttpClientFalso`:**

| ID        | Técnica                | Entradas y precondición                                     | Oráculo                                               | Postcondición                                              |
| --------- | ---------------------- | ----------------------------------------------------------- | ----------------------------------------------------- | ---------------------------------------------------------- |
| CH-CT-01  | Clases inválidas       | Constructor URL null y HttpClient falso                     | `NullPointerException`                                | No se construye cliente                                    |
| CH-CT-02  | Clases inválidas       | URL válida y HttpClient null                                | `NullPointerException`                                | No se construye cliente                                    |
| CH-EU-01  | Each use               | GET `cita-1`; HTTP 200; JSON válido con fecha válida        | `CitaPaciente`; GET y URI `/citas/cita-1`             | Una petición; sin red                                      |
| CH-EU-02  | Each use               | POST `cita-1`; HTTP 201; incidencias `Retraso`; JSON válido | Cita REALIZADA; POST ruta correcta                    | Body JSON incluye exactamente DTO esperado; una petición   |
| CH-EU-03  | Each use               | POST DTO null; HTTP 201                                     | Cita válida                                           | JSON enviado representa incidencia null                    |
| CH-CJ-01  | Error guessing         | GET id null                                                 | `IllegalArgumentException`                            | `HttpClientFalso` sin peticiones                           |
| CH-CJ-02  | Error guessing         | GET id vacío                                                | `IllegalArgumentException`                            | Sin petición                                               |
| CH-CJ-03  | Error guessing         | POST id solo espacios                                       | `IllegalArgumentException`                            | Sin petición                                               |
| CH-CJ-04  | Valores seleccionados  | GET id `" cita-1 "`, HTTP 200                               | Cita válida                                           | URI contiene id recortado                                  |
| CH-CJ-05  | Error guessing         | HTTP no esperado con `{"error":"No existe"}`                | `ErrorComunicacionException`, mensaje `No existe`     | No se devuelve cita                                        |
| CH-CJ-06  | Error guessing         | HTTP no esperado con body no JSON                           | `ErrorComunicacionException`, mensaje contiene código | No se devuelve cita                                        |
| CH-CJ-07  | Error guessing         | HTTP esperado, body vacío                                   | `ErrorComunicacionException`                          | No se devuelve cita                                        |
| CH-CJ-08  | Error guessing         | HTTP esperado, body `no-json`                               | `ErrorComunicacionException`                          | No se devuelve cita                                        |
| CH-CJ-09  | Error guessing         | HTTP esperado, JSON con `fechaHora` mal formada/imposible   | `ErrorComunicacionException`                          | No se devuelve cita                                        |
| CH-CJ-10  | Error guessing         | `HttpClientFalso` lanza `IOException`                       | `ErrorComunicacionException` con causa                | Una petición capturada                                     |
| CH-CJ-11  | Error guessing         | `HttpClientFalso` lanza `InterruptedException`              | `ErrorComunicacionException` con causa                | Flag de interrupción restaurado y limpiado en `@AfterEach` |
| CH-CJ-12  | Error guessing         | URL no válida para `URI.create` al construir petición       | `IllegalArgumentException` observable antes de enviar | Sin petición; documentar que no se envuelve por `enviar`   |
| CH-LIM-01 | Valores límite ligeros | GET; HTTP 199; body JSON válido                             | `ErrorComunicacionException` por estado inesperado    | No hay cita devuelta                                       |
| CH-LIM-02 | Valores límite ligeros | POST; HTTP 202; body JSON válido                            | `ErrorComunicacionException` por estado inesperado    | No hay cita devuelta                                       |

Cada fila pairwise es un caso individual. El id es `cita-1`; NO_ESPERADO se representa con 201 en GET y 200 en POST.

| ID       | Técnica  | Entradas concretas y precondición               | Oráculo                                                                 | Postcondición                           |
| -------- | -------- | ----------------------------------------------- | ----------------------------------------------------------------------- | --------------------------------------- |
| CH-PW-01 | Pairwise | GET; HTTP 200; JSON válido con fecha ISO válida | Devuelve `CitaPaciente`                                                 | Petición GET a `/citas/cita-1`          |
| CH-PW-02 | Pairwise | GET; HTTP 201; body vacío                       | `ErrorComunicacionException` por estado inesperado                      | No hay cita devuelta                    |
| CH-PW-03 | Pairwise | GET; HTTP 200; body `no-json`                   | `ErrorComunicacionException` al interpretar                             | No hay cita devuelta                    |
| CH-PW-04 | Pairwise | GET; HTTP 201; JSON con fecha inválida          | `ErrorComunicacionException` por HTTP (status se valida antes del JSON) | No hay cita devuelta                    |
| CH-PW-05 | Pairwise | POST; HTTP 201; body vacío                      | `ErrorComunicacionException` al interpretar                             | No hay cita devuelta; una petición POST |
| CH-PW-06 | Pairwise | POST; HTTP 200; JSON válido                     | `ErrorComunicacionException` por estado inesperado                      | No hay cita devuelta                    |
| CH-PW-07 | Pairwise | POST; HTTP 201; JSON con fecha inválida         | `ErrorComunicacionException` al interpretar                             | No hay cita devuelta                    |
| CH-PW-08 | Pairwise | POST; HTTP 200; body `no-json`                  | `ErrorComunicacionException` por estado inesperado                      | No hay cita devuelta                    |

**Integración HTTP a conservar:** casos actuales GET 200 y POST 201 contra servidor local, para verificar transporte y contrato real; añadir/retener respuestas 404 y JSON mal formado si ya están en el CSV. Etiquetar `IT-CH-*`, sin computarlos como unitarios. Su precondición es servidor local efímero; el oráculo verifica petición, método, ruta, status y campos JSON.

### 9.7 Controlador cliente

| ID       | Técnica          | Entradas y precondición                                  | Oráculo                                                  | Postcondición                                |
| -------- | ---------------- | -------------------------------------------------------- | -------------------------------------------------------- | -------------------------------------------- |
| CC-CT-01 | Clases inválidas | Constructor vista null y cliente falso                   | `NullPointerException`                                   | Objeto no construido                         |
| CC-CT-02 | Clases inválidas | Constructor vista falsa y cliente null                   | `NullPointerException`                                   | Objeto no construido                         |
| CC-EU-01 | Each use         | Buscar con `" cita-1 "`; cliente devuelve cita           | Cliente recibe `cita-1`; vista muestra cita              | Selección guardada                           |
| CC-EU-02 | Each use         | Cita buscada; incidencias `Retraso`; POST correcto       | Cliente recibe id y DTO; vista muestra REALIZADA y éxito | Envío termina desactivado                    |
| CC-EU-03 | Each use         | Buscar id null                                           | Mensaje “Indique…”                                       | Sin llamada al cliente                       |
| CC-EU-04 | Each use         | Buscar id vacío                                          | Mensaje “Indique…”                                       | Sin llamada                                  |
| CC-EU-05 | Each use         | Buscar id blanco                                         | Mensaje “Indique…”                                       | Sin llamada                                  |
| CC-CJ-01 | Error guessing   | Registro sin buscar cita                                 | Mensaje “Busque…”                                        | Sin POST                                     |
| CC-CJ-02 | Error guessing   | Buscar; después cambiar id del formulario                | Mensaje “Vuelva a buscar…”                               | Selección invalidada; sin POST               |
| CC-CJ-03 | Error guessing   | Buscar falla con error comunicación; después registrar   | Error visible; búsqueda fallida no deja selección        | Sin POST                                     |
| CC-CJ-04 | Error guessing   | Buscar correcto; registrar y cliente falla con mensaje   | Error visible; sin éxito                                 | `setEnvioEnCurso(false)` ejecutado           |
| CC-CJ-05 | Error guessing   | Cliente falla con mensaje null                           | Mensaje genérico sin éxito                               | Bandera restablecida                         |
| CC-CJ-06 | Error guessing   | Durante POST se invoca reentrante `registrarRealizacion` | Un POST                                                  | Bandera final false                          |
| CC-CJ-07 | Each use         | Cita buscada; incidencias null                           | DTO remitido con incidencias null; éxito                 | Cita devuelta por cliente queda seleccionada |
| CC-CJ-08 | Error guessing   | Cita buscada; el id del formulario pasa a null           | Muestra “Vuelva a buscar…”                               | Selección invalidada; no se llama al cliente |

### 9.8 Ventana JavaFX

| ID       | Técnica  | Entradas y precondición                                       | Oráculo                                                                               | Postcondición                                           |
| -------- | -------- | ------------------------------------------------------------- | ------------------------------------------------------------------------------------- | ------------------------------------------------------- |
| VW-EU-01 | Each use | Campo id `" cita-1 "`                                         | `obtenerIdCita()` devuelve el texto, sin recortar                                     | Sin otros cambios                                       |
| VW-EU-02 | Each use | Área incidencias vacía                                        | `obtenerIncidencias()` devuelve null                                                  | Sin otros cambios                                       |
| VW-EU-03 | Each use | Área incidencias solo espacios                                | Devuelve null                                                                         | Sin otros cambios                                       |
| VW-EU-04 | Each use | Área `" Retraso "`                                            | Devuelve `"Retraso"`                                                                  | Sin otros cambios                                       |
| VW-EU-05 | Each use | Mostrar cita ASIGNADA                                         | Registrar habilitado; datos visibles contienen paciente, prueba, fecha, sala y estado | `citaRealizada=false`                                   |
| VW-EU-06 | Each use | Mostrar cita CONFIRMADA                                       | Registrar habilitado                                                                  | Estado mostrado confirmado                              |
| VW-EU-07 | Each use | Mostrar cita REALIZADA                                        | Registrar deshabilitado                                                               | Evita nuevo registro desde vista                        |
| VW-EU-08 | Each use | Conectar ambos callbacks y disparar ambos botones habilitados | Cada callback se ejecuta una vez                                                      | Sin llamada remota propia                               |
| VW-EU-09 | Each use | Estado normal; `setEnvioEnCurso(true)`                        | Buscar y registrar deshabilitados                                                     | Al pasar false, ambos se habilitan si cita no realizada |
| VW-EU-10 | Each use | Mostrar realizada; activar y finalizar envío                  | Ambos deshabilitados durante envío; registrar sigue deshabilitado al terminar         | Estado realizado preservado                             |
| VW-EU-11 | Each use | `mostrarExito("Registrada")`                                  | Label de mensaje contiene `Registrada`                                                | Mensaje visible                                         |
| VW-EU-12 | Each use | `mostrarError("Fallo")`                                       | Label de mensaje contiene `Fallo`                                                     | Mensaje visible                                         |

## 10. Dudas y límites de especificación

1. La especificación funcional no define límites ni formato para incidencias; por eso se prueban como texto opcional sin inventar longitud o validación.
2. No define tratamiento clínico adicional ni autoriza registrar imágenes/informes; fuera de este diseño.
3. La elegibilidad futura de `REPROGRAMADA` no se incluye: no existe ese valor en `EstadoCita` actual ni se añade por anticipado.
4. En la segunda lectura después de un `false` del repositorio, los resultados se especifican por el propio algoritmo actual; verificar que esos escenarios representan carreras que el equipo quiere conservar antes de implementar los casos correspondientes.
5. El cliente captura `IllegalArgumentException` durante la interpretación JSON como error de respuesta; la URI inválida se produce antes del método que la captura. El diseño refleja ambos comportamientos observados, no propone cambiarlos.
6. `CitaRepositorioEnMemoria.registrarRealizacion` no comprueba que `citaRealizada` tenga estado `REALIZADA`; `CitaRepositorioMySql.registrarRealizacion` sí lo exige. Falta decidir si el contrato común debe rechazar ese argumento en ambos repositorios. No se fija oráculo para este caso hasta esa decisión.
