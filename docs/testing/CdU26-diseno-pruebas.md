# CdU26 · Reprogramar cita: diseño de las pruebas

Requisito: RF-18, el personal administrativo puede reprogramar las citas de las pruebas solicitadas por los médicos.
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Estructura del código.** El diseño es el de la rama `feature/CdU26-Reprogramar-cita`, con la estructura de paquetes de `develop`: el modelo de citas está en `cita` (servidor y cliente), los controladores en `controlador` y las vistas en `vista`. La duración de la cita y el horario del servicio son constantes de `Cita` (D-011). Una cita reprogramada vuelve a ASIGNADA (D-012). Las unidades CF y CT (`ConversorFecha`) se añadieron tras corregir PX-1 (anexo C): ese conversor no existía al hacer el diseño.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`M1`, `F3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `M1` de SR no es `M1` de VA.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Los posibles fallos se numeran `PX-1`, `PX-2`..., como en el CdU13, y no `PF-x`, como en el CdU22. Ninguna unidad de este documento se llama `PX`, así que `PX-1` no se puede confundir con un caso. Las suposiciones que no son un posible fallo se numeran `SU-1`, `SU-2`... (apartado 11); `SU` tampoco es una unidad.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da el código al diseñar los casos. El estado de cada uno está en el anexo C.
- `␣` es un espacio y `\u0001` un carácter de control. `H` es el instante de referencia, el lunes 16/11/2026 a las 10:00.

Los tests actuales se citan sin el paquete: `ServicioReprogramacionCitasImplTest.rechazaFechaNula` es la clase y el método.

**Códigos de los resultados**

| Código | Significado |
|---|---|
| `OK(n)` | Devuelve la cita reprogramada: la nueva fecha, la misma sala, estado ASIGNADA, el motivo recortado y el contador de reprogramaciones a `n` |
| `DI(x)` | `DatosReprogramacionInvalidosException` cuyo mensaje contiene `x`: `motivo`, `cita`, `nuevaFechaHora`, `futura` (la fecha no es posterior a ahora) o `distinta` (es la misma fecha que ya tenía la cita) |
| `CNE` / `CNR` | `CitaNoEncontradaException` / `CitaNoReprogramableException` |
| `FH` / `HO` | `FueraDeHorarioException` / `HuecoOcupadoException` |
| `ISE` / `IAE` | `IllegalStateException` / `IllegalArgumentException` que la unidad deja pasar |
| `EC` | `ErrorComunicacionException` |
| `DATOS` / `NULO` | `obtenerDatos` devuelve los datos esperados / devuelve null |

---

## 1. Pseudocódigo

### 1.1 `ServicioReprogramacionCitasImpl`

```
constructor(citas)            -> constructor(citas, reloj del sistema)
constructor(citas, reloj)
    si citas es null -> NullPointerException
    si reloj es null -> NullPointerException

reprogramar(idCita, nuevaFechaHora, motivo)
    validarTexto(motivo, "motivo")
    validarTexto(idCita, "cita")
    d2: si nuevaFechaHora es null -> DatosReprogramacionInvalidosException
    cita <- citas.buscarPorId(idCita)
    d3: si no hay cita -> CitaNoEncontradaException
    d4: si cita.estado no está en {ASIGNADA, CONFIRMADA} -> CitaNoReprogramableException
    validarFecha(cita, nuevaFechaHora)
    validarHorario(nuevaFechaHora)
    d8: si citas.existeSolapamiento(cita.sala, nuevaFechaHora, Cita.DURACION, cita.id)
            -> HuecoOcupadoException
    reprogramada <- cita.reprogramar(nuevaFechaHora, motivo recortado)
    citas.actualizar(reprogramada)
    devolver reprogramada

validarTexto(valor, campo)
    d1: si valor == null || valor.isBlank() -> DatosReprogramacionInvalidosException(campo)

validarFecha(cita, nueva)
    d5: si nueva no es posterior a ahora (reloj) -> DatosReprogramacionInvalidosException("... futura")
    d6: si nueva es igual a cita.fechaHora   -> DatosReprogramacionInvalidosException("... distinta ...")

validarHorario(inicio)
    fin <- inicio + Cita.DURACION
    d7: si inicio < día a las HORA_APERTURA || fin > día a las HORA_CIERRE -> FueraDeHorarioException

buscarCitas(texto)
    d9: si texto == null || texto.isBlank() -> devolver []
    t <- texto recortado
    d10: si citas.buscarPorId(t) encuentra una cita -> devolver [esa cita]
    encontradas <- citas.buscarPorDniPaciente(t)
    d11: si encontradas está vacía -> devolver citas.buscarPorDniPaciente(t en mayúsculas)
    devolver encontradas
```

### 1.2 `Cita`

```
constructor(id, idSolicitud, dniPaciente, tipoPrueba, fechaHora, sala, estado)
    -> constructor de 9 con motivoCambio null y numReprogramaciones 0

reprogramar(nuevaFechaHora, motivo)
    devolver Cita(mismos id, idSolicitud, dniPaciente, tipoPrueba y sala,
                  nuevaFechaHora, ASIGNADA, motivo, numReprogramaciones + 1)

DURACION = 30 min; HORA_APERTURA = 08:00; HORA_CIERRE = 20:00
```

### 1.3 `CitaRepositorioEnMemoria` (lo que añade el CdU26)

```
existeSolapamiento(sala, inicio, duracion, idExcluida)
    para cada cita guardada:
        d6: si la cita está CANCELADA -> no cuenta            (desde la integración del CdU27)
        d1: si cita.id es igual a idExcluida -> no cuenta
        d2: si cita.sala no es sala -> no cuenta
        d3: si cita.fechaHora < inicio + duracion && cita.fechaHora + duracion > inicio -> devolver true
    devolver false

actualizar(nueva)
    para cada cita guardada:
        d4: si su id es el de nueva:
            se sustituye por nueva, salvo que
            d5: si nueva.motivoCambio es null -> se conserva el motivo anterior
            el contador es el mayor de los dos
```

### 1.4 `CitaRepositorioMySql` (lo que añade el CdU26)

```
existeSolapamiento(sala, inicio, duracion, idExcluida)
    SELECT COUNT(*) FROM cita
    WHERE sala = ? AND id <> ? AND fecha_hora < (inicio + duracion) AND fecha_hora > (inicio - duracion)
    (tras las correcciones: NOT (id <=> ?) por PX-6, y AND estado <> 'CANCELADA' desde la integración del CdU27)
    devolver COUNT > 0
    SQLException -> IllegalStateException("No se pudo comprobar la disponibilidad de la sala.")

guardar(cita)      -> INSERT con motivo_cambio (8) y num_reprogramaciones (9)
actualizar(cita)   -> UPDATE ... motivo_cambio = COALESCE(?, motivo_cambio),
                                 num_reprogramaciones = GREATEST(num_reprogramaciones, ?) WHERE id = ?
lectura (convertirCita) -> Cita con motivo_cambio y num_reprogramaciones
cada SQLException -> IllegalStateException con un mensaje sin detalles
```

### 1.5 `ControladorReprogramacionCitas`

```
constructor(servicio): si servicio es null -> NullPointerException

reprogramarCita(idCita, datos)
    intentar cita <- servicio.reprogramar(idCita, datos.nuevaFechaHora, datos.motivo)
        devolver (true, "Cita <id> reprogramada para el <dd/MM/yyyy HH:mm> en <sala>. El paciente debe confirmar la nueva fecha.")
    si DatosReprogramacionInvalidos, CitaNoEncontrada, CitaNoReprogramable, FueraDeHorario o HuecoOcupado
        devolver (false, mensaje de la excepción)
    si IllegalStateException -> devolver (false, ERROR_GUARDAR_CITA)

buscarCitas(texto) -> servicio.buscarCitas(texto)
```

### 1.6 `ControladorReprogramarCitaImpl` (cliente)

```
constructor(vista, cliente): si alguno es null -> NullPointerException

buscarCitas()
    texto <- vista.obtenerTextoBusqueda()
    d1: si texto == null || texto.isBlank() -> vista.mostrarError(MENSAJE_BUSQUEDA_VACIA); fin
    textoBuscado <- texto
    intentar citas <- cliente.buscarCitas(texto); vista.mostrarCitas(citas)
             d2: si citas está vacía -> vista.mostrarError(MENSAJE_SIN_RESULTADOS)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

reprogramarCita()
    datos <- vista.obtenerDatos()
    d3: si datos es null -> vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS); fin
    intentar resultado <- cliente.reprogramarCita(datos)
        d4: si resultado.correcto -> vista.mostrarExito(mensaje); vista.mostrarCitas(cliente.buscarCitas(textoBuscado))
            si no -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)
```

### 1.7 `ClienteReprogramacionCitasHttp` (cliente)

```
constructor(url[, http]): si url o http es null -> NullPointerException; quita las barras finales de url

buscarCitas(texto)
    GET url + "/citas/busqueda?texto=" + texto codificado
    d1: si el código no es 200 -> ErrorComunicacionException
    devolver la lista leída del cuerpo (ignora los campos que no usa)
    IOException o InterruptedException -> ErrorComunicacionException (en la segunda, marca el hilo como interrumpido)

reprogramarCita(datos)
    POST url + "/citas/" + id codificado + "/reprogramacion" con {"nuevaFechaHora", "motivo"}
    devolver el ResultadoReprogramacion leído del cuerpo (200 o 400)
    IOException o InterruptedException -> ErrorComunicacionException
```

### 1.8 `VentanaReprogramarCita` (cliente)

```
obtenerTextoBusqueda() -> texto del campo de búsqueda recortado

obtenerDatos()
    cita <- cita seleccionada en la tabla
    fecha <- fechaEscrita()
    motivo <- texto del motivo recortado
    d1: si cita == null || fecha == null || motivo está vacío -> devolver null
    hora <- hora leída con el patrón H:mm; si no se puede leer -> devolver null
    devolver (cita.id, fecha a esa hora, motivo)

fechaEscrita()
    texto <- texto del editor del selector de fecha
    d2: si texto != null && !texto.isBlank() -> devolver la fecha leída con el conversor del selector, o null si no se puede leer
    devolver el valor del selector

mostrarCitas(citas) -> filas de la tabla; columnas Cita, Paciente, Tipo de prueba, Fecha (dd/MM/yyyy HH:mm), Sala y Estado
alPulsarBuscar(acción)       -> la ejecuta el botón Buscar y también Intro en el campo de búsqueda
alPulsarReprogramar(acción)  -> la ejecuta el botón Reprogramar

ConversorFecha.toString(fecha)              (desde la corrección de PX-1)
    d3: si fecha es null -> "" ; si no -> fecha como dd/MM/yyyy

