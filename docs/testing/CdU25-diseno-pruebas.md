# CdU25 · Asignar cita solicitada: diseño de las pruebas

Requisito: RF-18, el personal administrativo asigna citas a las pruebas que han pedido los médicos.
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`I1`, `F3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SA` servicio (asignar), `SL` servicio (listar pendientes), `SC` sus constructores; `CA` y `CS` controlador del servidor (asignar y listar), `CK` su constructor; `ME` repositorio de citas en memoria (`existeCitaEn`); `SB`, `SE` y `SG` repositorio de solicitudes en memoria (buscar por id, buscar por estado y guardar); `KA` y `KC` controlador del cliente (asignar y cargar), `KK` su constructor; `HP` y `HA` cliente HTTP (pendientes y asignar), `HU` sus constructores; `VD` `obtenerDatos` de la ventana, `VM` `mostrarSolicitudes`, `VF` y `VT` conversor de fecha (`fromString` y `toString`). Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado de cada uno está en el anexo C.
- `␣` es un espacio. `H` es el instante de referencia: 16/11/2026 a las 10:00 (reloj fijo, zona Europe/Madrid).

---

## 1. Pseudocódigo

### 1.1 `ServicioCitasImpl` (servidor)

```
constructor(solicitudes, citas, reloj)
    si alguno es null -> NullPointerException
constructor(solicitudes, citas)            # usa el reloj del sistema

listarSolicitudesPendientes()
    devolver solicitudes.buscarPorEstado(PENDIENTE) ordenadas por prioridad (URGENTE, PREFERENTE, ORDINARIO)

asignarCita(datos)
    validar(datos)
    d5: si solicitudes.buscarPorId(datos.idSolicitud) no encuentra nada -> SolicitudNoEncontradaException
    d6: si la solicitud no está PENDIENTE -> SolicitudNoPendienteException
    d7: si citas.existeCitaEn(datos.sala, datos.fechaHora) -> HuecoOcupadoException
    cita <- ("CITA-" + id, id, dni, tipoPrueba, fechaHora, sala, ASIGNADA)
    citas.guardar(cita)
    solicitudes.guardar(solicitud con estado CITADA)
    devolver cita

validar(datos)
    d1: si datos es null -> DatosAsignacionInvalidosException
    validarTexto(datos.idSolicitud, "idSolicitud")
    validarTexto(datos.sala, "sala")
    d3: si datos.fechaHora es null -> DatosAsignacionInvalidosException
    d4: si datos.fechaHora NO es posterior a ahora(reloj) -> DatosAsignacionInvalidosException

validarTexto(valor, campo)
    d2: si valor es null O valor está en blanco -> DatosAsignacionInvalidosException(campo)
```

### 1.2 `ControladorCitas` (servidor)

```
constructor(servicio)
    si servicio es null -> NullPointerException

solicitudesPendientes()
    devolver servicio.listarSolicitudesPendientes()

asignarCita(datos)
    intentar
        cita <- servicio.asignarCita(datos)
        devolver (true, "Cita asignada para la solicitud <id> el <fechaHora> en <sala>.")
    si DatosAsignacionInvalidos, SolicitudNoEncontrada, SolicitudNoPendiente o HuecoOcupado -> devolver (false, mensaje de la excepción)
    si IllegalStateException -> devolver (false, ERROR_GUARDAR_CITA)
```

### 1.3 Repositorios en memoria (servidor)

```
CitaRepositorioEnMemoria.existeCitaEn(sala, fechaHora)
    devolver hay alguna cita con cita.sala.equals(sala) Y cita.fechaHora.equals(fechaHora)

SolicitudRepositorioEnMemoria.buscarPorId(id)        devolver mapa.get(id)
SolicitudRepositorioEnMemoria.buscarPorEstado(e)     devolver las del mapa con estado e, en orden de llegada
SolicitudRepositorioEnMemoria.guardar(s)             mapa.put(s.id, s)   # sustituye la del mismo id
```

### 1.4 `ControladorAsignarCitaImpl` (cliente)

```
constructor(vista, cliente)
    si alguno es null -> NullPointerException

cargarSolicitudes()
    intentar vista.mostrarSolicitudes(cliente.obtenerSolicitudesPendientes())
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)

asignarCita()
    datos <- vista.obtenerDatos()
    d1: si datos es null -> vista.mostrarError("Seleccione una solicitud e indique fecha, hora y sala."); fin
    intentar
        resultado <- cliente.asignarCita(datos)
        d2: si resultado.correcto -> vista.mostrarExito(mensaje); cargarSolicitudes()
            si no                 -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)
```

### 1.5 `ClienteCitasHttp` (cliente, solo lo que usa el CdU25)

```
constructor(urlServidor, http)
    si alguno es null -> NullPointerException
    quitar las barras finales de urlServidor

obtenerSolicitudesPendientes()
    devolver List.of(enviar(GET /solicitudes/pendientes, SolicitudPendiente[]))

asignarCita(datos)
    devolver enviar(POST /citas con datos en JSON, ResultadoAsignacion)

enviar(peticion, tipo)
    respuesta <- http.send(peticion)
    devolver json.readValue(respuesta.body, tipo)          # ignora los campos desconocidos
    si IOException -> ErrorComunicacionException
    si InterruptedException -> marcar el hilo como interrumpido y ErrorComunicacionException
```

### 1.6 `VentanaAsignarCita` (cliente)

```
obtenerDatos()
    solicitud <- fila seleccionada de la tabla
    fecha <- fechaEscrita()
    d1: si solicitud es null O fecha es null -> devolver null
    intentar
        hora <- LocalTime.parse(texto de la hora recortado, "H:mm")
        devolver (solicitud.id, fecha a esa hora, texto de la sala recortado)
    si DateTimeParseException -> devolver null

fechaEscrita()
    texto <- texto escrito en el campo de fecha
    d2: si texto no es null Y no está en blanco
        intentar devolver conversor.fromString(texto recortado)      # conversor por defecto del DatePicker
        si RuntimeException -> devolver null
    devolver el valor elegido en el calendario

mostrarSolicitudes(lista)
    las filas de la tabla pasan a ser las de la lista
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, servicio, cliente HTTP, servidor HTTP o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioCitasImpl` (**método crítico**) | `asignarCita`, con sus privados `validar` y `validarTexto` | SA |
| servidor | `ServicioCitasImpl` | `listarSolicitudesPendientes` / constructores | SL / SC |
| servidor | `ControladorCitas` | `asignarCita` / `solicitudesPendientes` / constructor | CA / CS / CK |
| servidor | `CitaRepositorioEnMemoria` | `existeCitaEn` | ME |
| servidor | `SolicitudRepositorioEnMemoria` | `buscarPorId` / `buscarPorEstado` / `guardar` | SB / SE / SG |
| cliente | `ControladorAsignarCitaImpl` | `asignarCita` / `cargarSolicitudes` / constructor | KA / KC / KK |
| cliente | `ClienteCitasHttp` | `obtenerSolicitudesPendientes` / `asignarCita` / constructores | HP / HA / HU |
| cliente | `VentanaAsignarCita` | `obtenerDatos` (con `fechaEscrita`) / `mostrarSolicitudes` | VD / VM |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioCitas`, `CitaRepositorio`, `SolicitudRepositorio`, `ClienteCitas`, `ControladorAsignarCita` y `VistaAsignarCita` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `DatosAsignacionCita`, `Cita`, `ResultadoAsignacion`, `SolicitudPrueba` y `SolicitudPendiente` | Solo contienen datos. `SolicitudPrueba.conEstado` se ejecuta en todos los casos OK. |
| Excepciones `DatosAsignacionInvalidosException`, `SolicitudNoEncontradaException`, `SolicitudNoPendienteException`, `HuecoOcupadoException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida con al menos un caso. |
| `RutasCitas` | Se alcanza arrancando Javalin y enviando HTTP: es una prueba de integración. Ya tiene `RutasCitasTest` y `RutasCitasErrorTest`. |
| `CitaRepositorioMySql` y `SolicitudRepositorioMySql` | Son del CU1 y del CU12, que los prueban en sus propios tests. El CdU25 los usa a través de la interfaz, igual que los repositorios en memoria. |
| `ServicioCitasImpl.buscarCitaPorSolicitud` y `buscarCitasPorPaciente`; `ClienteCitasHttp.consultarCitas`; `CitaRepositorioEnMemoria.buscarPorDniPaciente`, `buscarPorId` y `actualizar` | Pertenecen al CU1 y al CU2. Los tests de este documento usan `buscarPorSolicitud` solo para comprobar postcondiciones. |
| `VentanaAsignarCita.mostrarExito`, `mostrarError` y `mostrarDialogo` | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana (constructor, textos y posiciones) y `alPulsarAsignar` / `alPulsarRecargar` | No tienen decisiones. Los botones ya los prueba `VentanaAsignarCitaTest.losBotonesEjecutanLasAccionesDelControlador`. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SA | `datos`: null, o sus campos `idSolicitud` (I), `sala` (S) y `fechaHora` (F) | repositorios y `reloj` inyectados | **Ahora** según el `Clock` (fijo en H). **Estado de la solicitud** SOL-001 (E). **Citas ya asignadas** (O). **Fallos de los repositorios** (R) |
| SL | — | repositorio de solicitudes inyectado | Solicitudes guardadas (L) |
| SC | `solicitudes`, `citas`, `reloj` | — | — |
| CA | `datos` (J) | `servicio` inyectado | Respuesta del servicio (V) |
| CS | — | `servicio` inyectado | Respuesta del servicio |
| CK | `servicio` | — | — |
| ME | `sala` (Q), `fechaHora` (T) | citas guardadas (Z) | — |
| SB / SE / SG | `id` / `estado` / `solicitud` | solicitudes guardadas | — |
| KA | — | `vista` y `cliente` inyectados | Datos de la vista (V); respuesta del cliente HTTP (C) |
| KC | — | `vista` y `cliente` inyectados | Respuesta del cliente HTTP (L) |
| KK | `vista`, `cliente` | — | — |
| HP | — | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| HA | `datos` (Y) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| HU | `urlServidor` (U), `http` (W) | — | — |
| VD | — | fila seleccionada (T), texto o valor de la fecha (W), texto de la hora (H) y de la sala (X) | Idioma del sistema (solo influye en el código sin corregir, anexo C) |
| VM | `solicitudes` | filas de la tabla | — |

