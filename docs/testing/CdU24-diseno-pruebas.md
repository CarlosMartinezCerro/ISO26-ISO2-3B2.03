# CdU24 · Dar de baja paciente: diseño de las pruebas

## Alcance y criterio

Diseño de pruebas conforme a las técnicas de T.4 indicadas en `TESTING.md`, tomando
como referencia la estructura de CdU22. La baja se realiza físicamente por DNI; el
DNI se recorta y se normaliza a mayúsculas en el servicio. No se valida su formato:
un identificador no vacío que no exista produce «no encontrado».

Se probarán estas unidades:

| Código | Clase / operación | Módulo |
|---|---|---|
| SV | `ServicioPacientesImpl.darDeBaja` | servidor |
| ME | `PacienteRepositorioEnMemoria.eliminar` | servidor |
| MY | `PacienteRepositorioMySql.eliminar` y constructor con `DataSource` | servidor |
| CS | `ControladorPacientes.darDeBaja` y constructor | servidor |
| RP | `DELETE /pacientes/{dni}` registrado por `RutasPacientes` | servidor, integración HTTP |
| CH | `ClientePacientesHttp.darDeBaja` y constructor con dependencias | cliente |
| CB | `ControladorBajaPacienteImpl.buscar`, `darDeBaja` y constructor | cliente |
| WV | operaciones observables de `VentanaBajaPaciente` | cliente, JavaFX |

Las interfaces (`ServicioPacientes`, `PacienteRepositorio`, `ClientePacientes`,
`ControladorBajaPaciente`, `VistaBajaPaciente`) no contienen lógica propia: se
verifica su contrato a través de las implementaciones. `ResultadoBaja` es un record
de dos campos y no requiere pruebas de acceso triviales. `AplicacionCliente` se
limita al cableado de la ventana y queda fuera de las pruebas unitarias.

La búsqueda previa es CdU23: `ControladorBajaPacienteImpl` usa
`ClienteModificacionPacientes.consultar`. Se simulará esa interfaz; no se repetirá
la prueba del GET ya existente. La ruta DELETE se prueba con el servidor local de
pruebas, siguiendo el patrón existente de `RutasPacientesTest`.

### Notación

`EU`: each use; `PW`: pairwise; `DC`: cobertura de decisiones; `MC`: MC/DC;
`PF`: conjetura de error. Una postcondición de «sin cambios» incluye que el
paciente siga almacenado o mostrado cuando se rechaza la operación. Los IDs que
aparecen en varias técnicas identifican el mismo caso y no duplican su oráculo.

## 1. Variables, clases de equivalencia y límites

### SV · servicio

| Variable | Clases de equivalencia | Valores representativos y límites |
|---|---|---|
| DNI | D1 válido existente; D2 existente con espacios/minúsculas; D3 no existente; D4 nulo; D5 vacío/blanco; D6 no vacío con formato atípico | D1 `12345678Z`; D2 ` 12345678z `; D3 `87654321X`; D4 `null`; D5 `""` / `"   "`; D6 `"X"`. Límite ligero: 0, 1 y 9 caracteres, espacios periféricos. |
| Estado del repositorio | R1 búsqueda presente y borrado verdadero; R2 búsqueda ausente; R3 búsqueda presente y borrado falso; R4 borrado impedido por datos asociados; R5 fallo de persistencia | R1 retorna el mismo paciente y `true`; R3 sirve para la carrera entre búsqueda y borrado; R4/R5 lanzan sus excepciones públicas. |

### ME y MY · repositorios

| Variable | Clases de equivalencia | Valores representativos y límites |
|---|---|---|
| DNI | D1 clave presente; D2 clave ausente; D3 nulo | `12345678Z`, otro DNI, `null`. Límite ligero: cadena vacía y un carácter; los repositorios no validan formato. |
| Estado de almacenamiento (ME) | M1 mapa vacío; M2 mapa con la clave; M3 mapa sin esa clave | Antes/después se comprueba presencia y ausencia. |
| Resultado/error SQL (MY) | Q1 `executeUpdate` devuelve >0; Q2 devuelve 0; Q3 `SQLIntegrityConstraintViolationException`; Q4 otra `SQLException` | Límite de filas: 0 frente a 1. El caso de varias filas no es esperable con DNI como clave única. |
| `DataSource` (MY) | DS1 válido; DS2 nulo | DS2 debe producir `NullPointerException` al construir. |