ConversorFecha.fromString(texto)            (desde la corrección de PX-1)
    d4: si texto es null O texto está en blanco -> null
    intentar devolver texto recortado leído como dd/MM/yyyy (STRICT)
    si DateTimeParseException -> null
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, servicio, JDBC, `HttpClient`, cliente o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioReprogramacionCitasImpl` (**método crítico**) | `reprogramar`, con sus privados `validarTexto`, `validarFecha` y `validarHorario` | SR |
| servidor | `ServicioReprogramacionCitasImpl` | `buscarCitas`, con su privado `buscarPorDni` / constructores | SB / SC |
| servidor | `Cita` | constructor de 7 parámetros, `reprogramar` y constantes | CI |
| servidor | `CitaRepositorioEnMemoria` | `existeSolapamiento` / `actualizar` | MS / MA |
| servidor | `CitaRepositorioMySql` | `existeSolapamiento` / `guardar` / `actualizar` / lectura | QS / QG / QA / QL |
| servidor | `ControladorReprogramacionCitas` | `reprogramarCita` / `buscarCitas` / constructor | CR / CB / CK |
| cliente | `ControladorReprogramarCitaImpl` | `reprogramarCita` / `buscarCitas` / constructor | CA / CQ / CC |
| cliente | `ClienteReprogramacionCitasHttp` | `reprogramarCita` / `buscarCitas` / constructores | CH / HB / CU |
| cliente | `VentanaReprogramarCita` | `obtenerDatos` / `obtenerTextoBusqueda` / `mostrarCitas` / `alPulsarBuscar` y `alPulsarReprogramar` | VA / VT / VM / VB |
| cliente | `VentanaReprogramarCita.ConversorFecha` (desde la corrección de PX-1) | `fromString` / `toString` | CF / CT |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa. La lectura de `CitaRepositorioMySql` (`convertirCita`) se prueba a través de `buscarPorId`. `ConversorFecha` es una clase privada y se obtiene con `getConverter()` del campo de fecha.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioReprogramacionCitas`, `CitaRepositorio`, `ClienteReprogramacionCitas`, `ControladorReprogramarCita`, `VistaReprogramarCita` y `Rutas` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `DatosReprogramacionCita` y `ResultadoReprogramacion` (en los dos módulos) y `CitaPaciente` | Solo contienen datos, sin lógica propia. Aparecen como entradas y salidas de los casos. |
| Excepciones `DatosReprogramacionInvalidosException`, `CitaNoReprogramableException`, `FueraDeHorarioException`, `CitaNoEncontradaException`, `HuecoOcupadoException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida y tiene al menos un caso que la provoca. |
| `RutasReprogramacionCitas` | Sus métodos son privados y solo se alcanzan arrancando Javalin y enviando HTTP: es una prueba de integración, no unitaria. Ya tiene `RutasReprogramacionCitasTest` (6 tests). Como en el CdU22 y el CdU13. |
| La consulta SQL de `CitaRepositorioMySql` | Los tests unitarios sustituyen la base de datos por dobles de JDBC, así que comprueban los parámetros que se envían y cómo se interpreta la respuesta, no lo que hace MySQL con la consulta. Por eso PX-6 no tiene caso (anexo A). |
| `CitaRepositorioMySql()` sin parámetros y la lectura de variables de entorno | Dependen del entorno del proceso, como en el CdU22. |
| Métodos de `CitaRepositorio` que el CdU26 no cambia (`guardar` en memoria, `buscarPorSolicitud`, `existeCitaEn`, `buscarPorDniPaciente`...) | Son del CdU25, el CU1 y el CdU2, y tienen sus propios tests. El CdU26 los usa como dobles o para comprobar postcondiciones. |
| `VentanaReprogramarCita.mostrarExito`, `mostrarError` y `mostrarDialogo` | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana (constructor, textos y posiciones) | No tiene decisiones ni una salida que el requisito defina. Se ejecuta en todos los casos VA. |
| `alPulsarBuscar(null)`, `alPulsarReprogramar(null)` y `setText(null)` en los campos | Ningún usuario puede provocarlos: el único llamador pasa las acciones del controlador, y escribir en un campo no produce null. Por eso la condición `texto != null` de `fechaEscrita` no puede ser false (apartado 9). |
| `ControladorReprogramacionCitas.reprogramarCita` con `datos` null | Su único llamador, `RutasReprogramacionCitas`, responde 400 antes de llamarlo si el cuerpo no se puede leer o es `null`. |
| `ClienteReprogramacionCitasHttp.reprogramarCita` con `datos` null o con el id null | El único llamador es el controlador, que solo llama con los datos de `obtenerDatos`, y estos siempre llevan el id de una cita de la tabla. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |
| Notificar al paciente (CdU6) | No está implementado: hay un TODO. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SR | `idCita` (I), `nuevaFechaHora` (F), `motivo` (M) | `citas` y `reloj` inyectados | **Ahora** según el `Clock` (fijo en H). **La cita guardada**: su estado (E) y su historial (N). **El resto del repositorio** (O): otra cita en la sala o en otra sala, o un fallo del repositorio |
| SB | `idCitaODni` (T) | `citas` inyectado | Contenido del repositorio o fallo (R) |
| SC | `citas`, `reloj` | — | — |
| CI | `nuevaFechaHora`, `motivo` | estado e historial de la cita | — |
| MS | `inicio`, `duracion` (D), `idExcluida` (X) y `sala` | citas guardadas: posición de la otra cita respecto a `inicio` (P) | — |
| MA | la cita nueva y su historial (V) | historial de la cita guardada (H) | — |
| QS / QG / QA / QL | la cita o los datos de la consulta | `dataSource` inyectado | Respuesta de la base de datos: filas, `COUNT` o `SQLException` |
| CR / CB | `idCita` y `datos` / `texto` | `servicio` inyectado | Respuesta del servicio (S) |
| CK | `servicio` | — | — |
| CA | — | `vista` y `cliente` inyectados; último texto buscado | Datos de la vista (V); respuesta del cliente (C); respuesta de la nueva búsqueda (R) |
| CQ | — | `vista` y `cliente` inyectados | Texto de la vista (Q); respuesta del cliente (L) |
| CC | `vista`, `cliente` | — | — |
| CH / HB | `datos` (Y) / `texto` (B) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H / L) |
| CU | `urlServidor` (U), `http` | — | — |
| VA | — | cita seleccionada (S), fecha (W), hora (H) y motivo (M) de los campos | — |
| VT / VM / VB | — / `citas` / la acción | texto del campo de búsqueda / — / — | — |
| CF / CT | `texto` / `fecha` | — | — |

El reloj no es una variable de SR: está fijo en H y la relación con «ahora» se prueba con los valores de F (H − 1 min, H y H + 1 min). Si el texto de SB está vacío, el repositorio no se consulta, así que R no influye.

---

## 4. Valores de prueba

Técnicas: **CE** clase de equivalencia, **VL** valor límite y **CJ** conjetura de errores.

### 4.1 SR · `ServicioReprogramacionCitasImpl.reprogramar`

Cita guardada en todos los casos: `CITA-SOL-001` (solicitud `SOL-001`, paciente `FICTICIO-001`, Radiografía) el 18/11/2026 a las 09:30 en `SALA-RX-1`, con el estado E y el historial N. Ahora es H, 16/11/2026 10:00.

**Límites.** Se usa la **variante pesada** (el límite y sus dos vecinos) en las tres fronteras de la fecha: «ahora», «la misma fecha que la cita» y el horario. Son las reglas del método crítico, y en las tres el código compara con `isAfter`, `isBefore` o `equals`: un error de una unidad (`<` en vez de `<=`) solo se ve con los dos vecinos. La unidad es el **minuto**, porque la vista solo deja escribir horas y minutos (`H:mm`). En el solape con otra cita se usa la **variante ligera** (el límite y el vecino del otro lado), porque la frontera es simétrica y se prueba por los dos lados: ±29 minutos se solapan y ±30 no.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idCita | válida: existe | **I1** `CITA-SOL-001` | CE |
| idCita | inválida: ausente | **I2** null | CE, CJ |
| idCita | inválida: vacío | **I3** cadena vacía | CE, CJ |
| idCita | inválida: en blanco | **I4** un espacio | CE, CJ |
| idCita | inválida: no existe | **I5** `CITA-SOL-999` | CE |
| idCita | inválida: con espacios alrededor (SU-1) | **I6** `␣CITA-SOL-001␣` | CJ |
| motivo | válida | **M1** `Avería del equipo` | CE |
| motivo | válida tras recortar | **M2** `␣Avería del equipo␣` | CE, CJ |
| motivo | válida, 1 carácter | **M3** `a` | VL (límite inferior) |
| motivo | inválida: ausente | **M4** null | CE, CJ |
| motivo | inválida: vacío (longitud 0) | **M5** cadena vacía | CE, VL (adyacente), CJ |
| motivo | inválida: en blanco | **M6** un espacio | CE, CJ |
| motivo | inválida: solo caracteres de control | **M7** `\u0001` ⚠ PX-2 | CJ |
| motivo | válida, lo máximo que cabe en `TEXT` | **M8** 65.535 veces `a` | VL (límite superior) |
| motivo | inválida: no cabe en `TEXT` | **M9** 65.536 veces `a` ⚠ PX-7 | VL (adyacente), CJ |
| nuevaFechaHora | válida | **F1** 20/11/2026 12:00 | CE |
| nuevaFechaHora | válida: mismo día que la cita, solapada con su hora actual | **F2** 18/11/2026 09:45 | CE, CJ |
| nuevaFechaHora | válida: un minuto antes de la fecha actual | **F3** 18/11/2026 09:29 | VL (pesada) |
| nuevaFechaHora | válida: un minuto después de la fecha actual | **F4** 18/11/2026 09:31 | VL (pesada) |
| nuevaFechaHora | inválida: la misma fecha | **F5** 18/11/2026 09:30 | CE, VL (límite), CJ |
| nuevaFechaHora | válida: el primer minuto futuro | **F6** H + 1 min, 16/11/2026 10:01 | VL (pesada) |
| nuevaFechaHora | inválida: ahora | **F7** H, 16/11/2026 10:00 | VL (límite) |
| nuevaFechaHora | inválida: un minuto antes de ahora | **F8** H − 1 min, 16/11/2026 09:59 | VL (pesada) |
| nuevaFechaHora | inválida: pasada | **F9** H − 1 día, 15/11/2026 10:00 | CE, CJ |
| nuevaFechaHora | inválida: antes de la apertura | **F10** 20/11/2026 07:59 | VL (pesada) |
| nuevaFechaHora | válida: a la hora de apertura | **F11** 20/11/2026 08:00 | VL (límite) |
| nuevaFechaHora | válida: después de la apertura | **F12** 20/11/2026 08:01 | VL (pesada) |
| nuevaFechaHora | válida: termina antes del cierre | **F13** 20/11/2026 19:29 | VL (pesada) |
| nuevaFechaHora | válida: termina al cierre | **F14** 20/11/2026 19:30 | VL (límite) |
| nuevaFechaHora | inválida: termina después del cierre | **F15** 20/11/2026 19:31 | VL (pesada) |
| nuevaFechaHora | inválida: medianoche | **F16** 20/11/2026 00:00 | CJ |
| nuevaFechaHora | inválida: ausente | **F17** null | CE, CJ |
| nuevaFechaHora | inválida: la mayor representable | **F18** `LocalDateTime.MAX` ⚠ PX-5 | VL (máximo del tipo), CJ |
| estado | válida (lista blanca) | **E1** ASIGNADA, **E2** CONFIRMADA | CE |
| estado | inválida: fuera de la lista blanca | **E3** un estado `CANCELADA`, **E4** un estado `REALIZADA` | CE, CJ |
| historial | sin reprogramar | **N1** (null, 0) | CE |
| historial | ya reprogramada | **N2** (`Cambio anterior`, 2) | CE |
| otra cita | ninguna | **O1** | CE |
| otra cita | en la misma sala, a la misma hora | **O2** | CE |
| otra cita | en la misma sala, 29 minutos después | **O3** | VL (ligera) |
| otra cita | en la misma sala, 30 minutos después | **O4** | VL (límite) |
| otra cita | en la misma sala, 29 minutos antes | **O5** | VL (ligera) |
| otra cita | en la misma sala, 30 minutos antes | **O6** | VL (límite) |
| otra cita | en otra sala, a la misma hora | **O7** | CE |
| repositorio | falla al buscar la cita | **O8** lanza `IllegalStateException` | CJ |
| repositorio | falla al guardar | **O9** lanza `IllegalStateException` | CJ |
| repositorio | falla al comprobar el solape | **O10** lanza `IllegalStateException` | CJ |

E3 y E4 son estados fuera de la lista blanca. Al hacer el diseño `EstadoCita` aún no los tenía; desde la integración de `develop` tiene CANCELADA (CdU27) y REALIZADA (CdU20). En los tests los sigue simulando un doble del enumerado (SU-6). La otra cita es `CITA-SOL-002`, del paciente `FICTICIO-002`, y se coloca respecto a la nueva fecha; si la fecha es null o F18, se coloca el 20/11/2026 a las 12:00.

**Orden de validación.** El enunciado del CdU26 lo fija: motivo; id y fecha presentes; la cita existe; su estado; fecha futura; fecha distinta; horario; sala libre. Si un caso tiene varios valores inválidos, el resultado es el del primero en ese orden. Un fallo del repositorio sale en el punto en que se le llama.

Salidas: `OK(n)`, `DI(motivo)`, `DI(cita)`, `DI(nuevaFechaHora)`, `CNE`, `CNR`, `DI(futura)`, `DI(distinta)`, `FH`, `HO` e `ISE`.

### 4.2 SB · `ServicioReprogramacionCitasImpl.buscarCitas`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| texto | válida: id de una cita | **T1** `CITA-SOL-001` | CE |
| texto | válida tras recortar | **T2** `␣CITA-SOL-001␣` | CE, CJ |
| texto | válida: DNI de un paciente con citas | **T3** `FICTICIO-001` | CE |
| texto | válida: el mismo DNI en minúsculas | **T4** `ficticio-001` | CE, CJ |
| texto | válida: DNI sin citas | **T5** `FICTICIO-999` | CE |
| texto | ausente | **T6** null | CE, CJ |
| texto | vacío | **T7** cadena vacía | CE, CJ |
| texto | en blanco | **T8** un espacio | CE, CJ |
| texto | ni un id ni un DNI | **T9** `XYZ` | CE |
| texto | solo un carácter de control | **T10** `\u0001` | CJ |
| repositorio | con citas: `CITA-SOL-001` y `CITA-SOL-002` de `FICTICIO-001`, `CITA-SOL-003` de `FICTICIO-002` | **R1** | CE |
| repositorio | vacío | **R2** | CE |
| repositorio | falla | **R3** lanza `IllegalStateException` | CJ |

Salidas: una lista (vacía, con una cita o con varias) e `ISE`.

### 4.3 SC, CK y CC · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `citas`, `reloj`, `servicio`, `vista`, `cliente` (cada uno) | válida | un objeto | CE |
| los mismos | inválida | null | CE, CJ |

Salidas: objeto creado y `NullPointerException`.

### 4.4 CI · `Cita`

Entradas: una cita ASIGNADA sin historial y otra CONFIRMADA con historial (`Cambio anterior`, 2); nueva fecha 20/11/2026 12:00 y motivo `Avería`. Salidas: la cita nueva y el valor de las constantes. No tiene decisiones: cada caso prueba una salida.

### 4.5 MS y MA · `CitaRepositorioEnMemoria`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| otra cita (P), respecto a `inicio` = 01/12/2026 10:00 en `SALA-RX-1` | ninguna | **P1** | CE |
| | misma sala, misma hora | **P2** | CE |
| | misma sala, +29 min | **P3** | VL |
| | misma sala, +30 min | **P4** | VL (límite) |
| | misma sala, −29 min | **P5** | VL |
| | misma sala, −30 min | **P6** | VL (límite) |
| | otra sala, misma hora | **P7** | CE |
| | misma sala, misma hora, CANCELADA (desde la integración del CdU27) | **P8** | CE, CJ |
| idExcluida (X) | el id de otra cita (`CITA-X`) | **X1** | CE |
| | el id de la cita guardada (`CITA-2`) | **X2** | CE |
| | null | **X3** | CE, CJ |
| duracion (D) | la de las citas | **D1** 30 min | CE |
| | ninguna | **D2** 0 min | VL (mínimo), CJ |
| | mayor que la separación de P4 y P6 | **D3** 60 min | CE |
| historial guardado (H) | sin historial | **H1** (null, 0) | CE |
| | con historial | **H2** (`Cambio anterior`, 2) | CE |
| versión nueva (V) | sin historial (como la crea el CdU2) | **V1** (null, 0) | CE |
| | con un historial mayor | **V2** (`Nuevo motivo`, 3) | CE |
| | con un contador menor | **V3** (`Nuevo motivo`, 1) | CJ |
| | sin motivo y con contador | **V4** (null, 5) | CJ |

Todas las citas de MS duran D. Salidas de MS: true o false. Salidas de MA: el motivo y el contador que quedan guardados.

### 4.6 QS, QG, QA y QL · `CitaRepositorioMySql`

Entradas: la sala, el inicio, la duración y el id excluido (QS); una cita con historial (`Avería del equipo`, 2) o sin él (QG y QA); una fila con historial o sin él (QL). Estado de la base de datos: `COUNT` 0, 1 o 3; o `SQLException`. Salidas: los parámetros que se envían (sala, id, `inicio + duracion` e `inicio − duracion`; motivo y contador en las posiciones 7 a 9), true o false, la cita leída o `IllegalStateException` con un mensaje sin detalles internos.

### 4.7 CR y CB · `ControladorReprogramacionCitas`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| servicio | reprograma | **S1** devuelve `CITA-SOL-001` el 20/11/2026 12:00 en `SALA-RX-1` | CE |
| servicio | datos inválidos | **S2** lanza `DatosReprogramacionInvalidosException("El campo motivo es obligatorio.")` | CE |
| servicio | cita inexistente | **S3** lanza `CitaNoEncontradaException` | CE |
| servicio | estado no reprogramable | **S4** lanza `CitaNoReprogramableException` | CE |
| servicio | fuera de horario | **S5** lanza `FueraDeHorarioException` | CE |
| servicio | hueco ocupado | **S6** lanza `HuecoOcupadoException` | CE |
| servicio | fallo de persistencia | **S7** lanza `IllegalStateException("detalle interno")` | CE |
| servicio | fallo no previsto | **S8** lanza `DateTimeException` | CJ |

Salidas: `(true, mensaje con la fecha en dd/MM/yyyy HH:mm)`, `(false, mensaje de la excepción)`, `(false, ERROR_GUARDAR_CITA)` y la excepción propagada.

### 4.8 CA, CQ · `ControladorReprogramarCitaImpl`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos de la vista (V) | completos | **V1** `CITA-SOL-001`, 20/11/2026 12:00, `Avería del equipo` | CE |
| | incompletos o mal escritos | **V2** null | CE, CJ |
| cliente (C) | reprograma | **C1** `(true, "Cita CITA-SOL-001 reprogramada para el 20/11/2026 12:00 en SALA-RX-1. ...")` | CE |
| | rechaza | **C2** `(false, "La sala SALA-RX-1 ya está ocupada el 20/11/2026 12:00.")` | CE |
| | sin conexión | **C3** lanza `ErrorComunicacionException` | CE |
| | respuesta nula | **C4** null ⚠ PX-3 | CJ |
| | fallo no previsto | **C5** lanza `IllegalArgumentException` | CJ |
| nueva búsqueda tras el éxito (R) | devuelve la lista | **R1** | CE |
| | sin conexión | **R2** lanza `ErrorComunicacionException` | CJ |
| texto de búsqueda (Q) | válido | **Q1** `FICTICIO-001` | CE |
| | ausente / vacío / en blanco | **Q2** null, **Q3** cadena vacía, **Q4** un espacio | CE, CJ |
| respuesta de la búsqueda (L) | dos citas | **L1** | CE |
| | ninguna cita | **L2** lista vacía | CE |
| | sin conexión | **L3** lanza `ErrorComunicacionException` | CE |
| | respuesta nula | **L4** null ⚠ PX-3 | CJ |

Precondición de CA: antes se ha buscado `FICTICIO-001`. Salidas: lo que se muestra en la vista (`EXITO+TABLA`: el mensaje de éxito y la tabla de la nueva búsqueda; `EXITO+SIN_CONEXION`: el éxito y después el error de conexión, SU-2; `ERROR(servidor)`; `SIN_CONEXION`; `INCOMPLETOS` sin llamar al cliente; `BUSQUEDA_VACIA` sin llamar al cliente; `SIN_RESULTADOS`) y la excepción propagada (`IAE`).

### 4.9 CH, HB y CU · `ClienteReprogramacionCitasHttp`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos (Y) | normales | **Y1** `CITA-SOL-001`, 20/11/2026 12:00, `Avería del equipo` | CE |
| | id con caracteres reservados | **Y2** id `CITA/1 A` | CJ |
| | motivo con comillas y `ñ` | **Y3** `Cambio "urgente" de año` | CJ |
| respuesta a la reprogramación (H) | 200 correcta | **H1** `{"correcto":true,"mensaje":"Cita reprogramada."}` | CE |
| | 400 rechazo | **H2** `{"correcto":false,"mensaje":"La sala ya está ocupada."}` | CE |
| | 500 sin JSON | **H3** `Server Error` | CJ |
| | cuerpo `null` | **H4** 200 `null` ⚠ PX-3 | CJ |
| | cuerpo mal formado | **H5** 200 `<html>` | CJ |
| | sin conexión | **H6** `IOException` | CE |
| | hilo interrumpido | **H7** `InterruptedException` | CJ |
| texto de búsqueda (B) | DNI | **B1** `FICTICIO-001` | CE |
| | con caracteres reservados | **B2** `A&B C` | CJ |
| | vacío | **B3** cadena vacía | CJ |
| respuesta a la búsqueda (L) | 200 con una cita y campos que el cliente no usa | **L1** | CE |
| | 200 sin citas | **L2** `[]` | CE |
| | 500 | **L3** `{"error":"No se pudieron consultar las citas."}` | CE |
| | cuerpo `null` | **L4** 200 `null` ⚠ PX-3 | CJ |
| | cuerpo mal formado | **L5** 200 `<html>` | CJ |
| | sin conexión | **L6** `IOException` | CE |
| | hilo interrumpido | **L7** `InterruptedException` | CJ |
| urlServidor (U) | válida | **U1** `http://localhost:7070` | CE |
| | con una barra final | **U2** `http://localhost:7070/` | CE, CJ |
| | con varias barras finales | **U3** `http://localhost:7070///` | CJ |
| | ausente | **U4** null | CE, CJ |
| | sin esquema | **U5** `localhost:7070` ⚠ PX-4 | CJ |
| | vacía | **U6** cadena vacía ⚠ PX-4 | CJ |
| http | un objeto / null | **http** / **null** | CE |

Salidas: el `ResultadoReprogramacion` o la lista leída; lo que se envía (método, ruta codificada y cuerpo `{"nuevaFechaHora","motivo"}`); `EC` (marcando el hilo como interrumpido si es el caso); y `NullPointerException` en el constructor.

### 4.10 VA, VT, VM y VB · `VentanaReprogramarCita`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| selección (S) | hay una cita seleccionada | **S1** `CITA-SOL-001` | CE |
| | ninguna | **S2** | CE |
| fecha (W) | elegida en el selector | **W1** 01/12/2026 | CE |
| | escrita a mano, sin pulsar Intro | **W2** 01/12/2026 | CE |
| | vacía | **W3** | CE, CJ |
| | no es una fecha | **W4** `mañana` | CE, CJ |
| | día que no existe en el mes | **W5** 31/02/2027 ⚠ PX-1 | CJ |
| | 29 de febrero de un año no bisiesto | **W6** 29/02/2027 ⚠ PX-1 | VL, CJ |
| | 29 de febrero de un año bisiesto | **W7** 29/02/2028 | VL |
| | último día de un mes de 30 | **W8** 30/04/2027 | VL |
| | 31 de un mes de 30 | **W9** 31/04/2027 ⚠ PX-1 | VL, CJ |
| hora (H) | válida | **H1** `09:30` | CE |
| | válida con un dígito | **H2** `9:30` | CE |
| | primera hora del día | **H3** `0:00` | VL (límite inferior) |
| | última hora del día | **H4** `23:59` | VL (límite superior) |
| | hora 24 | **H5** `24:00` ⚠ PX-8 | VL (adyacente) |
| | no es una hora | **H6** `9 y media` | CE, CJ |
| | vacía | **H7** cadena vacía | CE, CJ |
| | válida con espacios alrededor | **H8** `␣9:30␣` | CE, CJ |
| | minuto 60 | **H9** `12:60` | VL (adyacente) |
| motivo (M) | válido | **M1** `Avería` | CE |
| | válido tras recortar | **M2** `␣Avería␣` | CE, CJ |
| | vacío | **M3** cadena vacía | CE, CJ |
| | en blanco | **M4** un espacio | CE, CJ |
| texto (CF) | ausente, vacío, en blanco | null; cadena vacía; tres espacios | CE, CJ |
| texto (CF) | válido, válido tras recortar | `01/12/2026`; `␣01/12/2026␣` | CE |
| texto (CF) | mal escrito, imposible | `01-12-2026`; `31/02/2027` ⚠ PX-1 | CE, CJ |
| fecha (CT) | ausente, presente | null; 01/12/2026 | CE, CJ |

