# CdU10 · Consultar pruebas históricas: diseño de las pruebas

Requisito: el médico consulta el historial de pruebas diagnósticas de un paciente: las realizadas (con imagen, informe y referencia PACS) y las solicitadas, con su estado.
Responsable: Lucas Cano · Iteración 1 (completado y probado en la iteración 2).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU22-diseno-pruebas.md` y `CdU11-diseno-pruebas.md`. Los apartados 1 a 11 describen el código **anterior** a las correcciones; lo que estas cambian está en el anexo C. Todos los DNI son ficticios (RGPD).

**Contexto.** El CdU10 no tiene entidades propias: reúne las imágenes del CdU17 (`ImagenRepositorio`) y las solicitudes del CdU25/CU12 (`SolicitudRepositorio`). Al preparar estas pruebas se vio que el CdU10 no se podía usar desde la aplicación: le faltaban la ruta REST, el cliente HTTP y la entrada del menú, y su ventana era Swing en lugar de JavaFX (D-008). Se completó en el primer commit de esta rama (`feat(cu10)`), antes de diseñar las pruebas.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D1`, `I2`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades: `SH` servicio, `SC` su constructor; `CS` controlador del servidor, `CC` su constructor; `KC` controlador del cliente, `KK` su constructor; `HC` cliente HTTP, `HK` su constructor; `VD` `obtenerDniPaciente`, `VP` `mostrarPruebas`, `VL` `limpiar`, `VE` `textoEstado`, `VF` `fecha` y `VB` `alPulsarBuscar` de la ventana. Criterios: `EU` each use, `PW` pairwise, `CJ` conjetura de errores.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos.
- `␣` es un espacio y `⇥` un tabulador.

---

## 1. Pseudocódigo

### 1.1 `ServicioHistorialPruebasImpl` (servidor)

```
constructor(imagenes, solicitudes)
    si imagenes es null    -> NullPointerException
    si solicitudes es null -> NullPointerException

consultarPruebasHistoricas(dni)
    d1: si dni es null O dni está en blanco -> DniPacienteInvalidoException("El DNI del paciente es obligatorio.")
    dni <- dni sin espacios en los extremos
    historial <- []
    para cada imagen de imagenes.buscarPorPaciente(dni):
        añadir (id, dni, tipo, "REALIZADA", informe, referencia PACS, fecha de creación)
    para cada solicitud de solicitudes.buscarPorPaciente(dni):
        añadir (id, dni, tipo, estado de la solicitud, "-", "-", sin fecha)
    ordenar historial por fecha descendente; las que no tienen fecha, al final (orden estable)
    devolver historial sin posibilidad de modificarlo
```

### 1.2 `ControladorHistorialPruebas` (servidor)

```
constructor(servicio)
    si servicio es null -> NullPointerException

consultarPruebasHistoricas(dni)
    intentar
        lista <- servicio.consultarPruebasHistoricas(dni)
        d1: si lista está vacía -> mensaje <- "El paciente <dni sin espacios> no tiene pruebas históricas registradas."
            si no               -> mensaje <- "Se han encontrado <n> pruebas históricas."
        devolver (true, mensaje, lista)
    si DniPacienteInvalidoException -> devolver (false, mensaje de la excepción, [])
```

### 1.3 `RutasHistorialPruebas` (servidor)

```
GET /historial?dniPaciente=<dni>
    resultado <- controlador.consultarPruebasHistoricas(parámetro dniPaciente)
    responder 200 si resultado.correcto, si no 400, con el resultado en JSON
```

### 1.4 `ControladorHistorialPruebasImpl` (cliente)

```
constructor(vista, cliente)
    si vista es null   -> NullPointerException
    si cliente es null -> NullPointerException

consultarPruebasHistoricas()
    dni <- vista.obtenerDniPaciente()
    d1: si dni es null O dni está en blanco -> vista.mostrarError(MENSAJE_DNI_VACIO) y terminar
    intentar
        resultado <- cliente.consultarPruebasHistoricas(dni sin espacios en los extremos)
        d2: si resultado.correcto
                vista.mostrarPruebas(resultado.pruebas)
                d3: si la lista está vacía -> vista.mostrarMensaje(resultado.mensaje)
            si no
                vista.mostrarPruebas([])
                vista.mostrarError(resultado.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)
```

### 1.5 `ClienteHistorialPruebasHttp.consultarPruebasHistoricas` (cliente)