### CS · controlador del servidor

| Variable | Clases de equivalencia | Valores representativos |
|---|---|---|
| Resultado del servicio | S1 paciente; S2 `DatosInvalidosException`; S3 `PacienteNoEncontradoException`; S4 `PacienteConDatosAsociadosException`; S5 `IllegalStateException` | Un caso por resultado. S5 usa detalle interno distinto al mensaje público esperado. |
| DNI | D1 normal; D2 nulo; D3 blanco | D1 se reenvía sin cambios al servicio; D2/D3 permiten comprobar que el controlador no valida antes que el servicio. |

### RP · ruta HTTP

| Variable | Clases de equivalencia | Valores representativos |
|---|---|---|
| Respuesta del controlador | C1 correcta; C2 fallida | `ResultadoBaja(true, mensaje)` / `ResultadoBaja(false, mensaje)`. |
| DNI de ruta | U1 existente; U2 inexistente o inválido | `/pacientes/12345678Z`; un segmento no vacío no encontrado. |

Oráculo de protocolo: C1 debe devolver HTTP 200 y JSON de éxito; C2, HTTP 400 y
JSON de error. No hay cuerpo de petición. La ruta obtiene el DNI del path parameter.

### CH · cliente HTTP

| Variable | Clases de equivalencia | Valores representativos |
|---|---|---|
| DNI | H1 simple; H2 con caracteres que se codifican; H3 nulo | `12345678Z`, `A B`, `null`. El cliente no debe enviar una petición para H3. |
| Estado HTTP | E1 2xx; E2 no-2xx | 200 y 400/500. La implementación interpreta el cuerpo y no valida el status. |
| JSON de respuesta | J1 resultado correcto; J2 resultado de rechazo; J3 literal JSON `null`; J4 vacío/mal formado | Objetos con `correcto=true/false`, `null`, cadena vacía y texto no JSON. |
| Transporte | T1 respuesta; T2 `IOException`; T3 `InterruptedException` | En T3 debe quedar restaurado el flag de interrupción. |

### CB · controlador de cliente

**`buscar()`**

| Variable | Clases de equivalencia | Valores representativos |
|---|---|---|
| DNI de vista | B1 vacío (`null`); B2 no vacío | `null`, `12345678Z`. |
| Respuesta de consulta | Q1 correcto con paciente; Q2 incorrecto/no encontrado; Q3 nula; Q4 `ErrorComunicacionException` | `ResultadoPaciente` coherente con cada caso. |

**`darDeBaja()`**

| Variable | Clases de equivalencia | Valores representativos |
|---|---|---|
| Estado de búsqueda | P1 sin paciente buscado; P2 paciente encontrado | Inicial, o búsqueda correcta simulada antes de dar de baja. |
| DNI actual | D1 coincide sin distinguir mayúsculas; D2 cambió; D3 vacío | Coincide con `DatosPaciente.dni()`, distinto o `null`. |
| Confirmación | F1 acepta; F2 cancela | `VistaBajaPaciente.confirmarBaja` devuelve `true`/`false`. |
| Resultado de baja | R1 correcto; R2 rechazo; R3 nulo; R4 `ErrorComunicacionException` | Los cuatro resultados solo se consultan si hay paciente, DNI coincidente y confirmación. |

### WV · ventana JavaFX

| Método | Entradas/clases | Salida observable |
|---|---|---|
| `obtenerDni()` | Campo vacío, blanco, normal, con espacios exteriores | `null` si vacío/blanco; texto recortado en los demás casos. |
| `mostrarPaciente(paciente)` | Paciente con fecha/teléfono; fecha o teléfono nulos | Campos de detalle rellenados, fecha `dd/MM/yyyy`, nulos mostrados vacíos y botón habilitado. |
| `limpiarPaciente()` / `limpiar()` | Campos rellenados; campos ya vacíos | Detalles vacíos y botón deshabilitado; `limpiar()` también limpia el DNI de búsqueda. |
| `establecerEnviando(enviando)` | `true`/`false`, paciente mostrado/no mostrado | Campos y botones deshabilitados durante envío; botón de baja habilitado al terminar solo si sigue mostrado un paciente. |
| `alPulsarBuscar` / `alPulsarDarDeBaja` | Acción registrada y evento de botón | Se ejecuta la acción correspondiente una vez. |
| Listener al cambiar DNI | Paciente mostrado/no mostrado; DNI igual, distinto o vacío | Un cambio que invalida el DNI mostrado deshabilita la baja. Se cubre MC/DC más adelante. |

