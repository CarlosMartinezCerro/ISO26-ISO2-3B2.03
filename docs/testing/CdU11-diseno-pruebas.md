# CdU11 · Consultar prueba de seguimiento periódica: diseño de las pruebas

Requisito: RF-06, los pacientes y los médicos consultan las pruebas de seguimiento y las revisiones periódicas.
Responsable: Lucas Cano · Iteración 2 · Issues #64 (padre), #62 (servidor) y #63 (cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU22-diseno-pruebas.md`. Los apartados 1 a 11 describen el código **anterior** a las correcciones; lo que estas cambian está en el anexo C. Todos los DNI son ficticios (RGPD).

**Contexto.** El CdU11 no tiene entidades propias: consulta las solicitudes de seguimiento que crea el CdU13 (`ServicioSolicitudSeguimiento.buscarPorPaciente`) y valida el DNI igual que el CdU10 (D-011). Por eso las precondiciones de los casos se preparan con el servicio real del CdU13.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D1`, `K3`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades: `SS` servicio, `SD` su método `describir`, `SC` sus constructores; `CS` controlador del servidor, `CC` su constructor; `KC` controlador del cliente, `KK` su constructor; `HC` cliente HTTP (`consultarSeguimientos`); `VD` `obtenerDniPaciente`, `VS` `mostrarSeguimientos`, `VL` `limpiar`, `VE` `textoEstado`, `VF` `fecha` y `VB` `alPulsarConsultar` de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `PF` posible fallo.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos.
- **= ID**: mismas entradas que otro caso de este documento; se implementa una sola vez.
- `␣` es un espacio y `⇥` un tabulador.

---

## 1. Pseudocódigo

### 1.1 `ServicioConsultaSeguimientoImpl` (servidor)

```
constructor(solicitudes)            -> constructor(solicitudes, reloj del sistema)
constructor(solicitudes, reloj)
    si solicitudes es null -> NullPointerException
    si reloj es null       -> NullPointerException

consultarSeguimientos(dni)
    d1: si dni es null O dni está en blanco -> DniPacienteInvalidoException(DNI_OBLIGATORIO)
    hoy <- fecha de hoy según el reloj
    lista <- para cada solicitud de solicitudes.buscarPorPaciente(dni sin espacios en los extremos):
                 resumir(solicitud, hoy)
    ordenar lista: primero por próxima fecha ascendente (las nulas al final),
                   después por fecha de fin descendente
    devolver lista

resumir(solicitud, hoy)
    proxima <- menor fecha prevista de las repeticiones tal que d2: NO es anterior a hoy
               (null si no hay ninguna)
    fin     <- mayor fecha prevista de las repeticiones
    citadas <- número de repeticiones con d4: estado == CITADA
    d3: estado <- si proxima es null -> FINALIZADO; si no -> EN_CURSO
    devolver (id, dni paciente, dni médico, tipo, indicación, prioridad,
              describir(periodicidad), inicio, fin, nº repeticiones, citadas, proxima, estado,
              repeticiones)

describir(periodicidad)
    d6: una <- periodicidad.cada == 1
    d5: según la unidad: DIAS -> "día"/"días"; SEMANAS -> "semana"/"semanas"; MESES -> "mes"/"meses"
    si una -> "Cada <unidad>"; si no -> "Cada <cada> <unidad>"
```

### 1.2 `ControladorConsultaSeguimientos` (servidor)

```
constructor(servicio)
    si servicio es null -> NullPointerException

consultarSeguimientos(dni)
    intentar
        lista <- servicio.consultarSeguimientos(dni)
        d1: si lista está vacía -> mensaje <- "El paciente <dni sin espacios> no tiene pruebas de seguimiento periódicas."
        d2: si no, si lista tiene 1 -> "Se ha encontrado 1 prueba de seguimiento periódica."
            si no                   -> "Se han encontrado <n> pruebas de seguimiento periódicas."
        devolver (true, mensaje, lista)
    si DniPacienteInvalidoException -> devolver (false, mensaje de la excepción, [])
    si IllegalStateException        -> devolver (false, ERROR_INTERNO, [])
```

### 1.3 `ControladorConsultarSeguimientosImpl` (cliente)

```
constructor(vista, cliente)
    si vista es null   -> NullPointerException
    si cliente es null -> NullPointerException

consultarSeguimientos()
    dni <- vista.obtenerDniPaciente()
    d1: si dni es null O dni está en blanco -> vista.mostrarError(MENSAJE_DNI_VACIO) y terminar
    intentar
        resultado <- cliente.consultarSeguimientos(dni sin espacios en los extremos)
        d2: si resultado.correcto
                vista.mostrarSeguimientos(resultado.seguimientos)
                d3: si la lista está vacía -> vista.mostrarMensaje(resultado.mensaje)
            si no
                vista.mostrarSeguimientos([])
                vista.mostrarError(resultado.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION del CdU10)
```

### 1.4 `ClienteSeguimientosHttp.consultarSeguimientos` (cliente)

El constructor y `solicitar` son del CdU13 y se prueban en su diseño.

```
consultarSeguimientos(dni)
    d1: texto <- si dni es null -> "" ; si no -> dni
    uri <- urlSeguimientos + "?dniPaciente=" + texto codificado en UTF-8 para URL
    petición <- GET uri con cabecera Accept: application/json
    intentar
        respuesta <- http.send(petición)
        d2: si código != 200 Y código != 400 -> ErrorComunicacionException
        devolver el cuerpo convertido a ResultadoConsultaSeguimientos
    si IOException          -> ErrorComunicacionException
    si InterruptedException -> volver a marcar el hilo como interrumpido; ErrorComunicacionException
```

### 1.5 `VentanaConsultarSeguimientos` (cliente)

```
obtenerDniPaciente()
    devolver el texto del campo DNI sin espacios en los extremos ("" si el texto es null)

mostrarSeguimientos(lista)
    tabla de seguimientos <- lista
    d4: si lista está vacía -> tabla de repeticiones <- []
        si no               -> seleccionar el primero (al cambiar la selección se ejecuta mostrarRepeticiones)

mostrarRepeticiones(seguimiento)                 (al cambiar la selección)
    d5: si seguimiento es null -> tabla de repeticiones <- [] ; si no -> sus repeticiones

