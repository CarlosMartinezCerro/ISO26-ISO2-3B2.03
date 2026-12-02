# CdU27 · Cancelar cita solicitada: diseño de las pruebas

Requisito: RF-18, el personal administrativo cancela las citas de las pruebas solicitadas por los médicos.
Responsable: Lucas Cano · Iteración 3 · Issues #110 (padre), #111 (servidor) y #112 (cliente).
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que `CdU11-diseno-pruebas.md`. Los apartados 1 a 11 describen el código **anterior** a las correcciones; lo que estas cambian está en el anexo C. Todos los DNI son ficticios (RGPD).

**Contexto.** El CdU27 reutiliza las citas y las solicitudes del CdU25 (`CitaRepositorio`, `SolicitudRepositorio`). Al cancelar, la cita y su solicitud pasan a `CANCELADA`, el motivo se guarda en un registro de cancelaciones y la sala queda libre a esa hora (D-016).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`I3`, `M8`...) definido en el apartado 4, y los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades: `SN` servicio (`cancelarCita`), `SC` sus constructores; `CN` controlador del servidor, `CC` su constructor; `KN` controlador del cliente, `KK` su constructor; `HN` cliente HTTP, `HK` sus constructores; `VD` `obtenerDatos`, `VL` `limpiar` y `VB` `alPulsarCancelar` de la ventana. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `VL` valores límite, `PF` posible fallo.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos.
- `␣` es un espacio, `⇥` un tabulador y `↵` un salto de línea.

---

## 1. Pseudocódigo

### 1.1 `ServicioCancelacionCitasImpl` (servidor)

```
constructor(citas, solicitudes, cancelaciones)  -> constructor(..., reloj del sistema)
constructor(citas, solicitudes, cancelaciones, reloj)
    si alguno es null -> NullPointerException

cancelarCita(codigo, motivo)
    d1: si codigo es null O codigo está en blanco -> DatosCancelacionInvalidosException
    d2: si motivo es null O motivo está en blanco -> DatosCancelacionInvalidosException
    id <- codigo sin espacios en los extremos; motivo <- motivo sin espacios en los extremos
    d3: si longitud(motivo) > 200 -> DatosCancelacionInvalidosException
    cita <- citas.buscarPorId(id); si no existe -> CitaNoEncontradaException
    d4: si cita.estado == CANCELADA -> CitaNoCancelableException
    (d4b, añadida al integrar el CdU20; ver C.5): si cita.estado no es ASIGNADA ni CONFIRMADA -> CitaNoCancelableException
    ahora <- reloj
    d5: si cita.fecha es anterior a ahora -> CitaNoCancelableException
    citas.actualizar(cita con estado CANCELADA)
    d6: si existe la solicitud de la cita:
          intentar guardar la solicitud CANCELADA; si falla -> deshacer la cita y relanzar
    cancelaciones.guardar(cita, motivo, ahora)          <- si falla, no se deshace nada (PF-1)
    devolver la cancelación
```

### 1.2 `ControladorCancelacionCitas` (servidor)

```
constructor(servicio): si es null -> NullPointerException
cancelarCita(codigo, motivo)
    intentar
        c <- servicio.cancelarCita(codigo, motivo)
        devolver (true, "Cita <id> del <dd/MM/yyyy HH:mm> en <sala> cancelada.")
    si DatosCancelacionInvalidos, CitaNoEncontrada o CitaNoCancelable -> (false, mensaje de la excepción)
    si IllegalStateException -> (false, ERROR_INTERNO)
    (cualquier otra excepción sale del método: Javalin responde 500 sin cuerpo JSON, PF-3)
```

### 1.3 `ControladorCancelarCitaImpl` (cliente)

```
constructor(vista, cliente): si alguno es null -> NullPointerException
cancelarCita()
    datos <- vista.obtenerDatos()
    d1: si datos es null -> vista.mostrarError(DATOS_INCOMPLETOS) y terminar
    d2: si NO vista.confirmarCancelacion(datos.codigo) -> terminar
    intentar
        r <- cliente.cancelarCita(datos)
        d3: si r es null      -> mostrarError(SIN_CONEXION)
        d4: si r.correcto     -> mostrarExito(r.mensaje) y vista.limpiar()
            si no             -> mostrarError(r.mensaje)
    si ErrorComunicacionException -> mostrarError(SIN_CONEXION)
```

### 1.4 `ClienteCancelacionCitasHttp.cancelarCita` (cliente)

```
constructor(url, http): si alguno es null -> NullPointerException; se quitan las / del final
cancelarCita(datos)
    intentar
        peticion <- POST url + "/citas/" + codificar(datos.codigo) + "/cancelacion", cuerpo {"motivo"}
        respuesta <- http.send(peticion)
        r <- leer ResultadoCancelacion del cuerpo (200 y 400 traen el mismo formato)
        d1: si r es null -> ErrorComunicacionException
        devolver r
    si IllegalArgumentException (URL sin esquema) -> ErrorComunicacionException
    si IOException (red, cuerpo mal formado)      -> ErrorComunicacionException
    si InterruptedException -> se marca el hilo como interrumpido y ErrorComunicacionException
    (datos null o código null: NullPointerException al construir la ruta, PF-2)
```