Las fechas escritas a mano usan el formato del conversor del selector (SU-3). Salidas de VA: `DATOS` (el id de la cita, la fecha a la hora indicada y el motivo recortado) o `NULO`. VT devuelve el texto recortado; VM, las filas y el formato de las columnas; VB, cuántas veces se ejecuta cada acción. CF devuelve la fecha o null, y CT, el texto `dd/MM/yyyy` o la cadena vacía.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SR | 6 (I) × 9 (M) × 18 (F) × 4 (E) × 2 (N) × 10 (O) | 77.760 |
| SB | 10 × 3 | 30 (21 posibles: con el texto vacío no se consulta el repositorio) |
| SC / CC | 2 × 2 cada uno | 4 / 4 |
| CK | 2 | 2 |
| MS | 8 × 3 × 3 | 72 |
| MA | 2 × 4 | 8 |
| CR | 8 | 8 |
| CA | 2 × 5 × 2 | 20 |
| CQ | 4 × 4 | 16 (7 posibles: con el texto vacío no se llama al cliente) |
| CH / HB / CU | 3 × 7 / 3 × 7 / 6 × 2 | 21 / 21 / 12 |
| VA | 2 × 9 × 9 × 4 | 648 |
| CI / QS / QG / QA / QL / CB / VT / VM / VB / CF / CT | una variable cada uno | 4 / 5 / 3 / 3 / 2 / 2 / 3 / 3 / 3 / 7 / 2 |

---

## 6. Each use

El mínimo de each use es el número de valores de la variable que más tiene (18 en SR). Con ese mínimo, varios valores inválidos irían en el mismo caso y el primero ocultaría a los demás. Por eso, como en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto de valores válidos.

### 6.1 SR

- Precondiciones: el reloj está en H, y el repositorio, como indican E, N y O.
- Postcondiciones: **PC1**, el repositorio guarda la cita devuelta, con el resto de citas igual; **PC2**, el repositorio queda como estaba.
- Oráculo de `OK(n)`: la cita devuelta es igual a la esperada, campo a campo.
- Oráculo de `DI(x)`: `DatosReprogramacionInvalidosException` cuyo mensaje contiene `x`.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SR-EU-01 | Reprogramación normal; motivo con espacios | I1 M2 F1 E1 N1 O1 | OK(1) | PC1 | ✔ `ServicioReprogramacionCitasImplTest.reprogramaLaCitaYLaGuarda` |
| SR-EU-02 | Cita confirmada, ya reprogramada; mismo día, solapada consigo misma; otra cita justo después | I1 M1 F2 E2 N2 O4 | OK(3) | PC1 | ◐ `ServicioReprogramacionCitasImplTest.unaCitaConfirmadaVuelveAAsignada` (otra fecha; solo comprueba el estado) |
| SR-EU-03 | Motivo de 1 carácter; minuto anterior a la fecha actual; otra cita justo antes | I1 M3 F3 E1 N1 O6 | OK(1) | PC1 | ✘ |
| SR-EU-04 | Motivo del tamaño máximo; minuto siguiente a la fecha actual; otra cita en otra sala a la misma hora | I1 M8 F4 E2 N1 O7 | OK(1) | PC1 | ✘ |
| SR-EU-05 | Primer minuto futuro | I1 M1 F6 E1 N2 O1 | OK(3) | PC1 | ✘ |
| SR-EU-06 | Empieza a la hora de apertura | I1 M1 F11 E1 N1 O1 | OK(1) | PC1 | ◐ `ServicioReprogramacionCitasImplTest.admiteEmpezarALas8` (solo comprueba la fecha) |
| SR-EU-07 | Empieza un minuto después de la apertura | I1 M1 F12 E1 N1 O1 | OK(1) | PC1 | ✘ |
| SR-EU-08 | Termina un minuto antes del cierre | I1 M1 F13 E1 N1 O1 | OK(1) | PC1 | ✘ |
| SR-EU-09 | Termina justo al cierre | I1 M1 F14 E1 N1 O1 | OK(1) | PC1 | ◐ `ServicioReprogramacionCitasImplTest.admiteTerminarJustoALas20` (solo comprueba la fecha) |
| SR-EU-10 | Motivo null | I1 M4 F1 E1 N1 O1 | DI(motivo) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaMotivoVacioONulo` |
| SR-EU-11 | Motivo vacío | I1 M5 F1 E1 N1 O1 | DI(motivo) | PC2 | ✘ |
| SR-EU-12 | Motivo en blanco | I1 M6 F1 E1 N1 O1 | DI(motivo) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaMotivoVacioONulo` |
| SR-EU-13 | Motivo con solo un carácter de control | I1 M7 F1 E1 N1 O1 | DI(motivo) ⚠ PX-2 | PC2 | ✘ |
| SR-EU-14 | Motivo que no cabe en la columna | I1 M9 F1 E1 N1 O1 | DI(motivo) ⚠ PX-7 | PC2 | ✘ |
| SR-EU-15 | Id null | I2 M1 F1 E1 N1 O1 | DI(cita) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaIdVacioONulo` |
| SR-EU-16 | Id vacío | I3 M1 F1 E1 N1 O1 | DI(cita) | PC2 | ✘ |
| SR-EU-17 | Id en blanco | I4 M1 F1 E1 N1 O1 | DI(cita) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaIdVacioONulo` |
| SR-EU-18 | Cita inexistente | I5 M1 F1 E1 N1 O1 | CNE | PC2 | ◐ `ServicioReprogramacionCitasImplTest.rechazaCitaInexistente` (falta PC2) |
| SR-EU-19 | Id con espacios alrededor | I6 M1 F1 E1 N1 O1 | CNE | PC2 | ✘ |
| SR-EU-20 | Fecha null | I1 M1 F17 E1 N1 O1 | DI(nuevaFechaHora) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaFechaNula` |
| SR-EU-21 | El repositorio falla al buscar la cita | I1 M1 F1 E1 N1 O8 | ISE | PC2 | ✘ |
| SR-EU-22 | Cita cancelada | I1 M1 F1 E3 N1 O1 | CNR | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaCitaCancelada` |
| SR-EU-23 | Cita realizada | I1 M1 F1 E4 N1 O1 | CNR | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaCitaRealizada` |
| SR-EU-24 | Fecha pasada (un día antes) | I1 M1 F9 E1 N1 O1 | DI(futura) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaFechaPasada` |
| SR-EU-25 | Fecha igual a ahora | I1 M1 F7 E1 N1 O1 | DI(futura) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaFechaIgualAAhora` |
| SR-EU-26 | Un minuto antes de ahora | I1 M1 F8 E1 N1 O1 | DI(futura) | PC2 | ✘ |
| SR-EU-27 | Misma fecha que la cita | I1 M1 F5 E1 N1 O1 | DI(distinta) | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaLaMismaFecha` |
| SR-EU-28 | Un minuto antes de la apertura | I1 M1 F10 E1 N1 O1 | FH | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaEmpezarAntesDeLas8` |
| SR-EU-29 | Termina un minuto después del cierre | I1 M1 F15 E1 N1 O1 | FH | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaTerminarDespuesDeLas20` |
| SR-EU-30 | Medianoche | I1 M1 F16 E1 N1 O1 | FH | PC2 | ✘ |
| SR-EU-31 | Fecha máxima representable | I1 M1 F18 E1 N1 O1 | FH ⚠ PX-5 | PC2 | ✘ |
| SR-EU-32 | Otra cita en la sala a la misma hora | I1 M1 F1 E1 N1 O2 | HO | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaHuecoOcupadoEnLaMismaSala` |
| SR-EU-33 | Otra cita que empieza 29 minutos después | I1 M1 F1 E1 N1 O3 | HO | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaSolapesParciales` |
| SR-EU-34 | Otra cita que empezó 29 minutos antes | I1 M1 F1 E1 N1 O5 | HO | PC2 | ✔ `ServicioReprogramacionCitasImplTest.rechazaSolapesParciales` |
| SR-EU-35 | El repositorio falla al comprobar el solape | I1 M1 F1 E1 N1 O10 | ISE | PC2 | ✘ |
| SR-EU-36 | El repositorio falla al guardar | I1 M1 F1 E1 N1 O9 | ISE | PC2 | ✘ |


### 6.2 VA

Precondición: ventana recién creada, con `CITA-SOL-001` en la tabla. Oráculo de `DATOS`: `(CITA-SOL-001, fecha W a la hora H, motivo recortado)`.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VA-EU-01 | Datos completos, con espacios alrededor | S1 W1 H8 M2 | DATOS | ✔ `VentanaReprogramarCitaTest.obtenerDatosLeeLaCitaSeleccionadaYElFormulario` |
| VA-EU-02 | Fecha escrita a mano sin pulsar Intro | S1 W2 H1 M1 | DATOS | ◐ `VentanaReprogramarCitaTest.leeLaFechaEscritaAManoAunqueNoSeHayaPulsadoIntro` (otra hora; solo comprueba la fecha) |
| VA-EU-03 | 29 de febrero de un año bisiesto; hora de un dígito | S1 W7 H2 M1 | DATOS | ✘ |
| VA-EU-04 | Último día de un mes de 30; primera hora del día | S1 W8 H3 M2 | DATOS | ✘ |
| VA-EU-05 | Última hora del día | S1 W1 H4 M1 | DATOS | ✘ |
| VA-EU-06 | Sin cita seleccionada | S2 W1 H1 M1 | NULO | ✔ `VentanaReprogramarCitaTest.conAlgunCampoVacioOMalEscritoDevuelveNulo` |
| VA-EU-07 | Sin fecha | S1 W3 H1 M1 | NULO | ✔ `VentanaReprogramarCitaTest.conAlgunCampoVacioOMalEscritoDevuelveNulo` |
| VA-EU-08 | Fecha que no es una fecha | S1 W4 H1 M1 | NULO | ✔ `VentanaReprogramarCitaTest.conFechaEscritaMalDevuelveNulo` (con la hora 10:00) |
| VA-EU-09 | 31 de febrero | S1 W5 H1 M1 | NULO ⚠ PX-1 | ✘ |
| VA-EU-10 | 29 de febrero de un año no bisiesto | S1 W6 H1 M1 | NULO ⚠ PX-1 | ✘ |
| VA-EU-11 | 31 de un mes de 30 días | S1 W9 H1 M1 | NULO ⚠ PX-1 | ✘ |
| VA-EU-12 | Hora 24:00 | S1 W1 H5 M1 | NULO ⚠ PX-8 | ✘ |
| VA-EU-13 | Hora que no es una hora | S1 W1 H6 M1 | NULO | ✔ `VentanaReprogramarCitaTest.conAlgunCampoVacioOMalEscritoDevuelveNulo` |
| VA-EU-14 | Sin hora | S1 W1 H7 M1 | NULO | ✔ `VentanaReprogramarCitaTest.conAlgunCampoVacioOMalEscritoDevuelveNulo` |
| VA-EU-15 | Minuto 60 | S1 W1 H9 M1 | NULO | ✘ |
| VA-EU-16 | Motivo vacío | S1 W1 H1 M3 | NULO | ✘ |
| VA-EU-17 | Motivo en blanco | S1 W1 H1 M4 | NULO | ✔ `VentanaReprogramarCitaTest.conAlgunCampoVacioOMalEscritoDevuelveNulo` |


### 6.3 CA

Precondición: se ha buscado `FICTICIO-001`. Postcondición: el cliente recibe los datos una vez y sin cambios (salvo en `INCOMPLETOS`, en que no se le llama).

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-EU-01 | Reprogramación correcta y la tabla se refresca | V1 C1 R1 | EXITO+TABLA | ✔ `ControladorReprogramarCitaImplTest.reprogramacionCorrectaMuestraExitoYRepiteLaUltimaBusqueda` |
| CA-EU-02 | Reprogramación correcta y el refresco falla | V1 C1 R2 | EXITO+SIN_CONEXION | ✘ |
| CA-EU-03 | Rechazo del servidor | V1 C2 R1 | ERROR(servidor) | ✔ `ControladorReprogramarCitaImplTest.reprogramacionRechazadaMuestraElMensajeDelServidor` |
| CA-EU-04 | Sin conexión | V1 C3 R1 | SIN_CONEXION | ✔ `ControladorReprogramarCitaImplTest.sinConexionAlReprogramarMuestraError` |
| CA-EU-05 | Respuesta nula | V1 C4 R1 | SIN_CONEXION ⚠ PX-3 | ✘ |
| CA-EU-06 | Fallo no previsto del cliente | V1 C5 R1 | IAE | ✘ |
| CA-EU-07 | Datos incompletos | V2 C1 R1 | INCOMPLETOS | ✔ `ControladorReprogramarCitaImplTest.sinDatosNoLlamaAlServidor` |


### 6.4 MS

Precondición: el repositorio solo tiene `CITA-2`, colocada según P. Postcondición: el repositorio no cambia.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| MS-EU-01 | Sala vacía | P1 X1 D1 | false | ✘ |
| MS-EU-02 | Misma hora | P2 X1 D1 | true | ✔ `CitaRepositorioEnMemoriaCdU26Test.laMismaHoraYLosSolapesParcialesSeDetectan` |
| MS-EU-03 | Empieza 29 minutos después | P3 X1 D1 | true | ✘ |
| MS-EU-04 | Empieza justo al acabar | P4 X1 D1 | false | ✔ `CitaRepositorioEnMemoriaCdU26Test.lasCitasConsecutivasNoSeSolapan` |
| MS-EU-05 | Empezó 29 minutos antes | P5 X1 D1 | true | ✘ |
| MS-EU-06 | Acaba justo al empezar | P6 X1 D1 | false | ✔ `CitaRepositorioEnMemoriaCdU26Test.lasCitasConsecutivasNoSeSolapan` |
| MS-EU-07 | Otra sala | P7 X1 D1 | false | ✔ `CitaRepositorioEnMemoriaCdU26Test.niOtraSalaNiLaPropiaCitaCuentan` |
| MS-EU-08 | La única cita es la excluida | P2 X2 D1 | false | ✔ `CitaRepositorioEnMemoriaCdU26Test.niOtraSalaNiLaPropiaCitaCuentan` |
| MS-EU-09 | Sin cita excluida | P2 X3 D1 | true | ✘ |
| MS-EU-10 | Duración cero | P2 X1 D2 | false | ✘ |
| MS-EU-11 | Duración de una hora | P4 X1 D3 | true | ✘ |
| MS-EU-12 | La única cita de la sala está cancelada | P8 X1 D1 | false | ✘ |


### 6.5 Unidades con una sola variable o sin combinaciones