`confirmarBaja`, `mostrarExito` y `mostrarError` abren diálogos modales; su
comportamiento visual requiere intervención/entorno JavaFX y no se automatiza como
prueba unitaria bloqueante. La confirmación del controlador se prueba con la vista
doble.

## 2. Each use y pairwise

### 2.1 SV · `ServicioPacientesImpl.darDeBaja`

Variables: DNI y estado del repositorio. Hay dos variables; se usa each use, con
cada clase inválida de DNI aislada para evitar que un error temprano oculte el otro.

| ID | Técnica | Entradas | Resultado esperado (oráculo) | Postcondición |
|---|---|---|---|---|
| SV-EU-01 | Each use | D1 + R1 | Devuelve exactamente el paciente encontrado | Clave eliminada; `buscarPorDni` y `eliminar` reciben `12345678Z` |
| SV-EU-02 | Each use | D2 + R1 | Devuelve el paciente; el DNI usado es `12345678Z` | Se elimina la clave normalizada |
| SV-EU-03 | Each use | D3 + R2 | `PacienteNoEncontradoException` con el DNI normalizado en el mensaje | No se intenta eliminar |
| SV-EU-04 | Each use | D4 | `DatosInvalidosException`, mensaje de campo DNI obligatorio | No se llama al repositorio |
| SV-EU-05 | Each use | D5 | `DatosInvalidosException`, mensaje de campo DNI obligatorio | No se llama al repositorio |
| SV-EU-06 | Each use | D6 + R2 | `PacienteNoEncontradoException`; no se rechaza por formato | Sin cambios |
| SV-EU-07 | Each use | D1 + R3 | `PacienteNoEncontradoException` aunque la búsqueda previa encontró paciente | No queda paciente eliminado por la operación |
| SV-EU-08 | Each use | D1 + R4 | Propaga `PacienteConDatosAsociadosException` | Paciente conservado |
| SV-EU-09 | Each use | D1 + R5 | Propaga `IllegalStateException` | Error de persistencia no se transforma en éxito |

El constructor con repositorio/reloj nulo se comprobará con `NullPointerException`;
el constructor de un parámetro se usa como delegación normal. `buscarPorDni` no es
parte de esta operación y solo se usa para comprobar postcondiciones.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| SV-EU-10 | Each use | Constructor de dos parámetros: repositorio nulo y reloj válido | `NullPointerException` | Objeto no creado |
| SV-EU-11 | Each use | Repositorio válido y reloj nulo | `NullPointerException` | Objeto no creado |
| SV-EU-12 | Conjetura de errores | Ambos nulos | `NullPointerException` por el primer argumento comprobado | Objeto no creado |

### 2.2 ME · `PacienteRepositorioEnMemoria.eliminar`

Hay dos variables: DNI y estado del mapa. Cada use cubre sus clases sin añadir un
modelo PICT.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| ME-EU-01 | Each use | D1 presente | `true` | La clave ya no se encuentra |
| ME-EU-02 | Each use | D2 ausente | `false` | El resto del mapa permanece igual |
| ME-EU-03 | Each use | D3 nulo | `NullPointerException` | El mapa no cambia |
| ME-EU-04 | Límite ligero | `""` con mapa vacío | `false` | Mapa vacío |
| ME-EU-05 | Límite ligero | `"X"` con mapa que contiene otra clave | `false` | La otra clave permanece |
| ME-EU-06 | Each use | Eliminar dos veces la misma clave | `true`, luego `false` | La segunda operación no altera el estado |

### 2.3 MY · `PacienteRepositorioMySql.eliminar`