limpiar()
    vaciar el campo DNI y las dos tablas

alPulsarConsultar(accion)
    al pulsar el botón «Consultar seguimientos» se ejecuta accion

textoEstado(estado)
    d2: si estado es null O está en blanco -> "-"
    devolver estado con "_" cambiado por espacio, en minúsculas y con la primera letra en mayúscula

fecha(fecha)
    d3: si fecha es null -> "-" ; si no -> fecha como dd/MM/yyyy
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio que falla, servicio, cliente HTTP, `HttpClient` o vista falsos). La excepción es el servicio del CdU13, que se usa real porque es como se crean los seguimientos en la aplicación.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioConsultaSeguimientoImpl` (**método crítico**) | `consultarSeguimientos`, con su privado `resumir` | SS |
| servidor | `ServicioConsultaSeguimientoImpl` | `describir` / constructores | SD / SC |
| servidor | `ControladorConsultaSeguimientos` | `consultarSeguimientos` / constructor | CS / CC |
| cliente | `ControladorConsultarSeguimientosImpl` | `consultarSeguimientos` / constructor | KC / KK |
| cliente | `ClienteSeguimientosHttp` | `consultarSeguimientos` | HC |
| cliente | `VentanaConsultarSeguimientos` | `obtenerDniPaciente` / `mostrarSeguimientos` / `limpiar` / `textoEstado` / `fecha` / `alPulsarConsultar` | VD / VS / VL / VE / VF / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioConsultaSeguimiento`, `ClienteConsultaSeguimientos`, `ControladorConsultarSeguimientos` y `VistaConsultarSeguimientos` | No tienen código. Se prueban sus implementaciones y su Javadoc se usa como oráculo. |
| Records `SeguimientoPeriodico`, `ResultadoConsultaSeguimientos` y `RepeticionSeguimiento` (los dos módulos) | Solo datos. Aparecen como entradas y salidas de los casos. |
| `RutasConsultaSeguimientos` | Su método es privado y solo se alcanza arrancando Javalin: es prueba de integración. Ya la cubre `RutasConsultaSeguimientosTest` (de extremo a extremo con el `POST` del CdU13). |
| Constructor y `solicitar` de `ClienteSeguimientosHttp` | Son del CdU13 y están en su diseño de pruebas. |
| Rama `fin <- fecha de inicio` cuando no hay repeticiones | El contrato del CdU13 obliga a que haya al menos una repetición, así que no se puede alcanzar con datos válidos. |
| `mostrarMensaje` y `mostrarError` de la ventana | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana y celdas de las columnas | No tienen una salida que fije el requisito. Las celdas solo se calculan al dibujar la tabla en pantalla. |
| `obtenerDniPaciente` con el texto null | Escribir en un campo de texto no produce null; solo se podría con `setText(null)`, que no hace ningún llamador. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SS | `dni` (D) | `solicitudes` y `reloj` inyectados | **Fecha de hoy** según el `Clock`, relativa a las repeticiones (K). **Estado del repositorio del CdU13** (R). Del seguimiento del caso: repeticiones **citadas** (C), **cada** (P) y **unidad** (U) de la periodicidad |
| SD | `periodicidad`: cada (P) y unidad (U) | — | — |
| SC | `solicitudes`, `reloj` | — | — |
| CS | `dni` (J) | `servicio` inyectado | Respuesta del servicio (S) |
| CC | `servicio` | — | — |
| KC | — | `vista` y `cliente` inyectados | DNI que devuelve la vista (V); respuesta del cliente (C) |
| KK | `vista`, `cliente` | — | — |
| HC | `dni` (Q) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| VD | — | texto del campo DNI (X) | — |
| VS | `lista` (L) | contenido previo de las tablas | — |
| VL | — | contenido de los campos (O) | — |
| VE / VF | `estado` (E) / `fecha` (F) | — | — |
| VB | `accion` | — | — |

En SS, el seguimiento del caso empieza el **31/01/2027** (valor de conjetura de errores: fin de mes) y tiene **3 repeticiones**, r1, r2 y r3, que el CdU13 calcula desde la fecha de inicio (inicio + cada × n). La fecha de hoy se expresa respecto a r1 y r3, así que vale para cualquier periodicidad.

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite (variante pesada: el límite, el valor adyacente de la clase vecina y el inmediatamente inferior dentro de la clase); **CJ** conjetura de errores.

### 4.1 SS · `ServicioConsultaSeguimientoImpl.consultarSeguimientos`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | válida, con seguimientos | **D1** `12345678Z` | CE |
| dni | válida tras normalizar | **D2** `␣12345678z␣` | CE, CJ |
| dni | inválida: ausente | **D3** null | CE, CJ |
| dni | inválida: vacío (longitud 0) | **D4** cadena vacía | CE, VL |
| dni | inválida: en blanco | **D5** un espacio | CE, VL (longitud 1) |
| dni | inválida: en blanco con otro carácter de espacio | **D6** `⇥` | CJ |
| dni | válida, con otro formato (NIE) | **D7** `X1234567L` | CJ (SUP-1) |
| hoy | antes de empezar | **K1** r1 − 1 | VL |
| hoy | límite: primera repetición | **K2** r1 | VL |
| hoy | entre repeticiones | **K3** r1 + 1 | VL |
| hoy | víspera de la última | **K4** r3 − 1 | VL |
| hoy | límite: última repetición | **K5** r3 | VL |
| hoy | terminado | **K6** r3 + 1 | VL |
| repositorio | el paciente no tiene seguimientos (otro paciente sí) | **R1** | CE |
| repositorio | un seguimiento, el del caso | **R2** | CE |
| repositorio | dos: el del caso y otro que terminó antes | **R3** | CE |
| repositorio | falla al buscar | **R4** `buscarPorPaciente` lanza `IllegalStateException` | CJ |
| citadas | ninguna | **C1** 0 | CE, VL |
| citadas | algunas | **C2** solo r1 | CE |
| citadas | todas | **C3** 3 | CE, VL |
| cada | singular | **P1** 1 | VL (límite) |
| cada | plural | **P2** 2 | VL (adyacente) |
| cada | plural, valor típico | **P3** 12 | CE |
| unidad | días / semanas / meses | **U1** / **U2** / **U3** | CE |