```
constructor(url, http)
    si url es null  -> NullPointerException
    si http es null -> NullPointerException
    urlHistorial <- url sin barras finales + "/historial"

consultarPruebasHistoricas(dni)
    d1: texto <- si dni es null -> "" ; si no -> dni
    intentar
        petición <- GET urlHistorial?dniPaciente=<texto codificado> con Accept: application/json
        respuesta <- http.send(petición)
        d2: si código != 200 Y código != 400 -> ErrorComunicacionException
        resultado <- el cuerpo convertido a ResultadoHistorialPruebas
        d3: si resultado es null -> ErrorComunicacionException
        devolver resultado
    si IOException o IllegalArgumentException -> ErrorComunicacionException
    si InterruptedException -> volver a marcar el hilo como interrumpido; ErrorComunicacionException
```

### 1.6 `VentanaHistorialPruebas` (cliente)

```
obtenerDniPaciente()  -> texto del campo DNI sin espacios en los extremos ("" si es null)
mostrarPruebas(lista) -> la tabla muestra la lista, en el mismo orden
limpiar()             -> vacía el campo DNI y la tabla
alPulsarBuscar(acc)   -> al pulsar «Consultar historial» se ejecuta acc
textoEstado(estado)
    d4: si estado es null O está en blanco -> "-"
    devolver estado con "_" cambiado por espacio, en minúsculas y con la primera letra en mayúscula
fecha(fecha)
    d5: si fecha es null -> "Pendiente" ; si no -> fecha como dd/MM/yyyy HH:mm
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio que falla, servicio, cliente HTTP, `HttpClient` o vista falsos). En SH se usan los repositorios en memoria reales del CdU17 y del CdU25, envueltos para poder simular un fallo.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioHistorialPruebasImpl` (**método crítico**) | `consultarPruebasHistoricas` / constructor | SH / SC |
| servidor | `ControladorHistorialPruebas` | `consultarPruebasHistoricas` / constructor | CS / CC |
| cliente | `ControladorHistorialPruebasImpl` | `consultarPruebasHistoricas` / constructor | KC / KK |
| cliente | `ClienteHistorialPruebasHttp` | `consultarPruebasHistoricas` / constructor | HC / HK |
| cliente | `VentanaHistorialPruebas` | `obtenerDniPaciente` / `mostrarPruebas` / `limpiar` / `textoEstado` / `fecha` / `alPulsarBuscar` | VD / VP / VL / VE / VF / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioHistorialPruebas`, `ClienteHistorialPruebas`, `ControladorHistorialPruebas` (cliente) y `VistaHistorialPruebas` | No tienen código. Se prueban sus implementaciones. |
| Records `PruebaHistorica` y `ResultadoHistorialPruebas` (los dos módulos) | Solo datos. Aparecen como entradas y salidas de los casos. |
| `RutasHistorialPruebas` | Su método es privado y solo se alcanza arrancando Javalin: es prueba de integración. La cubre `RutasHistorialPruebasTest` (200 con datos, 200 sin pruebas y 400 con DNI ausente, vacío o en blanco). |
| `ImagenRepositorioMySql` y `SolicitudRepositorioMySql` | Son de otros casos de uso (CdU17, CdU25) y tienen sus propias pruebas. |
| `mostrarMensaje` y `mostrarError` de la ventana | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana y celdas de las columnas | No tienen una salida que fije el requisito. Las celdas usan `textoEstado` y `fecha`, que sí se prueban. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SH | `dni` (D) | `imagenes` y `solicitudes` inyectados | **Imágenes del paciente** (I) y **solicitudes del paciente** (S) guardadas; si los repositorios **responden o fallan** (R). Siempre hay además una imagen y una solicitud de otro paciente |
| SC | `imagenes`, `solicitudes` | — | — |
| CS | `dni` (J) | `servicio` inyectado | Respuesta del servicio (S) |
| CC | `servicio` | — | — |
| KC | — | `vista` y `cliente` inyectados | DNI que devuelve la vista (V); respuesta del cliente (C) |
| KK | `vista`, `cliente` | — | — |
| HC | `dni` (Q) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| HK | `url`, `http` | — | — |
| VD | — | texto del campo DNI (X) | — |
| VP | `lista` (L) | contenido previo de la tabla | — |
| VL | — | contenido de la ventana (O) | — |
| VE / VF | `estado` (E) / `fecha` (F) | — | — |
| VB | `accion` | — | — |

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite (variante pesada); **CJ** conjetura de errores.

### 4.1 SH · `ServicioHistorialPruebasImpl.consultarPruebasHistoricas`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | válida, con pruebas | **D1** `12345678Z` | CE |
| dni | válida tras normalizar | **D2** `␣12345678z␣` | CE, CJ |
| dni | inválida: ausente | **D3** null | CE, CJ |
| dni | inválida: vacío (longitud 0) | **D4** cadena vacía | CE, VL |
| dni | inválida: en blanco | **D5** un espacio | CE, VL (longitud 1) |
| dni | inválida: en blanco con otro carácter de espacio | **D6** `⇥` | CJ |
| dni | válida, con otro formato (NIE) | **D7** `X1234567L` | CJ (SUP-1) |
| imágenes del paciente | ninguna | **I0** | CE, VL (0) |
| imágenes del paciente | una | **I1** IMG-001, TAC, 10/05/2026 10:00 | VL (1) |
| imágenes del paciente | dos de fechas distintas, guardadas de la más antigua a la más reciente | **I2** IMG-001 (10/05) e IMG-002 (11/05/2026 09:00) | VL (2), CJ (el orden debe cambiar) |
| imágenes del paciente | una sin fecha | **I3** IMG-003, sin fecha de creación | CJ |
| solicitudes del paciente | ninguna | **S0** | CE, VL (0) |
| solicitudes del paciente | una pendiente | **S1** SOL-001, PENDIENTE | CE |
| solicitudes del paciente | una citada | **S2** SOL-002, CITADA | CE |
| solicitudes del paciente | las dos | **S3** SOL-001 y SOL-002, en ese orden | VL (2) |
| repositorios | responden | **R1** | CE |
| repositorios | falla el de imágenes | **R2** `buscarPorPaciente` lanza `IllegalStateException` | CJ |
| repositorios | falla el de solicitudes | **R3** `buscarPorPaciente` lanza `IllegalStateException` | CJ |

| Salida | Significado |
|---|---|
| `OK(n)` + lista de ids y estados | lista con n pruebas en el orden indicado; de cada una se comprueban todos los campos (las realizadas con los datos de su imagen; las solicitadas con informe «-», PACS «-» y sin fecha) |
| `DI` | `DniPacienteInvalidoException` con «El DNI del paciente es obligatorio.» (A1) |
| `ISE` | `IllegalStateException` del repositorio (la trata el controlador) |

Postcondiciones de todos los casos: **PC1** la consulta no modifica los repositorios; **PC2** la lista devuelta no se puede modificar; **PC3** no aparece ninguna prueba del otro paciente.

### 4.2 SC, CC, KK y HK · constructores

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| `imagenes`, `solicitudes`, `servicio`, `vista`, `cliente`, `url`, `http` (cada uno) | válida / inválida | un objeto / null | CE, CJ |
| `url` | con barras al final | `http://localhost:7070//` | CJ |