### 1.5 `VentanaCancelarCita` (cliente)

```
obtenerDatos()
    codigo <- texto del campo sin espacios; motivo <- texto del área sin espacios
    d1: si codigo está vacío O motivo está vacío -> null
    devolver (codigo, motivo)
limpiar(): vacía los dos campos
alPulsarCancelar(accion): engancha la acción al botón
```

## 2. Unidades de prueba

| Unidad | Método | Clase de prueba |
|---|---|---|
| SN | `ServicioCancelacionCitasImpl.cancelarCita` | `ServicioCancelacionCitasImplCdU27Test` |
| SC | constructores del servicio | `ServicioCancelacionCitasImplCdU27Test` |
| CN, CC | `ControladorCancelacionCitas` | `ControladorCancelacionCitasCdU27Test` |
| KN, KK | `ControladorCancelarCitaImpl` | `ControladorCancelarCitaImplCdU27Test` |
| HN, HK | `ClienteCancelacionCitasHttp` | `ClienteCancelacionCitasHttpCdU27Test` |
| VD, VL, VB | `VentanaCancelarCita` | `VentanaCancelarCitaCdU27Test` |

### Exclusiones justificadas

- `RutasCancelacionCitas`: solo lee el cuerpo y elige 200 o 400. Se prueba de extremo a extremo con el servidor arrancado en `RutasCancelacionCitasTest` (cuerpo correcto, sin motivo, mal formado, `null` y segunda cancelación).
- `CancelacionRepositorioEnMemoria`, `Cancelacion`, `DatosCancelacionCita`, `ResultadoCancelacion` y las excepciones: no tienen decisiones; se ejercitan a través de SN, CN, KN y HN.
- Los cambios del CdU27 en el CdU25 (`existeCitaEn` ignora las citas canceladas) se prueban en `ServicioCancelacionCitasImplTest.laCitaCanceladaDejaLibreLaSala`, y las pruebas del CdU25 siguen pasando.
- Los diálogos de la ventana (`confirmarCancelacion`, `mostrarExito`, `mostrarError`) bloquean hasta que alguien los cierra; se sustituyen por una vista falsa en KN.

## 3. Variables que influyen en cada método

| Unidad | Variables |
|---|---|
| SN | código de la cita (I), motivo (M), estado de la cita (E), fecha de la cita respecto a ahora (T), solicitud (S), registro de la cancelación (G) |
| CN | respuesta del servicio (J) |
| KN | datos de la vista (V), confirmación del usuario (C), respuesta del cliente (R) |
| HN | datos (Q), respuesta del servidor (H), URL del servidor (U) |
| VD | texto del código (A), texto del motivo (B) |

## 4. Valores de prueba

Técnicas: clases de equivalencia (CE), valores límite (VL, variante pesada: límite, uno por debajo y uno por encima) y conjetura de errores (CJ).

### 4.1 SN · `ServicioCancelacionCitasImpl.cancelarCita`

| Var. | Código | Valor | Clase | Técnica |
|---|---|---|---|---|
| I | I1 | `CITA-SOL-001` (existe) | válida | CE |
| I | I2 | `␣CITA-SOL-001␣` | válida (se recortan los espacios) | CJ |
| I | I3 | `null` | no válida | CE |
| I | I4 | `""` | no válida | VL (longitud 0) |
| I | I5 | `␣` | no válida | CJ |
| I | I6 | `CITA-SOL-999` (no existe) | no válida | CE |
| I | I7 | `cita-sol-001` (minúsculas) | no válida: los códigos distinguen mayúsculas | CJ |
| M | M1 | `Avería del equipo` | válida | CE |
| M | M2 | `␣Avería del equipo␣` | válida (se guarda sin espacios) | CJ |
| M | M3 | `null` | no válida | CE |
| M | M4 | `""` | no válida | VL (0 caracteres) |
| M | M5 | `⇥` | no válida | CJ |
| M | M6 | `x` | válida | VL (1 carácter) |
| M | M7 | 200 × `x` | válida | VL (máximo) |
| M | M8 | 201 × `x` | no válida | VL (máximo + 1) |
| M | M9 | `␣` + 200 × `x` + `␣` | válida (202 con espacios, 200 sin ellos) | VL + CJ |
| E | E1 | `ASIGNADA` | válida | CE |
| E | E2 | `CONFIRMADA` | válida | CE |
| E | E3 | `CANCELADA` | no válida | CE |
| E | E4 | `REALIZADA` (CdU20) | no válida | CE |
| T | T1 | ahora − 1 min | no válida (ya ha pasado) | VL |
| T | T2 | ahora | válida (límite: todavía no ha pasado) | VL |
| T | T3 | ahora + 1 min | válida | VL |
| T | T4 | ahora + 30 días | válida | CE |
| S | S1 | la solicitud existe y está `CITADA` | válida | CE |
| S | S2 | la solicitud no existe | válida (se cancela solo la cita) | CJ |
| S | S3 | falla al guardar la solicitud | no válida | CJ |
| G | G1 | el registro se guarda | válida | CE |
| G | G2 | falla al guardar el registro de la cancelación ⚠ PF-1 | no válida | CJ |