Si `datos` es null en SA no existen las demás variables: se trata como un caso aparte (SA-EU-28). E solo tiene efecto cuando el id encuentra la solicitud (I1 e I2); O solo cuando todo lo anterior es válido.

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite (variante pesada: límite, valor adyacente de la clase vecina y valor inmediatamente inferior al límite dentro de la clase); **CJ** conjetura de errores.

### 4.1 SA · `ServicioCitasImpl.asignarCita`

Precondición común: reloj en H; SOL-001 (paciente `12345678Z`, Radiografía, ORDINARIO) en el estado E; SOL-002 (`01234567L`, TAC, URGENTE) pendiente; las citas que indica O, todas de la solicitud SOL-900.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idSolicitud | válida: existe | **I1** `SOL-001` | CE |
| idSolicitud | válida tras recortar | **I2** `␣SOL-001␣` ⚠ PF-1 | CE, CJ |
| idSolicitud | inválida: ausente | **I3** null | CE, CJ |
| idSolicitud | inválida: vacío | **I4** cadena vacía | CE, VL (adyacente) |
| idSolicitud | inválida: en blanco | **I5** un espacio | CE, CJ |
| idSolicitud | no existe | **I6** `SOL-999` | CE |
| idSolicitud | no existe: otras mayúsculas | **I7** `sol-001` | CJ |
| estado de SOL-001 | pendiente | **E1** PENDIENTE | CE |
| estado de SOL-001 | ya citada | **E2** CITADA | CE |
| fechaHora | futura | **F1** H + 1 día | CE |
| fechaHora | futura, cerca del límite | **F2** H + 1 minuto | VL (pesada) |
| fechaHora | primer instante válido | **F3** H + 1 ns | VL (límite) |
| fechaHora | inválida: igual a ahora | **F4** H | VL (adyacente) |
| fechaHora | inválida: justo antes | **F5** H − 1 ns | VL (pesada) |
| fechaHora | inválida: pasada | **F6** H − 1 día | CE |
| fechaHora | inválida: ausente | **F7** null | CE, CJ |
| fechaHora | futura extrema | **F8** 31/12/9999 23:59 | CJ |
| sala | válida | **S1** `SALA-RX-1` | CE |
| sala | válida, 1 carácter | **S2** `A` | VL (límite inferior) |
| sala | válida, 254 caracteres | **S3** 254 veces `S` | VL (pesada) |
| sala | válida, 255 caracteres | **S4** 255 veces `S` | VL (límite superior) |
| sala | inválida: más de 255 | **S5** 256 veces `S` ⚠ PF-2 | VL (adyacente), CJ |
| sala | inválida: ausente | **S6** null | CE, CJ |
| sala | inválida: vacía | **S7** cadena vacía | CE, VL (adyacente) |
| sala | inválida: en blanco | **S8** un espacio | CE, CJ |
| sala | válida tras recortar | **S9** `␣SALA-RX-1␣` ⚠ PF-1 | CE, CJ |
| sala | la misma sala en minúsculas | **S10** `sala-rx-1` ⚠ PF-4 | CJ |
| citas existentes | ninguna | **O1** | CE |
| citas existentes | SALA-RX-1 ocupada a la misma fechaHora | **O2** | CE |
| citas existentes | SALA-RX-1 ocupada un minuto después | **O3** | VL |
| citas existentes | otra sala (SALA-RX-2) ocupada a la misma fechaHora | **O4** | CE |
| repositorios | funcionan | **R1** | CE |
| repositorios | falla guardar la cita | **R2** `citas.guardar` lanza `IllegalStateException` | CJ |
| repositorios | falla marcar la solicitud | **R3** `solicitudes.guardar` lanza `IllegalStateException` ⚠ PF-3 | CJ |
| repositorios | falla comprobar el hueco | **R4** `citas.existeCitaEn` lanza `IllegalStateException` | CJ |
| repositorios | falla buscar la solicitud | **R5** `solicitudes.buscarPorId` lanza `IllegalStateException` | CJ |

Notas:

- La regla es «la fecha debe ser posterior a ahora», con precisión de nanosegundos (`LocalDateTime`). Por eso los límites son H, H + 1 ns y H − 1 ns.
- El contrato no fija la longitud máxima de la sala. Se toma 255 porque es el tamaño de la columna `sala` (`VARCHAR(255)` en `schema.sql`); es una suposición pendiente de decisión del equipo (apartado 11).
- En O2 y O4, «la misma fechaHora» es la del caso; si la fecha del caso es null, se usa F1.

| Salida | Casos que la producen |
|---|---|
| `OK`: devuelve la cita, la guarda y marca la solicitud como CITADA | SA-EU-01 a SA-EU-06 |
| `DI`: `DatosAsignacionInvalidosException` | SA-EU-07 a 09, 13 a 20 y 28 (al menos uno por cada mensaje: datos nulos, cada campo obligatorio y fecha no futura) |
| `NOENC`: `SolicitudNoEncontradaException` | SA-EU-10 y 11 |
| `NOPEND`: `SolicitudNoPendienteException` | SA-EU-12 |
| `HUECO`: `HuecoOcupadoException` | SA-EU-21 a 23 |
| `ISE`: `IllegalStateException` de un repositorio | SA-EU-24 a 27 |

### 4.2 SL · `listarSolicitudesPendientes`

| Valor | Solicitudes guardadas (en este orden) | Técnica |
|---|---|---|
| **L1** | ninguna | CE, VL |
| **L2** | una pendiente | VL |
| **L3** | ORDINARIO, URGENTE y PREFERENTE pendientes | CE |
| **L4** | ORDINARIO pendiente, URGENTE citada, URGENTE pendiente | CE |
| **L5** | ORDINARIO, URGENTE 1 y URGENTE 2, todas pendientes | CJ (empates de prioridad) |
| **L6** | el repositorio falla | CJ |

### 4.3 SC, CK y KK · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `solicitudes`, `citas`, `reloj`, `servicio`, `vista`, `cliente` (cada uno) | válida | un objeto (**V**) | CE |
| los mismos | inválida | null (**N**) | CE, CJ |

### 4.4 CA y CS · `ControladorCitas`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos | presentes | **J1** SOL-001, 17/11/2026 10:00, SALA-RX-1 | CE |
| datos | ausentes | **J2** null | CE, CJ |
| servicio | asigna | **V1** devuelve la cita | CE |
| servicio | rechaza los datos | **V2** `DatosAsignacionInvalidosException` | CE |
| servicio | no existe la solicitud | **V3** `SolicitudNoEncontradaException` | CE |
| servicio | ya está citada | **V4** `SolicitudNoPendienteException` | CE |
| servicio | sala ocupada | **V5** `HuecoOcupadoException` | CE |
| servicio | falla la base de datos | **V6** `IllegalStateException` | CJ |
| servicio | fallo no previsto | **V7** `IllegalArgumentException` | CJ |

### 4.5 ME · `CitaRepositorioEnMemoria.existeCitaEn`

| Variable | Valor | Técnica |
|---|---|---|
| sala | **Q1** `SALA-RX-1` (la de la cita guardada), **Q2** `SALA-RX-2`, **Q3** `sala-rx-1`, **Q4** null | CE, CJ |
| fechaHora | **T1** la de la cita (17/11/2026 10:00), **T2** un minuto después, **T3** un nanosegundo después, **T4** null | CE, VL, CJ |
| citas guardadas | **Z1** ninguna, **Z2** la cita de SALA-RX-1 | CE |