Notas:

- K se cuenta respecto a las repeticiones del caso. Con P1 y U1 (cada día), K3 y K4 caen en r2.
- U3 con P1 da 31/01, 28/02 y 31/03: el CdU13 recorta el mes corto y no desplaza el resto. La consulta debe mostrar exactamente esas fechas.
- En R3, el otro seguimiento es una ecografía diaria de dos repeticiones que terminó el 02/01/2027, antes de cualquier K. Por la regla de orden, el seguimiento del caso siempre sale el primero.

| Salida | Significado | Casos |
|---|---|---|
| `OK(n)` | lista con n seguimientos; se comprueba el primero campo a campo | SS-EU-01 a 07 |
| `VACÍA` | lista vacía (A2) | SS-EU-08 y 09 |
| `DI` | `DniPacienteInvalidoException` con «El DNI del paciente es obligatorio.» (A1) | SS-EU-10 a 13 |
| `ISE` | `IllegalStateException` del repositorio | SS-EU-14 |

Postcondición de todos los casos (**PC1**): la consulta no modifica el repositorio; después, `buscarPorPaciente` devuelve lo mismo que antes.

### 4.2 SD · `describir`

Los valores P y U del apartado 4.1. Salidas: «Cada día», «Cada 2 días», «Cada 12 días», y lo mismo con semanas y meses.

### 4.3 SC, CC y KK · constructores

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| `solicitudes`, `reloj`, `servicio`, `vista`, `cliente` (cada uno) | válida | un objeto | CE |
| los mismos | inválida | null | CE, CJ |

Salidas: objeto creado y `NullPointerException`.

### 4.4 CS · `ControladorConsultaSeguimientos.consultarSeguimientos`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | presente | **J1** `12345678Z` | CE |
| dni | con espacios | **J2** `␣12345678Z␣` | CE, CJ |
| dni | ausente | **J3** null | CE, CJ |
| servicio | sin seguimientos | **S1** lista vacía | CE, VL (0) |
| servicio | uno | **S2** 1 seguimiento | VL (1, singular) |
| servicio | varios | **S3** 2 seguimientos | VL (2, plural) |
| servicio | DNI rechazado | **S4** lanza `DniPacienteInvalidoException("El DNI del paciente es obligatorio.")` | CE |
| servicio | fallo de persistencia | **S5** lanza `IllegalStateException("detalle interno")` | CE |
| servicio | fallo no previsto | **S6** lanza `NullPointerException` | CJ |

Salidas: `(true, mensaje, lista)` con los tres mensajes (S1, S2, S3); `(false, mensaje del servicio)` (S4); `(false, ERROR_INTERNO)` sin detalles (S5); `NullPointerException` propagada (S6).

### 4.5 KC · `ControladorConsultarSeguimientosImpl.consultarSeguimientos`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| DNI de la vista | válido | **V1** `12345678Z` | CE |
| DNI de la vista | válido con espacios | **V2** `␣12345678Z␣` | CE, CJ |
| DNI de la vista | ausente | **V3** null | CE, CJ |
| DNI de la vista | vacío | **V4** cadena vacía | CE, VL |
| DNI de la vista | en blanco | **V5** un espacio | CE, VL |
| respuesta del cliente | correcta con seguimientos | **C1** 2 seguimientos | CE |
| respuesta del cliente | correcta sin seguimientos | **C2** lista vacía y mensaje | CE |
| respuesta del cliente | rechazo del servidor | **C3** `correcto = false` y mensaje | CE |
| respuesta del cliente | sin conexión | **C4** lanza `ErrorComunicacionException` | CE |
| respuesta del cliente | vacía | **C5** null ⚠ PF-4 | CJ |

Salidas sobre la vista: `TABLA` muestra la lista y nada más; `VACÍA+MSG` tabla vacía y mensaje informativo; `VACÍA+ERR` tabla vacía y error del servidor; `SIN_CONEXIÓN` error del CdU10 y la tabla no cambia; `DNI_VACÍO` error de DNI vacío, no se llama al cliente y la tabla no cambia.

### 4.6 HC · `ClienteSeguimientosHttp.consultarSeguimientos`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | normal | **Q1** `12345678Z` → `dniPaciente=12345678Z` | CE |
| dni | ausente | **Q2** null → `dniPaciente=` | CE, CJ |
| dni | con caracteres reservados de URL | **Q3** `12␣34&x` → `dniPaciente=12+34%26x` | CJ |
| respuesta | 200 con un seguimiento | **H1** | CE |
| respuesta | 200 sin seguimientos | **H2** | CE |
| respuesta | 400 con el rechazo | **H3** | CE |
| respuesta | código por debajo de 200 | **H4** 199 | VL (adyacente) |
| respuesta | código por encima de 200 | **H5** 201 | VL (adyacente) |
| respuesta | código por debajo de 400 | **H6** 399 | VL (adyacente) |
| respuesta | código por encima de 400 | **H7** 401 | VL (adyacente) |
| respuesta | error del servidor | **H8** 500 | CE |
| respuesta | 200 con cuerpo `null` | **H9** ⚠ PF-1 | CJ |
| respuesta | 200 con un cuerpo que no es JSON | **H10** `<html>` | CJ |
| red | fallo de red | **H11** `IOException` | CE |
| red | hilo interrumpido | **H12** `InterruptedException` | CJ |

Salidas: `RES` el resultado convertido, igual campo a campo al JSON; `ECOM` `ErrorComunicacionException`. Con H12, además, el hilo queda marcado como interrumpido. En todos: una sola petición `GET` a `/seguimientos` con la consulta indicada y `Accept: application/json`.

### 4.7 Ventana