Ahora es el 15/03/2027 a las 10:00 (reloj fijo).

### 4.2 SC · constructores del servicio

Cada dependencia (`citas`, `solicitudes`, `cancelaciones`, `reloj`) nula por separado, y el constructor sin reloj.

### 4.3 CN · `ControladorCancelacionCitas.cancelarCita`

| Código | Respuesta del servicio | Resultado esperado |
|---|---|---|
| J1 | cancelación de la cita del 20/01/2027 09:30 en SALA-RX-1 | `true`, mensaje con fecha y sala |
| J2 | `DatosCancelacionInvalidosException` | `false`, su mensaje |
| J3 | `CitaNoEncontradaException` | `false`, su mensaje |
| J4 | `CitaNoCancelableException` | `false`, su mensaje |
| J5 | `IllegalStateException` | `false`, `ERROR_INTERNO` |
| J6 | otra `RuntimeException` ⚠ PF-3 | `false`, `ERROR_INTERNO` |

Valor límite del formato de la fecha: 05/03/2027 08:05 (día, mes, hora y minuto de una cifra).

### 4.4 KN · `ControladorCancelarCitaImpl.cancelarCita`

| Var. | Código | Valor |
|---|---|---|
| V | V1 | datos completos |
| V | V2 | `null` (falta el código o el motivo) |
| C | C1 | el usuario confirma |
| C | C2 | el usuario no confirma |
| R | R1 | resultado correcto |
| R | R2 | resultado rechazado con mensaje |
| R | R3 | resultado `null` |
| R | R4 | `ErrorComunicacionException` |

### 4.5 HN · `ClienteCancelacionCitasHttp.cancelarCita`

| Var. | Código | Valor | Técnica |
|---|---|---|---|
| Q | Q1 | `CITA-SOL-001` y motivo | CE |
| Q | Q2 | código `CITA/1 A` (barra y espacio) | CJ |
| Q | Q3 | motivo `null` (se envía y decide el servidor) | CE |
| Q | Q4 | datos `null` ⚠ PF-2 | CE |
| Q | Q5 | código `null` ⚠ PF-2 | CE |
| H | H1 | 200 `{"correcto":true,...}` | CE |
| H | H2 | 400 `{"correcto":false,...}` | CE |
| H | H3 | cuerpo `null` | CJ |
| H | H4 | 500 con cuerpo HTML | CJ |
| H | H5 | `IOException` | CE |
| H | H6 | `InterruptedException` | CE |
| U | U1 | `http://localhost:7070/` | CE |
| U | U2 | `localhost:7070` (sin esquema) | CJ |

Resultado esperado: con Q4 o Q5, `IllegalArgumentException` sin enviar nada (es un error de quien llama, no de comunicación); con U2, `ErrorComunicacionException` sin enviar nada; si no, H1 y H2 devuelven el resultado, H3, H4 y H5 lanzan `ErrorComunicacionException` y H6 además conserva la interrupción del hilo.

### 4.6 VD · `VentanaCancelarCita.obtenerDatos`

| Var. | Código | Valor |
|---|---|---|
| A | A1 | `CITA-SOL-001` |
| A | A2 | `␣␣CITA-SOL-001⇥` |
| A | A3 | vacío |
| A | A4 | `␣␣␣` |
| B | B1 | `Avería del equipo` |
| B | B2 | `↵␣Avería del equipo␣␣` |
| B | B3 | vacío |
| B | B4 | `␣␣␣` |

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SN | 7 × 9 × 3 × 4 × 3 × 2 | 4.536 |
| CN | 6 | 6 |
| KN | 2 × 2 × 4 | 16 |
| HN | 5 × 6 × 2 | 60 |
| VD | 4 × 4 | 16 |

## 6. Each use

### 6.1 SN

Los valores válidos se combinan entre sí y cada valor no válido aparece solo, con el resto válidos (I1, M1, E1, T4, S1, G1).