Con una variable, each use es el conjunto completo de valores y no hay pares.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CI-EU-01 | Constructor de 7 parámetros | cita ASIGNADA sin historial | motivo null y contador 0 | ✘ |
| CI-EU-02 | Reprogramar una cita asignada sin historial | ASIGNADA, (null, 0); 20/11/2026 12:00, `Avería` | misma cita con la nueva fecha, ASIGNADA, `Avería`, 1 | ✘ |
| CI-EU-03 | Reprogramar una cita confirmada con historial | CONFIRMADA, (`Cambio anterior`, 2); 20/11/2026 12:00, `Avería` | ASIGNADA, `Avería`, 3; el resto de campos igual | ✘ |
| CI-EU-04 | Constantes acordadas (D-011) | — | `DURACION` 30 min, `HORA_APERTURA` 08:00, `HORA_CIERRE` 20:00 | ✔ `ServicioReprogramacionCitasImplTest.elHorarioYLaDuracionSonLosAcordados` |
| SC-EU-05 | Constructor de un parámetro | repositorio null | `NullPointerException` | ✘ |
| SC-EU-06 | Constructor de un parámetro, reloj del sistema | repositorio; fecha dentro de un año a las 12:00 | OK | ✔ `ServicioReprogramacionCitasImplTest.elConstructorSinRelojFunciona` |
| QS-EU-01 | Ninguna fila en el intervalo | SALA-RX-1, 01/12/2026 10:00, 30 min, CITA-1; COUNT 0 | false; parámetros `SALA-RX-1`, `CITA-1`, 10:30 y 09:30 | ✔ `CitaRepositorioMySqlCdU26Test.sinCitasEnElIntervaloNoHaySolape` |
| QS-EU-02 | Una fila en el intervalo | igual; COUNT 1 | true | ✔ `CitaRepositorioMySqlCdU26Test.buscaSolapesEnLaSalaSinContarLaPropiaCita` |
| QS-EU-03 | Varias filas | igual; COUNT 3 | true | ✘ |
| QS-EU-04 | La base de datos falla | igual; `SQLException` | ISE con mensaje sin detalles | ✔ `CitaRepositorioMySqlCdU26Test.falloAlBuscarSolapesNoMuestraElErrorSql` |
| QS-EU-05 | La consulta no cuenta las citas canceladas (desde la integración del CdU27) | igual; COUNT 0 | la consulta lleva `estado <> 'CANCELADA'` | ✘ |
| QG-EU-01 | Guardar sin historial | cita (null, 0) | parámetro 8 null, 9 = 0 | ✘ |
| QG-EU-02 | Guardar con historial | cita (`Avería del equipo`, 2) | parámetro 8 el motivo, 9 = 2 | ✔ `CitaRepositorioMySqlCdU26Test.guardarInsertaElHistorial` |
| QG-EU-03 | La base de datos falla al guardar | cita con historial; `SQLException` | ISE | ✘ |
| QA-EU-01 | Actualizar con historial | cita (`Avería del equipo`, 2) | SQL con `COALESCE` y `GREATEST`; parámetros 7, 8 y 9 (id) | ✔ `CitaRepositorioMySqlCdU26Test.actualizarGuardaElHistorialSinPoderBorrarlo` |
| QA-EU-02 | Actualizar sin historial | cita (null, 0) | parámetro 7 null, 8 = 0, 9 = id | ✘ |
| QA-EU-03 | La base de datos falla al actualizar | `SQLException` | ISE | ✘ |
| QL-EU-01 | Leer una cita con historial | fila con `Avería del equipo` y 2 | la cita con su historial | ✔ `CitaRepositorioMySqlCdU26Test.leeElHistorial` |
| QL-EU-02 | Leer una cita sin historial | fila con motivo null y 0 | la cita con (null, 0) | ✘ |
| MA-EU-09 | Actualizar una cita que no está | repositorio con CITA-1; se actualiza CITA-9 | el repositorio no cambia | ✘ |
| CR-EU-01 | Reprogramación correcta | S1 | `(true, "Cita CITA-SOL-001 reprogramada para el 20/11/2026 12:00 en SALA-RX-1. El paciente debe confirmar la nueva fecha.")` | ◐ `ControladorReprogramacionCitasTest.reprogramacionCorrectaMuestraLaNuevaFecha` (solo la fecha del mensaje) |
| CR-EU-02 | Datos inválidos | S2 | `(false, mensaje de la excepción)` | ✔ `ControladorReprogramacionCitasTest.cadaCausaDeRechazoTieneSuMensaje` |
| CR-EU-03 | Cita inexistente | S3 | `(false, mensaje de la excepción)` | ✔ `ControladorReprogramacionCitasTest.cadaCausaDeRechazoTieneSuMensaje` |
| CR-EU-04 | Cita no reprogramable | S4 | `(false, mensaje de la excepción)` | ✘ |
| CR-EU-05 | Fuera de horario | S5 | `(false, mensaje de la excepción)` | ✔ `ControladorReprogramacionCitasTest.cadaCausaDeRechazoTieneSuMensaje` |
| CR-EU-06 | Hueco ocupado | S6 | `(false, mensaje de la excepción)` | ✔ `ControladorReprogramacionCitasTest.cadaCausaDeRechazoTieneSuMensaje` |
| CR-EU-07 | Fallo de la base de datos sin detalles internos | S7 | `(false, ERROR_GUARDAR_CITA)` | ✔ `ControladorReprogramacionCitasTest.falloDeLaBaseDeDatosDevuelveUnMensajeSinDetallesInternos` |
| CR-EU-08 | Fallo no previsto | S8 | `DateTimeException` propagada | ✘ |
| CB-EU-01 | Búsqueda | el servicio devuelve una cita | la misma lista | ✔ `ControladorReprogramacionCitasTest.devuelveLasCitasEncontradas` |
| CB-EU-02 | Fallo del servicio al buscar | el servicio lanza ISE | ISE propagada (la ruta la convierte en 500) | ✘ |
| CK-EU-01 | Constructor correcto | servicio | objeto creado | ✔ `ControladorReprogramacionCitasTest.reprogramacionCorrectaMuestraLaNuevaFecha` |
| CK-EU-02 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| VT-EU-01 | Texto normal | `FICTICIO-001` | `FICTICIO-001` | ✘ |
| VT-EU-02 | Texto con espacios | `␣FICTICIO-001␣` | `FICTICIO-001` | ✔ `VentanaReprogramarCitaTest.leeElTextoDeBusqueda` |
| VT-EU-03 | Sin texto | cadena vacía | cadena vacía | ✘ |
| VM-EU-01 | Lista vacía | ninguna cita | tabla sin filas | ✘ |
| VM-EU-02 | Una cita | CITA-SOL-001 del 18/11/2026 09:30 | fila `CITA-SOL-001 · FICTICIO-001 · Radiografía · 18/11/2026 09:30 · SALA-RX-1 · CONFIRMADA` | ✔ `VentanaReprogramarCitaTest.muestraFechaSalaYEstadoActuales` |
| VM-EU-03 | Dos citas; minutos de una cifra | dos citas, una a las 09:05 | dos filas; fecha `01/12/2026 09:05` | ✘ |
| VB-EU-01 | Botón Buscar | se pulsa | la acción de buscar se ejecuta una vez | ✔ `VentanaReprogramarCitaTest.losBotonesEIntroEjecutanLasAccionesDelControlador` |
| VB-EU-02 | Intro en el campo de búsqueda | se pulsa Intro | la acción de buscar se ejecuta | ✔ `VentanaReprogramarCitaTest.losBotonesEIntroEjecutanLasAccionesDelControlador` |
| VB-EU-03 | Botón Reprogramar | se pulsa | la acción de reprogramar se ejecuta una vez | ✔ `VentanaReprogramarCitaTest.losBotonesEIntroEjecutanLasAccionesDelControlador` |
| CF-EU-01 | Texto null | null | null | ✘ |
| CF-EU-02 | Texto vacío | cadena vacía | null | ✘ |
| CF-EU-03 | Texto en blanco | tres espacios | null | ✘ |
| CF-EU-04 | Texto válido | `01/12/2026` | 01/12/2026 | ✘ |
| CF-EU-05 | Texto válido con espacios | `␣01/12/2026␣` | 01/12/2026 | ✘ |
| CF-EU-06 | Texto mal escrito | `01-12-2026` | null | ✘ |
| CF-EU-07 | Fecha imposible | `31/02/2027` | null ⚠ PX-1 | ✘ |
| CT-EU-01 | Fecha null | null | cadena vacía | ✘ |
| CT-EU-02 | Fecha presente | 01/12/2026 | `01/12/2026` | ✘ |


Precondición de VT, VM, VB, CF y CT: ventana recién creada. QS, QG, QA y QL usan dobles de `DataSource`, `Connection`, `PreparedStatement` y `ResultSet`. CR y CB usan un servicio falso que responde según S.

### 6.6 Unidades con dos variables

En ellas cada par es una combinación completa, así que pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.6 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| SB | SB-PW-01, 05, 09, 10, 13, 16, 19, 22, 25 y 28 | 10 |
| SC | SC-PW-01 a 03 | 3 |
| MA | MA-PW-01, 03, 06 y 08 | 4 |
| CQ | CQ-PW-01 a 05, 09 y 13 | 7 |
| CC | CC-PW-01 a 03 | 3 |
| CH | CH-PW-01 a 08 y 15 | 9 |
| HB | HB-PW-01 a 08 y 15 | 9 |
| CU | CU-PW-01, 02, 03, 05, 07, 09 y 11 | 7 |

---

## 7. Pairwise

**Construcción.** Como en el CdU22, el algoritmo es de crecimiento por parámetros (**IPO**, *In-Parameter-Order*): se parte del producto de las dos variables con más valores; después, en cada variable nueva, se elige para cada caso el valor que cubre más pares nuevos (crecimiento horizontal) y los pares que quedan sin cubrir se meten en casos nuevos (crecimiento vertical). Un programa auxiliar, que no forma parte del proyecto, ha construido las tablas y ha comprobado que no falta ningún par.

- **Objetivo común:** cubrir los pares de valores.
- **⚠** marca los casos cuyo resultado lo decide un valor de un posible fallo.
- **Test actual:** «= ID» señala los que repiten un caso de each use; el resto no los cubre ningún test.

### 7.1 SR

Orden de las variables: F (18 valores), O (10), M (9), I (6), E (4) y N (2). El mínimo es 180, el producto F × O. Salen **186 casos** para **920 pares**, frente a 77.760 del producto cartesiano.

- **Precondiciones:** las de E, N y O. **Postcondiciones:** PC1 si el resultado es `OK` y PC2 en el resto.
- **Oráculo con varios valores inválidos:** a diferencia del CdU22, aquí el orden de validación está fijado (apartado 4.1), así que el resultado es exacto: el del primer valor inválido en ese orden.

| Id | I | M | F | E | N | O | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|
| SR-PW-001 | I1 | M1 | F1 | E1 | N1 | O1 | OK(1) | ✘ |
| SR-PW-002 | I2 | M2 | F1 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-003 | I3 | M3 | F1 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-004 | I4 | M4 | F1 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-005 | I5 | M5 | F1 | E1 | N2 | O5 | DI(motivo) | ✘ |
| SR-PW-006 | I6 | M6 | F1 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-007 | I1 | M7 | F1 | E2 | N1 | O7 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-008 | I1 | M8 | F1 | E3 | N2 | O8 | ISE | ✘ |
| SR-PW-009 | I1 | M9 | F1 | E4 | N2 | O9 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-010 | I2 | M1 | F1 | E3 | N1 | O10 | DI(cita) | ✘ |
| SR-PW-011 | I3 | M2 | F2 | E4 | N2 | O1 | DI(cita) | ✘ |
| SR-PW-012 | I4 | M1 | F2 | E1 | N1 | O2 | DI(cita) | ✘ |
| SR-PW-013 | I1 | M4 | F2 | E2 | N2 | O3 | DI(motivo) | ✘ |
| SR-PW-014 | I2 | M3 | F2 | E1 | N2 | O4 | DI(cita) | ✘ |
| SR-PW-015 | I1 | M6 | F2 | E3 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-016 | I1 | M5 | F2 | E2 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-017 | I5 | M8 | F2 | E4 | N1 | O7 | CNE | ✘ |
| SR-PW-018 | I6 | M7 | F2 | E4 | N2 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-019 | I3 | M1 | F2 | E2 | N1 | O9 | DI(cita) | ✘ |
| SR-PW-020 | I3 | M9 | F2 | E1 | N1 | O10 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-021 | I4 | M3 | F3 | E2 | N2 | O1 | DI(cita) | ✘ |
| SR-PW-022 | I3 | M4 | F3 | E3 | N1 | O2 | DI(motivo) | ✘ |
| SR-PW-023 | I5 | M1 | F3 | E4 | N2 | O3 | CNE | ✘ |
| SR-PW-024 | I1 | M2 | F3 | E1 | N1 | O4 | OK(1) | ✘ |
| SR-PW-025 | I2 | M7 | F3 | E4 | N1 | O5 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-026 | I2 | M8 | F3 | E1 | N2 | O6 | DI(cita) | ✘ |
| SR-PW-027 | I6 | M5 | F3 | E3 | N2 | O7 | DI(motivo) | ✘ |
| SR-PW-028 | I2 | M6 | F3 | E2 | N1 | O8 | DI(motivo) | ✘ |
| SR-PW-029 | I4 | M2 | F3 | E3 | N1 | O9 | DI(cita) | ✘ |
| SR-PW-030 | I5 | M2 | F3 | E2 | N2 | O10 | CNE | ✘ |
| SR-PW-031 | I2 | M4 | F4 | E1 | N1 | O1 | DI(motivo) | ✘ |
| SR-PW-032 | I1 | M3 | F4 | E4 | N2 | O2 | CNR | ✘ |
| SR-PW-033 | I6 | M2 | F4 | E2 | N1 | O3 | CNE | ✘ |
| SR-PW-034 | I3 | M1 | F4 | E3 | N1 | O4 | DI(cita) | ✘ |
| SR-PW-035 | I4 | M8 | F4 | E2 | N1 | O5 | DI(cita) | ✘ |
| SR-PW-036 | I5 | M7 | F4 | E3 | N1 | O6 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-037 | I3 | M6 | F4 | E1 | N2 | O7 | DI(motivo) | ✘ |
| SR-PW-038 | I3 | M5 | F4 | E1 | N1 | O8 | DI(motivo) | ✘ |
| SR-PW-039 | I5 | M3 | F4 | E1 | N1 | O9 | CNE | ✘ |
| SR-PW-040 | I6 | M3 | F4 | E4 | N1 | O10 | CNE | ✘ |
| SR-PW-041 | I2 | M5 | F5 | E3 | N1 | O1 | DI(motivo) | ✘ |
| SR-PW-042 | I5 | M6 | F5 | E4 | N2 | O2 | DI(motivo) | ✘ |
| SR-PW-043 | I4 | M7 | F5 | E1 | N1 | O3 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-044 | I6 | M8 | F5 | E2 | N1 | O4 | CNE | ✘ |
| SR-PW-045 | I3 | M1 | F5 | E1 | N1 | O5 | DI(cita) | ✘ |
| SR-PW-046 | I1 | M2 | F5 | E4 | N1 | O6 | CNR | ✘ |
| SR-PW-047 | I2 | M3 | F5 | E1 | N1 | O7 | DI(cita) | ✘ |
| SR-PW-048 | I5 | M4 | F5 | E1 | N1 | O8 | DI(motivo) | ✘ |
| SR-PW-049 | I6 | M4 | F5 | E1 | N1 | O9 | DI(motivo) | ✘ |
| SR-PW-050 | I1 | M4 | F5 | E1 | N1 | O10 | DI(motivo) | ✘ |
| SR-PW-051 | I4 | M6 | F6 | E1 | N1 | O1 | DI(motivo) | ✘ |
| SR-PW-052 | I6 | M5 | F6 | E4 | N2 | O2 | DI(motivo) | ✘ |
| SR-PW-053 | I2 | M8 | F6 | E2 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-054 | I3 | M7 | F6 | E3 | N1 | O4 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-055 | I1 | M2 | F6 | E1 | N1 | O5 | HO | ✘ |
| SR-PW-056 | I3 | M1 | F6 | E1 | N1 | O6 | DI(cita) | ✘ |
| SR-PW-057 | I4 | M4 | F6 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-058 | I4 | M3 | F6 | E1 | N1 | O8 | DI(cita) | ✘ |
| SR-PW-059 | I2 | M5 | F6 | E1 | N1 | O9 | DI(motivo) | ✘ |
| SR-PW-060 | I4 | M5 | F6 | E1 | N1 | O10 | DI(motivo) | ✘ |
| SR-PW-061 | I5 | M7 | F7 | E1 | N1 | O1 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-062 | I3 | M8 | F7 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-063 | I1 | M5 | F7 | E3 | N1 | O3 | DI(motivo) | ✘ |
| SR-PW-064 | I2 | M6 | F7 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-065 | I6 | M3 | F7 | E1 | N1 | O5 | CNE | ✘ |
| SR-PW-066 | I4 | M4 | F7 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-067 | I6 | M1 | F7 | E1 | N1 | O7 | CNE | ✘ |
| SR-PW-068 | I1 | M2 | F7 | E1 | N1 | O8 | ISE | ✘ |
| SR-PW-069 | I1 | M6 | F7 | E1 | N1 | O9 | DI(motivo) | ✘ |
| SR-PW-070 | I1 | M6 | F7 | E1 | N1 | O10 | DI(motivo) | ✘ |
| SR-PW-071 | I6 | M8 | F8 | E1 | N1 | O1 | CNE | ✘ |
| SR-PW-072 | I1 | M7 | F8 | E2 | N2 | O2 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-073 | I2 | M6 | F8 | E3 | N1 | O3 | DI(motivo) | ✘ |
| SR-PW-074 | I5 | M5 | F8 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-075 | I3 | M4 | F8 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-076 | I4 | M3 | F8 | E1 | N1 | O6 | DI(cita) | ✘ |
| SR-PW-077 | I1 | M2 | F8 | E1 | N1 | O7 | DI(futura) | ✘ |
| SR-PW-078 | I1 | M1 | F8 | E1 | N1 | O8 | ISE | ✘ |
| SR-PW-079 | I1 | M7 | F8 | E1 | N1 | O9 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-080 | I1 | M7 | F8 | E1 | N1 | O10 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-081 | I2 | M9 | F9 | E2 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-082 | I1 | M1 | F9 | E1 | N2 | O2 | DI(futura) | ✘ |
| SR-PW-083 | I3 | M2 | F9 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-084 | I4 | M3 | F9 | E4 | N1 | O4 | DI(cita) | ✘ |
| SR-PW-085 | I5 | M4 | F9 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-086 | I6 | M5 | F9 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-087 | I1 | M6 | F9 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-088 | I1 | M7 | F9 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-089 | I1 | M8 | F9 | E1 | N1 | O9 | DI(futura) | ✘ |
| SR-PW-090 | I1 | M8 | F9 | E1 | N1 | O10 | DI(futura) | ✘ |
| SR-PW-091 | I1 | M1 | F10 | E1 | N1 | O1 | FH | = SR-EU-28 |
| SR-PW-092 | I4 | M9 | F10 | E3 | N2 | O2 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-093 | I2 | M2 | F10 | E2 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-094 | I3 | M3 | F10 | E4 | N1 | O4 | DI(cita) | ✘ |
| SR-PW-095 | I5 | M4 | F10 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-096 | I6 | M5 | F10 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-097 | I1 | M6 | F10 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-098 | I1 | M7 | F10 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-099 | I1 | M8 | F10 | E1 | N1 | O9 | FH | ✘ |
| SR-PW-100 | I1 | M1 | F10 | E1 | N1 | O10 | FH | ✘ |
| SR-PW-101 | I1 | M1 | F11 | E1 | N1 | O1 | OK(1) | = SR-EU-06 |
| SR-PW-102 | I2 | M2 | F11 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-103 | I5 | M9 | F11 | E3 | N1 | O3 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-104 | I3 | M3 | F11 | E4 | N1 | O4 | DI(cita) | ✘ |
| SR-PW-105 | I4 | M4 | F11 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-106 | I6 | M5 | F11 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-107 | I1 | M6 | F11 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-108 | I1 | M7 | F11 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-109 | I1 | M8 | F11 | E1 | N1 | O9 | ISE | ✘ |
| SR-PW-110 | I1 | M1 | F11 | E1 | N1 | O10 | ISE | ✘ |
| SR-PW-111 | I1 | M1 | F12 | E1 | N1 | O1 | OK(1) | = SR-EU-07 |
| SR-PW-112 | I2 | M2 | F12 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-113 | I3 | M3 | F12 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-114 | I6 | M9 | F12 | E4 | N1 | O4 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-115 | I4 | M4 | F12 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-116 | I5 | M5 | F12 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-117 | I1 | M6 | F12 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-118 | I1 | M7 | F12 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-119 | I1 | M8 | F12 | E1 | N1 | O9 | ISE | ✘ |
| SR-PW-120 | I1 | M1 | F12 | E1 | N1 | O10 | ISE | ✘ |
| SR-PW-121 | I1 | M1 | F13 | E1 | N1 | O1 | OK(1) | = SR-EU-08 |
| SR-PW-122 | I2 | M2 | F13 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-123 | I3 | M3 | F13 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-124 | I4 | M4 | F13 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-125 | I5 | M9 | F13 | E1 | N1 | O5 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-126 | I6 | M5 | F13 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-127 | I1 | M6 | F13 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-128 | I1 | M7 | F13 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-129 | I1 | M8 | F13 | E1 | N1 | O9 | ISE | ✘ |
| SR-PW-130 | I1 | M1 | F13 | E1 | N1 | O10 | ISE | ✘ |
| SR-PW-131 | I1 | M1 | F14 | E1 | N1 | O1 | OK(1) | = SR-EU-09 |
| SR-PW-132 | I2 | M2 | F14 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-133 | I3 | M3 | F14 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-134 | I4 | M4 | F14 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-135 | I5 | M5 | F14 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-136 | I6 | M9 | F14 | E1 | N1 | O6 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-137 | I1 | M6 | F14 | E1 | N1 | O7 | DI(motivo) | ✘ |
| SR-PW-138 | I1 | M7 | F14 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-139 | I1 | M8 | F14 | E1 | N1 | O9 | ISE | ✘ |
| SR-PW-140 | I1 | M1 | F14 | E1 | N1 | O10 | ISE | ✘ |
| SR-PW-141 | I1 | M1 | F15 | E1 | N1 | O1 | FH | = SR-EU-29 |
| SR-PW-142 | I2 | M2 | F15 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-143 | I3 | M3 | F15 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-144 | I4 | M4 | F15 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-145 | I5 | M5 | F15 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-146 | I6 | M6 | F15 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-147 | I1 | M9 | F15 | E1 | N1 | O7 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-148 | I1 | M7 | F15 | E1 | N1 | O8 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-149 | I1 | M8 | F15 | E1 | N1 | O9 | FH | ✘ |
| SR-PW-150 | I1 | M1 | F15 | E1 | N1 | O10 | FH | ✘ |
| SR-PW-151 | I1 | M1 | F16 | E1 | N1 | O1 | FH | = SR-EU-30 |
| SR-PW-152 | I2 | M2 | F16 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-153 | I3 | M3 | F16 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-154 | I4 | M4 | F16 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-155 | I5 | M5 | F16 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-156 | I6 | M6 | F16 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-157 | I1 | M7 | F16 | E1 | N1 | O7 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-158 | I1 | M9 | F16 | E1 | N1 | O8 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-159 | I1 | M8 | F16 | E1 | N1 | O9 | FH | ✘ |
| SR-PW-160 | I1 | M1 | F16 | E1 | N1 | O10 | FH | ✘ |
| SR-PW-161 | I1 | M1 | F17 | E1 | N1 | O1 | DI(nuevaFechaHora) | = SR-EU-20 |
| SR-PW-162 | I2 | M2 | F17 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-163 | I3 | M3 | F17 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-164 | I4 | M4 | F17 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-165 | I5 | M5 | F17 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-166 | I6 | M6 | F17 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-167 | I1 | M7 | F17 | E1 | N1 | O7 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-168 | I1 | M8 | F17 | E1 | N1 | O8 | DI(nuevaFechaHora) | ✘ |
| SR-PW-169 | I1 | M9 | F17 | E1 | N1 | O9 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-170 | I1 | M1 | F17 | E1 | N1 | O10 | DI(nuevaFechaHora) | ✘ |
| SR-PW-171 | I1 | M1 | F18 | E1 | N1 | O1 | FH ⚠ PX-5 | = SR-EU-31 |
| SR-PW-172 | I2 | M2 | F18 | E2 | N2 | O2 | DI(cita) | ✘ |
| SR-PW-173 | I3 | M3 | F18 | E3 | N1 | O3 | DI(cita) | ✘ |
| SR-PW-174 | I4 | M4 | F18 | E4 | N1 | O4 | DI(motivo) | ✘ |
| SR-PW-175 | I5 | M5 | F18 | E1 | N1 | O5 | DI(motivo) | ✘ |
| SR-PW-176 | I6 | M6 | F18 | E1 | N1 | O6 | DI(motivo) | ✘ |
| SR-PW-177 | I1 | M7 | F18 | E1 | N1 | O7 | DI(motivo) ⚠ PX-2 | ✘ |
| SR-PW-178 | I1 | M8 | F18 | E1 | N1 | O8 | ISE | ✘ |
| SR-PW-179 | I1 | M9 | F18 | E1 | N1 | O9 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-180 | I1 | M1 | F18 | E1 | N1 | O10 | FH ⚠ PX-5 | ✘ |
| SR-PW-181 | I1 | M9 | F3 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-182 | I1 | M9 | F4 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-183 | I1 | M9 | F5 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-184 | I5 | M9 | F6 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-185 | I1 | M9 | F7 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |
| SR-PW-186 | I1 | M9 | F8 | E1 | N1 | O1 | DI(motivo) ⚠ PX-7 | ✘ |