### 4.3 CS · `ControladorHistorialPruebas.consultarPruebasHistoricas`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | presente | **J1** `12345678Z` | CE |
| dni | con espacios | **J2** `␣12345678Z␣` | CE, CJ |
| dni | ausente | **J3** null | CE, CJ |
| servicio | sin pruebas | **S1** lista vacía | CE, VL (0) |
| servicio | una | **S2** 1 prueba | VL (1, singular) |
| servicio | varias | **S3** 2 pruebas | VL (2, plural) |
| servicio | DNI rechazado | **S4** lanza `DniPacienteInvalidoException` | CE |
| servicio | fallo de la base de datos | **S5** lanza `IllegalStateException("detalle interno")` | CJ |
| servicio | fallo no previsto | **S6** lanza `NullPointerException` | CJ |

Salidas: `(true, «El paciente 12345678Z no tiene pruebas históricas registradas.», [])` (S1); `(true, «Se ha encontrado 1 prueba histórica.», 1)` (S2); `(true, «Se han encontrado 2 pruebas históricas.», 2)` (S3); `(false, mensaje del servicio)` (S4); `(false, «No se ha podido consultar el historial de pruebas. Inténtelo de nuevo más tarde.»)` sin detalles internos (S5, SUP-3); `NullPointerException` propagada (S6).

### 4.4 KC · `ControladorHistorialPruebasImpl.consultarPruebasHistoricas`