Dos variables relevantes: DNI y resultado/error SQL. Cada use cubre las cuatro
clases SQL y los datos inválidos; se verifican SQL parametrizado, cierre de recursos
y ausencia de conexiones reales.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| MY-EU-01 | Each use | D1 + Q1 (1 fila) | `true` | Se prepara `DELETE FROM paciente WHERE dni = ?` y se enlaza D1 |
| MY-EU-02 | Each use | D2 + Q2 (0 filas) | `false` | Se enlaza el DNI una vez |
| MY-EU-03 | Each use | D1 + Q3 | `PacienteConDatosAsociadosException` con mensaje público y causa SQL | Se cierran statement y conexión |
| MY-EU-04 | Each use | D1 + Q4 | `IllegalStateException` con la `SQLException` como causa | No se presenta como error de datos asociados |
| MY-EU-05 | Conjetura de errores | D3 | `NullPointerException` | No se abre conexión |
| MY-EU-06 | Límite ligero | DNI vacío + Q2 | Ejecuta la sentencia con `""` y devuelve `false` | No se inventa una validación de DNI |
| MY-EU-07 | Each use | `DataSource` nulo al construir | `NullPointerException` | No se crea repositorio |

### 2.4 CS · `ControladorPacientes.darDeBaja`

Dos variables: DNI de entrada y resultado del servicio. Cada use comprueba cada
traducción de resultado. El servicio se sustituye por un doble; se comprueba que
recibe el DNI sin normalización previa.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| CS-EU-01 | Each use | D1 + S1 | `ResultadoBaja(true, "Paciente Ana Pérez Ruiz (DNI 12345678Z) dado de baja.")` | Llamada única al servicio |
| CS-EU-02 | Each use | D2 + S2 | `correcto=false`, mensaje de `DatosInvalidosException` | No se filtra otro detalle |
| CS-EU-03 | Each use | D3 + S3 | `correcto=false`, mensaje de no encontrado | No se filtra otro detalle |
| CS-EU-04 | Each use | D1 + S4 | `correcto=false`, mensaje de datos asociados | El mensaje específico se conserva |
| CS-EU-05 | Each use | D1 + S5 | `correcto=false`, `ERROR_BAJA` genérico | No se expone el detalle interno |
| CS-EU-06 | Conjetura de errores | Servicio devuelve `null` | La implementación actual lanza `NullPointerException`; contrato no definido | Registrar como posible fallo PX, sin fijar oráculo hasta aclarar |
| CS-EU-07 | Each use | Constructor con servicio nulo | `NullPointerException` | Objeto no creado |

### 2.5 RP · `DELETE /pacientes/{dni}`

Se probará el endpoint con el servidor Javalin local y repositorio en memoria. Dos
variables: DNI/ruta y resultado de la operación.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| RP-EU-01 | Each use | DNI existente | HTTP 200, JSON `correcto:true` | El paciente deja de existir |
| RP-EU-02 | Each use | DNI inexistente | HTTP 400, JSON `correcto:false` y mensaje de no encontrado | No se elimina otro paciente |
| RP-EU-03 | Each use | DNI de formato atípico pero segmento no vacío | HTTP 400 con respuesta de error del servicio | Sin cambios |
| RP-EU-04 | Each use | Paciente con referencias que impiden borrado (doble de servicio/repositorio) | HTTP 400 con mensaje de datos asociados | Se conserva el paciente |
| RP-EU-05 | Each use | Fallo de persistencia | HTTP 400 con mensaje genérico del controlador | No se expone detalle interno |
| RP-EU-06 | Conjetura de errores | Segmento DNI vacío/blanco | Respuesta de ruta/framework por confirmar; no se presupone que el handler reciba el parámetro | No debe borrarse ningún paciente |

El handler de ruta no declara excepciones propias; una ruta o parámetro mal formado
que Javalin rechace se deja al protocolo/framework y no se confunde con los errores
de negocio anteriores.

### 2.6 CH · `ClientePacientesHttp.darDeBaja`