### 7.2 VA

Orden: W (9), H (9), M (4) y S (2). El mínimo es 81, el producto W × H, y salen **81 casos** para **197 pares**, frente a 648.

| Id | S | W | H | M | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|
| VA-PW-01 | S1 | W1 | H1 | M1 | DATOS | ✘ |
| VA-PW-02 | S2 | W1 | H2 | M2 | NULO | ✘ |
| VA-PW-03 | S1 | W1 | H3 | M3 | NULO | ✘ |
| VA-PW-04 | S1 | W1 | H4 | M4 | NULO | ✘ |
| VA-PW-05 | S2 | W1 | H5 | M1 | NULO | ✘ |
| VA-PW-06 | S1 | W1 | H6 | M1 | NULO | = VA-EU-13 |
| VA-PW-07 | S1 | W1 | H7 | M1 | NULO | = VA-EU-14 |
| VA-PW-08 | S1 | W1 | H8 | M1 | DATOS | ✘ |
| VA-PW-09 | S1 | W1 | H9 | M1 | NULO | = VA-EU-15 |
| VA-PW-10 | S1 | W2 | H1 | M2 | DATOS | ✘ |
| VA-PW-11 | S1 | W2 | H2 | M1 | DATOS | ✘ |
| VA-PW-12 | S2 | W2 | H3 | M4 | NULO | ✘ |
| VA-PW-13 | S2 | W2 | H4 | M3 | NULO | ✘ |
| VA-PW-14 | S1 | W2 | H5 | M2 | NULO ⚠ PX-8 | ✘ |
| VA-PW-15 | S2 | W2 | H6 | M2 | NULO | ✘ |
| VA-PW-16 | S2 | W2 | H7 | M2 | NULO | ✘ |
| VA-PW-17 | S2 | W2 | H8 | M2 | NULO | ✘ |
| VA-PW-18 | S2 | W2 | H9 | M2 | NULO | ✘ |
| VA-PW-19 | S2 | W3 | H1 | M3 | NULO | ✘ |
| VA-PW-20 | S1 | W3 | H2 | M4 | NULO | ✘ |
| VA-PW-21 | S1 | W3 | H3 | M1 | NULO | ✘ |
| VA-PW-22 | S1 | W3 | H4 | M2 | NULO | ✘ |
| VA-PW-23 | S1 | W3 | H5 | M3 | NULO | ✘ |
| VA-PW-24 | S1 | W3 | H6 | M3 | NULO | ✘ |
| VA-PW-25 | S1 | W3 | H7 | M3 | NULO | ✘ |
| VA-PW-26 | S1 | W3 | H8 | M3 | NULO | ✘ |
| VA-PW-27 | S1 | W3 | H9 | M3 | NULO | ✘ |
| VA-PW-28 | S1 | W4 | H1 | M4 | NULO | ✘ |
| VA-PW-29 | S2 | W4 | H2 | M3 | NULO | ✘ |
| VA-PW-30 | S1 | W4 | H3 | M2 | NULO | ✘ |
| VA-PW-31 | S1 | W4 | H4 | M1 | NULO | ✘ |
| VA-PW-32 | S1 | W4 | H5 | M4 | NULO | ✘ |
| VA-PW-33 | S1 | W4 | H6 | M4 | NULO | ✘ |
| VA-PW-34 | S1 | W4 | H7 | M4 | NULO | ✘ |
| VA-PW-35 | S1 | W4 | H8 | M4 | NULO | ✘ |
| VA-PW-36 | S1 | W4 | H9 | M4 | NULO | ✘ |
| VA-PW-37 | S1 | W5 | H1 | M1 | NULO ⚠ PX-1 | = VA-EU-09 |
| VA-PW-38 | S2 | W5 | H2 | M2 | NULO | ✘ |
| VA-PW-39 | S1 | W5 | H3 | M3 | NULO | ✘ |
| VA-PW-40 | S1 | W5 | H4 | M4 | NULO | ✘ |
| VA-PW-41 | S1 | W5 | H5 | M1 | NULO ⚠ PX-1 y PX-8 | ✘ |
| VA-PW-42 | S1 | W5 | H6 | M1 | NULO | ✘ |
| VA-PW-43 | S1 | W5 | H7 | M1 | NULO | ✘ |
| VA-PW-44 | S1 | W5 | H8 | M1 | NULO ⚠ PX-1 | ✘ |
| VA-PW-45 | S1 | W5 | H9 | M1 | NULO | ✘ |
| VA-PW-46 | S1 | W6 | H1 | M1 | NULO ⚠ PX-1 | = VA-EU-10 |
| VA-PW-47 | S2 | W6 | H2 | M2 | NULO | ✘ |
| VA-PW-48 | S1 | W6 | H3 | M3 | NULO | ✘ |
| VA-PW-49 | S1 | W6 | H4 | M4 | NULO | ✘ |
| VA-PW-50 | S1 | W6 | H5 | M1 | NULO ⚠ PX-1 y PX-8 | ✘ |
| VA-PW-51 | S1 | W6 | H6 | M1 | NULO | ✘ |
| VA-PW-52 | S1 | W6 | H7 | M1 | NULO | ✘ |
| VA-PW-53 | S1 | W6 | H8 | M1 | NULO ⚠ PX-1 | ✘ |
| VA-PW-54 | S1 | W6 | H9 | M1 | NULO | ✘ |
| VA-PW-55 | S1 | W7 | H1 | M1 | DATOS | ✘ |
| VA-PW-56 | S2 | W7 | H2 | M2 | NULO | ✘ |
| VA-PW-57 | S1 | W7 | H3 | M3 | NULO | ✘ |
| VA-PW-58 | S1 | W7 | H4 | M4 | NULO | ✘ |
| VA-PW-59 | S1 | W7 | H5 | M1 | NULO ⚠ PX-8 | ✘ |
| VA-PW-60 | S1 | W7 | H6 | M1 | NULO | ✘ |
| VA-PW-61 | S1 | W7 | H7 | M1 | NULO | ✘ |
| VA-PW-62 | S1 | W7 | H8 | M1 | DATOS | ✘ |
| VA-PW-63 | S1 | W7 | H9 | M1 | NULO | ✘ |
| VA-PW-64 | S1 | W8 | H1 | M1 | DATOS | ✘ |
| VA-PW-65 | S2 | W8 | H2 | M2 | NULO | ✘ |
| VA-PW-66 | S1 | W8 | H3 | M3 | NULO | ✘ |
| VA-PW-67 | S1 | W8 | H4 | M4 | NULO | ✘ |
| VA-PW-68 | S1 | W8 | H5 | M1 | NULO ⚠ PX-8 | ✘ |
| VA-PW-69 | S1 | W8 | H6 | M1 | NULO | ✘ |
| VA-PW-70 | S1 | W8 | H7 | M1 | NULO | ✘ |
| VA-PW-71 | S1 | W8 | H8 | M1 | DATOS | ✘ |
| VA-PW-72 | S1 | W8 | H9 | M1 | NULO | ✘ |
| VA-PW-73 | S1 | W9 | H1 | M1 | NULO ⚠ PX-1 | = VA-EU-11 |
| VA-PW-74 | S2 | W9 | H2 | M2 | NULO | ✘ |
| VA-PW-75 | S1 | W9 | H3 | M3 | NULO | ✘ |
| VA-PW-76 | S1 | W9 | H4 | M4 | NULO | ✘ |
| VA-PW-77 | S1 | W9 | H5 | M1 | NULO ⚠ PX-1 y PX-8 | ✘ |
| VA-PW-78 | S1 | W9 | H6 | M1 | NULO | ✘ |
| VA-PW-79 | S1 | W9 | H7 | M1 | NULO | ✘ |
| VA-PW-80 | S1 | W9 | H8 | M1 | NULO ⚠ PX-1 | ✘ |
| VA-PW-81 | S1 | W9 | H9 | M1 | NULO | ✘ |


### 7.3 CA

Orden: C (5), V (2) y R (2). Salen **10 casos**, el mínimo, para **24 pares**. `EXITO+SIN_CONEXION` (V1 C1 R2) no sale en pairwise, porque sus tres pares ya están en otros casos; está en CA-EU-02.

| Id | V | C | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CA-PW-01 | V1 | C1 | R1 | EXITO+TABLA | = CA-EU-01 |
| CA-PW-02 | V2 | C1 | R2 | INCOMPLETOS | ✘ |
| CA-PW-03 | V1 | C2 | R2 | ERROR(servidor) | ✘ |
| CA-PW-04 | V2 | C2 | R1 | INCOMPLETOS | ✘ |
| CA-PW-05 | V1 | C3 | R1 | SIN_CONEXION | = CA-EU-04 |
| CA-PW-06 | V2 | C3 | R2 | INCOMPLETOS | ✘ |
| CA-PW-07 | V1 | C4 | R1 | SIN_CONEXION ⚠ PX-3 | = CA-EU-05 |
| CA-PW-08 | V2 | C4 | R2 | INCOMPLETOS | ✘ |
| CA-PW-09 | V1 | C5 | R1 | IAE | = CA-EU-06 |
| CA-PW-10 | V2 | C5 | R2 | INCOMPLETOS | ✘ |


### 7.4 MS

Orden: P (7), X (3) y D (3). Salen **22 casos** (el mínimo es 21) para **51 pares**, frente a 63. Al integrar el CdU27 se añadió P8; sus pares con X y con D se cubren con tres casos nuevos (MS-PW-23 a 25), por crecimiento vertical, como en IPO. En total, **25 casos** (el mínimo es 24) para **57 pares**, frente a 72.

| Id | P | X | D | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| MS-PW-01 | P1 | X1 | D1 | false | = MS-EU-01 |
| MS-PW-02 | P1 | X2 | D2 | false | ✘ |
| MS-PW-03 | P1 | X3 | D3 | false | ✘ |
| MS-PW-04 | P2 | X1 | D2 | false | = MS-EU-10 |
| MS-PW-05 | P2 | X2 | D1 | false | = MS-EU-08 |
| MS-PW-06 | P2 | X3 | D1 | true | = MS-EU-09 |
| MS-PW-07 | P3 | X1 | D3 | true | ✘ |
| MS-PW-08 | P3 | X2 | D1 | false | ✘ |
| MS-PW-09 | P3 | X3 | D2 | false | ✘ |
| MS-PW-10 | P4 | X1 | D1 | false | = MS-EU-04 |
| MS-PW-11 | P4 | X2 | D3 | false | ✘ |
| MS-PW-12 | P4 | X3 | D2 | false | ✘ |
| MS-PW-13 | P5 | X1 | D1 | true | = MS-EU-05 |
| MS-PW-14 | P5 | X2 | D2 | false | ✘ |
| MS-PW-15 | P5 | X3 | D3 | true | ✘ |
| MS-PW-16 | P6 | X1 | D1 | false | = MS-EU-06 |
| MS-PW-17 | P6 | X2 | D2 | false | ✘ |
| MS-PW-18 | P6 | X3 | D3 | true | ✘ |
| MS-PW-19 | P7 | X1 | D1 | false | = MS-EU-07 |
| MS-PW-20 | P7 | X2 | D2 | false | ✘ |
| MS-PW-21 | P7 | X3 | D3 | false | ✘ |
| MS-PW-22 | P2 | X1 | D3 | true | ✘ |
| MS-PW-23 | P8 | X1 | D1 | false | = MS-EU-12 |
| MS-PW-24 | P8 | X2 | D2 | false | ✘ |
| MS-PW-25 | P8 | X3 | D3 | false | ✘ |


### 7.5 Comprobación con PICT

En esta carpeta hay un modelo por unidad con más de dos variables: `CdU26-SR.pict.txt`, `CdU26-VA.pict.txt`, `CdU26-CA.pict.txt` y `CdU26-MS.pict.txt`. Con cada uno va una semilla con los casos de las tablas anteriores (`CdU26-SR.semilla.txt`, etc.).

- `pict CdU26-SR.pict.txt` genera un conjunto propio de PICT, para comparar el número de casos.
- `pict CdU26-SR.pict.txt /e:CdU26-SR.semilla.txt` parte de los 186 casos de la tabla. Si ya cubren todos los pares, PICT no tiene que añadir ninguno.

PICT puede dar otro número de casos, porque usa otro algoritmo; lo que hay que comparar es la cobertura de los pares. Los modelos no usan `~`, porque aquí también cuentan los pares de dos valores inválidos. **Pendiente:** al hacer este diseño PICT no estaba instalado, así que la cobertura la ha comprobado solo el programa auxiliar.

### 7.6 Unidades con dos variables

**SB · `buscarCitas`.** Precondición: el repositorio está como indica R. Postcondición: el repositorio no cambia.

| Id | Objetivo | T | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SB-PW-01 | id exacto; repositorio con citas | T1 | R1 | `[CITA-SOL-001]` | ✘ |
| SB-PW-02 | id exacto; repositorio vacío | T1 | R2 | `[]` | ✘ |
| SB-PW-03 | id exacto; repositorio falla | T1 | R3 | ISE | ✘ |
| SB-PW-04 | id con espacios; repositorio con citas | T2 | R1 | `[CITA-SOL-001]` | ✔ `ServicioReprogramacionCitasImplTest.buscaPorCodigoDeCita` |
| SB-PW-05 | id con espacios; repositorio vacío | T2 | R2 | `[]` | ✘ |
| SB-PW-06 | id con espacios; repositorio falla | T2 | R3 | ISE | ✘ |
| SB-PW-07 | DNI en mayúsculas; repositorio con citas | T3 | R1 | `[CITA-SOL-001, CITA-SOL-002]` | ◐ `ServicioReprogramacionCitasImplTest.buscaPorDniAunqueSeEscribaEnMinusculas` (solo cuenta las citas) |
| SB-PW-08 | DNI en mayúsculas; repositorio vacío | T3 | R2 | `[]` | ✘ |
| SB-PW-09 | DNI en mayúsculas; repositorio falla | T3 | R3 | ISE | ✘ |
| SB-PW-10 | DNI en minúsculas; repositorio con citas | T4 | R1 | `[CITA-SOL-001, CITA-SOL-002]` | ◐ `ServicioReprogramacionCitasImplTest.buscaPorDniAunqueSeEscribaEnMinusculas` (solo cuenta las citas) |
| SB-PW-11 | DNI en minúsculas; repositorio vacío | T4 | R2 | `[]` | ✘ |
| SB-PW-12 | DNI en minúsculas; repositorio falla | T4 | R3 | ISE | ✘ |
| SB-PW-13 | DNI sin citas; repositorio con citas | T5 | R1 | `[]` | ✔ `ServicioReprogramacionCitasImplTest.sinCoincidenciasOSinTextoDevuelveListaVacia` |
| SB-PW-14 | DNI sin citas; repositorio vacío | T5 | R2 | `[]` | ✘ |
| SB-PW-15 | DNI sin citas; repositorio falla | T5 | R3 | ISE | ✘ |
| SB-PW-16 | null; repositorio con citas | T6 | R1 | `[]` sin consultar el repositorio | ✔ `ServicioReprogramacionCitasImplTest.sinCoincidenciasOSinTextoDevuelveListaVacia` |
| SB-PW-17 | null; repositorio vacío | T6 | R2 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-18 | null; repositorio falla | T6 | R3 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-19 | vacío; repositorio con citas | T7 | R1 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-20 | vacío; repositorio vacío | T7 | R2 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-21 | vacío; repositorio falla | T7 | R3 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-22 | en blanco; repositorio con citas | T8 | R1 | `[]` sin consultar el repositorio | ✔ `ServicioReprogramacionCitasImplTest.sinCoincidenciasOSinTextoDevuelveListaVacia` |
| SB-PW-23 | en blanco; repositorio vacío | T8 | R2 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-24 | en blanco; repositorio falla | T8 | R3 | `[]` sin consultar el repositorio | ✘ |
| SB-PW-25 | ni id ni DNI; repositorio con citas | T9 | R1 | `[]` | ✘ |
| SB-PW-26 | ni id ni DNI; repositorio vacío | T9 | R2 | `[]` | ✘ |
| SB-PW-27 | ni id ni DNI; repositorio falla | T9 | R3 | ISE | ✘ |
| SB-PW-28 | carácter de control; repositorio con citas | T10 | R1 | `[]` | ✘ |
| SB-PW-29 | carácter de control; repositorio vacío | T10 | R2 | `[]` | ✘ |
| SB-PW-30 | carácter de control; repositorio falla | T10 | R3 | ISE | ✘ |


