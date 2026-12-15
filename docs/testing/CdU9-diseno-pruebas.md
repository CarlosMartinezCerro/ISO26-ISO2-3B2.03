# CdU9 · Responder encuesta de satisfacción: diseño de las pruebas

Requisito: RF-05, el paciente puede responder encuestas de satisfacción. Actor: paciente. Prioridad: 4.
Metodología: ISO II, T.4 Gestión de Testing, con el formato de [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`I1`, `V5`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SE` servicio (responder, **método crítico**), `SK` sus constructores, `EM` media de la encuesta; `RM` repositorio en memoria, `RS` repositorio MySQL; `CE` controlador del servidor, `CK` su constructor; `RE` ruta REST, `RK` su constructor; `CC` controlador del cliente (**método crítico del cliente**), `CK` su constructor; `HE` cliente HTTP, `HU` sus constructores; `VT` ventana. Criterios: `EU` each use, `PW` pairwise, `VL` valores límite, `DC` decisiones, `MC` MC/DC, `CJ` conjetura de errores.
- El CdU9 es nuevo: **no hay tests anteriores**, así que la columna «Test actual» del CdU22 no se pone. Se mantiene **= ID** para los casos con las mismas entradas que otro.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado de cada uno está en el anexo C.
- **Post.** postcondición: `guard` encuestas guardadas al terminar (servidor); `servidor` lo que se envía al servidor (`-` si no se llama) y `limpio` veces que se vacía el formulario (cliente).
- `␣` es un espacio. **VL** valores límite: variante **pesada** (el límite, el anterior y el siguiente), porque las valoraciones tienen dos límites (1 y 5) y el comentario un máximo de 500 caracteres que coincide con la columna `VARCHAR(500)` de la base de datos.

---

## 1. Pseudocódigo

### 1.1 `ServicioEncuestasImpl.responder` (servidor)

```
responder(idCita, datos):
  d1  si datos == null                                → NI("Faltan los datos de la encuesta.")
  d2  si idCita == null || idCita en blanco           → NI("El campo código de la cita es obligatorio.")
  d3  si dni == null || dni en blanco                 → NI("El campo DNI del paciente es obligatorio.")
      para cada pregunta (atención, puntualidad, instalaciones, información), en ese orden:
  d4    si valor == null                              → NI("Responda a la pregunta de <pregunta>.")
  d5    si valor < 1 || valor > 5                     → NI("La valoración de <pregunta> debe estar entre 1 y 5.")
  d6  si comentario == null || en blanco              → comentario = null
  d7  si no, si comentario.length > 500               → NI("El comentario no puede tener más de 500 caracteres.")
      si no comentario = comentario.trim()
  d8  cita = citas.buscarPorId(idCita.trim()) con el mismo DNI (sin distinguir mayúsculas) → si no, CNE
  d9  si cita.estado != REALIZADA                     → END("Solo se puede responder la encuesta de una prueba ya realizada.")
  d10 si encuestas.buscarPorCita(cita.id) existe      → EYR("Ya ha respondido la encuesta de la cita X.")
      encuesta = (ENC-nnn con nnn = contar + 1, cita, DNI de la cita, valoraciones, comentario, ahora)
      encuestas.guardar(encuesta)                     → ISE si falla la base de datos
```

### 1.2 `ControladorEncuestas` (servidor)

```
responder(idCita, datos):
      e = servicio.responder(idCita, datos)  → (true, "Gracias por responder la encuesta de la cita X (ENC-n).", ENC-n)
      NI, CNE, END, EYR → (false, mensaje de la excepción) · otra RuntimeException → (false, ERROR_INTERNO)
```

### 1.3 `RutasEncuestas` (servidor)

```
POST /citas/{idCita}/encuesta  {"dniPaciente", "atencion", "puntualidad", "instalaciones", "informacion", "comentario"}
  d1  si el cuerpo no se puede leer (no es JSON, vacío, null, tipo erróneo) → 400 PETICION_MAL_FORMADA
  d2  resultado.correcto ? 201 : 400
```

### 1.4 `ControladorResponderEncuestaImpl.enviar` (cliente)

```
  d1  si cita == null || en blanco                    → error SIN_CITA
  d2  si dni == null || en blanco                     → error SIN_DNI
  d3  si atención == null || puntualidad == null || instalaciones == null || información == null → error SIN_RESPONDER
  d4  si comentario != null && comentario.length > 500 → error COMENTARIO_LARGO
      resultado = cliente.responder(cita.trim, dni.trim, valoraciones, comentario)   (ErrorComunicacion → SIN_CONEXION)
  d5  si resultado == null                            → error SIN_CONEXION
  d6  si resultado.correcto → éxito(mensaje) y limpiar     si no → error(mensaje)
```

### 1.5 `ClienteEncuestasHttp.responder` (cliente)

```
  d1  si datos == null || datos.idCita == null → IllegalArgumentException (error de quien llama)
      POST url + "/citas/" + codificar(idCita) + "/encuesta" con el JSON de las respuestas
  d2  si el cuerpo es "null" → ErrorComunicacion
      IllegalArgumentException (URL) · IOException (red o JSON) · InterruptedException → ErrorComunicacion
```

### 1.6 Repositorios y ventana

`EncuestaRepositorioEnMemoria`: lista sincronizada; busca la cita sin distinguir mayúsculas; `buscarTodas` de la más reciente a la más antigua. `EncuestaRepositorioMySql`: tabla `encuesta` de `schema.sql` (una por cita, `UNIQUE id_cita`); toda `SQLException` se convierte en `IllegalStateException`. `VentanaResponderEncuesta`: recorta cita y DNI (`null` → `""`), cuatro desplegables de 1 a 5, comentario tal cual; `limpiar` vacía todo salvo el DNI.

---

## 2. Unidades de prueba

Son pruebas unitarias: lo que una unidad necesita de otra se sustituye por un doble falso. En SE las citas y las encuestas están en memoria (los repositorios reales `CitaRepositorioEnMemoria` y `EncuestaRepositorioEnMemoria`), envueltos para que guardar pueda fallar, y el reloj es fijo.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioEncuestasImpl` (**método crítico**) | `responder` / constructores | SE / SK |
| servidor | `Encuesta` | `media` | EM |
| servidor | `EncuestaRepositorioEnMemoria` / `EncuestaRepositorioMySql` | `guardar`, `buscarPorCita`, `buscarTodas`, `contar` | RM / RS |
| servidor | `ControladorEncuestas` | `responder` / constructor | CE / CK |
| servidor | `RutasEncuestas` | `POST /citas/{idCita}/encuesta` / constructor | RE / RK |
| cliente | `ControladorResponderEncuestaImpl` (**método crítico del cliente**) | `enviar` / constructor | CC / CK |
| cliente | `ClienteEncuestasHttp` | `responder` / constructores | HE / HU |
| cliente | `VentanaResponderEncuesta` | lectura del formulario, `mostrarExito`, `mostrarError`, `limpiar`, `alPulsarEnviar` | VT |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioEncuestas`, `EncuestaRepositorio`, `ClienteEncuestas`, `ControladorResponderEncuesta`, `VistaResponderEncuesta` | No tienen código. Su Javadoc es el oráculo de sus implementaciones. |
| Records `DatosEncuesta`, `ResultadoEncuesta` y las tres excepciones | Solo contienen datos. Se prueban a través de SE, CE, RE, CC y HE. |
| Constructor sin parámetros de `EncuestaRepositorioMySql` (lee `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD`) | Necesita una base de datos real; el resto del repositorio se prueba con una base de datos falsa (RS). Igual que en el CdU5. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SE | `idCita` (I), `datos`: DNI (D), atención (A), puntualidad (P), instalaciones (N), información (F), comentario (C) | repositorios y reloj | **Cita** (X: existe y en qué estado), **encuesta previa** de esa cita (Y), **base de datos** (R) |
| CE | `idCita`, `datos` | `servicio` | Respuesta del servicio (V) |
| RE | cita de la URL, cuerpo | `controlador` | Respuesta del servicio |
| CC | — | `vista`, `cliente` | Lo escrito en la vista (I, D, A, P, N, F, C) y la respuesta del cliente HTTP (S) |
| HE | `datos` | URL y `http` | Respuesta del servidor o fallo de red |
| RM / RS | encuesta, cita | lista / `DataSource` | Encuestas guardadas; base de datos que falla |
| VT | — | lo escrito en la ventana | — |

---

## 4. Valores de prueba

### 4.1 SE · `ServicioEncuestasImpl.responder`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| I cita | I1 / I2 | `CIT-001` / `␣CIT-001␣` | válidas |
| | I3 / I4 / I5 | `null` / `""` / `␣␣` | inválidas |
| D DNI | D1 / D2 | `12345678Z` / `␣12345678z␣` (CJ: espacios y minúscula) | válidas |
| | D3 / D4 | `null` / `""` | inválidas |
| | D5 | `87654321X`, de otro paciente | inválida (CNE) |
| A, P, N, F valoraciones | V1 / V2 | 1 / 2 (VL: mínimo y siguiente) | válidas |
| | V4 / V5 | 4 / 5 (VL: anterior y máximo) | válidas |
| | V0 / V6 | 0 / 6 (VL: mínimo − 1 y máximo + 1) | inválidas |
| | VN | `null` (sin responder) | inválida |
| C comentario | C1 / C2 / C3 | `null` / `""` / `␣␣␣` (se guarda `null`) | válidas |
| | C4 / C8 | `Muy amables` / `␣␣Muy amables␣␣` (se guarda recortado) | válidas |
| | C5 / C6 / C7 | 499 / 500 / 501 caracteres (VL pesada) | válida / válida / inválida |
| | C9 | 500 caracteres con un espacio a cada lado (CJ: 502 sin recortar) | válida ⚠ |
| X cita | X1 | existe, es del paciente y está REALIZADA | válida |
| | X2 | no existe | inválida (CNE) |
| | X3 / X4 / X5 | ASIGNADA / CONFIRMADA / CANCELADA | inválidas (END) |
| Y encuesta previa | Y1 / Y2 | no hay / ya hay una de esa cita | válida / inválida (EYR) |
| R base de datos | R1 / R2 | guarda / falla al guardar | válida / inválida (ISE) |

Salidas: `OK(ENC-n)` con la encuesta guardada (cita sin espacios, DNI de la cita, valoraciones, comentario guardado y fecha del reloj); `NI(campo)`, `CNE`, `END`, `EYR`, `ISE`. En `NI` se distingue la pregunta y si falta (`-falta`) o está fuera de rango (`-rango`).

### 4.2 CE · `ControladorEncuestas`

V1 guarda ENC-007 · V2 NI · V3 CNE · V4 END · V5 EYR · V6 ISE · V7 otra `RuntimeException`.

### 4.3 RE · ruta REST

Cuerpo: completo; solo DNI y atención; atención 9 (fuera de rango, lo rechaza el servicio); `{}`; texto que no es JSON; `""`; `null`; `{"atencion":"mucho"}`; **`{"atencion":3.5}` y `5.9` (CJ ⚠: Jackson convierte por defecto un decimal en entero)**. Cita de la ruta: `CIT-001` y `CIT%20001` (CJ: llega decodificada).

### 4.4 CC · `ControladorResponderEncuestaImpl.enviar`

| Var. | Código | Valor | Clase |
|---|---|---|---|
| I cita | I1 / I2 | `CIT-001` / `␣CIT-001␣` | válidas |
| | I3 / I4 / I5 | `""` / `␣␣` / `null` | inválidas |
| D DNI | D1 / D2 | `12345678Z` / `␣12345678Z␣` | válidas |
| | D3 / D4 | `""` / `null` | inválidas |
| A, P, N, F | V1, V2, V4, V5 / VN | elegida / sin elegir | válida / inválida |
| C comentario | C1 / C2 / C7 | `""` / `Muy amables` / `null` (CJ) | válidas |
| | C3 / C4 / C5 | 499 / 500 / 501 caracteres (VL pesada) | válida / válida / inválida |
| | C6 | 500 caracteres con un espacio a cada lado (CJ) | válida ⚠ |
| S respuesta | S1 / S2 | guardada / rechazo con motivo | válidas |
| | S3 / S4 | `null` / `ErrorComunicacionException` | inválidas |
| | S5 / S6 / S7 | rechazo sin mensaje / correcta sin mensaje / correcta con mensaje en blanco (CJ) | inválidas ⚠ |

### 4.5 HE y HU · cliente HTTP

Respuestas: 201 y 400 con resultado; resultado con un campo de más; `null`, cuerpo vacío, HTML de error 500, `{}` ⚠, `{"correcto":true}` ⚠, rechazo con mensaje en blanco ⚠. Entradas: cita con espacio y barra (`CIT 0/1`), valoraciones y comentario `null`, barras al final de la URL, datos `null` y cita `null`. Fallos: servidor parado, URL sin `http://`, hilo interrumpido. Constructores: URL `null`, `HttpClient` `null`, `HttpClient` propio.

### 4.6 RM, RS, EM y VT

RM: vacío; buscar por cita igual, en minúsculas y otra; orden de `buscarTodas`; guardar `null`. RS: guardar con y sin comentario; buscar encontrada y no encontrada; todas; contar 0, 2 y sin filas; cada operación con la base de datos caída; `null`. EM: media de (1,1,1,1), (5,5,5,5) y (1,2,4,5). VT: cita y DNI con y sin espacios, vacíos y `null`; valoraciones elegidas y sin elegir; opciones 1 a 5; comentario tal cual o `null`; éxito y error; limpiar; botón; título.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Variables | Producto cartesiano |
|---|---|---|
| SE | I(5) × D(5) × A(7) × P(7) × N(7) × F(7) × C(9) × X(5) × Y(2) × R(2) | 21 609 000 |
| SE, solo valores válidos y estados | I(2) × D(2) × A(4) × P(4) × N(4) × F(4) × C(8) × X(5) × Y(2) × R(2) | 655 360 |
| CE | V(7) | 7 |
| RE | cuerpo(11) × cita(2) | 22 |
| CC | I(5) × D(4) × A,P,N,F(5⁴) × C(7) × S(7) | 612 500 |
| HE | respuesta(9) | 9 |

---

## 6. Each use

Como en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos.

### 6.1 SE

| Id | Objetivo | Entradas (I D A P N F C X Y R) | Resultado esperado | Post. |
|---|---|---|---|---|
| SE-EU-01 | Encuesta normal | I1 D1 V1 V5 V2 V4 C1 X1 Y1 R1 | OK(ENC-001) | guard=1 |
| SE-EU-02 | Espacios en cita y DNI, comentario | I2 D2 V5 V1 V4 V2 C4 X1 Y1 R1 | OK(ENC-001) | guard=1 |
| SE-EU-03 | Comentario de 500 | I1 D2 V2 V4 V5 V1 C6 X1 Y1 R1 | OK(ENC-001) | guard=1 |
| SE-EU-04 | Comentario con espacios | I2 D1 V4 V2 V1 V5 C8 X1 Y1 R1 | OK(ENC-001) | guard=1 |
| SE-EU-05 a 07 | Cita `null`, vacía, en blanco | I3 / I4 / I5 … | NI(cita) | guard=0 |
| SE-EU-08 y 09 | DNI `null`, vacío | D3 / D4 … | NI(dni) | guard=0 |
| SE-EU-10 | Cita de otro paciente | D5 … | CNE | guard=0 |
| SE-EU-11 a 14 | Cada pregunta sin responder | VN en A / P / N / F | NI(pregunta-falta) | guard=0 |
| SE-EU-15 a 22 | Cada pregunta con 0 y con 6 | V0 / V6 en A / P / N / F | NI(pregunta-rango) | guard=0 |
| SE-EU-23 | Comentario de 501 | C7 … | NI(comentario) | guard=0 |
| SE-EU-24 | La cita no existe | X2 … | CNE | guard=0 |
| SE-EU-25, 28 y 29 | Cita ASIGNADA, CONFIRMADA, CANCELADA | X3 / X4 / X5 … | END | guard=0 |
| SE-EU-26 | Ya respondida | Y2 … | EYR | guard=1 (la de antes) |
| SE-EU-27 | Falla la base de datos | R2 … | ISE | guard=0 |
| SE-EU-30 | Comentario vacío | C2 … | OK(ENC-001), comentario `null` | guard=1 |
| SE-EU-31 | Sin datos | `datos = null` | NI("Faltan los datos de la encuesta.") | guard=0 |

«…» son los valores de SE-EU-01. En todos los OK se comprueba además la encuesta guardada (igual a la devuelta), la cita sin espacios, el DNI tal como está en la cita, las cuatro valoraciones, el comentario guardado y la fecha del reloj.

### 6.2 SE · valores límite y conjetura

| Id | Entradas | Resultado esperado |
|---|---|---|
| SE-VL-01 / 02 / 03 | C5 / C6 / C7 | OK con 499 / OK con 500 / NI(comentario) |
| SE-VL-04 / 05 / 06 | todas a 2 / a 4 / a 5 | OK |
| SE-CJ-01 | C9: 500 caracteres + un espacio a cada lado | OK, se guardan los 500 ⚠ |
| SE-CJ-02 | C3: comentario en blanco | OK, comentario `null` |
| SE-CJ-03 | cita y DNI con espacios y minúsculas, ya respondida | EYR (se reconoce la misma cita) |
| SE-CJ-04 | dos citas realizadas | ENC-001 y luego ENC-002 |

### 6.3 Resto de unidades

| Unidad | Casos | Entradas → resultado esperado |
|---|---|---|
| SK | SK-EU-01 a 04 | citas, encuestas o reloj `null` → `NullPointerException`; constructor con el reloj del sistema → guarda |
| EM | EM-VL-01 a 03 | (1,1,1,1) → 1,0; (5,5,5,5) → 5,0; (1,2,4,5) → 3,0 |
| RM | RM-EU-01 a 06 | vacío → 0, vacío, lista vacía; `CIT-001` y `cit-001` → encontrada, `CIT-002` → no; `buscarTodas` de la más reciente a la más antigua; `null` → `NullPointerException` |
| RS | RS-EU-01 a 12 | las 9 columnas en orden; comentario `null`; encontrada / no encontrada; todas; contar 0, 2 y sin filas; BD caída en cada operación → `IllegalStateException` con la `SQLException` como causa; `null` |
| CE / CK | CE-EU-01 a 07, CK-EU-01 | V1 → `(true, "Gracias por responder la encuesta de la cita CIT-001 (ENC-007).", ENC-007)`; V2 a V5 → `(false, mensaje de la excepción)`; V6 y V7 → ERROR_INTERNO; la cita y los datos llegan tal cual; servicio `null` |
| RE / RK | RE-EU-01 a 09, RE-CJ-01 a 03, RK-EU-01 | completo → 201; solo atención → 201; atención 9 y `{}` → 400 con el mensaje del servicio; no JSON, `""`, `null` y `"mucho"` → 400 PETICION_MAL_FORMADA sin llamar al servicio; `3.5` y `5.9` → 400 PETICION_MAL_FORMADA ⚠; `CIT%20001` → llega `CIT 001`; controlador `null` |
| CC | CC-EU-01 a 03 | válidos → éxito, se envía la cita y el DNI recortados, las valoraciones y el comentario, y se limpia |
| CC | CC-EU-04 a 13 | I3, I4, I5 → SIN_CITA; D3, D4 → SIN_DNI; cada VN → SIN_RESPONDER; C5 → COMENTARIO_LARGO. Sin llamar al servidor ni limpiar |
| CC | CC-EU-14 a 17 | S2 → error con el motivo del servidor; S3, S4 → SIN_CONEXION; S5 → SIN_CONEXION ⚠. Una llamada, sin limpiar |
| CC | CC-VL-01, CC-CJ-01 a 04 | C3 (499) → éxito; C6 → éxito ⚠; S6, S7 → SIN_CONEXION ⚠; C7 (`null`) → éxito, se envía `null` |
| HE / HU | HE-EU-01 a 14, HE-CJ-01 a 03, HU-EU-01 a 03 | 201, 400 y campo de más → el resultado tal cual, `POST /citas/CIT-001/encuesta` con las 6 claves en orden; `null`, `""`, HTML, `{}` ⚠, `{"correcto":true}` ⚠, mensaje en blanco ⚠ → `ErrorComunicacionException`; `CIT 0/1` → `/citas/CIT%200%2F1/encuesta`; `null` se envían como `null`; barras finales fuera; datos o cita `null` → `IllegalArgumentException`; servidor parado, URL sin `http://`, hilo interrumpido → `ErrorComunicacionException`; URL o `HttpClient` `null` → `NullPointerException` |
| VT | VT-EU-01 a 14 | `CIT-001`/`␣␣CIT-001␣` → `CIT-001`; vacíos y `null` → `""`; valoraciones 1..4 leídas y `null` sin elegir; opciones 1 a 5; comentario tal cual (`null` → `""`); error en rojo y éxito en verde; limpiar deja solo el DNI; el botón ejecuta la acción una vez; título del CdU9 |

---

## 7. Pairwise

### 7.1 SE

**Qué se combina.** Solo los **valores válidos** de las entradas y **todos los estados del sistema** (X, Y, R). Los valores inválidos de las entradas cortan la ejecución en la primera validación (1.1): combinados por pares, casi todos los casos terminarían en `NI` y no probarían nada nuevo (con todos los valores salían 114 de 118 casos en `NI`). Por eso cada valor inválido se prueba solo en each use, como manda el CdU22.

**Construcción.** Algoritmo voraz por casos (tipo AETG): cada caso nuevo se construye empezando por un par sin cubrir y eligiendo, para cada variable, el valor que cubre más pares nuevos; se repite con 60 semillas y se queda el conjunto más pequeño. Con IPO, como en el CdU22, salían 82 casos; con este, **40**, que es el mínimo posible (C tiene 8 valores y X 5: 8 × 5 = 40). Un programa auxiliar, que no forma parte del proyecto, ha comprobado los **600 pares**: no falta ninguno. Los casos están en `servidor/src/test/resources/cdu9/se-pairwise.csv`.

| Id | I | D | A | P | N | F | C | X | Y | R | Resultado esperado | Post. |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| SE-PW-01 | I1 | D1 | V1 | V2 | V1 | V1 | C1 | X1 | Y1 | R1 | OK(ENC-001) | guard=1 |
| SE-PW-02 | I2 | D2 | V2 | V1 | V2 | V5 | C2 | X2 | Y1 | R2 | CNE | guard=0 |
| SE-PW-03 | I2 | D1 | V4 | V4 | V4 | V2 | C9 | X3 | Y2 | R1 | END ⚠ | guard=1 |
| SE-PW-04 | I1 | D2 | V5 | V2 | V5 | V4 | C3 | X4 | Y2 | R2 | END | guard=1 |
| SE-PW-05 | I2 | D2 | V1 | V5 | V4 | V1 | C6 | X5 | Y2 | R2 | END | guard=1 |
| SE-PW-06 | I1 | D1 | V2 | V5 | V5 | V2 | C8 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-07 | I2 | D1 | V5 | V1 | V1 | V4 | C4 | X4 | Y1 | R1 | END | guard=0 |
| SE-PW-08 | I1 | D2 | V4 | V4 | V1 | V5 | C5 | X3 | Y1 | R2 | END | guard=0 |
| SE-PW-09 | I1 | D1 | V1 | V1 | V2 | V2 | C5 | X2 | Y2 | R1 | CNE | guard=1 |
| SE-PW-10 | I1 | D2 | V2 | V2 | V4 | V2 | C4 | X1 | Y2 | R2 | EYR | guard=1 |
| SE-PW-11 | I2 | D1 | V4 | V1 | V5 | V5 | C8 | X1 | Y2 | R2 | EYR | guard=1 |
| SE-PW-12 | I2 | D2 | V4 | V5 | V2 | V4 | C1 | X4 | Y2 | R2 | END | guard=1 |
| SE-PW-13 | I1 | D2 | V5 | V4 | V2 | V1 | C9 | X1 | Y1 | R1 | OK(ENC-001) ⚠ | guard=1 |
| SE-PW-14 | I1 | D1 | V1 | V4 | V5 | V4 | C2 | X3 | Y2 | R1 | END | guard=1 |
| SE-PW-15 | I2 | D1 | V4 | V2 | V2 | V5 | C3 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-16 | I1 | D1 | V5 | V5 | V4 | V4 | C6 | X2 | Y1 | R1 | CNE | guard=0 |
| SE-PW-17 | I1 | D2 | V2 | V4 | V1 | V1 | C8 | X2 | Y2 | R1 | CNE | guard=1 |
| SE-PW-18 | I1 | D1 | V1 | V1 | V4 | V5 | C9 | X4 | Y1 | R2 | END ⚠ | guard=0 |
| SE-PW-19 | I1 | D1 | V2 | V1 | V5 | V1 | C1 | X3 | Y1 | R1 | END | guard=0 |
| SE-PW-20 | I1 | D1 | V5 | V5 | V1 | V2 | C2 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-21 | I2 | D1 | V2 | V5 | V4 | V4 | C5 | X1 | Y1 | R1 | OK(ENC-001) | guard=1 |
| SE-PW-22 | I1 | D1 | V5 | V5 | V2 | V5 | C4 | X3 | Y1 | R1 | END | guard=0 |
| SE-PW-23 | I1 | D1 | V4 | V2 | V5 | V1 | C4 | X2 | Y1 | R1 | CNE | guard=0 |
| SE-PW-24 | I1 | D1 | V2 | V4 | V1 | V2 | C6 | X4 | Y1 | R1 | END | guard=0 |
| SE-PW-25 | I1 | D1 | V4 | V2 | V4 | V1 | C2 | X4 | Y1 | R1 | END | guard=0 |
| SE-PW-26 | I1 | D1 | V1 | V2 | V2 | V4 | C8 | X3 | Y1 | R1 | END | guard=0 |
| SE-PW-27 | I1 | D1 | V2 | V2 | V1 | V4 | C9 | X5 | Y1 | R1 | END ⚠ | guard=0 |
| SE-PW-28 | I1 | D1 | V5 | V4 | V4 | V2 | C1 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-29 | I1 | D1 | V1 | V1 | V4 | V1 | C3 | X1 | Y1 | R1 | OK(ENC-001) | guard=1 |
| SE-PW-30 | I1 | D1 | V2 | V5 | V1 | V2 | C3 | X2 | Y1 | R1 | CNE | guard=0 |
| SE-PW-31 | I1 | D1 | V5 | V2 | V5 | V1 | C5 | X4 | Y1 | R1 | END | guard=0 |
| SE-PW-32 | I1 | D1 | V4 | V1 | V2 | V5 | C6 | X1 | Y1 | R1 | OK(ENC-001) | guard=1 |
| SE-PW-33 | I1 | D1 | V5 | V1 | V4 | V1 | C8 | X4 | Y1 | R1 | END | guard=0 |
| SE-PW-34 | I1 | D1 | V1 | V2 | V5 | V1 | C6 | X3 | Y1 | R1 | END | guard=0 |
| SE-PW-35 | I1 | D1 | V1 | V4 | V1 | V1 | C4 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-36 | I1 | D1 | V1 | V5 | V5 | V1 | C9 | X2 | Y1 | R1 | CNE ⚠ | guard=0 |
| SE-PW-37 | I1 | D1 | V1 | V1 | V1 | V5 | C1 | X2 | Y1 | R1 | CNE | guard=0 |
| SE-PW-38 | I1 | D1 | V1 | V4 | V1 | V1 | C3 | X3 | Y1 | R1 | END | guard=0 |
| SE-PW-39 | I1 | D1 | V1 | V1 | V1 | V1 | C5 | X5 | Y1 | R1 | END | guard=0 |
| SE-PW-40 | I1 | D1 | V1 | V1 | V1 | V1 | C2 | X1 | Y1 | R1 | OK(ENC-001) | guard=1 |

### 7.2 Comprobación con PICT

`docs/testing/CdU9-SE.pict.txt` es el modelo para la herramienta PICT de Microsoft y `CdU9-SE.semilla.txt`, los 40 casos de la tabla. Con `pict CdU9-SE.pict.txt /e:CdU9-SE.semilla.txt`, PICT no debe añadir ningún caso.

### 7.3 Resto de unidades

CE, RE, HE, RM y RS tienen una sola variable que decide el resultado. En CC las variables se validan en orden y la primera que falla corta: each use, valores límite, MC/DC y conjetura de errores ya cubren todos sus valores y salidas. No se hace pairwise.

---

## 8. Cobertura de decisiones

### 8.1 SE (d1 a d10 de 1.1)

| Decisión | true | false |
|---|---|---|
| d1 sin datos | SE-EU-31 | SE-DC-01 = SE-EU-01 |
| d2 cita vacía | SE-DC-03 = SE-EU-05 | SE-DC-01 |
| d3 DNI vacío | SE-DC-04 = SE-EU-08 | SE-DC-01 |
| d4 pregunta sin responder | SE-DC-05 = SE-EU-11 | SE-DC-01 |
| d5 valoración fuera de 1..5 | SE-DC-06 = SE-EU-15 | SE-DC-01 |
| d6 comentario vacío | SE-DC-01 (C1) | SE-EU-02 (C4) |
| d7 comentario de más de 500 | SE-DC-07 = SE-EU-23 | SE-EU-02 |
| d8 la cita no existe o es de otro | SE-DC-08 = SE-EU-10 | SE-DC-01 |
| d9 no realizada | SE-DC-09 = SE-EU-25 | SE-DC-01 |
| d10 ya respondida | SE-DC-10 = SE-EU-26 | SE-DC-01 |

### 8.2 Resto de unidades

| Unidad | Decisión | true | false |
|---|---|---|---|
| RE | d1 cuerpo no legible | RE-DC-03 = RE-EU-05 | RE-DC-01 |
| RE | d2 correcto | RE-DC-01 = RE-EU-01 | RE-DC-02 = RE-EU-03 |
| CC | d1 cita vacía | CC-DC-02 = CC-EU-04 | CC-DC-01 |
| CC | d2 DNI vacío | CC-DC-03 = CC-EU-07 | CC-DC-01 |
| CC | d3 alguna pregunta sin responder | CC-DC-04 = CC-EU-09 | CC-DC-01 |
| CC | d4 comentario largo | CC-DC-05 = CC-EU-13 | CC-DC-01 |
| CC | d5 respuesta `null` | CC-DC-07 = CC-EU-15 | CC-DC-01 |
| CC | d6 correcto | CC-DC-01 | CC-DC-06 = CC-EU-14 |
| CC | excepción del cliente | CC-DC-08 = CC-EU-16 | CC-DC-01 |
| HE | d1 datos o cita `null` | HE-EU-10 y 11 | HE-DC-01 |
| HE | d2 cuerpo `null` | HE-DC-02 = HE-EU-04 | HE-DC-01 = HE-EU-01 |
| HE | fallo de red | HE-DC-03 = HE-EU-12 | HE-DC-01 |
| RS | hay fila (buscar por cita, contar) | RS-EU-03, 06 | RS-EU-04, 07 |

---

## 9. MC/DC

Java evalúa en cortocircuito: en la fila en la que domina una condición, las siguientes no se evalúan («–»).

### 9.1 SE · d5, `valor < 1 || valor > 5` (atención)

| Fila | A (< 1) | B (> 5) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SE-MC-02 = SE-EU-15 (V0) |
| 2 | false | true | true | B | SE-MC-03 = SE-EU-16 (V6) |
| 3 | false | false | false | A y B | SE-MC-01 = SE-EU-01 |

Las otras tres preguntas usan el mismo método `valoracion`, con los mismos pares (SE-EU-17 a 22).

### 9.2 CC · d3, `atención == null || puntualidad == null || instalaciones == null || información == null`

| Fila | A | B | C | D | Resultado | Domina | Caso |
|---|---|---|---|---|---|---|---|
| 1 | true | – | – | – | true | A | CC-MC-02 = CC-EU-09 |
| 2 | false | true | – | – | true | B | CC-MC-03 = CC-EU-10 |
| 3 | false | false | true | – | true | C | CC-MC-04 = CC-EU-11 |
| 4 | false | false | false | true | true | D | CC-MC-05 = CC-EU-12 |
| 5 | false | false | false | false | false | todas | CC-MC-01 = CC-EU-01 |

### 9.3 Decisiones de dos condiciones

- `idCita == null || isBlank` y `dni == null || isBlank`. En SE, `null` (I3, D3) domina la primera condición; vacío o en blanco (I4, I5, D4) la segunda; I1 y D1 hacen las dos falsas. En CC, `null` es I5 y D4, y vacío o en blanco I3, I4 y D3.
- `comentario != null && length > 500` (CC): C7 (`null`) hace falsa la primera; C3 (499) hace falsa la segunda; C5 (501) las dos verdaderas.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | VL / CJ | Decisiones | MC/DC |
|---|---|---|---|---|---|---|
| SE / SK / EM | 21 609 000 / 4 / — | 31 / 4 / — | 40 | 6 VL, 4 CJ / — / 3 VL | 10 (= EU) | 3 (= EU) |
| RM / RS | — | 6 / 12 | — | — | 2 (= EU) | — |
| CE / CK | 7 / 1 | 7 / 1 | — | — | — | — |
| RE / RK | 22 / 1 | 9 / 1 | — | 3 CJ | 3 (= EU) | — |
| CC / CK | 612 500 / 2 | 17 / 2 | — | 1 VL, 4 CJ | 8 (= EU) | 5 (= EU) |
| HE / HU | 9 / 3 | 14 / 3 | — | 3 CJ | 3 (= EU) | — |
| VT | — | 14 | — | — | 1 (= EU) | — |

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4; los inválidos, solos.
- **Pairwise:** los 600 pares de SE entre valores válidos y estados del sistema.
- **Decisiones:** todas las de SE, RE, CC, HE y RS, con true y false.
- **MC/DC:** el rango de las valoraciones (SE), las cuatro preguntas sin responder (CC) y las decisiones de dos condiciones.
- **Valores límite (pesada):** valoraciones 0, 1, 2 / 4, 5, 6; comentario de 499, 500 y 501 caracteres.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Una encuesta por cita y solo de pruebas realizadas.** Reutiliza `CitaRepositorio` y `EstadoCita.REALIZADA` del CdU20: X recorre todos los estados de la cita.
- **Una cita de otro paciente es como una que no existe**, igual que en el CdU4: así no se revela si existe.
- **Orden de validación:** datos → cita → DNI → atención → puntualidad → instalaciones → información → comentario → cita y paciente → estado → encuesta previa → guardar. Por eso con el código sin corregir los casos con C9 daban NI(comentario) antes que END o CNE (SE-PW-03, 18, 27 y 36).
- **El servidor recorta el comentario pero lo medía sin recortar** (PF-1) y el cliente hacía lo mismo (PF-3).
- **Javalin y Jackson aceptan 3.5 como 3** (PF-2): solo lo descubre la conjetura de errores sobre la ruta.
- **El cliente se fía de que la respuesta esté completa** (PF-4 y PF-5), como pasaba en el CdU7.

---

## 11. Suposiciones del equipo

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | Qué preguntas tiene la encuesta | Cuatro: atención recibida, puntualidad, instalaciones e información recibida, de 1 (muy mal) a 5 (muy bien), y un comentario opcional | Lo habitual en encuestas de satisfacción sanitarias; la media se podrá usar en el CdU21 | Aceptada |
| S-2 | De qué se responde la encuesta | De una cita propia en estado REALIZADA (CdU20), una sola vez | Solo tiene sentido valorar una prueba hecha; evita encuestas duplicadas | Aceptada |
| S-3 | Plazo para responder | Sin plazo | La especificación no lo pide | Aceptada |
| S-4 | Cómo se identifica el paciente | Con su DNI, como en el CdU4, hasta que exista el inicio de sesión | Mismo criterio que el resto de casos de uso del paciente | Aceptada |
| S-5 | `"3"` (texto) como valoración | Se acepta como 3 | Es lo que hace Jackson por defecto con un número escrito como texto; no lleva a ningún error | Aceptada |
| PF-1 / PF-3 | El límite de 500 caracteres del comentario, ¿con o sin espacios en los extremos? | Sin ellos: se mide el comentario recortado, que es el que se guarda | Un paciente no ve los espacios; la columna `VARCHAR(500)` guarda el recortado | Aceptada y corregida |
| PF-2 | Una valoración con decimales | Se rechaza como petición mal formada | Una encuesta de 1 a 5 no tiene medios puntos; guardar 3 por 3.5 cambia la respuesta | Aceptada y corregida |

---

## Anexo A. Posibles fallos

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | El servidor rechaza un comentario de 500 caracteres si lleva espacios en los extremos | Se acepta y se guarda recortado | Suposición aceptada (apartado 11) | SE-CJ-01; SE-PW-03, 13, 18, 27 y 36 |
| PF-2 | La ruta acepta `3.5` como valoración y guarda un 3 | 400 PETICION_MAL_FORMADA | Suposición aceptada (apartado 11) | RE-CJ-01 y 02 |
| PF-3 | El cliente rechaza el mismo comentario que PF-1 | Se envía | El cliente aplica las mismas reglas que el servidor | CC-CJ-01 |
| PF-4 | El controlador del cliente muestra `null` o un texto vacío (y limpia el formulario) si el resultado no trae mensaje | Error de conexión | El usuario debe saber que no se ha podido guardar | CC-EU-17, CC-CJ-02 y 03 |
| PF-5 | El cliente HTTP da por válido un resultado sin mensaje (`{}`, `{"correcto":true}`, mensaje en blanco) | `ErrorComunicacionException` | `ClienteEncuestas`: la respuesta no es válida | HE-EU-07, 08 y 09 |

---

## Anexo B. Implementación (fase 2)

- Clases terminadas en `CdU9Test`, en el mismo paquete que la clase probada: `ServicioEncuestasImplCdU9Test` y `EncuestaRepositorioCdU9Test` (paquete `encuesta`), `ControladorEncuestasCdU9Test` y `RutasEncuestasCdU9Test` (servidor); `ControladorResponderEncuestaImplCdU9Test`, `ClienteEncuestasHttpCdU9Test` y `VentanaResponderEncuestaCdU9Test` (cliente).
- Agrupación con `@Nested` por criterio; `@ParameterizedTest` con `@CsvSource` o, para el pairwise de SE, `@CsvFileSource` sobre `servidor/src/test/resources/cdu9/se-pairwise.csv`. `@DisplayName` con el identificador del caso.
- Un intérprete (`comprobar`) prepara el escenario a partir de los códigos, ejecuta el caso y comprueba el resultado y la columna Post.
- Dobles manuales: repositorio de encuestas que falla según R, reloj fijo, servicio falso, cliente HTTP falso, vista falsa, un `HttpServer` del JDK y, para RS, una base de datos falsa hecha con `java.lang.reflect.Proxy` (`DataSource`, `Connection`, `PreparedStatement` y `ResultSet`). RE arranca Javalin en un puerto libre.

### JaCoCo en rutas con caracteres no ASCII

Igual que en el CdU22: si la ruta del proyecto tiene «º» (por ejemplo `3ºINGENIERIA INFORMATICA`), JaCoCo no genera el informe y se salta las reglas sin error. La cobertura del anexo C se midió en una ruta sin caracteres especiales.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Tests nuevos contra el código sin corregir: servidor 109 (101 pasan, 8 fallan); cliente 56 (49 pasan, 7 fallan). Todos los fallos son casos ⚠. La clase `EncuestaRepositorioCdU9Test` (16 tests) y CC-CJ-04 se añadieron después, para cubrir el repositorio MySQL y la rama del comentario `null`; pasan sin cambiar el código.

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-1 | SE-CJ-01; SE-PW-03, 13, 18, 27 y 36 | «El comentario no puede tener más de 500 caracteres.» con 500 caracteres y dos espacios |
| PF-2 | RE-CJ-01 y 02 | 201: guardaba 3 por 3.5 y 5 por 5.9 |
| PF-3 | CC-CJ-01 | El mismo mensaje que PF-1, sin llamar al servidor |
| PF-4 | CC-EU-17, CC-CJ-02 y 03 | Mostraba `ERROR(null)`, `EXITO(null)` o `EXITO(␣)`; en los dos últimos, además limpiaba el formulario |
| PF-5 | HE-EU-07, 08 y 09 | Devolvía `(false, null, null)` o `(true, null, null)` como respuesta válida |

### Fallos corregidos

| Código | Corrección | Casos que ahora pasan |
|---|---|---|
| PF-1 | `ServicioEncuestasImpl.comentario` recorta antes de medir | Los 6 de PF-1 |
| PF-2 | `RutasEncuestas` lee el cuerpo con un `ObjectMapper` propio con `ACCEPT_FLOAT_AS_INT` desactivado | RE-CJ-01 y 02 |
| PF-3 | `ControladorResponderEncuestaImpl` mide el comentario recortado | CC-CJ-01 |
| PF-4 | `ControladorResponderEncuestaImpl` muestra el error de conexión si el resultado no trae mensaje | CC-EU-17, CC-CJ-02 y 03 |
| PF-5 | `ClienteEncuestasHttp` lanza `ErrorComunicacionException` si el resultado es `null` o no trae mensaje | HE-EU-07, 08 y 09 |

Las entradas y los oráculos de los tests no se han cambiado.

### Fallos sin corregir: tests desactivados

Ninguno.

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| RE | d1: ahora el cuerpo `null` llega como `datos == null` y se rechaza en el mismo sitio | RE-EU-07 | RE-DC-01 |
| CC | d5 pasa a «resultado null o sin mensaje» | CC-EU-15 y 17, CC-CJ-02 y 03 | CC-DC-01 |
| HE | d2 pasa a «resultado null o sin mensaje» | HE-EU-04, 07, 08 y 09 | HE-EU-01 |

### Surefire (segunda ejecución)

| Clase nueva | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| `ServicioEncuestasImplCdU9Test` | 88 | 88 | 0 | 0 |
| `EncuestaRepositorioCdU9Test` | 16 | 16 | 0 | 0 |
| `ControladorEncuestasCdU9Test` | 8 | 8 | 0 | 0 |
| `RutasEncuestasCdU9Test` | 13 | 13 | 0 | 0 |
| `ControladorResponderEncuestaImplCdU9Test` | 24 | 24 | 0 | 0 |
| `ClienteEncuestasHttpCdU9Test` | 19 | 19 | 0 | 0 |
| `VentanaResponderEncuestaCdU9Test` | 14 | 14 | 0 | 0 |

En total, 125 tests nuevos en el servidor y 57 en el cliente, sin fallos. El resto de tests de los dos módulos sigue pasando.

### JaCoCo (segunda ejecución)

| Módulo | Clase | LINE | BRANCH | Regla (75 % LINE del equipo) |
|---|---|---|---|---|
| servidor | `ServicioEncuestasImpl` (crítica) | 42/42 (100 %) | 22/22 (100 %) | cumple |
| servidor | `ControladorEncuestas` | 10/10 (100 %) | — | cumple |
| servidor | `RutasEncuestas` | 18/18 (100 %) | 4/4 (100 %) | cumple |
| servidor | `EncuestaRepositorioEnMemoria` | 9/9 (100 %) | — | cumple |
| servidor | `EncuestaRepositorioMySql` | 46/57 (81 %) | 6/10 (60 %) | cumple |
| servidor | `Encuesta` | 2/2 (100 %) | — | cumple |
| cliente | `ControladorResponderEncuestaImpl` (crítica) | 34/34 (100 %) | 28/28 (100 %) | cumple |
| cliente | `ClienteEncuestasHttp` | 38/38 (100 %) | 10/10 (100 %) | cumple |
| cliente | `VentanaResponderEncuesta` | 65/65 (100 %) | 4/4 (100 %) | cumple |

Lo que falta en `EncuestaRepositorioMySql` es el constructor que lee las variables de entorno de MySQL (apartado 2).