| ID | Código | Motivo | Estado | Fecha | Solicitud | Registro | Resultado | Estado cita | Estado solicitud | Cancelaciones | Motivo guardado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| SN-EU-01 | I1 | M1 | E1 | T4 | S1 | G1 | OK | CANCELADA | CANCELADA | 1 | MA |
| SN-EU-02 | I2 | M2 | E2 | T3 | S2 | G1 | OK | CANCELADA | - | 1 | MA |
| SN-EU-03 | I1 | M6 | E1 | T2 | S1 | G1 | OK | CANCELADA | CANCELADA | 1 | MX1 |
| SN-EU-04 | I1 | M7 | E2 | T4 | S1 | G1 | OK | CANCELADA | CANCELADA | 1 | MX200 |
| SN-EU-05 | I1 | M9 | E1 | T4 | S2 | G1 | OK | CANCELADA | - | 1 | MX200 |
| SN-EU-06 | I3 | M1 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-07 | I4 | M1 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-08 | I5 | M1 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-09 | I6 | M1 | E1 | T4 | S1 | G1 | NO_ENCONTRADA | ASIGNADA | CITADA | 0 | - |
| SN-EU-10 | I7 | M1 | E1 | T4 | S1 | G1 | NO_ENCONTRADA | ASIGNADA | CITADA | 0 | - |
| SN-EU-11 | I1 | M3 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-12 | I1 | M4 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-13 | I1 | M5 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-14 | I1 | M8 | E1 | T4 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-EU-15 | I1 | M1 | E3 | T4 | S1 | G1 | NO_CANCELABLE | CANCELADA | CITADA | 0 | - |
| SN-EU-16 | I1 | M1 | E1 | T1 | S1 | G1 | NO_CANCELABLE | ASIGNADA | CITADA | 0 | - |
| SN-EU-17 | I1 | M1 | E1 | T4 | S3 | G1 | ISE | ASIGNADA | CITADA | 0 | - |
| SN-EU-18 ⚠ | I1 | M1 | E1 | T4 | S1 | G2 | ISE | ASIGNADA | CITADA | 0 | - |

### 6.2 CN y HN

- CN: un caso por respuesta del servicio, CN-EU-01 a CN-EU-06 (J1 a J6), más CN-VL-01 (fecha con ceros) y CC-EU-01 (sin servicio).
- HN: HN-EU-01 a HN-EU-09, uno por cada valor de Q, H y U (Q1·H1·U1, Q2·H2·U1, Q3·H3·U1, Q4·H1·U1 ⚠, Q5·H1·U1 ⚠, Q1·H4·U1, Q1·H5·U1, Q1·H6·U1, Q1·H1·U2), y HK-EU-01 a HK-EU-03 (constructores).

### 6.3 Ventana

| ID | Código | Motivo | Resultado |
|---|---|---|---|
| VD-EU-01 | A1 | B1 | (`CITA-SOL-001`, `Avería del equipo`) |
| VD-EU-02 | A2 | B2 | (`CITA-SOL-001`, `Avería del equipo`) |
| VD-EU-03 | A3 | B1 | `null` |
| VD-EU-04 | A4 | B1 | `null` |
| VD-EU-05 | A1 | B3 | `null` |
| VD-EU-06 | A1 | B4 | `null` |
| VL-EU-01 | | | `limpiar` deja los dos campos vacíos |
| VB-EU-01 | | | el botón ejecuta la acción del controlador |

## 7. Pairwise

### 7.1 SN

63 casos generados con PICT (`pict CdU27-SN.pict.txt /r:27`), frente a 4.536 del producto cartesiano. Como hay muchos valores no válidos, la mayoría de los casos terminan en `DATOS` (el código o el motivo se comprueban primero); los resultados correctos y los fallos de repositorio están cubiertos además en each use (6.1) y en decisiones (8).