**SC · constructor de dos parámetros de `ServicioReprogramacionCitasImpl`**

| Id | Objetivo | citas | reloj | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SC-PW-01 | constructor de dos parámetros | repositorio | reloj | objeto que usa los dos | ✔ `ServicioReprogramacionCitasImplTest.reprogramaLaCitaYLaGuarda` |
| SC-PW-02 | constructor de dos parámetros | repositorio | null | `NullPointerException` | ✘ |
| SC-PW-03 | constructor de dos parámetros | null | reloj | `NullPointerException` | ✘ |
| SC-PW-04 | constructor de dos parámetros | null | null | `NullPointerException` | ✘ |

El constructor de un parámetro delega en este con el reloj del sistema (SC-EU-05 y SC-EU-06).

**MA · `CitaRepositorioEnMemoria.actualizar`.** Precondición: el repositorio tiene `CITA-1` con el historial H. Se actualiza `CITA-1` con la versión V (estado CONFIRMADA). Oráculo: el resto de campos de la cita son los de V.

| Id | Objetivo | H | V | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| MA-PW-01 | historial guardado H1, versión nueva V1 | H1 | V1 | guarda motivo null y contador 0 | ✘ |
| MA-PW-02 | historial guardado H1, versión nueva V2 | H1 | V2 | guarda motivo `Nuevo motivo` y contador 3 | ✘ |
| MA-PW-03 | historial guardado H1, versión nueva V3 | H1 | V3 | guarda motivo `Nuevo motivo` y contador 1 | ✘ |
| MA-PW-04 | historial guardado H1, versión nueva V4 | H1 | V4 | guarda motivo null y contador 5 | ✘ |
| MA-PW-05 | historial guardado H2, versión nueva V1 | H2 | V1 | guarda motivo `Cambio anterior` y contador 2 | ◐ `CitaRepositorioEnMemoriaCdU26Test.actualizarSinHistorialNoBorraElQueHabia` (historial con contador 1) |
| MA-PW-06 | historial guardado H2, versión nueva V2 | H2 | V2 | guarda motivo `Nuevo motivo` y contador 3 | ✘ |
| MA-PW-07 | historial guardado H2, versión nueva V3 | H2 | V3 | guarda motivo `Nuevo motivo` y contador 2 | ✘ |
| MA-PW-08 | historial guardado H2, versión nueva V4 | H2 | V4 | guarda motivo `Cambio anterior` y contador 5 | ✘ |


**CQ · `ControladorReprogramarCitaImpl.buscarCitas`**

| Id | Objetivo | Q | L | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CQ-PW-01 | texto; cliente: dos citas | Q1 | L1 | tabla con las dos citas | ✔ `ControladorReprogramarCitaImplTest.muestraLasCitasEncontradas` |
| CQ-PW-02 | texto; cliente: ninguna cita | Q1 | L2 | tabla vacía y SIN_RESULTADOS | ✔ `ControladorReprogramarCitaImplTest.busquedaSinResultadosVaciaLaTablaYAvisa` |
| CQ-PW-03 | texto; cliente: sin conexión | Q1 | L3 | SIN_CONEXION | ✔ `ControladorReprogramarCitaImplTest.sinConexionAlBuscarMuestraError` |
| CQ-PW-04 | texto; cliente: respuesta nula | Q1 | L4 | SIN_CONEXION ⚠ PX-3 | ✘ |
| CQ-PW-05 | null; cliente: dos citas | Q2 | L1 | BUSQUEDA_VACIA, sin llamar al cliente | ✔ `ControladorReprogramarCitaImplTest.busquedaVaciaNoLlamaAlServidor` |
| CQ-PW-06 | null; cliente: ninguna cita | Q2 | L2 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-07 | null; cliente: sin conexión | Q2 | L3 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-08 | null; cliente: respuesta nula | Q2 | L4 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-09 | vacío; cliente: dos citas | Q3 | L1 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-10 | vacío; cliente: ninguna cita | Q3 | L2 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-11 | vacío; cliente: sin conexión | Q3 | L3 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-12 | vacío; cliente: respuesta nula | Q3 | L4 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-13 | en blanco; cliente: dos citas | Q4 | L1 | BUSQUEDA_VACIA, sin llamar al cliente | ✔ `ControladorReprogramarCitaImplTest.busquedaVaciaNoLlamaAlServidor` |
| CQ-PW-14 | en blanco; cliente: ninguna cita | Q4 | L2 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-15 | en blanco; cliente: sin conexión | Q4 | L3 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |
| CQ-PW-16 | en blanco; cliente: respuesta nula | Q4 | L4 | BUSQUEDA_VACIA, sin llamar al cliente | ✘ |


**CC · constructor de `ControladorReprogramarCitaImpl`**

| Id | Objetivo | vista | cliente | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CC-PW-01 | constructor | vista | cliente | objeto que usa los dos | ✔ `ControladorReprogramarCitaImplTest.muestraLasCitasEncontradas` |
| CC-PW-02 | constructor | vista | null | `NullPointerException` | ✘ |
| CC-PW-03 | constructor | null | cliente | `NullPointerException` | ✘ |
| CC-PW-04 | constructor | null | null | `NullPointerException` | ✘ |


**CH · `ClienteReprogramacionCitasHttp.reprogramarCita`.** El servidor es un doble de `HttpClient`, como `HttpClientFalso` del CdU22. Oráculo de la petición: POST a `/citas/<id codificado>/reprogramacion`, con el cuerpo `{"nuevaFechaHora":"2026-11-20T12:00:00","motivo":...}`.

| Id | Objetivo | Y | H | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CH-PW-01 | datos normales; servidor: 200 correcto | Y1 | H1 | `(true, mensaje)` y petición correcta | ◐ `ClienteReprogramacionCitasHttpTest.enviaLaReprogramacionALaRutaDeLaCita` (con un servidor del JDK, no con un doble) |
| CH-PW-02 | datos normales; servidor: 400 rechazo | Y1 | H2 | `(false, mensaje)` | ✔ `ClienteReprogramacionCitasHttpTest.devuelveElRechazoDelServidor` |
| CH-PW-03 | datos normales; servidor: 500 sin JSON | Y1 | H3 | EC | ✘ |
| CH-PW-04 | datos normales; servidor: cuerpo `null` | Y1 | H4 | EC ⚠ PX-3 | ✘ |
| CH-PW-05 | datos normales; servidor: cuerpo mal formado | Y1 | H5 | EC | ✘ |
| CH-PW-06 | datos normales; servidor: sin conexión | Y1 | H6 | EC | ✔ `ClienteReprogramacionCitasHttpTest.servidorParadoEsErrorDeComunicacion` |
| CH-PW-07 | datos normales; servidor: hilo interrumpido | Y1 | H7 | EC e hilo marcado como interrumpido | ✘ |
| CH-PW-08 | id con caracteres especiales; servidor: 200 correcto | Y2 | H1 | `(true, mensaje)` y petición correcta | ◐ `ClienteReprogramacionCitasHttpTest.codificaCaracteresEspeciales` (solo la ruta) |
| CH-PW-09 | id con caracteres especiales; servidor: 400 rechazo | Y2 | H2 | `(false, mensaje)` | ✘ |
| CH-PW-10 | id con caracteres especiales; servidor: 500 sin JSON | Y2 | H3 | EC | ✘ |
| CH-PW-11 | id con caracteres especiales; servidor: cuerpo `null` | Y2 | H4 | EC ⚠ PX-3 | ✘ |
| CH-PW-12 | id con caracteres especiales; servidor: cuerpo mal formado | Y2 | H5 | EC | ✘ |
| CH-PW-13 | id con caracteres especiales; servidor: sin conexión | Y2 | H6 | EC | ✘ |
| CH-PW-14 | id con caracteres especiales; servidor: hilo interrumpido | Y2 | H7 | EC e hilo marcado como interrumpido | ✘ |
| CH-PW-15 | motivo con comillas y ñ; servidor: 200 correcto | Y3 | H1 | `(true, mensaje)` y petición correcta | ✘ |
| CH-PW-16 | motivo con comillas y ñ; servidor: 400 rechazo | Y3 | H2 | `(false, mensaje)` | ✘ |
| CH-PW-17 | motivo con comillas y ñ; servidor: 500 sin JSON | Y3 | H3 | EC | ✘ |
| CH-PW-18 | motivo con comillas y ñ; servidor: cuerpo `null` | Y3 | H4 | EC ⚠ PX-3 | ✘ |
| CH-PW-19 | motivo con comillas y ñ; servidor: cuerpo mal formado | Y3 | H5 | EC | ✘ |
| CH-PW-20 | motivo con comillas y ñ; servidor: sin conexión | Y3 | H6 | EC | ✘ |
| CH-PW-21 | motivo con comillas y ñ; servidor: hilo interrumpido | Y3 | H7 | EC e hilo marcado como interrumpido | ✘ |


**HB · `ClienteReprogramacionCitasHttp.buscarCitas`.** Oráculo de la petición: GET a `/citas/busqueda?texto=<texto codificado>` (`A%26B%20C` en B2).

| Id | Objetivo | B | L | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| HB-PW-01 | DNI; servidor: 200 con una cita y campos de más | B1 | L1 | lista con la cita y petición GET correcta | ✔ `ClienteReprogramacionCitasHttpTest.buscaCitasIgnorandoLosCamposQueNoUsa` |
| HB-PW-02 | DNI; servidor: 200 `[]` | B1 | L2 | lista vacía | ✘ |
| HB-PW-03 | DNI; servidor: 500 | B1 | L3 | EC | ✔ `ClienteReprogramacionCitasHttpTest.errorDelServidorAlBuscarEsErrorDeComunicacion` |
| HB-PW-04 | DNI; servidor: 200 `null` | B1 | L4 | EC ⚠ PX-3 | ✘ |
| HB-PW-05 | DNI; servidor: 200 mal formado | B1 | L5 | EC | ✘ |
| HB-PW-06 | DNI; servidor: sin conexión | B1 | L6 | EC | ✔ `ClienteReprogramacionCitasHttpTest.servidorParadoEsErrorDeComunicacion` |
| HB-PW-07 | DNI; servidor: hilo interrumpido | B1 | L7 | EC e hilo marcado como interrumpido | ✘ |
| HB-PW-08 | texto con & y espacio; servidor: 200 con una cita y campos de más | B2 | L1 | lista con la cita y petición GET correcta | ◐ `ClienteReprogramacionCitasHttpTest.codificaCaracteresEspeciales` (solo la ruta) |
| HB-PW-09 | texto con & y espacio; servidor: 200 `[]` | B2 | L2 | lista vacía | ✘ |
| HB-PW-10 | texto con & y espacio; servidor: 500 | B2 | L3 | EC | ✘ |
| HB-PW-11 | texto con & y espacio; servidor: 200 `null` | B2 | L4 | EC ⚠ PX-3 | ✘ |
| HB-PW-12 | texto con & y espacio; servidor: 200 mal formado | B2 | L5 | EC | ✘ |
| HB-PW-13 | texto con & y espacio; servidor: sin conexión | B2 | L6 | EC | ✘ |
| HB-PW-14 | texto con & y espacio; servidor: hilo interrumpido | B2 | L7 | EC e hilo marcado como interrumpido | ✘ |
| HB-PW-15 | vacío; servidor: 200 con una cita y campos de más | B3 | L1 | lista con la cita y petición GET correcta | ✘ |
| HB-PW-16 | vacío; servidor: 200 `[]` | B3 | L2 | lista vacía | ✘ |
| HB-PW-17 | vacío; servidor: 500 | B3 | L3 | EC | ✘ |
| HB-PW-18 | vacío; servidor: 200 `null` | B3 | L4 | EC ⚠ PX-3 | ✘ |
| HB-PW-19 | vacío; servidor: 200 mal formado | B3 | L5 | EC | ✘ |
| HB-PW-20 | vacío; servidor: sin conexión | B3 | L6 | EC | ✘ |
| HB-PW-21 | vacío; servidor: hilo interrumpido | B3 | L7 | EC e hilo marcado como interrumpido | ✘ |


**CU · constructores de `ClienteReprogramacionCitasHttp`.** Con U5 y U6 el objeto se crea; el fallo aparece al usarlo.

| Id | Objetivo | U | http | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CU-PW-01 | URL normal; http http | U1 | http | peticiones a `http://localhost:7070/citas/...` | ✘ |
| CU-PW-02 | URL normal; http null | U1 | null | `NullPointerException` | ✘ |
| CU-PW-03 | barra final; http http | U2 | http | peticiones a `http://localhost:7070/citas/...` | ◐ `ClienteReprogramacionCitasHttpTest.enviaLaReprogramacionALaRutaDeLaCita` (comprueba la ruta, no la URL completa) |
| CU-PW-04 | barra final; http null | U2 | null | `NullPointerException` | ✘ |
| CU-PW-05 | varias barras finales; http http | U3 | http | peticiones a `http://localhost:7070/citas/...` | ✘ |
| CU-PW-06 | varias barras finales; http null | U3 | null | `NullPointerException` | ✘ |
| CU-PW-07 | URL null; http http | U4 | http | `NullPointerException` | ✘ |
| CU-PW-08 | URL null; http null | U4 | null | `NullPointerException` | ✘ |
| CU-PW-09 | URL sin esquema; http http | U5 | http | EC al usarlo ⚠ PX-4 | ✘ |
| CU-PW-10 | URL sin esquema; http null | U5 | null | `NullPointerException` | ✘ |
| CU-PW-11 | URL vacía; http http | U6 | http | EC al usarlo ⚠ PX-4 | ✘ |
| CU-PW-12 | URL vacía; http null | U6 | null | `NullPointerException` | ✘ |


---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números de las decisiones son los del apartado 1.

### 8.1 SR (d1 a d8)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SR-DC-01 | Todas a false | I1 M2 F1 E1 N1 O1 | OK(1) | PC1 | = SR-EU-01 (✔) |
| SR-DC-02 | d1 true | I1 M4 F1 E1 N1 O1 | DI(motivo) | PC2 | = SR-EU-10 (✔) |
| SR-DC-03 | d2 true | I1 M1 F17 E1 N1 O1 | DI(nuevaFechaHora) | PC2 | = SR-EU-20 (✔) |
| SR-DC-04 | d3 true | I5 M1 F1 E1 N1 O1 | CNE | PC2 | = SR-EU-18 |
| SR-DC-05 | d4 true | I1 M1 F1 E3 N1 O1 | CNR | PC2 | = SR-EU-22 (✔) |
| SR-DC-06 | d5 true | I1 M1 F9 E1 N1 O1 | DI(futura) | PC2 | = SR-EU-24 (✔) |
| SR-DC-07 | d6 true | I1 M1 F5 E1 N1 O1 | DI(distinta) | PC2 | = SR-EU-27 (✔) |
| SR-DC-08 | d7 true | I1 M1 F10 E1 N1 O1 | FH | PC2 | = SR-EU-28 (✔) |
| SR-DC-09 | d8 true | I1 M1 F1 E1 N1 O2 | HO | PC2 | = SR-EU-32 (✔) |

| Decisión | true | false |
|---|---|---|
| d1 `valor == null \|\| valor.isBlank()` (`validarTexto`) | SR-DC-02 | SR-DC-01 |
| d2 `nuevaFechaHora == null` | SR-DC-03 | SR-DC-01 |
| d3 no hay cita | SR-DC-04 | SR-DC-01 |
| d4 estado fuera de la lista blanca | SR-DC-05 | SR-DC-01 |
| d5 no es posterior a ahora | SR-DC-06 | SR-DC-01 |
| d6 es la misma fecha | SR-DC-07 | SR-DC-01 |
| d7 fuera del horario | SR-DC-08 | SR-DC-01 |
| d8 hay solape | SR-DC-09 | SR-DC-01 |

Nueve casos es el mínimo: las ocho decisiones acaban en excepción, así que cada una necesita un caso, y hace falta uno que las deje todas a false.

