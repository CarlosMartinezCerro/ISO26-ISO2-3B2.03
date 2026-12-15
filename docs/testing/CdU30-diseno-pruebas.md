# CdU30 · Gestionar prioridades: diseño de las pruebas

Requisito: RF-21, el sistema debe permitir al personal administrativo gestionar prioridades. Actor: personal administrativo.
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 2) y resultados de la ejecución (fase 4, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que cambia la corrección está en el anexo C. Todos los datos de pacientes, médicos y solicitudes son ficticios (RGPD).

**Estructura del código.** El diseño es el de la rama `feature/CdU30-Gestionar-prioridades`, con la estructura de paquetes de `develop`: el modelo está en `solicitud` (servidor y cliente), como el CdU12 y el CdU29; los controladores en `controlador` y las vistas en `vista`. El CdU30 gestiona solo las solicitudes diagnósticas (`SolicitudPrueba`, CdU12) PENDIENTES; las de seguimiento siguen en el CdU29 (SU-1). Para ordenar por antigüedad se añadió `fechaSolicitud` a `SolicitudPrueba` y la columna `fecha_solicitud` (SU-2), y cada cambio se registra con su motivo en `CambioPrioridadRepositorio` (SU-5), como las cancelaciones del CdU27. Al hacerlo se corrigió `SolicitudPrueba.conPrioridad`, que perdía el médico de la solicitud (código del CdU29).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`I1`, `M3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `M1` de SP no es `M1` de VD.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Los posibles fallos se numeran `PX-1`, `PX-2`..., como en el CdU14 y el CdU26. Las suposiciones que no son un posible fallo se numeran `SU-1`, `SU-2`... (apartado 11). Ni `PX` ni `SU` son unidades.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo; **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez. El CdU30 todavía no tiene ningún test, así que no hay ✔ ni ◐.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da el código al diseñar los casos.
- `␣` es un espacio y `\u0001` un carácter de control. `H` es el instante de referencia del reloj, el 05/12/2026 a las 10:00. `200a` es la letra `a` repetida 200 veces.

**Códigos de los resultados**

| Código | Significado |
|---|---|
| `OK(p)` | Devuelve la solicitud con la prioridad `p` y el resto de campos igual (también el médico y la fecha) |
| `DI(x)` | `DatosPrioridadInvalidosException` cuyo mensaje contiene `x`: `id`, `prioridad` («La prioridad es obligatoria»), `motivo` («El motivo del cambio es obligatorio»), `longitud` («más de 200 caracteres») o `misma` («ya tiene la prioridad») |
| `SNE` / `SNP` | `SolicitudNoEncontradaException` / `SolicitudNoPendienteException` |
| `ISE` / `IAE` / `NPE` | `IllegalStateException` / `IllegalArgumentException` / `NullPointerException` que la unidad deja pasar |
| `EC` / `EC+INT` | `ErrorComunicacionException` / la misma, y el hilo queda marcado como interrumpido |
| `RES(n)` | El cliente HTTP devuelve el resultado leído de una respuesta con código `n` |
| `[...]` | Lista devuelta, en ese orden (ids de las solicitudes del apartado 4.2) |
| `TABLA(2)`, `VACIA+MENSAJE`, `VACIA+ERROR(servidor)`, `SIN_CONEXION`, `EXITO+TABLA`, `EXITO+SIN_CONEXION`, `ERROR(servidor)`, `INCOMPLETOS`, `MOTIVO_LARGO` | Lo que muestra la vista del cliente (apartado 4.8) |
| `DATOS` / `NULO` | `obtenerDatosCambio` devuelve los datos esperados / devuelve null |

---

## 1. Pseudocódigo

### 1.1 `ServicioGestionPrioridadesImpl`

```
constructor(solicitudes, cambios)        -> constructor(solicitudes, cambios, reloj del sistema)
constructor(solicitudes, cambios, reloj)
    si alguno es null -> NullPointerException

consultarPendientes(filtro)
    para cada solicitud de solicitudes.buscarPorEstado(PENDIENTE):
        d9: si filtro == null || solicitud.prioridad == filtro -> se incluye
    ordenar por prioridad (URGENTE, PREFERENTE, ORDINARIO), después por fechaSolicitud
        (la más antigua primero; las que no tienen fecha al final) y después por id
    devolver la lista

cambiarPrioridad(idSolicitud, nuevaPrioridad, motivo)
    d1: si idSolicitud == null || idSolicitud.trim().isBlank() -> DatosPrioridadInvalidosException("... id ...")
    d2: si nuevaPrioridad es null -> DatosPrioridadInvalidosException("La prioridad es obligatoria.")
    d3: si motivo == null || motivo.trim().isBlank() -> DatosPrioridadInvalidosException("El motivo del cambio es obligatorio.")
    motivo <- motivo recortado
    d4: si motivo tiene más de 200 caracteres -> DatosPrioridadInvalidosException("... más de 200 caracteres.")
    id <- idSolicitud recortado
    solicitud <- solicitudes.buscarPorId(id)
    d5: si no hay solicitud -> SolicitudNoEncontradaException
    d6: si solicitud.estado no es PENDIENTE -> SolicitudNoPendienteException
    d7: si solicitud.prioridad == nuevaPrioridad -> DatosPrioridadInvalidosException("... ya tiene la prioridad ...")
    actualizada <- solicitud.conPrioridad(nuevaPrioridad)
    solicitudes.guardar(actualizada)
    intentar cambios.guardar(CambioPrioridad(id, prioridad anterior, nuevaPrioridad, motivo, ahora))
    d8: si falla -> solicitudes.guardar(solicitud) (vuelve a su prioridad) y se relanza la excepción
    devolver actualizada
```

### 1.2 Lo que cambia el CdU30 en el CdU12 (`SolicitudPrueba`, `ServicioSolicitudesImpl` y `SolicitudRepositorioMySql`)

```
SolicitudPrueba(id, dniPaciente, dniMedico, tipoPrueba, prioridad, estado, fechaSolicitud)
    constructores de 6 y 5 parámetros -> fechaSolicitud null (y dniMedico null en el de 5)
    conEstado(e)    -> la misma solicitud con estado e, conservando el médico y la fecha
    conPrioridad(p) -> la misma solicitud con prioridad p, conservando el médico y la fecha
                       (antes usaba el constructor de 5 parámetros y perdía el médico)

ServicioSolicitudesImpl(solicitudes[, medicos[, reloj]])  -> sin reloj, el del sistema; reloj null -> NullPointerException
    solicitar(...) -> la solicitud se crea con fechaSolicitud = ahora (reloj)

SolicitudRepositorioMySql
    guardar: INSERT ... fecha_solicitud (parámetro 7)  dq1: si la fecha es null -> se envía null
    lectura: fecha_solicitud                            dq2: si la columna es null -> fechaSolicitud null
```

### 1.3 `CambioPrioridadRepositorioEnMemoria` y `CambioPrioridadRepositorioMySql`

```
EnMemoria.guardar(cambio)        -> si cambio es null, NullPointerException; si no, se añade al final
EnMemoria.buscarPorSolicitud(id) -> dm: los cambios cuyo idSolicitud es id, en el orden en que se guardaron

MySql.guardar(cambio)            -> INSERT INTO cambio_prioridad (id_solicitud, prioridad_anterior,
                                    prioridad_nueva, motivo, fecha_cambio) VALUES (?, ?, ?, ?, ?)
MySql.buscarPorSolicitud(id)     -> SELECT ... WHERE id_solicitud = ? ORDER BY fecha_cambio, id
cada SQLException -> IllegalStateException con un mensaje sin detalles
```

### 1.4 `ControladorGestionPrioridades`

```
constructor(servicio): si servicio es null -> NullPointerException

consultarPendientes(filtro)
    lista <- servicio.consultarPendientes(filtro)
    d1: si la lista está vacía -> "No hay solicitudes pendientes."
        d2: si tiene 1 -> "Se ha encontrado 1 solicitud pendiente."; si no -> "Se han encontrado <n> solicitudes pendientes."
    devolver (true, mensaje, lista)
    (IllegalStateException no se captura: RutasGestionPrioridades responde 500)

cambiarPrioridad(idSolicitud, datos)
    intentar solicitud <- servicio.cambiarPrioridad(idSolicitud, datos.prioridad, datos.motivo)
        devolver (true, "Prioridad de la solicitud <id> cambiada a <prioridad>.")
    si DatosPrioridadInvalidosException o SolicitudNoPendienteException -> devolver (false, mensaje de la excepción)
    (SolicitudNoEncontradaException e IllegalStateException no se capturan: la ruta responde 404 y 500)
```

### 1.5 `ControladorGestionarPrioridadesImpl` (cliente)

```
constructor(vista, cliente): si alguno es null -> NullPointerException

consultarPendientes()
    filtro <- vista.obtenerFiltro()
    intentar mostrar(consultar())
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

cambiarPrioridad()
    datos <- vista.obtenerDatosCambio()
    d4: si datos es null -> vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS); fin
    d5: si el motivo recortado tiene más de 200 caracteres -> vista.mostrarError(MENSAJE_MOTIVO_LARGO); fin
    intentar resultado <- cliente.cambiarPrioridad(datos)
        d6: si resultado es null -> como sin conexión
        d7: si no es correcto -> vista.mostrarError(mensaje); fin
        vista.mostrarExito(mensaje); mostrar(consultar())     (con el último filtro)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

consultar()
    resultado <- cliente.consultarPendientes(filtro)
    d1: si resultado es null -> ErrorComunicacionException
mostrar(resultado)
    d2: si es correcto -> vista.mostrarSolicitudes(lista)
            d3: si la lista está vacía -> vista.mostrarMensaje(mensaje)
        si no -> vista.mostrarSolicitudes([]); vista.mostrarError(mensaje)
```

### 1.6 `ClienteGestionPrioridadesHttp` (cliente)

```
constructor(url[, http]): si url o http es null -> NullPointerException; quita las barras finales de url

consultarPendientes(prioridad)
    d1: si prioridad es null -> GET url + "/solicitudes/prioridades"; si no -> ... + "?prioridad=" + prioridad codificada
    devolver leer(cuerpo) (el servidor responde con el resultado con 200, 400 y 500)

cambiarPrioridad(datos)
    PUT url + "/solicitudes/" + id codificado + "/prioridad" con {"prioridad", "motivo"}
    devolver leer(cuerpo) (200, 400, 404 y 500)

en los dos: IOException o IllegalArgumentException (URL mal formada) -> ErrorComunicacionException;
            InterruptedException -> ErrorComunicacionException y marca el hilo como interrumpido
leer(cuerpo): d2: si el valor leído es null -> ErrorComunicacionException
```

### 1.7 `VentanaGestionarPrioridades` (cliente)

```
obtenerFiltro()
    e <- opción del filtro (Todas, URGENTE, PREFERENTE u ORDINARIO)
    d1: si e == null || e es "Todas" -> null; si no -> e

obtenerDatosCambio()
    solicitud <- fila seleccionada; prioridad <- nueva prioridad elegida; motivo <- texto del motivo recortado
    d2: si solicitud == null || prioridad == null || motivo está vacío -> null
    devolver (solicitud.id, prioridad, motivo)

mostrarSolicitudes(lista) -> filas; columnas Solicitud, Paciente, Tipo de prueba, Prioridad,
                             Fecha de solicitud (d3: vacía si es null; si no dd/MM/yyyy HH:mm) y Estado