| ID | Código | Motivo | Estado | Fecha | Solicitud | Registro | Resultado | Estado cita | Estado solicitud | Cancelaciones | Motivo guardado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| SN-PW-01 | I1 | M1 | E3 | T3 | S2 | G2 | NO_CANCELABLE | CANCELADA | - | 0 | - |
| SN-PW-02 | I4 | M9 | E2 | T2 | S3 | G1 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-03 | I3 | M7 | E2 | T4 | S1 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-04 | I2 | M3 | E3 | T1 | S1 | G1 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-05 | I5 | M2 | E1 | T1 | S3 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-06 | I3 | M6 | E1 | T4 | S2 | G1 | DATOS | ASIGNADA | - | 0 | - |
| SN-PW-07 | I6 | M2 | E1 | T3 | S1 | G1 | NO_ENCONTRADA | ASIGNADA | CITADA | 0 | - |
| SN-PW-08 | I6 | M3 | E3 | T2 | S3 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-09 | I7 | M5 | E2 | T1 | S2 | G1 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-10 | I1 | M4 | E1 | T4 | S3 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-11 | I4 | M2 | E3 | T4 | S2 | G2 | DATOS | CANCELADA | - | 0 | - |
| SN-PW-12 | I1 | M7 | E1 | T2 | S1 | G1 | OK | CANCELADA | CANCELADA | 1 | MX200 |
| SN-PW-13 | I1 | M3 | E2 | T3 | S2 | G2 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-14 | I7 | M2 | E1 | T2 | S3 | G2 | NO_ENCONTRADA | ASIGNADA | CITADA | 0 | - |
| SN-PW-15 | I5 | M8 | E2 | T2 | S2 | G1 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-16 | I4 | M1 | E1 | T1 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-17 | I7 | M8 | E3 | T3 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-18 | I5 | M6 | E3 | T3 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-19 | I5 | M3 | E1 | T4 | S3 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-20 | I3 | M8 | E1 | T3 | S3 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-21 | I6 | M5 | E1 | T4 | S3 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-22 | I2 | M6 | E2 | T2 | S3 | G2 | ISE | CONFIRMADA | CITADA | 0 | - |
| SN-PW-23 | I2 | M2 | E1 | T3 | S2 | G1 | OK | CANCELADA | - | 1 | MA |
| SN-PW-24 | I7 | M6 | E2 | T1 | S1 | G1 | NO_ENCONTRADA | CONFIRMADA | CITADA | 0 | - |
| SN-PW-25 | I6 | M1 | E2 | T4 | S3 | G2 | NO_ENCONTRADA | CONFIRMADA | CITADA | 0 | - |
| SN-PW-26 | I3 | M9 | E3 | T1 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-27 | I3 | M3 | E2 | T2 | S1 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-28 | I2 | M4 | E2 | T1 | S2 | G2 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-29 | I1 | M5 | E3 | T3 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-30 | I2 | M1 | E3 | T2 | S2 | G2 | NO_CANCELABLE | CANCELADA | - | 0 | - |
| SN-PW-31 | I7 | M4 | E3 | T3 | S1 | G1 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-32 | I4 | M6 | E2 | T3 | S2 | G2 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-33 | I6 | M7 | E3 | T1 | S2 | G1 | NO_ENCONTRADA | CANCELADA | - | 0 | - |
| SN-PW-34 | I7 | M1 | E2 | T4 | S3 | G2 | NO_ENCONTRADA | CONFIRMADA | CITADA | 0 | - |
| SN-PW-35 | I3 | M5 | E2 | T2 | S3 | G1 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-36 | I6 | M9 | E1 | T3 | S2 | G1 | NO_ENCONTRADA | ASIGNADA | - | 0 | - |
| SN-PW-37 | I7 | M7 | E3 | T3 | S3 | G1 | NO_ENCONTRADA | CANCELADA | CITADA | 0 | - |
| SN-PW-38 | I3 | M2 | E2 | T1 | S3 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-39 | I5 | M4 | E2 | T2 | S3 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-40 | I7 | M9 | E3 | T4 | S2 | G2 | NO_ENCONTRADA | CANCELADA | - | 0 | - |
| SN-PW-41 | I5 | M1 | E3 | T4 | S3 | G1 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-42 | I4 | M7 | E1 | T2 | S1 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-43 | I4 | M3 | E1 | T3 | S3 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-44 | I6 | M8 | E2 | T4 | S3 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-45 | I2 | M8 | E3 | T4 | S2 | G2 | DATOS | CANCELADA | - | 0 | - |
| SN-PW-46 | I3 | M1 | E1 | T1 | S1 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-47 | I4 | M8 | E1 | T1 | S3 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-48 | I2 | M5 | E1 | T4 | S3 | G1 | DATOS | ASIGNADA | CITADA | 0 | - |
| SN-PW-49 | I5 | M5 | E2 | T2 | S2 | G2 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-50 | I3 | M4 | E2 | T3 | S3 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-51 | I5 | M7 | E3 | T1 | S2 | G1 | DATOS | CANCELADA | - | 0 | - |
| SN-PW-52 | I2 | M9 | E1 | T3 | S2 | G1 | OK | CANCELADA | - | 1 | MX200 |
| SN-PW-53 | I2 | M7 | E1 | T1 | S3 | G2 | NO_CANCELABLE | ASIGNADA | CITADA | 0 | - |
| SN-PW-54 | I6 | M4 | E2 | T2 | S1 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-55 | I1 | M2 | E2 | T1 | S1 | G2 | NO_CANCELABLE | CONFIRMADA | CITADA | 0 | - |
| SN-PW-56 | I1 | M9 | E1 | T4 | S3 | G1 | ISE | ASIGNADA | CITADA | 0 | - |
| SN-PW-57 | I1 | M8 | E3 | T3 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-58 | I6 | M6 | E1 | T2 | S3 | G1 | NO_ENCONTRADA | ASIGNADA | CITADA | 0 | - |
| SN-PW-59 | I7 | M3 | E2 | T1 | S2 | G2 | DATOS | CONFIRMADA | - | 0 | - |
| SN-PW-60 ⚠ | I1 | M6 | E1 | T4 | S1 | G2 | ISE | ASIGNADA | CITADA | 0 | - |
| SN-PW-61 | I4 | M5 | E2 | T2 | S3 | G2 | DATOS | CONFIRMADA | CITADA | 0 | - |
| SN-PW-62 | I5 | M9 | E3 | T4 | S1 | G2 | DATOS | CANCELADA | CITADA | 0 | - |
| SN-PW-63 | I4 | M4 | E1 | T1 | S1 | G2 | DATOS | ASIGNADA | CITADA | 0 | - |