### 4.6 KA, KC, HP, HA y HU · cliente

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| KA | datos de la vista | **V1** SOL-001, 03/12/2026 09:30, SALA-RX-1; **V2** null | CE |
| KA | respuesta del cliente HTTP | **C1** asignada; **C2** rechazada; **C3** `ErrorComunicacionException`; **C4** null ⚠ PF-5; **C5** asignada, pero la recarga posterior falla | CE, CJ |
| KC | respuesta del cliente HTTP | **L1** lista con una solicitud; **L2** lista vacía; **L3** `ErrorComunicacionException` | CE |
| HP | respuesta del servidor | **H1** 200 con dos solicitudes; **H2** 200 `[]`; **H3** 200 con un campo que el cliente no conoce; **H4** 500 que no es JSON; **H5** 200 `null` ⚠ PF-5; **H6** 200 sin cuerpo; **H7** servidor apagado; **H8** hilo interrumpido | CE, CJ |
| HA | datos | **Y1** SOL-001, 03/12/2026 09:30, SALA-RX-1; **Y2** sala `Sala ñ 1` (espacios y UTF-8); **Y3** 09:30:15,5 (segundos y fracción) | CE, CJ |
| HA | respuesta del servidor | **H1** 201 asignada; **H2** 400 rechazada; **H3** 500 que no es JSON; **H4** 200 `null` ⚠ PF-5; **H5** servidor apagado | CE, CJ |
| HU | urlServidor | **U1** `http://localhost:puerto`; **U2** la misma con `/` al final; **U3** null; **U4** `localhost:puerto` (sin `http://`) ⚠ PF-6 | CE, CJ |
| HU | http | **W1** un `HttpClient`; **W2** null | CE |

### 4.7 VD · `VentanaAsignarCita.obtenerDatos`

Precondición: ventana recién creada con SOL-002 y SOL-001 en la tabla.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| fila seleccionada | hay una | **T1** SOL-001 | CE |
| fila seleccionada | no hay ninguna | **T2** | CE |
| fecha | inválida: vacía | **W1** sin texto ni valor | CE |
| fecha | elegida en el calendario | **W2** 03/12/2026, sin texto | CE |
| fecha | escrita | **W3** `03/12/2026` | CE |
| fecha | escrita con espacios | **W4** `␣03/12/2026␣` | CJ |
| fecha | inválida: mal escrita | **W5** `mañana` | CE |
| fecha | inválida: día inexistente | **W6** `31/02/2027` ⚠ PF-7 | VL, CJ |
| fecha | 29 de febrero bisiesto | **W7** `29/02/2028` | VL |
| fecha | inválida: 29 de febrero no bisiesto | **W8** `29/02/2027` ⚠ PF-7 | VL (adyacente) |
| hora | dos cifras | **H1** `09:30` | CE |
| hora | una cifra | **H2** `9:30` | CE |
| hora | con espacios | **H3** `␣9:30␣` | CJ |
| hora | primera del día | **H4** `0:00` | VL (límite inferior) |
| hora | última del día | **H5** `23:59` | VL (límite superior) |
| hora | inválida: hora 24 | **H6** `24:00` ⚠ PF-8 | VL (adyacente) |
| hora | inválida: minuto 60 | **H7** `9:60` | VL (adyacente) |
| hora | inválida: vacía | **H8** cadena vacía | CE |
| hora | inválida: otro separador | **H9** `9.30` | CJ |
| hora | inválida: minutos de una cifra | **H10** `9:5` | CJ |
| sala | con texto | **X1** `SALA-RX-1` | CE |
| sala | con espacios | **X2** `␣SALA-RX-1␣` | CJ |
| sala | vacía (la vista no la valida, lo hace el servidor) | **X3** cadena vacía | CE |

`DATOS`: devuelve SOL-001, la fecha a esa hora y la sala recortada. `NULO`: devuelve null.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SA | 7 (I) × 2 (E) × 8 (F) × 10 (S) × 4 (O) × 5 (R) = 22.400, más `datos` null | 22.401 |
| SL | una variable | 6 |
| SC | 2 × 2 × 2 (con reloj) + el constructor sin reloj | 8 + 3 |
| CA / CS / CK | 2 × 7 / 3 / 2 | 14 / 3 / 2 |
| ME | 4 × 4 × 2 | 32 |
| SB / SE / SG | una variable cada uno | 3 / 2 / 2 |
| KA / KC / KK | 2 × 5 / 3 / 2 × 2 | 10 / 3 / 4 |
| HP / HA / HU | 8 / 3 × 5 / 4 × 2 | 8 / 15 / 8 |
| VD | 2 × 8 × 10 × 3 | 480 |
| VM / VF / VT | una variable cada uno | 3 / 5 / 2 |

---

## 6. Each use

Como en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos: si fueran juntos, el primero que se comprueba ocultaría a los demás.

### 6.1 SA

- Postcondiciones: **PC1**, la cita devuelta queda guardada, SOL-001 pasa a CITADA y SOL-002 sigue pendiente; **PC2**, los repositorios quedan como estaban (ninguna cita nueva, los estados no cambian y la cita de SOL-900 sigue igual).
- Oráculo de `OK`: la cita devuelta es `CITA-SOL-001`, de SOL-001, paciente `12345678Z`, Radiografía, con la fecha del caso, la sala **recortada** y estado ASIGNADA.
- Oráculo de `DI(campo)`: `DatosAsignacionInvalidosException` cuyo mensaje contiene el nombre del campo.
- Entradas en el orden I E F S O R.

| Id | Objetivo | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SA-EU-01 | Asignación normal | I1 E1 F1 S1 O1 R1 | OK | PC1 | ✔ `ServicioCitasImplTest.asignaCitaASolicitudPendiente`, `.laSolicitudPasaACitadaTrasAsignar` y `.permiteRecuperarLaCitaPorSolicitud` |
| SA-EU-02 | Id y sala con espacios; un minuto después de ahora; la misma hora ocupada en otra sala distinta de la pedida | I2 E1 F2 S2 O2 R1 | OK ⚠ PF-1 | PC1 | ✘ |
| SA-EU-03 | Un nanosegundo después de ahora; sala de 254 caracteres; la sala está ocupada un minuto después | I1 E1 F3 S3 O3 R1 | OK | PC1 | ✘ |
| SA-EU-04 | Fecha muy lejana; sala de 255 caracteres; otra sala ocupada a la misma hora | I1 E1 F8 S4 O4 R1 | OK | PC1 | ◐ `ServicioCitasImplTest.permiteMismaHoraEnOtraSala` (otra fecha y otra sala; falta PC1 completa) |
| SA-EU-05 | Sala con espacios en los extremos | I1 E1 F1 S9 O1 R1 | OK ⚠ PF-1 | PC1 | ✘ |
| SA-EU-06 | Sala en minúsculas, sin citas | I1 E1 F1 S10 O1 R1 | OK | PC1 | ✘ |
| SA-EU-07 | Id null | I3 E1 F1 S1 O1 R1 | DI(idSolicitud) | PC2 | ◐ `ServicioCitasImplTest.rechazaIdSolicitudNulo` (falta PC2) |
| SA-EU-08 | Id vacío | I4 E1 F1 S1 O1 R1 | DI(idSolicitud) | PC2 | ◐ `ServicioCitasImplTest.rechazaIdSolicitudVacio` (falta PC2) |
| SA-EU-09 | Id en blanco | I5 E1 F1 S1 O1 R1 | DI(idSolicitud) | PC2 | ✘ |
| SA-EU-10 | La solicitud no existe | I6 E1 F1 S1 O1 R1 | NOENC | PC2 | ◐ `ServicioCitasImplTest.rechazaSolicitudInexistente` (falta PC2) |
| SA-EU-11 | Id en minúsculas | I7 E1 F1 S1 O1 R1 | NOENC | PC2 | ✘ |
| SA-EU-12 | La solicitud ya está citada | I1 E2 F1 S1 O1 R1 | NOPEND | PC2 | ◐ `ServicioCitasImplTest.rechazaAsignarDosVecesLaMismaSolicitud` (falta PC2) |
| SA-EU-13 | Fecha igual a ahora | I1 E1 F4 S1 O1 R1 | DI(fechaHora) | PC2 | ◐ `ServicioCitasImplTest.rechazaFechaIgualAAhora` (falta PC2) |
| SA-EU-14 | Un nanosegundo antes de ahora | I1 E1 F5 S1 O1 R1 | DI(fechaHora) | PC2 | ✘ |
| SA-EU-15 | Ayer | I1 E1 F6 S1 O1 R1 | DI(fechaHora) | PC2 | ◐ `ServicioCitasImplTest.rechazaFechaPasada` (falta PC2) |
| SA-EU-16 | Fecha null | I1 E1 F7 S1 O1 R1 | DI(fechaHora) | PC2 | ◐ `ServicioCitasImplTest.rechazaFechaNula` (falta PC2) |
| SA-EU-17 | Sala de 256 caracteres | I1 E1 F1 S5 O1 R1 | DI(sala) ⚠ PF-2 | PC2 | ✘ |
| SA-EU-18 | Sala null | I1 E1 F1 S6 O1 R1 | DI(sala) | PC2 | ✘ |
| SA-EU-19 | Sala vacía | I1 E1 F1 S7 O1 R1 | DI(sala) | PC2 | ◐ `ServicioCitasImplTest.rechazaSalaVacia` (falta PC2) |
| SA-EU-20 | Sala en blanco | I1 E1 F1 S8 O1 R1 | DI(sala) | PC2 | ✘ |
| SA-EU-21 | La sala ya está ocupada a esa hora | I1 E1 F1 S1 O2 R1 | HUECO | PC2 | ◐ `ServicioCitasImplTest.rechazaHuecoOcupadoEnLaMismaSala` y `.huecoOcupadoNoCambiaElEstadoDeLaSolicitud` (falta comprobar que no se guarda la cita) |
| SA-EU-22 | Sala ocupada, pedida con espacios | I1 E1 F1 S9 O2 R1 | HUECO ⚠ PF-1 | PC2 | ✘ |
| SA-EU-23 | Sala ocupada, pedida en minúsculas | I1 E1 F1 S10 O2 R1 | HUECO ⚠ PF-4 | PC2 | ✘ |
| SA-EU-24 | Falla guardar la cita | I1 E1 F1 S1 O1 R2 | ISE | PC2 | ◐ `ControladorCitasTest.falloDeLaBaseDeDatosDevuelveUnMensajeSinDetallesInternos` (lo prueba a través del controlador; falta PC2) |
| SA-EU-25 | Falla guardar la solicitud | I1 E1 F1 S1 O1 R3 | ISE ⚠ PF-3 | PC2 | ✘ |
| SA-EU-26 | Falla comprobar el hueco | I1 E1 F1 S1 O1 R4 | ISE | PC2 | ✘ |
| SA-EU-27 | Falla buscar la solicitud | I1 E1 F1 S1 O1 R5 | ISE | PC2 | ✘ |
| SA-EU-28 | Datos null | `datos` null; E1 O1 R1 | `DatosAsignacionInvalidosException` | PC2 | ◐ `ServicioCitasImplTest.rechazaDatosNulos` (falta PC2) |

