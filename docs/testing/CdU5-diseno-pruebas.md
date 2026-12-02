# CdU5 · Notificar: diseño de las pruebas

Requisito: Req2, el sistema envía notificaciones a los pacientes (por SMS o en la aplicación) y guarda su historial.
Metodología: ISO II, T.4 Gestión de Testing, con el formato de [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D1`, `A4`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SN` servicio (notificar, **método crítico**), `SH` servicio (historial), `SC` sus constructores; `CN` y `CH` controlador del servidor (notificar e historial), `CK` su constructor; `MR`, `MC` y `MG` repositorio en memoria (`buscarPorPaciente`, `contar` y `guardar`); `KN` y `KH` controlador del cliente (notificar y ver historial), `KK` su constructor; `HN` y `HH` cliente HTTP (notificar e historial), `HU` sus constructores; `VD`, `VN`, `VH`, `VL` y `VC` ventana (datos del formulario, DNI, historial, limpiar y texto del canal). Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `PF` posible fallo (caso escrito solo para un posible fallo).
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado de cada uno está en el anexo C.
- `␣` es un espacio. Los tests existentes se citan como `Clase.método`, sin el paquete.
- **VL** valores límite. Se usa la variante **pesada**: el límite, el valor anterior y el siguiente (por ejemplo 99, 100 y 101 caracteres), porque los máximos de asunto (100) y mensaje (500) son justo los de las columnas de la base de datos.

---

## 1. Pseudocódigo

### 1.1 `ServicioNotificacionesImpl` (servidor)

```
constructor(pacientes, notificaciones, pasarela, reloj)
    si alguno es null -> NullPointerException
constructor(pacientes, notificaciones, pasarela)          # usa el reloj del sistema

notificar(datos, tipo)
    d1: si datos es null -> NotificacionInvalidaException("Los datos de la notificación son obligatorios.")
    si tipo es null -> NullPointerException
    dni <- normalizarDni(datos.dniPaciente)
    d3: si datos.canal es null -> NotificacionInvalidaException("El campo canal es obligatorio.")
    asunto  <- texto(datos.asunto, "asunto", 100)
    mensaje <- texto(datos.mensaje, "mensaje", 500)
    d8: si pacientes.buscarPorDni(dni) no encuentra nada -> PacienteNoEncontradoException
    destino <- destino(paciente, canal)
    id <- "NOT-" + (notificaciones.contar() + 1) con al menos 3 cifras
    notificacion <- (id, dni, tipo, canal, destino, asunto, mensaje, ahora(reloj))
    pasarela.enviar(notificacion)              # PasarelaNoDisponibleException: no se guarda
    notificaciones.guardar(notificacion)       # IllegalStateException: ya se ha enviado
    devolver notificacion

historialPaciente(dni)
    devolver notificaciones.buscarPorPaciente(normalizarDni(dni))

normalizarDni(dni)
    d2: si dni es null O está en blanco -> NotificacionInvalidaException("El campo dni es obligatorio.")
    devolver dni recortado y en mayúsculas

texto(valor, campo, maximo)
    d4/d6: si valor es null O está en blanco -> NotificacionInvalidaException("El campo <campo> es obligatorio.")
    d5/d7: si valor recortado tiene más de maximo caracteres -> NotificacionInvalidaException("... no puede tener más de <maximo> caracteres.")
    devolver valor recortado

destino(paciente, canal)
    d9:  si canal es APLICACION -> devolver paciente.dni
    d10: si paciente.telefono es null O está en blanco -> NotificacionInvalidaException("... no tiene teléfono ...")
    devolver paciente.telefono
```

### 1.2 `ControladorNotificaciones` (servidor)

```
notificar(datos)
    intentar
        n <- servicio.notificar(datos, GENERAL)
        d1: mensaje <- si n.canal es SMS: "Notificación <id> enviada por SMS al <destino>."
                       si no: "Notificación <id> enviada a la aplicación del paciente <destino>."
        devolver (true, mensaje, n.id)
    si NotificacionInvalida o PacienteNoEncontrado -> (false, mensaje de la excepción, null)
    si PasarelaNoDisponible -> (false, PASARELA_NO_DISPONIBLE, null)
    si IllegalStateException -> (false, ERROR_INTERNO, null)

historialPaciente(dni)
    intentar lista <- servicio.historialPaciente(dni); devolver (true, "<n> notificación(es) encontradas.", lista)
    si NotificacionInvalida -> (false, mensaje, []);  si IllegalStateException -> (false, ERROR_INTERNO, [])
```

### 1.3 `NotificacionRepositorioEnMemoria` (servidor)

```
guardar(n)               añadir a la lista
buscarPorPaciente(dni)   las de dniPaciente.equalsIgnoreCase(dni), ordenadas por fecha y, a igual fecha, por id, de mayor a menor
contar()                 tamaño de la lista
```

### 1.4 `ControladorNotificarImpl` (cliente)

```
notificar()
    datos <- vista.obtenerDatos()
    d1: si datos es null -> vista.mostrarError(SIN_CANAL); fin
    intentar
        r <- cliente.notificar(datos)
        d2: si r.correcto -> vista.mostrarExito(r.mensaje); vista.limpiarMensaje(); verHistorial()
            si no         -> vista.mostrarError(r.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)

verHistorial()
    dni <- vista.obtenerDniPaciente()
    d3: si dni es null O está en blanco -> vista.mostrarError(SIN_DNI); fin
    intentar
        r <- cliente.historialPaciente(dni recortado)
        d4: si r.correcto -> vista.mostrarHistorial(r.notificaciones, r.mensaje)
            si no         -> vista.mostrarHistorial([], ""); vista.mostrarError(r.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)
```

### 1.5 `ClienteNotificacionesHttp` (cliente)

```
constructor(url, http)       si alguno es null -> NullPointerException; quita las barras finales
notificar(datos)             POST url + "/notificaciones" con los datos en JSON; devuelve ResultadoNotificacion
historialPaciente(dni)       GET url + "/pacientes/" + segmento(dni) + "/notificaciones"; devuelve RespuestaListadoNotificaciones
enviar(peticion, tipo)       http.send; leer el JSON ignorando campos desconocidos
                             si IOException -> ErrorComunicacionException
                             si InterruptedException -> marcar el hilo como interrumpido y ErrorComunicacionException
```

### 1.6 `VentanaNotificar` (cliente)

```
obtenerDatos()        d1: si no hay canal elegido -> null; si no, (dni, canal, asunto, mensaje) recortados
obtenerDniPaciente()  texto del DNI recortado
mostrarHistorial(l, m) filas <- l; etiqueta <- m
limpiarMensaje()      vacía asunto y mensaje (el DNI y el canal se quedan)
descripcion(canal)    d2: si canal es "APLICACION" -> "Aplicación"; si no, el canal tal cual
columna Fecha         d3: si fechaEnvio es null -> ""; si no, dd/MM/yyyy HH:mm
```

---

## 2. Unidades de prueba

Son pruebas unitarias: lo que una unidad necesita de otra se sustituye por un doble falso (repositorio de pacientes, repositorio de notificaciones, pasarela, servicio, cliente HTTP, servidor HTTP o vista). El reloj se inyecta fijo (02/12/2026 10:30) para conocer la fecha de envío.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioNotificacionesImpl` (**método crítico**) | `notificar`, con sus privados `normalizarDni`, `texto` y `destino` | SN |
| servidor | `ServicioNotificacionesImpl` | `historialPaciente` / constructores | SH / SC |
| servidor | `ControladorNotificaciones` | `notificar` / `historialPaciente` / constructor | CN / CH / CK |
| servidor | `NotificacionRepositorioEnMemoria` | `buscarPorPaciente` / `contar` / `guardar` | MR / MC / MG |
| cliente | `ControladorNotificarImpl` | `notificar` / `verHistorial` / constructor | KN / KH / KK |
| cliente | `ClienteNotificacionesHttp` | `notificar` / `historialPaciente` / constructores | HN / HH / HU |
| cliente | `VentanaNotificar` | `obtenerDatos` / `obtenerDniPaciente` / `mostrarHistorial` / `limpiarMensaje` / `descripcion` | VD / VN / VH / VL / VC |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioNotificaciones`, `NotificacionRepositorio`, `PasarelaNotificaciones`, `ClienteNotificaciones`, `ControladorNotificar` y `VistaNotificar` | No tienen código. Su Javadoc es el oráculo de sus implementaciones. |
| Records y enumerados (`Notificacion`, `DatosNotificacion`, `ResultadoNotificacion`, `RespuestaListadoNotificaciones`, `NotificacionEnviada`, `CanalNotificacion`, `TipoNotificacion`) | Solo contienen datos. |
| Excepciones (`NotificacionInvalidaException`, `PacienteNoEncontradoException`, `PasarelaNoDisponibleException`, `ErrorComunicacionException`) | Solo tienen constructor. Cada una es una salida con al menos un caso. |
| `RutasNotificaciones` | Prueba de integración (arranca Javalin). Ya tiene `RutasNotificacionesTest`. |
| `NotificacionRepositorioMySql` | Ya tiene `NotificacionRepositorioMySqlTest` con un JDBC falso. La corrección de PF-2 solo cambia el `ORDER BY`. |
| `PasarelaNotificacionesSimulada` | Solo escribe en la consola. Ya la prueba `ServicioNotificacionesImplTest.laPasarelaSimuladaNoFalla`. |
| `VentanaNotificar.mostrarExito` y `mostrarError` | Abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana, `alPulsarEnviar` y `alPulsarHistorial` | No tienen decisiones. Los botones los prueba `VentanaNotificarTest.losBotonesEjecutanLasAccionesDelControlador`. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SN | `datos` (D, C, A, M), `tipo` (T) | repositorios, pasarela y reloj inyectados | **Pacientes dados de alta**; **notificaciones previas** (N); **fallos de los repositorios** (R); **estado de la pasarela** (P) |
| SH | `dni` (D) | repositorio inyectado | Notificaciones guardadas; fallo del repositorio (R) |
| SC | `pacientes`, `notificaciones`, `pasarela`, `reloj` | — | — |
| CN / CH | `datos` / `dni` | `servicio` | Respuesta del servicio (V) |
| MR / MC / MG | `dni` / — / `notificacion` | notificaciones guardadas (Z) | — |
| KN / KH | — | `vista`, `cliente` | Datos de la vista (V) o DNI escrito (D); respuesta del cliente HTTP (C) |
| HN / HH | `datos` (Y) / `dni` (P) | URL y `http` | Respuesta del servidor o fallo de red (H) |
| HU | `url` (U), `http` (W) | — | — |
| VD / VN / VH / VL / VC | — / — / `lista`, `mensaje` / — / `canal` | lo que hay escrito en la ventana | — |

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite (pesada); **CJ** conjetura de errores.

### 4.1 SN · `ServicioNotificacionesImpl.notificar`

Pacientes dados de alta: `12345678Z` (teléfono `600111222`), `87654321X` (sin teléfono) y `01234567L` (teléfono en blanco).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dni | válido: paciente con teléfono | **D1** `12345678Z` | CE |
| dni | válido: paciente sin teléfono (null) | **D2** `87654321X` | CE |
| dni | válido: paciente con teléfono en blanco | **D3** `01234567L` | CE, CJ |
| dni | no está dado de alta | **D4** `99999999R` | CE |
| dni | inválido: ausente | **D5** null | CE, CJ |
| dni | inválido: vacío | **D6** cadena vacía | CE, VL |
| dni | inválido: en blanco | **D7** un espacio | CE, CJ |
| dni | válido tras recortar y pasar a mayúsculas | **D8** `␣12345678z␣` | CJ |
| canal | SMS | **C1** | CE |
| canal | aplicación | **C2** | CE |
| canal | inválido: ausente | **C3** null | CE, CJ |
| asunto | válido normal | **A1** `Recordatorio de cita` | CE |
| asunto | 1 carácter | **A2** | VL |
| asunto | 99 caracteres | **A3** | VL |
| asunto | 100 caracteres (máximo) | **A4** | VL |
| asunto | inválido: 101 caracteres | **A5** | VL |
| asunto | inválido: ausente | **A6** null | CE, CJ |
| asunto | inválido: vacío | **A7** cadena vacía | CE, VL |
| asunto | inválido: en blanco | **A8** un espacio | CE, CJ |
| asunto | 100 caracteres entre espacios (102 en total) | **A9** | VL, CJ (el límite se mide tras recortar) |
| mensaje | válido normal | **M1** `Traiga la tarjeta sanitaria.` | CE |
| mensaje | 1 / 499 / 500 caracteres | **M2** / **M3** / **M4** | VL |
| mensaje | inválido: 501 caracteres | **M5** | VL |
| mensaje | inválido: ausente / vacío / en blanco | **M6** / **M7** / **M8** | CE, CJ |
| tipo | GENERAL / CITA / INFORME | **T1** / **T2** / **T3** | CE |
| tipo | inválido: null | **T4** | CJ |
| repositorios | funcionan | **R1** | CE |
| repositorios | falla guardar la notificación | **R2** `IllegalStateException` | CJ |
| repositorios | falla buscar el paciente | **R3** | CJ |
| repositorios | falla contar las notificaciones | **R4** | CJ |
| notificaciones previas | 0 → `NOT-001` | **N1** | VL |
| notificaciones previas | 9 → `NOT-010` (cambia el número de cifras usadas) | **N2** | VL |
| notificaciones previas | 999 → `NOT-1000` (supera las 3 cifras del formato) | **N3** | VL, CJ |
| pasarela | funciona | **P1** | CE |
| pasarela | no disponible | **P2** `PasarelaNoDisponibleException` | CJ |
| datos | null | **X** | CJ |

| Salida | Casos que la producen |
|---|---|
| `OK(id,destino)`: la notificación devuelta (dni normalizado, textos recortados, fecha del reloj) | SN-EU-01 a 05 |
| `NI(campo)` / `NI(campo,largo)` / `NI(teléfono)`: `NotificacionInvalidaException` | SN-EU-07 a 18, 24 a 26 |
| `PNE`: `PacienteNoEncontradoException` | SN-EU-06 |
| `PND`: `PasarelaNoDisponibleException` | SN-EU-23 |
| `ISE`: `IllegalStateException` del repositorio | SN-EU-20 a 22 |
| `NPE`: `NullPointerException` (tipo null) | SN-EU-19 |

**Postcondiciones.** **PC1** (correcto): la pasarela recibe la notificación una vez y se guarda una más. **PC2** (rechazo antes de enviar): ni se entrega ni se guarda. **PC3** (PND): se intentó entregar una vez y no se guarda. **PC4** (R2): se entregó y no se guarda ⚠ PF-1.

### 4.2 SH · `historialPaciente`

D como en 4.1 (D1 tiene NOT-001 y NOT-003; D4, ninguna; también hay NOT-002 de `87654321X`). R: **R1** funciona; **R5** falla buscar.

### 4.3 SC, CK y KK · constructores

Cada dependencia, **V** (un objeto) o **N** (null).

### 4.4 CN y CH · `ControladorNotificaciones`

| Valor | Respuesta del servicio | Técnica |
|---|---|---|
| **V1** | notifica por SMS (en CH: historial con dos) | CE |
| **V2** | notifica por la aplicación | CE |
| **V3** | `NotificacionInvalidaException` | CE |
| **V4** | `PacienteNoEncontradoException` | CE |
| **V5** | `PasarelaNoDisponibleException` | CJ |
| **V6** | `IllegalStateException` | CJ |
| **V7** | fallo no previsto (`IllegalArgumentException`) | CJ |
| **V8** | historial vacío | VL |

### 4.5 MR, MC y MG · `NotificacionRepositorioEnMemoria`

| Variable | Valores | Técnica |
|---|---|---|
| dni | `12345678Z`, `12345678z`, `99999999R`, null | CE, CJ |
| guardadas | **Z1** ninguna; **Z2** NOT-003, NOT-001 (del paciente, fechas distintas) y NOT-002 (de otro), en desorden; **Z3** NOT-009 y NOT-010 a la misma hora; **Z4** NOT-999 y NOT-1000 a la misma hora ⚠ PF-2 | CE, VL, CJ |

### 4.6 KN, KH, HN, HH y HU · cliente

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| KN | datos de la vista | **V1** completos; **V2** null (sin canal) | CE |
| KN / KH | respuesta del cliente HTTP | **C1** correcta; **C2** rechazada; **C3** `ErrorComunicacionException`; **C4** null ⚠ PF-5; **C5** (solo KH) correcta sin la lista ⚠ PF-5 | CE, CJ |
| KH | DNI escrito | **D1** `12345678Z`; **D2** vacío; **D3** un espacio; **D4** null; **D5** `␣12345678Z␣` | CE, CJ |
| HN | datos | **Y1** normales; **Y2** con comillas, salto de línea, `ñ` y `€` | CE, CJ |
| HH | DNI | **P1** `12345678Z`; **P2** `Ñ 1/2` | CE, CJ |
| HN / HH | respuesta del servidor | **H1** correcta; **H2** (solo HH) lista vacía; **H3** 400 rechazada; **H4** 500 que no es JSON; **H5** 200 `null` ⚠ PF-5; **H6** sin cuerpo; **H7** servidor apagado; **H8** (solo HH) correcta sin la lista ⚠ PF-5; **H9** con campos que el cliente no conoce | CE, CJ |
| HU | url | **U1** `http://localhost:puerto`; **U2** la misma con `///`; **U3** null; **U4** sin `http://` ⚠ PF-6; **U5** con un espacio ⚠ PF-6 | CE, CJ |
| HU | http | **W1** un `HttpClient`; **W2** null | CE |

### 4.7 VD, VN, VH, VL y VC · ventana

| Unidad | Valores | Técnica |
|---|---|---|
| VD | canal: SMS, APLICACION, sin elegir × textos: normales, con espacios y saltos de línea, vacíos | CE, CJ |
| VN | `12345678Z`, vacío, en blanco | CE |
| VH | dos notificaciones (una de la aplicación y otra con fecha null); una lista vacía después de otra | CE, CJ |
| VL | formulario relleno | CE |
| VC | `APLICACION`, `SMS`, `aplicacion`, null | CE, CJ |

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SN | 8 (D) × 3 (C) × 9 (A) × 8 (M) × 4 (T) × 4 (R) × 3 (N) × 2 (P), más X | 165 889 |
| SH | 8 × 2 (solo se usan 6 DNI) | 12 |
| SC / CK / KK | 5 / 2 / 4 | 5 / 2 / 4 |
| CN / CH | 7 / 5 | 7 / 5 |
| MR / MC | 4 × 4 / 4 | 16 / 4 |
| KN / KH | 2 × 4 / 5 × 5 | 8 / 25 |
| HN / HH / HU | 2 × 7 / 2 × 9 / 5 × 2 | 14 / 18 / 10 |
| VD / VN / VH / VL / VC | 3 × 3 / 3 / 2 / 1 / 4 | 9 / 3 / 2 / 1 / 4 |

---

## 6. Each use

Como en el CdU22, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos.

### 6.1 SN

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SN-EU-01 | SMS normal | D1 C1 A1 M1 T1 R1 N1 P1 | OK(NOT-001, 600111222) | PC1 | ◐ `ServicioNotificacionesImplTest.notificaPorSmsAlTelefonoDelPacienteYLaGuarda` (no comprueba la fecha) |
| SN-EU-02 | Aplicación, paciente sin teléfono, textos de 1 carácter, tipo CITA | D2 C2 A2 M2 T2 R1 N2 P1 | OK(NOT-010, 87654321X) | PC1 | ◐ `.notificaPorLaAplicacionAunqueElPacienteNoTengaTelefono` |
| SN-EU-03 | Aplicación, teléfono en blanco, 99 y 499 caracteres, tipo INFORME, 999 previas | D3 C2 A3 M3 T3 R1 N3 P1 | OK(NOT-1000, 01234567L) | PC1 | ✘ |
| SN-EU-04 | DNI con espacios y minúscula; asunto y mensaje en el máximo | D8 C1 A4 M4 T1 R1 N1 P1 | OK(NOT-001, 600111222) | PC1 | ◐ `.textosEnElLimiteSeAceptan` (no prueba el DNI) |
| SN-EU-05 | Asunto de 100 caracteres entre espacios | D1 C2 A9 M1 T1 R1 N1 P1 | OK(NOT-001, 12345678Z) | PC1 | ✘ |
| SN-EU-06 | Paciente no dado de alta | D4 … | PNE | PC2 | ✔ `.pacienteQueNoExisteSeRechaza` (se repite para comprobar PC2) |
| SN-EU-07 a 09 | DNI null, vacío, en blanco | D5 / D6 / D7 … | NI(dni) | PC2 | D6 ◐ `.dniVacioSeRechaza` |
| SN-EU-10 | Sin canal | C3 … | NI(canal) | PC2 | ◐ `.canalNuloSeRechaza` |
| SN-EU-11 | Asunto de 101 | A5 … | NI(asunto, largo) | PC2 | ◐ `.textosDemasiadoLargosSeRechazan` |
| SN-EU-12 a 14 | Asunto null, vacío, en blanco | A6 / A7 / A8 … | NI(asunto) | PC2 | A7 ◐ `.asuntoYMensajeSonObligatorios` |
| SN-EU-15 | Mensaje de 501 | M5 … | NI(mensaje, largo) | PC2 | ◐ `.textosDemasiadoLargosSeRechazan` |
| SN-EU-16 a 18 | Mensaje null, vacío, en blanco | M6 / M7 / M8 … | NI(mensaje) | PC2 | M7 ◐ `.asuntoYMensajeSonObligatorios` |
| SN-EU-19 | Tipo null | T4 … | NPE | PC2 | ✘ |
| SN-EU-20 | Falla guardar | R2 … | ISE | PC4 ⚠ PF-1 | ✘ |
| SN-EU-21 | Falla buscar el paciente | R3 … | ISE | PC2 | ✘ |
| SN-EU-22 | Falla contar | R4 … | ISE | PC2 | ✘ |
| SN-EU-23 | Pasarela caída | P2 … | PND | PC3 | ◐ `.siLaPasarelaFallaNoSeGuarda` |
| SN-EU-24 | SMS a paciente sin teléfono | D2 C1 … | NI(teléfono) | PC2 | ✔ `.smsAPacienteSinTelefonoSeRechaza` (se repite para PC2) |
| SN-EU-25 | SMS a paciente con teléfono en blanco | D3 C1 … | NI(teléfono) | PC2 | ✘ |
| SN-EU-26 | Datos null | X | NI(datos) | PC2 | ◐ `.datosNulosSeRechazan` |
| SN-PF-01 | Si no se puede guardar, no se envía | R2 … | ISE y la pasarela no recibe nada | ⚠ PF-1 | ✘ (desactivado) |

«…» son los valores de SN-EU-01.

### 6.2 Unidades con una sola variable

| Id | Objetivo | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SC-EU-01 a 05 | Cada dependencia null; todas válidas | N en una posición; V V V V | `NullPointerException` que nombra la dependencia; objeto creado (con y sin reloj) | — | ◐ `ServicioNotificacionesImplTest.dependenciasObligatorias` (no comprueba los mensajes) |
| CN-EU-01 | SMS | V1 | `(true, "Notificación NOT-007 enviada por SMS al 600111222.", NOT-007)` y el servicio recibe los datos y GENERAL | — | ◐ `ControladorNotificacionesTest.notificarCorrectamenteDevuelveElIdYUnMensaje` |
| CN-EU-02 | Aplicación | V2 | mensaje «…a la aplicación del paciente 12345678Z.» | — | ◐ `.elMensajeDiceQueSeEnvioALaAplicacion` |
| CN-EU-03 / 04 | Datos inválidos / paciente inexistente | V3 / V4 | `(false, mensaje de la excepción, null)` | — | ◐ `.datosInvalidosDevuelvenElMensajeDelModelo`, `.pacienteInexistenteDevuelveError` |
| CN-EU-05 / 06 | Pasarela caída / base de datos | V5 / V6 | `PASARELA_NO_DISPONIBLE` / `ERROR_INTERNO` | — | ◐ `.pasarelaCaida…`, `.falloDeBaseDeDatosAlNotificar…` |
| CN-EU-07 | Fallo no previsto | V7 | se propaga (500) | — | ✘ |
| CH-EU-01 a 05 | Historial con dos, vacío, inválido, base de datos, no previsto | V1, V8, V3, V6, V7 | `(true, "2 notificación(es)…", lista en el mismo orden)`, `(true, "0 notificación(es)…", [])`, `(false, mensaje, [])`, `(false, ERROR_INTERNO, [])`, se propaga | — | CH-EU-01, 03 y 04 ◐ `ControladorNotificacionesTest` |
| CK-EU-01 | Servicio null | N | `NullPointerException` | — | ✔ `.servicioObligatorio` (se repite para el mensaje) |
| MC-EU-01 a 04 | Contar | Z1 a Z4 | 0, 3, 2, 2 | — | ✘ |
| MG-EU-01 | Guardar | Z2 + NOT-004 | se cuenta y es la primera del historial | — | ✘ |
| VN-EU-01 a 03 | DNI | 3 valores | recortado | — | VN-EU-01 ◐ `VentanaNotificarTest.obtenerDniPacienteQuitaEspacios` |
| VH-EU-01 | Columnas | dos notificaciones | fecha `dd/MM/yyyy HH:mm` o vacía; «Aplicación»; destino, asunto, mensaje; etiqueta | — | ◐ `.lasColumnasMuestranLosDatosDeLaNotificacion` |
| VH-EU-02 | Lista vacía | después de otra | tabla vacía | — | ✘ |
| VL-EU-01 | Limpiar | formulario relleno | asunto y mensaje vacíos; DNI y canal igual | — | ◐ `.limpiarMensajeVaciaAsuntoYMensajePeroNoElDni` (no comprueba el canal) |
| VC-EU-01 a 04 | Texto del canal | 4 valores | «Aplicación», «SMS», `aplicacion`, null | — | ◐ `.laCeldaDelDesplegableMuestraElNombreLegible` |

### 6.3 Unidades con dos variables

| Unidad | Casos que forman each use | Número |
|---|---|---|
| SH | SH-PW-01, 03, 05, 07, 09, 11 y 02 | 7 |
| MR | MR-PW-01, 02, 03, 04, 06, 10 y 14 | 7 |
| KN | KN-PW-01 a 05 | 5 |
| KH | KH-PW-01 a 06, 11, 16 y 21 | 9 |
| KK | KK-PW-01 a 03 | 3 |
| HN | HN-PW-01, 02, 03, 05, 07, 09, 11 y 13 | 8 |
| HH | HH-PW-01 a 03, 05, 07, 09, 11, 13, 15 y 17 | 10 |
| HU | HU-PW-01, 02, 03, 05, 07 y 09 | 6 |
| VD | VD-PW-01, 02, 04 y 05 | 4 |

---

## 7. Pairwise

### 7.1 SN

**Construcción.** Algoritmo de crecimiento por parámetros (**IPO**, *In-Parameter-Order*), como en el CdU22:

1. Se ordenan las variables de más a menos valores: A (9), D (8), M (8), T (4), R (4), N (3), C (3) y P (2).
2. Se parte del producto A × D: 72 casos. Es el mínimo posible.
3. Crecimiento horizontal: en cada caso se elige el valor de la variable siguiente que cubre más pares nuevos.
4. Crecimiento vertical: los pares que quedan se meten en casos nuevos. No ha hecho falta ninguno.

Un programa auxiliar, que no forma parte del proyecto, ha comprobado los **709 pares**: no falta ninguno. Salen **72 casos**, frente a 165 889 del producto cartesiano. Como los valores inválidos se combinan también entre sí, la mayoría de los casos terminan en el primer error que se valida (1.1); por eso cada valor inválido se prueba además solo en each use.

- **Postcondición:** PC1 si el resultado es OK, PC3 si es PND, PC4 si es ISE con R2 y PC2 en el resto.
- Los casos están en `servidor/src/test/resources/cdu5/sn-pairwise.csv`.

| Id | D | C | A | M | T | R | N | P | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|
| SN-PW-01 | D1 | C1 | A1 | M1 | T1 | R1 | N1 | P1 | OK(NOT-001,600111222) | ✘ |
| SN-PW-02 | D1 | C1 | A2 | M2 | T3 | R4 | N3 | P2 | ISE | ✘ |
| SN-PW-03 | D1 | C1 | A5 | M5 | T1 | R1 | N1 | P1 | NI(asunto,largo) | ✘ |
| SN-PW-04 | D1 | C1 | A6 | M6 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-05 | D1 | C1 | A7 | M7 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-06 | D1 | C1 | A8 | M8 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-07 | D1 | C1 | A9 | M1 | T1 | R1 | N1 | P1 | OK(NOT-001,600111222) | ✘ |
| SN-PW-08 | D1 | C2 | A3 | M3 | T4 | R2 | N2 | P2 | NPE | ✘ |
| SN-PW-09 | D1 | C3 | A4 | M4 | T2 | R3 | N1 | P1 | NI(canal) | ✘ |
| SN-PW-10 | D2 | C1 | A3 | M4 | T3 | R1 | N3 | P1 | NI(teléfono) | ✘ |
| SN-PW-11 | D2 | C1 | A4 | M3 | T1 | R4 | N1 | P2 | NI(teléfono) | ✘ |
| SN-PW-12 | D2 | C2 | A1 | M2 | T2 | R2 | N2 | P2 | PND | ✘ |
| SN-PW-13 | D2 | C2 | A5 | M6 | T2 | R2 | N2 | P2 | NI(asunto,largo) | ✘ |
| SN-PW-14 | D2 | C2 | A6 | M5 | T2 | R2 | N2 | P2 | NI(asunto) | ✘ |
| SN-PW-15 | D2 | C2 | A7 | M8 | T2 | R2 | N2 | P2 | NI(asunto) | ✘ |
| SN-PW-16 | D2 | C2 | A8 | M7 | T2 | R2 | N2 | P2 | NI(asunto) | ✘ |
| SN-PW-17 | D2 | C2 | A9 | M2 | T2 | R2 | N2 | P2 | PND | ✘ |
| SN-PW-18 | D2 | C3 | A2 | M1 | T4 | R3 | N1 | P2 | NPE | ✘ |
| SN-PW-19 | D3 | C1 | A2 | M4 | T1 | R1 | N2 | P2 | NI(teléfono) | ✘ |
| SN-PW-20 | D3 | C1 | A4 | M2 | T4 | R1 | N3 | P1 | NPE | ✘ |
| SN-PW-21 | D3 | C2 | A3 | M1 | T2 | R4 | N1 | P1 | ISE | ✘ |
| SN-PW-22 | D3 | C3 | A1 | M3 | T3 | R3 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-23 | D3 | C3 | A5 | M7 | T3 | R2 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-24 | D3 | C3 | A6 | M8 | T3 | R3 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-25 | D3 | C3 | A7 | M5 | T3 | R3 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-26 | D3 | C3 | A8 | M6 | T3 | R3 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-27 | D3 | C3 | A9 | M3 | T3 | R3 | N3 | P1 | NI(canal) | ✘ |
| SN-PW-28 | D4 | C1 | A2 | M3 | T2 | R1 | N3 | P1 | PNE | ✘ |
| SN-PW-29 | D4 | C1 | A5 | M8 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-30 | D4 | C1 | A6 | M7 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-31 | D4 | C1 | A7 | M6 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-32 | D4 | C1 | A8 | M5 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-33 | D4 | C1 | A9 | M4 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-34 | D4 | C2 | A1 | M4 | T4 | R4 | N1 | P1 | NPE | ✘ |
| SN-PW-35 | D4 | C2 | A4 | M1 | T3 | R2 | N2 | P2 | PNE | ✘ |
| SN-PW-36 | D4 | C3 | A3 | M2 | T1 | R3 | N1 | P1 | NI(canal) | ✘ |
| SN-PW-37 | D5 | C1 | A1 | M5 | T1 | R2 | N3 | P2 | NI(dni) | ✘ |
| SN-PW-38 | D5 | C1 | A5 | M1 | T1 | R3 | N3 | P1 | NI(dni) | ✘ |
| SN-PW-39 | D5 | C1 | A6 | M2 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-40 | D5 | C1 | A7 | M3 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-41 | D5 | C1 | A8 | M4 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-42 | D5 | C1 | A9 | M5 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-43 | D5 | C2 | A2 | M6 | T2 | R4 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-44 | D5 | C2 | A3 | M7 | T3 | R1 | N2 | P1 | NI(dni) | ✘ |
| SN-PW-45 | D5 | C3 | A4 | M8 | T4 | R3 | N1 | P1 | NPE | ✘ |
| SN-PW-46 | D6 | C1 | A1 | M6 | T1 | R3 | N2 | P1 | NI(dni) | ✘ |
| SN-PW-47 | D6 | C1 | A4 | M7 | T4 | R2 | N3 | P1 | NPE | ✘ |
| SN-PW-48 | D6 | C1 | A5 | M2 | T1 | R4 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-49 | D6 | C1 | A6 | M1 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-50 | D6 | C1 | A7 | M4 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-51 | D6 | C1 | A8 | M3 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-52 | D6 | C1 | A9 | M6 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-53 | D6 | C2 | A3 | M8 | T3 | R2 | N3 | P2 | NI(dni) | ✘ |
| SN-PW-54 | D6 | C3 | A2 | M5 | T2 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-55 | D7 | C1 | A2 | M8 | T2 | R2 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-56 | D7 | C1 | A4 | M6 | T4 | R1 | N3 | P1 | NPE | ✘ |
| SN-PW-57 | D7 | C1 | A5 | M3 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-58 | D7 | C1 | A6 | M4 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-59 | D7 | C1 | A7 | M1 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-60 | D7 | C1 | A8 | M2 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-61 | D7 | C1 | A9 | M7 | T1 | R1 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-62 | D7 | C2 | A3 | M5 | T3 | R3 | N1 | P1 | NI(dni) | ✘ |
| SN-PW-63 | D7 | C3 | A1 | M7 | T1 | R4 | N2 | P2 | NI(dni) | ✘ |
| SN-PW-64 | D8 | C1 | A2 | M7 | T2 | R3 | N1 | P1 | NI(mensaje) | ✘ |
| SN-PW-65 | D8 | C1 | A4 | M5 | T4 | R4 | N2 | P1 | NPE | ✘ |
| SN-PW-66 | D8 | C1 | A5 | M4 | T1 | R2 | N1 | P1 | NI(asunto,largo) | ✘ |
| SN-PW-67 | D8 | C1 | A6 | M3 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-68 | D8 | C1 | A7 | M2 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-69 | D8 | C1 | A8 | M1 | T1 | R1 | N1 | P1 | NI(asunto) | ✘ |
| SN-PW-70 | D8 | C1 | A9 | M8 | T1 | R1 | N1 | P1 | NI(mensaje) | ✘ |
| SN-PW-71 | D8 | C2 | A1 | M8 | T1 | R1 | N2 | P2 | NI(mensaje) | ✘ |
| SN-PW-72 | D8 | C3 | A3 | M6 | T3 | R2 | N3 | P2 | NI(canal) | ✘ |

### 7.2 Comprobación con PICT

`docs/testing/CdU5-SN.pict.txt` es el modelo para la herramienta PICT de Microsoft y `CdU5-SN.semilla.txt`, los 72 casos de la tabla. Con `pict CdU5-SN.pict.txt /e:CdU5-SN.semilla.txt`, PICT no debe añadir ningún caso. PICT, por su cuenta, puede dar otro número de casos: lo que se compara es la cobertura de pares.

### 7.3 Unidades con dos variables

| Unidad | Casos | Entradas y resultado esperado |
|---|---|---|
| SH | SH-PW-01 a 12 | D1, D4, D5, D6, D7 y D8 × R1 y R5. D1 y D8 con R1: `[NOT-003, NOT-001]`; D4 con R1: `[]`; D1, D4 y D8 con R5: ISE; D5 a D7: NI(dni) con R1 y con R5 |
| MR | MR-PW-01 a 16 | 4 DNI × Z1 a Z4. `12345678Z` y `12345678z`: Z2 `[NOT-003, NOT-001]`, Z3 `[NOT-010, NOT-009]`, Z4 `[NOT-1000, NOT-999]` ⚠ PF-2. El resto, `[]` |
| KN | KN-PW-01 a 08 | V1 C1: éxito, limpiar y recargar el historial; C2: error del servidor; C3 y C4: error de conexión (C4 ⚠ PF-5). V2: «Elija el canal…» sin llamar al servidor |
| KH | KH-PW-01 a 25 | D1 y D5 × C1 a C5: lista; error del servidor y tabla vacía; error de conexión (C4 y C5 ⚠ PF-5). Con D5 el servidor recibe el DNI recortado. D2 a D4: «Indique el DNI…» sin llamar al servidor |
| KK | KK-PW-01 a 04 | `V V` funciona; el resto `NullPointerException` |
| HN | HN-PW-01 a 14 | Y1 e Y2 × H1, H3, H4, H5, H6, H7 y H9. H1 y H9: el resultado; H3: el rechazo; el resto, `ErrorComunicacionException` (H5 ⚠ PF-5). Además: `POST /notificaciones` y el JSON enviado vuelve a dar los mismos datos |
| HH | HH-PW-01 a 18 | P1 y P2 × H1 a H9. H1 y H9: la lista con la fecha leída; H2: vacía; H3: el rechazo; el resto, `ErrorComunicacionException` (H5 y H8 ⚠ PF-5). Ruta con el DNI codificado |
| HU | HU-PW-01 a 10 | U1 a U5 × W1 y W2. U3 o W2: `NullPointerException`; U1 y U2 con W1: funciona y sin barras repetidas; U4 y U5 con W1: `ErrorComunicacionException` al notificar y al pedir el historial ⚠ PF-6 |
| VD | VD-PW-01 a 06 | SMS y APLICACION con textos normales: los datos; con espacios: recortados; vacíos: cadenas vacías; sin canal: null |

---

## 8. Cobertura de decisiones

### 8.1 SN (d1 a d10)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SN-DC-01 | Todas las decisiones por el camino normal (SMS) | D1 C1 A1 M1 T1 R1 N1 P1 | OK | PC1 | = SN-EU-01 |
| SN-DC-02 | d9 true (aplicación) | D1 C2 A9 M1 … | OK | PC1 | = SN-EU-05 |
| SN-DC-03 | d3 true | C3 | NI(canal) | PC2 | = SN-EU-10 |
| SN-DC-04 | d1 true | X | NI(datos) | PC2 | = SN-EU-26 |
| SN-DC-05 | d5 true | A5 | NI(asunto, largo) | PC2 | = SN-EU-11 |
| SN-DC-06 | d6 true | M6 | NI(mensaje) | PC2 | = SN-EU-16 |
| SN-DC-07 | d7 true | M5 | NI(mensaje, largo) | PC2 | = SN-EU-15 |
| SN-DC-08 | d8 true | D4 | PNE | PC2 | = SN-EU-06 |

| Decisión | true | false |
|---|---|---|
| d1 datos null | SN-DC-04 | SN-DC-01 |
| d2 dni null o en blanco | SN-EU-07 | SN-DC-01 |
| d3 canal null | SN-DC-03 | SN-DC-01 |
| d4 asunto null o en blanco | SN-EU-12 | SN-DC-01 |
| d5 asunto largo | SN-DC-05 | SN-DC-01 |
| d6 mensaje null o en blanco | SN-DC-06 | SN-DC-01 |
| d7 mensaje largo | SN-DC-07 | SN-DC-01 |
| d8 paciente no encontrado | SN-DC-08 | SN-DC-01 |
| d9 canal aplicación | SN-DC-02 | SN-DC-01 |
| d10 sin teléfono | SN-EU-24 | SN-DC-01 |

### 8.2 Resto de unidades

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-DC-01 / 02 | dni inválido true / false | D5 / D1 | NI(dni) / la lista | = SH-PW-05 / 01 |
| CN-DC-01 / 02 | d1 SMS true / false | V1 / V2 | mensaje de SMS / de la aplicación | = CN-EU-01 / 02 |
| MR-DC-01 / 02 | el filtro por DNI true / false | `12345678Z` / `99999999R` con Z2 | la lista / vacía | = MR-PW-02 / 10 |
| KN-DC-01 a 03 | d1 true; d1 false y d2 true / false | V2 C1; V1 C1; V1 C2 | error de canal; éxito; error del servidor | = KN-PW-05, 01 y 02 |
| KH-DC-01 a 03 | d3 true; d3 false y d4 true / false | D2 C1; D1 C1; D1 C2 | error de DNI; lista; error del servidor | = KH-PW-06, 01 y 02 |
| VD-DC-01 / 02 | d1 true / false | sin canal / SMS | null / los datos | = VD-PW-05 / 01 |
| VC-DC | d2 true / false | `APLICACION` / `SMS` | «Aplicación» / «SMS» | = VC-EU-01 / 02 |
| VH-DC | d3 true / false | fecha null / con fecha | `""` / la fecha | = VH-EU-01 |

---

## 9. MC/DC

Hay cuatro decisiones compuestas `A || B`. Para dos condiciones bastan 3 casos. Java evalúa en cortocircuito: en la fila en la que domina A, B no se evalúa («–»).

### 9.1 SN · d2, `dni == null || dni.isBlank()`

| Fila | A (null) | B (en blanco) | A o B | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SN-MC-01 = SN-EU-07 (D5) |
| 2 | false | true | true | B | SN-MC-02 = SN-EU-09 (D7) |
| 3 | false | false | false | A y B | SN-MC-03 = SN-EU-01 |

### 9.2 SN · d4 y d6, `valor == null || valor.isBlank()` en `texto` (asunto y mensaje)

| Fila | A (null) | B (en blanco) | A o B | Domina | Asunto | Mensaje |
|---|---|---|---|---|---|---|
| 1 | true | – | true | A | SN-MC-04 = SN-EU-12 (A6) | SN-EU-16 (M6) |
| 2 | false | true | true | B | SN-MC-05 = SN-EU-14 (A8) | SN-EU-18 (M8) |
| 3 | false | false | false | A y B | = SN-EU-01 | = SN-EU-01 |

### 9.3 SN · d10, `telefono == null || telefono.isBlank()`

| Fila | A (null) | B (en blanco) | A o B | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SN-MC-07 = SN-EU-24 (D2) |
| 2 | false | true | true | B | SN-MC-08 = SN-EU-25 (D3) |
| 3 | false | false | false | A y B | = SN-EU-01 |

### 9.4 KH · d3, `dni == null || dni.isBlank()`

| Fila | A (null) | B (en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | error de DNI | A | KH-MC-01 = KH-PW-16 (D4) |
| 2 | false | true | error de DNI | B | KH-MC-02 = KH-PW-11 (D3) |
| 3 | false | false | se llama al servidor | A y B | KH-MC-03 = KH-PW-01 |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SN | 165 889 | 26 + SN-PF-01 | 72 | 8 | 8 (6 nuevos = EU) |
| SH / SC | 12 / 5 | 7 / 5 | 12 / — | 2 / — | — |
| CN / CH / CK | 7 / 5 / 2 | 7 / 5 / 1 | — | 2 | — |
| MR / MC / MG | 16 / 4 / 1 | 7 / 4 / 1 | 16 / — / — | 2 | — |
| KN / KH / KK | 8 / 25 / 4 | 5 / 9 / 3 | 8 / 25 / 4 | 3 / 3 | — / 3 / — |
| HN / HH / HU | 14 / 18 / 10 | 8 / 10 / 6 | 14 / 18 / 10 | — | — |
| VD / VN / VH / VL / VC | 9 / 3 / 2 / 1 / 4 | 4 / 3 / 2 / 1 / 4 | 6 / — / — / — / — | 2 / — / 2 / — / 2 | — |

Situación de los casos antes de implementar: ninguno ✔ completo en los pairwise; en each use, 3 ✔ (que se repiten para comprobar la postcondición) y el resto ◐ o ✘. Todos los casos de decisiones y MC/DC son «= ID».

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4; los inválidos, solos.
- **Pairwise:** los 709 pares de SN; en las unidades de dos variables, todos los pares (producto cartesiano o casi).
- **Decisiones:** d1 a d10 de SN y todas las de SH, CN, MR, KN, KH, VD, VC y VH, con true y false.
- **MC/DC:** las cuatro decisiones `A || B` (DNI, textos, teléfono y DNI del cliente).
- **Valores límite (pesada):** 1, 99, 100 y 101 del asunto; 1, 499, 500 y 501 del mensaje; 0, 9 y 999 notificaciones previas.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Orden de validación.** dni → canal → asunto → mensaje → paciente → teléfono → contar → pasarela → guardar. En el pairwise, muchos casos solo comprueban el primer error; por eso each use prueba cada inválido solo.
- **El límite se mide tras recortar.** De ahí A9: 102 caracteres con espacios se aceptan.
- **Se entrega antes de guardar.** Si falla guardar, el paciente ya ha recibido el aviso pero no queda en el historial (PF-1).
- **El id es un número con al menos tres cifras.** A partir de `NOT-1000` el orden alfabético deja de coincidir con el numérico (PF-2).
- **El cliente confía en que el JSON esté completo** (PF-5), y **construye la URL sin comprobarla** (PF-6), igual que pasaba en el CdU19 y el CdU25.

---

## 11. Suposiciones del equipo

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | Qué pasa con `tipo` null | `NullPointerException` | Es un parámetro del programa, no un dato del usuario; el controlador siempre pasa GENERAL | Aceptada |
| S-2 | Si un DNI mal escrito (`ABC`) se valida | Se trata como paciente no encontrado | El CdU22 ya valida el formato al dar de alta; aquí basta con que no exista | Aceptada |
| PF-1 | Qué pasa si la notificación se entrega pero no se puede guardar | No enviar lo que no se puede guardar (guardar antes, o avisar de que se envió sin historial) | El médico ve «No se ha podido acceder» y puede reenviarla: el paciente la recibiría dos veces | Pendiente |
| PF-2 | El orden de dos notificaciones con la misma fecha | La de número mayor primero | Es el orden en que se enviaron | Aceptada y corregida |
| PF-5 (controlador) | Qué hace el controlador si el cliente HTTP devuelve null o una lista null | Error de conexión | El usuario debe saber que no se ha podido consultar | Aceptada y corregida |

---

## Anexo A. Posibles fallos

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | Si falla guardar, la notificación ya se ha entregado | No entregarla si no se puede guardar | Suposición pendiente (apartado 11) | SN-EU-20 (PC4), SN-PF-01 |
| PF-2 | Con la misma fecha, `NOT-999` aparece antes que `NOT-1000` (orden de texto) | `NOT-1000` primero | Suposición aceptada | MR-PW-04 y 08 |
| PF-5 | Respuesta `null` del servidor, o correcta sin la lista: el cliente HTTP la devuelve y el controlador lanza `NullPointerException` | `ErrorComunicacionException`, y el controlador muestra el error de conexión | `ClienteNotificaciones`: es un fallo de comunicación | HN-PW-07 y 08; HH-PW-09, 10, 15 y 16; KN-PW-04; KH-PW-04, 05, 24 y 25 |
| PF-6 | URL sin `http://` o con espacios: `IllegalArgumentException` | `ErrorComunicacionException` | Es un fallo de comunicación con el servidor | HU-PW-07 y 09 |

---

## Anexo B. Implementación (fase 2)

- Los casos nuevos están en clases terminadas en `CdU5Test`, en el mismo paquete que la clase probada: `ServicioNotificacionesImplCdU5Test`, `ControladorNotificacionesCdU5Test` y `NotificacionRepositorioEnMemoriaCdU5Test` (servidor); `ControladorNotificarImplCdU5Test`, `ClienteNotificacionesHttpCdU5Test` y `VentanaNotificarCdU5Test` (cliente). Los tests anteriores no se han tocado.
- Agrupación con `@Nested` por criterio; `@ParameterizedTest` con `@CsvSource` o, para el pairwise de SN, `@CsvFileSource` sobre `servidor/src/test/resources/cdu5/sn-pairwise.csv`. `@DisplayName` con el identificador del caso.
- Un intérprete (`comprobar`) prepara el escenario a partir de los códigos, ejecuta el caso y comprueba el resultado y la postcondición.
- Dobles manuales, sin Mockito: repositorio de notificaciones que falla según R, pasarela espía, servicio falso, cliente HTTP falso, vista falsa y un `HttpServer` del JDK.
- SN-PF-01 lleva `@Disabled("PF-1: pendiente de decisión del equipo, ver apartado 11")`.

### JaCoCo en rutas con caracteres no ASCII

Igual que en el CdU22: si la ruta del proyecto tiene «º» (por ejemplo `3ºINGENIERIA INFORMATICA`), JaCoCo no genera el informe y se salta las reglas sin error («Skipping JaCoCo execution due to missing execution data file»). La cobertura del anexo C se midió en una ruta sin caracteres especiales.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Tests nuevos contra el código sin corregir: servidor 150 (147 pasan, 2 fallan, 1 omitido); cliente 95 (82 pasan, 13 fallan). Todos los fallos son casos ⚠.

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-2 | MR-PW-04 y 08 | Devolvía `[NOT-999, NOT-1000]` |
| PF-5 | HN-PW-07 y 08; HH-PW-09, 10, 15 y 16; KN-PW-04; KH-PW-04, 05, 24 y 25 | El cliente HTTP devolvía null o una respuesta sin lista; el controlador lanzaba `NullPointerException` o pasaba null a la vista |
| PF-6 | HU-PW-07 y 09 | Lanzaba `IllegalArgumentException` |

### Fallos corregidos

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PF-2 | Suposición aceptada | `NotificacionRepositorioEnMemoria` ordena, a igual fecha, por la longitud del id y después por el id; `NotificacionRepositorioMySql` usa `ORDER BY fecha_envio DESC, CHAR_LENGTH(id) DESC, id DESC` | MR-PW-04 y 08 |
| PF-5 | Contrato de `ClienteNotificaciones` | `ClienteNotificacionesHttp` lanza `ErrorComunicacionException` si el cuerpo es `null` o el historial correcto no trae lista; `ControladorNotificarImpl` muestra el error de conexión si recibe null | Los 11 de PF-5 |
| PF-6 | Es un fallo de comunicación | `ClienteNotificacionesHttp` construye las peticiones en `peticionA`, que convierte la `IllegalArgumentException` en `ErrorComunicacionException` | HU-PW-07 y 09 |

Las entradas y los oráculos de los tests no se han cambiado.

### Fallos sin corregir: tests desactivados

| Código | Casos desactivados | Por qué |
|---|---|---|
| PF-1 | SN-PF-01 | Hay que decidir si se guarda antes de enviar o se avisa de otra forma (apartado 11) |

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| KN | nueva: respuesta null | KN-PW-04 | KN-PW-01 |
| KH | nueva: respuesta null o correcta sin lista | KH-PW-04 y 05 | KH-PW-01, 02 |
| HN / HH | nueva: cuerpo `null` | HN-PW-07 / HH-PW-09 | HN-PW-01 / HH-PW-01 |
| HH | nueva: correcta sin lista | HH-PW-15 | HH-PW-01 |

### Surefire (segunda ejecución)

| Clase nueva | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| `ServicioNotificacionesImplCdU5Test` | 116 | 115 | 0 | 1 (PF-1) |
| `ControladorNotificacionesCdU5Test` | 13 | 13 | 0 | 0 |
| `NotificacionRepositorioEnMemoriaCdU5Test` | 21 | 21 | 0 | 0 |
| `ControladorNotificarImplCdU5Test` | 37 | 37 | 0 | 0 |
| `ClienteNotificacionesHttpCdU5Test` | 42 | 42 | 0 | 0 |
| `VentanaNotificarCdU5Test` | 16 | 16 | 0 | 0 |

En total, 150 tests nuevos en el servidor (1 omitido) y 95 en el cliente, sin fallos. El resto de tests de los dos módulos sigue pasando.

### JaCoCo (segunda ejecución)

| Módulo | Clase | LINE | BRANCH | Regla (75 % LINE del equipo) |
|---|---|---|---|---|
| servidor | `ServicioNotificacionesImpl` (crítica) | 40/40 (100 %) | 20/20 (100 %) | cumple |
| servidor | `ControladorNotificaciones` | 22/22 (100 %) | 2/2 (100 %) | cumple |
| servidor | `RutasNotificaciones` | 17/17 (100 %) | 4/4 (100 %) | cumple |
| servidor | `NotificacionRepositorioEnMemoria` | 12/12 (100 %) | sin ramas | cumple |
| servidor | `NotificacionRepositorioMySql` | 47/54 (87 %) | 5/8 (63 %) | cumple |
| cliente | `ControladorNotificarImpl` | 35/35 (100 %) | 18/18 (100 %) | cumple |
| cliente | `ClienteNotificacionesHttp` | 41/43 (95 %) | 6/6 (100 %) | cumple |
| cliente | `VentanaNotificar` | 74/83 (89 %) | 6/6 (100 %) | cumple |

Lo que falta no se puede alcanzar con una prueba unitaria del CdU5: en `NotificacionRepositorioMySql`, la creación del `DataSource` con las variables de entorno reales; en `ClienteNotificacionesHttp`, el error al convertir a JSON unos datos que siempre son texto; en `VentanaNotificar`, los diálogos (apartado 2).
