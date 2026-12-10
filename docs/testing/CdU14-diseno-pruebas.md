# CdU14 · Consultar estado de solicitudes y agenda: diseño de las pruebas

Requisito: RF-10, el sistema debe permitir a los médicos consultar el estado de sus solicitudes y de las agendas de realización disponibles. Actor: médico. Prioridad 3, iteración 4.
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 2) y resultados de la ejecución (fase 4, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que cambia la corrección está en el anexo C. Todos los datos de médicos, pacientes y citas son ficticios (RGPD).

**Estructura del codigo.** El CdU14 reutiliza las solicitudes de seguimiento del CdU13 y las citas de los casos de cita existentes. Tras la integracion de CdU12/CdU15 (D-020), `ServicioConsultaEstadoImpl` tambien consulta las solicitudes diagnosticas propias, ahora que `SolicitudPrueba` guarda `dniMedico`. Los resumenes de seguimiento incluyen el id de su solicitud padre para habilitar la cancelacion por repeticion desde la ventana compartida. Los apartados de diseño y pruebas que siguen documentan la cobertura original de consulta; la cobertura de la integracion se añade en las pruebas CdU15.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D1`, `F3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `D1` de SS no es `D1` de CS.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Los posibles fallos se numeran `PX-1`, `PX-2`..., como en el CdU13 y el CdU26. Las suposiciones que no son un posible fallo se numeran `SU-1`, `SU-2`... (apartado 11). Ni `PX` ni `SU` son unidades.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo; **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez. El CdU14 todavía no tiene ningún test, así que no hay ✔ ni ◐.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da el código al diseñar los casos. El estado de cada uno está en el anexo C.
- `␣` es un espacio y `\u0001` un carácter de control. Las fechas se escriben `dd/mm/aaaa`; `MIN` y `MAX` son `LocalDate.MIN` (-999999999-01-01) y `LocalDate.MAX` (+999999999-12-31).

**Códigos de los resultados**

| Código | Significado |
|---|---|
| `[...]` | Lista devuelta, en ese orden. En SS, los ids de las repeticiones; en SA, los de las citas de la agenda (apartado 4.2) |
| `DI(x)` | `DatosConsultaInvalidosException` cuyo mensaje contiene `x`: `dniMedico`, `desde`, `hasta` u `orden` («La fecha hasta debe ser igual o posterior a la fecha desde.») |
| `UNM` | `UsuarioNoMedicoException` («Solo un médico puede consultar el estado de sus solicitudes.») |
| `ISE` / `IAE` / `NPE` | `IllegalStateException` / `IllegalArgumentException` / `NullPointerException` que la unidad deja pasar |
| `EC` / `EC+INT` | `ErrorComunicacionException` / la misma, y el hilo queda marcado como interrumpido |
| `RES(n)` | El cliente HTTP devuelve el resultado leído de una respuesta con código `n` |
| `TABLA(2)`, `VACIA+MENSAJE`, `VACIA+ERROR(servidor)`, `SIN_CONEXION`, `MEDICO_VACIO`, `INCOMPLETAS`, `INVERTIDAS` | Lo que muestra la vista del cliente (apartado 4.8) |

---

## 1. Pseudocódigo

### 1.1 `ServicioConsultaEstadoImpl`

```
constructor(seguimientos, citas, medicos)
    si alguno es null -> NullPointerException

consultarSolicitudes(dniMedico, estado)
    d1: si dniMedico == null || dniMedico.trim().isBlank() -> DatosConsultaInvalidosException("El campo dniMedico es obligatorio.")
    d2: si !medicos.esMedico(dniMedico) -> UsuarioNoMedicoException
    dni <- dniMedico recortado y en mayúsculas
    // TODO(CdU12): las solicitudes diagnósticas no guardan el médico (D-019)
    para cada solicitud de seguimiento de seguimientos.buscarPorMedico(dni):
        para cada repetición:
            resumen <- (id de la repetición, SEGUIMIENTO, paciente, tipo de prueba, prioridad, fecha prevista,
                        d4: PENDIENTE_CITA -> PENDIENTE; CITADA -> CITADA)
            d3: si estado == null || resumen.estado == estado -> se incluye
    devolver los resúmenes ordenados por fecha prevista y, con la misma fecha, por id

consultarAgenda(desde, hasta)
    d5: si desde es null -> DatosConsultaInvalidosException("El campo desde es obligatorio.")
    d6: si hasta es null -> DatosConsultaInvalidosException("El campo hasta es obligatorio.")
    d7: si hasta es anterior a desde -> DatosConsultaInvalidosException("La fecha hasta debe ser igual o posterior a la fecha desde.")
    para cada cita de citas.buscarEntreFechas(desde, hasta):
        d8: si su estado está en {ASIGNADA, CONFIRMADA} -> se incluye
    devolver las incluidas ordenadas por fecha y hora
```

### 1.2 `CitaRepositorioEnMemoria` y `SolicitudSeguimientoRepositorioEnMemoria` (lo que añade el CdU14)

```
CitaRepositorioEnMemoria.buscarEntreFechas(desde, hasta)
    para cada cita guardada:
        d1: si su día no es anterior a desde && no es posterior a hasta -> se incluye (cualquier estado)
    devolver las incluidas, en el orden en que se guardaron

SolicitudSeguimientoRepositorioEnMemoria.buscarPorMedico(dniMedico)
    para cada solicitud guardada:
        d1: si su dniMedico es igual a dniMedico sin distinguir mayúsculas -> se incluye
    devolver las incluidas, en el orden en que se guardaron
```

### 1.3 `CitaRepositorioMySql` (lo que añade el CdU14)

```
buscarEntreFechas(desde, hasta)
    SELECT ... FROM cita WHERE DATE(fecha_hora) BETWEEN ? AND ? ORDER BY fecha_hora
    parámetros: java.sql.Date.valueOf(desde) y java.sql.Date.valueOf(hasta)
    devolver una cita por fila (convertirCita, la misma lectura que el resto de búsquedas)
    SQLException -> IllegalStateException("No se pudieron buscar las citas entre las fechas.")
```

### 1.4 `ControladorConsultaEstado`

```
constructor(servicio): si servicio es null -> NullPointerException

consultarSolicitudes(dniMedico, estado)
    intentar lista <- servicio.consultarSolicitudes(dniMedico, estado)
        d1: si lista está vacía -> mensaje "No hay solicitudes."
            d2: si tiene 1 -> "Se ha encontrado 1 solicitud."; si no -> "Se han encontrado <n> solicitudes."
        devolver (true, mensaje, lista)
    si DatosConsultaInvalidosException o UsuarioNoMedicoException -> devolver (false, mensaje de la excepción, [])
    (IllegalStateException no se captura: RutasConsultaEstado responde 500)

consultarAgenda(desde, hasta)
    igual, con "No hay citas entre esas fechas.", "Se ha encontrado 1 cita." y "Se han encontrado <n> citas."
    si DatosConsultaInvalidosException -> devolver (false, mensaje de la excepción, [])
```

### 1.5 `ControladorConsultarEstadoImpl` (cliente)

```
constructor(vista, cliente): si alguno es null -> NullPointerException

consultarSolicitudes()
    dni <- vista.obtenerDniMedico()
    d1: si dni == null || dni.isBlank() -> vista.mostrarError(MENSAJE_MEDICO_VACIO); fin
    intentar resultado <- cliente.consultarSolicitudes(dni recortado, vista.obtenerEstado())
        d2: si resultado es null -> como sin conexión
        d3: si resultado.correcto -> vista.mostrarSolicitudes(lista)
                d4: si la lista está vacía -> vista.mostrarMensaje(mensaje)
            si no -> vista.mostrarSolicitudes([]); vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

consultarAgenda()
    desde <- vista.obtenerDesde(); hasta <- vista.obtenerHasta()
    d5: si desde == null || hasta == null -> vista.mostrarError(MENSAJE_FECHAS_INCOMPLETAS); fin
    d6: si hasta es anterior a desde -> vista.mostrarError(MENSAJE_FECHAS_INVERTIDAS); fin
    intentar resultado <- cliente.consultarAgenda(desde, hasta)
        d7: si resultado es null -> como sin conexión
        d8: si resultado.correcto -> vista.mostrarAgenda(citas)
                d9: si no hay citas -> vista.mostrarMensaje(mensaje)
            si no -> vista.mostrarAgenda([]); vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)
```

### 1.6 `ClienteConsultaEstadoHttp` (cliente)

```
constructor(url[, http]): si url o http es null -> NullPointerException; quita las barras finales de url

consultarSolicitudes(dniMedico, estado)
    ruta <- "/medicos/" + dniMedico codificado + "/solicitudes"
    d1: si estado es null -> sin filtro; si no -> ruta + "?estado=" + estado codificado
    GET url + ruta; devolver leer(cuerpo) (el servidor responde con el resultado con 200, 400 y 500)
    IOException o IllegalArgumentException (URL mal formada) -> ErrorComunicacionException
    InterruptedException -> ErrorComunicacionException y marca el hilo como interrumpido

consultarAgenda(desde, hasta)
    GET url + "/agenda?desde=" + desde codificado + "&hasta=" + hasta codificado (aaaa-mm-dd; el "+" de los años
    de más de 4 cifras va como %2B); el resto, igual

leer(cuerpo)
    valor <- JSON del cuerpo, ignorando los campos que el cliente no usa
    d2: si valor es null -> ErrorComunicacionException
```

### 1.7 `VentanaConsultarEstado` (cliente)

```
obtenerDniMedico() -> texto del campo del médico recortado
obtenerEstado()
    e <- opción elegida (Todos, PENDIENTE, CITADA o CANCELADA)
    d1: si e == null || e es "Todos" -> null; si no -> e
obtenerDesde() / obtenerHasta() -> fechaEscrita(campo correspondiente)

fechaEscrita(campo)
    texto <- texto del editor del selector
    d2: si texto != null && !texto.isBlank() -> devolver la fecha leída con el conversor, o null si no se puede leer
    devolver el valor del selector

mostrarSolicitudes(lista) -> filas; columnas Solicitud, Paciente, Tipo de prueba, Prioridad,
                             Fecha prevista (d3: vacía si es null; si no dd/MM/yyyy) y Estado
mostrarAgenda(citas)      -> filas; columnas Fecha (dd/MM/yyyy HH:mm), Sala, Tipo de prueba, Paciente y Estado
alPulsarSolicitudes(acción) -> la ejecutan el botón Consultar solicitudes e Intro en el campo del médico
alPulsarAgenda(acción)      -> la ejecuta el botón Consultar agenda

ConversorFecha.toString(fecha)
    d4: si fecha es null -> "" ; si no -> fecha como dd/MM/yyyy
ConversorFecha.fromString(texto)
    d5: si texto es null O texto está en blanco -> null
    intentar devolver texto recortado leído como dd/MM/yyyy (STRICT, era actual fijada)
    si DateTimeParseException -> null
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, registro de médicos, servicio, JDBC, `HttpClient`, cliente o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioConsultaEstadoImpl` (**método crítico**) | `consultarSolicitudes`, con sus privados `resumir` y `estadoDe` | SS |
| servidor | `ServicioConsultaEstadoImpl` (**método crítico**) | `consultarAgenda` | SA |
| servidor | `ServicioConsultaEstadoImpl` | constructor | SC |
| servidor | `CitaRepositorioEnMemoria` | `buscarEntreFechas` | MF |
| servidor | `CitaRepositorioMySql` | `buscarEntreFechas` | QF |
| servidor | `SolicitudSeguimientoRepositorioEnMemoria` | `buscarPorMedico` | MM |
| servidor | `ControladorConsultaEstado` | `consultarSolicitudes` / `consultarAgenda` / constructor | KS / KA / KC |
| cliente | `ControladorConsultarEstadoImpl` | `consultarSolicitudes` / `consultarAgenda` / constructor | CS / CA / CC |
| cliente | `ClienteConsultaEstadoHttp` | `consultarSolicitudes` / `consultarAgenda` / constructores | HS / HA / HU |
| cliente | `VentanaConsultarEstado` | `obtenerDesde` y `obtenerHasta` / `obtenerDniMedico` / `obtenerEstado` / `mostrarSolicitudes` / `mostrarAgenda` / `alPulsarSolicitudes` y `alPulsarAgenda` | VF / VD / VE / VS / VG / VB |
| cliente | `VentanaConsultarEstado.ConversorFecha` | `fromString` / `toString` | CF / CT |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa. `ConversorFecha` es una clase privada y se obtiene con `getConverter()` de los campos de fecha.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioConsultaEstado`, `CitaRepositorio`, `SolicitudSeguimientoRepositorio`, `RegistroMedicos`, `ClienteConsultaEstado`, `ControladorConsultarEstado`, `VistaConsultarEstado` y `Rutas` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `SolicitudMedico`, `ResultadoConsultaSolicitudes` y `ResultadoConsultaAgenda` (en los dos módulos), `Cita` y `CitaPaciente` | Solo contienen datos. El constructor compacto de los `Resultado...` (lista null → vacía) se ejecuta en los casos de KS, KA, HS y HA. |
| Excepciones `DatosConsultaInvalidosException`, `UsuarioNoMedicoException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida y tiene al menos un caso que la provoca. |
| `RutasConsultaEstado` | Sus métodos son privados y solo se alcanzan arrancando Javalin y enviando HTTP: es una prueba de integración, no unitaria, como `RutasPacientes` (CdU22) y `RutasReprogramacionCitas` (CdU26). Tendrá su `RutasConsultaEstadoTest` (fase 3), con los casos de integración del apartado 6.6. |
| La consulta SQL de `CitaRepositorioMySql` | Los tests unitarios sustituyen la base de datos por dobles de JDBC: comprueban la consulta y los parámetros que se envían y cómo se interpreta la respuesta, no lo que hace MySQL. |
| `CitaRepositorioMySql()` sin parámetros y la lectura de variables de entorno | Dependen del entorno del proceso, como en el CdU22 y el CdU26. |
| `RegistroMedicosSimulado` | Es del CdU13 y tiene sus tests (`RegistroMedicosSimuladoCdU13Test`). SS lo usa tal cual, con sus dos médicos ficticios. |
| Métodos de los repositorios que el CdU14 no añade (`guardar`, `buscarPorId`, `buscarPorPaciente`...) | Son de otros casos de uso y tienen sus tests. El CdU14 los usa para preparar los datos. |
| `VentanaConsultarEstado.mostrarMensaje`, `mostrarError` y `mostrarDialogo` | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana (constructor, textos y posiciones) | No tiene decisiones ni una salida que el requisito defina. Se ejecuta en todos los casos de la ventana. |
| `alPulsarSolicitudes(null)`, `alPulsarAgenda(null)`, `setText(null)` y `setValue(null)` en el desplegable de estado | Ningún usuario puede provocarlos: el único llamador pasa las acciones del controlador, escribir en un campo no produce null y el desplegable no es editable. Por eso las condiciones `texto != null` de `fechaEscrita` y `e == null` de `obtenerEstado` no pueden cambiar (apartado 9). |
| `ClienteConsultaEstadoHttp.consultarAgenda` con fechas null | El único llamador es el controlador, que no llama al cliente si falta alguna fecha (d5). |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |
| Solicitudes diagnósticas del CdU12 | No se consultan: hay un `TODO(CdU12)` (D-019, SU-1). |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SS | `dniMedico` (D), `estado` (E) | `seguimientos`, `citas` y `medicos` inyectados | **Solicitudes de seguimiento guardadas** o fallo del repositorio (R). Los médicos registrados son los de `RegistroMedicosSimulado` (`00000001R` y `00000002W`) |
| SA | `desde` (F), `hasta` (T) | los mismos | **Citas guardadas** o fallo del repositorio (C) |
| SC | `seguimientos`, `citas`, `medicos` | — | — |
| MF | `desde` y `hasta` (G) | citas guardadas: posición de la cita respecto al intervalo (P) | — |
| QF | `desde`, `hasta` | `dataSource` inyectado | Respuesta de la base de datos: filas o `SQLException` |
| MM | `dniMedico` (K) | solicitudes guardadas (R) | — |
| KS / KA | los del servicio | `servicio` inyectado | Respuesta del servicio (S) |
| KC | `servicio` | — | — |
| CS | — | `vista` y `cliente` inyectados | DNI (D) y estado (E) de la vista; respuesta del cliente (C) |
| CA | — | los mismos | Fechas desde (F) y hasta (T) de la vista; respuesta del cliente (C) |
| CC | `vista`, `cliente` | — | — |
| HS / HA | `dniMedico` (B) y `estado` (E) / `desde` y `hasta` (Y) | URL y `http` inyectados | Respuesta del servidor o fallo de red (L) |
| HU | `urlServidor` (U), `http` (H) | — | — |
| VF | — | campo (Q) y lo que contiene (W) | — |
| VD / VE / VS / VG / VB | — / — / la lista / la lista / la acción | texto del campo / opción elegida / — / — / — | — |
| CF / CT | `texto` / `fecha` | — | — |

El reloj no es una variable: el CdU14 no tiene ninguna regla que dependa de la fecha actual (la agenda puede empezar en el pasado, SU-5). Si el DNI de SS es inválido, o falta una fecha o están invertidas en SA, el repositorio no se consulta, así que R y C no influyen.

---

## 4. Valores de prueba

Técnicas: **CE** clase de equivalencia, **VL** valor límite y **CJ** conjetura de errores. En cada tabla se indica qué variante de valores límite se usa: la **ligera** prueba el límite y el valor vecino del otro lado; la **pesada**, el límite y sus dos vecinos.

### 4.1 SS · `ServicioConsultaEstadoImpl.consultarSolicitudes`

Solicitudes de seguimiento en el repositorio R1, guardadas en este orden (todas ficticias):

| Solicitud | Médico | Paciente | Prueba | Prioridad | Repeticiones (en este orden) |
|---|---|---|---|---|---|
| SEG-1 | `00000001R` | `FICTICIO-001` | Ecografía | ORDINARIO | REP-1-1 15/12/2026 PENDIENTE_CITA; REP-1-2 20/11/2026 CITADA |
| SEG-2 | `00000001R` | `FICTICIO-002` | Resonancia | URGENTE | REP-2-1 15/12/2026 PENDIENTE_CITA |
| SEG-3 | `00000002W` | `FICTICIO-003` | TAC | PREFERENTE | REP-3-1 10/12/2026 CITADA |

Las repeticiones están desordenadas a propósito, y REP-1-1 y REP-2-1 tienen la misma fecha, para que el orden del resultado lo decida el servicio (SU-6).

**Límites.** D y E no son rangos ordenados, así que no tienen valores límite: se usan clases de equivalencia y conjetura de errores. El único límite es la **longitud** del DNI tras recortar (0 o más caracteres), y se prueba con la **variante ligera**: vacío, en blanco y con un solo carácter de control (longitud 0 tras recortar) frente a un DNI válido.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dniMedico | válida: médico con solicitudes | **D1** `00000001R` | CE |
| dniMedico | válida tras recortar | **D2** `␣00000001R␣` | CE, CJ |
| dniMedico | válida: en minúsculas | **D3** `00000001r` | CE, CJ |
| dniMedico | válida: otro médico | **D4** `00000002W` | CE |
| dniMedico | inválida: ausente | **D5** null | CE, CJ |
| dniMedico | inválida: vacío | **D6** cadena vacía | CE, VL (ligera) |
| dniMedico | inválida: en blanco | **D7** un espacio | CE, CJ |
| dniMedico | inválida: solo un carácter de control | **D8** `\u0001` | VL (ligera), CJ |
| dniMedico | inválida: DNI bien formado que no es de un médico | **D9** `12345678Z` | CE |
| estado | todas | **E1** null | CE |
| estado | PENDIENTE | **E2** | CE |
| estado | CITADA | **E3** | CE |
| estado | CANCELADA: con seguimientos nunca hay ninguna (SU-2) | **E4** | CE, CJ |
| repositorio | con las solicitudes de la tabla | **R1** | CE |
| repositorio | vacío | **R2** | CE |
| repositorio | falla | **R3** `buscarPorMedico` lanza `IllegalStateException` | CJ |

**Orden de validación.** El del Javadoc: primero el DNI (d1), después si es médico (d2) y por último la búsqueda. Si un caso tiene un DNI inválido, el resultado no depende de E ni de R.

Salidas: una lista de repeticiones (vacía, con una o con varias), `DI(dniMedico)`, `UNM` e `ISE`. Postcondición de todos los casos: el repositorio no cambia; con `DI` y `UNM`, además, no se consulta.

### 4.2 SA · `ServicioConsultaEstadoImpl.consultarAgenda`

Citas en el repositorio C1, guardadas en el orden A6, A2, A1, A3, A5, A4, A8, A7 (todas de `SALA-RX-1` salvo A5, de `SALA-RX-2`):

| Cita | Fecha y hora | Estado | ¿Está en la agenda? |
|---|---|---|---|
| A1 | 30/11/2026 23:59 | CONFIRMADA | sí, si el intervalo incluye ese día |
| A2 | 01/12/2026 08:00 | ASIGNADA | sí |
| A3 | 01/12/2026 10:00 | CANCELADA | **nunca** |
| A4 | 01/12/2026 11:00 | REALIZADA | **nunca** |
| A5 | 01/12/2026 19:30 | CONFIRMADA | sí |
| A6 | 02/12/2026 00:00 | ASIGNADA | sí |
| A7 | 31/12/2026 23:59 | CONFIRMADA | sí |
| A8 | 01/01/2027 00:00 | ASIGNADA | sí |

A1 y A6 están en el último y el primer minuto de un día, para comprobar que el intervalo incluye el día entero (00:00 a 23:59). SA usa el repositorio en memoria real, así que también ejercita MF.

**Límites.** Se usa la **variante pesada**, como pide el equipo para las fechas de la agenda. La frontera es «hasta ≥ desde», y se prueba con el límite y sus dos vecinos: desde = hasta (F1 T1), hasta = desde − 1 (F1 T3 y F2 T1) y hasta = desde + 1 (F1 T2). Además se prueban los extremos del tipo, `LocalDate.MIN` y `LocalDate.MAX`, en las dos fechas. La unidad es el **día**, porque la agenda se pide por días.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| desde | válida | **F1** 01/12/2026 | CE |
| desde | válida: el día siguiente | **F2** 02/12/2026 | VL (pesada) |
| desde | inválida: ausente | **F3** null | CE, CJ |
| desde | válida: la menor representable | **F4** `MIN` | VL (mínimo del tipo), CJ |
| desde | válida: la mayor representable | **F5** `MAX` | VL (máximo del tipo), CJ |
| hasta | válida: igual que desde (con F1) | **T1** 01/12/2026 | VL (límite) |
| hasta | válida: desde + 1 (con F1) | **T2** 02/12/2026 | VL (pesada) |
| hasta | inválida: desde − 1 (con F1) | **T3** 30/11/2026 | VL (pesada) |
| hasta | válida: un mes | **T4** 31/12/2026 | CE |
| hasta | inválida: ausente | **T5** null | CE, CJ |
| hasta | la menor representable | **T6** `MIN` | VL (mínimo del tipo), CJ |
| hasta | la mayor representable | **T7** `MAX` | VL (máximo del tipo), CJ |
| citas | las de la tabla | **C1** | CE |
| citas | ninguna | **C2** | CE |
| citas | el repositorio falla | **C3** `buscarEntreFechas` lanza `IllegalStateException` | CJ |

T6 solo es válida con F4; con cualquier otra F es anterior a desde. F5 solo es válida con T7.

**Orden de validación.** El del Javadoc: desde, hasta y que no estén invertidas (d5, d6 y d7). Si faltan las dos, `DI(desde)`.

Salidas: una lista de citas de la tabla, ordenada por fecha y hora (`[A2, A5]`...), `DI(desde)`, `DI(hasta)`, `DI(orden)` e `ISE`. Postcondición: el repositorio no cambia.

### 4.3 SC, KC y CC · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `seguimientos`, `citas`, `medicos`, `servicio`, `vista`, `cliente` (cada uno) | válida | un objeto | CE |
| los mismos | inválida | null | CE, CJ |

Salidas: objeto creado y `NullPointerException`.

### 4.4 MF, QF y MM · repositorios

**MF.** La cita `CITA-1` (ASIGNADA, `SALA-RX-1`) se coloca respecto al intervalo. **Variante pesada** en los dos extremos del intervalo, con el minuto como unidad, porque las citas tienen hora: el límite de cada día (00:00 de desde y 23:59 de hasta) y sus dos vecinos.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| posición de la cita (P) | no hay ninguna | **P1** | CE |
| | el día anterior a desde, a las 23:59 | **P2** | VL (pesada) |
| | desde a las 00:00 | **P3** | VL (límite) |
| | desde a las 00:01 | **P4** | VL (pesada) |
| | hasta a las 23:58 | **P5** | VL (pesada) |
| | hasta a las 23:59 | **P6** | VL (límite) |
| | el día siguiente a hasta, a las 00:00 | **P7** | VL (pesada) |
| | desde a las 10:00, CANCELADA | **P8** | CE, CJ |
| intervalo (G) | un día: 01/12/2026 a 01/12/2026 | **G1** | VL (desde = hasta) |
| | tres días: 01/12/2026 a 03/12/2026 | **G2** | CE |

Salidas de MF: `[]` o `[CITA-1]`. El repositorio devuelve citas de **cualquier** estado (P8): el filtro por estado es del servicio. Además, un caso aparte con el intervalo `MIN` a `MAX` y la cita el 01/12/2026 a las 10:00 (MF-EU-10).

**QF.** Entradas: `desde` y `hasta`; filas de la base de datos (ninguna o dos) o `SQLException`. Salidas: la consulta y los parámetros enviados (dos `java.sql.Date`), las citas leídas o `IllegalStateException` sin detalles internos. Con `MIN` y `MAX` (**VL**, extremos del tipo, **CJ**): `java.sql.Date.valueOf` no admite esos años y da otra fecha (`MIN` se envía como un `Date` que se imprime 7565-03-15 y que, leído con `toLocalDate()`, es el +169087565-03-15; `MAX`, como 4628-12-09), así que el intervalo enviado no es el pedido ⚠ PX-1.

**MM.** Repositorio R1 con SEG-1, SEG-2 y SEG-3 del apartado 4.1 (solo las solicitudes), o R2 vacío.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dniMedico (K) | igual que el guardado | **K1** `00000001R` | CE |
| | en minúsculas | **K2** `00000001r` | CE, CJ |
| | médico sin solicitudes | **K3** `00000009X` | CE |
| | ausente | **K4** null | CE, CJ |
| | con espacios alrededor | **K5** `␣00000001R␣` | CJ |
| repositorio (R) | con solicitudes | **R1** | CE |
| | vacío | **R2** | CE |

Salidas de MM: `[SEG-1, SEG-2]` o `[]`. El repositorio no recorta el DNI: eso lo hace el servicio (SU-7).

### 4.5 KS y KA · `ControladorConsultaEstado`

**Límites.** El mensaje cambia entre 0, 1 y más resultados. Se usa la **variante pesada** alrededor de 1: 0, 1 y 2.

| Unidad | Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|---|
| KS | respuesta del servicio (S) | dos solicitudes | **S1** | VL (pesada) |
| KS | | una solicitud | **S2** | VL (límite) |
| KS | | ninguna | **S3** | VL (pesada) |
| KS | | DNI ausente | **S4** lanza `DatosConsultaInvalidosException("El campo dniMedico es obligatorio.")` | CE |
| KS | | no es médico | **S5** lanza `UsuarioNoMedicoException` | CE |
| KS | | fallo de la base de datos | **S6** lanza `IllegalStateException("detalle interno")` | CE |
| KS | | fallo no previsto | **S7** lanza `IllegalArgumentException` | CJ |
| KA | respuesta del servicio (S) | dos citas / una / ninguna | **S1** / **S2** / **S3** | VL (pesada) |
| KA | | fechas invertidas | **S4** lanza `DatosConsultaInvalidosException("La fecha hasta debe ser igual o posterior a la fecha desde.")` | CE |
| KA | | fallo de la base de datos | **S5** lanza `IllegalStateException("detalle interno")` | CE |
| KA | | fallo no previsto | **S6** lanza `IllegalArgumentException` | CJ |

Salidas: `(true, mensaje, lista)`, `(false, mensaje de la excepción, [])` y la excepción propagada. La `IllegalStateException` se propaga a propósito: la convierte en 500 `RutasConsultaEstado`, como la búsqueda del CdU26.

### 4.6 CS · `ControladorConsultarEstadoImpl.consultarSolicitudes`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| DNI de la vista (D) | válido | **D1** `00000001R` | CE |
| | válido con espacios | **D2** `␣00000001R␣` | CE, CJ |
| | ausente / vacío / en blanco | **D3** null, **D4** cadena vacía, **D5** un espacio | CE, CJ |
| estado de la vista (E) | todas | **E1** null | CE |
| | uno | **E2** `PENDIENTE` | CE |
| respuesta del cliente (C) | correcta, con dos solicitudes | **C1** `(true, "Se han encontrado 2 solicitudes.", [REP-1-1, REP-2-1])` | CE |
| | correcta, sin solicitudes | **C2** `(true, "No hay solicitudes.", [])` | CE |
| | rechazo | **C3** `(false, "Solo un médico puede consultar el estado de sus solicitudes.", [])` | CE |
| | sin conexión | **C4** lanza `ErrorComunicacionException` | CE |
| | respuesta nula | **C5** null | CJ |
| | fallo no previsto | **C6** lanza `IllegalArgumentException` | CJ |

Postcondición: si se llama al cliente, recibe el DNI recortado (`00000001R`) y el estado de la vista sin cambios.

### 4.7 CA · `ControladorConsultarEstadoImpl.consultarAgenda`

**Límites.** El controlador del cliente comprueba que las fechas no estén invertidas antes de llamar al servidor. **Variante pesada** sobre esa frontera, como en SA: hasta = desde (T1), desde + 1 (T2) y desde − 1 (T3).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| desde de la vista (F) | válida | **F1** 01/12/2026 | CE |
| | vacía o mal escrita | **F2** null | CE, CJ |
| hasta de la vista (T) | igual que desde | **T1** 01/12/2026 | VL (límite) |
| | desde + 1 | **T2** 02/12/2026 | VL (pesada) |
| | desde − 1 | **T3** 30/11/2026 | VL (pesada) |
| | vacía o mal escrita | **T4** null | CE, CJ |
| respuesta del cliente (C) | correcta, dos citas | **C1** `(true, "Se han encontrado 2 citas.", [2 citas])` | CE |
| | correcta, ninguna | **C2** `(true, "No hay citas entre esas fechas.", [])` | CE |
| | rechazo | **C3** `(false, "La fecha hasta debe ser igual o posterior a la fecha desde.", [])` | CE |
| | sin conexión | **C4** lanza `ErrorComunicacionException` | CE |
| | respuesta nula | **C5** null | CJ |
| | fallo no previsto | **C6** lanza `IllegalArgumentException` | CJ |

Postcondición: si se llama al cliente, recibe las dos fechas sin cambios.

### 4.8 Salidas de CS y CA

| Código | Lo que muestra la vista | ¿Se llama al cliente? |
|---|---|---|
| `TABLA(2)` | la tabla con las dos filas y ningún diálogo | sí |
| `VACIA+MENSAJE` | la tabla vacía y el mensaje del servidor como aviso (`mostrarMensaje`), como en el CdU11 | sí |
| `VACIA+ERROR(servidor)` | la tabla vacía y el mensaje del servidor como error | sí |
| `SIN_CONEXION` | `MENSAJE_SIN_CONEXION` como error; la tabla no cambia | sí |
| `MEDICO_VACIO` | `MENSAJE_MEDICO_VACIO` («Indique el DNI del médico.») | no |
| `INCOMPLETAS` | `MENSAJE_FECHAS_INCOMPLETAS` | no |
| `INVERTIDAS` | `MENSAJE_FECHAS_INVERTIDAS` | no |
| `IAE` | la excepción se propaga | sí |

### 4.9 HS, HA y HU · `ClienteConsultaEstadoHttp`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dniMedico (B) | normal | **B1** `00000001R` → `/medicos/00000001R/solicitudes` | CE |
| | con caracteres reservados | **B2** `A/B C&D` → `/medicos/A%2FB%20C%26D/solicitudes` | CJ |
| | ausente | **B3** null (SU-8) | CJ |
| estado (E) | sin filtro | **E1** null → sin `?estado` | CE |
| | uno | **E2** `PENDIENTE` → `?estado=PENDIENTE` | CE |
| | con un espacio | **E3** `en curso` → `?estado=en%20curso` | CJ |
| fechas (Y) | normales | **Y1** 01/12/2026 y 02/12/2026 → `?desde=2026-12-01&hasta=2026-12-02` | CE |
| | años de más de 4 cifras | **Y2** 01/01/10000 y 02/01/10000 → `?desde=%2B10000-01-01&hasta=%2B10000-01-02` | VL, CJ |
| | extremos del tipo | **Y3** `MIN` y `MAX` → `?desde=-999999999-01-01&hasta=%2B999999999-12-31` | VL, CJ |
| respuesta (L) | 200 correcta, con un campo que el cliente no usa | **L1** `{"correcto":true,"mensaje":"Se ha encontrado 1 ...","solicitudes":[{...,"otro":1}]}` (en HA, `"citas"`, con `motivoCambio` y `numReprogramaciones`) | CE |
| | 400 rechazo | **L2** `{"correcto":false,"mensaje":"Solo un médico ...","solicitudes":[]}` | CE |
| | 500 | **L3** `{"correcto":false,"mensaje":"No se han podido consultar ...","solicitudes":[]}` | CE |
| | cuerpo `null` | **L4** 200 `null` | CJ |
| | cuerpo vacío | **L5** 200 cadena vacía | CJ |
| | no es JSON | **L6** 404 `Not found` | CJ |
| | sin conexión | **L7** `IOException` | CE |
| | hilo interrumpido | **L8** `InterruptedException` | CJ |
| urlServidor (U) | válida | **U1** `http://localhost:7070` | CE |
| | con una barra final | **U2** `http://localhost:7070/` | CE, CJ |
| | con varias barras finales | **U3** `http://localhost:7070///` | CJ |
| | ausente | **U4** null | CE, CJ |
| | sin esquema | **U5** `localhost:7070` | CJ |
| | vacía | **U6** cadena vacía | CJ |
| http (H) | un objeto / null | **H1** / **H2** | CE |

Salidas: `RES(n)` (el resultado leído, sin errores por los campos que no usa), `EC`, `EC+INT` y `NPE`; y lo que se envía: `GET` a la ruta codificada. En HU, los casos con U1 a U3 y H1 hacen una consulta de agenda (Y1, L1) y comprueban que la URL es `http://localhost:7070/agenda?...`, sin barras dobles; U5 y U6 dan `EC` al consultar, porque la URL mal formada lanza `IllegalArgumentException` (comprobado con el JDK al diseñar); U4 o H2 dan `NPE` en el constructor.

### 4.10 VF, VD, VE, VS, VG, VB, CF y CT · `VentanaConsultarEstado`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| campo (Q) | desde / hasta | **Q1** / **Q2** | CE |
| fecha (W) | elegida en el selector | **W1** 01/12/2026 | CE |
| | escrita a mano, sin pulsar Intro | **W2** `01/12/2026` | CE |
| | vacía | **W3** | CE, CJ |
| | no es una fecha | **W4** `mañana` | CE, CJ |
| | día que no existe en el mes | **W5** `31/02/2027` | CJ |
| | 29 de febrero de un año no bisiesto | **W6** `29/02/2027` | VL, CJ |
| | 29 de febrero de un año bisiesto | **W7** `29/02/2028` | VL |
| | último día de un mes de 30 | **W8** `30/04/2027` | VL |
| | 31 de un mes de 30 | **W9** `31/04/2027` | VL, CJ |
| | año de 5 cifras | **W10** `01/01/10000` (SU-9) | VL, CJ |
| texto del médico (VD) | normal; con espacios; vacío | `00000001R`; `␣00000001R␣`; cadena vacía | CE, CJ |
| estado elegido (VE) | Todos (el inicial); PENDIENTE; CITADA; CANCELADA | | CE |
| lista (VS) | vacía; una solicitud; una sin fecha prevista | | CE, CJ |
| lista (VG) | vacía; una cita; dos citas, una a las 09:05 | | CE, CJ |
| acción (VB) | botón Consultar solicitudes; Intro en el campo del médico; botón Consultar agenda | | CE |
| texto (CF) | ausente, vacío, en blanco | null; cadena vacía; tres espacios | CE, CJ |
| texto (CF) | válido, válido tras recortar | `01/12/2026`; `␣01/12/2026␣` | CE |
| texto (CF) | mal escrito, imposible | `01-12-2026`; `31/02/2027` | CE, CJ |
| texto (CF) | año de 5 cifras con signo | `01/01/+10000` (SU-9) | VL, CJ |
| fecha (CT) | ausente, presente, año de 5 cifras | null; 01/12/2026; 01/01/10000 (SU-9) | CE, VL, CJ |

En las fechas de la vista se usa la **variante ligera**: el límite y el valor inválido vecino de cada frontera del calendario (29/02 en año bisiesto y no bisiesto, 30/04 y 31/04). Las fechas escritas a mano usan el formato del conversor (dd/MM/yyyy, sin depender del idioma del sistema). Salidas de VF: la fecha o null. VD devuelve el texto recortado; VE, el estado o null; VS y VG, las filas y el formato de las columnas; VB, cuántas veces se ejecuta cada acción. CF devuelve la fecha o null, y CT, el texto o la cadena vacía.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SS | 9 (D) × 4 (E) × 3 (R) | 108 (con un DNI inválido E y R no influyen) |
| SA | 5 (F) × 7 (T) × 3 (C) | 105 |
| SC | 2 × 2 × 2 | 8 |
| MF | 8 × 2 | 16, más el intervalo `MIN` a `MAX` |
| MM | 5 × 2 | 10 |
| CS | 5 × 2 × 6 | 60 (27 posibles: con el DNI vacío no se llama al cliente) |
| CA | 2 × 4 × 6 | 48 (con fechas vacías o invertidas no se llama al cliente) |
| CC | 2 × 2 | 4 |
| HS / HA / HU | 3 × 3 × 8 / 3 × 8 / 6 × 2 | 72 / 24 / 12 |
| VF | 10 × 2 | 20 |
| QF / KS / KA / KC / VD / VE / VS / VG / VB / CF / CT | una variable cada uno | 6 / 7 / 6 / 2 / 3 / 4 / 3 / 3 / 3 / 8 / 3 |

---

## 6. Each use

El mínimo de each use es el número de valores de la variable que más tiene (9 en SS, 7 en SA). Con ese mínimo, varios valores inválidos irían en el mismo caso y el primero ocultaría a los demás. Por eso, como en el CdU22 y el CdU26, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto de valores válidos.

### 6.1 SS

- Precondiciones: el repositorio está como indica R; los médicos son los de `RegistroMedicosSimulado`.
- Postcondiciones: **PC1**, el repositorio no cambia; **PC2**, además no se ha consultado.
- Oráculo de la lista: los ids, en ese orden, y los demás campos de cada `SolicitudMedico` (origen `SEGUIMIENTO`, paciente, prueba, prioridad, fecha prevista y estado) según la tabla del apartado 4.1.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-EU-01 | Todas las solicitudes del médico, ordenadas por fecha y por id | D1 E1 R1 | `[REP-1-2, REP-1-1, REP-2-1]` | PC1 | ✘ |
| SS-EU-02 | Solo las pendientes; DNI con espacios | D2 E2 R1 | `[REP-1-1, REP-2-1]` | PC1 | ✘ |
| SS-EU-03 | Solo las citadas; DNI en minúsculas | D3 E3 R1 | `[REP-1-2]` | PC1 | ✘ |
| SS-EU-04 | Filtro CANCELADA (SU-2) | D1 E4 R1 | `[]` | PC1 | ✘ |
| SS-EU-05 | Otro médico: solo ve las suyas | D4 E1 R1 | `[REP-3-1]` | PC1 | ✘ |
| SS-EU-06 | Repositorio vacío | D1 E1 R2 | `[]` | PC1 | ✘ |
| SS-EU-07 | DNI null | D5 E1 R1 | DI(dniMedico) | PC2 | ✘ |
| SS-EU-08 | DNI vacío | D6 E1 R1 | DI(dniMedico) | PC2 | ✘ |
| SS-EU-09 | DNI en blanco | D7 E1 R1 | DI(dniMedico) | PC2 | ✘ |
| SS-EU-10 | DNI con solo un carácter de control | D8 E1 R1 | DI(dniMedico) | PC2 | ✘ |
| SS-EU-11 | DNI que no es de un médico | D9 E1 R1 | UNM | PC2 | ✘ |
| SS-EU-12 | El repositorio falla | D1 E1 R3 | ISE | PC1 | ✘ |

### 6.2 SA

- Precondición: el repositorio está como indica C. Postcondición: el repositorio no cambia.
- Oráculo de la lista: las citas, en ese orden, iguales campo a campo a las guardadas.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| SA-EU-01 | Un solo día (desde = hasta): sin canceladas ni realizadas | F1 T1 C1 | `[A2, A5]` | ✘ |
| SA-EU-02 | Hasta = desde + 1: incluye la cita de las 00:00 del día siguiente | F1 T2 C1 | `[A2, A5, A6]` | ✘ |
| SA-EU-03 | Otro día, desde = hasta | F2 T2 C1 | `[A6]` | ✘ |
| SA-EU-04 | Un mes: incluye la de las 23:59 del último día | F1 T4 C1 | `[A2, A5, A6, A7]` | ✘ |
| SA-EU-05 | Desde la fecha menor | F4 T1 C1 | `[A1, A2, A5]` | ✘ |
| SA-EU-06 | Hasta la fecha mayor | F1 T7 C1 | `[A2, A5, A6, A7, A8]` | ✘ |
| SA-EU-07 | Todo el calendario | F4 T7 C1 | `[A1, A2, A5, A6, A7, A8]` | ✘ |
| SA-EU-08 | Solo la fecha mayor | F5 T7 C1 | `[]` | ✘ |
| SA-EU-09 | Solo la fecha menor | F4 T6 C1 | `[]` | ✘ |
| SA-EU-10 | Repositorio vacío | F1 T1 C2 | `[]` | ✘ |
| SA-EU-11 | Desde null | F3 T1 C1 | DI(desde) | ✘ |
| SA-EU-12 | Hasta null | F1 T5 C1 | DI(hasta) | ✘ |
| SA-EU-13 | Hasta = desde − 1 | F1 T3 C1 | DI(orden) | ✘ |
| SA-EU-14 | Desde = hasta + 1 | F2 T1 C1 | DI(orden) | ✘ |
| SA-EU-15 | El repositorio falla | F1 T1 C3 | ISE | ✘ |

### 6.3 CS y CA

Postcondición: el cliente recibe los datos una vez y sin cambios (salvo en `MEDICO_VACIO`, `INCOMPLETAS` e `INVERTIDAS`, en que no se le llama).

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CS-EU-01 | Consulta correcta; el DNI se envía recortado | D2 E1 C1 | TABLA(2) | ✘ |
| CS-EU-02 | Sin solicitudes, con filtro | D1 E2 C2 | VACIA+MENSAJE | ✘ |
| CS-EU-03 | Rechazo del servidor | D1 E1 C3 | VACIA+ERROR(servidor) | ✘ |
| CS-EU-04 | Sin conexión | D1 E1 C4 | SIN_CONEXION | ✘ |
| CS-EU-05 | Respuesta nula | D1 E1 C5 | SIN_CONEXION | ✘ |
| CS-EU-06 | Fallo no previsto del cliente | D1 E1 C6 | IAE | ✘ |
| CS-EU-07 | DNI null | D3 E1 C1 | MEDICO_VACIO | ✘ |
| CS-EU-08 | DNI vacío | D4 E1 C1 | MEDICO_VACIO | ✘ |
| CS-EU-09 | DNI en blanco | D5 E1 C1 | MEDICO_VACIO | ✘ |
| CA-EU-01 | Agenda de un día | F1 T1 C1 | TABLA(2) | ✘ |
| CA-EU-02 | Hasta = desde + 1, sin citas | F1 T2 C2 | VACIA+MENSAJE | ✘ |
| CA-EU-03 | Rechazo del servidor | F1 T1 C3 | VACIA+ERROR(servidor) | ✘ |
| CA-EU-04 | Sin conexión | F1 T1 C4 | SIN_CONEXION | ✘ |
| CA-EU-05 | Respuesta nula | F1 T1 C5 | SIN_CONEXION | ✘ |
| CA-EU-06 | Fallo no previsto del cliente | F1 T1 C6 | IAE | ✘ |
| CA-EU-07 | Sin fecha desde | F2 T1 C1 | INCOMPLETAS | ✘ |
| CA-EU-08 | Sin fecha hasta | F1 T4 C1 | INCOMPLETAS | ✘ |
| CA-EU-09 | Hasta = desde − 1 | F1 T3 C1 | INVERTIDAS | ✘ |

### 6.4 HS

Oráculo: el método es `GET` y la ruta es la del apartado 4.9; con `RES(n)`, el resultado leído es el del cuerpo.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| HS-EU-01 | Consulta correcta sin filtro; ignora los campos que no usa | B1 E1 L1 | RES(200) | ✘ |
| HS-EU-02 | Rechazo; DNI con caracteres reservados y filtro | B2 E2 L2 | RES(400) | ✘ |
| HS-EU-03 | Error interno; estado con un espacio | B1 E3 L3 | RES(500) | ✘ |
| HS-EU-04 | Cuerpo `null` | B1 E1 L4 | EC | ✘ |
| HS-EU-05 | Cuerpo vacío | B1 E1 L5 | EC | ✘ |
| HS-EU-06 | Respuesta que no es JSON | B1 E1 L6 | EC | ✘ |
| HS-EU-07 | Sin conexión | B1 E1 L7 | EC | ✘ |
| HS-EU-08 | Hilo interrumpido | B1 E1 L8 | EC+INT | ✘ |
| HS-EU-09 | DNI null (SU-8) | B3 E1 L1 | NPE, sin enviar nada | ✘ |

### 6.5 Unidades con una sola variable o sin combinaciones

Con una variable, each use es el conjunto completo de valores y no hay pares.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SC-EU-01 | Constructor correcto | los tres objetos | objeto creado | ✘ |
| SC-EU-02 | Repositorio de seguimientos obligatorio | seguimientos null | `NullPointerException` | ✘ |
| SC-EU-03 | Repositorio de citas obligatorio | citas null | `NullPointerException` | ✘ |
| SC-EU-04 | Registro de médicos obligatorio | medicos null | `NullPointerException` | ✘ |
| MF-EU-10 | Intervalo de todo el calendario | `MIN` a `MAX`; CITA-1 el 01/12/2026 10:00 | `[CITA-1]` | ✘ |
| QF-EU-01 | Ninguna fila | 01/12/2026 a 02/12/2026; sin filas | `[]`; parámetros `2026-12-01` y `2026-12-02` | ✘ |
| QF-EU-02 | Dos filas | igual; dos filas, una con historial (`Avería del equipo`, 2) | las dos citas, en el orden de las filas, con su estado e historial | ✘ |
| QF-EU-03 | La base de datos falla | igual; `SQLException("detalle interno")` | ISE «No se pudieron buscar las citas entre las fechas.», sin el detalle | ✘ |
| QF-EU-04 | La consulta compara el día y ordena | igual; sin filas | la consulta lleva `DATE(fecha_hora) BETWEEN ? AND ?` y `ORDER BY fecha_hora` | ✘ |
| QF-EU-05 | Intervalo de todo el calendario | `MIN` a `MAX`; sin filas | el primer parámetro no es posterior a 1000-01-01 y el segundo no es anterior a 9999-12-31 (todo el rango de `DATE`) ⚠ PX-1 | ✘ |
| QF-EU-06 | Desde la fecha menor | `MIN` a 01/12/2026; sin filas | el primer parámetro no es posterior a 1000-01-01 y el segundo es `2026-12-01` ⚠ PX-1 | ✘ |
| KS-EU-01 | Dos solicitudes; parámetros sin cambios | S1 (con `00000001R` y PENDIENTE) | `(true, "Se han encontrado 2 solicitudes.", las dos)`; el servicio recibe `00000001R` y PENDIENTE | ✘ |
| KS-EU-02 | Una solicitud | S2 | `(true, "Se ha encontrado 1 solicitud.", [una])` | ✘ |
| KS-EU-03 | Ninguna | S3 | `(true, "No hay solicitudes.", [])` | ✘ |
| KS-EU-04 | DNI ausente | S4 | `(false, "El campo dniMedico es obligatorio.", [])` | ✘ |
| KS-EU-05 | No es médico | S5 | `(false, mensaje de la excepción, [])` | ✘ |
| KS-EU-06 | Fallo de la base de datos | S6 | ISE propagada (la ruta la convierte en 500) | ✘ |
| KS-EU-07 | Fallo no previsto | S7 | IAE propagada | ✘ |
| KA-EU-01 | Dos citas; parámetros sin cambios | S1 (con 01/12/2026 y 02/12/2026) | `(true, "Se han encontrado 2 citas.", las dos)`; el servicio recibe las dos fechas | ✘ |
| KA-EU-02 | Una cita | S2 | `(true, "Se ha encontrado 1 cita.", [una])` | ✘ |
| KA-EU-03 | Ninguna | S3 | `(true, "No hay citas entre esas fechas.", [])` | ✘ |
| KA-EU-04 | Fechas invertidas | S4 | `(false, "La fecha hasta debe ser igual o posterior a la fecha desde.", [])` | ✘ |
| KA-EU-05 | Fallo de la base de datos | S5 | ISE propagada | ✘ |
| KA-EU-06 | Fallo no previsto | S6 | IAE propagada | ✘ |
| KC-EU-01 | Constructor correcto | servicio | objeto creado | ✘ |
| KC-EU-02 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| VD-EU-01 | Texto normal | `00000001R` | `00000001R` | ✘ |
| VD-EU-02 | Texto con espacios | `␣00000001R␣` | `00000001R` | ✘ |
| VD-EU-03 | Sin texto | cadena vacía | cadena vacía | ✘ |
| VE-EU-01 | Opción inicial | Todos | null | ✘ |
| VE-EU-02 | Pendientes | PENDIENTE | `PENDIENTE` | ✘ |
| VE-EU-03 | Citadas | CITADA | `CITADA` | ✘ |
| VE-EU-04 | Canceladas | CANCELADA | `CANCELADA` | ✘ |
| VS-EU-01 | Lista vacía | ninguna | tabla sin filas | ✘ |
| VS-EU-02 | Una solicitud | REP-1-1 | fila `REP-1-1 · FICTICIO-001 · Ecografía · ORDINARIO · 15/12/2026 · PENDIENTE` | ✘ |
| VS-EU-03 | Sin fecha prevista | REP-1-1 con fecha null | columna Fecha prevista vacía | ✘ |
| VG-EU-01 | Lista vacía | ninguna | tabla sin filas | ✘ |
| VG-EU-02 | Una cita | A2 | fila `01/12/2026 08:00 · SALA-RX-1 · Radiografía · FICTICIO-001 · ASIGNADA` | ✘ |
| VG-EU-03 | Dos citas; minutos de una cifra | dos citas, una a las 09:05 | dos filas; fecha `01/12/2026 09:05` | ✘ |
| VB-EU-01 | Botón Consultar solicitudes | se pulsa | la acción de solicitudes se ejecuta una vez | ✘ |
| VB-EU-02 | Intro en el campo del médico | se pulsa Intro | la acción de solicitudes se ejecuta | ✘ |
| VB-EU-03 | Botón Consultar agenda | se pulsa | la acción de agenda se ejecuta una vez | ✘ |
| CF-EU-01 | Texto null | null | null | ✘ |
| CF-EU-02 | Texto vacío | cadena vacía | null | ✘ |
| CF-EU-03 | Texto en blanco | tres espacios | null | ✘ |
| CF-EU-04 | Texto válido | `01/12/2026` | 01/12/2026 | ✘ |
| CF-EU-05 | Texto válido con espacios | `␣01/12/2026␣` | 01/12/2026 | ✘ |
| CF-EU-06 | Texto mal escrito | `01-12-2026` | null | ✘ |
| CF-EU-07 | Fecha imposible | `31/02/2027` | null | ✘ |
| CF-EU-08 | Año de 5 cifras con signo (SU-9) | `01/01/+10000` | 01/01/10000 | ✘ |
| CT-EU-01 | Fecha null | null | cadena vacía | ✘ |
| CT-EU-02 | Fecha presente | 01/12/2026 | `01/12/2026` | ✘ |
| CT-EU-03 | Año de 5 cifras (SU-9) | 01/01/10000 | `01/01/+10000` | ✘ |

Precondición de VD a CT: ventana recién creada. QF usa dobles de `DataSource`, `Connection`, `PreparedStatement` y `ResultSet`. KS y KA usan un servicio falso que responde según S.

### 6.6 Unidades con dos variables, constructores y casos de integración

En las unidades de dos variables cada par es una combinación completa, así que pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.7 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| MF | MF-PW-01, 02, 03, 05, 07, 09, 11, 13 y 15 (y MF-EU-10) | 10 |
| MM | MM-PW-01, 02, 03, 05, 07 y 09 | 6 |
| CC | CC-PW-01 a 03 | 3 |
| HA | HA-PW-01 a 09 y 17 | 10 |
| HU | HU-PW-01, 02, 03, 05, 07, 09 y 11 | 7 |
| VF | VF-PW-01, 02, 03, 05, 07, 09, 11, 13, 15, 17 y 19 | 11 |

**Casos de integración de `RutasConsultaEstado` (`RutasConsultaEstadoTest`).** Quedan fuera del recuento T.4 (apartado 2), pero recogen la conjetura de errores sobre la URL. Se arranca Javalin con un servicio en memoria (los datos de 4.1 y 4.2) o con uno que falla.

| Id | Petición | Respuesta esperada |
|---|---|---|
| RT-01 | `GET /medicos/00000001R/solicitudes` | 200, `correcto` true y las tres repeticiones |
| RT-02 | `GET /medicos/00000001R/solicitudes?estado=pendiente` (minúsculas) | 200 y las dos pendientes (SU-10) |
| RT-03 | `GET /medicos/00000001R/solicitudes?estado=EN_CURSO` (no existe) | 400, «La petición de consulta no tiene un formato válido.» |
| RT-04 | `GET /medicos/12345678Z/solicitudes` | 400 y el mensaje de `UsuarioNoMedicoException` |
| RT-05 | `GET /medicos/%20/solicitudes` | 400, «El campo dniMedico es obligatorio.» |
| RT-06 | `GET /medicos/00000001R/solicitudes` con el repositorio fallando | 500 y `ERROR_SOLICITUDES`, sin detalles internos |
| RT-07 | `GET /agenda?desde=2026-12-01&hasta=2026-12-02` | 200 y `[A2, A5, A6]` |
| RT-08 | `GET /agenda?desde=2027-02-31&hasta=2027-03-01` (fecha imposible) | 400, «La petición de consulta no tiene un formato válido.» |
| RT-09 | `GET /agenda` (sin parámetros) | 400, «El campo desde es obligatorio.» |
| RT-10 | `GET /agenda?desde=2026-12-02&hasta=2026-12-01` | 400 y el mensaje de fechas invertidas |
| RT-11 | `GET /agenda?desde=%2B10000-01-01&hasta=%2B10000-01-02` (años de 5 cifras) | 200 y lista vacía |
| RT-12 | `GET /agenda?desde=2026-12-01&hasta=2026-12-01` con el repositorio fallando | 500 y `ERROR_AGENDA` |

---

## 7. Pairwise

**Construcción.** Como en el CdU22 y el CdU26, el algoritmo es de crecimiento por parámetros (**IPO**, *In-Parameter-Order*): se parte del producto de las dos variables con más valores; después, en cada variable nueva, se elige para cada caso el valor que cubre más pares nuevos (crecimiento horizontal) y los pares que quedan sin cubrir se meten en casos nuevos (crecimiento vertical). Un programa auxiliar, que no forma parte del proyecto, ha construido las tablas y ha comprobado que no falta ningún par.

- **Objetivo común:** cubrir los pares de valores.
- **Test actual:** «= ID» señala los que repiten un caso de each use; el resto no los cubre ningún test.
- **Oráculo con varios valores inválidos:** como en el CdU26, el orden de validación está fijado (apartados 4.1, 4.2 y 1.5), así que el resultado es exacto: el del primer valor inválido.

### 7.1 SS

Orden de las variables: D (9 valores), E (4) y R (3). El mínimo es 36, el producto D × E. Salen **36 casos** para **75 pares**, frente a 108 del producto cartesiano. Precondiciones y postcondiciones: las del apartado 6.1 (PC2 si el resultado es `DI` o `UNM`; PC1 en el resto).

| Id | D | E | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SS-PW-01 | D1 | E1 | R1 | `[REP-1-2, REP-1-1, REP-2-1]` | = SS-EU-01 |
| SS-PW-02 | D1 | E2 | R2 | `[]` | ✘ |
| SS-PW-03 | D1 | E3 | R3 | ISE | ✘ |
| SS-PW-04 | D1 | E4 | R1 | `[]` | = SS-EU-04 |
| SS-PW-05 | D2 | E1 | R2 | `[]` | ✘ |
| SS-PW-06 | D2 | E2 | R1 | `[REP-1-1, REP-2-1]` | = SS-EU-02 |
| SS-PW-07 | D2 | E3 | R1 | `[REP-1-2]` | ✘ |
| SS-PW-08 | D2 | E4 | R3 | ISE | ✘ |
| SS-PW-09 | D3 | E1 | R3 | ISE | ✘ |
| SS-PW-10 | D3 | E2 | R1 | `[REP-1-1, REP-2-1]` | ✘ |
| SS-PW-11 | D3 | E3 | R2 | `[]` | ✘ |
| SS-PW-12 | D3 | E4 | R2 | `[]` | ✘ |
| SS-PW-13 | D4 | E1 | R1 | `[REP-3-1]` | = SS-EU-05 |
| SS-PW-14 | D4 | E2 | R3 | ISE | ✘ |
| SS-PW-15 | D4 | E3 | R2 | `[]` | ✘ |
| SS-PW-16 | D4 | E4 | R1 | `[]` | ✘ |
| SS-PW-17 | D5 | E1 | R1 | DI(dniMedico) | = SS-EU-07 |
| SS-PW-18 | D5 | E2 | R2 | DI(dniMedico) | ✘ |
| SS-PW-19 | D5 | E3 | R3 | DI(dniMedico) | ✘ |
| SS-PW-20 | D5 | E4 | R1 | DI(dniMedico) | ✘ |
| SS-PW-21 | D6 | E1 | R1 | DI(dniMedico) | = SS-EU-08 |
| SS-PW-22 | D6 | E2 | R2 | DI(dniMedico) | ✘ |
| SS-PW-23 | D6 | E3 | R3 | DI(dniMedico) | ✘ |
| SS-PW-24 | D6 | E4 | R1 | DI(dniMedico) | ✘ |
| SS-PW-25 | D7 | E1 | R1 | DI(dniMedico) | = SS-EU-09 |
| SS-PW-26 | D7 | E2 | R2 | DI(dniMedico) | ✘ |
| SS-PW-27 | D7 | E3 | R3 | DI(dniMedico) | ✘ |
| SS-PW-28 | D7 | E4 | R1 | DI(dniMedico) | ✘ |
| SS-PW-29 | D8 | E1 | R1 | DI(dniMedico) | = SS-EU-10 |
| SS-PW-30 | D8 | E2 | R2 | DI(dniMedico) | ✘ |
| SS-PW-31 | D8 | E3 | R3 | DI(dniMedico) | ✘ |
| SS-PW-32 | D8 | E4 | R1 | DI(dniMedico) | ✘ |
| SS-PW-33 | D9 | E1 | R1 | UNM | = SS-EU-11 |
| SS-PW-34 | D9 | E2 | R2 | UNM | ✘ |
| SS-PW-35 | D9 | E3 | R3 | UNM | ✘ |
| SS-PW-36 | D9 | E4 | R1 | UNM | ✘ |


### 7.2 SA

Orden de las variables: T (7 valores), F (5) y C (3). El mínimo es 35, el producto T × F, así que **todas las combinaciones de las dos fechas** se prueban. Salen **35 casos** para **71 pares**, frente a 105.

| Id | F | T | C | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SA-PW-01 | F1 | T1 | C1 | `[A2, A5]` | = SA-EU-01 |
| SA-PW-02 | F2 | T1 | C2 | DI(orden) | ✘ |
| SA-PW-03 | F3 | T1 | C3 | DI(desde) | ✘ |
| SA-PW-04 | F4 | T1 | C1 | `[A1, A2, A5]` | = SA-EU-05 |
| SA-PW-05 | F5 | T1 | C1 | DI(orden) | ✘ |
| SA-PW-06 | F1 | T2 | C2 | `[]` | ✘ |
| SA-PW-07 | F2 | T2 | C1 | `[A6]` | = SA-EU-03 |
| SA-PW-08 | F3 | T2 | C1 | DI(desde) | ✘ |
| SA-PW-09 | F4 | T2 | C3 | ISE | ✘ |
| SA-PW-10 | F5 | T2 | C2 | DI(orden) | ✘ |
| SA-PW-11 | F1 | T3 | C3 | DI(orden) | ✘ |
| SA-PW-12 | F2 | T3 | C1 | DI(orden) | ✘ |
| SA-PW-13 | F3 | T3 | C2 | DI(desde) | ✘ |
| SA-PW-14 | F4 | T3 | C2 | `[]` | ✘ |
| SA-PW-15 | F5 | T3 | C3 | DI(orden) | ✘ |
| SA-PW-16 | F1 | T4 | C1 | `[A2, A5, A6, A7]` | = SA-EU-04 |
| SA-PW-17 | F2 | T4 | C3 | ISE | ✘ |
| SA-PW-18 | F3 | T4 | C2 | DI(desde) | ✘ |
| SA-PW-19 | F4 | T4 | C1 | `[A1, A2, A5, A6, A7]` | ✘ |
| SA-PW-20 | F5 | T4 | C1 | DI(orden) | ✘ |
| SA-PW-21 | F1 | T5 | C1 | DI(hasta) | = SA-EU-12 |
| SA-PW-22 | F2 | T5 | C2 | DI(hasta) | ✘ |
| SA-PW-23 | F3 | T5 | C3 | DI(desde) | ✘ |
| SA-PW-24 | F4 | T5 | C1 | DI(hasta) | ✘ |
| SA-PW-25 | F5 | T5 | C1 | DI(hasta) | ✘ |
| SA-PW-26 | F1 | T6 | C1 | DI(orden) | ✘ |
| SA-PW-27 | F2 | T6 | C2 | DI(orden) | ✘ |
| SA-PW-28 | F3 | T6 | C3 | DI(desde) | ✘ |
| SA-PW-29 | F4 | T6 | C1 | `[]` | = SA-EU-09 |
| SA-PW-30 | F5 | T6 | C1 | DI(orden) | ✘ |
| SA-PW-31 | F1 | T7 | C1 | `[A2, A5, A6, A7, A8]` | = SA-EU-06 |
| SA-PW-32 | F2 | T7 | C2 | `[]` | ✘ |
| SA-PW-33 | F3 | T7 | C3 | DI(desde) | ✘ |
| SA-PW-34 | F4 | T7 | C1 | `[A1, A2, A5, A6, A7, A8]` | = SA-EU-07 |
| SA-PW-35 | F5 | T7 | C1 | `[]` | = SA-EU-08 |


### 7.3 CS

Orden de las variables: C (6 valores), D (5) y E (2). El mínimo es 30. Salen **30 casos** para **52 pares**, frente a 60.

| Id | D | E | C | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CS-PW-01 | D1 | E1 | C1 | TABLA(2) | ✘ |
| CS-PW-02 | D2 | E2 | C1 | TABLA(2) | ✘ |
| CS-PW-03 | D3 | E1 | C1 | MEDICO_VACIO | = CS-EU-07 |
| CS-PW-04 | D4 | E1 | C1 | MEDICO_VACIO | = CS-EU-08 |
| CS-PW-05 | D5 | E1 | C1 | MEDICO_VACIO | = CS-EU-09 |
| CS-PW-06 | D1 | E2 | C2 | VACIA+MENSAJE | = CS-EU-02 |
| CS-PW-07 | D2 | E1 | C2 | VACIA+MENSAJE | ✘ |
| CS-PW-08 | D3 | E2 | C2 | MEDICO_VACIO | ✘ |
| CS-PW-09 | D4 | E2 | C2 | MEDICO_VACIO | ✘ |
| CS-PW-10 | D5 | E2 | C2 | MEDICO_VACIO | ✘ |
| CS-PW-11 | D1 | E1 | C3 | VACIA+ERROR(servidor) | = CS-EU-03 |
| CS-PW-12 | D2 | E2 | C3 | VACIA+ERROR(servidor) | ✘ |
| CS-PW-13 | D3 | E1 | C3 | MEDICO_VACIO | ✘ |
| CS-PW-14 | D4 | E1 | C3 | MEDICO_VACIO | ✘ |
| CS-PW-15 | D5 | E1 | C3 | MEDICO_VACIO | ✘ |
| CS-PW-16 | D1 | E1 | C4 | SIN_CONEXION | = CS-EU-04 |
| CS-PW-17 | D2 | E2 | C4 | SIN_CONEXION | ✘ |
| CS-PW-18 | D3 | E1 | C4 | MEDICO_VACIO | ✘ |
| CS-PW-19 | D4 | E1 | C4 | MEDICO_VACIO | ✘ |
| CS-PW-20 | D5 | E1 | C4 | MEDICO_VACIO | ✘ |
| CS-PW-21 | D1 | E1 | C5 | SIN_CONEXION | = CS-EU-05 |
| CS-PW-22 | D2 | E2 | C5 | SIN_CONEXION | ✘ |
| CS-PW-23 | D3 | E1 | C5 | MEDICO_VACIO | ✘ |
| CS-PW-24 | D4 | E1 | C5 | MEDICO_VACIO | ✘ |
| CS-PW-25 | D5 | E1 | C5 | MEDICO_VACIO | ✘ |
| CS-PW-26 | D1 | E1 | C6 | IAE | = CS-EU-06 |
| CS-PW-27 | D2 | E2 | C6 | IAE | ✘ |
| CS-PW-28 | D3 | E1 | C6 | MEDICO_VACIO | ✘ |
| CS-PW-29 | D4 | E1 | C6 | MEDICO_VACIO | ✘ |
| CS-PW-30 | D5 | E1 | C6 | MEDICO_VACIO | ✘ |


### 7.4 CA

Orden de las variables: C (6 valores), T (4) y F (2). El mínimo es 24. Salen **24 casos** para **44 pares**, frente a 48.

| Id | F | T | C | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CA-PW-01 | F1 | T1 | C1 | TABLA(2) | = CA-EU-01 |
| CA-PW-02 | F2 | T2 | C1 | INCOMPLETAS | ✘ |
| CA-PW-03 | F1 | T3 | C1 | INVERTIDAS | = CA-EU-09 |
| CA-PW-04 | F1 | T4 | C1 | INCOMPLETAS | = CA-EU-08 |
| CA-PW-05 | F2 | T1 | C2 | INCOMPLETAS | ✘ |
| CA-PW-06 | F1 | T2 | C2 | VACIA+MENSAJE | = CA-EU-02 |
| CA-PW-07 | F2 | T3 | C2 | INCOMPLETAS | ✘ |
| CA-PW-08 | F2 | T4 | C2 | INCOMPLETAS | ✘ |
| CA-PW-09 | F1 | T1 | C3 | VACIA+ERROR(servidor) | = CA-EU-03 |
| CA-PW-10 | F2 | T2 | C3 | INCOMPLETAS | ✘ |
| CA-PW-11 | F1 | T3 | C3 | INVERTIDAS | ✘ |
| CA-PW-12 | F1 | T4 | C3 | INCOMPLETAS | ✘ |
| CA-PW-13 | F1 | T1 | C4 | SIN_CONEXION | = CA-EU-04 |
| CA-PW-14 | F2 | T2 | C4 | INCOMPLETAS | ✘ |
| CA-PW-15 | F1 | T3 | C4 | INVERTIDAS | ✘ |
| CA-PW-16 | F1 | T4 | C4 | INCOMPLETAS | ✘ |
| CA-PW-17 | F1 | T1 | C5 | SIN_CONEXION | = CA-EU-05 |
| CA-PW-18 | F2 | T2 | C5 | INCOMPLETAS | ✘ |
| CA-PW-19 | F1 | T3 | C5 | INVERTIDAS | ✘ |
| CA-PW-20 | F1 | T4 | C5 | INCOMPLETAS | ✘ |
| CA-PW-21 | F1 | T1 | C6 | IAE | = CA-EU-06 |
| CA-PW-22 | F2 | T2 | C6 | INCOMPLETAS | ✘ |
| CA-PW-23 | F1 | T3 | C6 | INVERTIDAS | ✘ |
| CA-PW-24 | F1 | T4 | C6 | INCOMPLETAS | ✘ |


### 7.5 HS

Orden de las variables: L (8 valores), E (3) y B (3). El mínimo es 24; el crecimiento vertical añade un caso (HS-PW-25, el par B3–L2). Salen **25 casos** para **57 pares**, frente a 72.

| Id | B | E | L | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| HS-PW-01 | B1 | E1 | L1 | RES(200) | = HS-EU-01 |
| HS-PW-02 | B2 | E2 | L1 | RES(200) | ✘ |
| HS-PW-03 | B3 | E3 | L1 | NPE | ✘ |
| HS-PW-04 | B2 | E1 | L2 | RES(400) | ✘ |
| HS-PW-05 | B1 | E2 | L2 | RES(400) | ✘ |
| HS-PW-06 | B1 | E3 | L2 | RES(400) | ✘ |
| HS-PW-07 | B3 | E1 | L3 | NPE | ✘ |
| HS-PW-08 | B1 | E2 | L3 | RES(500) | ✘ |
| HS-PW-09 | B2 | E3 | L3 | RES(500) | ✘ |
| HS-PW-10 | B1 | E1 | L4 | EC | = HS-EU-04 |
| HS-PW-11 | B3 | E2 | L4 | NPE | ✘ |
| HS-PW-12 | B2 | E3 | L4 | EC | ✘ |
| HS-PW-13 | B1 | E1 | L5 | EC | = HS-EU-05 |
| HS-PW-14 | B2 | E2 | L5 | EC | ✘ |
| HS-PW-15 | B3 | E3 | L5 | NPE | ✘ |
| HS-PW-16 | B1 | E1 | L6 | EC | = HS-EU-06 |
| HS-PW-17 | B2 | E2 | L6 | EC | ✘ |
| HS-PW-18 | B3 | E3 | L6 | NPE | ✘ |
| HS-PW-19 | B1 | E1 | L7 | EC | = HS-EU-07 |
| HS-PW-20 | B2 | E2 | L7 | EC | ✘ |
| HS-PW-21 | B3 | E3 | L7 | NPE | ✘ |
| HS-PW-22 | B1 | E1 | L8 | EC+INT | = HS-EU-08 |
| HS-PW-23 | B2 | E2 | L8 | EC+INT | ✘ |
| HS-PW-24 | B3 | E3 | L8 | NPE | ✘ |
| HS-PW-25 | B3 | E1 | L2 | NPE | ✘ |


### 7.6 Comprobación con PICT

En esta carpeta hay un modelo por unidad con más de dos variables: `CdU14-SS.pict.txt`, `CdU14-SA.pict.txt`, `CdU14-CS.pict.txt`, `CdU14-CA.pict.txt` y `CdU14-HS.pict.txt`. Con cada uno va una semilla con los casos de las tablas anteriores (`CdU14-SS.semilla.txt`, etc.).

- `pict CdU14-SS.pict.txt` genera un conjunto propio de PICT, para comparar el número de casos.
- `pict CdU14-SS.pict.txt /e:CdU14-SS.semilla.txt` parte de los 36 casos de la tabla. Si ya cubren todos los pares, PICT no tiene que añadir ninguno.

PICT puede dar otro número de casos, porque usa otro algoritmo; lo que hay que comparar es la cobertura de los pares. Los modelos no usan `~`, porque aquí también cuentan los pares de dos valores inválidos. **Pendiente:** como en el CdU26, PICT no está instalado en el equipo donde se ha hecho el diseño, así que la cobertura la ha comprobado solo el programa auxiliar.

### 7.7 Unidades con dos variables y constructores

**SC · constructor.** Tres variables de dos valores: bastan 4 casos (una matriz ortogonal), frente a 8. V es un objeto y N es null.

| Id | seguimientos | citas | medicos | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SC-PW-01 | V | V | V | objeto creado | = SC-EU-01 |
| SC-PW-02 | V | N | N | `NullPointerException` | ✘ |
| SC-PW-03 | N | V | N | `NullPointerException` | ✘ |
| SC-PW-04 | N | N | V | `NullPointerException` | ✘ |

Con varios null, la excepción la da el primero que comprueba el constructor (`seguimientos`, `citas` y `medicos`, en ese orden), así que en pairwise `medicos` null nunca es el que decide. Por eso each use (SC-EU-01 a 04, apartado 6.5) prueba cada null solo.

**MF · `buscarEntreFechas` en memoria.** Precondición: el repositorio solo tiene la cita según P. Postcondición: el repositorio no cambia.

| Id | P | G | Resultado esperado | Test actual |
|---|---|---|---|---|
| MF-PW-01 | P1 | G1 | `[]` | ✘ |
| MF-PW-02 | P1 | G2 | `[]` | ✘ |
| MF-PW-03 | P2 | G1 | `[]` | ✘ |
| MF-PW-04 | P2 | G2 | `[]` | ✘ |
| MF-PW-05 | P3 | G1 | `[CITA-1]` | ✘ |
| MF-PW-06 | P3 | G2 | `[CITA-1]` | ✘ |
| MF-PW-07 | P4 | G1 | `[CITA-1]` | ✘ |
| MF-PW-08 | P4 | G2 | `[CITA-1]` | ✘ |
| MF-PW-09 | P5 | G1 | `[CITA-1]` | ✘ |
| MF-PW-10 | P5 | G2 | `[CITA-1]` | ✘ |
| MF-PW-11 | P6 | G1 | `[CITA-1]` | ✘ |
| MF-PW-12 | P6 | G2 | `[CITA-1]` | ✘ |
| MF-PW-13 | P7 | G1 | `[]` | ✘ |
| MF-PW-14 | P7 | G2 | `[]` | ✘ |
| MF-PW-15 | P8 | G1 | `[CITA-1]` | ✘ |
| MF-PW-16 | P8 | G2 | `[CITA-1]` | ✘ |


**MM · `buscarPorMedico`.** Postcondición: el repositorio no cambia.

| Id | K | R | Resultado esperado | Test actual |
|---|---|---|---|---|
| MM-PW-01 | K1 | R1 | `[SEG-1, SEG-2]` | ✘ |
| MM-PW-02 | K1 | R2 | `[]` | ✘ |
| MM-PW-03 | K2 | R1 | `[SEG-1, SEG-2]` | ✘ |
| MM-PW-04 | K2 | R2 | `[]` | ✘ |
| MM-PW-05 | K3 | R1 | `[]` | ✘ |
| MM-PW-06 | K3 | R2 | `[]` | ✘ |
| MM-PW-07 | K4 | R1 | `[]` | ✘ |
| MM-PW-08 | K4 | R2 | `[]` | ✘ |
| MM-PW-09 | K5 | R1 | `[]` | ✘ |
| MM-PW-10 | K5 | R2 | `[]` | ✘ |


**CC · constructor del controlador del cliente.**

| Id | vista | cliente | Resultado esperado | Test actual |
|---|---|---|---|---|
| CC-PW-01 | V | V | objeto creado | ✘ |
| CC-PW-02 | V | N | `NullPointerException` | ✘ |
| CC-PW-03 | N | V | `NullPointerException` | ✘ |
| CC-PW-04 | N | N | `NullPointerException` | ✘ |

**HA · `consultarAgenda` del cliente HTTP.** Oráculo: `GET` a la ruta de Y (apartado 4.9) y el resultado leído.

| Id | Y | L | Resultado esperado | Test actual |
|---|---|---|---|---|
| HA-PW-01 | Y1 | L1 | RES(200) | ✘ |
| HA-PW-02 | Y1 | L2 | RES(400) | ✘ |
| HA-PW-03 | Y1 | L3 | RES(500) | ✘ |
| HA-PW-04 | Y1 | L4 | EC | ✘ |
| HA-PW-05 | Y1 | L5 | EC | ✘ |
| HA-PW-06 | Y1 | L6 | EC | ✘ |
| HA-PW-07 | Y1 | L7 | EC | ✘ |
| HA-PW-08 | Y1 | L8 | EC+INT | ✘ |
| HA-PW-09 | Y2 | L1 | RES(200) | ✘ |
| HA-PW-10 | Y2 | L2 | RES(400) | ✘ |
| HA-PW-11 | Y2 | L3 | RES(500) | ✘ |
| HA-PW-12 | Y2 | L4 | EC | ✘ |
| HA-PW-13 | Y2 | L5 | EC | ✘ |
| HA-PW-14 | Y2 | L6 | EC | ✘ |
| HA-PW-15 | Y2 | L7 | EC | ✘ |
| HA-PW-16 | Y2 | L8 | EC+INT | ✘ |
| HA-PW-17 | Y3 | L1 | RES(200) | ✘ |
| HA-PW-18 | Y3 | L2 | RES(400) | ✘ |
| HA-PW-19 | Y3 | L3 | RES(500) | ✘ |
| HA-PW-20 | Y3 | L4 | EC | ✘ |
| HA-PW-21 | Y3 | L5 | EC | ✘ |
| HA-PW-22 | Y3 | L6 | EC | ✘ |
| HA-PW-23 | Y3 | L7 | EC | ✘ |
| HA-PW-24 | Y3 | L8 | EC+INT | ✘ |


**HU · constructores.** H1 es un `HttpClient` falso y H2 es null.

| Id | U | H | Resultado esperado | Test actual |
|---|---|---|---|---|
| HU-PW-01 | U1 | H1 | RES(200) | ✘ |
| HU-PW-02 | U1 | H2 | NPE | ✘ |
| HU-PW-03 | U2 | H1 | RES(200) | ✘ |
| HU-PW-04 | U2 | H2 | NPE | ✘ |
| HU-PW-05 | U3 | H1 | RES(200) | ✘ |
| HU-PW-06 | U3 | H2 | NPE | ✘ |
| HU-PW-07 | U4 | H1 | NPE | ✘ |
| HU-PW-08 | U4 | H2 | NPE | ✘ |
| HU-PW-09 | U5 | H1 | EC | ✘ |
| HU-PW-10 | U5 | H2 | NPE | ✘ |
| HU-PW-11 | U6 | H1 | EC | ✘ |
| HU-PW-12 | U6 | H2 | NPE | ✘ |


**VF · `obtenerDesde` y `obtenerHasta`.** Q1 es el campo desde y Q2 el campo hasta. Precondición: ventana recién creada.

| Id | W | Q | Resultado esperado | Test actual |
|---|---|---|---|---|
| VF-PW-01 | W1 | Q1 | 01/12/2026 | ✘ |
| VF-PW-02 | W1 | Q2 | 01/12/2026 | ✘ |
| VF-PW-03 | W2 | Q1 | 01/12/2026 | ✘ |
| VF-PW-04 | W2 | Q2 | 01/12/2026 | ✘ |
| VF-PW-05 | W3 | Q1 | null | ✘ |
| VF-PW-06 | W3 | Q2 | null | ✘ |
| VF-PW-07 | W4 | Q1 | null | ✘ |
| VF-PW-08 | W4 | Q2 | null | ✘ |
| VF-PW-09 | W5 | Q1 | null | ✘ |
| VF-PW-10 | W5 | Q2 | null | ✘ |
| VF-PW-11 | W6 | Q1 | null | ✘ |
| VF-PW-12 | W6 | Q2 | null | ✘ |
| VF-PW-13 | W7 | Q1 | 29/02/2028 | ✘ |
| VF-PW-14 | W7 | Q2 | 29/02/2028 | ✘ |
| VF-PW-15 | W8 | Q1 | 30/04/2027 | ✘ |
| VF-PW-16 | W8 | Q2 | 30/04/2027 | ✘ |
| VF-PW-17 | W9 | Q1 | null | ✘ |
| VF-PW-18 | W9 | Q2 | null | ✘ |
| VF-PW-19 | W10 | Q1 | null | ✘ |
| VF-PW-20 | W10 | Q2 | null | ✘ |


---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números de las decisiones son los del apartado 1.

### 8.1 SS y SA (d1 a d8)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-DC-01 | d1 y d2 false; d3 true; d4 por las dos ramas (PENDIENTE_CITA y CITADA) | D1 E1 R1 | `[REP-1-2, REP-1-1, REP-2-1]` | PC1 | = SS-EU-01 |
| SS-DC-02 | d1 true | D5 E1 R1 | DI(dniMedico) | PC2 | = SS-EU-07 |
| SS-DC-03 | d2 true | D9 E1 R1 | UNM | PC2 | = SS-EU-11 |
| SS-DC-04 | d3 false: REP-1-2 (CITADA) queda fuera | D2 E2 R1 | `[REP-1-1, REP-2-1]` | PC1 | = SS-EU-02 |
| SA-DC-01 | d5, d6 y d7 false; d8 true (A2, A5) y false (A3 cancelada, A4 realizada) | F1 T1 C1 | `[A2, A5]` | PC1 | = SA-EU-01 |
| SA-DC-02 | d5 true | F3 T1 C1 | DI(desde) | PC1 | = SA-EU-11 |
| SA-DC-03 | d6 true | F1 T5 C1 | DI(hasta) | PC1 | = SA-EU-12 |
| SA-DC-04 | d7 true | F1 T3 C1 | DI(orden) | PC1 | = SA-EU-13 |

| Decisión | true | false |
|---|---|---|
| d1 `dniMedico == null \|\| dniMedico.trim().isBlank()` | SS-DC-02 | SS-DC-01 |
| d2 no es médico | SS-DC-03 | SS-DC-01 |
| d3 `estado == null \|\| resumen.estado == estado` | SS-DC-01 | SS-DC-04 |
| d4 `switch` del estado de la repetición | PENDIENTE_CITA en SS-DC-01 | CITADA en SS-DC-01 |
| d5 `desde == null` | SA-DC-02 | SA-DC-01 |
| d6 `hasta == null` | SA-DC-03 | SA-DC-01 |
| d7 hasta anterior a desde | SA-DC-04 | SA-DC-01 |
| d8 estado en {ASIGNADA, CONFIRMADA} | SA-DC-01 (A2) | SA-DC-01 (A3) |

d3, d4 y d8 se evalúan una vez por elemento, así que un solo caso con elementos distintos les da los dos valores. Ocho casos es el mínimo: d1, d2, d5, d6 y d7 acaban en excepción y cada una necesita su caso, d3 false necesita un filtro, y cada método necesita un caso que llegue al final.

### 8.2 Resto de unidades

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| MF-DC-01 | d1 true | P3 G1 | `[CITA-1]` | = MF-PW-05 |
| MF-DC-02 | d1 false | P2 G1 | `[]` | = MF-PW-03 |
| MM-DC-01 | d1 true (SEG-1, SEG-2) y false (SEG-3) | K1 R1 | `[SEG-1, SEG-2]` | = MM-PW-01 |
| KS-DC-01 | d1 true | S3 | `(true, "No hay solicitudes.", [])` | = KS-EU-03 |
| KS-DC-02 | d1 false y d2 true | S2 | `(true, "Se ha encontrado 1 solicitud.", [una])` | = KS-EU-02 |
| KS-DC-03 | d2 false | S1 | `(true, "Se han encontrado 2 solicitudes.", las dos)` | = KS-EU-01 |
| KA-DC-01 | d1 true | S3 | `(true, "No hay citas entre esas fechas.", [])` | = KA-EU-03 |
| KA-DC-02 | d1 false y d2 true | S2 | `(true, "Se ha encontrado 1 cita.", [una])` | = KA-EU-02 |
| KA-DC-03 | d2 false | S1 | `(true, "Se han encontrado 2 citas.", las dos)` | = KA-EU-01 |
| CS-DC-01 | d1 true | D3 E1 C1 | MEDICO_VACIO | = CS-EU-07 |
| CS-DC-02 | d1 y d2 false; d3 true; d4 false | D2 E1 C1 | TABLA(2) | = CS-EU-01 |
| CS-DC-03 | d2 true | D1 E1 C5 | SIN_CONEXION | = CS-EU-05 |
| CS-DC-04 | d3 false | D1 E1 C3 | VACIA+ERROR(servidor) | = CS-EU-03 |
| CS-DC-05 | d4 true | D1 E2 C2 | VACIA+MENSAJE | = CS-EU-02 |
| CA-DC-01 | d5 true | F2 T1 C1 | INCOMPLETAS | = CA-EU-07 |
| CA-DC-02 | d5, d6 y d7 false; d8 true; d9 false | F1 T1 C1 | TABLA(2) | = CA-EU-01 |
| CA-DC-03 | d6 true | F1 T3 C1 | INVERTIDAS | = CA-EU-09 |
| CA-DC-04 | d7 true | F1 T1 C5 | SIN_CONEXION | = CA-EU-05 |
| CA-DC-05 | d8 false | F1 T1 C3 | VACIA+ERROR(servidor) | = CA-EU-03 |
| CA-DC-06 | d9 true | F1 T2 C2 | VACIA+MENSAJE | = CA-EU-02 |
| HS-DC-01 | d1 «estado null» true y d2 false | B1 E1 L1 | RES(200) | = HS-EU-01 |
| HS-DC-02 | d1 false | B2 E2 L2 | RES(400) | = HS-EU-02 |
| HS-DC-03 | d2 true | B1 E1 L4 | EC | = HS-EU-04 |
| HA-DC-01 | d2 false | Y1 L1 | RES(200) | = HA-PW-01 |
| HA-DC-02 | d2 true | Y1 L4 | EC | = HA-PW-04 |
| VE-DC-01 | d1 true | Todos | null | = VE-EU-01 |
| VE-DC-02 | d1 false | PENDIENTE | `PENDIENTE` | = VE-EU-02 |
| VF-DC-01 | d2 true | W2 Q1 | 01/12/2026 | = VF-PW-03 |
| VF-DC-02 | d2 false | W1 Q1 | 01/12/2026 | = VF-PW-01 |
| VS-DC-01 | d3 «fecha prevista null» true | REP-1-1 con fecha null | columna vacía | = VS-EU-03 |
| VS-DC-02 | d3 false | REP-1-1 | `15/12/2026` | = VS-EU-02 |
| CT-DC-01 | d4 true | null | cadena vacía | = CT-EU-01 |
| CT-DC-02 | d4 false | 01/12/2026 | `01/12/2026` | = CT-EU-02 |
| CF-DC-01 | d5 true | null | null | = CF-EU-01 |
| CF-DC-02 | d5 false | `01/12/2026` | 01/12/2026 | = CF-EU-04 |

Las precondiciones y postcondiciones son las del caso al que remite cada fila. En W1 la fecha se elige en el selector: en una ventana que no se ha mostrado, el editor no recibe el texto, así que d2 es false y se usa el valor del selector (como en el CdU26). QF, SC, KC, CC, HU, VD, VG y VB no tienen `if`: sus caminos de excepción se cubren como salidas en el apartado 4.

---

## 9. MC/DC

Hay ocho decisiones con más de una condición. Para `n` condiciones bastan `n + 1` casos. Java evalúa en cortocircuito: en `A || B`, si A es true, B no se evalúa; en `A && B`, si A es false, B no se evalúa. En esas filas se pone «–».

### 9.1 SS · d1, `dniMedico == null || dniMedico.trim().isBlank()`

| Fila | A (null) | B (en blanco tras recortar) | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SS-MC-01 |
| 2 | false | true | true | B | SS-MC-02 |
| 3 | false | false | false | A y B | SS-MC-03 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 2 y 3.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-01 | Domina A | D5 E1 R1 | DI(dniMedico) | PC2 | = SS-EU-07 |
| SS-MC-02 | Domina B | D7 E1 R1 | DI(dniMedico) | PC2 | = SS-EU-09 |
| SS-MC-03 | Dominan A y B | D1 E1 R1 | `[REP-1-2, REP-1-1, REP-2-1]` | PC1 | = SS-EU-01 |

### 9.2 SS · d3, `estado == null || resumen.estado == estado`

| Fila | A (sin filtro) | B (mismo estado) | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true: se incluye | A | SS-MC-04 |
| 2 | false | true | true: REP-1-1 se incluye | B | SS-MC-05 |
| 3 | false | false | false: REP-1-2 queda fuera | A y B | SS-MC-05 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-04 | Domina A | D1 E1 R1 | `[REP-1-2, REP-1-1, REP-2-1]` | PC1 | = SS-EU-01 |
| SS-MC-05 | Domina B (fila 2) y dominan A y B (fila 3), en elementos distintos del mismo caso | D2 E2 R1 | `[REP-1-1, REP-2-1]` | PC1 | = SS-EU-02 |

La decisión se evalúa una vez por repetición, así que las filas 2 y 3 salen en el mismo caso: con E2, REP-1-1 (PENDIENTE) da la fila 2 y REP-1-2 (CITADA), la fila 3.

### 9.3 MF · d1, `!día.isBefore(desde) && !día.isAfter(hasta)`

| Fila | A (no es anterior a desde) | B (no es posterior a hasta) | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | false | – | false | A | MF-MC-01 |
| 2 | true | false | false | B | MF-MC-02 |
| 3 | true | true | true | A y B | MF-MC-03 |

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| MF-MC-01 | (false, –): domina A | P2 G1 | `[]` | = MF-PW-03 |
| MF-MC-02 | (true, false): domina B | P7 G1 | `[]` | = MF-PW-13 |
| MF-MC-03 | (true, true): dominan A y B | P3 G1 | `[CITA-1]` | = MF-PW-05 |

### 9.4 CS · d1, `dni == null || dni.isBlank()`

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CS-MC-01 | (true, –): domina A | D3 E1 C1 | MEDICO_VACIO | = CS-EU-07 |
| CS-MC-02 | (false, true): domina B | D4 E1 C1 | MEDICO_VACIO | = CS-EU-08 |
| CS-MC-03 | (false, false): dominan A y B | D2 E1 C1 | TABLA(2) | = CS-EU-01 |

### 9.5 CA · d5, `desde == null || hasta == null`

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-MC-01 | (true, –): domina A | F2 T1 C1 | INCOMPLETAS | = CA-EU-07 |
| CA-MC-02 | (false, true): domina B | F1 T4 C1 | INCOMPLETAS | = CA-EU-08 |
| CA-MC-03 | (false, false): dominan A y B | F1 T1 C1 | TABLA(2) | = CA-EU-01 |

### 9.6 VE · d1, `e == null || e es "Todos"`

| Fila | A (null) | B (Todos) | A o B | Caso |
|---|---|---|---|---|
| 1 | true | – | true | **imposible**: el desplegable no es editable y siempre tiene una opción (apartado 2) |
| 2 | false | true | true | VE-MC-01 |
| 3 | false | false | false | VE-MC-02 |

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VE-MC-01 | (false, true): domina B | Todos | null | = VE-EU-01 |
| VE-MC-02 | (false, false) | PENDIENTE | `PENDIENTE` | = VE-EU-02 |

A no se puede demostrar: la fila 1 no se puede provocar desde la vista.

### 9.7 VF · d2, `texto != null && !texto.isBlank()` (en `fechaEscrita`)

| Fila | A (hay texto) | B (no está en blanco) | A y B | Caso |
|---|---|---|---|---|
| 1 | false | – | false | **imposible**: el editor nunca devuelve null (apartado 2) |
| 2 | true | false | false | VF-MC-01 |
| 3 | true | true | true | VF-MC-02 |

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VF-MC-01 | (true, false): domina B | W1 Q1 | 01/12/2026 (del selector) | = VF-PW-01 |
| VF-MC-02 | (true, true) | W2 Q1 | 01/12/2026 (del texto) | = VF-PW-03 |

### 9.8 CF · d5, `texto == null || texto.isBlank()`

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CF-MC-01 | (true, –): domina A | null | null | = CF-EU-01 |
| CF-MC-02 | (false, true): domina B | tres espacios | null | = CF-EU-03 |
| CF-MC-03 | (false, false): dominan A y B | `01/12/2026` | 01/12/2026 | = CF-EU-04 |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SS | 108 | 12 | 36 | 4 | 5 (2 decisiones) |
| SA | 105 | 15 | 35 | 4 | — |
| SC | 8 | 4 | 4 | — | — |
| MF | 16, más `MIN` a `MAX` | 10 | 16 | 2 | 3 |
| QF | 6 | 6 | — | — | — |
| MM | 10 | 6 | 10 | 1 | — |
| KS / KA / KC | 7 / 6 / 2 | 7 / 6 / 2 | — | 3 / 3 / — | — |
| CS | 60 (27 posibles) | 9 | 30 | 5 | 3 |
| CA | 48 | 9 | 24 | 6 | 3 |
| CC | 4 | 3 | 4 | — | — |
| HS / HA / HU | 72 / 24 / 12 | 9 / 10 / 7 | 25 / 24 / 12 | 3 / 2 / — | — |
| VF | 20 | 11 | 20 | 2 | 2 (fila imposible) |
| VD / VE / VS / VG / VB | 3 / 4 / 3 / 3 / 3 | 3 / 4 / 3 / 3 / 3 | — | — / 2 / 2 / — / — | — / 2 (fila imposible) / — / — / — |
| CF / CT | 8 / 3 | 8 / 3 | — | 2 / 2 | 3 / — |
| **Total** | | **153** | **240** | **43** | **21** |

En las unidades de dos variables, los casos each use son un subconjunto de los pairwise. El documento tiene **411 identificadores** de casos T.4 (sin contar los 12 de integración, RT):

| Situación | Casos |
|---|---|
| ✔ Ya cubiertos por los tests actuales | 0 |
| ◐ Cubiertos en parte | 0 |
| = Repiten las entradas de otro caso | 105 |
| ✘ Sin cubrir | 306 |
| **Por implementar (✘)** | **306** |

Hay 2 casos marcados con ⚠ (los de PX-1).

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos. Solo queda por probar lo excluido en el apartado 2.
- **Pairwise:** todos los pares posibles. En SS son 75 pares en 36 casos, frente a 108 del producto cartesiano; en SA, las 35 combinaciones de las dos fechas con 71 pares.
- **Decisiones:** las 31 decisiones de las unidades incluidas dan true y false, con 43 casos (4 en SS, 4 en SA, 1 en MF, 1 en MM, 2 en KS, 2 en KA, 4 en CS, 5 en CA, 2 en HS, 1 en HA, 1 en VE, 1 en VF, 1 en VS, 1 en CT y 1 en CF).
- **MC/DC:** las 8 decisiones compuestas, con `n + 1` casos cada una, salvo las filas imposibles de 9.6 y 9.7. En las decisiones de una sola condición, la cobertura de decisiones ya equivale a MC/DC.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Sin reloj.** El servicio no depende de la fecha actual (SU-5), así que los casos no necesitan fijar «ahora», a diferencia del CdU26.
- **Fechas por días.** La agenda se pide por días y el repositorio compara solo el día. Por eso los límites de SA son de un día y los de MF, de un minuto alrededor de las 00:00 y las 23:59.
- **Lista blanca de estados.** La agenda solo muestra ASIGNADA y CONFIRMADA, como la lista blanca del CdU26. A3 (CANCELADA) y A4 (REALIZADA) están en todos los casos con C1 para comprobarlo.
- **Validación repartida.** La forma de las fechas se valida en la vista (conversor estricto) y en la ruta (`LocalDate.parse`, que también es estricto); el contenido, en el servidor. Las fechas imposibles se prueban en la vista (CF y VF) y en la URL (RT-08).
- **Repositorio con dos implementaciones.** La de memoria y la de MySQL deben devolver lo mismo. La consulta no se ejecuta en un test unitario, pero los parámetros sí se comprueban: así sale PX-1.
- **Fallos de persistencia.** El servicio no los trata (R3 y C3); el controlador del servidor tampoco, a propósito, para que la ruta responda 500 (KS-EU-06 y KA-EU-05).
- **Lo aprendido en el CdU22 y el CdU26.** El cliente HTTP ya convierte la respuesta nula y la URL sin esquema en `ErrorComunicacionException`, y la ventana ya usa el conversor estricto. Por eso los valores que allí eran posibles fallos (PX-1, PX-3 y PX-4 del CdU26) aquí son casos de conjetura de errores sin ⚠.

---

## 11. Suposiciones del equipo

El contrato (Javadoc de las interfaces), RF-10 y D-019 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. Las suposiciones SU no destapan un fallo: dejan escrito lo que se ha supuesto para poder escribir el oráculo. Las «Acordadas» son decisiones del equipo tomadas antes del diseño; las «Aceptadas», propuestas al diseñar y aceptadas por el equipo después.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SU-1 | Qué solicitudes ve el médico | Solo las de seguimiento (CdU13), una por repetición. Las diagnósticas del CdU12 no aparecen hasta que el CdU12 guarde el médico (`TODO(CdU12)`) | D-019: `SolicitudPrueba` y la tabla `solicitud` no guardan el médico, y se ha decidido no cambiar el esquema ni el CdU12 | Acordada |
| SU-2 | Qué devuelve el filtro CANCELADA | Siempre una lista vacía. **No es un posible fallo** | Las repeticiones de seguimiento solo pueden estar PENDIENTE_CITA o CITADA; el CdU27 cancela citas y solicitudes diagnósticas, que el CdU14 todavía no muestra (SU-1). El filtro se mantiene para cuando estén | Aceptada |
| SU-3 | De quién es la agenda | De todas las salas y de todos los médicos: no se filtra por médico | RF-10 habla de «las agendas de realización disponibles», y la cita no guarda el médico que pidió la prueba | Acordada |
| SU-4 | Cómo se traduce el estado de una repetición | PENDIENTE_CITA → PENDIENTE; CITADA → CITADA | Así el filtro usa el mismo `EstadoSolicitud` que las solicitudes diagnósticas | Acordada |
| SU-5 | Si la agenda puede empezar en el pasado o tiene un rango máximo | Sí puede, y no hay máximo. Solo se exige que las fechas estén y no estén invertidas | El enunciado no lo dice y no se inventan reglas. Por eso el servicio no tiene reloj | Acordada |
| SU-6 | Orden de las solicitudes con la misma fecha prevista | Por id (REP-1-1 antes que REP-2-1) | El contrato solo dice «ordenadas por fecha prevista»; sin un segundo criterio, el orden dependería del repositorio y el oráculo no sería exacto | Aceptada |
| SU-7 | Si `buscarPorMedico` recorta el DNI | No: con espacios no encuentra nada (MM, K5) | Igual que `buscarPorPaciente` del CdU13. Recortar y pasar a mayúsculas lo hace el servicio, como el CdU13 al guardar | Aceptada |
| SU-8 | Qué hace el cliente HTTP con `dniMedico` null | Lanza `NullPointerException` sin enviar nada (HS-EU-09). **No es un posible fallo** | Es una precondición: el único llamador, el controlador del cliente, no llama si el DNI está vacío (d1). Como en el CdU26 con los datos null | Aceptada |
| SU-9 | Cómo se escriben los años de más de 4 cifras en la ventana | Solo con signo: `01/01/+10000` se lee y `01/01/10000` da null (la vista pide revisar las fechas); al mostrarlos se escriben `01/01/+10000` | Es lo que hace `dd/MM/yyyy` con resolvedor estricto en el JDK (comprobado al diseñar). Una agenda no llega a esos años, así que no se considera un fallo | Aceptada |
| SU-10 | Cómo se escribe el estado en la URL | Sin distinguir mayúsculas (`pendiente` vale); un estado que no existe responde 400 «La petición de consulta no tiene un formato válido.» | El cliente siempre lo envía en mayúsculas; la ruta es tolerante con lo que se escribe a mano, como el DNI | Aceptada |
| SU-11 | Cómo se muestra una consulta correcta sin resultados | Tabla vacía y el mensaje del servidor como aviso, no como error | Como en el CdU11 | Aceptada |
| SU-12 | Orden de dos citas de la agenda a la misma hora en salas distintas | No se fija | El contrato solo dice «ordenadas por fecha y hora». Los datos de prueba no tienen dos citas a la misma hora | Aceptada |

---

## Anexo A. Posibles fallos

PX-1 se encontró al diseñar los valores límite de QF, comprobando con el JDK qué hace `java.sql.Date.valueOf` con los extremos de `LocalDate`. El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | `CitaRepositorioMySql.buscarEntreFechas` convierte las fechas con `java.sql.Date.valueOf`, que con años fuera de su rango da otra fecha: `LocalDate.MIN` se envía como un `Date` que se imprime 7565-03-15 (leído con `toLocalDate()`, +169087565-03-15) y `LocalDate.MAX` como 4628-12-09. Con `MIN` a `MAX` la consulta pide un intervalo invertido y no devuelve ninguna cita, mientras que el repositorio en memoria las devuelve todas | El intervalo enviado contiene el pedido: con `MIN` el primer parámetro no es posterior a 1000-01-01 y con `MAX` el segundo no es anterior a 9999-12-31 (el rango del tipo `DATE` de MySQL) | `CitaRepositorio.buscarEntreFechas`: «citas cuyo día está entre las dos fechas, ambas incluidas»; las dos implementaciones de la interfaz deben devolver lo mismo (SA-EU-07 en memoria). La ruta acepta esas fechas (`LocalDate.parse` admite años de 9 cifras), así que se pueden pedir | QF-EU-05 y QF-EU-06 |

No se ha encontrado ningún otro posible fallo al leer el código. Los que se conjeturaron y resultaron no serlo se han dejado como suposiciones: el filtro CANCELADA (SU-2), `dniMedico` null en el cliente HTTP (SU-8) y los años de 5 cifras en la ventana (SU-9). La respuesta nula o vacía del servidor y la URL sin `http://` ya se tratan como error de comunicación (HS-EU-04, HS-EU-05 y HU-PW-09 y 11), porque el CdU14 se ha escrito con las correcciones de PX-3 y PX-4 del CdU26.

## Anexo B. Implementación (fase 3)

- Todos los casos son ✘ y se implementan en clases nuevas terminadas en `CdU14Test`, en el mismo paquete que la clase probada. De los tests de otros casos de uso solo se ha cambiado lo imprescindible para que compilen, en la fase 1: el método nuevo (`buscarPorMedico` o `buscarEntreFechas`) en los dobles de `ControladorSolicitudSeguimientoTest`, `CasoSeguimiento`, `ServicioConsultaSeguimientoImplCdU11Test`, `ServicioSolicitudSeguimientoImplCdU13Test` y `RutasCitasErrorTest`. Nada más de esos tests. Los «= ID» se implementan una sola vez, y el caso que los implementa lo indica en su nombre (por ejemplo, `SS-EU-01 = SS-PW-01 = SS-DC-01`).
- Los casos se agrupan con `@Nested` como en el CdU22 y el CdU26: `EachUse` y `Pairwise`. No hay grupos `Decisiones` ni `McDc`, porque todos sus casos repiten entradas de each use o de pairwise (apartados 8 y 9). Los ⚠ van en métodos aparte (`posibleFalloPx1...`). Cada test lleva en `@DisplayName` el id de su caso.
- Los pairwise de SS, SA, CS, CA y HS se leen con `@CsvFileSource` (delimitador `|`), sin los casos que repiten each use: en `servidor/src/test/resources/cdu14/`, `ss-pairwise.csv` (27 casos) y `sa-pairwise.csv` (26); en `cliente/src/test/resources/cdu14/`, `cs-pairwise.csv` (22), `ca-pairwise.csv` (16) y `hs-pairwise.csv` (19). Los de las demás unidades van en `@CsvSource`.
- Clases del servidor: `ServicioConsultaEstadoImplCdU14Test` (SS, SA y SC), `CitaRepositorioEnMemoriaCdU14Test` (MF), `CitaRepositorioMySqlCdU14Test` (QF), `SolicitudSeguimientoRepositorioEnMemoriaCdU14Test` (MM) y `ControladorConsultaEstadoCdU14Test` (KS, KA y KC). Auxiliar: `CasoConsultaEstado`, que traduce los códigos de los apartados 4.1 y 4.2. Además, `RutasConsultaEstadoTest` con los casos RT (integración).
- Clases del cliente: `ControladorConsultarEstadoImplCdU14Test` (CS, CA y CC), `ClienteConsultaEstadoHttpCdU14Test` (HS, HA y HU), con el `HttpClientFalso` del paquete `cita` (ya acepta GET), y `VentanaConsultarEstadoCdU14Test` (VF, VD, VE, VS, VG, VB, CF y CT).
- Dobles: repositorios en memoria que fallan cuando se les indica (R3 y C3); `RegistroMedicosSimulado` real; Mockito para JDBC; `HttpClientFalso` para el servidor; vista y cliente hechos a mano para el controlador del cliente; servicio hecho a mano para el controlador del servidor.
- Los tests de la ventana se omiten donde no hay pantalla (`JavaFxEnTests`), así que su cobertura se mira en el informe local.

### JaCoCo en rutas con caracteres no ASCII

Como en el CdU22, el CdU13 y el CdU26, en la carpeta local, cuya ruta contiene `3º`, JaCoCo no mide nada. Los datos de cobertura son de una copia en una ruta sin `º`.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Con el código tal como quedó en la fase 1, `mvn test -Dmaven.test.failure.ignore=true` ejecuta los dos módulos:

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 2.594 (2.447 anteriores y 147 nuevos) | 2.575 | 2 | 17 (anteriores, de otros casos de uso) |
| cliente | 1.956 (1.786 anteriores y 170 nuevos) | 1.956 | 0 | 0 |
| **Total** | **4.550** (4.233 anteriores y **317** nuevos) | **4.531** | **2** | **17** |

Los 317 tests nuevos implementan los 306 casos ✘ y los 12 casos de integración RT. Son 317 y no 318 porque VB-EU-01 a 03 van en un solo test, y hay un test más que comprueba que la opción inicial del estado es «Todos». Los 2 que fallan son exactamente los casos ⚠ de PX-1. No falla ningún otro caso, y ningún test anterior del proyecto:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-1 | 2: QF-EU-05 y QF-EU-06 | Con `LocalDate.MIN`, el primer parámetro llegaba como el año +169087565 (`Date.valueOf` no admite ese año), que es posterior a 1000-01-01; con `MAX` a la vez, el intervalo enviado quedaba invertido |

No ha aparecido ningún posible fallo nuevo al ejecutar. Las conjeturas que no eran fallos (SU-2, SU-8 y SU-9, la respuesta nula o vacía del servidor, la URL sin `http://`, las fechas imposibles en la vista y en la URL) dan el resultado esperado.

### Fallos corregidos

Las entradas y los oráculos de los tests no se han cambiado.

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PX-1 | Incumple el contrato de `CitaRepositorio.buscarEntreFechas` («citas cuyo día está entre las dos fechas»), y las dos implementaciones deben devolver lo mismo | `CitaRepositorioMySql.buscarEntreFechas` limita `desde` y `hasta` al rango del tipo `DATE` de MySQL (1000-01-01 a 9999-12-31) con el método privado `enRangoMySql` antes de convertirlas con `Date.valueOf`. No cambia el esquema. Ninguna cita guardada puede estar fuera de ese rango, así que el resultado es el mismo que con el intervalo pedido | QF-EU-05 y QF-EU-06 |

### Fallos sin corregir: tests desactivados

Ninguno. El CdU14 no tiene ningún test con `@Disabled`.

### Qué cambia la corrección en el diseño

Los apartados 1 a 10 describen el código anterior a la corrección. La corrección añade dos decisiones de una sola condición en `CitaRepositorioMySql` (unidad QF), en el método privado `enRangoMySql`, que se ejecuta una vez con cada fecha:

| Unidad | Decisión | true | false |
|---|---|---|---|
| QF | nueva: la fecha es anterior a 1000-01-01 | QF-EU-05 y QF-EU-06 (desde = `MIN`) | QF-EU-01 |
| QF | nueva: la fecha es posterior a 9999-12-31 | QF-EU-05 (hasta = `MAX`) | QF-EU-01 y QF-EU-06 |

Las dos tienen una sola condición, así que no necesitan MC/DC. Con ellas, QF pasa a tener 2 decisiones y 3 casos de decisiones, que repiten entradas de each use. No hace falta ningún caso nuevo.

### Surefire (segunda ejecución)

`mvn verify` termina en **BUILD SUCCESS**, sin ignorar fallos de test.

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 2.594 (2.447 anteriores y 147 nuevos) | 2.577 | 0 | 17 (anteriores) |
| cliente | 1.956 (1.786 anteriores y 170 nuevos) | 1.956 | 0 | 0 |
| **Total** | **4.550** (4.233 anteriores y **317** nuevos) | **4.533** | **0** | **17** |

«Ejecutados» incluye los omitidos, como en Surefire.

| Clase nueva | Ejecutados | Fallan | Omitidos |
|---|---|---|---|
| `ServicioConsultaEstadoImplCdU14Test` | 87 | 0 | 0 |
| `CitaRepositorioEnMemoriaCdU14Test` | 17 | 0 | 0 |
| `CitaRepositorioMySqlCdU14Test` | 6 | 0 | 0 |
| `SolicitudSeguimientoRepositorioEnMemoriaCdU14Test` | 10 | 0 | 0 |
| `ControladorConsultaEstadoCdU14Test` | 15 | 0 | 0 |
| `RutasConsultaEstadoTest` (integración) | 12 | 0 | 0 |
| `ControladorConsultarEstadoImplCdU14Test` | 60 | 0 | 0 |
| `ClienteConsultaEstadoHttpCdU14Test` | 64 | 0 | 0 |
| `VentanaConsultarEstadoCdU14Test` | 46 | 0 | 0 |

### JaCoCo (segunda ejecución, copia sin `º`)

Cobertura que dan **solo los tests del CdU14** (`-Dtest='*CdU14Test,RutasConsultaEstadoTest'`). Con todos los tests del proyecto salen los mismos números en estas clases.

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioConsultaEstadoImpl` (crítica) | 36/36 (100 %) | 18/18 (100 %) |
| servidor | `ControladorConsultaEstado` | 21/21 (100 %) | 8/8 (100 %) |
| servidor | `RutasConsultaEstado` (excluida; la cubre `RutasConsultaEstadoTest`) | 36/36 (100 %) | 10/12 (83 %) |
| servidor | `CitaRepositorioMySql.buscarEntreFechas` y `enRangoMySql` | 11/11 y 3/3 (100 %) | 2/2 y 4/4 (100 %) |
| servidor | `CitaRepositorioEnMemoria.buscarEntreFechas` | 3/3 (100 %) | sin ramas en el método |
| servidor | `SolicitudSeguimientoRepositorioEnMemoria.buscarPorMedico` | 3/3 (100 %) | sin ramas en el método |
| cliente | `ControladorConsultarEstadoImpl` | 44/44 (100 %) | 22/22 (100 %) |
| cliente | `ClienteConsultaEstadoHttp` | 31/33 (94 %) | 4/4 (100 %) |
| cliente | `VentanaConsultarEstado` | 78/87 (90 %) | 12/14 (86 %) |
| cliente | `VentanaConsultarEstado.ConversorFecha` | 6/6 (100 %) | 6/6 (100 %) |
| ambos | `ResultadoConsultaSolicitudes` y `ResultadoConsultaAgenda` | 100 % | 1/2 (50 %) |
| ambos | `SolicitudMedico` | 100 % | sin ramas |

Lo que falta:
- **`VentanaConsultarEstado`:** los diálogos (`mostrarMensaje`, `mostrarError` y `mostrarDialogo`, 9 líneas) y las dos filas imposibles de 9.6 y 9.7 (`e == null` en `obtenerEstado` y `texto != null` false en `fechaEscrita`). Todo está excluido en el apartado 2.
- **`ClienteConsultaEstadoHttp`:** el constructor de un parámetro (2 líneas), que crea un `HttpClient` real y solo usa `AplicacionCliente`. No tiene caso: HU prueba el constructor con el `HttpClient` inyectado.
- **`RutasConsultaEstado`:** la rama «parámetro en blanco» de `estado` y de `fecha` (por ejemplo `?estado=`), que no está entre los casos RT. La clase está excluida del diseño T.4.
- **Records `Resultado...`:** la rama de la lista null del constructor compacto. Los records están excluidos en el apartado 2.

Módulo completo, con el código de todos los casos de uso: servidor, 90,9 % de LINE y 81,5 % de BRANCH; cliente, 85,7 % y 89,8 %. Las reglas del `pom.xml` se cumplen.


## Integración CdU38
En producción, /medicos/{dniMedico}/solicitudes compara la ruta con el DNI funcional de la sesión. /agenda filtra las citas por los identificadores de solicitudes diagnósticas y de seguimiento del médico autenticado. Las pruebas directas de rutas sin RutasAutenticacion documentan el contrato legado y no acreditan por sí solas la seguridad de producción.