Mismos valores que el CdU11 (V1 a V5 para el DNI de la vista; C1 dos pruebas, C2 lista vacía con mensaje, C3 rechazo, C4 `ErrorComunicacionException`, C5 null ⚠ PF-4). Salidas sobre la vista: `TABLA`, `VACÍA+MSG`, `VACÍA+ERR`, `SIN_CONEXIÓN` (aviso y la tabla no cambia) y `DNI_VACÍO` (aviso, no se llama al cliente y la tabla no cambia).

### 4.5 HC · `ClienteHistorialPruebasHttp.consultarPruebasHistoricas`

Mismos valores que el CdU11: **Q1** `12345678Z`, **Q2** null (`dniPaciente=`), **Q3** `12␣34&x` (`dniPaciente=12+34%26x`); **H1** 200 con dos pruebas (una con un campo desconocido, que se ignora), **H2** 200 sin pruebas, **H3** 400, **H4** 199, **H5** 201, **H6** 399, **H7** 401, **H8** 500, **H9** 200 con cuerpo `null`, **H10** 200 con HTML, **H11** `IOException`, **H12** `InterruptedException`. Además, **HC-CJ-01**: URL sin `http://`. Salidas: `RES` (el resultado igual campo a campo al JSON, fechas incluidas) o `ECOM`; con H12 el hilo queda interrumpido. En todos: una sola petición `GET /historial` con `Accept: application/json`.

### 4.6 Ventana

| Unidad | Clase de equivalencia | Valor | Resultado | Técnica |
|---|---|---|---|---|
| VD | DNI / con espacios / vacío / solo espacios | **X1** `12345678Z`, **X2** `␣␣12345678Z␣`, **X3** cadena vacía, **X4** `␣␣` | `12345678Z`, `12345678Z`, cadena vacía, cadena vacía | CE, VL, CJ |
| VP | sin pruebas (con la tabla llena antes) / una / dos | **L1**, **L2**, **L3** | tabla vacía / 1 fila / 2 filas en el orden recibido | CE, VL |
| VL | con datos / ya vacía | **O1**, **O2** | DNI y tabla vacíos | CE |
| VE | ausente / vacío / en blanco | **E1** null, **E2** cadena vacía, **E3** `␣` | `-` | CE, CJ |
| VE | un carácter / estados | **E4** `A`, **E5** `REALIZADA`, **E6** `PENDIENTE`, **E7** `CITADA` | `A`, `Realizada`, `Pendiente`, `Citada` | VL, CE |
| VF | sin fecha / fecha / día, mes y hora mínimos | **F1** null, **F2** 10/05/2026 10:00, **F3** 01/01/2027 00:00 | `Pendiente`, `10/05/2026 10:00`, `01/01/2027 00:00` | CE, VL |
| VB | se pulsa el botón | — | la acción se ejecuta una vez | CE |

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SH | 7 (D) × 4 (I) × 4 (S) × 3 (R) | 336 |
| SC / CC / KK / HK | 2 × 2 / 2 / 2 × 2 / 2 × 2 | 4 / 2 / 4 / 4 |
| CS | 3 × 6 | 18 |
| KC | 5 × 5 | 25 |
| HC | 3 × 12 | 36 |
| VD / VP / VL / VE / VF / VB | una variable cada uno | 4 / 3 / 2 / 7 / 3 / 1 |

---

## 6. Each use

Igual que en el CdU22 y el CdU11, **los valores válidos se combinan entre sí y cada valor inválido va solo**. Además, **los DNI inválidos van con R2** (falla el repositorio de imágenes): si el servicio consultara el repositorio antes de validar el DNI, saldría `ISE` en vez de `DI`.

### 6.1 SH

Los casos y sus resultados están también en `servidor/src/test/resources/cdu10/sh-eachuse.csv`. Los resultados esperados se calcularon con un oráculo aparte, escrito a partir del requisito y no del código.