### 7.2 KN · V × C × R

Nueve casos que cubren todos los pares (16 en el producto cartesiano):

| ID | V | C | R | Llamadas | Preguntas | Éxito | Error | Limpia |
|---|---|---|---|---|---|---|---|---|
| KN-PW-01 | V1 | C1 | R1 | 1 | 1 | `Cita cancelada.` | - | sí |
| KN-PW-02 | V1 | C1 | R2 | 1 | 1 | - | mensaje del servidor | no |
| KN-PW-03 | V1 | C1 | R3 | 1 | 1 | - | SIN_CONEXION | no |
| KN-PW-04 | V1 | C1 | R4 | 1 | 1 | - | SIN_CONEXION | no |
| KN-PW-05 | V2 | C2 | R1 | 0 | 0 | - | DATOS_INCOMPLETOS | no |
| KN-PW-06 | V2 | C2 | R2 | 0 | 0 | - | DATOS_INCOMPLETOS | no |
| KN-PW-07 | V1 | C2 | R3 | 0 | 1 | - | - | no |
| KN-PW-08 | V2 | C2 | R4 | 0 | 0 | - | DATOS_INCOMPLETOS | no |
| KN-PW-09 | V2 | C1 | R3 | 0 | 0 | - | DATOS_INCOMPLETOS | no |

### 7.3 HN · Q × U × H

30 casos generados con PICT (`pict CdU27-HN.pict.txt /r:27`), frente a 60:

| ID | Datos | Respuesta | URL | Resultado | ¿Petición? |
|---|---|---|---|---|---|
| HN-PW-01 | Q2 | H2 | U2 | COMUNICACION | no |
| HN-PW-02 | Q2 | H4 | U1 | COMUNICACION | sí |
| HN-PW-03 | Q1 | H4 | U2 | COMUNICACION | no |
| HN-PW-04 ⚠ | Q5 | H3 | U1 | ARGUMENTO | no |
| HN-PW-05 ⚠ | Q4 | H2 | U1 | ARGUMENTO | no |
| HN-PW-06 | Q3 | H3 | U2 | COMUNICACION | no |
| HN-PW-07 | Q2 | H5 | U2 | COMUNICACION | no |
| HN-PW-08 | Q3 | H6 | U1 | INTERRUMPIDA | sí |
| HN-PW-09 | Q1 | H3 | U1 | COMUNICACION | sí |
| HN-PW-10 | Q1 | H6 | U2 | COMUNICACION | no |
| HN-PW-11 | Q3 | H1 | U1 | CORRECTO | sí |
| HN-PW-12 ⚠ | Q5 | H1 | U2 | ARGUMENTO | no |
| HN-PW-13 | Q1 | H2 | U2 | COMUNICACION | no |
| HN-PW-14 ⚠ | Q4 | H3 | U2 | ARGUMENTO | no |
| HN-PW-15 ⚠ | Q5 | H2 | U1 | ARGUMENTO | no |
| HN-PW-16 ⚠ | Q5 | H6 | U2 | ARGUMENTO | no |
| HN-PW-17 ⚠ | Q4 | H5 | U1 | ARGUMENTO | no |
| HN-PW-18 ⚠ | Q4 | H4 | U1 | ARGUMENTO | no |
| HN-PW-19 ⚠ | Q5 | H5 | U1 | ARGUMENTO | no |
| HN-PW-20 | Q3 | H5 | U1 | COMUNICACION | sí |
| HN-PW-21 | Q2 | H3 | U1 | COMUNICACION | sí |
| HN-PW-22 | Q3 | H2 | U2 | COMUNICACION | no |
| HN-PW-23 | Q3 | H4 | U2 | COMUNICACION | no |
| HN-PW-24 ⚠ | Q5 | H4 | U1 | ARGUMENTO | no |
| HN-PW-25 ⚠ | Q4 | H1 | U1 | ARGUMENTO | no |
| HN-PW-26 | Q2 | H6 | U1 | INTERRUMPIDA | sí |
| HN-PW-27 ⚠ | Q4 | H6 | U1 | ARGUMENTO | no |
| HN-PW-28 | Q1 | H1 | U1 | CORRECTO | sí |
| HN-PW-29 | Q1 | H5 | U1 | COMUNICACION | sí |
| HN-PW-30 | Q2 | H1 | U2 | COMUNICACION | no |

### 7.4 Comprobación con PICT

Los modelos están en `docs/testing/CdU27-SN.pict.txt` y `CdU27-HN.pict.txt`, y los casos de 7.1 y 7.3 en `CdU27-SN.semilla.txt` y `CdU27-HN.semilla.txt`. Con `pict <modelo> /e:<semilla>` PICT no añade ningún caso: los casos cubren todos los pares (308 en SN y 52 en HN).