### 6.2 VD

Entradas en el orden T W H X. Postcondición: los campos no cambian.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VD-EU-01 | Fecha elegida en el calendario y hora de dos cifras | T1 W2 H1 X1 | DATOS | ◐ `VentanaAsignarCitaTest.obtenerDatosLeeLaSolicitudSeleccionadaYElFormulario` (otra hora y sala) |
| VD-EU-02 | Fecha escrita y hora de una cifra | T1 W3 H2 X2 | DATOS | ◐ `VentanaAsignarCitaTest.admiteLaHoraConUnSoloDigito` y `.leeLaFechaEscritaAManoAunqueNoSeHayaPulsadoIntro` (por separado) |
| VD-EU-03 | Fecha y hora con espacios; sala vacía | T1 W4 H3 X3 | DATOS | ✘ |
| VD-EU-04 | 29 de febrero de un año bisiesto; primera hora del día | T1 W7 H4 X1 | DATOS | ✘ |
| VD-EU-05 | Última hora del día | T1 W3 H5 X1 | DATOS | ✘ |
| VD-EU-06 | Sin solicitud seleccionada | T2 W3 H1 X1 | NULO | ✔ `VentanaAsignarCitaTest.sinSolicitudSeleccionadaDevuelveNulo` |
| VD-EU-07 | Sin fecha | T1 W1 H1 X1 | NULO | ✔ `VentanaAsignarCitaTest.sinFechaDevuelveNulo` |
| VD-EU-08 | Fecha mal escrita | T1 W5 H1 X1 | NULO | ✔ `VentanaAsignarCitaTest.conFechaEscritaMalDevuelveNulo` |
| VD-EU-09 | 31 de febrero | T1 W6 H1 X1 | NULO ⚠ PF-7 | ✘ |
| VD-EU-10 | 29 de febrero de un año no bisiesto | T1 W8 H1 X1 | NULO ⚠ PF-7 | ✘ |
| VD-EU-11 | Hora 24:00 | T1 W3 H6 X1 | NULO ⚠ PF-8 | ✘ |
| VD-EU-12 | Minuto 60 | T1 W3 H7 X1 | NULO | ✘ |
| VD-EU-13 | Hora vacía | T1 W3 H8 X1 | NULO | ✘ |
| VD-EU-14 | Hora con punto | T1 W3 H9 X1 | NULO | ◐ `VentanaAsignarCitaTest.conHoraMalEscritaDevuelveNulo` (otro texto) |
| VD-EU-15 | Minutos de una cifra | T1 W3 H10 X1 | NULO | ✘ |

### 6.3 Unidades con una sola variable

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SL-EU-01 | Sin solicitudes | L1 | lista vacía | ✘ |
| SL-EU-02 | Una pendiente | L2 | `[SOL-A]` | ✘ |
| SL-EU-03 | Orden por prioridad | L3 | `[SOL-U, SOL-P, SOL-O]` | ✔ `ServicioCitasImplTest.listaPendientesOrdenadasPorPrioridad` |
| SL-EU-04 | Las citadas no salen | L4 | `[SOL-U, SOL-O]` | ✔ `ServicioCitasImplTest.unaSolicitudCitadaDejaDeSalirEnPendientes` |
| SL-EU-05 | Empate de prioridad: se mantiene el orden de llegada | L5 | `[SOL-U1, SOL-U2, SOL-O]` | ✘ |
| SL-EU-06 | El repositorio falla | L6 | `IllegalStateException` | ✘ |
| SC-EU-05 | Constructor sin reloj | repositorios válidos | usa la hora del sistema: rechaza «hace un minuto» y acepta «mañana» | ◐ `ServicioCitasImplTest.elConstructorSinRelojFunciona` (no comprueba que use la hora del sistema) |
| SC-EU-06 / 07 | Constructor sin reloj, cada repositorio null | N V / V N | `NullPointerException` | ✘ |
| CS-EU-01 | Lista del servicio | servicio con una pendiente | la misma lista | ◐ `ControladorCitasTest.devuelveLasSolicitudesPendientes` (solo el tamaño) |
| CS-EU-02 | Sin pendientes | lista vacía | lista vacía | ✘ |
| CS-EU-03 | El servicio falla | `IllegalStateException` | se propaga (`RutasCitas` responde 500) | ✘ |
| CK-EU-02 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| SB-EU-01 | Buscar existente | `SOL-001` | la solicitud | ✘ |
| SB-EU-02 / 03 | Buscar inexistente o null | `SOL-999` / null | vacío | ✘ |
| SE-EU-01 / 02 | Buscar por estado | PENDIENTE / CITADA | `[SOL-001]` / `[SOL-002]` | ✘ |
| SG-EU-01 | Guardar una nueva | SOL-003 | se añade al final | ✘ |
| SG-EU-02 | Guardar con un id existente | SOL-001 CITADA | la sustituye sin duplicarla ni cambiar el orden | ✘ |
| KC-EU-01 | Cargar con solicitudes | L1 | la vista muestra la lista | ✔ `ControladorAsignarCitaImplTest.cargaLasSolicitudesPendientesEnLaVista` |
| KC-EU-02 | Cargar sin solicitudes | L2 | la vista muestra la lista vacía | ✘ |
| KC-EU-03 | Cargar sin conexión | L3 | error «No se ha podido conectar…» | ✔ `ControladorAsignarCitaImplTest.sinConexionAlCargarMuestraError` |
| HP-EU-01 | Dos solicitudes | H1 | las dos, en orden; `GET /solicitudes/pendientes` | ◐ `ClienteCitasHttpTest.pideLasSolicitudesPendientesIgnorandoLosCamposQueNoUsa` (una sola) |
| HP-EU-02 | Lista vacía | H2 | lista vacía | ✘ |
| HP-EU-03 | Campo desconocido | H3 | lo ignora | ✔ `ClienteCitasHttpTest.pideLasSolicitudesPendientesIgnorandoLosCamposQueNoUsa` |
| HP-EU-04 | Respuesta que no es JSON | H4 | `ErrorComunicacionException` | ✘ |
| HP-EU-05 | Respuesta `null` | H5 | `ErrorComunicacionException` ⚠ PF-5 | ✘ |
| HP-EU-06 | Sin cuerpo | H6 | `ErrorComunicacionException` | ✘ |
| HP-EU-07 | Servidor apagado | H7 | `ErrorComunicacionException` | ✘ |
| HP-EU-08 | Hilo interrumpido | H8 | `ErrorComunicacionException` y el hilo sigue interrumpido | ✘ |
| VM-EU-01 | Mostrar dos solicitudes | dos | cada columna muestra su dato, en el orden recibido | ◐ `VentanaAsignarCitaTest.muestraLasSolicitudesEnLaTabla` (solo cuenta las filas) |
| VM-EU-02 | Mostrar lista vacía | vacía | tabla vacía | ✘ |
| VM-EU-03 | Recargar | otra lista | sustituye las filas y quita la selección | ✘ |
| VF-EU-01 a 04 | Conversor de fecha | null, en blanco, `3/12/2026`, `␣03/12/2026␣` | null, null, 03/12/2026, 03/12/2026 | ✘ |
| VF-EU-05 | Fecha imposible | `31/02/2027` | error de formato ⚠ PF-7 | ✘ |
| VT-EU-01 / 02 | Fecha a texto | null / 03/12/2026 | cadena vacía / `3/12/2026` | ✘ |

VF y VT solo existen tras corregir PF-7 (el conversor es nuevo, anexo C).

### 6.4 Unidades con dos o tres variables

En ellas pairwise coincide con el producto cartesiano, o casi. Los casos están en el apartado 7.3 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| SC | SC-PW-01 y SC-EU-02 a 04 | 4 |
| CA | CA-PW-01 a 07 y 08 | 8 |
| ME | ME-PW-01, 02, 07, 12, 13, 14 | 6 |
| KA | KA-PW-01 a 06 | 6 |
| KK | KK-PW-01 a 03 | 3 |
| HA | HA-PW-01 a 05, 06 y 11 | 7 |
| HU | HU-PW-01 a 05 | 5 |

---

## 7. Pairwise

### 7.1 SA

**Construcción.** Algoritmo de crecimiento por parámetros (**IPO**, *In-Parameter-Order*), como en el CdU22:

1. Se ordenan las variables: S (10 valores), F (8), I (7), R (5), O (4) y E (2).
2. Se parte del producto S × F: 80 casos. Es el mínimo posible, porque cada par (S, F) necesita un caso distinto.
3. Crecimiento horizontal: se añade la variable siguiente y, en cada caso, se elige el valor que cubre más pares nuevos.
4. Crecimiento vertical: los pares que quedan sin cubrir se meten en casos nuevos. Aquí no ha hecho falta ninguno.

Un programa auxiliar, que no forma parte del proyecto, ha construido la tabla y ha comprobado los **519 pares**: no falta ninguno. Salen **80 casos**, frente a 22.401 del producto cartesiano. `datos` null no forma pares y se queda en SA-EU-28.

- **Postcondiciones:** PC1 si el resultado es OK y PC2 en el resto.
- **Oráculo con varios campos inválidos:** `DI(a, b)` significa `DatosAsignacionInvalidosException` cuyo mensaje nombra **alguno** de esos campos, porque el contrato no fija en qué orden se validan.
- **Orden entre excepciones distintas:** cuando hay varias causas, el resultado esperado sigue el orden del pseudocódigo (primero los datos, después buscar la solicitud, su estado, el hueco y por último guardar). Es la suposición S-1 del apartado 11.
- Entradas en el orden I E F S O R.

| Id | Entradas | Resultado esperado | Post. |
|---|---|---|---|
| SA-PW-001 | I1 E1 F1 S1 O1 R1 | OK | PC1 |
| SA-PW-002 | I1 E2 F2 S2 O2 R2 | NOPEND | PC2 |
| SA-PW-003 | I1 E1 F3 S3 O3 R3 | ISE ⚠ PF-3 | PC2 |
| SA-PW-004 | I1 E1 F4 S4 O4 R4 | DI(fechaHora) | PC2 |
| SA-PW-005 | I1 E2 F5 S5 O1 R5 | DI(sala, fechaHora) | PC2 |
| SA-PW-006 | I1 E1 F6 S6 O2 R1 | DI(sala, fechaHora) | PC2 |
| SA-PW-007 | I1 E2 F7 S7 O3 R1 | DI(sala, fechaHora) | PC2 |
| SA-PW-008 | I1 E2 F8 S8 O4 R1 | DI(sala) | PC2 |
| SA-PW-009 | I1 E1 F1 S9 O3 R2 | ISE | PC2 |
| SA-PW-010 | I1 E2 F1 S10 O2 R3 | NOPEND | PC2 |
| SA-PW-011 | I2 E1 F2 S1 O4 R3 | ISE ⚠ PF-1 | PC2 |
| SA-PW-012 | I2 E2 F1 S2 O1 R4 | NOPEND ⚠ PF-1 | PC2 |
| SA-PW-013 | I2 E2 F4 S3 O2 R1 | DI(fechaHora) | PC2 |
| SA-PW-014 | I2 E2 F3 S4 O1 R2 | NOPEND ⚠ PF-1 | PC2 |
| SA-PW-015 | I2 E1 F6 S5 O3 R2 | DI(sala, fechaHora) | PC2 |
| SA-PW-016 | I2 E1 F5 S6 O4 R2 | DI(sala, fechaHora) | PC2 |
| SA-PW-017 | I2 E1 F8 S7 O2 R5 | DI(sala) | PC2 |
| SA-PW-018 | I2 E1 F7 S8 O1 R2 | DI(sala, fechaHora) | PC2 |
| SA-PW-019 | I2 E2 F2 S9 O1 R1 | NOPEND ⚠ PF-1 | PC2 |
| SA-PW-020 | I2 E1 F2 S10 O3 R4 | ISE ⚠ PF-1 | PC2 |
| SA-PW-021 | I3 E2 F3 S1 O2 R4 | DI(idSolicitud) | PC2 |
| SA-PW-022 | I3 E1 F4 S2 O1 R3 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-023 | I3 E1 F1 S3 O4 R5 | DI(idSolicitud) | PC2 |
| SA-PW-024 | I3 E1 F2 S4 O3 R1 | DI(idSolicitud) | PC2 |
| SA-PW-025 | I3 E1 F7 S5 O2 R3 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-026 | I3 E2 F8 S6 O1 R2 | DI(idSolicitud, sala) | PC2 |
| SA-PW-027 | I3 E1 F5 S7 O1 R3 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-028 | I3 E2 F6 S8 O1 R3 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-029 | I3 E1 F3 S9 O4 R5 | DI(idSolicitud) | PC2 |
| SA-PW-030 | I3 E1 F3 S10 O1 R1 | DI(idSolicitud) | PC2 |
| SA-PW-031 | I4 E1 F4 S1 O3 R2 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-032 | I4 E2 F3 S2 O4 R1 | DI(idSolicitud) | PC2 |
| SA-PW-033 | I4 E1 F2 S3 O1 R4 | DI(idSolicitud) | PC2 |
| SA-PW-034 | I4 E1 F1 S4 O2 R3 | DI(idSolicitud) | PC2 |
| SA-PW-035 | I4 E1 F8 S5 O3 R4 | DI(idSolicitud, sala) | PC2 |
| SA-PW-036 | I4 E1 F7 S6 O3 R5 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-037 | I4 E1 F6 S7 O4 R4 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-038 | I4 E1 F5 S8 O2 R4 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-039 | I4 E1 F4 S9 O2 R3 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-040 | I4 E1 F4 S10 O4 R5 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-041 | I5 E1 F5 S1 O3 R1 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-042 | I5 E2 F6 S2 O1 R5 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-043 | I5 E1 F7 S3 O4 R2 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-044 | I5 E1 F8 S4 O2 R3 | DI(idSolicitud) | PC2 |
| SA-PW-045 | I5 E1 F1 S5 O4 R1 | DI(idSolicitud, sala) | PC2 |
| SA-PW-046 | I5 E1 F2 S6 O1 R4 | DI(idSolicitud, sala) | PC2 |
| SA-PW-047 | I5 E1 F3 S7 O1 R2 | DI(idSolicitud, sala) | PC2 |
| SA-PW-048 | I5 E1 F4 S8 O3 R5 | DI(idSolicitud, sala, fechaHora) | PC2 |
| SA-PW-049 | I5 E1 F5 S9 O1 R4 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-050 | I5 E1 F5 S10 O1 R2 | DI(idSolicitud, fechaHora) | PC2 |
| SA-PW-051 | I6 E1 F6 S1 O1 R5 | DI(fechaHora) | PC2 |
| SA-PW-052 | I6 E2 F5 S2 O3 R1 | DI(fechaHora) | PC2 |
| SA-PW-053 | I6 E1 F8 S3 O2 R2 | NOENC | PC2 |
| SA-PW-054 | I6 E1 F7 S4 O4 R4 | DI(fechaHora) | PC2 |
| SA-PW-055 | I6 E1 F2 S5 O1 R3 | DI(sala) ⚠ PF-2 (desactivado: PF-2 pendiente) | PC2 |
| SA-PW-056 | I6 E1 F1 S6 O1 R3 | DI(sala) | PC2 |
| SA-PW-057 | I6 E1 F4 S7 O1 R1 | DI(sala, fechaHora) | PC2 |
| SA-PW-058 | I6 E1 F3 S8 O1 R1 | DI(sala) | PC2 |
| SA-PW-059 | I6 E1 F6 S9 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-060 | I6 E1 F6 S10 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-061 | I7 E1 F7 S1 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-062 | I7 E2 F8 S2 O2 R2 | NOENC | PC2 |
| SA-PW-063 | I7 E1 F5 S3 O3 R3 | DI(fechaHora) | PC2 |
| SA-PW-064 | I7 E1 F6 S4 O4 R5 | DI(fechaHora) | PC2 |
| SA-PW-065 | I7 E1 F3 S5 O1 R4 | DI(sala) ⚠ PF-2 (desactivado: PF-2 pendiente) | PC2 |
| SA-PW-066 | I7 E1 F4 S6 O1 R1 | DI(sala, fechaHora) | PC2 |
| SA-PW-067 | I7 E1 F1 S7 O1 R1 | DI(sala) | PC2 |
| SA-PW-068 | I7 E1 F2 S8 O1 R5 | DI(sala) | PC2 |
| SA-PW-069 | I7 E1 F7 S9 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-070 | I7 E1 F7 S10 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-071 | I1 E1 F1 S8 O1 R1 | DI(sala) | PC2 |
| SA-PW-072 | I1 E1 F2 S7 O1 R1 | DI(sala) | PC2 |
| SA-PW-073 | I1 E1 F3 S6 O1 R1 | DI(sala) | PC2 |
| SA-PW-074 | I1 E1 F4 S5 O1 R1 | DI(sala, fechaHora) | PC2 |
| SA-PW-075 | I1 E1 F5 S4 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-076 | I1 E1 F6 S3 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-077 | I1 E1 F7 S2 O1 R1 | DI(fechaHora) | PC2 |
| SA-PW-078 | I1 E1 F8 S1 O1 R1 | OK | PC1 |
| SA-PW-079 | I1 E1 F8 S10 O1 R1 | OK | PC1 |
| SA-PW-080 | I1 E1 F8 S9 O1 R1 | OK ⚠ PF-1 | PC1 |