| Id | Objetivo | D | I | S | R | Resultado esperado (en orden) |
|---|---|---|---|---|---|---|
| SH-EU-01 | Una prueba realizada y una solicitada (flujo principal) | D1 | I1 | S1 | R1 | OK(2): IMG-001 realizada, SOL-001 pendiente |
| SH-EU-02 | DNI con espacios y minúscula; dos realizadas por fecha y dos solicitadas en orden de registro | D2 | I2 | S3 | R1 | OK(4): IMG-002 realizada, IMG-001 realizada, SOL-001 pendiente, SOL-002 citada |
| SH-EU-03 | Prueba realizada sin fecha: va al final y antes que las solicitadas | D1 | I3 | S2 | R1 | OK(2): IMG-003 realizada, SOL-002 citada |
| SH-EU-04 | El paciente no tiene pruebas (A2) | D1 | I0 | S0 | R1 | OK(0): lista vacía |
| SH-EU-05 | Solo pruebas realizadas: de la más reciente a la más antigua | D1 | I2 | S0 | R1 | OK(2): IMG-002 realizada, IMG-001 realizada |
| SH-EU-06 | NIE sin pruebas: no se valida el formato (SUP-1) | D7 | I1 | S1 | R1 | OK(0): lista vacía |
| SH-EU-07 | DNI null (A1) | D3 | I1 | S1 | R2 | DI |
| SH-EU-08 | DNI vacío (A1) | D4 | I1 | S1 | R2 | DI |
| SH-EU-09 | DNI con un espacio (A1) | D5 | I1 | S1 | R2 | DI |
| SH-EU-10 | DNI con un tabulador (A1) | D6 | I1 | S1 | R2 | DI |
| SH-EU-11 | Falla el repositorio de imágenes | D1 | I1 | S1 | R2 | ISE |
| SH-EU-12 | Falla el repositorio de solicitudes | D1 | I1 | S1 | R3 | ISE |

### 6.2 Resto de unidades

En CS, KC y HC (dos variables), each use es un subconjunto de los casos pairwise del apartado 7, que en estas unidades coinciden con el producto cartesiano. En la ventana (una variable), each use es el conjunto de valores del apartado 4.6.

---

## 7. Pairwise

### 7.1 SH

Generado con PICT 3.7 (`pict CdU10-SH.pict.txt /r:3`) y comprobado con un programa aparte: los **28 casos** cubren los **117 pares**. Es el mínimo posible, porque cada par (D, I) necesita un caso distinto (7 × 4). Con la semilla (`/e:CdU10-SH.semilla.txt`), PICT no añade ningún caso. Fichero: `servidor/src/test/resources/cdu10/sh-pairwise.csv`.

| Id | D | I | S | R | Resultado esperado (en orden) |
|---|---|---|---|---|---|
| SH-PW-01 | D1 | I0 | S0 | R3 | ISE |
| SH-PW-02 | D1 | I1 | S3 | R1 | OK(3): IMG-001 realizada, SOL-001 pendiente, SOL-002 citada |
| SH-PW-03 | D1 | I2 | S2 | R2 | ISE |
| SH-PW-04 | D1 | I3 | S1 | R2 | ISE |
| SH-PW-05 | D2 | I0 | S1 | R1 | OK(1): SOL-001 pendiente |
| SH-PW-06 | D2 | I1 | S2 | R3 | ISE |
| SH-PW-07 | D2 | I2 | S3 | R2 | ISE |
| SH-PW-08 | D2 | I3 | S0 | R3 | ISE |
| SH-PW-09 | D3 | I0 | S3 | R1 | DI |
| SH-PW-10 | D3 | I1 | S0 | R2 | DI |
| SH-PW-11 | D3 | I2 | S2 | R3 | DI |
| SH-PW-12 | D3 | I3 | S1 | R1 | DI |
| SH-PW-13 | D4 | I0 | S1 | R2 | DI |
| SH-PW-14 | D4 | I1 | S0 | R3 | DI |
| SH-PW-15 | D4 | I2 | S2 | R1 | DI |
| SH-PW-16 | D4 | I3 | S3 | R3 | DI |
| SH-PW-17 | D5 | I0 | S3 | R1 | DI |
| SH-PW-18 | D5 | I1 | S1 | R3 | DI |
| SH-PW-19 | D5 | I2 | S0 | R1 | DI |
| SH-PW-20 | D5 | I3 | S2 | R2 | DI |
| SH-PW-21 | D6 | I0 | S3 | R2 | DI |
| SH-PW-22 | D6 | I1 | S2 | R3 | DI |
| SH-PW-23 | D6 | I2 | S1 | R3 | DI |
| SH-PW-24 | D6 | I3 | S0 | R1 | DI |
| SH-PW-25 | D7 | I0 | S2 | R3 | ISE |
| SH-PW-26 | D7 | I1 | S0 | R2 | ISE |
| SH-PW-27 | D7 | I2 | S3 | R2 | ISE |
| SH-PW-28 | D7 | I3 | S1 | R1 | OK(0): lista vacía |