| Unidad | Clase de equivalencia | Valor | Resultado | Técnica |
|---|---|---|---|---|
| VD | DNI escrito | **X1** `12345678Z` | `12345678Z` | CE |
| VD | con espacios | **X2** `␣␣12345678Z␣` | `12345678Z` | CE, CJ |
| VD | vacío | **X3** cadena vacía | cadena vacía | CE, VL |
| VD | solo espacios | **X4** `␣␣` | cadena vacía | CE |
| VS | sin seguimientos (con la tabla llena antes) | **L1** lista vacía | las dos tablas vacías | CE, VL (0) |
| VS | uno con dos repeticiones | **L2** | 1 fila seleccionada y sus 2 repeticiones | VL (1) |
| VS | dos | **L3** | se selecciona el primero y se ven sus repeticiones | VL (2) |
| VL | con datos | **O1** | DNI y tablas vacíos | CE |
| VL | ya vacía | **O2** | DNI y tablas vacíos | CE |
| VE | ausente / vacío / en blanco | **E1** null, **E2** cadena vacía, **E3** `␣` | `-` | CE, CJ |
| VE | un carácter | **E4** `A` | `A` | VL |
| VE | estados y prioridades del servidor | **E5** `EN_CURSO`, **E6** `FINALIZADO`, **E7** `PENDIENTE_CITA`, **E8** `CITADA`, **E9** `URGENTE` | `En curso`, `Finalizado`, `Pendiente cita`, `Citada`, `Urgente` | CE |
| VF | sin fecha | **F1** null | `-` | CE |
| VF | fecha | **F2** 04/12/2026, **F3** 01/01/2027 (día y mes mínimos) | `04/12/2026`, `01/01/2027` | CE, VL |
| VB | acción | se pulsa el botón | la acción se ejecuta una vez | CE |

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SS | 7 (D) × 6 (K) × 4 (R) × 3 (C) × 3 (P) × 3 (U) | 4.536 |
| SD | 3 × 3 | 9 |
| SC / CC / KK | 2 × 2 / 2 / 2 × 2 | 4 / 2 / 4 |
| CS | 3 × 6 | 18 |
| KC | 5 × 5 | 25 |
| HC | 3 × 12 | 36 |
| VD / VS / VL / VE / VF / VB | una variable cada uno | 4 / 3 / 2 / 9 / 3 / 1 |

---

## 6. Each use

El mínimo de each use es el número de valores de la variable que más tiene (7 en SS). Con ese mínimo, varios valores inválidos irían en el mismo caso y el primero ocultaría a los demás. Por eso, igual que en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**. Además, **los DNI inválidos van con R4** (el repositorio falla): si el servicio consultara el repositorio antes de validar el DNI, saldría `ISE` en vez de `DI`.

### 6.1 SS

Precondiciones: el reloj y el repositorio están como indican K y R. Postcondición: PC1. Oráculo de `OK(n)`: tamaño de la lista y, del primer seguimiento, estado, próxima fecha, fin, repeticiones (3), citadas y periodicidad. Los valores esperados están calculados aparte, con las fechas sacadas de la regla del CdU13 (inicio + cada × n), y no con el código del CdU11.

| Id | Objetivo | D | K | R | C | P | U | Resultado esperado |
|---|---|---|---|---|---|---|---|---|
| SS-EU-01 | Primera repetición mañana: aún no ha empezado | D1 | K1 | R2 | C1 | P1 | U1 | OK(1) EN_CURSO, próxima 2027-01-31, fin 2027-02-02, 0 citadas, «Cada día» |
| SS-EU-02 | DNI con espacios y minúscula; la primera repetición es hoy | D2 | K2 | R3 | C2 | P2 | U2 | OK(2) EN_CURSO, próxima 2027-01-31, fin 2027-02-28, 1 citadas, «Cada 2 semanas» |
| SS-EU-03 | Entre repeticiones; todas citadas | D1 | K3 | R2 | C3 | P3 | U3 | OK(1) EN_CURSO, próxima 2028-01-31, fin 2029-01-31, 3 citadas, «Cada 12 meses» |
| SS-EU-04 | Inicio 31/01 cada mes: 28/02 y 31/03; víspera de la última | D1 | K4 | R2 | C1 | P1 | U3 | OK(1) EN_CURSO, próxima 2027-03-31, fin 2027-03-31, 0 citadas, «Cada mes» |
| SS-EU-05 | La última repetición es hoy | D1 | K5 | R3 | C2 | P2 | U1 | OK(2) EN_CURSO, próxima 2027-02-04, fin 2027-02-04, 1 citadas, «Cada 2 días» |
| SS-EU-06 | El día después de la última: finalizado | D1 | K6 | R2 | C3 | P3 | U2 | OK(1) FINALIZADO, próxima —, fin 2027-07-18, 3 citadas, «Cada 12 semanas» |
| SS-EU-07 | Finalizado con otro seguimiento finalizado antes | D2 | K6 | R3 | C1 | P1 | U3 | OK(2) FINALIZADO, próxima —, fin 2027-03-31, 0 citadas, «Cada mes» |
| SS-EU-08 | El paciente no tiene seguimientos (A2) | D1 | K2 | R1 | C1 | P1 | U1 | VACÍA |
| SS-EU-09 | NIE sin seguimientos: no se valida el formato (SUP-1) | D7 | K2 | R2 | C1 | P1 | U1 | VACÍA |
| SS-EU-10 | DNI null (A1) | D3 | K2 | R4 | C1 | P1 | U1 | DI |
| SS-EU-11 | DNI vacío (A1) | D4 | K2 | R4 | C1 | P1 | U1 | DI |
| SS-EU-12 | DNI con un espacio (A1) | D5 | K2 | R4 | C1 | P1 | U1 | DI |
| SS-EU-13 | DNI con un tabulador (A1) | D6 | K2 | R4 | C1 | P1 | U1 | DI |
| SS-EU-14 | El repositorio falla al buscar | D1 | K2 | R4 | C1 | P1 | U1 | ISE |

### 6.2 SD, CS, KC y HC

Con dos variables, los casos each use son un subconjunto de los pairwise del apartado 7 (que en estas unidades coinciden con el producto cartesiano). Los each use son las filas de 7.3 a 7.6 en las que aparece cada valor por primera vez.

### 6.3 Ventana

Con una sola variable, each use es el conjunto de valores de 4.7: **VD-EU-01 a 04** (X1 a X4), **VS-EU-01 a 03** (L1 a L3), **VL-EU-01 y 02** (O1 y O2), **VE-EU-01 a 09** (E1 a E9), **VF-EU-01 a 03** (F1 a F3) y **VB-EU-01**.

---

## 7. Pairwise

### 7.1 SS