alPulsarConsultar(acción) / alPulsarCambiar(acción) -> las ejecutan sus botones
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, servicio, JDBC, `HttpClient`, cliente o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioGestionPrioridadesImpl` (**método crítico**) | `cambiarPrioridad` | SP |
| servidor | `ServicioGestionPrioridadesImpl` | `consultarPendientes` / constructores | SC / SK |
| servidor | `CambioPrioridadRepositorioEnMemoria` | `guardar` y `buscarPorSolicitud` | MC |
| servidor | `CambioPrioridadRepositorioMySql` | `guardar`, `buscarPorSolicitud` y constructor | QC |
| servidor | `SolicitudRepositorioMySql` (lo que añade el CdU30) | `guardar` y lectura con `fecha_solicitud` | QS |
| servidor | `SolicitudPrueba` (lo que cambia el CdU30) | constructores, `conPrioridad` y `conEstado` | SR |
| servidor | `ServicioSolicitudesImpl` (lo que añade el CdU30) | `solicitar` con reloj y constructores | SS |
| servidor | `ControladorGestionPrioridades` | `consultarPendientes` / `cambiarPrioridad` / constructor | KQ / KP / KK |
| cliente | `ControladorGestionarPrioridadesImpl` | `consultarPendientes` / `cambiarPrioridad` / constructor | CQ / CP / CC |
| cliente | `ClienteGestionPrioridadesHttp` | `consultarPendientes` / `cambiarPrioridad` / constructores | HQ / HP / HU |
| cliente | `VentanaGestionarPrioridades` | `obtenerFiltro` / `obtenerDatosCambio` / `mostrarSolicitudes` / botones | VF / VD / VS / VB |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa. Al corregir PX-1 se añadieron tres unidades más, MP, IP y QP (`cambiarPrioridadPendiente` en memoria, en la versión `default` de la interfaz y en MySQL); están en el anexo C.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioGestionPrioridades`, `CambioPrioridadRepositorio`, `SolicitudRepositorio`, `ClienteGestionPrioridades`, `ControladorGestionarPrioridades`, `VistaGestionarPrioridades` y `Rutas` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `CambioPrioridad`, `DatosCambioPrioridad`, `ResultadoCambioPrioridad` y `ResultadoConsultaPrioridades` (en los dos módulos) y el `SolicitudPrueba` del cliente | Solo contienen datos. Aparecen como entradas y salidas de los casos. |
| Excepciones `DatosPrioridadInvalidosException`, `SolicitudNoEncontradaException`, `SolicitudNoPendienteException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida y tiene al menos un caso que la provoca. |
| `RutasGestionPrioridades` | Sus métodos son privados y solo se alcanzan arrancando Javalin y enviando HTTP: es una prueba de integración, no unitaria, como en el CdU22, el CdU26 y el CdU14. Tendrá su `RutasGestionPrioridadesTest` (fase 3), con los casos RT del apartado 6.4. |
| Las consultas SQL de `CambioPrioridadRepositorioMySql` y `SolicitudRepositorioMySql` | Los tests unitarios sustituyen la base de datos por dobles de JDBC: comprueban la consulta y los parámetros que se envían, no lo que hace MySQL. |
| Constructores sin parámetros de los repositorios MySQL y la lectura de variables de entorno | Dependen del entorno del proceso, como en el CdU22. |
| El resto de métodos de `SolicitudRepositorioMySql`, `ServicioSolicitudesImpl` y `SolicitudPrueba` | Son del CdU12, el CdU15 y el CdU29 y tienen sus tests. Solo se prueba lo que añade o cambia el CdU30. |
| `VentanaGestionarPrioridades.mostrarMensaje`, `mostrarExito`, `mostrarError` y `mostrarDialogo` | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana (constructor, textos y posiciones) | No tiene decisiones ni una salida que el requisito defina. Se ejecuta en todos los casos de la ventana. |
| `alPulsar...(null)`, `setText(null)` y `setValue(null)` en el filtro | Ningún usuario puede provocarlos. Por eso la condición `e == null` de `obtenerFiltro` no puede ser true (apartado 9). |
| `ControladorGestionPrioridades.cambiarPrioridad` con `datos` null | Su único llamador, `RutasGestionPrioridades`, responde 400 antes si el cuerpo no se puede leer o es `null`. |
| `ControladorGestionarPrioridadesImpl.cambiarPrioridad` con un motivo null | `obtenerDatosCambio` nunca devuelve datos con el motivo null. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |
| Solicitudes de seguimiento | No las gestiona el CdU30 (SU-1). |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SP | `idSolicitud` (I), `nuevaPrioridad` (P), `motivo` (M) | `solicitudes`, `cambios` y `reloj` inyectados | **La solicitud SOL-001**: su estado (E) y su prioridad actual (A). **Los repositorios** (R): funcionan, fallan en un punto o cambian entre la búsqueda y el guardado |
| SC | `filtro` (F) | `solicitudes` | Solicitudes guardadas o fallo (B) |
| SK | `solicitudes`, `cambios`, `reloj` | — | — |
| MC / QC | el cambio / el id | lista interna / `dataSource` | Cambios guardados; respuesta de la base de datos |
| QS / SR / SS | la solicitud / sus campos / los datos y el reloj | — | Respuesta de la base de datos |
| KQ / KP | `filtro` / `idSolicitud` y `datos` | `servicio` | Respuesta del servicio (S) |
| CQ | — | `vista` y `cliente` | Filtro de la vista (F); respuesta del cliente (C) |
| CP | — | los mismos; último filtro consultado | Datos de la vista (D); respuesta al cambio (C); respuesta al refresco (R) |
| HQ / HP | `prioridad` (F) / `datos` (Y) | URL y `http` | Respuesta del servidor o fallo de red (L) |
| HU | `urlServidor` (U), `http` (H) | — | — |
| VF / VD / VS / VB | — / — / la lista / la acción | opción del filtro / selección (S), nueva prioridad (P) y motivo (M) / — / — | — |

El reloj de SP está fijo en H: la fecha del registro del cambio es siempre H y no hay ninguna regla que dependa de ella, así que no es una variable.

---

## 4. Valores de prueba

Técnicas: **CE** clase de equivalencia, **VL** valor límite y **CJ** conjetura de errores. En cada tabla se indica la variante de valores límite: la **ligera** prueba el límite y el valor vecino del otro lado; la **pesada**, el límite y sus dos vecinos.

### 4.1 SP · `ServicioGestionPrioridadesImpl.cambiarPrioridad`

Solicitud guardada: `SOL-001` (paciente `FICTICIO-001`, médico `00000001R`, Radiografía), creada el 01/12/2026 a las 09:00, con el estado E y la prioridad A. El reloj está en H.

**Límites.** En la longitud del motivo se usa la **variante pesada** (199, 200 y 201 caracteres): es la única regla numérica del método crítico y un `>` cambiado por `>=` solo se ve con los dos vecinos. La longitud se cuenta **tras recortar** (M11, SU-14). El motivo mínimo válido (1 carácter, M3) se prueba con la **variante ligera**, frente a la cadena vacía (M5).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idSolicitud | válida: existe | **I1** `SOL-001` | CE |
| idSolicitud | inválida: ausente | **I2** null | CE, CJ |
| idSolicitud | inválida: vacío | **I3** cadena vacía | CE, CJ |
| idSolicitud | inválida: en blanco | **I4** un espacio | CE, CJ |
| idSolicitud | inválida: solo un carácter de control | **I5** `\u0001` | CJ |
| idSolicitud | válida tras recortar | **I6** `␣SOL-001␣` | CE, CJ |
| idSolicitud | inválida: no existe | **I7** `SOL-999` | CE |
| estado | válida | **E1** PENDIENTE | CE |
| estado | inválida: ya citada / cancelada | **E2** CITADA, **E3** CANCELADA | CE |
| prioridad actual | | **A1** URGENTE, **A2** PREFERENTE, **A3** ORDINARIO | CE |
| nuevaPrioridad | válida | **P1** URGENTE, **P2** PREFERENTE, **P3** ORDINARIO (inválida si es igual que A) | CE |
| nuevaPrioridad | inválida: ausente | **P4** null | CE, CJ |
| motivo | válida | **M1** `Empeoramiento clínico` | CE |
| motivo | válida tras recortar | **M2** `␣Empeoramiento clínico␣` | CE, CJ |
| motivo | válida: 1 carácter | **M3** `a` | VL (ligera, mínimo) |
| motivo | inválida: ausente | **M4** null | CE, CJ |
| motivo | inválida: vacío | **M5** cadena vacía | CE, VL (ligera) |
| motivo | inválida: en blanco | **M6** un espacio | CE, CJ |
| motivo | inválida: solo un carácter de control | **M7** `\u0001` | CJ |
| motivo | válida: 199 caracteres | **M8** 199a | VL (pesada) |
| motivo | válida: 200 caracteres | **M9** 200a | VL (límite) |
| motivo | inválida: 201 caracteres | **M10** 201a | VL (pesada) |
| motivo | válida: 200 caracteres entre espacios (202 sin recortar) | **M11** `␣` + 200a + `␣` | VL, CJ |
| repositorios | funcionan | **R1** | CE |
| repositorios | falla la búsqueda de la solicitud | **R2** `buscarPorId` lanza `IllegalStateException` | CJ |
| repositorios | falla el guardado de la solicitud | **R3** `guardar` lanza `IllegalStateException` | CJ |
| repositorios | falla el registro del cambio | **R4** `CambioPrioridadRepositorio.guardar` lanza `IllegalStateException` | CJ |
| repositorios | otra operación cita la solicitud entre la búsqueda y el guardado (por ejemplo el CdU25) | **R5** ⚠ PX-1 | CJ |

**Orden de validación.** El del pseudocódigo: id, prioridad, motivo, longitud, búsqueda (R2), existencia (I7), estado (E), misma prioridad (P = A), guardado (R3), registro (R4) y estado al guardar (R5). Si un caso tiene varios valores inválidos, el resultado es el del primero en ese orden.

**Postcondiciones.**
- **PC1 (OK):** `SOL-001` queda con la prioridad P y el resto igual (médico `00000001R`, fecha 01/12/2026 09:00, PENDIENTE), y hay un solo cambio registrado: (`SOL-001`, A, P, motivo recortado, H).
- **PC2 (resto):** `SOL-001` queda como estaba y no hay ningún cambio registrado. Con R4, la solicitud ha vuelto a su prioridad (todo o nada, SU-6).
- **PC3 (R5):** `SOL-001` queda CITADA, como la dejó la otra operación, con la prioridad A, y no hay ningún cambio registrado.

Salidas: `OK(p)`, `DI(id)`, `DI(prioridad)`, `DI(motivo)`, `DI(longitud)`, `DI(misma)`, `SNE`, `SNP` e `ISE`.

### 4.2 SC · `ServicioGestionPrioridadesImpl.consultarPendientes`

Solicitudes de B1, guardadas en el orden S9, S7, S2, S5, S4, S1, S8, S6, S3:

| Solicitud | Prioridad | Fecha de solicitud | Estado |
|---|---|---|---|
| S1 | ORDINARIO | 01/12/2026 09:00 | PENDIENTE |
| S2 | URGENTE | 03/12/2026 10:00 | PENDIENTE |
| S3 | URGENTE | 01/12/2026 10:00 | PENDIENTE |
| S4 | URGENTE | sin fecha | PENDIENTE |
| S5 | PREFERENTE | 02/12/2026 08:00 | PENDIENTE |
| S6 | URGENTE | 01/12/2026 10:00 (la misma que S3) | PENDIENTE |
| S7 | URGENTE | 30/11/2026 08:00 | CITADA (fuera) |
| S8 | ORDINARIO | 30/11/2026 08:00 | CANCELADA (fuera) |
| S9 | ORDINARIO | sin fecha | PENDIENTE |

**Límites.** En el orden por antigüedad se usa la **variante ligera**: una fecha anterior (S3 frente a S2), la misma fecha (S3 y S6, desempate por id, SU-9) y la falta de fecha (S4 y S9, al final, SU-7).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| filtro (F) | todas | **F1** null | CE |
| | una prioridad | **F2** URGENTE, **F3** PREFERENTE, **F4** ORDINARIO | CE |
| solicitudes (B) | las de la tabla | **B1** | CE, CJ |
| | ninguna | **B2** | CE |
| | el repositorio falla | **B3** `buscarPorEstado` lanza `IllegalStateException` | CJ |

Salidas: `[S3, S6, S2, S4, S5, S1, S9]` (F1), `[S3, S6, S2, S4]` (F2), `[S5]` (F3), `[S1, S9]` (F4), `[]` (B2) e `ISE` (B3).

### 4.3 SK, KK, CC y HU · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `solicitudes`, `cambios`, `reloj`, `servicio`, `vista`, `cliente`, `http` (cada uno) | válida / inválida | un objeto / null | CE, CJ |
| urlServidor (U) | válida; con una barra final; con varias; ausente; sin esquema; vacía | **U1** `http://localhost:7070`; **U2** `.../`; **U3** `...///`; **U4** null; **U5** `localhost:7070`; **U6** cadena vacía | CE, CJ |
| http (H) | un objeto / null | **H1** / **H2** | CE |

Salidas: objeto creado, `NullPointerException` y, en HU, `EC` al consultar con U5 y U6 (la URL mal formada lanza `IllegalArgumentException`). Con U1 a U3 se consulta `GET http://localhost:7070/solicitudes/prioridades`, sin barras dobles.

### 4.4 MC, QC, QS, SR y SS · repositorios y lo que cambia el CdU30 en el CdU12

- **MC:** repositorio vacío o con dos cambios de `SOL-001` (ORDINARIO → URGENTE el 01/12 y URGENTE → PREFERENTE el 02/12) y uno de `SOL-002`; se busca `SOL-001`, `SOL-999` o null; se guarda null. Salidas: la lista en orden o `NullPointerException`.
- **QC:** un cambio (`SOL-001`, ORDINARIO, URGENTE, `Empeoramiento clínico`, H); filas de la base de datos (ninguna o dos) o `SQLException`. Salidas: los parámetros enviados (los tres textos, el motivo y un `Timestamp` de H), los cambios leídos, la consulta (`ORDER BY fecha_cambio, id`) o `IllegalStateException` sin detalles internos.
- **QS:** una solicitud con fecha (01/12/2026 09:00) y otra sin ella (**VL**: null, el valor que tienen las solicitudes históricas); una fila con fecha y otra con `fecha_solicitud` null. Salidas: el parámetro 7 (`Timestamp` o null), la solicitud leída y las consultas (las cuatro `SELECT` y el `INSERT ... ON DUPLICATE KEY UPDATE` llevan `fecha_solicitud`).
- **SR:** los constructores de 5 y 6 parámetros; `conPrioridad` y `conEstado` sobre una solicitud con médico y fecha, y `conPrioridad` sobre una sin fecha. Salidas: los campos de la solicitud resultante.
- **SS:** `solicitar` con un reloj fijo en H y datos válidos del CdU12 (`12345678Z`, médico `00000001R`, TAC, URGENTE); el constructor de 3 parámetros con el reloj null; los constructores de 1 y 2 parámetros. Salidas: `fechaSolicitud` = H, `NullPointerException`, una fecha no nula.

### 4.5 KQ, KP · `ControladorGestionPrioridades`

**Límites.** El mensaje de KQ cambia entre 0, 1 y más resultados: **variante pesada** alrededor de 1 (0, 1 y 2).