### 8.2 Resto de unidades

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| SB-DC-01 | d9 true | T6 R1 | `[]` sin consultar el repositorio | = SB-PW-16 (✔) |
| SB-DC-02 | d9 false y d10 true | T1 R1 | `[CITA-SOL-001]` | = SB-PW-01 |
| SB-DC-03 | d10 false y d11 false | T3 R1 | `[CITA-SOL-001, CITA-SOL-002]` | = SB-PW-07 (◐) |
| SB-DC-04 | d11 true | T4 R1 | `[CITA-SOL-001, CITA-SOL-002]` | = SB-PW-10 (◐) |
| MS-DC-01 | d1 false, d2 true y d3 true | P2 X1 D1 | true | = MS-EU-02 (✔) |
| MS-DC-02 | d1 true | P2 X2 D1 | false | = MS-EU-08 (✔) |
| MS-DC-03 | d2 false | P7 X1 D1 | false | = MS-EU-07 (✔) |
| MS-DC-04 | d3 false | P4 X1 D1 | false | = MS-EU-04 (✔) |
| MS-DC-05 | d6 true: la cita está cancelada | P8 X1 D1 | false | = MS-EU-12 |
| MA-DC-01 | d4 true y d5 true | H2 V1 | guarda `Cambio anterior` y 2 | = MA-PW-05 (◐) |
| MA-DC-02 | d5 false | H2 V2 | guarda `Nuevo motivo` y 3 | = MA-PW-06 |
| MA-DC-03 | d4 false | se actualiza una cita que no está | el repositorio no cambia | = MA-EU-09 |
| CA-DC-01 | d3 true | V2 C1 R1 | INCOMPLETOS | = CA-EU-07 (✔) |
| CA-DC-02 | d3 false y d4 true | V1 C1 R1 | EXITO+TABLA | = CA-EU-01 (✔) |
| CA-DC-03 | d4 false | V1 C2 R1 | ERROR(servidor) | = CA-EU-03 (✔) |
| CQ-DC-01 | d1 true | Q2 L1 | BUSQUEDA_VACIA | = CQ-PW-05 (✔) |
| CQ-DC-02 | d1 false y d2 false | Q1 L1 | tabla con las dos citas | = CQ-PW-01 (✔) |
| CQ-DC-03 | d2 true | Q1 L2 | tabla vacía y SIN_RESULTADOS | = CQ-PW-02 (✔) |
| HB-DC-01 | d1 true | B1 L3 | EC | = HB-PW-03 (✔) |
| HB-DC-02 | d1 false | B1 L1 | lista con la cita | = HB-PW-01 (✔) |
| VA-DC-01 | d1 true | S2 W1 H1 M1 | NULO | = VA-EU-06 (✔) |
| VA-DC-02 | d1 false y d2 false | S1 W1 H8 M2 | DATOS | = VA-EU-01 (✔) |
| VA-DC-03 | d2 true | S1 W2 H1 M1 | DATOS | = VA-EU-02 (◐) |
| CT-DC-01 | d3 «fecha null» true | null | cadena vacía | = CT-EU-01 |
| CT-DC-02 | d3 false | 01/12/2026 | `01/12/2026` | = CT-EU-02 |
| CF-DC-01 | d4 true | null | null | = CF-EU-01 |
| CF-DC-02 | d4 false | `01/12/2026` | 01/12/2026 | = CF-EU-04 |

Las precondiciones y postcondiciones son las del caso al que remite cada fila. En W1 la fecha se elige en el selector: en una ventana que no se ha mostrado, el editor no recibe el texto, así que d2 es false y se usa el valor del selector. CI, QS, QG, QA, QL, CR, CB, CH, VT, VM, VB y los constructores no tienen `if`. Sus caminos de excepción se cubren como salidas en el apartado 4.

---

## 9. MC/DC

Hay ocho decisiones con más de una condición. Para `n` condiciones bastan `n + 1` casos. Java evalúa en cortocircuito: en `A || B`, si A es true, B no se evalúa; en `A && B`, si A es false, B no se evalúa. En esas filas se pone «–».

### 9.1 SR · d1, `valor == null || valor.isBlank()` (con el motivo)

| Fila | A (null) | B (en blanco) | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SR-MC-01 |
| 2 | false | true | true | B | SR-MC-02 |
| 3 | false | false | false | A y B | SR-MC-03 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 2 y 3.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SR-MC-01 | Domina A | I1 M4 F1 E1 N1 O1 | DI(motivo) | PC2 | = SR-EU-10 (✔) |
| SR-MC-02 | Domina B | I1 M6 F1 E1 N1 O1 | DI(motivo) | PC2 | = SR-EU-12 (✔) |
| SR-MC-03 | Dominan A y B | I1 M2 F1 E1 N1 O1 | OK(1) | PC1 | = SR-EU-01 (✔) |

### 9.2 SR · d7, `inicio < apertura || fin > cierre`

| Fila | A (antes de la apertura) | B (acaba después del cierre) | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SR-MC-04 |
| 2 | false | true | true | B | SR-MC-05 |
| 3 | false | false | false | A y B | SR-MC-06 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SR-MC-04 | Domina A | I1 M1 F10 E1 N1 O1 | FH | PC2 | = SR-EU-28 (✔) |
| SR-MC-05 | Domina B | I1 M1 F15 E1 N1 O1 | FH | PC2 | = SR-EU-29 (✔) |
| SR-MC-06 | Dominan A y B | I1 M1 F14 E1 N1 O1 | OK(1) | PC1 | = SR-EU-09 (◐) |

### 9.3 SB · d9, `texto == null || texto.isBlank()`

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SB-MC-01 | (true, –): domina A | T6 R1 | `[]` | = SB-PW-16 (✔) |
| SB-MC-02 | (false, true): domina B | T8 R1 | `[]` | = SB-PW-22 (✔) |
| SB-MC-03 | (false, false): dominan A y B | T1 R1 | `[CITA-SOL-001]` | = SB-PW-01 |

### 9.4 MS · d3, `fechaHora < inicio + duracion && fechaHora + duracion > inicio`

| Fila | A (empieza antes de que acabe) | B (acaba después de que empiece) | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | MS-MC-01 |
| 2 | false | – | false | A | MS-MC-02 |
| 3 | true | false | false | B | MS-MC-03 |

A se demuestra comparando las filas 1 y 2; B, comparando las filas 1 y 3.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| MS-MC-01 | Dominan A y B | P2 X1 D1 | true | = MS-EU-02 (✔) |
| MS-MC-02 | Domina A | P4 X1 D1 | false | = MS-EU-04 (✔) |
| MS-MC-03 | Domina B | P6 X1 D1 | false | = MS-EU-06 (✔) |

### 9.5 CQ · d1, `texto == null || texto.isBlank()`

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CQ-MC-01 | (true, –): domina A | Q2 L1 | BUSQUEDA_VACIA | = CQ-PW-05 (✔) |
| CQ-MC-02 | (false, true): domina B | Q4 L1 | BUSQUEDA_VACIA | = CQ-PW-13 (✔) |
| CQ-MC-03 | (false, false): dominan A y B | Q1 L1 | tabla con las dos citas | = CQ-PW-01 (✔) |

### 9.6 VA · d1, `cita == null || fecha == null || motivo.isEmpty()`

| Fila | A (sin cita) | B (sin fecha) | C (sin motivo) | Resultado | Condición dominante | Caso |
|---|---|---|---|---|---|---|
| 1 | true | – | – | true | A | VA-MC-01 |
| 2 | false | true | – | true | B | VA-MC-02 |
| 3 | false | false | true | true | C | VA-MC-03 |
| 4 | false | false | false | false | A, B y C | VA-MC-04 |

Cada condición se demuestra comparando su fila con la 4.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VA-MC-01 | Domina A | S2 W1 H1 M1 | NULO | = VA-EU-06 (✔) |
| VA-MC-02 | Domina B | S1 W3 H1 M1 | NULO | = VA-EU-07 (✔) |
| VA-MC-03 | Domina C | S1 W1 H1 M3 | NULO | = VA-EU-16 |
| VA-MC-04 | Dominan A, B y C | S1 W1 H8 M2 | DATOS | = VA-EU-01 (✔) |

### 9.7 VA · d2, `texto != null && !texto.isBlank()` (en `fechaEscrita`)

La fila de A false no es posible: el texto del editor nunca es null (apartado 2). Con A siempre true, la decisión depende solo de B, y la cobertura de decisiones (VA-DC-02 y VA-DC-03) ya demuestra B.

| Fila | A (no es null) | B (no está en blanco) | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | B | VA-MC-05 |
| 2 | true | false | false | B | VA-MC-06 |
| 3 | false | – | false | A | sin caso posible |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VA-MC-05 | Fecha escrita a mano | S1 W2 H1 M1 | DATOS | = VA-EU-02 (◐) |
| VA-MC-06 | Fecha del selector | S1 W1 H8 M2 | DATOS | = VA-EU-01 (✔) |

### 9.8 CF · d4, `texto == null || texto.isBlank()`

| Fila | A | B | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | CF-MC-01 |
| 2 | false | true | true | B | CF-MC-02 |
| 3 | false | false | false | A y B | CF-MC-03 |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CF-MC-01 | Domina A | null | null | = CF-EU-01 |
| CF-MC-02 | Domina B | tres espacios | null | = CF-EU-03 |
| CF-MC-03 | Dominan A y B | `01/12/2026` | 01/12/2026 | = CF-EU-04 |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SR | 77.760 | 36 | 186 | 9 | 6 (2 decisiones) |
| SB | 30 (21 posibles) | 10 | 30 | 4 | 3 |
| SC | 4, más el constructor de uno | 5 | 4 | — | — |
| CI | 4 | 4 | — | — | — |
| MS | 72 | 12 | 25 | 5 | 3 |
| MA | 8, más una cita que no está | 5 | 8 | 3 | — |
| QS / QG / QA / QL | 5 / 3 / 3 / 2 | 5 / 3 / 3 / 2 | — | — | — |
| CR / CB / CK | 8 / 2 / 2 | 8 / 2 / 2 | — | — | — |
| CA | 20 | 7 | 10 | 3 | — |
| CQ | 16 (7 posibles) | 7 | 16 | 3 | 3 |
| CC | 4 | 3 | 4 | — | — |
| CH / HB / CU | 21 / 21 / 12 | 9 / 9 / 7 | 21 / 21 / 12 | — / 2 / — | — |
| VA | 648 | 17 | 81 | 3 | 6 (2 decisiones) |
| VT / VM / VB | 3 / 3 / 3 | 3 / 3 / 3 | — | — | — |
| CF / CT | 7 / 2 | 7 / 2 | — | 2 / 2 | 3 / — |
| **Total** | | **174** | **418** | **36** | **24** |

En las unidades de dos variables, los casos each use son un subconjunto de los pairwise. El documento tiene **600 identificadores**:

| Situación | Casos |
|---|---|
| ✔ Ya cubiertos por los tests actuales | 68 |
| ◐ Cubiertos en parte | 13 |
| = Repiten las entradas de otro caso | 88 |
| ✘ Sin cubrir | 431 |
| **Por implementar (◐ y ✘)** | **444** (431 en la fase 2, los 9 de CF y CT, añadidos tras corregir PX-1, y 4 al integrar el CdU27) |

Hay 66 casos marcados con ⚠ sin contar los repetidos: 58 del diseño, 7 de PX-8, que apareció al ejecutar, y CF-EU-07.

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos. Solo queda por probar lo excluido en el apartado 2.
- **Pairwise:** todos los pares posibles. En SR son 920 pares en 186 casos, frente a 77.760 del producto cartesiano; en VA, 197 pares en 81 casos, frente a 648.
- **Decisiones:** las 26 decisiones de las unidades incluidas dan true y false, con 36 casos (8 decisiones en SR, 3 en SB, 4 en MS, 2 en MA, 2 en CA, 2 en CQ, 1 en HB, 2 en VA y 1 en CF y otra en CT).
- **MC/DC:** las 8 decisiones compuestas, con `n + 1` casos cada una, salvo la fila imposible de 9.7. En las decisiones de una sola condición, la cobertura de decisiones ya equivale a MC/DC.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Orden de validación fijado.** El enunciado del CdU26 fija el orden de las comprobaciones, así que, a diferencia del CdU22, el oráculo de pairwise con varios inválidos es exacto. A cambio, pairwise detecta mal los fallos de validación: de los 186 casos de SR solo 6 llegan a reprogramar, porque casi todos tienen algún valor inválido que se comprueba antes. Por eso each use prueba cada valor inválido solo.
- **Reloj inyectado.** Permite fijar «ahora» en H y probar H − 1 min, H y H + 1 min sin depender del día en que se ejecute.
- **Constantes en `Cita` (D-011).** Los límites del horario y del solape salen de `Cita.DURACION`, `HORA_APERTURA` y `HORA_CIERRE`. Si el CdU33 los cambia, cambian los valores de F10 a F16 y de O3 a O6, no los casos.
- **Lista blanca de estados.** Al hacer el diseño `EstadoCita` aún no tenía estados no reprogramables, así que E3 y E4 se simularon con un doble del enumerado (SU-6). Desde la integración de `develop` ya tiene CANCELADA y REALIZADA.
- **`trim()` e `isBlank()`.** No consideran espacio lo mismo: `trim()` quita también los caracteres de control. De ahí sale PX-2, igual que PF-2 en el CdU22 y PX-2 en el CdU13.
- **Validación repartida.** La fecha se interpreta en la vista y se valida en el servidor. Las fechas imposibles (PX-1) solo se pueden detectar probando la vista.
- **Repositorio con dos implementaciones.** La de memoria y la de MySQL deben comportarse igual, pero la consulta SQL no se ejecuta en un test unitario. Por eso PX-6 se ha encontrado leyendo el código y no tiene caso.
- **Fallos de persistencia.** El servicio no los trata, los deja pasar (O8 a O10), y el controlador los convierte en mensaje (S7).

---

## 11. Suposiciones del equipo

El contrato (Javadoc de las interfaces), el enunciado del CdU26 y RF-18 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. **PX-7 está pendiente de decisión del equipo**: sus tests están desactivados con `@Disabled` y el código no se ha cambiado para él. PX-3 y PX-6 están aceptados y corregidos, y las SU, aceptadas. Las suposiciones SU no destapan un fallo: dejan escrito lo que se ha supuesto para poder escribir el oráculo.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| PX-3 (controlador) | Qué hace el controlador del cliente si recibe una respuesta nula | Muestra el error de conexión | El usuario debe saber que la reprogramación no se ha confirmado. Es lo que se acordó en el CdU22 (PF-5) y el CdU13 (PX-3). La parte del cliente HTTP sí la fija el contrato | Aceptado y corregido |
| PX-6 | Qué significa `idCitaExcluida` null en `existeSolapamiento` | No se excluye ninguna cita | Es lo que hace el repositorio en memoria, y dos implementaciones de la misma interfaz deben comportarse igual. Hoy el servicio nunca pasa null, pero el CdU25 podría usar el método | Aceptado y corregido (sin caso unitario) |
| PX-7 | La longitud máxima del motivo | Más de 65.535 caracteres se rechaza con `DI(motivo)` | La columna es `TEXT` (65.535 bytes): si no se rechaza antes, el dato no cabe en la base de datos y el usuario solo ve un error genérico. Con caracteres de más de un byte el límite real es menor; se prueba con `a` | Pendiente |
| SU-1 | Si `reprogramar` recorta el id | No: con espacios alrededor da `CNE` | El id llega de la tabla, no lo escribe una persona. `buscarCitas` sí recorta porque su texto lo escribe el administrativo | Aceptada |
| SU-2 | Qué se muestra si la reprogramación sale bien y falla la nueva búsqueda | El éxito y después el error de conexión | La cita sí se ha reprogramado, y el usuario debe saber que la tabla puede no estar al día | Aceptada |
| SU-3 | En qué formato se escribe la fecha a mano | El del conversor del selector, que depende del idioma del sistema | Las fechas de W2 y W4 a W9 se escriben en ese formato. Para que los tests no dependan del equipo, se fijará el idioma en la fase 2 | Aceptada |
| SU-4 | Duración de la cita y horario | 30 minutos; de 08:00 a 20:00 | D-011. Cambiarán con el CdU33 | Acordada |
| SU-5 | Si `actualizar` puede bajar el contador | No: se guarda el mayor (MA-PW-07) | `actualizar` no puede borrar el historial, porque el CdU2 confirma con una cita sin historial | Aceptada |
| SU-6 | Qué estados no se pueden reprogramar | Cualquiera fuera de ASIGNADA y CONFIRMADA | D-012. Al hacer el diseño `EstadoCita` no tenía CANCELADA ni REALIZADA; desde la integración de `develop` las tiene (CdU27 y CdU20), y las dos quedan fuera de la lista blanca. E3 y E4 siguen simulándose con un doble del enumerado: así representan cualquier estado fuera de la lista, también los que se añadan | Acordada |
| SU-7 | En qué orden se registran las rutas | `RutasReprogramacionCitas` se registra en `Servidor` **antes** que `RutasRealizacionPrueba` | El CdU20 registra `GET /citas/{idCita}`, que también encaja con `GET /citas/busqueda`, y Javalin usa la primera ruta registrada que encaja. Con el orden contrario, la búsqueda del CdU26 responde 404 («No existe la cita indicada»). Se comprobó arrancando el servidor con los dos órdenes. No lo cubre ningún test unitario | Acordada |

---

## Anexo A. Posibles fallos

PX-1 a PX-7 se encontraron leyendo el código, antes de ejecutarlo; PX-8, al ejecutar los tests (fase 2). El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | `31/02/2027`, `29/02/2027` o `31/04/2027` se aceptan cambiando el día al último del mes, porque el selector usa el conversor por defecto | `obtenerDatos` devuelve null | `VistaReprogramarCita`: «null si están incompletos o mal escritos» | VA-EU-09 a 11, los VA-PW marcados y CF-EU-07 |
| PX-2 | Un motivo con solo caracteres de control pasa la validación (`isBlank`) y se guarda vacío (`trim`) | `DI(motivo)` | `ServicioReprogramacionCitas`: «si falta algún dato» | SR-EU-13 y los SR-PW marcados |
| PX-3 | Si el servidor responde `null`, el cliente HTTP devuelve null (`reprogramarCita`) o lanza `NullPointerException` (`buscarCitas`), y el controlador lanza `NullPointerException` | El cliente HTTP lanza `ErrorComunicacionException` y el controlador muestra el error de conexión | `ClienteReprogramacionCitas` devuelve una respuesta o lanza `ErrorComunicacionException`; la parte del controlador es una suposición (apartado 11) | CH-PW-04, 11 y 18; HB-PW-04, 11 y 18; CA-EU-05; CQ-PW-04 |
| PX-4 | Con una URL sin `http://` o vacía, la petición lanza `IllegalArgumentException`, que el controlador no captura | `ErrorComunicacionException` | `ClienteReprogramacionCitas`: «si no se puede contactar con el servidor» | CU-PW-09 y CU-PW-11 |
| PX-5 | Con la fecha mayor representable, `inicio + DURACION` lanza `DateTimeException`, que ni el servicio ni el controlador capturan | `FH` | `ServicioReprogramacionCitas`: «`FueraDeHorarioException` si la cita no cabe entera en el horario del servicio»; a las 23:59 no cabe | SR-EU-31 y los SR-PW marcados |
| PX-6 | En MySQL, con `idCitaExcluida` null, `id <> NULL` no es cierto para ninguna fila, así que nunca hay solape; en memoria sí lo hay | No se excluye ninguna cita (apartado 11) | Suposición pendiente | **Sin caso**: necesita una base de datos real (apartado 2) |
| PX-7 | Se acepta un motivo que no cabe en la columna `TEXT` | `DI(motivo)` | Suposición pendiente (apartado 11) | SR-EU-14 y los SR-PW marcados |
| PX-8 | La hora `24:00` se acepta y se convierte en las 00:00 **del mismo día**: el patrón `H:mm` usa el resolvedor `SMART`, que admite 24:00 como medianoche y descarta el día de más | `obtenerDatos` devuelve null | `VistaReprogramarCita`: «null si están incompletos o mal escritos»; `24:00` no es una hora de `H:mm`, y además la cita acabaría un día antes de lo escrito | VA-EU-12, VA-PW-14, 59 y 68; con PX-1, VA-PW-41, 50 y 77 |