Test actual: ninguno de los 80 casos estaba cubierto (✘). SA-PW-001 repite las entradas de SA-EU-01.

### 7.2 VD

Mismo algoritmo, con el orden H (10), W (8), X (3) y T (2). Se cubren los **176 pares** en **80 casos** (el mínimo, H × W), frente a 480 del producto cartesiano. Entradas en el orden T W H X.

| Id | Entradas | Resultado esperado |
|---|---|---|
| VD-PW-01 | T1 W1 H1 X1 | NULO |
| VD-PW-02 | T2 W2 H1 X2 | NULO |
| VD-PW-03 | T1 W3 H1 X3 | DATOS |
| VD-PW-04 | T2 W4 H1 X1 | NULO |
| VD-PW-05 | T1 W5 H1 X1 | NULO |
| VD-PW-06 | T1 W6 H1 X1 | NULO ⚠ PF-7 |
| VD-PW-07 | T1 W7 H1 X1 | DATOS |
| VD-PW-08 | T1 W8 H1 X1 | NULO ⚠ PF-7 |
| VD-PW-09 | T1 W1 H2 X2 | NULO |
| VD-PW-10 | T1 W2 H2 X1 | DATOS |
| VD-PW-11 | T2 W3 H2 X1 | NULO |
| VD-PW-12 | T1 W4 H2 X3 | DATOS |
| VD-PW-13 | T2 W5 H2 X2 | NULO |
| VD-PW-14 | T2 W6 H2 X2 | NULO |
| VD-PW-15 | T2 W7 H2 X2 | NULO |
| VD-PW-16 | T2 W8 H2 X2 | NULO |
| VD-PW-17 | T2 W1 H3 X3 | NULO |
| VD-PW-18 | T1 W2 H3 X1 | DATOS |
| VD-PW-19 | T1 W3 H3 X2 | DATOS |
| VD-PW-20 | T1 W4 H3 X2 | DATOS |
| VD-PW-21 | T1 W5 H3 X3 | NULO |
| VD-PW-22 | T1 W6 H3 X3 | NULO ⚠ PF-7 |
| VD-PW-23 | T1 W7 H3 X3 | DATOS |
| VD-PW-24 | T1 W8 H3 X3 | NULO ⚠ PF-7 |
| VD-PW-25 | T1 W1 H4 X1 | NULO |
| VD-PW-26 | T2 W2 H4 X3 | NULO |
| VD-PW-27 | T1 W3 H4 X2 | DATOS |
| VD-PW-28 | T1 W4 H4 X1 | DATOS |
| VD-PW-29 | T1 W5 H4 X1 | NULO |
| VD-PW-30 | T1 W6 H4 X1 | NULO ⚠ PF-7 |
| VD-PW-31 | T1 W7 H4 X1 | DATOS |
| VD-PW-32 | T1 W8 H4 X1 | NULO ⚠ PF-7 |
| VD-PW-33 | T1 W1 H5 X1 | NULO |
| VD-PW-34 | T2 W2 H5 X2 | NULO |
| VD-PW-35 | T1 W3 H5 X3 | DATOS |
| VD-PW-36 | T1 W4 H5 X1 | DATOS |
| VD-PW-37 | T1 W5 H5 X1 | NULO |
| VD-PW-38 | T1 W6 H5 X1 | NULO ⚠ PF-7 |
| VD-PW-39 | T1 W7 H5 X1 | DATOS |
| VD-PW-40 | T1 W8 H5 X1 | NULO ⚠ PF-7 |
| VD-PW-41 | T1 W1 H6 X1 | NULO |
| VD-PW-42 | T2 W2 H6 X2 | NULO |
| VD-PW-43 | T1 W3 H6 X3 | NULO ⚠ PF-8 |
| VD-PW-44 | T1 W4 H6 X1 | NULO ⚠ PF-8 |
| VD-PW-45 | T1 W5 H6 X1 | NULO |
| VD-PW-46 | T1 W6 H6 X1 | NULO ⚠ PF-7, PF-8 |
| VD-PW-47 | T1 W7 H6 X1 | NULO ⚠ PF-8 |
| VD-PW-48 | T1 W8 H6 X1 | NULO ⚠ PF-7, PF-8 |
| VD-PW-49 | T1 W1 H7 X1 | NULO |
| VD-PW-50 | T2 W2 H7 X2 | NULO |
| VD-PW-51 | T1 W3 H7 X3 | NULO |
| VD-PW-52 | T1 W4 H7 X1 | NULO |
| VD-PW-53 | T1 W5 H7 X1 | NULO |
| VD-PW-54 | T1 W6 H7 X1 | NULO |
| VD-PW-55 | T1 W7 H7 X1 | NULO |
| VD-PW-56 | T1 W8 H7 X1 | NULO |
| VD-PW-57 | T1 W1 H8 X1 | NULO |
| VD-PW-58 | T2 W2 H8 X2 | NULO |
| VD-PW-59 | T1 W3 H8 X3 | NULO |
| VD-PW-60 | T1 W4 H8 X1 | NULO |
| VD-PW-61 | T1 W5 H8 X1 | NULO |
| VD-PW-62 | T1 W6 H8 X1 | NULO |
| VD-PW-63 | T1 W7 H8 X1 | NULO |
| VD-PW-64 | T1 W8 H8 X1 | NULO |
| VD-PW-65 | T1 W1 H9 X1 | NULO |
| VD-PW-66 | T2 W2 H9 X2 | NULO |
| VD-PW-67 | T1 W3 H9 X3 | NULO |
| VD-PW-68 | T1 W4 H9 X1 | NULO |
| VD-PW-69 | T1 W5 H9 X1 | NULO |
| VD-PW-70 | T1 W6 H9 X1 | NULO |
| VD-PW-71 | T1 W7 H9 X1 | NULO |
| VD-PW-72 | T1 W8 H9 X1 | NULO |
| VD-PW-73 | T1 W1 H10 X1 | NULO |
| VD-PW-74 | T2 W2 H10 X2 | NULO |
| VD-PW-75 | T1 W3 H10 X3 | NULO |
| VD-PW-76 | T1 W4 H10 X1 | NULO |
| VD-PW-77 | T1 W5 H10 X1 | NULO |
| VD-PW-78 | T1 W6 H10 X1 | NULO |
| VD-PW-79 | T1 W7 H10 X1 | NULO |
| VD-PW-80 | T1 W8 H10 X1 | NULO |

### 7.3 Unidades con dos o tres variables

| Unidad | Casos | Entradas y resultado esperado |
|---|---|---|
| SC | SC-PW-01 a 04 | `V V V` objeto creado; `V N N`, `N V N` y `N N V` `NullPointerException` (matriz ortogonal L4: cubre los 12 pares de tres variables binarias) |
| CA | CA-PW-01 a 14 | J1 y J2 con V1 a V7. V1: `(true, "Cita asignada para la solicitud SOL-001 el 2026-11-17T10:00 en SALA-RX-1.")`; V2 a V5: `(false, mensaje de la excepción)`; V6: `(false, ERROR_GUARDAR_CITA)`; V7: se propaga `IllegalArgumentException`. Con J2 el servicio recibe null tal cual |
| ME | ME-PW-01 a 16 | Q × T (16 pares) con Z repartido para cubrir los pares Q-Z y T-Z. Todos dan `false`; el único `true` (Q1 T1 Z2) es ME-DC-01 |
| KA | KA-PW-01 a 10 | V1 × C1 a C5 y V2 × C1 a C5. V1 C1: éxito y recarga; C2: error del servidor, sin recargar; C3: error de conexión; C4: error de conexión ⚠ PF-5; C5: éxito y después error de conexión; V2: error «Seleccione…» sin llamar al servidor |
| KK | KK-PW-01 a 04 | `V V` objeto creado; `V N`, `N V` y `N N` `NullPointerException` |
| HA | HA-PW-01 a 15 | Y1 a Y3 × H1 a H5. H1 y H2: el resultado del servidor; H3 a H5: `ErrorComunicacionException` (H4 ⚠ PF-5). Además, el servidor recibe `POST /citas` con los mismos datos en JSON y UTF-8 |
| HU | HU-PW-01 a 08 | U1 y U2 con W1: funciona y la ruta no tiene barras repetidas; U4 con W1: `ErrorComunicacionException` al llamar ⚠ PF-6; el resto, `NullPointerException` |

### 7.4 Comprobación con PICT

`docs/testing/CdU25-SA.pict.txt` y `CdU25-VD.pict.txt` son los modelos para la herramienta PICT de Microsoft, y los ficheros `.semilla.txt`, los 80 casos de cada tabla. Con `pict CdU25-SA.pict.txt /e:CdU25-SA.semilla.txt`, PICT no debe añadir ningún caso.

---

## 8. Cobertura de decisiones

### 8.1 SA (d1 a d7)