| Unidad | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| KQ | dos / una / ninguna solicitud | **S1** / **S2** / **S3** | VL (pesada) |
| KQ | fallo de la base de datos / fallo no previsto | **S4** `IllegalStateException("detalle interno")` / **S5** `IllegalArgumentException` | CE / CJ |
| KP | cambia | **S1** devuelve `SOL-001` con URGENTE | CE |
| KP | datos inválidos | **S2** `DatosPrioridadInvalidosException("La solicitud SOL-001 ya tiene la prioridad URGENTE.")` | CE |
| KP | no está pendiente | **S3** `SolicitudNoPendienteException` | CE |
| KP | no existe | **S4** `SolicitudNoEncontradaException` | CE |
| KP | fallo de la base de datos / fallo no previsto | **S5** `IllegalStateException` / **S6** `IllegalArgumentException` | CE / CJ |

Salidas: `(true, mensaje, lista)`, `(true, mensaje)`, `(false, mensaje de la excepción)` y la excepción propagada (`SNE` → 404, `ISE` → 500 en la ruta; `IAE`).

### 4.6 CQ · `ControladorGestionarPrioridadesImpl.consultarPendientes`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| filtro de la vista (F) | todas / una | **F1** null / **F2** `URGENTE` | CE |
| respuesta del cliente (C) | correcta, dos solicitudes | **C1** `(true, "Se han encontrado 2 solicitudes pendientes.", [SOL-001, SOL-002])` | CE |
| | correcta, ninguna | **C2** `(true, "No hay solicitudes pendientes.", [])` | CE |
| | rechazo | **C3** `(false, "La petición de prioridad no tiene un formato válido.", [])` | CE |
| | sin conexión / respuesta nula / fallo no previsto | **C4** `ErrorComunicacionException` / **C5** null / **C6** `IllegalArgumentException` | CE / CJ / CJ |

Postcondición: el cliente recibe el filtro de la vista sin cambios.

### 4.7 CP · `ControladorGestionarPrioridadesImpl.cambiarPrioridad`

**Límites.** **Variante pesada** en la longitud del motivo, igual que en el servidor: 199, 200 y 201.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos de la vista (D) | completos | **D1** (`SOL-001`, `URGENTE`, `Empeoramiento clínico`) | CE |
| | incompletos | **D2** null | CE |
| | motivo de 200 caracteres | **D3** (`SOL-001`, `URGENTE`, 200a) | VL (límite) |
| | motivo de 201 caracteres | **D4** (`SOL-001`, `URGENTE`, 201a) | VL (pesada) |
| | motivo de 199 caracteres | **D5** (`SOL-001`, `URGENTE`, 199a) | VL (pesada) |
| respuesta al cambio (C) | correcta | **C1** `(true, "Prioridad de la solicitud SOL-001 cambiada a URGENTE.")` | CE |
| | rechazo | **C2** `(false, "La solicitud SOL-001 ya tiene la prioridad URGENTE.")` | CE |
| | sin conexión / respuesta nula / fallo no previsto | **C3** `ErrorComunicacionException` / **C4** null / **C5** `IllegalArgumentException` | CE / CJ / CJ |
| respuesta al refresco (R) | correcta, dos solicitudes | **R1** | CE |
| | sin conexión / respuesta nula | **R2** `ErrorComunicacionException` / **R3** null | CJ |

Precondición: antes se ha consultado con el filtro `URGENTE`, así que el refresco pide `URGENTE`. Postcondición: si se llama al cliente, recibe los datos sin cambios una vez.

### 4.8 Salidas de CQ y CP

| Código | Lo que muestra la vista | ¿Se llama al cliente? |
|---|---|---|
| `TABLA(2)` | la tabla con las dos filas y ningún diálogo | sí |
| `VACIA+MENSAJE` | la tabla vacía y el mensaje del servidor como aviso | sí |
| `VACIA+ERROR(servidor)` | la tabla vacía y el mensaje del servidor como error | sí |
| `SIN_CONEXION` | `MENSAJE_SIN_CONEXION`; la tabla no cambia | sí |
| `EXITO+TABLA` | el mensaje de éxito y la tabla refrescada con el filtro anterior | sí, dos veces |
| `EXITO+SIN_CONEXION` | el éxito y después `MENSAJE_SIN_CONEXION` (SU-13) | sí, dos veces |
| `ERROR(servidor)` | el mensaje del servidor como error; no se refresca | sí, una vez |
| `INCOMPLETOS` / `MOTIVO_LARGO` | `MENSAJE_DATOS_INCOMPLETOS` / `MENSAJE_MOTIVO_LARGO` | no |
| `IAE` | la excepción se propaga | sí |

### 4.9 HQ, HP · `ClienteGestionPrioridadesHttp`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| prioridad (F) | sin filtro | **F1** null → `/solicitudes/prioridades` | CE |
| | una | **F2** `URGENTE` → `?prioridad=URGENTE` | CE |
| | con un espacio | **F3** `muy urgente` → `?prioridad=muy%20urgente` | CJ |
| datos (Y) | normales | **Y1** (`SOL-001`, `URGENTE`, `Empeoramiento clínico`) → `PUT /solicitudes/SOL-001/prioridad`, cuerpo `{"prioridad":"URGENTE","motivo":"Empeoramiento clínico"}` | CE |
| | id con caracteres reservados | **Y2** id `SOL/1 A` → `/solicitudes/SOL%2F1%20A/prioridad` | CJ |
| | motivo con comillas y `ñ` | **Y3** `Cambio "urgente" del año` (escapado en el JSON) | CJ |
| | id ausente | **Y4** id null (SU-12) | CJ |
| respuesta de la consulta (L, en HQ) | 200 con dos solicitudes, una sin fecha, y un campo que el cliente no usa | **L1** | CE, CJ |
| | 400 / 500 | **L2** / **L3** `{"correcto":false,"mensaje":...,"solicitudes":[]}` | CE |
| | cuerpo `null` / vacío / no JSON | **L4** 200 `null` / **L5** 200 cadena vacía / **L6** 404 `Not found` | CJ |
| | sin conexión / hilo interrumpido | **L7** `IOException` / **L8** `InterruptedException` | CE / CJ |
| respuesta al cambio (L, en HP) | 200 / 400 / 404 / 500 | **L1** `{"correcto":true,...}` / **L2** / **L3** `{"correcto":false,"mensaje":"No existe la solicitud SOL-001."}` / **L4** | CE |
| | cuerpo `null` / vacío | **L5** / **L6** | CJ |
| | sin conexión / hilo interrumpido | **L7** / **L8** | CE / CJ |

Salidas: `RES(n)`, `EC`, `EC+INT` y `NPE`; y lo que se envía (método, ruta codificada y cuerpo).

### 4.10 VF, VD, VS y VB · `VentanaGestionarPrioridades`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| filtro (VF) | Todas (la inicial); URGENTE; PREFERENTE; ORDINARIO | | CE |
| selección (S) | hay una solicitud seleccionada / ninguna | **S1** `SOL-001` / **S2** | CE |
| nueva prioridad (P) | elegida / sin elegir | **P1** `URGENTE` / **P2** | CE |
| motivo (M) | válido; válido tras recortar; vacío; en blanco | **M1** `Empeoramiento`; **M2** `␣Empeoramiento␣`; **M3** cadena vacía; **M4** un espacio | CE, CJ |
| lista (VS) | vacía; una solicitud con fecha; una sin fecha; minutos de una cifra | | CE, CJ |
| acción (VB) | botón Consultar; botón Cambiar prioridad | | CE |

Salidas: VF, la prioridad o null; VD, `DATOS` (`SOL-001`, `URGENTE`, `Empeoramiento`) o `NULO`; VS, las filas y el formato de las columnas; VB, cuántas veces se ejecuta cada acción.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SP | 7 (I) × 3 (E) × 3 (A) × 4 (P) × 11 (M) × 5 (R) | 13.860 |
| SC | 4 (F) × 3 (B) | 12 |
| SK | 2 × 2 × 2, más el constructor de dos parámetros | 8 + 2 |
| CQ / CP | 2 × 6 / 5 × 5 × 3 | 12 / 75 |
| CC / HU | 2 × 2 / 6 × 2 | 4 / 12 |
| HQ / HP | 3 × 8 / 4 × 8 | 24 / 32 |
| VD | 2 × 2 × 4 | 16 |
| MC / QC / QS / SR / SS / KQ / KP / KK / VF / VS / VB | una variable o sin combinaciones | 5 / 7 / 6 / 5 / 3 / 5 / 6 / 2 / 4 / 4 / 2 |

---

## 6. Each use

El mínimo de each use es el número de valores de la variable que más tiene (11 en SP). Con ese mínimo, varios valores inválidos irían en el mismo caso y el primero ocultaría a los demás. Por eso, como en los casos de uso anteriores, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto de valores válidos (I1 E1 A3 P1 M1 R1).

### 6.1 SP

- Precondiciones: el reloj está en H; `SOL-001` está guardada con E y A; los repositorios, como indica R.
- Postcondiciones: PC1, PC2 y PC3 (apartado 4.1).
- Oráculo de `OK(p)`: la solicitud devuelta es igual a la esperada, campo a campo.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SP-EU-01 | De ORDINARIO a URGENTE | I1 E1 A3 P1 M1 R1 | OK(URGENTE) | PC1 | ✘ |
| SP-EU-02 | Id y motivo con espacios; de URGENTE a PREFERENTE | I6 E1 A1 P2 M2 R1 | OK(PREFERENTE) | PC1 | ✘ |
| SP-EU-03 | Motivo de 1 carácter; de PREFERENTE a ORDINARIO | I1 E1 A2 P3 M3 R1 | OK(ORDINARIO) | PC1 | ✘ |
| SP-EU-04 | Motivo de 199 caracteres | I1 E1 A3 P2 M8 R1 | OK(PREFERENTE) | PC1 | ✘ |
| SP-EU-05 | Motivo de 200 caracteres | I1 E1 A1 P3 M9 R1 | OK(ORDINARIO) | PC1 | ✘ |
| SP-EU-06 | 200 caracteres entre espacios | I1 E1 A2 P1 M11 R1 | OK(URGENTE) | PC1 | ✘ |
| SP-EU-07 | Id null | I2 E1 A3 P1 M1 R1 | DI(id) | PC2 | ✘ |
| SP-EU-08 | Id vacío | I3 E1 A3 P1 M1 R1 | DI(id) | PC2 | ✘ |
| SP-EU-09 | Id en blanco | I4 E1 A3 P1 M1 R1 | DI(id) | PC2 | ✘ |
| SP-EU-10 | Id con solo un carácter de control | I5 E1 A3 P1 M1 R1 | DI(id) | PC2 | ✘ |
| SP-EU-11 | Solicitud que no existe | I7 E1 A3 P1 M1 R1 | SNE | PC2 | ✘ |
| SP-EU-12 | Solicitud ya citada | I1 E2 A3 P1 M1 R1 | SNP | PC2 | ✘ |
| SP-EU-13 | Solicitud cancelada | I1 E3 A3 P1 M1 R1 | SNP | PC2 | ✘ |
| SP-EU-14 | Sin nueva prioridad | I1 E1 A3 P4 M1 R1 | DI(prioridad) | PC2 | ✘ |
| SP-EU-15 | La misma prioridad que tiene (SU-4) | I1 E1 A1 P1 M1 R1 | DI(misma) | PC2 | ✘ |
| SP-EU-16 | Motivo null | I1 E1 A3 P1 M4 R1 | DI(motivo) | PC2 | ✘ |
| SP-EU-17 | Motivo vacío | I1 E1 A3 P1 M5 R1 | DI(motivo) | PC2 | ✘ |
| SP-EU-18 | Motivo en blanco | I1 E1 A3 P1 M6 R1 | DI(motivo) | PC2 | ✘ |
| SP-EU-19 | Motivo con solo un carácter de control | I1 E1 A3 P1 M7 R1 | DI(motivo) | PC2 | ✘ |
| SP-EU-20 | Motivo de 201 caracteres | I1 E1 A3 P1 M10 R1 | DI(longitud) | PC2 | ✘ |
| SP-EU-21 | Falla la búsqueda | I1 E1 A3 P1 M1 R2 | ISE | PC2 | ✘ |
| SP-EU-22 | Falla el guardado de la solicitud | I1 E1 A3 P1 M1 R3 | ISE | PC2 | ✘ |
| SP-EU-23 | Falla el registro: la solicitud vuelve a su prioridad (SU-6) | I1 E1 A3 P1 M1 R4 | ISE | PC2 | ✘ |
| SP-EU-24 | Otra operación cita la solicitud a la vez | I1 E1 A3 P1 M1 R5 | SNP ⚠ PX-1 | PC3 | ✘ |

### 6.2 CP y VD

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CP-EU-01 | Cambio correcto y la tabla se refresca con el filtro anterior | D1 C1 R1 | EXITO+TABLA | ✘ |
| CP-EU-02 | Motivo de 200 caracteres | D3 C1 R1 | EXITO+TABLA | ✘ |
| CP-EU-03 | Motivo de 199 caracteres | D5 C1 R1 | EXITO+TABLA | ✘ |
| CP-EU-04 | Cambio correcto y el refresco falla | D1 C1 R2 | EXITO+SIN_CONEXION | ✘ |
| CP-EU-05 | Cambio correcto y el refresco responde null | D1 C1 R3 | EXITO+SIN_CONEXION | ✘ |
| CP-EU-06 | Rechazo del servidor | D1 C2 R1 | ERROR(servidor) | ✘ |
| CP-EU-07 | Sin conexión | D1 C3 R1 | SIN_CONEXION | ✘ |
| CP-EU-08 | Respuesta nula | D1 C4 R1 | SIN_CONEXION | ✘ |
| CP-EU-09 | Fallo no previsto del cliente | D1 C5 R1 | IAE | ✘ |
| CP-EU-10 | Datos incompletos | D2 C1 R1 | INCOMPLETOS | ✘ |
| CP-EU-11 | Motivo de 201 caracteres | D4 C1 R1 | MOTIVO_LARGO | ✘ |
| VD-EU-01 | Datos completos | S1 P1 M1 | DATOS | ✘ |
| VD-EU-02 | Motivo con espacios | S1 P1 M2 | DATOS | ✘ |
| VD-EU-03 | Sin solicitud seleccionada | S2 P1 M1 | NULO | ✘ |
| VD-EU-04 | Sin nueva prioridad | S1 P2 M1 | NULO | ✘ |
| VD-EU-05 | Motivo vacío | S1 P1 M3 | NULO | ✘ |
| VD-EU-06 | Motivo en blanco | S1 P1 M4 | NULO | ✘ |