PX-1 a PX-4 son los mismos fallos que PF-1, PF-2, PF-5 y PF-7 del CdU22 (y PX-1 a PX-4 del CdU13), en las clases nuevas del CdU26. PX-8 no se encontró leyendo el código, sino en la primera ejecución (anexo C): H5 se había diseñado como un valor inválido más.

## Anexo B. Implementación (fase 2)

- Los casos ✔ no se implementan. Los ✘ y los ◐ están en clases nuevas terminadas en `CdU26Test`, en el mismo paquete que la clase probada; los ◐, con el oráculo completo. Los tests anteriores no se han tocado. Los «= ID» se implementan una sola vez, y el caso que los implementa lo indica en su nombre (por ejemplo, `SR-EU-18 = SR-DC-04`).
- Los casos se agrupan con `@Nested` como en el CdU22: `EachUse` y `Pairwise`. No hay grupos `Decisiones`, `McDc` ni `PosiblesFallos`, porque todos sus casos repiten entradas de each use o de pairwise (apartados 8 y 9), como en el CdU13. Los ⚠ van en métodos aparte (`posibleFalloPx...`), uno por cada PX. Cada test lleva en `@DisplayName` el id de su caso.
- Los pairwise de SR y VA se leen con `@CsvFileSource` de `src/test/resources/cdu26/`, generados a partir de las tablas del apartado 7: `sr-pairwise.csv` (138 casos), `sr-pairwise-px2.csv` (20), `sr-pairwise-px5.csv` (1), `sr-pairwise-px7.csv` (18), `va-pairwise.csv` (66), `va-pairwise-px1.csv` (3) y `va-pairwise-px8.csv` (6). Los de las demás unidades van en `@CsvSource`.
- Los de PX-7 llevan `@Disabled("PX-7: pendiente de decisión del equipo, ver apartado de suposiciones")`.
- Clases del servidor: `ServicioReprogramacionCitasImplCdU26Test` (SR, SB y SC), `CitaCdU26Test` (CI), `CitaRepositorioEnMemoriaDisenoCdU26Test` (MS y MA), `CitaRepositorioMySqlDisenoCdU26Test` (QS, QG, QA y QL) y `ControladorReprogramacionCitasCdU26Test` (CR, CB y CK). Auxiliar: `CasoReprogramacion`, que traduce los códigos del apartado 4.1. Las dos de los repositorios llevan `Diseno` en el nombre porque `CitaRepositorioEnMemoriaCdU26Test` y `CitaRepositorioMySqlCdU26Test` ya existían.
- Clases del cliente: `ControladorReprogramarCitaImplCdU26Test` (CA, CQ y CC), `ClienteReprogramacionCitasHttpCdU26Test` (CH, HB y CU) y `VentanaReprogramarCitaCdU26Test` (VA, VT, VM, CF y CT). Auxiliar: `HttpClientFalso`, copia del del CdU22 que acepta también peticiones sin cuerpo (GET).
- Dobles: repositorios en memoria que fallan cuando se les indica (O8 a O10 y R3); Mockito para JDBC y para los estados fuera de la lista blanca (E3 y E4); `HttpClientFalso` para el servidor; vista y cliente hechos a mano para el controlador del cliente; servicio hecho a mano para el controlador del servidor.
- La ventana fija el idioma es-ES mientras duran sus tests (SU-3), y las fechas imposibles se escriben con el formato del conversor del selector. Sus tests se omiten donde no hay pantalla (`JavaFxEnTests`), así que su cobertura se mira en el informe local.

### JaCoCo en rutas con caracteres no ASCII

Como en el CdU22 y el CdU13, en la carpeta local, cuya ruta contiene `3º`, JaCoCo no mide nada. Los datos de cobertura son de una copia en una ruta sin `º`. El CdU26 no tiene una regla propia de JaCoCo que detenga el build.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

`mvn verify` termina en **BUILD FAILURE**: el servidor tiene fallos y el cliente no llega a ejecutarse. Para ver los dos módulos se repitió con `-Dmaven.test.failure.ignore=true`:

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 1.120 (867 anteriores y 253 nuevos) | 1.088 | 23 | 9 (7 anteriores y 2 de PX-7) |
| cliente | 853 (692 anteriores y 161 nuevos) | 830 | 23 (21 fallos y 2 errores) | 0 |
| **Total** | **1.973** (1.559 anteriores y **414** nuevos) | **1.918** | **46** | **9** |

Los 431 casos por implementar en la fase 2 (sin CF y CT, que se añadieron después) son 414 ejecuciones, porque los 18 casos pairwise de PX-7 están en un test parametrizado desactivado, que cuenta como uno. Los 46 que fallan son exactamente los casos ⚠ activos (65 menos los 19 de PX-7). No falla ningún otro caso, así que **se confirman todos los posibles fallos ejecutados**:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-1 | 6: VA-EU-09, 10 y 11; VA-PW-44, 53 y 80 | Leía `31/02/2027` y `29/02/2027` como el 28/02/2027, y `31/04/2027` como el 30/04/2027 |
| PX-2 | 21: SR-EU-13 y los 20 SR-PW de `sr-pairwise-px2.csv` | Aceptaba el motivo `\u0001`: reprogramaba con el motivo vacío o seguía a la siguiente comprobación |
| PX-3 | 8: CH-PW-04, 11 y 18; HB-PW-04, 11 y 18; CA-EU-05; CQ-PW-04 | Al reprogramar, el cliente HTTP devolvía null; al buscar, lanzaba `NullPointerException`. El controlador lanzaba `NullPointerException` |
| PX-4 | 2: CU-PW-09 y 11 | Lanzaba `IllegalArgumentException` |
| PX-5 | 2: SR-EU-31 y SR-PW-180 | Lanzaba `DateTimeException` |
| PX-8 | 7: VA-EU-12; VA-PW-14, 59 y 68; con PX-1, VA-PW-41, 50 y 77 | Devolvía la fecha a las 00:00 del mismo día |

PX-7 se ejecutó aparte, una vez, desactivando la condición de `@Disabled` (`-Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition`): fallaron sus 19 casos, porque se aceptaba el motivo de 65.536 caracteres. PX-6 no tiene caso (anexo A).

### JaCoCo (primera ejecución, copia sin `º`)

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioReprogramacionCitasImpl` (crítica) | 48/48 (100 %) | 26/26 (100 %) |
| servidor | `ControladorReprogramacionCitas` | 12/12 (100 %) | sin ramas |
| servidor | `RutasReprogramacionCitas` (excluida; la cubre `RutasReprogramacionCitasTest`) | 22/22 (100 %) | 4/4 (100 %) |
| servidor | `Cita` | 7/7 (100 %) | sin ramas |
| servidor | `CitaRepositorioEnMemoria` | 28/28 (100 %) | 13/14 (93 %) |
| servidor | `CitaRepositorioMySql`: `existeSolapamiento`, `guardar`, `actualizar` y `convertirCita` | 100 % | 100 % |
| servidor | `CitaRepositorioMySql` (clase entera) | 81/108 (75 %) | 10/26 (38 %) |
| cliente | `ControladorReprogramarCitaImpl` | 31/31 (100 %) | 10/10 (100 %) |
| cliente | `ClienteReprogramacionCitasHttp` | 41/41 (100 %) | 2/2 (100 %) |
| cliente | `VentanaReprogramarCita` | 70/79 (89 %) | 11/12 (92 %) |
| ambos | records y excepciones del CdU26 | 100 % | sin ramas |

Lo que falta está excluido en el apartado 2:
- **`CitaRepositorioEnMemoria`:** la rama sin cubrir es de `existeCitaEn` (CdU25).
- **`CitaRepositorioMySql`:** faltan el constructor sin parámetros, las variables de entorno, `existeCitaEn` y las ramas que genera el compilador en los `try-with-resources` de las búsquedas del CdU25 y el CU1.
- **`VentanaReprogramarCita`:** faltan los diálogos (9 líneas) y la rama `texto != null` false de `fechaEscrita`, que es la fila imposible de 9.7. La rama `texto` en blanco sí se ejecuta, así que se confirma que con W1 se usa el valor del selector (apartado 8.2).

Módulo completo, con el código de todos los casos de uso: servidor, 84,1 % de LINE y 74,1 % de BRANCH; cliente, 75,1 % y 82,9 %. Las reglas del `pom.xml` se cumplen.

### Fallos corregidos

Las entradas y los oráculos de los tests no se han cambiado.

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PX-1 | Incumple el contrato de `VistaReprogramarCita` | `VentanaReprogramarCita` usa un `ConversorFecha` propio con el formato `dd/MM/yyyy` y `ResolverStyle.STRICT`, como `VentanaAltaPaciente` y `VentanaSolicitarSeguimiento`. Como así `yyyy` necesita una era, se fija la actual. Además, el formato ya no depende del idioma del sistema | Los 6 de PX-1 y, con PX-8, VA-PW-41, 50 y 77 |
| PX-2 | Incumple el contrato de `ServicioReprogramacionCitas` | En `ServicioReprogramacionCitasImpl.validarTexto`, `valor.isBlank()` pasa a `valor.trim().isBlank()`: se valida el mismo texto que se guarda | Los 21 de PX-2 |
| PX-3 | La parte del cliente HTTP incumple el contrato de `ClienteReprogramacionCitas`; la del controlador es la suposición aceptada del apartado 11 | `ClienteReprogramacionCitasHttp` lanza `ErrorComunicacionException` si el cuerpo leído es null, al reprogramar y al buscar. `ControladorReprogramarCitaImpl` trata una respuesta null del cliente como un error de conexión, también en la nueva búsqueda tras el éxito | Los 8 de PX-3 |
| PX-4 | Incumple el contrato de `ClienteReprogramacionCitas` | `ClienteReprogramacionCitasHttp` construye la petición dentro del `try` y convierte también `IllegalArgumentException` en `ErrorComunicacionException` | CU-PW-09 y CU-PW-11 |
| PX-5 | Incumple el contrato de `ServicioReprogramacionCitas` | `validarHorario` ya no suma la duración a la fecha: comprueba que la hora esté entre `HORA_APERTURA` y `HORA_CIERRE − DURACION` | SR-EU-31 y SR-PW-180 |
| PX-6 | Suposición aceptada (apartado 11) | En `CitaRepositorioMySql.existeSolapamiento`, `id <> ?` pasa a `NOT (id <=> ?)`, la igualdad de MySQL que admite null | Sin caso unitario (anexo A) |
| PX-8 | Incumple el contrato de `VistaReprogramarCita` | El formato de la hora usa `ResolverStyle.STRICT`, que no admite la hora 24 | Los 7 de PX-8 |

### Fallos sin corregir: tests desactivados

Llevan `@Disabled("PX-7: pendiente de decisión del equipo, ver apartado de suposiciones")` y no se ha cambiado el código para ellos.

| Código | Casos desactivados | Por qué |
|---|---|---|
| PX-7 | SR-EU-14 y los 18 SR-PW de `sr-pairwise-px7.csv` | El contrato no fija la longitud máxima del motivo |

Son 19 casos en 2 métodos. Surefire cuenta 2 omitidos porque un test parametrizado desactivado cuenta como uno.

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| SR | d1 pasa a `valor == null \|\| valor.trim().isBlank()` | SR-DC-02 | SR-DC-01 |
| SR | d7 pasa a `hora < HORA_APERTURA \|\| hora > HORA_CIERRE − DURACION` | SR-DC-08 | SR-DC-01 |
| CH / HB | nueva: el cuerpo leído es null | CH-PW-04 / HB-PW-04 | CH-PW-01 / HB-PW-02 |
| CA | nueva: el cliente devuelve null al reprogramar | CA-EU-05 | CA-EU-01 |
| CQ y CA | nueva: el cliente devuelve null al buscar | CQ-PW-04 | CQ-PW-01 |
| CT y CF | nuevas en `ConversorFecha`: d3 `fecha == null` y d4 `texto == null \|\| texto.isBlank()` | CT-DC-01 y CF-DC-01 | CT-DC-02 y CF-DC-02 |

En d1 y d7 los casos de MC/DC de 9.1 y 9.2 siguen valiendo, con las mismas filas de la tabla de verdad. Las decisiones nuevas de CH, HB, CA y CQ tienen una sola condición, así que no necesitan MC/DC.

`fechaEscrita` solo llama a `fromString` con texto, y en una ventana que no se ha mostrado el selector no llama a `toString(null)`, así que esas decisiones no se pueden poner a true a través de VA. Por eso se añadieron las unidades CF y CT, como en el CdU22 (apartados 2 a 10): 9 casos each use, con su cobertura de decisiones y el MC/DC de d4 (9.8). Además se quitó el `catch` de `fechaEscrita`, que había quedado inalcanzable porque el conversor ya no lanza excepciones.

### Surefire (segunda ejecución)

`mvn verify` termina en **BUILD SUCCESS**, sin ignorar fallos de test.

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 1.120 (867 anteriores y 253 nuevos) | 1.111 | 0 | 9 (7 anteriores y 2 de PX-7) |
| cliente | 862 (692 anteriores y 170 nuevos) | 862 | 0 | 0 |
| **Total** | **1.982** (1.559 anteriores y **423** nuevos) | **1.973** | **0** | **9** |

«Ejecutados» incluye los omitidos, como en Surefire. Los 423 nuevos son los 414 de la primera ejecución y los 9 de CF y CT.

| Clase nueva | Ejecutados | Fallan | Omitidos |
|---|---|---|---|
| `ServicioReprogramacionCitasImplCdU26Test` | 210 | 0 | 2 (PX-7) |
| `CitaCdU26Test` | 3 | 0 | 0 |
| `CitaRepositorioEnMemoriaDisenoCdU26Test` | 29 | 0 | 0 |
| `CitaRepositorioMySqlDisenoCdU26Test` | 6 | 0 | 0 |
| `ControladorReprogramacionCitasCdU26Test` | 5 | 0 | 0 |
| `ControladorReprogramarCitaImplCdU26Test` | 23 | 0 | 0 |
| `ClienteReprogramacionCitasHttpCdU26Test` | 49 | 0 | 0 |
| `VentanaReprogramarCitaCdU26Test` | 98 | 0 | 0 |

### JaCoCo (segunda ejecución, copia sin `º`)

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioReprogramacionCitasImpl` (crítica) | 47/47 (100 %) | 26/26 (100 %) |
| servidor | `ControladorReprogramacionCitas` | 12/12 (100 %) | sin ramas |
| servidor | `RutasReprogramacionCitas` (excluida; la cubre `RutasReprogramacionCitasTest`) | 22/22 (100 %) | 4/4 (100 %) |
| servidor | `Cita` | 7/7 (100 %) | sin ramas |
| servidor | `CitaRepositorioEnMemoria` | 28/28 (100 %) | 13/14 (93 %) |
| servidor | `CitaRepositorioMySql`: `existeSolapamiento`, `guardar`, `actualizar` y `convertirCita` | 100 % | 100 % |
| servidor | `CitaRepositorioMySql` (clase entera) | 81/108 (75 %) | 10/26 (38 %) |
| cliente | `ControladorReprogramarCitaImpl` | 38/38 (100 %) | 14/14 (100 %) |
| cliente | `ClienteReprogramacionCitasHttp` | 45/45 (100 %) | 4/4 (100 %) |
| cliente | `VentanaReprogramarCita` | 76/85 (89 %) | 11/12 (92 %) |
| cliente | `VentanaReprogramarCita.ConversorFecha` | 6/6 (100 %) | 6/6 (100 %) |
| ambos | records y excepciones del CdU26 | 100 % | sin ramas |

Lo que falta en `CitaRepositorioEnMemoria` y `CitaRepositorioMySql` es lo mismo que en la primera ejecución. En `VentanaReprogramarCita` solo faltan los diálogos (9 líneas) y la rama `texto != null` false, que es la fila imposible de 9.7.

Módulo completo, con el código de todos los casos de uso: servidor, 84,1 % de LINE y 74,1 % de BRANCH; cliente, 75,4 % y 83,6 %. Las reglas del `pom.xml` se cumplen.

### Tras integrar `develop` (CdU20 y CdU27)

- `EstadoCita` tiene ya REALIZADA y CANCELADA, y las dos quedan fuera de la lista blanca (SU-6).
- `existeSolapamiento` no cuenta las citas CANCELADAS, en memoria y en MySQL, como `existeCitaEn` del CdU27. Se añadieron P8 (MS-EU-12, MS-PW-23 a 25 y MS-DC-05) y QS-EU-05.
- `registrarRealizacion` (CdU20) conserva el historial de reprogramaciones en el repositorio en memoria; el de MySQL solo cambia el estado.
- `RutasReprogramacionCitas` debe registrarse antes que `RutasRealizacionPrueba` (SU-7).

`mvn verify` termina en **BUILD SUCCESS**: servidor, 2.250 tests (16 omitidos); cliente, 1.664 (0 omitidos). Las cifras incluyen los casos de uso de `develop`.