El modelo PICT tiene tres factores: categoría de DNI, clase de status HTTP y
contenido JSON. Los cuatro casos semilla cubren todos los pares; el código ignora
el status y devuelve el resultado del cuerpo. Errores de transporte y JSON se
prueban aparte.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| CH-PW-01 | Pairwise | H1 + E1 + J1 | Resultado correcto | Una petición DELETE a `/pacientes/12345678Z` |
| CH-PW-02 | Pairwise | H1 + E2 + J2 | Resultado rechazado del cuerpo pese al status no-2xx | Una petición; no se repite |
| CH-PW-03 | Pairwise | H2 + E1 + J2 | Resultado rechazado del cuerpo | Segmento del DNI codificado; no cambia el DNI recibido en la entrada |
| CH-PW-04 | Pairwise | H2 + E2 + J1 | Resultado correcto pese al status no-2xx | Una petición; cuerpo es el oráculo |
| CH-EU-01 | Each use | H3 | `IllegalArgumentException` | No se llama a `HttpClient.send` |
| CH-EU-02 | Each use | HTTP 500 + J1 | Resultado correcto | Confirma que el status no se valida actualmente |
| CH-EU-03 | Each use | JSON literal `null` | `ErrorComunicacionException` de respuesta vacía | Una petición |
| CH-EU-04 | Conjetura de errores | Cuerpo vacío o texto no JSON | `ErrorComunicacionException` | No se devuelve un éxito aparente |
| CH-EU-05 | Each use | `IOException` | `ErrorComunicacionException` | Una petición |
| CH-EU-06 | Each use | `InterruptedException` | `ErrorComunicacionException` | Se restaura `Thread.currentThread().isInterrupted()` |
| CH-EU-07 | Límite ligero | H2 `"A B"` | Resultado del cuerpo | URI contiene `%20`, no `+` |
| CH-EU-08 | Constructor | URL o `HttpClient` nulos | `NullPointerException` | Objeto no creado |

El modelo y su semilla están en `CdU24-CH.pict.txt` y `CdU24-CH.semilla.txt`.
El status 500 se añade como caso EU porque el modelo agrupa códigos no-2xx.

### 2.7 CB · `ControladorBajaPacienteImpl.buscar`

Dos variables principales, DNI de vista y respuesta del cliente de consulta. Each
use cubre caminos y efectos laterales; el doble representa a
`ClienteModificacionPacientes`.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| CB-B-EU-01 | Each use | B1 + cualquier respuesta | Mensaje `MENSAJE_SIN_DNI` | Limpia el paciente anterior; no consulta al cliente |
| CB-B-EU-02 | Each use | B2 + Q1 con paciente | Muestra paciente | Paciente queda listo para confirmación |
| CB-B-EU-03 | Each use | B2 + Q2 | Muestra el mensaje de la respuesta | No queda paciente buscado |
| CB-B-EU-04 | Each use | B2 + Q3 | Mensaje de sin conexión | No queda paciente buscado |
| CB-B-EU-05 | Each use | B2 + Q4 | Mensaje de sin conexión | No se propaga `ErrorComunicacionException` |
| CB-B-EU-06 | Conjetura de errores | B2 + resultado correcto con `paciente=null` | Mensaje del resultado; no habilitar una baja | No hay paciente buscado |
| CB-B-EU-07 | Constructor | Cada dependencia nula, y todas nulas | `NullPointerException` | Objeto no creado |

### 2.8 CB · `ControladorBajaPacienteImpl.darDeBaja`