Precondición de VD: ventana recién creada con `SOL-001` en la tabla.

### 6.3 Unidades con una sola variable o sin combinaciones

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SK-EU-01 | Constructor correcto | los tres objetos | objeto creado | ✘ |
| SK-EU-02 | Repositorio de solicitudes obligatorio | solicitudes null | `NullPointerException` | ✘ |
| SK-EU-03 | Registro de cambios obligatorio | cambios null | `NullPointerException` | ✘ |
| SK-EU-04 | Reloj obligatorio | reloj null | `NullPointerException` | ✘ |
| SK-EU-05 | Constructor de dos parámetros, reloj del sistema | solicitudes y cambios; se cambia una prioridad | el cambio registrado tiene fecha | ✘ |
| SK-EU-06 | Constructor de dos parámetros sin repositorio | solicitudes null | `NullPointerException` | ✘ |
| MC-EU-01 | Repositorio vacío | buscar `SOL-001` | `[]` | ✘ |
| MC-EU-02 | Dos cambios de la solicitud y uno de otra | buscar `SOL-001` | los dos de `SOL-001`, en el orden en que se guardaron | ✘ |
| MC-EU-03 | Solicitud sin cambios | buscar `SOL-999` | `[]` | ✘ |
| MC-EU-04 | Id null | buscar null | `[]` | ✘ |
| MC-EU-05 | Guardar null | null | `NullPointerException` | ✘ |
| QC-EU-01 | Guardar un cambio | el cambio de 4.4 | parámetros `SOL-001`, `ORDINARIO`, `URGENTE`, el motivo y el `Timestamp` de H | ✘ |
| QC-EU-02 | La base de datos falla al guardar | `SQLException("detalle interno")` | ISE «No se pudo registrar el cambio de prioridad.» sin el detalle | ✘ |
| QC-EU-03 | Buscar sin filas | `SOL-001`; ninguna fila | `[]`; parámetro `SOL-001` | ✘ |
| QC-EU-04 | Buscar dos filas | dos filas | los dos cambios, en el orden de las filas | ✘ |
| QC-EU-05 | La base de datos falla al buscar | `SQLException` | ISE sin el detalle | ✘ |
| QC-EU-06 | La consulta ordena | sin filas | la consulta lleva `ORDER BY fecha_cambio, id` | ✘ |
| QC-EU-07 | DataSource obligatorio | null | `NullPointerException` | ✘ |
| QS-EU-01 | Guardar una solicitud con fecha | fecha 01/12/2026 09:00 | parámetro 7 = `Timestamp` de esa fecha | ✘ |
| QS-EU-02 | Guardar una solicitud sin fecha | fecha null | parámetro 7 = null | ✘ |
| QS-EU-03 | Leer una solicitud con fecha | fila con `fecha_solicitud` | la solicitud con esa fecha y su médico | ✘ |
| QS-EU-04 | Leer una solicitud histórica | fila con `fecha_solicitud` null | la solicitud con la fecha null | ✘ |
| QS-EU-05 | Las búsquedas leen la fecha | `buscarPorEstado(PENDIENTE)` | la consulta lleva `fecha_solicitud` | ✘ |
| QS-EU-06 | El guardado escribe la fecha | guardar | el `INSERT` y el `ON DUPLICATE KEY UPDATE` llevan `fecha_solicitud` | ✘ |
| SR-EU-01 | Constructor de 5 parámetros | — | médico y fecha null | ✘ |
| SR-EU-02 | Constructor de 6 parámetros | — | fecha null | ✘ |
| SR-EU-03 | `conPrioridad` conserva el médico y la fecha | solicitud con médico y fecha; URGENTE | la misma solicitud con URGENTE | ✘ |
| SR-EU-04 | `conEstado` conserva la fecha | la misma; CITADA | la misma solicitud CITADA | ✘ |
| SR-EU-05 | `conPrioridad` sin fecha | solicitud sin fecha; URGENTE | fecha null, el médico se conserva | ✘ |
| SS-EU-01 | La solicitud se crea con la fecha del reloj | reloj fijo en H; datos válidos | `fechaSolicitud` = H | ✘ |
| SS-EU-02 | Reloj obligatorio | reloj null | `NullPointerException` | ✘ |
| SS-EU-03 | Los constructores anteriores siguen funcionando | constructores de 1 y 2 parámetros | la solicitud tiene fecha | ✘ |
| KQ-EU-01 | Dos solicitudes; filtro sin cambios | S1 con URGENTE | `(true, "Se han encontrado 2 solicitudes pendientes.", las dos)`; el servicio recibe URGENTE | ✘ |
| KQ-EU-02 | Una solicitud | S2 | `(true, "Se ha encontrado 1 solicitud pendiente.", [una])` | ✘ |
| KQ-EU-03 | Ninguna | S3 | `(true, "No hay solicitudes pendientes.", [])` | ✘ |
| KQ-EU-04 | Fallo de la base de datos | S4 | ISE propagada (la ruta responde 500) | ✘ |
| KQ-EU-05 | Fallo no previsto | S5 | IAE propagada | ✘ |
| KP-EU-01 | Cambio correcto; parámetros sin cambios | S1 con `SOL-001`, URGENTE, `Empeoramiento clínico` | `(true, "Prioridad de la solicitud SOL-001 cambiada a URGENTE.")`; el servicio recibe los tres valores | ✘ |
| KP-EU-02 | Datos inválidos | S2 | `(false, mensaje de la excepción)` | ✘ |
| KP-EU-03 | No está pendiente | S3 | `(false, mensaje de la excepción)` | ✘ |
| KP-EU-04 | No existe | S4 | SNE propagada (la ruta responde 404) | ✘ |
| KP-EU-05 | Fallo de la base de datos | S5 | ISE propagada (la ruta responde 500) | ✘ |
| KP-EU-06 | Fallo no previsto | S6 | IAE propagada | ✘ |
| KK-EU-01 | Constructor correcto | servicio | objeto creado | ✘ |
| KK-EU-02 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| VF-EU-01 | Opción inicial | Todas | null | ✘ |
| VF-EU-02 | Urgentes | URGENTE | `URGENTE` | ✘ |
| VF-EU-03 | Preferentes | PREFERENTE | `PREFERENTE` | ✘ |
| VF-EU-04 | Ordinarias | ORDINARIO | `ORDINARIO` | ✘ |
| VS-EU-01 | Lista vacía | ninguna | tabla sin filas | ✘ |
| VS-EU-02 | Una solicitud con fecha | `SOL-001` del 01/12/2026 10:00 | fila `SOL-001 · FICTICIO-001 · Radiografía · URGENTE · 01/12/2026 10:00 · PENDIENTE` | ✘ |
| VS-EU-03 | Sin fecha | `SOL-001` con fecha null | columna Fecha de solicitud vacía | ✘ |
| VS-EU-04 | Minutos de una cifra | fecha 01/12/2026 09:05 | `01/12/2026 09:05` | ✘ |
| VB-EU-01 | Botón Consultar | se pulsa | la acción de consultar se ejecuta una vez | ✘ |
| VB-EU-02 | Botón Cambiar prioridad | se pulsa | la acción de cambiar se ejecuta una vez | ✘ |

Precondición de VF, VS y VB: ventana recién creada. QC y QS usan dobles de `DataSource`, `Connection`, `PreparedStatement` y `ResultSet`. KQ y KP usan un servicio falso que responde según S.

### 6.4 Unidades con dos variables, constructores y casos de integración

En las unidades de dos variables cada par es una combinación completa, así que pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.6 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| SC | SC-PW-01, 02, 03, 04, 07 y 10 | 6 |
| CQ | CQ-PW-01 a 07 | 7 |
| CC | CC-PW-01 a 03 | 3 |
| HQ | HQ-PW-01 a 09 y 17 | 10 |
| HP | HP-PW-01 a 09, 17 y 25 | 11 |
| HU | HU-PW-01, 02, 03, 05, 07, 09 y 11 | 7 |

**Casos de integración de `RutasGestionPrioridades` (`RutasGestionPrioridadesTest`).** Quedan fuera del recuento T.4 (apartado 2), pero recogen la conjetura de errores sobre la URL y el cuerpo. Se arranca Javalin con el servicio real y repositorios en memoria, o con repositorios que fallan.

| Id | Petición | Respuesta esperada |
|---|---|---|
| RT-01 | `GET /solicitudes/prioridades` | 200 y las pendientes ordenadas por prioridad y antigüedad |
| RT-02 | `GET /solicitudes/prioridades?prioridad=urgente` (minúsculas) | 200 y solo las urgentes (SU-11) |
| RT-03 | `GET /solicitudes/prioridades?prioridad=MUY_ALTA` | 400, «La petición de prioridad no tiene un formato válido.» |
| RT-04 | `GET /solicitudes/prioridades` con el repositorio fallando | 500 y `ERROR_CONSULTA` |
| RT-05 | `PUT /solicitudes/SOL-001/prioridad` válido | 200; la solicitud cambia y queda un cambio registrado |
| RT-06 | `PUT /solicitudes/SOL-999/prioridad` | 404 y «No existe la solicitud SOL-999.» |
| RT-07 | `PUT` con la misma prioridad | 400 |
| RT-08 | `PUT` sobre una solicitud citada | 400 |
| RT-09 | `PUT` con un cuerpo que no es JSON | 400, petición mal formada |
| RT-10 | `PUT` con el cuerpo `null` | 400, petición mal formada |
| RT-11 | `PUT` con `"prioridad":"urgente"` (minúsculas) | 400, petición mal formada (SU-11) |
| RT-12 | `PUT` con el registro de cambios fallando | 500 y `ERROR_CAMBIO`; la solicitud conserva su prioridad |
| RT-13 | `GET /solicitudes/pendientes` (CdU25) con las rutas del CdU30 registradas | 200 y la cola del CdU25: las rutas no chocan |

---

## 7. Pairwise

**Construcción.** Como en los casos de uso anteriores, el algoritmo es de crecimiento por parámetros (**IPO**, *In-Parameter-Order*): se parte del producto de las dos variables con más valores; después, en cada variable nueva, se elige para cada caso el valor que cubre más pares nuevos (crecimiento horizontal) y los pares que quedan sin cubrir se meten en casos nuevos (crecimiento vertical). Un programa auxiliar, que no forma parte del proyecto, ha construido las tablas y ha comprobado que no falta ningún par.

- **Objetivo común:** cubrir los pares de valores.
- **⚠** marca los casos cuyo resultado lo decide un valor de un posible fallo.
- **Test actual:** «= ID» señala los que repiten un caso de each use; el resto no los cubre ningún test.
- **Oráculo con varios valores inválidos:** el orden de validación está fijado (apartados 4.1 y 1.5), así que el resultado es exacto: el del primer valor inválido.

### 7.1 SP

Orden de las variables: M (11 valores), I (7), R (5), P (4), E (3) y A (3). El mínimo es 77, el producto M × I. Salen **78 casos** para **430 pares**, frente a 13.860 del producto cartesiano. Postcondiciones: las del apartado 4.1 (PC3 con el resultado ⚠, PC2 en el resto).

Ninguno de los 78 casos llega a cambiar la prioridad: casi todos tienen algún valor inválido que se comprueba antes, como pasaba en el SR del CdU26. Por eso los caminos correctos se prueban en each use (SP-EU-01 a 06).