### 7.2 CS · controlador del servidor (J × S)

| Id | J | S | Resultado esperado |
|---|---|---|---|
| CS-PW-01 / 07 | J1 / J2 | S1 | (true, «El paciente 12345678Z no tiene pruebas históricas registradas.», []) |
| CS-PW-02 / 08 / 14 | J1 / J2 / J3 | S2 | (true, «Se ha encontrado 1 prueba histórica.», 1) ⚠ PF-1 |
| CS-PW-03 / 09 / 15 | J1 / J2 / J3 | S3 | (true, «Se han encontrado 2 pruebas históricas.», 2) |
| CS-PW-04 / 10 / 16 | J1 / J2 / J3 | S4 | (false, «El DNI del paciente es obligatorio.», []) |
| CS-PW-05 / 11 / 17 | J1 / J2 / J3 | S5 | (false, error genérico sin «detalle interno», []) ⚠ PF-2 |
| CS-PW-06 / 12 / 18 | J1 / J2 / J3 | S6 | `NullPointerException` |
| CS-PW-13 | J3 | S1 | (true, «El paciente no tiene pruebas históricas registradas.», []) ⚠ PF-3 |

### 7.3 KC · controlador del cliente (V × C)

Los 25 casos KC-PW-01 a 25, con la misma numeración que en el CdU11: V1 y V2 con C1 a C5 dan `TABLA`, `VACÍA+MSG`, `VACÍA+ERR`, `SIN_CONEXIÓN` y `SIN_CONEXIÓN` (⚠ PF-4 en KC-PW-05 y 10); V3, V4 y V5 con cualquier C dan `DNI_VACÍO`.

### 7.4 Constructores

SC-PW-01 a 04, KK-PW-01 a 04 y HK-EU-01 a 03: con todos los parámetros se crea el objeto y funciona; con cualquiera a null, `NullPointerException`. HK además comprueba que la barra final de la URL se quita.

### 7.5 HC · cliente HTTP (Q × H)

Los 36 casos HC-PW-01 a 36, en el orden Q1 con H1 a H12, Q2 con H1 a H12 y Q3 con H1 a H12. El resultado depende solo de H: `RES` con H1, H2 y H3; `ECOM` con H4 a H12. La consulta enviada depende solo de Q.

---

## 8. Cobertura de decisiones

| Unidad | Decisión | true | false |
|---|---|---|---|
| SH | d1 `dni == null \|\| dni.isBlank()` | SH-EU-07 | SH-EU-01 |
| SH | bucle de imágenes (0 / 1 / más vueltas) | SH-EU-01 (1), SH-EU-02 (2) | SH-EU-04 (0) |
| SH | bucle de solicitudes (0 / 1 / más vueltas) | SH-EU-01 (1), SH-EU-02 (2) | SH-EU-05 (0) |
| SH | orden: fecha presente / ausente | SH-EU-02 | SH-EU-03 |
| CS | d1 lista vacía | CS-PW-01 | CS-PW-03 |
| KC | d1 `dni == null \|\| dni.isBlank()` | KC-PW-11 | KC-PW-01 |
| KC | d2 `resultado.correcto` | KC-PW-01 | KC-PW-03 |
| KC | d3 lista vacía | KC-PW-02 | KC-PW-01 |
| HC | d1 `dni == null` | HC-PW-13 | HC-PW-01 |
| HC | d2 `código != 200 && código != 400` | HC-PW-08 | HC-PW-01 |
| HC | d3 `resultado == null` | HC-PW-09 | HC-PW-01 |
| VE | d4 `estado == null \|\| estado.isBlank()` | VE-EU-01 | VE-EU-05 |
| VF | d5 `fecha == null` | VF-EU-01 | VF-EU-02 |

Todos estos casos están en los apartados 6 y 7: la cobertura de decisiones no añade casos.

---

## 9. MC/DC

Para dos condiciones bastan 3 casos. Java evalúa en cortocircuito, así que la combinación que no se evalúa se marca con «–».

### 9.1 `A || B` (A: es null; B: está en blanco)