Generado con PICT 3.7 (`pict CdU11-SS.pict.txt`) y comprobado con un programa aparte, que no forma parte del proyecto: los **42 casos** cubren los **274 pares**. Es el mínimo posible, porque cada par (D, K) necesita un caso distinto (7 × 6). Con la semilla (`/e:CdU11-SS.semilla.txt`), PICT no añade ningún caso.

Los casos y sus resultados esperados están también en `servidor/src/test/resources/cdu11/ss-pairwise.csv`, que es el fichero que lee el test.

| Id | D | K | R | C | P | U | Resultado esperado |
|---|---|---|---|---|---|---|---|
| SS-PW-01 | D1 | K1 | R3 | C3 | P3 | U3 | OK(2) EN_CURSO, próxima 2027-01-31, fin 2029-01-31, 3 citadas, «Cada 12 meses» |
| SS-PW-02 | D1 | K2 | R4 | C1 | P1 | U3 | ISE |
| SS-PW-03 | D1 | K3 | R2 | C2 | P3 | U1 | OK(1) EN_CURSO, próxima 2027-02-12, fin 2027-02-24, 1 citadas, «Cada 12 días» |
| SS-PW-04 | D1 | K4 | R1 | C3 | P2 | U2 | VACÍA |
| SS-PW-05 | D1 | K5 | R3 | C3 | P3 | U2 | OK(2) EN_CURSO, próxima 2027-07-18, fin 2027-07-18, 3 citadas, «Cada 12 semanas» |
| SS-PW-06 | D1 | K6 | R4 | C2 | P2 | U3 | ISE |
| SS-PW-07 | D2 | K1 | R1 | C3 | P1 | U1 | VACÍA |
| SS-PW-08 | D2 | K2 | R3 | C2 | P2 | U2 | OK(2) EN_CURSO, próxima 2027-01-31, fin 2027-02-28, 1 citadas, «Cada 2 semanas» |
| SS-PW-09 | D2 | K3 | R3 | C1 | P1 | U2 | OK(2) EN_CURSO, próxima 2027-02-07, fin 2027-02-14, 0 citadas, «Cada semana» |
| SS-PW-10 | D2 | K4 | R3 | C2 | P3 | U3 | OK(2) EN_CURSO, próxima 2029-01-31, fin 2029-01-31, 1 citadas, «Cada 12 meses» |
| SS-PW-11 | D2 | K5 | R2 | C1 | P3 | U3 | OK(1) EN_CURSO, próxima 2029-01-31, fin 2029-01-31, 0 citadas, «Cada 12 meses» |
| SS-PW-12 | D2 | K6 | R4 | C1 | P3 | U1 | ISE |
| SS-PW-13 | D3 | K1 | R2 | C2 | P3 | U2 | DI |
| SS-PW-14 | D3 | K2 | R1 | C3 | P3 | U1 | DI |
| SS-PW-15 | D3 | K3 | R1 | C1 | P3 | U3 | DI |
| SS-PW-16 | D3 | K4 | R3 | C1 | P3 | U3 | DI |
| SS-PW-17 | D3 | K5 | R4 | C2 | P2 | U2 | DI |
| SS-PW-18 | D3 | K6 | R3 | C1 | P1 | U2 | DI |
| SS-PW-19 | D4 | K1 | R4 | C3 | P3 | U2 | DI |
| SS-PW-20 | D4 | K2 | R2 | C3 | P3 | U1 | DI |
| SS-PW-21 | D4 | K3 | R3 | C1 | P1 | U2 | DI |
| SS-PW-22 | D4 | K4 | R2 | C2 | P1 | U3 | DI |
| SS-PW-23 | D4 | K5 | R1 | C1 | P2 | U1 | DI |
| SS-PW-24 | D4 | K6 | R3 | C2 | P3 | U1 | DI |
| SS-PW-25 | D5 | K1 | R2 | C1 | P3 | U3 | DI |
| SS-PW-26 | D5 | K2 | R2 | C1 | P1 | U2 | DI |
| SS-PW-27 | D5 | K3 | R2 | C3 | P2 | U2 | DI |
| SS-PW-28 | D5 | K4 | R4 | C2 | P3 | U1 | DI |
| SS-PW-29 | D5 | K5 | R3 | C3 | P1 | U3 | DI |
| SS-PW-30 | D5 | K6 | R1 | C3 | P2 | U3 | DI |
| SS-PW-31 | D6 | K1 | R2 | C3 | P2 | U2 | DI |
| SS-PW-32 | D6 | K2 | R4 | C1 | P1 | U2 | DI |
| SS-PW-33 | D6 | K3 | R3 | C1 | P3 | U3 | DI |
| SS-PW-34 | D6 | K4 | R1 | C3 | P3 | U3 | DI |
| SS-PW-35 | D6 | K5 | R1 | C2 | P1 | U1 | DI |
| SS-PW-36 | D6 | K6 | R2 | C3 | P2 | U3 | DI |
| SS-PW-37 | D7 | K1 | R1 | C2 | P2 | U3 | VACÍA |
| SS-PW-38 | D7 | K2 | R3 | C3 | P3 | U2 | VACÍA |
| SS-PW-39 | D7 | K3 | R4 | C3 | P1 | U1 | ISE |
| SS-PW-40 | D7 | K4 | R3 | C3 | P2 | U3 | VACÍA |
| SS-PW-41 | D7 | K5 | R2 | C1 | P2 | U1 | VACÍA |
| SS-PW-42 | D7 | K6 | R2 | C2 | P2 | U3 | VACÍA |

### 7.2 Comprobación con PICT

En esta carpeta están el modelo (`CdU11-SS.pict.txt`) y la semilla con los casos de 7.1 (`CdU11-SS.semilla.txt`):

- `pict CdU11-SS.pict.txt` genera un conjunto propio.
- `pict CdU11-SS.pict.txt /e:CdU11-SS.semilla.txt` parte de los 42 casos de la tabla. Como ya cubren todos los pares, devuelve los mismos 42.

### 7.3 SD · `describir` (P × U)