| Id | I | E | A | P | M | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|
| SP-PW-01 | I1 | E1 | A1 | P1 | M1 | R1 | DI(misma) | = SP-EU-15 |
| SP-PW-02 | I2 | E2 | A2 | P2 | M1 | R2 | DI(id) | ✘ |
| SP-PW-03 | I3 | E3 | A3 | P3 | M1 | R3 | DI(id) | ✘ |
| SP-PW-04 | I4 | E1 | A2 | P4 | M1 | R4 | DI(id) | ✘ |
| SP-PW-05 | I5 | E2 | A3 | P1 | M1 | R5 | DI(id) | ✘ |
| SP-PW-06 | I6 | E3 | A1 | P2 | M1 | R1 | SNP | ✘ |
| SP-PW-07 | I7 | E2 | A1 | P3 | M1 | R1 | SNE | ✘ |
| SP-PW-08 | I1 | E1 | A3 | P3 | M2 | R2 | ISE | ✘ |
| SP-PW-09 | I2 | E3 | A1 | P4 | M2 | R1 | DI(id) | ✘ |
| SP-PW-10 | I3 | E2 | A2 | P1 | M2 | R4 | DI(id) | ✘ |
| SP-PW-11 | I4 | E1 | A1 | P2 | M2 | R3 | DI(id) | ✘ |
| SP-PW-12 | I5 | E1 | A2 | P2 | M2 | R1 | DI(id) | ✘ |
| SP-PW-13 | I6 | E1 | A2 | P3 | M2 | R5 | SNP ⚠ PX-1 | ✘ |
| SP-PW-14 | I7 | E3 | A2 | P1 | M2 | R2 | ISE | ✘ |
| SP-PW-15 | I1 | E2 | A2 | P4 | M3 | R3 | DI(prioridad) | ✘ |
| SP-PW-16 | I2 | E1 | A3 | P3 | M3 | R4 | DI(id) | ✘ |
| SP-PW-17 | I3 | E1 | A1 | P2 | M3 | R1 | DI(id) | ✘ |
| SP-PW-18 | I4 | E3 | A1 | P1 | M3 | R2 | DI(id) | ✘ |
| SP-PW-19 | I5 | E3 | A1 | P4 | M3 | R2 | DI(id) | ✘ |
| SP-PW-20 | I6 | E2 | A3 | P1 | M3 | R2 | ISE | ✘ |
| SP-PW-21 | I7 | E1 | A3 | P2 | M3 | R5 | SNE | ✘ |
| SP-PW-22 | I1 | E3 | A1 | P2 | M4 | R4 | DI(motivo) | ✘ |
| SP-PW-23 | I2 | E1 | A2 | P1 | M4 | R3 | DI(id) | ✘ |
| SP-PW-24 | I3 | E2 | A3 | P4 | M4 | R2 | DI(id) | ✘ |
| SP-PW-25 | I4 | E2 | A3 | P3 | M4 | R1 | DI(id) | ✘ |
| SP-PW-26 | I5 | E1 | A1 | P3 | M4 | R3 | DI(id) | ✘ |
| SP-PW-27 | I6 | E1 | A1 | P4 | M4 | R3 | DI(prioridad) | ✘ |
| SP-PW-28 | I7 | E1 | A1 | P4 | M4 | R3 | DI(prioridad) | ✘ |
| SP-PW-29 | I1 | E3 | A1 | P4 | M5 | R5 | DI(prioridad) | ✘ |
| SP-PW-30 | I2 | E1 | A2 | P1 | M5 | R1 | DI(id) | ✘ |
| SP-PW-31 | I3 | E2 | A3 | P2 | M5 | R2 | DI(id) | ✘ |
| SP-PW-32 | I4 | E1 | A1 | P3 | M5 | R3 | DI(id) | ✘ |
| SP-PW-33 | I5 | E1 | A1 | P1 | M5 | R4 | DI(id) | ✘ |
| SP-PW-34 | I6 | E1 | A1 | P1 | M5 | R4 | DI(motivo) | ✘ |
| SP-PW-35 | I7 | E1 | A1 | P1 | M5 | R4 | DI(motivo) | ✘ |
| SP-PW-36 | I1 | E1 | A1 | P1 | M6 | R1 | DI(motivo) | ✘ |
| SP-PW-37 | I2 | E2 | A2 | P2 | M6 | R5 | DI(id) | ✘ |
| SP-PW-38 | I3 | E3 | A3 | P3 | M6 | R2 | DI(id) | ✘ |
| SP-PW-39 | I4 | E1 | A1 | P4 | M6 | R3 | DI(id) | ✘ |
| SP-PW-40 | I5 | E1 | A1 | P1 | M6 | R4 | DI(id) | ✘ |
| SP-PW-41 | I6 | E1 | A1 | P1 | M6 | R1 | DI(motivo) | ✘ |
| SP-PW-42 | I7 | E1 | A1 | P1 | M6 | R1 | DI(motivo) | ✘ |
| SP-PW-43 | I1 | E1 | A1 | P1 | M7 | R1 | DI(motivo) | ✘ |
| SP-PW-44 | I2 | E2 | A2 | P2 | M7 | R2 | DI(id) | ✘ |
| SP-PW-45 | I3 | E3 | A3 | P3 | M7 | R5 | DI(id) | ✘ |
| SP-PW-46 | I4 | E1 | A1 | P4 | M7 | R3 | DI(id) | ✘ |
| SP-PW-47 | I5 | E1 | A1 | P1 | M7 | R4 | DI(id) | ✘ |
| SP-PW-48 | I6 | E1 | A1 | P1 | M7 | R1 | DI(motivo) | ✘ |
| SP-PW-49 | I7 | E1 | A1 | P1 | M7 | R1 | DI(motivo) | ✘ |
| SP-PW-50 | I1 | E1 | A1 | P1 | M8 | R1 | DI(misma) | ✘ |
| SP-PW-51 | I2 | E2 | A2 | P2 | M8 | R2 | DI(id) | ✘ |
| SP-PW-52 | I3 | E3 | A3 | P3 | M8 | R3 | DI(id) | ✘ |
| SP-PW-53 | I4 | E1 | A1 | P4 | M8 | R5 | DI(id) | ✘ |
| SP-PW-54 | I5 | E1 | A1 | P1 | M8 | R4 | DI(id) | ✘ |
| SP-PW-55 | I6 | E1 | A1 | P1 | M8 | R1 | DI(misma) | ✘ |
| SP-PW-56 | I7 | E1 | A1 | P1 | M8 | R1 | SNE | ✘ |
| SP-PW-57 | I1 | E1 | A1 | P1 | M9 | R1 | DI(misma) | ✘ |
| SP-PW-58 | I2 | E2 | A2 | P2 | M9 | R2 | DI(id) | ✘ |
| SP-PW-59 | I3 | E3 | A3 | P3 | M9 | R3 | DI(id) | ✘ |
| SP-PW-60 | I4 | E1 | A1 | P4 | M9 | R4 | DI(id) | ✘ |
| SP-PW-61 | I5 | E1 | A1 | P1 | M9 | R5 | DI(id) | ✘ |
| SP-PW-62 | I6 | E1 | A1 | P1 | M9 | R1 | DI(misma) | ✘ |
| SP-PW-63 | I7 | E1 | A1 | P1 | M9 | R1 | SNE | ✘ |
| SP-PW-64 | I1 | E1 | A1 | P1 | M10 | R1 | DI(longitud) | ✘ |
| SP-PW-65 | I2 | E2 | A2 | P2 | M10 | R2 | DI(id) | ✘ |
| SP-PW-66 | I3 | E3 | A3 | P3 | M10 | R3 | DI(id) | ✘ |
| SP-PW-67 | I4 | E1 | A1 | P4 | M10 | R4 | DI(id) | ✘ |
| SP-PW-68 | I5 | E1 | A1 | P1 | M10 | R5 | DI(id) | ✘ |
| SP-PW-69 | I6 | E1 | A1 | P1 | M10 | R1 | DI(longitud) | ✘ |
| SP-PW-70 | I7 | E1 | A1 | P1 | M10 | R1 | DI(longitud) | ✘ |
| SP-PW-71 | I1 | E1 | A1 | P1 | M11 | R1 | DI(misma) | ✘ |
| SP-PW-72 | I2 | E2 | A2 | P2 | M11 | R2 | DI(id) | ✘ |
| SP-PW-73 | I3 | E3 | A3 | P3 | M11 | R3 | DI(id) | ✘ |
| SP-PW-74 | I4 | E1 | A1 | P4 | M11 | R4 | DI(id) | ✘ |
| SP-PW-75 | I5 | E1 | A1 | P1 | M11 | R5 | DI(id) | ✘ |
| SP-PW-76 | I6 | E1 | A1 | P1 | M11 | R1 | DI(misma) | ✘ |
| SP-PW-77 | I7 | E1 | A1 | P1 | M11 | R1 | SNE | ✘ |
| SP-PW-78 | I1 | E1 | A1 | P1 | M4 | R5 | DI(motivo) | ✘ |


### 7.2 CP

Orden de las variables: D (5 valores), C (5) y R (3). El mínimo es 25. Salen **25 casos** para **55 pares**, frente a 75. Precondición: la del apartado 4.7.

| Id | D | C | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CP-PW-01 | D1 | C1 | R1 | EXITO+TABLA | = CP-EU-01 |
| CP-PW-02 | D1 | C2 | R2 | ERROR(servidor) | ✘ |
| CP-PW-03 | D1 | C3 | R3 | SIN_CONEXION | ✘ |
| CP-PW-04 | D1 | C4 | R1 | SIN_CONEXION | = CP-EU-08 |
| CP-PW-05 | D1 | C5 | R1 | IAE | = CP-EU-09 |
| CP-PW-06 | D2 | C1 | R2 | INCOMPLETOS | ✘ |
| CP-PW-07 | D2 | C2 | R1 | INCOMPLETOS | ✘ |
| CP-PW-08 | D2 | C3 | R1 | INCOMPLETOS | ✘ |
| CP-PW-09 | D2 | C4 | R3 | INCOMPLETOS | ✘ |
| CP-PW-10 | D2 | C5 | R2 | INCOMPLETOS | ✘ |
| CP-PW-11 | D3 | C1 | R3 | EXITO+SIN_CONEXION | ✘ |
| CP-PW-12 | D3 | C2 | R1 | ERROR(servidor) | ✘ |
| CP-PW-13 | D3 | C3 | R2 | SIN_CONEXION | ✘ |
| CP-PW-14 | D3 | C4 | R2 | SIN_CONEXION | ✘ |
| CP-PW-15 | D3 | C5 | R3 | IAE | ✘ |
| CP-PW-16 | D4 | C1 | R1 | MOTIVO_LARGO | = CP-EU-11 |
| CP-PW-17 | D4 | C2 | R3 | MOTIVO_LARGO | ✘ |
| CP-PW-18 | D4 | C3 | R2 | MOTIVO_LARGO | ✘ |
| CP-PW-19 | D4 | C4 | R1 | MOTIVO_LARGO | ✘ |
| CP-PW-20 | D4 | C5 | R1 | MOTIVO_LARGO | ✘ |
| CP-PW-21 | D5 | C1 | R1 | EXITO+TABLA | = CP-EU-03 |
| CP-PW-22 | D5 | C2 | R2 | ERROR(servidor) | ✘ |
| CP-PW-23 | D5 | C3 | R3 | SIN_CONEXION | ✘ |
| CP-PW-24 | D5 | C4 | R1 | SIN_CONEXION | ✘ |
| CP-PW-25 | D5 | C5 | R1 | IAE | ✘ |


### 7.3 VD

Orden de las variables: M (4 valores), S (2) y P (2). El mínimo es 8. Salen **8 casos** para **20 pares**, frente a 16.

| Id | S | P | M | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| VD-PW-01 | S1 | P1 | M1 | DATOS | = VD-EU-01 |
| VD-PW-02 | S2 | P2 | M1 | NULO | ✘ |
| VD-PW-03 | S1 | P2 | M2 | NULO | ✘ |
| VD-PW-04 | S2 | P1 | M2 | NULO | ✘ |
| VD-PW-05 | S1 | P1 | M3 | NULO | = VD-EU-05 |
| VD-PW-06 | S2 | P2 | M3 | NULO | ✘ |
| VD-PW-07 | S1 | P1 | M4 | NULO | = VD-EU-06 |
| VD-PW-08 | S2 | P2 | M4 | NULO | ✘ |


### 7.4 SK · constructor de tres parámetros

Tres variables de dos valores: bastan 4 casos (una matriz ortogonal), frente a 8. V es un objeto y N es null.

| Id | solicitudes | cambios | reloj | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SK-PW-01 | V | V | V | objeto creado | = SK-EU-01 |
| SK-PW-02 | V | N | N | `NullPointerException` | ✘ |
| SK-PW-03 | N | V | N | `NullPointerException` | ✘ |
| SK-PW-04 | N | N | V | `NullPointerException` | ✘ |

### 7.5 Comprobación con PICT

En esta carpeta hay un modelo por unidad con más de dos variables: `CdU30-SP.pict.txt`, `CdU30-CP.pict.txt` y `CdU30-VD.pict.txt`. Con cada uno va una semilla con los casos de las tablas anteriores (`CdU30-SP.semilla.txt`, etc.).

- `pict CdU30-SP.pict.txt` genera un conjunto propio de PICT, para comparar el número de casos.
- `pict CdU30-SP.pict.txt /e:CdU30-SP.semilla.txt` parte de los 78 casos de la tabla. Si ya cubren todos los pares, PICT no tiene que añadir ninguno.

PICT puede dar otro número de casos, porque usa otro algoritmo; lo que hay que comparar es la cobertura de los pares. Los modelos no usan `~`, porque aquí también cuentan los pares de dos valores inválidos. **Pendiente:** como en el CdU26 y el CdU14, PICT no está instalado en el equipo donde se ha hecho el diseño, así que la cobertura la ha comprobado solo el programa auxiliar.

### 7.6 Unidades con dos variables

**SC · `consultarPendientes`.** Precondición: el repositorio está como indica B. Postcondición: el repositorio no cambia.

| Id | F | B | Resultado esperado | Test actual |
|---|---|---|---|---|
| SC-PW-01 | F1 | B1 | `[S3, S6, S2, S4, S5, S1, S9]` | ✘ |
| SC-PW-02 | F1 | B2 | `[]` | ✘ |
| SC-PW-03 | F1 | B3 | ISE | ✘ |
| SC-PW-04 | F2 | B1 | `[S3, S6, S2, S4]` | ✘ |
| SC-PW-05 | F2 | B2 | `[]` | ✘ |
| SC-PW-06 | F2 | B3 | ISE | ✘ |
| SC-PW-07 | F3 | B1 | `[S5]` | ✘ |
| SC-PW-08 | F3 | B2 | `[]` | ✘ |
| SC-PW-09 | F3 | B3 | ISE | ✘ |
| SC-PW-10 | F4 | B1 | `[S1, S9]` | ✘ |
| SC-PW-11 | F4 | B2 | `[]` | ✘ |
| SC-PW-12 | F4 | B3 | ISE | ✘ |


**CQ · `consultarPendientes` del cliente.**