## 8. Cobertura de decisiones

| Decisión | Verdadero | Falso |
|---|---|---|
| SN d1 código nulo o en blanco | SN-EU-06 | SN-EU-01 |
| SN d2 motivo nulo o en blanco | SN-EU-11 | SN-EU-01 |
| SN d3 motivo > 200 | SN-EU-14, SN-DC-02 | SN-EU-04, SN-DC-01 |
| SN la cita existe | SN-EU-01 | SN-EU-09 |
| SN d4 cita ya cancelada | SN-EU-15, SN-DC-04 | SN-DC-03 |
| SN d4b estado distinto de ASIGNADA y CONFIRMADA | SN-DC-07 | SN-DC-03 |
| SN d5 la cita ya ha pasado | SN-EU-16, SN-DC-05 | SN-DC-06 (límite) |
| SN d6 existe la solicitud | SN-EU-01 | SN-EU-02 |
| SN falla guardar la solicitud | SN-EU-17 | SN-EU-01 |
| SN falla guardar el registro | SN-EU-18 ⚠ | SN-EU-01 |
| KN d1 datos nulos | KN-PW-05 | KN-PW-01 |
| KN d2 el usuario confirma | KN-PW-01 | KN-PW-07 |
| KN d3 resultado nulo | KN-PW-03 | KN-PW-01 |
| KN d4 resultado correcto | KN-PW-01 | KN-PW-02 |
| HN d1 resultado nulo | HN-EU-03 | HN-EU-01 |
| VD d1 código vacío o motivo vacío | VD-EU-03 | VD-EU-01 |

## 9. MC/DC

### 9.1 SN d1 y d2 · `A || B` (A: es null; B: está en blanco)

| ID | Variable | A | B | Resultado |
|---|---|---|---|---|
| SN-MC-01 | código I3 | V | - | V |
| SN-MC-02 | código I5 | F | V | V |
| SN-MC-03 | código I1 | F | F | F |
| SN-MC-04 | motivo M3 | V | - | V |
| SN-MC-05 | motivo M5 | F | V | V |
| SN-MC-03 | motivo M1 | F | F | F |

A cambia el resultado entre MC-01 y MC-03 (B = F); B lo cambia entre MC-02 y MC-03 (A = F). Igual para el motivo.

### 9.2 VD d1 · `codigo.isEmpty() || motivo.isEmpty()`

VD-EU-03 (A = V), VD-EU-05 (A = F, B = V) y VD-EU-01 (A = F, B = F).

## 10. Comentario final

### Cuántos casos salen

| Unidad | Each use | Pairwise | Decisiones / MC/DC / VL | Constructores | Posibles fallos | Total |
|---|---|---|---|---|---|---|
| SN y SC | 18 | 63 | 12 | 5 | 1 (`@Disabled`) | 99 |
| CN y CC | 6 | - | 1 | 1 | - | 8 |
| HN y HK | 9 | 30 | - | 3 | - | 42 |
| KN y KK | - | 9 | - | 2 | - | 11 |
| VD, VL y VB | 8 | - | - | - | - | 8 |
| **Total** | | | | | | **168** |

### Qué cobertura se alcanza

Todas las decisiones del apartado 8 toman los dos valores y las condiciones compuestas cumplen MC/DC (apartado 9). La cobertura de líneas y ramas la mide JaCoCo en `mvn verify` (anexo C).

### Cómo ha influido la implementación

- El servicio comprueba primero el código y el motivo, por eso en pairwise la mayoría de los casos con un valor no válido de I o M terminan en `DATOS` y enmascaran el resto de variables. Por eso se añaden los casos de decisiones de 8, que fijan valores válidos.
- El reloj se inyecta (`Clock`), lo que permite probar el límite exacto «la cita es ahora» (T2).
- Los repositorios que fallan (S3, G2) se simulan con subclases de los repositorios en memoria, sin Mockito.

## 11. Suposiciones

- Los códigos de cita distinguen mayúsculas (I7 no se encuentra), igual que en el CdU2 y el CdU25.
- Una cita cuya hora es exactamente ahora todavía se puede cancelar (T2): «ya ha pasado» significa «es anterior a ahora».
- Si la cita no tiene solicitud (S2), se cancela solo la cita.
- El límite de 200 caracteres del motivo se cuenta sin los espacios de los extremos (M9).

## Anexo A. Posibles fallos