| Id | P | U | Resultado esperado |
|---|---|---|---|
| SD-PW-01 | P1 | U1 | Cada día |
| SD-PW-02 | P1 | U2 | Cada semana |
| SD-PW-03 | P1 | U3 | Cada mes |
| SD-PW-04 | P2 | U1 | Cada 2 días |
| SD-PW-05 | P2 | U2 | Cada 2 semanas |
| SD-PW-06 | P2 | U3 | Cada 2 meses |
| SD-PW-07 | P3 | U1 | Cada 12 días |
| SD-PW-08 | P3 | U2 | Cada 12 semanas |
| SD-PW-09 | P3 | U3 | Cada 12 meses |

### 7.4 CS · controlador del servidor (J × S)

| Id | J | S | Resultado esperado |
|---|---|---|---|
| CS-PW-01 | J1 | S1 | (true, «El paciente 12345678Z no tiene pruebas de seguimiento periódicas.», []) |
| CS-PW-02 | J1 | S2 | (true, «Se ha encontrado 1 prueba de seguimiento periódica.», 1) |
| CS-PW-03 | J1 | S3 | (true, «Se han encontrado 2 pruebas de seguimiento periódicas.», 2) |
| CS-PW-04 | J1 | S4 | (false, «El DNI del paciente es obligatorio.», []) |
| CS-PW-05 | J1 | S5 | (false, ERROR_INTERNO, []) sin «detalle interno» |
| CS-PW-06 | J1 | S6 | `NullPointerException` |
| CS-PW-07 | J2 | S1 | (true, «El paciente 12345678Z no tiene...», []) |
| CS-PW-08 | J2 | S2 | = CS-PW-02 |
| CS-PW-09 | J2 | S3 | = CS-PW-03 |
| CS-PW-10 | J2 | S4 | = CS-PW-04 |
| CS-PW-11 | J2 | S5 | = CS-PW-05 |
| CS-PW-12 | J2 | S6 | `NullPointerException` |
| CS-PW-13 | J3 | S1 | (true, «El paciente no tiene pruebas de seguimiento periódicas.», []) ⚠ PF-3 |
| CS-PW-14 | J3 | S2 | = CS-PW-02 |
| CS-PW-15 | J3 | S3 | = CS-PW-03 |
| CS-PW-16 | J3 | S4 | = CS-PW-04 |
| CS-PW-17 | J3 | S5 | = CS-PW-05 |
| CS-PW-18 | J3 | S6 | `NullPointerException` |

«= ID» aquí significa mismo resultado esperado con otro DNI: se implementan todos, porque el DNI sí cambia la entrada.

### 7.5 KC · controlador del cliente (V × C)

| Id | V | C | Resultado esperado | Llama al cliente con |
|---|---|---|---|---|
| KC-PW-01 | V1 | C1 | TABLA | `12345678Z` |
| KC-PW-02 | V1 | C2 | VACÍA+MSG | `12345678Z` |
| KC-PW-03 | V1 | C3 | VACÍA+ERR | `12345678Z` |
| KC-PW-04 | V1 | C4 | SIN_CONEXIÓN | `12345678Z` |
| KC-PW-05 | V1 | C5 | SIN_CONEXIÓN ⚠ PF-4 | `12345678Z` |
| KC-PW-06 | V2 | C1 | TABLA | `12345678Z` (sin espacios) |
| KC-PW-07 | V2 | C2 | VACÍA+MSG | `12345678Z` |
| KC-PW-08 | V2 | C3 | VACÍA+ERR | `12345678Z` |
| KC-PW-09 | V2 | C4 | SIN_CONEXIÓN | `12345678Z` |
| KC-PW-10 | V2 | C5 | SIN_CONEXIÓN ⚠ PF-4 | `12345678Z` |
| KC-PW-11 a 15 | V3 | C1 a C5 | DNI_VACÍO | no se llama |
| KC-PW-16 a 20 | V4 | C1 a C5 | DNI_VACÍO | no se llama |
| KC-PW-21 a 25 | V5 | C1 a C5 | DNI_VACÍO | no se llama |

### 7.6 HC · cliente HTTP (Q × H)

Los 36 casos son **HC-PW-01 a 36**, en el orden Q1 con H1 a H12, Q2 con H1 a H12 y Q3 con H1 a H12. El resultado depende solo de H: `RES` con H1, H2 y H3; `ECOM` con H4 a H12 (H9 ⚠ PF-1; H12 además deja el hilo interrumpido). La consulta enviada depende solo de Q (apartado 4.6).

### 7.7 Unidades con dos variables (constructores)

| Id | Parámetros | Resultado esperado |
|---|---|---|
| SC-PW-01 | solicitudes y reloj presentes | objeto creado que usa los dos |
| SC-PW-02 | solicitudes null, reloj presente | `NullPointerException` |
| SC-PW-03 | solicitudes presente, reloj null | `NullPointerException` |
| SC-PW-04 | los dos null | `NullPointerException` |
| SC-EU-05 | constructor de un parámetro con solicitudes null | `NullPointerException` |
| CC-EU-01 / 02 | servicio presente / null | objeto creado / `NullPointerException` |
| KK-PW-01 a 04 | vista y cliente: presente-presente, null-presente, presente-null, null-null | objeto creado / `NullPointerException` en los otros tres |

---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Las decisiones son las del apartado 1.

| Unidad | Decisión | true | false |
|---|---|---|---|
| SS | d1 `dni == null \|\| dni.isBlank()` | SS-EU-10 | SS-EU-01 |
| SS | d2 la repetición no es anterior a hoy | SS-EU-01 (todas) | SS-EU-06 (ninguna) |
| SS | d3 `proxima == null` | SS-EU-06 | SS-EU-01 |
| SS | d4 `estado == CITADA` | SS-EU-03 | SS-EU-01 |
| SD | d5 unidad: DIAS / SEMANAS / MESES | SD-PW-01 / 02 / 03 (cada rama) | — |
| SD | d6 `cada == 1` | SD-PW-01 | SD-PW-04 |
| CS | d1 lista vacía | CS-PW-01 | CS-PW-02 |
| CS | d2 un solo seguimiento | CS-PW-02 | CS-PW-03 |
| KC | d1 `dni == null \|\| dni.isBlank()` | KC-PW-11 | KC-PW-01 |
| KC | d2 `resultado.correcto` | KC-PW-01 | KC-PW-03 |
| KC | d3 lista vacía | KC-PW-02 | KC-PW-01 |
| HC | d1 `dni == null` | HC-PW-13 | HC-PW-01 |
| HC | d2 `código != 200 && código != 400` | HC-PW-08 | HC-PW-01 |
| VS | d4 lista vacía | VS-EU-01 | VS-EU-02 |
| VS | d5 `seguimiento == null` | VS-EU-01 (al vaciar la tabla se pierde la selección) | VS-EU-02 |
| VE | d2 `estado == null \|\| estado.isBlank()` | VE-EU-01 | VE-EU-05 |
| VF | d3 `fecha == null` | VF-EU-01 | VF-EU-02 |