Cuatro factores, combinados pairwise según el modelo `CdU24-CB.pict.txt`.
`confirmacion` y `resultado` no se consultan si los guardas anteriores detienen el
flujo; en esos casos el oráculo es que no se envía la baja. Las semillas cubren
pares de valores, y los caminos de error completos se prueban además en each use.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| CB-PW-01 | Pairwise | P1, D1, F1, R1 | Mensaje `MENSAJE_BUSQUE_PRIMERO` | Sin consulta de baja |
| CB-PW-02 | Pairwise | P1, D1, F2, R2 | Mensaje `MENSAJE_BUSQUE_PRIMERO` | Sin consulta de baja |
| CB-PW-03 | Pairwise | P1, D2, F1, R2 | Mensaje `MENSAJE_BUSQUE_PRIMERO` | Sin consulta de baja |
| CB-PW-04 | Pairwise | P1, D2, F2, R1 | Mensaje `MENSAJE_BUSQUE_PRIMERO` | Sin consulta de baja |
| CB-PW-05 | Pairwise | P2, D1, F1, R2 | Mensaje de rechazo | Paciente sigue mostrado; una petición |
| CB-PW-06 | Pairwise | P2, D1, F2, R1 | Sin llamada al cliente de baja | Paciente sigue mostrado |
| CB-PW-07 | Pairwise | P2, D2, F1, R1 | `MENSAJE_BUSQUE_PRIMERO` | Limpia paciente; no llama a baja |
| CB-PW-08 | Pairwise | P2, D2, F2, R2 | `MENSAJE_BUSQUE_PRIMERO` | Limpia paciente; no llama a baja |
| CB-EU-01 | Each use | P2 + D1 + F1 + R1 | Muestra éxito con el mensaje del servidor | Limpia formulario y estado buscado |
| CB-EU-02 | Each use | P2 + D1 + F1 + R2 | Muestra mensaje de rechazo | Conserva los datos para reintentar |
| CB-EU-03 | Each use | P2 + D1 + F1 + R3 | Mensaje de sin conexión | Conserva datos; envío se desactiva al salir |
| CB-EU-04 | Each use | P2 + D1 + F1 + R4 | Mensaje de sin conexión | Conserva datos; envío se desactiva al salir |
| CB-EU-05 | Límite / error | P2 + D3 | Mensaje de buscar primero | Limpia paciente y no llama a baja |
| CB-EU-06 | MC/DC | DNI nulo, no nulo distinto, coincidente | Rechazo en los dos primeros; continúa a confirmación en el tercero | Prueba la decisión `dni == null || !dni.equalsIgnoreCase(...)` |

### 2.9 WV · ventana JavaFX

Se usa el hilo JavaFX y los controles se consultan por sus IDs, siguiendo la prueba
de `VentanaAltaPacienteCdU22Test`. Los diálogos modales se excluyen del test
automatizado. Each use cubre las operaciones observables.

| ID | Técnica | Entradas | Resultado esperado | Postcondición |
|---|---|---|---|---|
| WV-EU-01 | Each use | DNI vacío o espacios | `obtenerDni()` devuelve `null` | Sin modificación del campo |
| WV-EU-02 | Each use | DNI con espacios exteriores | Devuelve texto recortado | Campo no cambia |
| WV-EU-03 | Each use | Paciente con fecha/teléfono presentes | Muestra todos los datos y fecha `dd/MM/yyyy` | Botón habilitado; campos de detalle de solo lectura |
| WV-EU-04 | Each use | Fecha/teléfono nulos | Ambos campos aparecen vacíos | Botón habilitado |
| WV-EU-05 | Each use | Llamada a `limpiarPaciente` | Campos de detalle vacíos | Botón deshabilitado |
| WV-EU-06 | Each use | Llamada a `limpiar` | También limpia el DNI de búsqueda | Sin paciente mostrado; botón deshabilitado |
| WV-EU-07 | Each use | Envío `true`, luego `false`, con paciente | Controles deshabilitados y luego habilitados según estado | Botón habilitado tras terminar |
| WV-EU-08 | Each use | Registro y pulsación de cada callback | Cada acción registrada se invoca una vez | No se invoca la otra acción |
| WV-EU-09 | Conjetura de errores | `mostrarPaciente(null)` | No está definido por el contrato; la implementación actual lanza `NullPointerException` | Registrar como comportamiento por decidir, no asumir éxito |

## 3. Valores límite

Se utiliza **variante ligera**: solo se prueban valores adyacentes que cambian el
camino relevante, porque la baja no tiene campos de longitud limitada ni cálculos
numéricos.

| Unidad | Límites | Oráculo |
|---|---|---|
| SV | DNI nulo, cadena de longitud 0, espacios, longitud 1, longitud 9 y espacios periféricos | Nulo/blanco son inválidos; cualquier no vacío se normaliza y se busca; espacios periféricos se recortan |
| ME/MY | DNI nulo/vacío; resultado SQL de 0 frente a 1 fila | Nulo falla; vacío se trata como clave ordinaria; 0 filas da falso y 1 fila verdadero |
| CH | DNI con espacio y URL codificada; respuesta JSON `null`, vacía y mal formada | Espacio como `%20`; respuestas sin objeto válido son error de comunicación |
| CB | Campo vacío frente a un carácter; DNI actual igual, solo cambia mayúscula/minúscula, o distinto | Vacío no llama a servicio; comparación de baja ignora mayúsculas, cambios limpian el paciente |
| WV | DNI vacío/blanco/1 carácter; fecha y teléfono nulos | Vacío/blanco produce null; los campos nulos se muestran como texto vacío |