| Decisión | A=T, B=– | A=F, B=T | A=F, B=F |
|---|---|---|---|
| SH d1 | SH-EU-07 (D3) | SH-EU-09 (D5) | SH-EU-01 (D1) |
| KC d1 | KC-PW-11 (V3) | KC-PW-21 (V5) | KC-PW-01 (V1) |
| VE d4 | VE-EU-01 (E1) | VE-EU-03 (E3) | VE-EU-05 (E5) |

### 9.2 HC d2 · `código != 200 && código != 400`

| A (≠ 200) | B (≠ 400) | Resultado | Caso |
|---|---|---|---|
| true | true | true → `ECOM` | HC-PW-08 (500) |
| false | – | false → se lee el cuerpo | HC-PW-01 (200) |
| true | false | false → se lee el cuerpo | HC-PW-03 (400) |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Implementados |
|---|---|---|---|---|
| SH | 336 | 12 | 28 | 40 |
| SC / CC / KK / HK | 4 / 2 / 4 / 4 | — | — | 1 / 1 / 1 / 1 (con varias comprobaciones) |
| CS | 18 | 6 | 18 | 18 |
| KC | 25 | 5 | 25 | 25 |
| HC | 36 | 12 | 36 | 37 (+ URL sin esquema) |
| Ventana | 20 | 20 | — | 18 (VF en un solo test) |

### Cómo ha influido la implementación

- **El DNI se valida antes que nada.** En SH, 16 de los 28 casos pairwise tienen un DNI inválido y acaban en `DI`, y 9 más acaban en `ISE` porque falla un repositorio: solo 3 llegan a comprobar el orden. Each use lo compensa con 6 casos válidos que recorren todos los valores de I y S (SH-EU-01 a 06).
- **Orden estable.** Las solicitudes no tienen fecha, así que su orden depende de cómo las devuelve el repositorio y de que la ordenación sea estable. Por eso I2 guarda las imágenes de la más antigua a la más reciente (el servicio tiene que invertirlas) y S3 comprueba que las solicitudes conservan su orden (SUP-2).
- **Reutilización.** El CdU10 reutiliza los repositorios del CdU17 y del CdU25. Al conectar el CdU10 en `Servidor` se comparte la misma instancia del repositorio de imágenes, para que el historial vea las imágenes que crea el CdU17.
- **Código nuevo.** La ruta, el cliente HTTP y la ventana JavaFX se escribieron siguiendo el CdU11, ya corregido, y no fallaron en la primera ejecución.

---

## 11. Suposiciones

| Código | Qué no fija el requisito | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SUP-1 | Si la consulta valida el formato del DNI | No lo valida: un NIE o un DNI mal escrito no tiene pruebas y se informa con A2 | Es una consulta; el CdU11 hace lo mismo | Aceptada |
| SUP-2 | Orden de las pruebas sin fecha | Al final, en el orden en que se registraron: primero las realizadas sin fecha y después las solicitadas | Las solicitadas aún no tienen fecha; lo más reciente va primero | Aceptada |
| SUP-3 | Qué responde el controlador si falla la base de datos | `(false, «No se ha podido consultar el historial de pruebas. Inténtelo de nuevo más tarde.»)` sin detalles internos | Igual que el CdU11; sin esto la ruta devolvía un 500 sin mensaje | Aceptada y corregida |
| SUP-4 | Qué hace el controlador del servidor con un DNI null si el servicio no lo rechaza | Mensaje sin el DNI | Igual que el CdU11 (SUP-2) | Aceptada y corregida |
| SUP-5 | Qué hace el controlador del cliente si recibe null | Aviso de sin conexión | Igual que el CdU11 (SUP-3) | Aceptada y corregida |

---

## Anexo A. Posibles fallos

Encontrados leyendo el código antes de ejecutarlo.

| Código | Posible fallo | Resultado correcto | Casos |
|---|---|---|---|
| PF-1 | Con una sola prueba el mensaje es «Se han encontrado 1 pruebas históricas.» | «Se ha encontrado 1 prueba histórica.» | CS-PW-02, 08 y 14 |
| PF-2 | Si falla la base de datos, el controlador del servidor deja escapar la `IllegalStateException` y la ruta responde 500 sin mensaje para el usuario | `(false, error genérico)` (SUP-3) | CS-PW-05, 11 y 17 |
| PF-3 | Con DNI null y lista vacía, el controlador del servidor lanza `NullPointerException` al montar el mensaje | Mensaje sin el DNI (SUP-4) | CS-PW-13 |
| PF-4 | Si el cliente devuelve null, el controlador del cliente lanza `NullPointerException` | Aviso de sin conexión (SUP-5) | KC-PW-05 y 10 |