Todos estos casos están en los apartados 6 y 7: la cobertura de decisiones no añade casos nuevos.

---

## 9. MC/DC

Hay cuatro decisiones con dos condiciones. Para dos condiciones bastan 3 casos. Java evalúa en cortocircuito, así que la combinación que no se evalúa se marca con «–».

### 9.1 `A || B` (A: es null; B: está en blanco)

| Decisión | Fila A=T, B=– (domina A) | Fila A=F, B=T (domina B) | Fila A=F, B=F |
|---|---|---|---|
| SS d1 | SS-EU-10 (D3) | SS-EU-12 (D5) | SS-EU-01 (D1) |
| KC d1 | KC-PW-11 (V3) | KC-PW-21 (V5) | KC-PW-01 (V1) |
| VE d2 | VE-EU-01 (E1) | VE-EU-03 (E3) | VE-EU-05 (E5) |

A se demuestra comparando la primera y la tercera columna; B, la segunda y la tercera.

### 9.2 HC d2 · `código != 200 && código != 400`

| Fila | A (≠ 200) | B (≠ 400) | Resultado | Caso |
|---|---|---|---|---|
| 1 | true | true | true → `ECOM` | HC-PW-08 (H8, 500) |
| 2 | false | – | false → se lee el cuerpo | HC-PW-01 (H1, 200) |
| 3 | true | false | false → se lee el cuerpo | HC-PW-03 (H3, 400) |

A se demuestra con las filas 1 y 2; B, con las filas 1 y 3.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SS | 4.536 | 14 | 42 | 4 decisiones | 3 (d1) |
| SD | 9 | 3 | 9 | 2 | — |
| SC / CC / KK | 4 / 2 / 4 | 3 / 2 / 3 | 4 / — / 4 | — | — |
| CS | 18 | 6 | 18 | 2 | — |
| KC | 25 | 5 | 25 | 3 | 3 (d1) |
| HC | 36 | 12 | 36 | 2 | 3 (d2) |
| Ventana | 22 | 22 | — | 4 | 3 (VE d2) |

Each use y decisiones no añaden casos a pairwise en las unidades de dos variables, y MC/DC se cubre con casos ya existentes.

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos.
- **Pairwise:** todos los pares. En SS son 274 pares en 42 casos, frente a 4.536 del producto cartesiano. En el resto de unidades, pairwise coincide con el producto cartesiano.
- **Decisiones y MC/DC:** las 17 decisiones dan true y false, y las 4 compuestas tienen MC/DC.
- **Salidas:** cada salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **El DNI se valida antes que nada.** En SS, 24 de los 42 casos pairwise tienen un DNI inválido y acaban en `DI` sin mirar el resto. Por eso **ningún caso pairwise de SS llega a «FINALIZADO»**, y la combinación del 31/01 cada mes solo aparece en un caso que falla antes. Each use, que prueba cada inválido por separado, cubre lo que pairwise no puede (SS-EU-04, 06 y 07).
- **Reloj inyectado.** La fecha de hoy es una variable más y se prueba en los dos límites (primera y última repetición) sin depender del día de ejecución.
- **Reutilización del CdU13.** Los seguimientos se crean con el servicio real del CdU13, así que las pruebas también comprueban que el CdU11 entiende lo que el CdU13 guarda (por ejemplo, el recorte de fin de mes).
- **Cortocircuito de `||` y `&&`.** Deja una fila de cada tabla de verdad sin caso posible.
- **Validación repartida.** El cliente rechaza el DNI vacío sin llamar al servidor, y el servidor lo vuelve a comprobar: hay casos de DNI vacío en KC, SS y en la prueba de rutas.

---

## 11. Suposiciones

El contrato (Javadoc de las interfaces) y RF-06 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SUP-1 | Si la consulta valida el formato del DNI | No lo valida: un NIE o un DNI mal escrito no tiene seguimientos y se informa con A2 | Es una consulta, no un alta; el CdU10 hace lo mismo. Si el equipo decide validarlo, SS-EU-09 y SS-PW-37 a 42 pasarían a `DI` | Aceptada |
| SUP-2 | Qué hace el controlador del servidor con un DNI null si el servicio no lo rechaza (PF-3) | Responde que el paciente no tiene seguimientos, sin el DNI en el mensaje | Con el servicio real no ocurre, pero el controlador no debe fallar por la implementación que tenga detrás | Aceptada y corregida |
| SUP-3 | Qué hace el controlador del cliente si recibe una respuesta null (PF-4) | Muestra el aviso de sin conexión | Igual que el CdU22 (su PF-5): el usuario debe saber que la consulta no se ha hecho | Aceptada y corregida |

---

## Anexo A. Posibles fallos

Encontrados leyendo el código antes de ejecutarlo.

| Código | Posible fallo | Resultado correcto | Por qué | Casos |
|---|---|---|---|---|
| PF-1 | Si el servidor responde 200 con el cuerpo `null`, el cliente HTTP devuelve null y el controlador del cliente lanza `NullPointerException` | `ErrorComunicacionException` | `ClienteConsultaSeguimientos` devuelve un resultado o lanza esa excepción. Es lo que ya hace `solicitar`, del CdU13, en la misma clase | HC-PW-09, 21 y 33 |
| PF-2 | Con una URL sin `http://`, `consultarSeguimientos` lanza `IllegalArgumentException`, que el controlador no captura, porque la petición se crea fuera del `try` | `ErrorComunicacionException` | El mismo contrato: no se puede contactar con el servidor. Igual que el PF-7 del CdU22 | HC-PF-01 |
| PF-3 | Con DNI null y una lista vacía, el controlador del servidor lanza `NullPointerException` al montar el mensaje | Mensaje sin el DNI | SUP-2 | CS-PW-13 |
| PF-4 | Si el cliente devuelve null, el controlador del cliente lanza `NullPointerException` | Aviso de sin conexión | SUP-3 | KC-PW-05 y 10 |