No se aplica el límite `31/02`: la baja no recibe fecha y `DatosPaciente` ya contiene
un `LocalDate`; probar la serialización de fechas del GET corresponde a CdU23.

## 4. Conjetura de errores

| ID | Entrada/condición | Unidad | Resultado esperado o duda |
|---|---|---|---|
| PF-01 | DNI `null`, vacío o solo espacios | SV, CS, CB | Error controlado según contrato; no se contacta repositorio/servidor cuando se puede detectar localmente |
| PF-02 | DNI de longitud/formato extraño, pero no vacío | SV, MY, RP | No debe confundirse con dato inválido si el contrato solo identifica por DNI; se espera «no encontrado» |
| PF-03 | Carrera: paciente encontrado y `eliminar` devuelve `false` | SV | `PacienteNoEncontradoException`, sin éxito falso |
| PF-04 | Borrado bloqueado por FK | MY, SV, CS, RP | Mantener el paciente y mostrar el mensaje de datos asociados |
| PF-05 | Fallo SQL no relacionado con FK | MY, SV, CS, RP | `IllegalStateException` internamente, error genérico hacia cliente |
| PF-06 | Cuerpo HTTP `null`, vacío, no JSON o esquema incompleto | CH | `ErrorComunicacionException` o resultado no válido; nunca éxito fabricado |
| PF-07 | Status HTTP 500 con JSON de éxito/error | CH | La implementación actual confía en el cuerpo; confirmar si esa política es aceptada |
| PF-08 | Transporte interrumpido | CH | `ErrorComunicacionException` y flag de interrupción restaurado |
| PF-09 | Respuesta nula desde cliente de consulta/baja | CB | Mensaje de conexión, sin excepción propagada ni limpieza de datos tras fallo de baja |
| PF-10 | DNI modificado entre búsqueda y confirmación | CB, WV | Deshabilitar botón al editar; el controlador vuelve a comprobar y limpia si no coincide |
| PF-11 | Objeto `DatosPaciente` nulo entregado directamente a la vista | WV | No especificado; la implementación actual lanza `NullPointerException` |
| PF-12 | Mensaje nulo en `ResultadoBaja` | CS, CB, WV | El contrato no define si se acepta; precisar antes de fijar oráculo |

## 5. Cobertura de decisiones

### SV · `dni == null || dni.trim().isEmpty()`

| ID | DNI | Resultado de la decisión | Resultado esperado |
|---|---|---|---|
| SV-DC-01 | `null` | Verdadero | `DatosInvalidosException`; no se consulta repositorio |
| SV-DC-02 | `"   "` | Verdadero | `DatosInvalidosException`; no se consulta repositorio |
| SV-DC-03 | `"12345678Z"` | Falso | Continúa a búsqueda |

### MY · `executeUpdate() > 0`

| ID | Filas | Decisión | Resultado |
|---|---:|---|---|
| MY-DC-01 | 0 | Falso | `false` |
| MY-DC-02 | 1 | Verdadero | `true` |

### CH · `resultado == null`

| ID | Valor deserializado | Decisión | Resultado |
|---|---|---|---|
| CH-DC-01 | `null` | Verdadero | `ErrorComunicacionException` |
| CH-DC-02 | `ResultadoBaja` | Falso | Devuelve el resultado |

### CB · decisión de DNI previo a la baja

| ID | `dni == null` | DNI distinto ignorando mayúsculas | Decisión / resultado |
|---|---:|---:|---|
| CB-DC-01 | Sí | No evaluado por cortocircuito | Rechaza y limpia |
| CB-DC-02 | No | Sí | Rechaza y limpia |
| CB-DC-03 | No | No | Continúa a confirmación |

La respuesta correcta/rechazada y la confirmación cubren las decisiones posteriores
en CB-EU-01/02/06. Las rutas cubren la decisión de estado HTTP mediante RP-EU-01/02.

## 6. MC/DC