| ID | Unidad | Descripción | Casos | Estado |
|---|---|---|---|---|
| PF-1 | SN | Si falla guardar el registro de la cancelación, la cita y la solicitud se quedan `CANCELADA` sin motivo registrado (no es «todo o nada»). | SN-EU-18, SN-PW-60 | ✔ Corregido |
| PF-2 | HN | Con datos `null` o código `null` se lanza `NullPointerException` en vez de un error claro. | HN-EU-04, HN-EU-05 y 12 casos de pairwise con Q4 o Q5 | ✔ Corregido |
| PF-3 | CN | Una excepción del servicio que no sea `IllegalStateException` sale del controlador: el servidor responde 500 sin cuerpo JSON y el cliente lo muestra como «sin conexión». | CN-EU-06 | ✔ Corregido |
| PX-1 | SN | 200 emojis superan el límite porque `String.length()` cuenta unidades UTF-16 (400) y no caracteres (200). Hay que decidir si el límite es de caracteres. | SN-PF-01 | `@Disabled("PX-1: pendiente de decisión del equipo")` |

## Anexo B. Implementación (fase 2)

- Una clase `…CdU27Test` por clase de producción, con `@Nested` por técnica (`Each use`, `Pairwise`, `Decisiones y MC/DC`, `Posibles fallos`) y `@DisplayName` con el identificador de cada caso.
- Los casos de SN y HN se leen con `@ParameterizedTest` + `@CsvFileSource` de `servidor/src/test/resources/cdu27/sn-eachuse.csv`, `sn-pairwise.csv` y `cliente/src/test/resources/cdu27/hn-pairwise.csv`. Los resultados esperados los calcula un oráculo escrito a partir de la especificación (apartado 4), no del código.
- El resto de casos usa `@CsvSource`.
- Las pruebas de la ventana necesitan pantalla: en el CI se omiten (`JavaFxEnTests.arrancarOOmitir`).

## Anexo C. Resultados de la ejecución

### C.1 Primera ejecución (código sin corregir)

| Clase | Ejecutados | Fallan | Casos que fallan |
|---|---|---|---|
| `ServicioCancelacionCitasImplCdU27Test` | 97 (+1 omitido) | 2 | SN-EU-18, SN-PW-60 (PF-1) |
| `ControladorCancelacionCitasCdU27Test` | 8 | 1 | CN-EU-06 (PF-3) |
| `ClienteCancelacionCitasHttpCdU27Test` | 42 | 14 | HN-EU-04, HN-EU-05 y los 12 de pairwise con Q4 o Q5 (PF-2) |
| `ControladorCancelarCitaImplCdU27Test` | 11 | 0 | |
| **Total (sin la ventana)** | **158** | **17** | |

### C.2 Correcciones

- **PF-1** (`ServicioCancelacionCitasImpl`): si falla guardar el registro de la cancelación, se restauran la solicitud y la cita antes de relanzar la excepción.
- **PF-2** (`ClienteCancelacionCitasHttp`): con datos `null` o código `null` se lanza `IllegalArgumentException` antes de construir la petición.
- **PF-3** (`ControladorCancelacionCitas`): se captura cualquier `RuntimeException` y se responde con `ERROR_INTERNO`.
- **PX-1** queda pendiente de decisión del equipo (`@Disabled`).

### C.3 Segunda ejecución (tras las correcciones)

| Clase | Ejecutados | Fallan |
|---|---|---|
| `ServicioCancelacionCitasImplCdU27Test` | 98 (+1 omitido, PX-1) | 0 |
| `ControladorCancelacionCitasCdU27Test` | 8 | 0 |
| `ClienteCancelacionCitasHttpCdU27Test` | 42 | 0 |
| `ControladorCancelarCitaImplCdU27Test` | 11 | 0 |
| `VentanaCancelarCitaCdU27Test` | 8 (con pantalla; en el CI se omiten) | 0 |

`mvn verify` → BUILD SUCCESS. Cobertura JaCoCo (proyecto completo): servidor 88 % de instrucciones y 78 % de ramas; cliente 84 % de instrucciones y 87 % de ramas.

### C.4 Regresión en el CdU2 corregida

`CitaRepositorioMySqlCdU2Test` (YB-PW-05 y YB-PW-10) usaba `CANCELADA` como ejemplo de estado desconocido en la base de datos. Al añadir el CdU27 ese estado existe y los dos casos fallaban. Se ha cambiado por `ANULADA`, que sigue sin existir, también en `CdU2-diseno-pruebas.md`. Lo que se prueba (PF-11 del CdU2) no cambia.

### C.5 Integración con el CdU20 (registrar realización de prueba)

Mientras el PR estaba abierto se integró en `develop` el CdU20, que añade el estado `REALIZADA` a `EstadoCita`. Al juntar las dos ramas:

- `EstadoCita` queda con `ASIGNADA`, `CONFIRMADA`, `REALIZADA` y `CANCELADA`.
- El servicio solo cancelaba si la cita no estaba `CANCELADA`, así que habría dejado cancelar una cita ya `REALIZADA`. Se cambia a una lista blanca (decisión d4b): solo se cancelan citas `ASIGNADA` o `CONFIRMADA`. Se añade el valor E4 (`REALIZADA`) y el caso SN-DC-07.
- Versión de los módulos: `0.15.0-SNAPSHOT` (la `0.14.0-SNAPSHOT` la usaba el PR del CdU20).