| Id | Objetivo | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SA-DC-01 | Todas a false | I1 E1 F1 S1 O1 R1 | OK | PC1 | = SA-EU-01 (✔) |
| SA-DC-02 | d1 true | `datos` null | DI | PC2 | = SA-EU-28 |
| SA-DC-03 | d2 true | I3 E1 F1 S1 O1 R1 | DI(idSolicitud) | PC2 | = SA-EU-07 |
| SA-DC-04 | d3 true | I1 E1 F7 S1 O1 R1 | DI(fechaHora) | PC2 | = SA-EU-16 |
| SA-DC-05 | d4 true | I1 E1 F4 S1 O1 R1 | DI(fechaHora) | PC2 | = SA-EU-13 |
| SA-DC-06 | d5 true | I6 E1 F1 S1 O1 R1 | NOENC | PC2 | = SA-EU-10 |
| SA-DC-07 | d6 true | I1 E2 F1 S1 O1 R1 | NOPEND | PC2 | = SA-EU-12 |
| SA-DC-08 | d7 true | I1 E1 F1 S1 O2 R1 | HUECO | PC2 | = SA-EU-21 |

Ocho casos es el mínimo: siete decisiones acaban en excepción y cada una necesita su caso, más uno que las deje todas a false.

### 8.2 Resto de unidades

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| ME-DC-01 | La condición `sala.equals Y fecha.equals` true | Q1 T1 Z2 | true | ✘ |
| ME-DC-02 | false | Q1 T2 Z2 | false | = ME-PW-02 |
| KA-DC-01 | d1 «datos null» true | V2 C1 | error «Seleccione…» | = KA-PW-06 |
| KA-DC-02 | d1 false y d2 true | V1 C1 | éxito | = KA-PW-01 |
| KA-DC-03 | d1 false y d2 false | V1 C2 | error del servidor | = KA-PW-02 |
| VD-DC-01 | d1 true (sin fila) | T2 W3 H1 X1 | NULO | = VD-EU-06 |
| VD-DC-02 | d1 false | T1 W3 H2 X2 | DATOS | = VD-EU-02 |
| VD-DC-03 | d2 true (hay texto de fecha) | T1 W3 H2 X2 | DATOS | = VD-EU-02 |
| VD-DC-04 | d2 false (fecha del calendario) | T1 W2 H1 X1 | DATOS | = VD-EU-01 |

Los demás métodos (`ControladorCitas`, `listarSolicitudesPendientes`, `cargarSolicitudes`, el cliente HTTP) no tienen `if` antes de las correcciones. Sus caminos de excepción se cubren como salidas en el apartado 4.

---

## 9. MC/DC

Hay tres decisiones con más de una condición. Para dos condiciones bastan 3 casos. Java evalúa en cortocircuito, así que en la fila en la que domina la primera condición la segunda no se evalúa («–»).

### 9.1 SA · d2, `valor == null || valor.isBlank()` (con idSolicitud y con sala)

| Fila | A (null) | B (en blanco) | A o B | Domina | Caso con idSolicitud | Caso con sala |
|---|---|---|---|---|---|---|
| 1 | true | – | true | A | SA-MC-01 (I3) = SA-EU-07 | SA-MC-04 (S6) = SA-EU-18 |
| 2 | false | true | true | B | SA-MC-02 (I5) = SA-EU-09 | SA-MC-05 (S8) = SA-EU-20 |
| 3 | false | false | false | A y B | SA-MC-03 = SA-EU-01 (✔) | SA-MC-06 = SA-EU-01 (✔) |

`validarTexto` es una sola decisión, pero se prueba con los dos campos porque cada uno produce un mensaje distinto.

### 9.2 VD · d1, `solicitud == null || fecha == null`

| Fila | A (sin fila) | B (sin fecha) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | NULO | A | VD-MC-01 = VD-EU-06 |
| 2 | false | true | NULO | B | VD-MC-02 = VD-EU-07 |
| 3 | false | false | DATOS | A y B | VD-MC-03 = VD-EU-01 |

### 9.3 VD · d2, `texto != null && !texto.isBlank()`

`texto` es el del editor de un `DatePicker`, que nunca es null: la fila «A false» no se puede provocar desde la ventana. Se cubren B true (VD-EU-02, hay texto) y B false (VD-EU-01 y VD-EU-07, sin texto). Queda como cobertura de decisiones, no de MC/DC (apartado 10).

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SA | 22.401 | 28 | 80 | 8 | 6 |
| SL | 6 | 6 | — | — | — |
| SC | 11 | 6 | 4 | — | — |
| CA / CS / CK | 14 / 3 / 2 | 8 / 3 / 2 | 14 / — / — | — | — |
| ME | 32 | 6 | 16 | 2 | — |
| SB / SE / SG | 3 / 2 / 2 | 3 / 2 / 2 | — | — | — |
| KA / KC / KK | 10 / 3 / 4 | 6 / 3 / 3 | 10 / — / 4 | 3 | — |
| HP / HA / HU | 8 / 15 / 8 | 8 / 7 / 5 | — / 15 / 8 | — | — |
| VD | 480 | 15 | 80 | 4 | 3 |
| VM / VF / VT | 3 / 5 / 2 | 3 / 5 / 2 | — | — | — |

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos.
- **Pairwise:** todos los pares posibles: 519 en SA (80 casos) y 176 en VD (80 casos).
- **Decisiones:** las 7 de SA, la de ME, las 2 de KA y las 2 de VD dan true y false.
- **MC/DC:** las decisiones compuestas d2 de SA y d1 de VD. La d2 de VD no se puede completar (9.3).
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Orden de validación.** El servicio se detiene en el primer error. En el pairwise de SA, muchos casos tienen dos valores inválidos y solo se comprueba uno; por eso each use prueba cada valor inválido solo.
- **Reloj inyectado.** Permite usar H, H + 1 ns y H − 1 ns sin depender del momento de la ejecución.
- **Dos repositorios que se escriben uno detrás de otro.** Al pensar «¿y si falla el segundo?» (R3) apareció PF-3.
- **La vista recorta y el servidor no.** El cliente siempre envía los textos recortados, así que PF-1 no se ve desde la aplicación, pero el servidor no puede fiarse de que todos los clientes lo hagan.
- **Formato de fecha por defecto del `DatePicker`.** Depende del idioma del ordenador y no es estricto. De ahí salen PF-7 y el fallo del idioma del anexo C.

---

## 11. Suposiciones del equipo

El contrato (Javadoc de `ServicioCitas` y `VistaAsignarCita`) y RF-18 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. **PF-2 y PF-4 están pendientes de decisión del equipo**: sus tests están desactivados con `@Disabled` y el código no se ha cambiado para ellos.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | El orden entre excepciones distintas cuando hay varias causas | El del pseudocódigo (1.1) | Primero se validan los datos sin tocar la base de datos, y después se consulta en el orden en que se necesita | Aceptada |
| PF-2 | La longitud máxima de la sala | Más de 255 caracteres se rechaza con `DatosAsignacionInvalidosException` | La columna es `VARCHAR(255)`: con MySQL, el usuario solo vería un error genérico | Pendiente |
| PF-3 | Qué pasa si falla una de las dos escrituras | O se guardan la cita y el estado de la solicitud, o ninguno | Si no, queda una cita guardada para una solicitud que sigue pendiente, y se le puede dar otra cita | Aceptada y corregida |
| PF-4 | Si `sala-rx-1` y `SALA-RX-1` son la misma sala | Son la misma: la sala se compara sin distinguir mayúsculas | Así no se pueden dar dos citas a la vez en la misma sala por escribirla distinto | Pendiente |
| PF-5 (controlador) | Qué hace el controlador si el cliente HTTP devuelve null | Muestra el error de conexión | El usuario debe saber que la cita no se ha confirmado. La parte del cliente HTTP sí la fija su contrato | Aceptada y corregida |

---

## Anexo A. Posibles fallos

Se encontraron leyendo el código, antes de ejecutarlo. El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | El servidor no recorta el id ni la sala: `␣SALA-RX-1␣` se guarda con espacios y no choca con `SALA-RX-1`, así que se pueden dar dos citas a la vez en la misma sala | Se recortan: se encuentra la solicitud, se detecta la sala ocupada y se guarda `SALA-RX-1` | `ServicioCitas`: «HuecoOcupadoException si la sala ya está ocupada a esa hora» | SA-EU-02, 05 y 22; SA-PW-011, SA-PW-012, SA-PW-014, SA-PW-019, SA-PW-020, SA-PW-080 |
| PF-2 | Una sala de 256 caracteres se acepta, aunque no cabe en la base de datos | `DatosAsignacionInvalidosException` | Suposición pendiente (apartado 11) | SA-EU-17; SA-PW-055, SA-PW-065 |
| PF-3 | Si falla marcar la solicitud como citada, la cita ya se ha guardado | No se guarda nada (PC2) | Suposición aceptada (apartado 11) | SA-EU-25; SA-PW-003 |
| PF-4 | `sala-rx-1` no choca con `SALA-RX-1` | `HuecoOcupadoException` | Suposición pendiente (apartado 11) | SA-EU-23 |
| PF-5 | Si el servidor responde `null`, el cliente HTTP devuelve null (o lanza `NullPointerException`) y el controlador lanza `NullPointerException` | `ErrorComunicacionException`, y el controlador muestra el error de conexión | `ClienteCitas`; en el controlador, suposición aceptada | HP-EU-05; HA-PW-04, 09 y 14; KA-PW-04 |
| PF-6 | Con una URL sin `http://`, se lanza `IllegalArgumentException`, que el controlador no captura | `ErrorComunicacionException` | Es un fallo de comunicación con el servidor | HU-PW-04 |
| PF-7 | `31/02/2027` y `29/02/2027` se aceptan como el 28/02/2027 | `obtenerDatos` devuelve null | `VistaAsignarCita`: «null si están incompletos o mal escritos» | VD-EU-09, 10; VF-EU-05; VD-PW-06, VD-PW-08, VD-PW-22, VD-PW-24, VD-PW-30, VD-PW-32, VD-PW-38, VD-PW-40, VD-PW-46, VD-PW-48 |
| PF-8 | `24:00` se acepta como las 00:00 **del mismo día** (24 horas antes de lo escrito) | `obtenerDatos` devuelve null | `VistaAsignarCita`: «null si están mal escritos» | VD-EU-11; VD-PW-43, VD-PW-44, VD-PW-46, VD-PW-47, VD-PW-48 |