### 6.1 SV · `dni == null || dni.trim().isEmpty()`

| ID | A: DNI nulo | B: DNI en blanco | A \|\| B | Efecto independiente |
|---|---:|---:|---:|---|
| SV-MC-01 | Sí | No evaluado | Verdadero | A determina rechazo |
| SV-MC-02 | No | Sí | Verdadero | B determina rechazo |
| SV-MC-03 | No | No | Falso | Referencia: continúa a repositorio |

### 6.2 WV · `pacienteMostrado && (nuevo == null || !nuevo.trim().equalsIgnoreCase(dniPacienteMostrado))`

Condiciones: A=`pacienteMostrado`; B=`nuevo == null`; C=`nuevo no coincide con el
DNI mostrado`. El oráculo es la transición de habilitación del botón.

| ID | A | B | C | Decisión | Efecto independiente |
|---|---:|---:|---:|---:|---|
| WV-MC-01 | Sí | No | No | Falso | Referencia: no deshabilita |
| WV-MC-02 | No | No | No | Falso | A cambia la decisión frente a WV-MC-01 |
| WV-MC-03 | Sí | Sí | No evaluado | Verdadero | B cambia la decisión frente a WV-MC-01 |
| WV-MC-04 | Sí | No | Sí | Verdadero | C cambia la decisión frente a WV-MC-01 |

La rama `nuevo == null` puede no ser alcanzable al editar un `TextField` JavaFX,
que normalmente representa un campo vacío con `""`; se registra como posible caso
no ejecutable hasta confirmar el comportamiento/versiones de JavaFX usadas.

## 7. Modelos PICT y semillas

| Modelo | Método | Factores | Semilla |
|---|---|---|---|
| `CdU24-CH.pict.txt` | `ClientePacientesHttp.darDeBaja` | DNI simple/codificado, status 2xx/no-2xx, JSON correcto/rechazo | `CdU24-CH.semilla.txt`; 4 filas que cubren todos los pares de los tres factores |
| `CdU24-CB.pict.txt` | `ControladorBajaPacienteImpl.darDeBaja` | paciente no buscado/encontrado, DNI coincide/cambiado, confirma/cancela, respuesta correcta/rechazada | `CdU24-CB.semilla.txt`; 8 filas de cobertura pairwise |

Los valores de respuesta/confirmación en casos detenidos por una condición anterior
no se consumen; sirven para mantener la cobertura de pares y el oráculo verifica
que el flujo se detiene antes de utilizarlos. Los errores nulos y de comunicación
se cubren aparte en each use.

## 8. Dudas sobre el comportamiento esperado

1. ¿Un DNI no vacío con formato incorrecto debe dar siempre «no encontrado» (comportamiento actual) o rechazarse como dato inválido?
2. ¿Se acepta que el cliente devuelva un `ResultadoBaja` válido aunque el status HTTP sea 4xx/5xx?
3. ¿Qué respuesta se espera si el servicio devuelve `null` o si `ResultadoBaja.mensaje()` es `null`? Los contratos actuales no lo especifican.
4. ¿Debe cancelarse una baja si, tras cargar al paciente, la búsqueda del DNI fue cambiada y luego restaurada con diferencias solo de mayúsculas? El controlador compara sin distinguir mayúsculas y la ventana también.
5. ¿Se debe probar automáticamente el diálogo modal de confirmación y los avisos JavaFX, o basta probar la decisión mediante un doble de `VistaBajaPaciente`?
6. ¿Se considera obligatorio probar la rama `nuevo == null` del listener JavaFX, aunque el campo normalmente entrega cadena vacía en lugar de `null`?
7. ¿El mensaje exacto de éxito y el texto genérico de fallo de persistencia son contrato estable o solo se debe comprobar `correcto` y el contenido esencial?
8. ¿La ruta debe responder 400 para un fallo interno de persistencia (comportamiento actual) o 5xx?
9. ¿Qué status debe devolver Javalin si el path parameter DNI está vacío o solo contiene espacios?

## 9. Límite de esta fase

Este documento y los modelos PICT describen los oráculos; no se han añadido tests,
CSV, cambios de producción ni correcciones. Los posibles fallos PF quedan como
conjeturas para confirmar en Fase 2; no se presupone que deban corregirse.