## Anexo B. Implementación (fase 2)

- Los casos están en clases nuevas terminadas en `CdU11Test`, agrupados con `@Nested` por técnica (Each use, Pairwise, Decisiones y Posibles fallos), igual que el CdU22. Cada test lleva en `@DisplayName` el identificador del caso. Los tests anteriores del CU11 se mantienen; los casos que ya cubrían están repetidos en las clases nuevas con el oráculo completo (postcondiciones incluidas).
- Los casos de SS se leen de `servidor/src/test/resources/cdu11/ss-eachuse.csv` y `ss-pairwise.csv`, generados a partir de las tablas de los apartados 6.1 y 7.1. Los ⚠ van en métodos aparte (`posibleFallo...`).
- Clases: `ServicioConsultaSeguimientoImplCdU11Test` y `ControladorConsultaSeguimientosCdU11Test` (servidor); `ControladorConsultarSeguimientosImplCdU11Test`, `ClienteSeguimientosHttpConsultaCdU11Test` y `VentanaConsultarSeguimientosCdU11Test` (cliente). El cliente HTTP falso es el `HttpClientFalso` del CdU13; se le ha añadido que acepte peticiones sin cuerpo, como un `GET`.
- `VentanaConsultarSeguimientosCdU11Test` se omite donde no hay pantalla, como en GitHub Actions.

## Anexo C. Resultados de la ejecución

Las ejecuciones se hicieron con `mvn verify`. El test de la ventana se omite donde no hay pantalla, así que se ejecuta en el equipo de desarrollo. Resultado final del proyecto con el CdU11 integrado: servidor 963 tests y cliente 817, sin fallos; BUILD SUCCESS y reglas de cobertura de JaCoCo cumplidas.

### C.1 Primera ejecución (código sin corregir)

| Clase de prueba | Casos | Correctos | Fallidos | Fallos |
|---|---|---|---|---|
| `ServicioConsultaSeguimientoImplCdU11Test` (SS, SD, SC) | 68 | 68 | 0 | — |
| `ControladorConsultaSeguimientosCdU11Test` (CS, CC) | 19 | 18 | 1 | CS-PW-13 (PF-3): `NullPointerException` al montar el mensaje |
| `ClienteSeguimientosHttpConsultaCdU11Test` (HC) | 37 | 33 | 4 | HC-PW-09, 21 y 33 (PF-1): devuelve null; HC-PF-01 (PF-2): `IllegalArgumentException: invalid URI scheme` |
| `ControladorConsultarSeguimientosImplCdU11Test` (KC, KK) | 26 | 24 | 2 | KC-PW-05 y 10 (PF-4): `NullPointerException` en `resultado.correcto()` |
| `VentanaConsultarSeguimientosCdU11Test` (vista) | 20 | 20 | 0 | — |

Los fallos son exactamente los cuatro previstos en el anexo A; no ha aparecido ninguno nuevo. SS no ha fallado: la regla de orden, el recorte de fin de mes y los límites de fecha se comportan como se esperaba.

### C.2 Correcciones

| Código | Clase | Cambio |
|---|---|---|
| PF-1 | `ClienteSeguimientosHttp` | Si el cuerpo se convierte en null, lanza `ErrorComunicacionException` (como ya hacía `solicitar`, del CdU13) |
| PF-2 | `ClienteSeguimientosHttp` | La URI y la petición se crean dentro del `try`, y se captura también `IllegalArgumentException` |
| PF-3 | `ControladorConsultaSeguimientos` | Con DNI null el mensaje es «El paciente no tiene pruebas de seguimiento periódicas.» |
| PF-4 | `ControladorConsultarSeguimientosImpl` | Una respuesta null se trata como `ErrorComunicacionException` y se muestra el aviso de sin conexión |

### C.3 Segunda ejecución (tras las correcciones)

| Clase de prueba | Casos | Correctos | Fallidos |
|---|---|---|---|
| `ServicioConsultaSeguimientoImplCdU11Test` | 68 | 68 | 0 |
| `ControladorConsultaSeguimientosCdU11Test` | 19 | 19 | 0 |
| `ClienteSeguimientosHttpConsultaCdU11Test` | 37 | 37 | 0 |
| `ControladorConsultarSeguimientosImplCdU11Test` | 26 | 26 | 0 |
| `VentanaConsultarSeguimientosCdU11Test` | 20 | 20 | 0 |
| **Total CdU11 (diseño)** | **170** | **170** | **0** |

### C.4 Regresión detectada en el CdU13 y corregida

Al ejecutar `mvn verify` con todo el proyecto fallaron tres casos del CdU13 (`ClienteSeguimientosHttpCdU13Test`: CH-PW-06, CH-PW-15 y CH-PW-24, respuesta H6 `{"otro":1}`). Causa: para el CdU11 se había desactivado `FAIL_ON_UNKNOWN_PROPERTIES` en el `ObjectMapper` compartido de `ClienteSeguimientosHttp`, y eso hacía que `solicitar` aceptara respuestas con campos desconocidos. Corrección: el `ObjectMapper` vuelve a ser estricto, como en `develop`, y solo la consulta del CdU11 ignora los campos desconocidos (`readerFor(...).without(FAIL_ON_UNKNOWN_PROPERTIES)`). Después, los casos del CdU13 y del CdU11 pasan.

Regresión: los tests anteriores del CU11 (`ServicioConsultaSeguimientoImplTest`, `ControladorConsultaSeguimientosTest`, `ClienteSeguimientosHttpConsultaTest`, `ControladorConsultarSeguimientosImplTest`, `RutasConsultaSeguimientosTest` y `VentanaConsultarSeguimientosTest`) y los del CdU13 pasan tras la corrección de C.4.

Cobertura JaCoCo del CdU11: *(pegar aquí el porcentaje de `target/site/jacoco/index.html` tras `mvn verify`)*.