| Id | F | C | Resultado esperado | Test actual |
|---|---|---|---|---|
| CQ-PW-01 | F1 | C1 | TABLA(2) | ✘ |
| CQ-PW-02 | F1 | C2 | VACIA+MENSAJE | ✘ |
| CQ-PW-03 | F1 | C3 | VACIA+ERROR(servidor) | ✘ |
| CQ-PW-04 | F1 | C4 | SIN_CONEXION | ✘ |
| CQ-PW-05 | F1 | C5 | SIN_CONEXION | ✘ |
| CQ-PW-06 | F1 | C6 | IAE | ✘ |
| CQ-PW-07 | F2 | C1 | TABLA(2) | ✘ |
| CQ-PW-08 | F2 | C2 | VACIA+MENSAJE | ✘ |
| CQ-PW-09 | F2 | C3 | VACIA+ERROR(servidor) | ✘ |
| CQ-PW-10 | F2 | C4 | SIN_CONEXION | ✘ |
| CQ-PW-11 | F2 | C5 | SIN_CONEXION | ✘ |
| CQ-PW-12 | F2 | C6 | IAE | ✘ |


**CC · constructor del controlador del cliente.**

| Id | vista | cliente | Resultado esperado | Test actual |
|---|---|---|---|---|
| CC-PW-01 | V | V | objeto creado | ✘ |
| CC-PW-02 | V | N | `NullPointerException` | ✘ |
| CC-PW-03 | N | V | `NullPointerException` | ✘ |
| CC-PW-04 | N | N | `NullPointerException` | ✘ |

**HQ · `consultarPendientes` del cliente HTTP.** Oráculo: `GET` a la ruta de F y el resultado leído.

| Id | F | L | Resultado esperado | Test actual |
|---|---|---|---|---|
| HQ-PW-01 | F1 | L1 | RES(200) | ✘ |
| HQ-PW-02 | F1 | L2 | RES(400) | ✘ |
| HQ-PW-03 | F1 | L3 | RES(500) | ✘ |
| HQ-PW-04 | F1 | L4 | EC | ✘ |
| HQ-PW-05 | F1 | L5 | EC | ✘ |
| HQ-PW-06 | F1 | L6 | EC | ✘ |
| HQ-PW-07 | F1 | L7 | EC | ✘ |
| HQ-PW-08 | F1 | L8 | EC+INT | ✘ |
| HQ-PW-09 | F2 | L1 | RES(200) | ✘ |
| HQ-PW-10 | F2 | L2 | RES(400) | ✘ |
| HQ-PW-11 | F2 | L3 | RES(500) | ✘ |
| HQ-PW-12 | F2 | L4 | EC | ✘ |
| HQ-PW-13 | F2 | L5 | EC | ✘ |
| HQ-PW-14 | F2 | L6 | EC | ✘ |
| HQ-PW-15 | F2 | L7 | EC | ✘ |
| HQ-PW-16 | F2 | L8 | EC+INT | ✘ |
| HQ-PW-17 | F3 | L1 | RES(200) | ✘ |
| HQ-PW-18 | F3 | L2 | RES(400) | ✘ |
| HQ-PW-19 | F3 | L3 | RES(500) | ✘ |
| HQ-PW-20 | F3 | L4 | EC | ✘ |
| HQ-PW-21 | F3 | L5 | EC | ✘ |
| HQ-PW-22 | F3 | L6 | EC | ✘ |
| HQ-PW-23 | F3 | L7 | EC | ✘ |
| HQ-PW-24 | F3 | L8 | EC+INT | ✘ |


**HP · `cambiarPrioridad` del cliente HTTP.** Oráculo: `PUT` a la ruta de Y con el cuerpo de Y y el resultado leído; con Y4, `NullPointerException` sin enviar nada.

| Id | Y | L | Resultado esperado | Test actual |
|---|---|---|---|---|
| HP-PW-01 | Y1 | L1 | RES(200) | ✘ |
| HP-PW-02 | Y1 | L2 | RES(400) | ✘ |
| HP-PW-03 | Y1 | L3 | RES(404) | ✘ |
| HP-PW-04 | Y1 | L4 | RES(500) | ✘ |
| HP-PW-05 | Y1 | L5 | EC | ✘ |
| HP-PW-06 | Y1 | L6 | EC | ✘ |
| HP-PW-07 | Y1 | L7 | EC | ✘ |
| HP-PW-08 | Y1 | L8 | EC+INT | ✘ |
| HP-PW-09 | Y2 | L1 | RES(200) | ✘ |
| HP-PW-10 | Y2 | L2 | RES(400) | ✘ |
| HP-PW-11 | Y2 | L3 | RES(404) | ✘ |
| HP-PW-12 | Y2 | L4 | RES(500) | ✘ |
| HP-PW-13 | Y2 | L5 | EC | ✘ |
| HP-PW-14 | Y2 | L6 | EC | ✘ |
| HP-PW-15 | Y2 | L7 | EC | ✘ |
| HP-PW-16 | Y2 | L8 | EC+INT | ✘ |
| HP-PW-17 | Y3 | L1 | RES(200) | ✘ |
| HP-PW-18 | Y3 | L2 | RES(400) | ✘ |
| HP-PW-19 | Y3 | L3 | RES(404) | ✘ |
| HP-PW-20 | Y3 | L4 | RES(500) | ✘ |
| HP-PW-21 | Y3 | L5 | EC | ✘ |
| HP-PW-22 | Y3 | L6 | EC | ✘ |
| HP-PW-23 | Y3 | L7 | EC | ✘ |
| HP-PW-24 | Y3 | L8 | EC+INT | ✘ |
| HP-PW-25 | Y4 | L1 | NPE | ✘ |
| HP-PW-26 | Y4 | L2 | NPE | ✘ |
| HP-PW-27 | Y4 | L3 | NPE | ✘ |
| HP-PW-28 | Y4 | L4 | NPE | ✘ |
| HP-PW-29 | Y4 | L5 | NPE | ✘ |
| HP-PW-30 | Y4 | L6 | NPE | ✘ |
| HP-PW-31 | Y4 | L7 | NPE | ✘ |
| HP-PW-32 | Y4 | L8 | NPE | ✘ |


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


---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números de las decisiones son los del apartado 1.

### 8.1 SP y SC (d1 a d9)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SP-DC-01 | Todas a false | I1 E1 A3 P1 M1 R1 | OK(URGENTE) | PC1 | = SP-EU-01 |
| SP-DC-02 | d1 true | I2 E1 A3 P1 M1 R1 | DI(id) | PC2 | = SP-EU-07 |
| SP-DC-03 | d2 true | I1 E1 A3 P4 M1 R1 | DI(prioridad) | PC2 | = SP-EU-14 |
| SP-DC-04 | d3 true | I1 E1 A3 P1 M4 R1 | DI(motivo) | PC2 | = SP-EU-16 |
| SP-DC-05 | d4 true | I1 E1 A3 P1 M10 R1 | DI(longitud) | PC2 | = SP-EU-20 |
| SP-DC-06 | d5 true | I7 E1 A3 P1 M1 R1 | SNE | PC2 | = SP-EU-11 |
| SP-DC-07 | d6 true | I1 E2 A3 P1 M1 R1 | SNP | PC2 | = SP-EU-12 |
| SP-DC-08 | d7 true | I1 E1 A1 P1 M1 R1 | DI(misma) | PC2 | = SP-EU-15 |
| SP-DC-09 | d8 true: falla el registro | I1 E1 A3 P1 M1 R4 | ISE | PC2 | = SP-EU-23 |
| SC-DC-01 | d9 true (sin filtro) | F1 B1 | `[S3, S6, S2, S4, S5, S1, S9]` | — | = SC-PW-01 |
| SC-DC-02 | d9 false (S5 y S1 quedan fuera) | F2 B1 | `[S3, S6, S2, S4]` | — | = SC-PW-04 |

| Decisión | true | false |
|---|---|---|
| d1 `idSolicitud == null \|\| idSolicitud.trim().isBlank()` | SP-DC-02 | SP-DC-01 |
| d2 `nuevaPrioridad == null` | SP-DC-03 | SP-DC-01 |
| d3 `motivo == null \|\| motivo.trim().isBlank()` | SP-DC-04 | SP-DC-01 |
| d4 más de 200 caracteres | SP-DC-05 | SP-DC-01 |
| d5 no hay solicitud | SP-DC-06 | SP-DC-01 |
| d6 no está PENDIENTE | SP-DC-07 | SP-DC-01 |
| d7 misma prioridad | SP-DC-08 | SP-DC-01 |
| d8 falla el registro (`catch`) | SP-DC-09 | SP-DC-01 |
| d9 `filtro == null \|\| prioridad == filtro` | SC-DC-01 | SC-DC-02 |

Nueve casos es el mínimo para SP: las ocho decisiones acaban en excepción y hace falta uno que las deje todas a false.

### 8.2 Resto de unidades

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| MC-DC-01 | dm true (cambios de `SOL-001`) y false (el de `SOL-002`) | buscar `SOL-001` | los dos de `SOL-001` | = MC-EU-02 |
| QS-DC-01 | dq1 «fecha null» true | guardar sin fecha | parámetro 7 null | = QS-EU-02 |
| QS-DC-02 | dq1 false | guardar con fecha | parámetro 7 con la fecha | = QS-EU-01 |
| QS-DC-03 | dq2 «columna null» true | leer sin fecha | fecha null | = QS-EU-04 |
| QS-DC-04 | dq2 false | leer con fecha | la fecha | = QS-EU-03 |
| KQ-DC-01 | d1 true | S3 | `(true, "No hay solicitudes pendientes.", [])` | = KQ-EU-03 |
| KQ-DC-02 | d1 false y d2 true | S2 | `(true, "Se ha encontrado 1 solicitud pendiente.", [una])` | = KQ-EU-02 |
| KQ-DC-03 | d2 false | S1 | `(true, "Se han encontrado 2 solicitudes pendientes.", las dos)` | = KQ-EU-01 |
| CQ-DC-01 | d1 true | F1 C5 | SIN_CONEXION | = CQ-PW-05 |
| CQ-DC-02 | d1 false, d2 true y d3 false | F1 C1 | TABLA(2) | = CQ-PW-01 |
| CQ-DC-03 | d3 true | F1 C2 | VACIA+MENSAJE | = CQ-PW-02 |
| CQ-DC-04 | d2 false | F1 C3 | VACIA+ERROR(servidor) | = CQ-PW-03 |
| CP-DC-01 | d4 true | D2 C1 R1 | INCOMPLETOS | = CP-EU-10 |
| CP-DC-02 | d5 true | D4 C1 R1 | MOTIVO_LARGO | = CP-EU-11 |
| CP-DC-03 | d6 true | D1 C4 R1 | SIN_CONEXION | = CP-EU-08 |
| CP-DC-04 | d7 false | D1 C2 R1 | ERROR(servidor) | = CP-EU-06 |
| CP-DC-05 | d4, d5 y d6 false; d7 true | D1 C1 R1 | EXITO+TABLA | = CP-EU-01 |
| HQ-DC-01 | d1 «prioridad null» true y d2 false | F1 L1 | RES(200) | = HQ-PW-01 |
| HQ-DC-02 | d1 false | F2 L1 | RES(200) | = HQ-PW-09 |
| HQ-DC-03 | d2 true | F1 L4 | EC | = HQ-PW-04 |
| HP-DC-01 | d2 true | Y1 L5 | EC | = HP-PW-05 |
| HP-DC-02 | d2 false | Y1 L1 | RES(200) | = HP-PW-01 |
| VF-DC-01 | d1 true | Todas | null | = VF-EU-01 |
| VF-DC-02 | d1 false | URGENTE | `URGENTE` | = VF-EU-02 |
| VD-DC-01 | d2 true | S2 P1 M1 | NULO | = VD-EU-03 |
| VD-DC-02 | d2 false | S1 P1 M1 | DATOS | = VD-EU-01 |
| VS-DC-01 | d3 «fecha null» true | sin fecha | columna vacía | = VS-EU-03 |
| VS-DC-02 | d3 false | con fecha | `01/12/2026 10:00` | = VS-EU-02 |

Las precondiciones y postcondiciones son las del caso al que remite cada fila. SK, QC, SR, SS, KP, KK, CC, HU y VB no tienen `if`: sus caminos de excepción se cubren como salidas en el apartado 4.

---

## 9. MC/DC

Hay cinco decisiones con más de una condición. Para `n` condiciones bastan `n + 1` casos. Java evalúa en cortocircuito: en `A || B`, si A es true, B no se evalúa. En esas filas se pone «–».

### 9.1 SP · d1, `idSolicitud == null || idSolicitud.trim().isBlank()`

| Id | Fila (A null, B en blanco) | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SP-MC-01 | (true, –): domina A | I2 E1 A3 P1 M1 R1 | DI(id) | PC2 | = SP-EU-07 |
| SP-MC-02 | (false, true): domina B | I4 E1 A3 P1 M1 R1 | DI(id) | PC2 | = SP-EU-09 |
| SP-MC-03 | (false, false): dominan A y B | I1 E1 A3 P1 M1 R1 | OK(URGENTE) | PC1 | = SP-EU-01 |

### 9.2 SP · d3, `motivo == null || motivo.trim().isBlank()`

| Id | Fila (A null, B en blanco) | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SP-MC-04 | (true, –): domina A | I1 E1 A3 P1 M4 R1 | DI(motivo) | PC2 | = SP-EU-16 |
| SP-MC-05 | (false, true): domina B | I1 E1 A3 P1 M6 R1 | DI(motivo) | PC2 | = SP-EU-18 |
| SP-MC-06 | (false, false): dominan A y B | I1 E1 A3 P1 M1 R1 | OK(URGENTE) | PC1 | = SP-EU-01 |