## Anexo B. Implementación (fase 2)

- Los casos van agrupados con `@Nested` por técnica (Each use, Pairwise, Conjetura de errores y Posibles fallos), igual que el CdU22, y cada test lleva en `@DisplayName` el identificador del caso.
- Clases nuevas terminadas en `CdU10Test`: `ServicioHistorialPruebasImplCdU10Test` y `ControladorHistorialPruebasCdU10Test` (servidor); `ControladorHistorialPruebasImplCdU10Test`, `ClienteHistorialPruebasHttpCdU10Test` y `VentanaHistorialPruebasCdU10Test` (cliente). Además, la prueba de integración `RutasHistorialPruebasTest`.
- Los casos de SH se leen de `servidor/src/test/resources/cdu10/sh-eachuse.csv` y `sh-pairwise.csv`. Los ⚠ van en métodos aparte (`posibleFallo...`).
- El cliente HTTP falso es una copia del `HttpClientFalso` del CdU13 (con el arreglo del CdU11 para `GET`), porque el original es privado de su paquete.
- Los tests anteriores del CU10 (`ServicioHistorialPruebasImplTest` y `ControladorHistorialPruebasImplTest`) se mantienen y ahora llevan `@DisplayName`.
- `VentanaHistorialPruebasCdU10Test` se omite donde no hay pantalla, como en GitHub Actions.

## Anexo C. Resultados de la ejecución

### C.1 Primera ejecución (código sin corregir)

| Clase de prueba | Ejecuciones | Correctas | Fallidas | Fallos |
|---|---|---|---|---|
| `ServicioHistorialPruebasImplCdU10Test` (SH, SC) | 41 | 41 | 0 | — |
| `ControladorHistorialPruebasCdU10Test` (CS, CC) | 19 | 12 | 7 | CS-PW-02, 08, 14 (PF-1): «Se han encontrado 1 pruebas históricas.»; CS-PW-05, 11, 17 (PF-2): `IllegalStateException: detalle interno`; CS-PW-13 (PF-3): `NullPointerException` |
| `ClienteHistorialPruebasHttpCdU10Test` (HC, HK) | 38 | 38 | 0 | — |
| `ControladorHistorialPruebasImplCdU10Test` (KC, KK) | 26 | 24 | 2 | KC-PW-05 y 10 (PF-4): `NullPointerException` en `resultado.correcto()` |
| `VentanaHistorialPruebasCdU10Test` (vista) | 18 | 18 | 0 | — |

Los fallos son exactamente los cuatro previstos en el anexo A.

### C.2 Correcciones

| Código | Clase | Cambio |
|---|---|---|
| PF-1 | `ControladorHistorialPruebas` (servidor) | Mensaje en singular con una sola prueba |
| PF-2 | `ControladorHistorialPruebas` (servidor) | Captura `IllegalStateException` y devuelve `ERROR_INTERNO` |
| PF-3 | `ControladorHistorialPruebas` (servidor) | Con DNI null el mensaje no lleva el DNI |
| PF-4 | `ControladorHistorialPruebasImpl` (cliente) | Una respuesta null se trata como sin conexión |

### C.3 Segunda ejecución (tras las correcciones)

| Clase de prueba | Ejecuciones | Correctas | Fallidas |
|---|---|---|---|
| `ServicioHistorialPruebasImplCdU10Test` | 41 | 41 | 0 |
| `ControladorHistorialPruebasCdU10Test` | 19 | 19 | 0 |
| `ClienteHistorialPruebasHttpCdU10Test` | 38 | 38 | 0 |
| `ControladorHistorialPruebasImplCdU10Test` | 26 | 26 | 0 |
| `VentanaHistorialPruebasCdU10Test` | 18 | 18 | 0 |
| **Total CdU10 (diseño)** | **142** | **142** | **0** |

Regresión: `ServicioHistorialPruebasImplTest` (3/3), `ControladorHistorialPruebasImplTest` (3/3) y la prueba de integración `RutasHistorialPruebasTest` (5/5) pasan. `mvn verify` del proyecto completo: BUILD SUCCESS, sin fallos, y reglas de cobertura de JaCoCo cumplidas.

Cobertura JaCoCo del CdU10: *(pegar aquí el porcentaje tras `mvn verify` desde una carpeta sin «º»)*.