---

## Anexo B. Implementación (fase 2)

- Los casos ✔ no se implementan. Los ✘ y los ◐ están en clases nuevas terminadas en `CdU25Test`; los ◐, con el oráculo completo. Los tests anteriores no se han tocado. Los «= ID» se implementan una sola vez.
- Los casos se agrupan por criterio con `@Nested`. Los pairwise de SA y VD se leen de `src/test/resources/cdu25/`, generados a partir de las tablas del apartado 7. Los ⚠ pendientes van en métodos aparte con `@Disabled`.
- Cada clase tiene un intérprete (`comprobar`) que prepara el escenario a partir de los códigos, ejecuta el caso y comprueba el resultado y la postcondición.
- Clases: `ServicioCitasImplCdU25Test`, `ControladorCitasCdU25Test`, `CitaRepositorioEnMemoriaCdU25Test` y `SolicitudRepositorioEnMemoriaCdU25Test` (servidor); `ControladorAsignarCitaImplCdU25Test`, `ClienteCitasHttpCdU25Test` y `VentanaAsignarCitaCdU25Test` (cliente).
- No se ha cambiado ningún `pom.xml`: según lo que pidió la profesora el 30/11, el `pom` padre solo cambia en las releases.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Los tests nuevos se ejecutaron contra el código de `develop` sin corregir.

| Módulo | Tests nuevos | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 161 | 148 | 11 | 2 |
| cliente (sistema en español) | 145 | 123 | 22 | 0 |

Todos los fallos son casos ⚠, y **todos los posibles fallos corregibles se confirmaron**:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-1 | SA-EU-02, 05 y 22; SA-PW-011, SA-PW-012, SA-PW-014, SA-PW-019, SA-PW-020, SA-PW-080 | No encontraba `␣SOL-001␣`, guardaba la sala con espacios y no detectaba que estaba ocupada |
| PF-3 | SA-EU-25, SA-PW-003 | Lanzaba la excepción, pero la cita quedaba guardada con la solicitud pendiente |
| PF-5 | HP-EU-05; HA-PW-04, 09 y 14; KA-PW-04 | `List.of(null)` lanzaba `NullPointerException`; `asignarCita` devolvía null y el controlador lanzaba `NullPointerException` |
| PF-6 | HU-PW-04 | Lanzaba `IllegalArgumentException` |
| PF-7 | VD-EU-09 y 10; VD-PW-06, VD-PW-08, VD-PW-22, VD-PW-24, VD-PW-30, VD-PW-32, VD-PW-38, VD-PW-40, VD-PW-46, VD-PW-48 | Leía el 31/02/2027 y el 29/02/2027 como 28/02/2027 |
| PF-8 | VD-EU-11; VD-PW-43, VD-PW-44, VD-PW-46, VD-PW-47, VD-PW-48 | Leía `24:00` como las 00:00 del mismo día |

**Fallo que no estaba previsto: la fecha depende del idioma del ordenador.** Con el sistema en inglés, el conversor por defecto del `DatePicker` usa el formato mes/día/año: `03/12/2026` se leía como el **12 de marzo** y `29/02/2028` se rechazaba. En esa ejecución fallaron además VD-EU-02 a 05 y los VD-PW con W3, W4 y W7 que esperan DATOS. Se corrige con el mismo cambio que PF-7.

### Fallos corregidos

Las entradas y los oráculos de los tests no se han cambiado.

| Código | Corrección | Casos que ahora pasan |
|---|---|---|
| PF-1 | `ServicioCitasImpl.asignarCita` recorta `idSolicitud` y `sala` después de validarlos | Los 9 de PF-1 |
| PF-3 | Primero se marca la solicitud como CITADA y después se guarda la cita; si falla guardar la cita, se vuelve a guardar la solicitud como estaba | SA-EU-25 y SA-PW-003 (y SA-EU-24 sigue pasando) |
| PF-5 | `ClienteCitasHttp` lanza `ErrorComunicacionException` si la respuesta está vacía o es `null`; `ControladorAsignarCitaImpl` muestra el error de conexión si recibe null | Los 5 de PF-5 |
| PF-6 | `ClienteCitasHttp` convierte la `IllegalArgumentException` de una URL inválida en `ErrorComunicacionException` | HU-PW-04 |
| PF-7 y el del idioma | `VentanaAsignarCita` usa su propio conversor de fecha, `d/M/uuuu` con `ResolverStyle.STRICT`, igual en cualquier idioma | Los de PF-7 y los del idioma |
| PF-8 | El formato de hora `H:mm` pasa a ser `STRICT` | Los de PF-8 |

### Fallos sin corregir: tests desactivados

Llevan `@Disabled("PF-x: pendiente de decisión del equipo, ver apartado 11")`.

| Código | Casos desactivados | Por qué |
|---|---|---|
| PF-2 | SA-EU-17; SA-PW-055 y 065 | El contrato no fija una longitud máxima |
| PF-4 | SA-EU-23 | El contrato no dice si las salas distinguen mayúsculas |

Son 4 casos en 3 métodos. La consola de JUnit cuenta 2 tests y 1 contenedor omitidos, porque el parametrizado desactivado (SA-PW-055 y 065) cuenta como un contenedor.

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| KA | nueva: respuesta null | KA-PW-04 | KA-PW-01 |
| HP / HA | nueva: respuesta vacía o null | HP-EU-05 y 06, HA-PW-04 | HP-EU-01 |
| VF / VT | nuevas: texto vacío y fecha null (conversor nuevo) | VF-EU-01 y 02, VT-EU-01 | VF-EU-03, VT-EU-02 |

Las decisiones nuevas tienen una sola condición o están ya cubiertas en sus dos valores. PF-3 no añade ninguna decisión (es un `try/catch`).

### Segunda ejecución (con las correcciones)

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 937 (776 anteriores y 161 nuevos) | 930 | 0 | 7 (4 del CdU22 y 3 del CdU25) |
| cliente | 818 (671 anteriores y 147 nuevos) | 818 | 0 | 0 |

Recuentos de la consola de JUnit 5. Los tests de la ventana se ejecutaron con el sistema en español y en inglés, con el mismo resultado. En `mvn verify` hay que sumar `CitaRepositorioMySqlTest`, `SolicitudRepositorioMySqlTest` y `PacienteRepositorioMySqlCdU22Test`, que usan Mockito.

| Clase nueva | Ejecutados | Fallan | Omitidos |
|---|---|---|---|
| `ServicioCitasImplCdU25Test` | 121, más el parametrizado desactivado | 0 | 3 (PF-2 y PF-4) |
| `ControladorCitasCdU25Test` | 18 | 0 | 0 |
| `CitaRepositorioEnMemoriaCdU25Test` | 17 | 0 | 0 |
| `SolicitudRepositorioEnMemoriaCdU25Test` | 5 | 0 | 0 |
| `ControladorAsignarCitaImplCdU25Test` | 16 | 0 | 0 |
| `ClienteCitasHttpCdU25Test` | 31 | 0 | 0 |
| `VentanaAsignarCitaCdU25Test` | 100 | 0 | 0 |

### JaCoCo (segunda ejecución)

| Módulo | Clase o método | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioCitasImpl` (crítica) | 44/44 (100 %) | 14/14 (100 %) |
| servidor | `ControladorCitas` | 12/12 (100 %) | sin ramas |
| servidor | `RutasCitas` | 26/26 (100 %) | 5/6 (83 %) |
| servidor | `CitaRepositorioEnMemoria.existeCitaEn` | 2/2 (100 %) | sin ramas |
| servidor | `SolicitudRepositorioEnMemoria` | 11/11 (100 %) | 2/2 (100 %) |
| cliente | `ControladorAsignarCitaImpl` | 24/24 (100 %) | 6/6 (100 %) |
| cliente | `ClienteCitasHttp`, métodos del CdU25 | 25/27 (93 %) | 5/6 (83 %) |
| cliente | `VentanaAsignarCita.obtenerDatos` y `fechaEscrita` | 14/14 (100 %) | 7/8 (88 %) |
| cliente | `VentanaAsignarCita` (clase entera) | 60/69 (87 %) | 7/8 (88 %) |
| ambos | records y excepciones del CdU25 | 100 % | sin ramas |

Lo que falta no se puede alcanzar con una prueba unitaria: en `ClienteCitasHttp.asignarCita`, la excepción al convertir un record a JSON (Jackson no falla con estos datos); en `enviar`, el cuerpo null (`BodyHandlers.ofString` nunca lo da); en `fechaEscrita`, el texto null (el editor del `DatePicker` nunca lo es); y en `VentanaAsignarCita`, los diálogos (apartado 2). La regla del equipo (75 % de LINE) se cumple en todas.