### 9.3 SC · d9, `filtro == null || prioridad == filtro`

| Id | Fila (A sin filtro, B misma prioridad) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SC-MC-01 | (true, –): domina A | F1 B1 | las siete pendientes | = SC-PW-01 |
| SC-MC-02 | (false, true): S3, S6, S2 y S4 entran | F2 B1 | `[S3, S6, S2, S4]` | = SC-PW-04 |
| SC-MC-03 | (false, false): S5 y S1 quedan fuera | F2 B1 | `[S3, S6, S2, S4]` | = SC-PW-04 |

La decisión se evalúa una vez por solicitud, así que las filas 2 y 3 salen en el mismo caso, con solicitudes distintas.

### 9.4 VD · d2, `solicitud == null || prioridad == null || motivo.isEmpty()`

| Id | Fila (A sin selección, B sin prioridad, C motivo vacío) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VD-MC-01 | (true, –, –): domina A | S2 P1 M1 | NULO | = VD-EU-03 |
| VD-MC-02 | (false, true, –): domina B | S1 P2 M1 | NULO | = VD-EU-04 |
| VD-MC-03 | (false, false, true): domina C | S1 P1 M3 | NULO | = VD-EU-05 |
| VD-MC-04 | (false, false, false) | S1 P1 M1 | DATOS | = VD-EU-01 |

### 9.5 VF · d1, `e == null || e es "Todas"`

| Fila | A (null) | B (Todas) | A o B | Caso |
|---|---|---|---|---|
| 1 | true | – | true | **imposible**: el desplegable no es editable y siempre tiene una opción (apartado 2) |
| 2 | false | true | true | VF-MC-01 = VF-EU-01 |
| 3 | false | false | false | VF-MC-02 = VF-EU-02 |

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VF-MC-01 | (false, true): domina B | Todas | null | = VF-EU-01 |
| VF-MC-02 | (false, false) | URGENTE | `URGENTE` | = VF-EU-02 |

A no se puede demostrar: la fila 1 no se puede provocar desde la vista.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SP | 13.860 | 24 | 78 | 9 | 6 (2 decisiones) |
| SC | 12 | 6 | 12 | 2 | 3 |
| SK | 8 + 2 | 6 | 4 | — | — |
| MC / QC / QS | 5 / 7 / 6 | 5 / 7 / 6 | — | 1 / — / 4 | — |
| SR / SS | 5 / 3 | 5 / 3 | — | — | — |
| KQ / KP / KK | 5 / 6 / 2 | 5 / 6 / 2 | — | 3 / — / — | — |
| CQ / CP / CC | 12 / 75 / 4 | 7 / 11 / 3 | 12 / 25 / 4 | 4 / 5 / — | — |
| HQ / HP / HU | 24 / 32 / 12 | 10 / 11 / 7 | 24 / 32 / 12 | 3 / 2 / — | — |
| VF / VD / VS / VB | 4 / 16 / 4 / 2 | 4 / 6 / 4 / 2 | — / 8 / — / — | 2 / 2 / 2 / — | 2 (fila imposible) / 4 / — / — |
| **Total** | | **140** | **211** | **39** | **15** |

En las unidades de dos variables, los casos each use son un subconjunto de los pairwise. El documento tiene **361 identificadores** de casos T.4 (sin contar los 13 de integración, RT):

| Situación | Casos |
|---|---|
| ✔ Ya cubiertos por los tests actuales | 0 |
| ◐ Cubiertos en parte | 0 |
| = Repiten las entradas de otro caso | 64 |
| ✘ Sin cubrir | 297 |
| **Por implementar (✘)** | **297** |

Hay 2 casos marcados con ⚠ (los de PX-1).

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos. Solo queda por probar lo excluido en el apartado 2.
- **Pairwise:** todos los pares posibles. En SP son 430 pares en 78 casos, frente a 13.860 del producto cartesiano.
- **Decisiones:** las 27 decisiones de las unidades incluidas dan true y false, con 39 casos (8 en SP, 1 en SC, 1 en MC, 2 en QS, 2 en KQ, 3 en CQ, 4 en CP, 2 en HQ, 1 en HP, 1 en VF, 1 en VD y 1 en VS).
- **MC/DC:** las 5 decisiones compuestas, con `n + 1` casos cada una, salvo la fila imposible de 9.5. En las decisiones de una sola condición, la cobertura de decisiones ya equivale a MC/DC.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Orden de validación fijado.** El oráculo de pairwise con varios inválidos es exacto, pero pairwise detecta mal los caminos correctos: ninguno de los 78 casos de SP cambia la prioridad. Los prueba each use.
- **Reloj inyectado.** La fecha del registro del cambio (H) y la fecha de la solicitud del CdU12 se pueden comprobar sin depender del momento de la ejecución.
- **`trim()` antes de validar.** El servicio valida el mismo texto que guarda, como se corrigió en el PX-2 del CdU26: un motivo con solo caracteres de control se rechaza (M7) y la longitud se cuenta sin los espacios de los extremos (M11).
- **Lectura y escritura separadas.** El servicio lee la solicitud, comprueba su estado y después la guarda entera con `guardar`. Entre la lectura y la escritura otra operación puede cambiarla: de ahí sale PX-1, como el problema que el CdU15 resolvió con `cancelarPendiente`.
- **Reutilización del CdU12 y del CdU29.** No hay métodos nuevos en `SolicitudRepositorio`, así que no se ha tocado ningún doble de otros casos de uso. A cambio, el CdU30 ha tenido que cambiar `SolicitudPrueba`, `ServicioSolicitudesImpl` y `SolicitudRepositorioMySql`, que tienen sus propias unidades (SR, SS y QS).

---

## 11. Suposiciones del equipo

El contrato (Javadoc de las interfaces) y RF-21 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. Las «Acordadas» son decisiones tomadas en la fase 0; SU-9 a SU-14 se propusieron al diseñar y el equipo las ha acordado después. Las suposiciones SU no destapan un fallo: dejan escrito lo que se ha supuesto para poder escribir el oráculo.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SU-1 | Qué solicitudes gestiona el CdU30 | Solo las diagnósticas (`SolicitudPrueba`) PENDIENTES | Son la cola que cita el CdU25. Las de seguimiento siguen en el CdU29 | Acordada |
| SU-2 | Cómo se mide la antigüedad | Con `fechaSolicitud`, que rellena el CdU12 al solicitar, y la columna `fecha_solicitud DATETIME NULL` | La solicitud no tenía ninguna fecha y los ids son aleatorios | Acordada |
| SU-3 | Longitud máxima del motivo | 200 caracteres, contados con `length()` | La misma que el motivo de cancelación del CdU27 (D-016) | Acordada |
| SU-4 | Qué pasa si la nueva prioridad es la que ya tiene | Se rechaza con `DI(misma)` (400) | Un cambio que no cambia nada no debe dejar un registro. El CdU29 sí lo acepta, sin registro | Acordada |
| SU-5 | Dónde se registran los cambios | En memoria y en MySQL (tabla `cambio_prioridad`) | Como el resto de datos con MySQL configurado (D-010) | Acordada |
| SU-6 | Qué pasa si falla el registro del cambio | La solicitud vuelve a su prioridad y se propaga el error (todo o nada) | Como en el CdU27 (D-016) | Acordada |
| SU-7 | Dónde van las solicitudes sin fecha | Al final de su prioridad | Son las históricas, anteriores a guardar la fecha | Acordada |
| SU-8 | Quién puede cambiar prioridades | Cualquiera: no hay inicio de sesión; queda un `TODO(permisos)` | Como en el CdU26 | Acordada |
| SU-9 | Orden de dos solicitudes con la misma prioridad y la misma fecha | Por id (S3 antes que S6) | Sin un último criterio el orden dependería del repositorio y el oráculo no sería exacto | Acordada |
| SU-10 | Precisión de la antigüedad en MySQL | Al segundo: `DATETIME` sin fracciones redondea los segundos, así que dos solicitudes del mismo segundo se ordenan por id | Es lo que hace la columna; no tiene caso unitario (la consulta SQL está excluida) | Acordada |
| SU-11 | Cómo se escribe la prioridad | En la URL de la consulta, sin distinguir mayúsculas (RT-02); en el cuerpo del `PUT`, en mayúsculas, como el resto de enumerados del proyecto: `urgente` es una petición mal formada (RT-11) | El cliente siempre la envía en mayúsculas | Acordada |
| SU-12 | Qué hace el cliente HTTP con el id null | Lanza `NullPointerException` sin enviar nada (HP con Y4) | Es una precondición: el controlador solo envía datos de una fila seleccionada. Como en el CdU14 | Acordada |
| SU-13 | Qué se muestra si el cambio sale bien y falla el refresco | El éxito y después el error de conexión | La prioridad sí ha cambiado. Como la SU-2 del CdU26 | Acordada |
| SU-14 | Si la longitud del motivo cuenta los espacios de los extremos | No: se cuenta el motivo recortado, que es el que se guarda (M11 es válido) | Se valida el mismo texto que se guarda | Acordada |

---

## Anexo A. Posibles fallos

PX-1 se encontró leyendo el código, al diseñar la conjetura de errores de los repositorios (R5). El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | `cambiarPrioridad` lee la solicitud, comprueba que está PENDIENTE y después guarda la solicitud entera con `guardar`. Si entre la lectura y la escritura otra operación la cita (CdU25) o la cancela (CdU15, CdU27), el CdU30 la vuelve a dejar PENDIENTE con la nueva prioridad: la solicitud se podría citar dos veces. Lo mismo pasa con la restauración de SU-6 | `SNP`: la solicitud ya no está pendiente, se queda CITADA con su prioridad y no se registra ningún cambio (PC3) | `ServicioGestionPrioridades`: «Cambia la prioridad de una solicitud PENDIENTE» y `SolicitudNoPendienteException` «si la solicitud no está PENDIENTE». El CdU15 evitó el mismo problema con `cancelarPendiente`, que comprueba y cambia en una sola operación | SP-EU-24 y el SP-PW marcado |

## Anexo B. Implementación (fase 3)

- Todos los casos son ✘ y se implementan en clases nuevas terminadas en `CdU30Test`, en el mismo paquete que la clase probada. No se cambia ningún test de otros casos de uso. Los «= ID» se implementan una sola vez, y el caso que los implementa lo indica en su nombre (por ejemplo, `SP-EU-01 = SP-DC-01 = SP-MC-03`).
- Los casos se agrupan con `@Nested` como en el CdU14: `EachUse` y `Pairwise`. No hay grupos `Decisiones` ni `McDc`, porque todos sus casos repiten entradas de each use o de pairwise (apartados 8 y 9). Los ⚠ van en métodos aparte (`posibleFalloPx1...`). Cada test lleva en `@DisplayName` el id de su caso.
- Los pairwise de SP, CP y VD se leen con `@CsvFileSource` (delimitador `|`), sin los casos que repiten each use: en `servidor/src/test/resources/cdu30/`, `sp-pairwise.csv` (76 casos) y `sp-pairwise-px1.csv` (1); en `cliente/src/test/resources/cdu30/`, `cp-pairwise.csv` (20) y `vd-pairwise.csv` (5). Los de las demás unidades van en `@CsvSource`.
- **Tabla de clases de test:**

| Clase de test | Módulo | Unidades | Casos (sin «=») |
|---|---|---|---|
| `ServicioGestionPrioridadesImplCdU30Test` | servidor | SP, SC, SK | 122 |
| `CambioPrioridadRepositorioEnMemoriaCdU30Test` | servidor | MC | 5 |
| `CambioPrioridadRepositorioMySqlCdU30Test` | servidor | QC | 7 |
| `SolicitudRepositorioMySqlCdU30Test` | servidor | QS (y QP, anexo C) | 6 (+4) |
| `SolicitudRepositorioEnMemoriaCdU30Test` (añadida al corregir PX-1) | servidor | MP e IP (anexo C) | 16 |
| `SolicitudPruebaCdU30Test` | servidor | SR | 5 |
| `ServicioSolicitudesImplCdU30Test` | servidor | SS | 3 |
| `ControladorGestionPrioridadesCdU30Test` | servidor | KQ, KP, KK | 13 |
| `RutasGestionPrioridadesTest` | servidor | RT (integración) | 13 |
| `ControladorGestionarPrioridadesImplCdU30Test` | cliente | CQ, CP, CC | 47 |
| `ClienteGestionPrioridadesHttpCdU30Test` | cliente | HQ, HP, HU | 68 |
| `VentanaGestionarPrioridadesCdU30Test` | cliente | VF, VD, VS, VB | 21 |

- Auxiliar: `CasoGestionPrioridades`, que traduce los códigos de los apartados 4.1 y 4.2 y tiene los repositorios que fallan (R2 a R4, B3) o que cambian la solicitud entre la búsqueda y el guardado (R5).
- Dobles: repositorios en memoria que fallan cuando se les indica; Mockito para JDBC; el `HttpClientFalso` del paquete `solicitud` del cliente si existe, o una copia del del CdU14 que acepte también `PUT`; vista y cliente hechos a mano para el controlador del cliente; servicio hecho a mano para el controlador del servidor.
- Los tests de la ventana se omiten donde no hay pantalla (`JavaFxEnTests`).

### JaCoCo en rutas con caracteres no ASCII

Como en el CdU14 y el CdU26, en la carpeta local, cuya ruta contiene `3º`, JaCoCo no mide nada. Los datos de cobertura son de una copia en una ruta sin `º`.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Con el código tal como quedó en la fase 1, `mvn test -Dmaven.test.failure.ignore=true` ejecuta los dos módulos:

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 3.258 (3.084 anteriores y 174 nuevos) | 3.239 | 2 | 17 (anteriores, de otros casos de uso) |
| cliente | 2.449 (2.314 anteriores y 135 nuevos) | 2.449 | 0 | 0 |
| **Total** | **5.707** (5.398 anteriores y **309** nuevos) | **5.688** | **2** | **17** |

Los 309 tests nuevos implementan los 297 casos ✘ y los 13 casos de integración RT (VB-EU-01 y 02 van en un solo test). Los 2 que fallan son exactamente los casos ⚠ de PX-1. No falla ningún otro caso, ni ningún test anterior del proyecto:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-1 | 2: SP-EU-24 y SP-PW-13 | Cambiaba la prioridad y la dejaba PENDIENTE aunque otra operación la hubiera citado entre la lectura y el guardado; además registraba el cambio |

### Fallos corregidos

Las entradas y los oráculos de los tests no se han cambiado.

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PX-1 | Incumple el contrato de `ServicioGestionPrioridades` («Cambia la prioridad de una solicitud PENDIENTE»; `SolicitudNoPendienteException` «si la solicitud no está PENDIENTE») | `SolicitudRepositorio` tiene un método nuevo, `cambiarPrioridadPendiente(id, prioridadEsperada, nuevaPrioridad)`, que solo cambia la prioridad si la solicitud sigue PENDIENTE y con la prioridad que se leyó, y devuelve si lo ha hecho. Es `default`, como `cancelarPendiente` del CdU15, así que ningún doble de otros casos de uso cambia; `SolicitudRepositorioEnMemoria` lo hace en un método `synchronized` y `SolicitudRepositorioMySql` con una sola sentencia: `UPDATE solicitud SET prioridad = ? WHERE id = ? AND estado = 'PENDIENTE' AND prioridad = ?`. `ServicioGestionPrioridadesImpl` lo usa en lugar de `guardar`: si devuelve false, lanza `SolicitudNoPendienteException` y no registra nada. La restauración de la SU-6 también usa ese método (de la nueva prioridad a la anterior), así que solo vuelve atrás si nadie ha cambiado la solicitud entretanto | SP-EU-24 y SP-PW-13 |

### Fallos sin corregir: tests desactivados

Ninguno. El CdU30 no tiene ningún test con `@Disabled`.

### Qué cambia la corrección en el diseño

Los apartados 1 a 10 describen el código anterior a la corrección. Lo que cambia es esto:

**SP.** En el pseudocódigo de 1.1, `solicitudes.guardar(actualizada)` pasa a ser:

```
d10: si !solicitudes.cambiarPrioridadPendiente(id, prioridad leída, nuevaPrioridad) -> SolicitudNoPendienteException
...
d8: si falla el registro -> solicitudes.cambiarPrioridadPendiente(id, nuevaPrioridad, prioridad leída); se relanza
```

| Decisión | true | false |
|---|---|---|
| d10 (nueva): la solicitud ya no está PENDIENTE con la prioridad leída | SP-EU-24 y SP-PW-13 | SP-EU-01 |

- **R3** («falla el guardado de la solicitud») ahora falla en `cambiarPrioridadPendiente`, que es donde se guarda. El doble de `CasoGestionPrioridades` falla en los dos métodos.
- **R5** sigue simulando la otra operación en `buscarPorId`: cita la solicitud después de que el servicio la lea, así que el método atómico la encuentra CITADA y devuelve false.
- **Valor nuevo R6** (CJ): falla el registro y, justo antes, otra operación cita la solicitud. Comprueba que la restauración de la SU-6 es condicional.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SP-EU-25 | Falla el registro y otra operación cita la solicitud antes de restaurarla | I1 E1 A3 P1 M1 R6 | ISE | SOL-001 queda CITADA con la prioridad URGENTE (la restauración no deshace la cita) y no se registra ningún cambio | ✔ `ServicioGestionPrioridadesImplCdU30Test.restauracionCondicional` |

**Unidades nuevas.** El método atómico tiene tres implementaciones, y cada una es una unidad:

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `SolicitudRepositorioEnMemoria` | `cambiarPrioridadPendiente` | MP |
| servidor | `SolicitudRepositorio` (versión `default`, la de los dobles) | `cambiarPrioridadPendiente` | IP |
| servidor | `SolicitudRepositorioMySql` | `cambiarPrioridadPendiente` | QP |

Valores de MP e IP (SOL-001 guardada con ORDINARIO, médico `00000001R` y fecha 01/12/2026 09:00; nueva prioridad URGENTE):

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| estado guardado (E) | PENDIENTE / CITADA / CANCELADA / no existe | **E1** / **E2** / **E3** / **E4** | CE, CJ |
| prioridad esperada (X) | la guardada / otra | **X1** ORDINARIO / **X2** PREFERENTE | CE, CJ |

Salidas: true (la solicitud queda con URGENTE y el resto igual) o false (el repositorio no cambia). Dos variables: pairwise coincide con el producto cartesiano (4 × 2 = 8); each use son MP-PW-01, 02, 03, 05 y 07 (igual en IP).

| Id (MP / IP) | E | X | Resultado esperado | Test actual |
|---|---|---|---|---|
| MP-PW-01 / IP-PW-01 | E1 | X1 | true | ✔ |
| MP-PW-02 / IP-PW-02 | E1 | X2 | false | ✔ |
| MP-PW-03 / IP-PW-03 | E2 | X1 | false | ✔ |
| MP-PW-04 / IP-PW-04 | E2 | X2 | false | ✔ |
| MP-PW-05 / IP-PW-05 | E3 | X1 | false | ✔ |
| MP-PW-06 / IP-PW-06 | E3 | X2 | false | ✔ |
| MP-PW-07 / IP-PW-07 | E4 | X1 | false | ✔ |
| MP-PW-08 / IP-PW-08 | E4 | X2 | false | ✔ |

Decisión de MP e IP: `solicitud == null || estado != PENDIENTE || prioridad != esperada`, con tres condiciones (A no existe, B no está PENDIENTE, C otra prioridad). Decisiones: MP-DC-01 / IP-DC-01 true (= PW-07) y MP-DC-02 / IP-DC-02 false (= PW-01). MC/DC, con `n + 1` = 4 casos:

| Id (MP / IP) | Fila (A, B, C) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| MP-MC-01 / IP-MC-01 | (true, –, –): domina A | E4 X1 | false | = PW-07 |
| MP-MC-02 / IP-MC-02 | (false, true, –): domina B | E2 X1 | false | = PW-03 |
| MP-MC-03 / IP-MC-03 | (false, false, true): domina C | E1 X2 | false | = PW-02 |
| MP-MC-04 / IP-MC-04 | (false, false, false) | E1 X1 | true | = PW-01 |

QP (con dobles de JDBC; la sentencia SQL no se ejecuta):

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| QP-EU-01 = QP-DC-02 | Se cambia una fila | `executeUpdate` = 1 | true; parámetros `URGENTE`, `SOL-001` y `ORDINARIO` | ✔ |
| QP-EU-02 = QP-DC-01 | No se cambia ninguna (ya no está pendiente o ha cambiado) | `executeUpdate` = 0 | false | ✔ |
| QP-EU-03 | La base de datos falla | `SQLException("detalle interno")` | ISE «No se pudo cambiar la prioridad de la solicitud.» | ✔ |
| QP-EU-04 | La comprobación y el cambio van en una sola sentencia | — | la consulta es `UPDATE solicitud SET prioridad = ? WHERE id = ? AND estado = 'PENDIENTE' AND prioridad = ?` | ✔ |

Con esto, el diseño suma 1 caso each use en SP, 16 pairwise (8 de MP y 8 de IP), 4 each use de QP, 6 casos de decisiones y 8 de MC/DC, que repiten entradas de los anteriores. Los tests están en `SolicitudRepositorioEnMemoriaCdU30Test` (MP e IP, clase nueva) y en `SolicitudRepositorioMySqlCdU30Test` (QP, en un `@Nested` nuevo).

### Surefire (segunda ejecución)

`mvn verify` termina en **BUILD SUCCESS**, sin ignorar fallos de test.

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 3.279 (3.084 anteriores y 195 nuevos) | 3.262 | 0 | 17 (anteriores) |
| cliente | 2.449 (2.314 anteriores y 135 nuevos) | 2.449 | 0 | 0 |
| **Total** | **5.728** (5.398 anteriores y **330** nuevos) | **5.711** | **0** | **17** |

Los 330 nuevos son los 309 de la primera ejecución y los 21 añadidos al corregir PX-1 (SP-EU-25, 16 de MP e IP y 4 de QP).

| Clase nueva | Primera ejecución | Fallan | Ejecución final | Fallan |
|---|---|---|---|---|
| `ServicioGestionPrioridadesImplCdU30Test` | 122 | 2 (PX-1) | 123 | 0 |
| `CambioPrioridadRepositorioEnMemoriaCdU30Test` | 5 | 0 | 5 | 0 |
| `CambioPrioridadRepositorioMySqlCdU30Test` | 7 | 0 | 7 | 0 |
| `SolicitudRepositorioMySqlCdU30Test` | 6 | 0 | 10 | 0 |
| `SolicitudRepositorioEnMemoriaCdU30Test` | — | — | 16 | 0 |
| `SolicitudPruebaCdU30Test` | 5 | 0 | 5 | 0 |
| `ServicioSolicitudesImplCdU30Test` | 3 | 0 | 3 | 0 |
| `ControladorGestionPrioridadesCdU30Test` | 13 | 0 | 13 | 0 |
| `RutasGestionPrioridadesTest` (integración) | 13 | 0 | 13 | 0 |
| `ControladorGestionarPrioridadesImplCdU30Test` | 47 | 0 | 47 | 0 |
| `ClienteGestionPrioridadesHttpCdU30Test` | 68 | 0 | 68 | 0 |
| `VentanaGestionarPrioridadesCdU30Test` | 20 | 0 | 20 | 0 |
| **Total** | **309** | **2** | **330** | **0** |

### JaCoCo (segunda ejecución, copia sin `º`)

Cobertura que dan **solo los tests del CdU30** (`-Dtest='*CdU30Test,RutasGestionPrioridadesTest'`).

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioGestionPrioridadesImpl` (crítica) | 42/42 (100 %) | 22/22 (100 %) |
| servidor | `ControladorGestionPrioridades` | 15/15 (100 %) | 4/4 (100 %) |
| servidor | `RutasGestionPrioridades` (excluida; la cubre `RutasGestionPrioridadesTest`) | 36/36 (100 %) | 7/8 (88 %) |
| servidor | `CambioPrioridadRepositorioEnMemoria` | 7/7 (100 %) | sin ramas |
| servidor | `CambioPrioridadRepositorioMySql`: `guardar` y `buscarPorSolicitud` | 13/13 y 14/14 (100 %) | 2/2 (100 %) |
| servidor | `CambioPrioridadRepositorioMySql` (clase entera) | 30/41 (73 %) | 2/6 (33 %) |
| servidor | `SolicitudRepositorioEnMemoria.cambiarPrioridadPendiente` | 6/6 (100 %) | 6/6 (100 %) |
| servidor | `SolicitudRepositorio.cambiarPrioridadPendiente` (`default`) | 6/6 (100 %) | 6/6 (100 %) |
| servidor | `SolicitudRepositorioMySql`: `cambiarPrioridadPendiente`, `convertir` y `fecha` | 8/8, 6/6 y 1/1 (100 %) | 2/2 y 2/2 (100 %) |
| servidor | `SolicitudRepositorioMySql.guardar` | 14/16 (88 %) | 2/2 (100 %) |
| servidor | `SolicitudPrueba` | 7/7 (100 %) | sin ramas |
| cliente | `ControladorGestionarPrioridadesImpl` | 41/41 (100 %) | 14/14 (100 %) |
| cliente | `ClienteGestionPrioridadesHttp` | 38/40 (95 %) | 4/4 (100 %) |
| cliente | `VentanaGestionarPrioridades` | 61/72 (85 %) | 13/14 (93 %) |
| ambos | records del CdU30 (`CambioPrioridad`, `DatosCambioPrioridad`, `Resultado...`, `SolicitudPrueba` del cliente) | 100 % | 1/2 en los `ResultadoConsultaPrioridades` |

Lo que falta está excluido en el apartado 2:
- **`CambioPrioridadRepositorioMySql`:** el constructor sin parámetros y la lectura de las variables de entorno (11 líneas y 4 ramas).
- **`SolicitudRepositorioMySql.guardar`:** el `catch` de `SQLException`, que es del CdU12 y tiene sus propios tests. `solicitar` de `ServicioSolicitudesImpl` también tiene sin cubrir aquí las validaciones del CdU12 (14/21 líneas con los tests del CdU30); con todos los tests del proyecto se cubren.
- **`VentanaGestionarPrioridades`:** los diálogos (`mostrarMensaje`, `mostrarExito`, `mostrarError` y `mostrarDialogo`, 11 líneas) y la fila imposible de 9.5 (`e == null` en `obtenerFiltro`).
- **`ClienteGestionPrioridadesHttp`:** el constructor de un parámetro (2 líneas), que crea un `HttpClient` real; HU prueba el que recibe el `HttpClient`.
- **`RutasGestionPrioridades`:** la rama «prioridad en blanco» (`?prioridad=`), que no está entre los casos RT.
- **`ResultadoConsultaPrioridades`:** la rama de la lista null del constructor compacto (records excluidos).

Módulo completo, con todos los tests del proyecto: servidor, 90,5 % de LINE y 81,8 % de BRANCH; cliente, 86,9 % y 88,5 %. `mvn verify` en la copia termina con «All coverage checks have been met»: las reglas del `pom.xml` se cumplen.
