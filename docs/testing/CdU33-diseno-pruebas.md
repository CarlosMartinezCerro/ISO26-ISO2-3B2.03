# CdU33 · Configurar parámetros: diseño de las pruebas

Requisito: RF-24, el sistema debe permitir a los administradores configurar parámetros del sistema (tipos de prueba, protocolos, horarios, políticas de citación y prioridades). Actor: administrador.
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 2) y resultados de la ejecución (fase 4, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que cambien las correcciones irá en el anexo C. Todos los datos son ficticios (RGPD).

**Estructura del código.** El diseño es el de la rama `feature/CdU33-Configurar-parametros`, con la estructura de paquetes de `develop`: el modelo está en el paquete nuevo `configuracion` (servidor y cliente), los controladores en `controlador` y las vistas en `vista` (D-026). Se configuran dos parámetros de RF-24: el **horario de citación** (apertura, cierre y duración de las citas), que leen la reprogramación de citas (CdU26) y las agendas de los médicos (CdU28), y el **catálogo de tipos de prueba**, que sustituye a los dos catálogos fijos que había y leen la solicitud de pruebas diagnósticas (CdU12) y la de seguimiento (CdU13). Protocolos, políticas de citación y prioridades quedan fuera (SU-2). Los demás casos de uso leen la configuración a través de `ParametrosSistema`; sin ella usan `ParametrosSistema.POR_DEFECTO`, que son los valores que había antes, así que sus tests no cambian.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`A1`, `N3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `N1` de SA no es `N1` de SM.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Los posibles fallos se numeran `PX-1`, `PX-2`..., como en el CdU14 y el CdU30. Las suposiciones se numeran `SU-1`, `SU-2`... (apartado 11). Ni `PX` ni `SU` son unidades. Los casos de integración de las rutas se numeran `RT-1`... y no cuentan en el recuento T.4.
- Columna «Test actual»: **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez. El CdU33 todavía no tiene ningún test, así que no hay ✔ ni ◐.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da el código al diseñar los casos.
- `␣` es un espacio y `\u0001` un carácter de control. `100a` es la letra `a` repetida 100 veces. Las horas se escriben `hh:mm` y, si llevan segundos, `hh:mm:ss`.

**Códigos de los resultados**

| Código | Significado |
|---|---|
| `OK` | Devuelve el horario o el tipo de prueba esperado y queda guardado (apartado 4) |
| `OK(d,s)` | SM: devuelve el tipo con disponible = d y admiteSeguimiento = s, con el nombre tal como se dio de alta |
| `DI(x)` | `DatosParametrosInvalidosException` cuyo mensaje contiene el fragmento de `x`: `horaApertura`, `horaCierre`, `duracionMinutos` (los tres «es obligatorio»), `duracion` («10, 15, 20, 30 o 60»), `minutos` («solo horas y minutos»), `orden` («anterior a la de cierre»), `tramos` («tramos de»), `nombre` («nombre del tipo de prueba es obligatorio»), `longitud` («más de 100 caracteres»), `admiteSeguimiento`, `disponible`, `duplicado` («Ya existe») y `ultimo` («al menos un tipo») |
| `TNE` | `TipoPruebaNoEncontradoException` |
| `ISE` / `IAE` / `NPE` | `IllegalStateException` / `IllegalArgumentException` / `NullPointerException` que la unidad deja pasar |
| `EC` / `EC+INT` | `ErrorComunicacionException` / la misma, y el hilo queda marcado como interrumpido |
| `RES(n)` | El cliente HTTP devuelve el resultado leído de una respuesta con código `n` |
| `EXITO+RECARGA`, `EXITO+SIN_CONEXION`, `ERROR(servidor)`, `SIN_CONEXION`, `INCOMPLETO`, `NOMBRE_LARGO`, `SIN_SELECCION`, `MOSTRAR`, `VACIA+ERROR` | Lo que muestra la vista del cliente (apartado 4.8) |
| `DATOS` / `NULO` | La vista devuelve los datos esperados / devuelve null |

---

## 1. Pseudocódigo

### 1.1 `ServicioConfiguracionImpl`

```
constructor(parametros): si es null -> NullPointerException

horario()      -> d0: si parametros.buscarHorario() está vacío -> HorarioCitacion.POR_DEFECTO; si no, el guardado
tiposPrueba()  -> parametros.buscarTiposPrueba()

cambiarHorario(apertura, cierre, duracion)
    d1: si apertura es null -> DI("El campo horaApertura es obligatorio.")
    d2: si cierre es null   -> DI("El campo horaCierre es obligatorio.")
    d3: si duracion es null -> DI("El campo duracionMinutos es obligatorio.")
    d4: si duracion no está en {10, 15, 20, 30, 60} -> DI("... 10, 15, 20, 30 o 60 minutos.")
    d5: si !minutoExacto(apertura) || !minutoExacto(cierre) -> DI("... solo horas y minutos.")
            minutoExacto(h): h.segundo == 0 && h.nano == 0
    d6: si apertura no es anterior a cierre -> DI("La hora de apertura debe ser anterior a la de cierre.")
    d7: si apertura.minuto % duracion != 0 || cierre.minuto % duracion != 0 -> DI("... tramos de N minutos.")
    parametros.guardarHorario(nuevo); devolver nuevo

restablecerHorario() -> parametros.borrarHorario(); devolver POR_DEFECTO

darDeAltaTipoPrueba(nombre, admiteSeguimiento)
    d8:  si nombre == null || nombre.trim().isBlank() -> DI("El nombre del tipo de prueba es obligatorio.")
    limpio <- nombre recortado
    d9:  si limpio tiene más de 100 caracteres -> DI("... más de 100 caracteres.")
    d10: si admiteSeguimiento es null -> DI("El campo admiteSeguimiento es obligatorio.")
    d11: si algún tipo del catálogo seLlama(limpio) -> DI("Ya existe el tipo de prueba ...")
    guardarTipoPrueba(limpio, admiteSeguimiento, disponible = true)

modificarTipoPrueba(nombre, disponible, admiteSeguimiento)
    d8 (la misma validación del nombre)
    d12: si disponible es null -> DI(...); d13: si admiteSeguimiento es null -> DI(...)
    tipos <- catálogo
    d14: si ningún tipo seLlama(limpio) -> TipoPruebaNoEncontradoException
    d15: si !disponible && !(hay otro tipo disponible) -> DI("Debe quedar al menos un tipo de prueba disponible.")
    guardarTipoPrueba(nombre del tipo encontrado, admiteSeguimiento, disponible)
```

`TipoPrueba.seLlama(otro)` compara `normalizar(nombre)` con `normalizar(otro)`, y `normalizar` recorta y pasa a minúsculas: **no quita las tildes** (PX-1).

### 1.2 `ParametrosRepositorioEnMemoria`, `ParametrosRepositorioMySql` y `CatalogoTiposPruebaConfigurable`

```
EnMemoria: sin horario al empezar y con TipoPrueba.POR_DEFECTO; guardarTipoPrueba sustituye el del mismo nombre
           exacto (conserva su posición) o lo añade al final; guardar null -> NullPointerException

MySql.buscarHorario       -> SELECT ... FROM parametro_horario WHERE id = 1; dq1: sin fila -> vacío
MySql.guardarHorario      -> INSERT ... ON DUPLICATE KEY UPDATE (id 1, apertura, cierre, duración)
MySql.borrarHorario       -> DELETE FROM parametro_horario WHERE id = 1
MySql.buscarTiposPrueba   -> SELECT ... FROM tipo_prueba ORDER BY orden; dq2: sin filas -> TipoPrueba.POR_DEFECTO (PX-2)
MySql.guardarTipoPrueba   -> INSERT ... ON DUPLICATE KEY UPDATE (la clave es el nombre; en MySQL no distingue tildes, PX-1)
cada SQLException -> IllegalStateException con un mensaje sin detalles

CatalogoTiposPruebaConfigurable (el CatalogoTiposPrueba del CdU13)
    existe(t)            -> da: t != null && algún tipo (disponible && seLlama(t))
    admiteSeguimiento(t) -> db: t != null && algún tipo (disponible && admiteSeguimiento && seLlama(t))
```

### 1.3 Lo que cambia el CdU33 en el CdU12, el CdU26 y el CdU28

```
ServicioSolicitudesImpl (CdU12): constructor nuevo con ParametrosSistema; los anteriores usan POR_DEFECTO
    listarPruebasDisponibles() -> parametros.tiposDisponibles()
    solicitar: el tipo recortado tiene que estar en tiposDisponibles() (nombre exacto, como CatalogoPruebas)
ServicioReprogramacionCitasImpl (CdU26) y ServicioAgendaMedicoImpl (CdU28): constructor nuevo con ParametrosSistema
    leen parametros.horario() una vez por operación y usan su apertura, cierre y duración
AgendaMedico.contiene(cita, duracion) (CdU28): contiene(cita) usa Cita.DURACION
ParametrosSistema.tiposDisponibles() (default): nombres de los tipos disponibles, en el orden del catálogo
```

### 1.4 `ControladorConfiguracion`

```
constructor(servicio): si servicio es null -> NullPointerException
consultar()                 -> (true, "Parámetros del sistema.", horario, tipos)
cambiarHorario(datos)       -> (true, "Horario actualizado: 09:00-14:00, citas de 60 minutos.") | DI -> (false, mensaje)
restablecerHorario()        -> (true, "Horario restablecido: 08:00-20:00, citas de 30 minutos.")
darDeAltaTipoPrueba(datos)  -> (true, "Tipo de prueba X dado de alta.") | DI -> (false, mensaje)
modificarTipoPrueba(n, d)   -> (true, "Tipo de prueba X actualizado: [no ]disponible, [no ]admite seguimiento.") | DI -> (false, mensaje)
(TipoPruebaNoEncontradoException e IllegalStateException no se capturan: la ruta responde 404 y 500)
```

### 1.5 `ControladorConfigurarParametrosImpl` (cliente)

```
cargar()            -> mostrar(consultar()); ErrorComunicacionException -> mostrarError(MENSAJE_SIN_CONEXION)
cambiarHorario()    -> e1: si vista.obtenerHorario() es null -> MENSAJE_HORARIO_INCOMPLETO; si no, cambiar(...)
restablecerHorario()-> cambiar(cliente.restablecerHorario)
darDeAltaTipoPrueba -> e2: si vista.obtenerNuevoTipo() es null -> MENSAJE_TIPO_INCOMPLETO
                       e3: si el nombre recortado tiene más de 100 caracteres -> MENSAJE_NOMBRE_LARGO; si no, cambiar(...)
modificarTipoPrueba -> e4: si vista.obtenerCambioTipo() es null -> MENSAJE_SIN_SELECCION; si no, cambiar(...)
cambiar(envío)
    resultado <- envío; e5: si es null -> como sin conexión
    e6: si no es correcto -> mostrarError(mensaje); fin
    mostrarExito(mensaje); mostrar(consultar())
consultar()  -> e7: si el cliente devuelve null -> ErrorComunicacionException
mostrar(r)   -> e8: si r.correcto -> mostrarParametros(horario, tipos); si no -> mostrarParametros(null, []) y mostrarError
```

### 1.6 `ClienteConfiguracionHttp` (cliente)

```
consultar()            -> GET    /parametros
cambiarHorario(d)      -> PUT    /parametros/horario   {"horaApertura": "hh:mm", "horaCierre": "hh:mm", "duracionMinutos"}
restablecerHorario()   -> DELETE /parametros/horario
darDeAltaTipoPrueba(d) -> POST   /parametros/tipos-prueba {"nombre", "admiteSeguimiento"}
modificarTipoPrueba(d) -> PUT    /parametros/tipos-prueba/{nombre codificado} {"disponible", "admiteSeguimiento"}
todas: leen el resultado del cuerpo (h1: si es null -> ErrorComunicacionException); IOException o
       IllegalArgumentException -> ErrorComunicacionException; InterruptedException -> la misma y marca el hilo
```

### 1.7 `VentanaConfigurarParametros` (cliente)

```
mostrarParametros(h, tipos) -> v1: si h es null, campos vacíos; si no, apertura y cierre H:mm y la duración; filas de la tabla
obtenerHorario()   -> apertura y cierre leídas con H:mm STRICT (null si vacías o mal escritas) y la duración elegida
                      v2: si apertura == null || cierre == null || duración == null -> null
obtenerNuevoTipo() -> v3: si el nombre recortado está vacío -> null; si no (nombre, admite seguimiento, null)
obtenerCambioTipo()-> v4: si no hay fila seleccionada -> null; si no (nombre, admite, disponible) de las casillas
al seleccionar una fila -> v5: si hay fila, las casillas toman sus valores
alPulsar...(acción) -> la ejecuta su botón
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, servicio, JDBC, `HttpClient`, cliente o vista falsos). La unidad UC prueba los servicios del CdU12, el CdU13, el CdU26 y el CdU28 con un `ServicioConfiguracionImpl` real y un repositorio en memoria: comprueba que usan el valor configurado.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioConfiguracionImpl` (**método crítico**) | `cambiarHorario` | SH |
| servidor | `ServicioConfiguracionImpl` | `darDeAltaTipoPrueba` / `modificarTipoPrueba` | SA / SM |
| servidor | `ServicioConfiguracionImpl` | `horario`, `tiposPrueba` y `restablecerHorario` / constructor | SG / SK |
| servidor | `ParametrosRepositorioEnMemoria` / `ParametrosRepositorioMySql` | todos | MR / QR |
| servidor | `CatalogoTiposPruebaConfigurable` | `existe`, `admiteSeguimiento` y constructor | AT |
| servidor | `HorarioCitacion`, `TipoPrueba` y `ParametrosSistema` | `POR_DEFECTO`, `duracion`, `describir`, `normalizar`, `seLlama`, `tiposDisponibles` | MO |
| servidor | CdU12, CdU13, CdU26 y CdU28 con la configuración | lo que lee cada uno | UC |
| servidor | `ControladorConfiguracion` | `consultar` / `cambiarHorario` / `restablecerHorario` / `darDeAltaTipoPrueba` / `modificarTipoPrueba` / constructor | KQ / KH / KR / KA / KM / KK |
| cliente | `ControladorConfigurarParametrosImpl` | `cargar` / `cambiarHorario` / `restablecerHorario` / `darDeAltaTipoPrueba` / `modificarTipoPrueba` / constructor | CL / CH / CR / CA / CM / CC |
| cliente | `ClienteConfiguracionHttp` | `consultar` / `cambiarHorario` / `restablecerHorario` / `darDeAltaTipoPrueba` / `modificarTipoPrueba` / constructores | HG / HH / HR / HA / HM / HU |
| cliente | `VentanaConfigurarParametros` | `obtenerHorario` / `obtenerNuevoTipo` / `obtenerCambioTipo` y selección / `mostrarParametros` / botones | VH / VN / VC / VP / VB |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioConfiguracion`, `ParametrosRepositorio`, `ClienteConfiguracion`, `ControladorConfigurarParametros`, `VistaConfigurarParametros` y `Rutas` | No tienen código que ejecutar; su Javadoc se usa como oráculo. `ParametrosSistema` tiene código (`POR_DEFECTO` y `tiposDisponibles`) y está en MO. |
| Records de datos y resultados (`DatosHorario`, `DatosTipoPrueba`, `ResultadoParametros`, `ResultadoConfiguracion`, en los dos módulos, y los del cliente) | Solo contienen datos. `HorarioCitacion` y `TipoPrueba` del servidor tienen métodos y están en MO. |
| Excepciones `DatosParametrosInvalidosException`, `TipoPruebaNoEncontradoException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una tiene al menos un caso que la provoca. |
| `RutasConfiguracion` | Prueba de integración, no unitaria, como en el CdU30. Tendrá su `RutasConfiguracionTest` (fase 3), con los casos RT del apartado 6.5. |
| Las consultas SQL y el comportamiento de MySQL (intercalación de la clave, `AUTO_INCREMENT`) | Los tests unitarios sustituyen la base de datos por dobles de JDBC. Por eso la parte MySQL de PX-1 y PX-2 no tiene caso unitario (anexo A). |
| Constructores sin parámetros de los repositorios MySQL y variables de entorno | Dependen del entorno del proceso. |
| El resto del CdU12, el CdU13, el CdU26 y el CdU28 | Tienen sus tests, que siguen pasando con los valores por defecto (fase 1). Solo se prueba que leen el valor configurado (UC). |
| `CatalogoPruebas` (CdU12) y `CatalogoTiposPruebaSimulado` (CdU13) | No se han cambiado; ya no se usan en `Servidor`, pero siguen siendo los valores por defecto de sus tests. |
| Diálogos de la ventana (`mostrarExito`, `mostrarError`, `mostrarDialogo`) y maquetación | Abren un diálogo con `showAndWait`; la maquetación no tiene decisiones. |
| `setText(null)` y `setValue(null)` en los campos | Ningún usuario puede provocarlos. Por eso `texto == null` en la lectura de las horas no puede ser true. |
| `ControladorConfiguracion` con `datos` null | La ruta responde 400 antes si el cuerpo no se puede leer o es `null`. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SH | apertura (A), cierre (C), duración (D) | `parametros` | Repositorio que funciona o falla al guardar (R) |
| SA | nombre (N), admiteSeguimiento (S) | `parametros` | Catálogo por defecto; repositorio que funciona o falla (R) |
| SM | nombre (N), disponible (D), admiteSeguimiento (S) | `parametros` | Estado del catálogo o fallo del repositorio (E) |
| SG | — | `parametros` | Horario guardado o no; fallo del repositorio |
| SK / KK / CC / HU | las dependencias / la URL y el `HttpClient` | — | — |
| MR / QR | el horario o el tipo | contenido / `dataSource` | Respuesta de la base de datos |
| AT | el nombre del tipo | `parametros` | Catálogo |
| MO | los valores de los records | — | — |
| UC | la operación del CdU12, CdU13, CdU26 o CdU28 | servicio con la configuración | Configuración cambiada, restablecida o por defecto; citas y agendas |
| KQ / KH / KR / KA / KM | los datos | `servicio` | Respuesta del servicio |
| CL / CH / CR / CA / CM | — | `vista` y `cliente` | Datos de la vista (V); respuesta al cambio (R); respuesta a la recarga (Q) |
| HG / HH / HR / HA / HM | los datos (Y en HM) | URL y `http` | Respuesta del servidor o fallo de red (L) |
| VH / VN / VC / VP / VB | — | lo escrito y elegido en la ventana | — |

---

## 4. Valores de prueba

Técnicas: **CE** clase de equivalencia, **VL** valor límite y **CJ** conjetura de errores. En cada tabla se indica la variante de valores límite: la **ligera** prueba el límite y el valor vecino del otro lado; la **pesada**, el límite y sus dos vecinos.

### 4.1 SH · `ServicioConfiguracionImpl.cambiarHorario`

Repositorio en memoria sin horario configurado (el vigente es 08:00-20:00, 30 minutos).

**Límites.**
- **Duración: variante pesada** en las dos fronteras del conjunto permitido: 9, 10 y 11 en la inferior y 59, 60 y 61 en la superior. Además 0 (CJ), 15 y 20 (CE) y 45, que está entre 10 y 60 pero no divide la hora (CJ).
- **Horas: variante ligera**: el primer minuto del día como apertura (00:00) frente a 00:00 como cierre (no puede ser posterior a ninguna apertura), y los últimos tramos del día (23:30 con 30 minutos, 23:50 con 10). La frontera apertura < cierre se prueba con la igualdad (A6 con C1, A1 con C4) y con el cierre anterior (C5).
- **Segundos (CJ):** una hora con segundos o nanosegundos no es un minuto exacto.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| apertura (A) | válida | **A1** 08:00 | CE |
| | válida: primer minuto del día | **A2** 00:00 | VL |
| | válida solo con tramos de 15 | **A3** 08:15 | CE, CJ |
| | inválida: con segundos | **A4** 08:00:30 | CJ |
| | inválida: ausente | **A5** null | CE, CJ |
| | igual que el cierre C1 | **A6** 20:00 | VL |
| | válida: último tramo de 30 | **A7** 23:30 | VL |
| cierre (C) | válido | **C1** 20:00 | CE |
| | válido: último tramo de 30 | **C2** 23:30 | VL |
| | válido: último tramo de 10 | **C3** 23:50 | VL |
| | igual que la apertura A1 | **C4** 08:00 | VL |
| | anterior a la apertura A1 | **C5** 07:30 | CE |
| | inválido: ausente | **C6** null | CE, CJ |
| | inválido: con segundos | **C7** 20:00:01 | CJ |
| | medianoche | **C8** 00:00 | VL, CJ |
| duración (D) | válida | **D1** 30 | CE |
| | inválida: cero | **D2** 0 | CJ |
| | inválida: 9 | **D3** 9 | VL (pesada) |
| | válida: 10 | **D4** 10 | VL (límite) |
| | inválida: 11 | **D5** 11 | VL (pesada) |
| | inválida: 59 | **D6** 59 | VL (pesada) |
| | válida: 60 | **D7** 60 | VL (límite) |
| | inválida: 61 | **D8** 61 | VL (pesada) |
| | inválida: ausente | **D9** null | CE, CJ |
| | válida | **D10** 15, **D11** 20 | CE |
| | inválida: no divide la hora | **D12** 45 | CJ |
| repositorio (R) | funciona / falla al guardar | **R1** / **R2** `IllegalStateException` | CE / CJ |

**Orden de validación:** el del pseudocódigo (d1 a d7) y después el guardado. Salidas: `OK` (el horario devuelto es (A, C, D) y es el guardado: `horario()` lo devuelve), los `DI` de d1 a d7 e `ISE`. Postcondición: si no es `OK`, el horario vigente sigue siendo el por defecto.

### 4.2 SA · `darDeAltaTipoPrueba`

Catálogo por defecto: Radiografía, Ecografía, Mamografía, TAC y Resonancia magnética, todos disponibles.

**Límites.** En la longitud del nombre, **variante pesada** (99, 100 y 101 caracteres) contada **tras recortar** (N15: 100 caracteres entre espacios es válido). El mínimo (1 carácter, N14) con la **ligera**, frente a la cadena vacía.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| nombre (N) | válido | **N1** `Densitometría` | CE |
| | válido tras recortar | **N2** `␣Densitometría␣` | CE, CJ |
| | 99 / 100 / 101 caracteres | **N3** 99a / **N4** 100a / **N5** 101a | VL (pesada) |
| | ausente / vacío / en blanco / solo un carácter de control | **N6** null / **N7** cadena vacía / **N8** un espacio / **N9** `\u0001` | CE, CJ |
| | duplicado exacto / en minúsculas / con espacios | **N10** `TAC` / **N11** `tac` / **N12** `␣TAC␣` | CE, CJ |
| | duplicado salvo la tilde | **N13** `Ecografia` ⚠ PX-1 | CJ |
| | 1 carácter | **N14** `a` | VL (ligera) |
| | 100 caracteres entre espacios | **N15** `␣` + 100a + `␣` | VL, CJ |
| | con «/» | **N16** `A/B` (PX-3, descartado) | CJ |
| admiteSeguimiento (S) | sí / no / ausente | **S1** true / **S2** false / **S3** null | CE |
| repositorio (R) | funciona / falla al leer el catálogo / falla al guardar | **R1** / **R2** / **R3** | CE / CJ / CJ |

Orden: nombre, longitud, admiteSeguimiento, lectura del catálogo (R2), duplicado, guardado (R3). Salidas: `OK` (el tipo (nombre recortado, S, disponible) queda al final del catálogo), los `DI` e `ISE`. Postcondición: si no es `OK`, el catálogo no cambia.

### 4.3 SM · `modificarTipoPrueba`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| nombre (N) | existe | **N1** `TAC` | CE |
| | existe, con espacios y en minúsculas | **N2** `␣tac␣` (SU-11) | CE, CJ |
| | no existe | **N3** `Densitometría` | CE |
| | ausente / vacío / en blanco | **N4** null / **N5** cadena vacía / **N6** un espacio | CE, CJ |
| | existe salvo la tilde | **N7** `Ecografia` ⚠ PX-1 | CJ |
| disponible (D) | sí / no / ausente | **D1** true / **D2** false / **D3** null | CE |
| admiteSeguimiento (S) | sí / no / ausente | **S1** true / **S2** false / **S3** null | CE |
| catálogo (E) | por defecto (todos disponibles) | **E1** | CE |
| | solo TAC disponible (los otros cuatro desactivados) | **E2** | VL (último disponible), CJ |
| | el repositorio falla al leer / al guardar | **E3** / **E4** | CJ |

Orden: nombre, disponible, admiteSeguimiento, lectura (E3), existencia, último disponible, guardado (E4). Salidas: `OK(d,s)` (el tipo encontrado, con su nombre de alta, guardado con d y s), los `DI`, `TNE` e `ISE`.

### 4.4 SG, SK, MR, QR, AT y MO

- **SG:** horario sin configurar; configurado (09:00-14:00, 60); restablecer; `tiposPrueba()`; repositorio que falla al leer o al borrar.
- **SK / KK:** la dependencia es un objeto o null.
- **MR:** estado inicial; guardar y leer el horario; borrarlo; guardar un tipo nuevo (va al final) y uno existente (lo sustituye en su sitio); guardar null; la lista devuelta no se puede modificar.
- **QR:** con dobles de JDBC: filas (ninguna, una o varias) o `SQLException` en cada método; los parámetros enviados (id 1, `Time` de las horas, duración; nombre y marcas del tipo) y las consultas (`ORDER BY orden`, `ON DUPLICATE KEY UPDATE`).
- **AT:** el catálogo por defecto con TAC desactivado; nombres `Ecografía`, `radiografía`, `␣TAC␣`, `TAC`, `Densitometría`, null y `Ecografia` (⚠ PX-1).
- **MO:** los valores por defecto frente a `Cita` y `CatalogoPruebas`; `duracion()` y `describir()`; `normalizar` con null y con espacios y mayúsculas; `seLlama` con mayúsculas y con la tilde (⚠ PX-1); `tiposDisponibles()` con un tipo desactivado.

### 4.5 UC · el CdU12, el CdU13, el CdU26 y el CdU28 con la configuración

Configuración real (`ServicioConfiguracionImpl` con repositorio en memoria) y los servicios de cada caso de uso construidos con ella. Horario configurado: **09:00-14:00, citas de 60 minutos**; alta de **Densitometría** (admite seguimiento) y TAC desactivado. Reloj fijo para el CdU26 y el CdU28.

### 4.6 KQ, KH, KR, KA y KM · `ControladorConfiguracion`

Servicio falso que devuelve lo esperado o lanza `DatosParametrosInvalidosException`, `TipoPruebaNoEncontradoException`, `IllegalStateException` o `IllegalArgumentException`.

### 4.7 CL, CH, CR, CA y CM · `ControladorConfigurarParametrosImpl`

**Límites.** En el nombre del alta, **variante pesada** igual que en el servidor (99, 100 y 101).

| Unidad | Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|---|
| CL | respuesta a la consulta (C) | correcta / rechazo / sin conexión / null / fallo no previsto | **C1** / **C2** / **C3** / **C4** / **C5** | CE / CE / CE / CJ / CJ |
| CH, CM | datos de la vista (V) | completos / null | **V1** (09:00, 14:00, 60) o (TAC, disponible, admite) / **V2** | CE |
| CA | datos de la vista (V) | completos / null / nombre de 99 / 100 / 101 | **V1** `Densitometría` / **V2** / **V3** 99a / **V4** 100a / **V5** 101a | CE / CE / VL (pesada) |
| CH, CR, CA, CM | respuesta al cambio (R) | correcta / rechazo / sin conexión / null / fallo no previsto | **R1** / **R2** / **R3** / **R4** / **R5** | CE / CE / CE / CJ / CJ |
| | respuesta a la recarga (Q) | correcta / sin conexión / null | **Q1** / **Q2** / **Q3** | CE / CJ / CJ |

### 4.8 Salidas del controlador del cliente

| Código | Lo que muestra la vista | ¿Se llama al cliente? |
|---|---|---|
| `MOSTRAR` | los parámetros recibidos | sí |
| `VACIA+ERROR` | campos y tabla vacíos y el mensaje del servidor como error | sí |
| `EXITO+RECARGA` | el mensaje de éxito y los parámetros recargados | sí, dos veces |
| `EXITO+SIN_CONEXION` | el éxito y después `MENSAJE_SIN_CONEXION` (SU-15) | sí, dos veces |
| `ERROR(servidor)` | el mensaje del servidor como error; no se recarga | sí, una vez |
| `SIN_CONEXION` | `MENSAJE_SIN_CONEXION` | sí |
| `INCOMPLETO` / `NOMBRE_LARGO` / `SIN_SELECCION` | su mensaje | no |
| `IAE` | la excepción se propaga | sí |

### 4.9 HG, HH, HR, HA, HM y HU · `ClienteConfiguracionHttp`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| respuesta (L, en HG) | 200 con horario `"09:00"` y tipos, y un campo que no se usa / 500 / `null` / vacía / 404 texto / `IOException` / `InterruptedException` | **L1** … **L7** | CE / CE / CJ / CJ / CJ / CE / CJ |
| respuesta (L, en HH, HR y HA) | 200 / 400 / 500 / `null` / vacía / `IOException` / `InterruptedException` | **L1** … **L7** | CE / CE / CE / CJ / CJ / CE / CJ |
| respuesta (L, en HM) | 200 / 400 / 404 / 500 / `null` / `IOException` / `InterruptedException` | **L1** … **L7** | CE / CE / CE / CE / CJ / CE / CJ |
| nombre en la URL (Y, en HM) | sin caracteres especiales | **Y1** `TAC` → `/parametros/tipos-prueba/TAC` | CE |
| | con espacio y tilde | **Y2** `Resonancia magnética` → `/parametros/tipos-prueba/Resonancia%20magn%C3%A9tica` | CJ |
| | con «/» | **Y3** `A/B` → `/parametros/tipos-prueba/A%2FB` | CJ |
| | ausente | **Y4** null (SU-14) | CJ |
| urlServidor (U) y http (H) | como en el CdU30 | **U1** a **U6**, **H1** y **H2** | CE / CJ |

Cuerpos: HH `{"horaApertura":"09:00","horaCierre":"14:00","duracionMinutos":60}`; HA `{"nombre":"Densitometría","admiteSeguimiento":true}`; HM `{"disponible":false,"admiteSeguimiento":true}`; HG y HR sin cuerpo.

### 4.10 VH, VN, VC, VP y VB · `VentanaConfigurarParametros`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| apertura escrita (A) | válida; de un dígito; vacía; hora 24; minuto 60; con segundos; con espacios | **A1** `09:00`; **A2** `9:00`; **A3** cadena vacía; **A4** `24:00`; **A5** `9:60`; **A6** `09:00:30`; **A7** `␣9:00␣` | CE / CE / CE / VL / VL / CJ / CJ |
| cierre escrito (C) | válido; vacío; mal escrito; último tramo de 10 | **C1** `14:00`; **C2** cadena vacía; **C3** `14:5`; **C4** `23:50` | CE / CE / CJ / VL |
| duración (D) | elegida / sin elegir | **D1** 60 / **D2** | CE |
| nombre nuevo (N) | válido; con espacios; vacío; en blanco | **N1** `Densitometría`; **N2** `␣Densitometría␣`; **N3**; **N4** | CE, CJ |
| admite seguimiento (S) | marcado / no | **S1** / **S2** | CE |

En las horas de la vista se usa la **variante ligera**: el límite válido (`23:50`) y el inválido vecino (`24:00`, minuto 60).

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SH | 7 (A) × 8 (C) × 12 (D) × 2 (R) | 1.344 |
| SA | 16 (N) × 3 (S) × 3 (R) | 144 |
| SM | 7 (N) × 3 (D) × 3 (S) × 4 (E) | 252 |
| CH / CM / CA / CR | 2 × 5 × 3 / 2 × 5 × 3 / 5 × 5 × 3 / 5 × 3 | 30 / 30 / 75 / 15 |
| HM / HU / VN | 4 × 7 / 6 × 2 / 4 × 2 | 28 / 12 / 8 |
| VH | 7 × 4 × 2 | 56 |
| CC | 2 × 2 | 4 |
| SG / SK / MR / QR / AT / MO / UC / KQ / KH / KR / KA / KM / KK / CL / HG / HH / HR / HA / VC / VP / VB | una variable o sin combinaciones | 6 / 2 / 8 / 14 / 8 / 10 / 13 / 2 / 3 / 2 / 3 / 5 / 2 / 5 / 7 / 7 / 7 / 7 / 4 / 3 / 4 |

---

## 6. Each use

Como en los casos de uso anteriores, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto de valores válidos.

### 6.1 SH, SA y SM

Precondición: repositorio en memoria (catálogo por defecto, sin horario configurado), salvo lo que indique E. Postcondición si no es `OK`: el horario y el catálogo no cambian.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-EU-01 | El horario por defecto | A1 C1 D1 R1 | OK | ✘ |
| SH-EU-02 | Todo el día, tramos de 10 | A2 C3 D4 R1 | OK | ✘ |
| SH-EU-03 | Apertura a y cuarto, tramos de 15 | A3 C1 D10 R1 | OK | ✘ |
| SH-EU-04 | Solo los dos últimos tramos de 10 | A7 C3 D4 R1 | OK | ✘ |
| SH-EU-05 | Tramos de 20 | A1 C1 D11 R1 | OK | ✘ |
| SH-EU-06 | Tramos de 60 | A1 C1 D7 R1 | OK | ✘ |
| SH-EU-07 | Cierre en el último tramo de 30 | A1 C2 D1 R1 | OK | ✘ |
| SH-EU-08 | Sin apertura | A5 C1 D1 R1 | DI(horaApertura) | ✘ |
| SH-EU-09 | Sin cierre | A1 C6 D1 R1 | DI(horaCierre) | ✘ |
| SH-EU-10 | Sin duración | A1 C1 D9 R1 | DI(duracionMinutos) | ✘ |
| SH-EU-11 | Duración 0 | A1 C1 D2 R1 | DI(duracion) | ✘ |
| SH-EU-12 | Duración 9 | A1 C1 D3 R1 | DI(duracion) | ✘ |
| SH-EU-13 | Duración 11 | A1 C1 D5 R1 | DI(duracion) | ✘ |
| SH-EU-14 | Duración 59 | A1 C1 D6 R1 | DI(duracion) | ✘ |
| SH-EU-15 | Duración 61 | A1 C1 D8 R1 | DI(duracion) | ✘ |
| SH-EU-16 | Duración 45 (no divide la hora) | A1 C1 D12 R1 | DI(duracion) | ✘ |
| SH-EU-17 | Apertura con segundos | A4 C1 D1 R1 | DI(minutos) | ✘ |
| SH-EU-18 | Cierre con segundos | A1 C7 D1 R1 | DI(minutos) | ✘ |
| SH-EU-19 | Apertura igual al cierre (20:00) | A6 C1 D1 R1 | DI(orden) | ✘ |
| SH-EU-20 | Cierre igual a la apertura (08:00) | A1 C4 D1 R1 | DI(orden) | ✘ |
| SH-EU-21 | Cierre anterior | A1 C5 D1 R1 | DI(orden) | ✘ |
| SH-EU-22 | Cierre a medianoche | A1 C8 D1 R1 | DI(orden) | ✘ |
| SH-EU-23 | Apertura fuera de tramo (08:15 con 30) | A3 C1 D1 R1 | DI(tramos) | ✘ |
| SH-EU-24 | Cierre fuera de tramo (23:50 con 30) | A1 C3 D1 R1 | DI(tramos) | ✘ |
| SH-EU-25 | Falla el guardado | A1 C1 D1 R2 | ISE | ✘ |
| SA-EU-01 | Alta normal | N1 S1 R1 | OK | ✘ |
| SA-EU-02 | Nombre con espacios, sin seguimiento | N2 S2 R1 | OK | ✘ |
| SA-EU-03 | 99 caracteres | N3 S1 R1 | OK | ✘ |
| SA-EU-04 | 100 caracteres | N4 S1 R1 | OK | ✘ |
| SA-EU-05 | 1 carácter | N14 S1 R1 | OK | ✘ |
| SA-EU-06 | 100 caracteres entre espacios | N15 S1 R1 | OK | ✘ |
| SA-EU-07 | 101 caracteres | N5 S1 R1 | DI(longitud) | ✘ |
| SA-EU-08 | Nombre null | N6 S1 R1 | DI(nombre) | ✘ |
| SA-EU-09 | Nombre vacío | N7 S1 R1 | DI(nombre) | ✘ |
| SA-EU-10 | Nombre en blanco | N8 S1 R1 | DI(nombre) | ✘ |
| SA-EU-11 | Solo un carácter de control | N9 S1 R1 | DI(nombre) | ✘ |
| SA-EU-12 | Sin admiteSeguimiento | N1 S3 R1 | DI(admiteSeguimiento) | ✘ |
| SA-EU-13 | Duplicado exacto | N10 S1 R1 | DI(duplicado) | ✘ |
| SA-EU-14 | Duplicado en minúsculas | N11 S1 R1 | DI(duplicado) | ✘ |
| SA-EU-15 | Duplicado con espacios | N12 S1 R1 | DI(duplicado) | ✘ |
| SA-EU-16 | Duplicado salvo la tilde | N13 S1 R1 | DI(duplicado) ⚠ PX-1 | ✘ |
| SA-EU-17 | Falla la lectura del catálogo | N1 S1 R2 | ISE | ✘ |
| SA-EU-18 | Falla el guardado | N1 S1 R3 | ISE | ✘ |
| SA-EU-19 | Nombre con «/» (PX-3, descartado) | N16 S1 R1 | OK | ✘ |
| SM-EU-01 | Sin cambios aparentes (sigue disponible y con seguimiento) | N1 D1 S1 E1 | OK(true,true) | ✘ |
| SM-EU-02 | Desactivar y quitar el seguimiento; nombre con espacios y minúsculas | N2 D2 S2 E1 | OK(false,false) | ✘ |
| SM-EU-03 | El único disponible sigue disponible | N1 D1 S2 E2 | OK(true,false) | ✘ |
| SM-EU-04 | Tipo que no existe | N3 D1 S1 E1 | TNE | ✘ |
| SM-EU-05 | Nombre null | N4 D1 S1 E1 | DI(nombre) | ✘ |
| SM-EU-06 | Nombre vacío | N5 D1 S1 E1 | DI(nombre) | ✘ |
| SM-EU-07 | Nombre en blanco | N6 D1 S1 E1 | DI(nombre) | ✘ |
| SM-EU-08 | Sin disponible | N1 D3 S1 E1 | DI(disponible) | ✘ |
| SM-EU-09 | Sin admiteSeguimiento | N1 D1 S3 E1 | DI(admiteSeguimiento) | ✘ |
| SM-EU-10 | Desactivar el último disponible | N1 D2 S1 E2 | DI(ultimo) | ✘ |
| SM-EU-11 | Falla la lectura | N1 D1 S1 E3 | ISE | ✘ |
| SM-EU-12 | Falla el guardado | N1 D1 S1 E4 | ISE | ✘ |
| SM-EU-13 | El nombre sin la tilde | N7 D1 S1 E1 | OK(true,true) ⚠ PX-1 | ✘ |

### 6.2 CL, CH, CR, CA, CM y VH

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CL-EU-01 | Carga correcta | C1 | MOSTRAR | ✘ |
| CL-EU-02 | Rechazo | C2 | VACIA+ERROR | ✘ |
| CL-EU-03 | Sin conexión | C3 | SIN_CONEXION | ✘ |
| CL-EU-04 | Respuesta nula | C4 | SIN_CONEXION | ✘ |
| CL-EU-05 | Fallo no previsto | C5 | IAE | ✘ |
| CH-EU-01 | Cambio correcto y recarga | V1 R1 Q1 | EXITO+RECARGA | ✘ |
| CH-EU-02 | Cambio correcto y la recarga falla | V1 R1 Q2 | EXITO+SIN_CONEXION | ✘ |
| CH-EU-03 | Cambio correcto y la recarga responde null | V1 R1 Q3 | EXITO+SIN_CONEXION | ✘ |
| CH-EU-04 | Rechazo | V1 R2 Q1 | ERROR(servidor) | ✘ |
| CH-EU-05 | Sin conexión | V1 R3 Q1 | SIN_CONEXION | ✘ |
| CH-EU-06 | Respuesta nula | V1 R4 Q1 | SIN_CONEXION | ✘ |
| CH-EU-07 | Fallo no previsto | V1 R5 Q1 | IAE | ✘ |
| CH-EU-08 | Horario incompleto | V2 R1 Q1 | INCOMPLETO | ✘ |
| CA-EU-01 | Alta correcta | V1 R1 Q1 | EXITO+RECARGA | ✘ |
| CA-EU-02 | Nombre de 99 | V3 R1 Q1 | EXITO+RECARGA | ✘ |
| CA-EU-03 | Nombre de 100 | V4 R1 Q1 | EXITO+RECARGA | ✘ |
| CA-EU-04 | La recarga falla | V1 R1 Q2 | EXITO+SIN_CONEXION | ✘ |
| CA-EU-05 | La recarga responde null | V1 R1 Q3 | EXITO+SIN_CONEXION | ✘ |
| CA-EU-06 | Rechazo | V1 R2 Q1 | ERROR(servidor) | ✘ |
| CA-EU-07 | Sin conexión | V1 R3 Q1 | SIN_CONEXION | ✘ |
| CA-EU-08 | Respuesta nula | V1 R4 Q1 | SIN_CONEXION | ✘ |
| CA-EU-09 | Fallo no previsto | V1 R5 Q1 | IAE | ✘ |
| CA-EU-10 | Sin nombre | V2 R1 Q1 | INCOMPLETO | ✘ |
| CA-EU-11 | Nombre de 101 | V5 R1 Q1 | NOMBRE_LARGO | ✘ |
| CM-EU-01 | Cambio correcto y recarga | V1 R1 Q1 | EXITO+RECARGA | ✘ |
| CM-EU-02 | La recarga falla | V1 R1 Q2 | EXITO+SIN_CONEXION | ✘ |
| CM-EU-03 | La recarga responde null | V1 R1 Q3 | EXITO+SIN_CONEXION | ✘ |
| CM-EU-04 | Rechazo | V1 R2 Q1 | ERROR(servidor) | ✘ |
| CM-EU-05 | Sin conexión | V1 R3 Q1 | SIN_CONEXION | ✘ |
| CM-EU-06 | Respuesta nula | V1 R4 Q1 | SIN_CONEXION | ✘ |
| CM-EU-07 | Fallo no previsto | V1 R5 Q1 | IAE | ✘ |
| CM-EU-08 | Sin tipo seleccionado | V2 R1 Q1 | SIN_SELECCION | ✘ |
| VH-EU-01 | Horario completo | A1 C1 D1 | DATOS | ✘ |
| VH-EU-02 | Hora de un dígito; cierre en el último tramo de 10 | A2 C4 D1 | DATOS | ✘ |
| VH-EU-03 | Hora con espacios | A7 C1 D1 | DATOS | ✘ |
| VH-EU-04 | Sin apertura | A3 C1 D1 | NULO | ✘ |
| VH-EU-05 | Hora 24 | A4 C1 D1 | NULO | ✘ |
| VH-EU-06 | Minuto 60 | A5 C1 D1 | NULO | ✘ |
| VH-EU-07 | Con segundos | A6 C1 D1 | NULO | ✘ |
| VH-EU-08 | Sin cierre | A1 C2 D1 | NULO | ✘ |
| VH-EU-09 | Cierre mal escrito | A1 C3 D1 | NULO | ✘ |
| VH-EU-10 | Sin duración | A1 C1 D2 | NULO | ✘ |

Precondición de CH, CR, CA y CM: el cliente responde a la recarga según Q. Postcondición: si se llama al cliente, recibe los datos de la vista sin cambios.

### 6.3 UC · los demás casos de uso leen el valor configurado

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| UC-EU-01 | CdU12: un tipo dado de alta se puede listar | alta de Densitometría | `listarPruebasDisponibles()` acaba en `Densitometría` | ✘ |
| UC-EU-02 | CdU12: y se puede solicitar | alta de Densitometría; `solicitar(..., Densitometría, URGENTE)` | la solicitud se crea | ✘ |
| UC-EU-03 | CdU12: un tipo desactivado no se lista ni se solicita | TAC desactivado | TAC no está en la lista; `solicitar(..., TAC, ...)` lanza `DatosSolicitudInvalidosException` | ✘ |
| UC-EU-04 | CdU12: desactivar un tipo no afecta a sus solicitudes (SU-6) | una solicitud de TAC creada antes; TAC desactivado | la solicitud sigue igual (PENDIENTE, TAC) | ✘ |
| UC-EU-05 | CdU13: un tipo dado de alta existe y admite seguimiento | alta de Densitometría con seguimiento | `existe` y `admiteSeguimiento` son true | ✘ |
| UC-EU-06 | CdU13: un tipo desactivado no se puede pedir | TAC desactivado | `existe("tac")` y `admiteSeguimiento("TAC")` son false | ✘ |
| UC-EU-07 | CdU13: el catálogo por defecto conserva las marcas del simulado | sin cambios | Radiografía existe y no admite seguimiento; Ecografía sí | ✘ |
| UC-EU-08 | CdU26: el horario configurado limita la reprogramación | 09:00-14:00, 60 min | a las 08:30 `FueraDeHorarioException`; a las 13:00 se reprograma; a las 13:30 `FueraDeHorarioException` (la última cita empieza a las 13:00) | ✘ |
| UC-EU-09 | CdU26: la duración configurada cuenta en el solape (SU-5) | 09:00-14:00, 60 min; otra cita de la sala a las 10:30 | reprogramar a las 10:00 lanza `HuecoOcupadoException` (con 30 minutos no se solaparían) | ✘ |
| UC-EU-10 | CdU26: tras restablecer vuelve el horario por defecto | 09:00-14:00 y después restablecer | a las 08:30 y a las 19:30 se reprograma | ✘ |
| UC-EU-11 | CdU28: la franja de la agenda sigue el horario y los tramos configurados | 09:00-14:00, 60 min | 09:00-14:00 se define; 08:00-10:00 `FueraDeHorarioException`; 09:30-11:00 `DatosAgendaInvalidosException` («tramos de 60 minutos») | ✘ |
| UC-EU-12 | CdU28: la duración configurada decide si una cita cabe en la agenda | 09:00-14:00, 60 min; agenda 09:00-11:00; cita de las 10:30 | la cita no aparece en la agenda del día (acabaría a las 11:30); con 30 minutos sí aparecería | ✘ |
| UC-EU-13 | CdU28: tras restablecer vuelve el horario por defecto | 09:00-14:00 y después restablecer | la franja 08:00-08:30 se define | ✘ |

### 6.4 Unidades con una sola variable o sin combinaciones

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SG-EU-01 | Horario sin configurar | — | `HorarioCitacion.POR_DEFECTO` | ✘ |
| SG-EU-02 | Horario configurado | se guarda 09:00-14:00, 60 | ese horario | ✘ |
| SG-EU-03 | Restablecer | horario configurado; `restablecerHorario()` | devuelve `POR_DEFECTO` y `horario()` también | ✘ |
| SG-EU-04 | Catálogo | — | los 5 tipos por defecto, en orden | ✘ |
| SG-EU-05 | Falla la lectura del horario | repositorio que falla | ISE | ✘ |
| SG-EU-06 | Falla el borrado | repositorio que falla | ISE | ✘ |
| SK-EU-01 | Constructor correcto | repositorio | objeto creado | ✘ |
| SK-EU-02 | Repositorio obligatorio | null | `NullPointerException` | ✘ |
| MR-EU-01 | Estado inicial | — | sin horario y con el catálogo por defecto, en orden | ✘ |
| MR-EU-02 | Guardar y leer el horario | 09:00-14:00, 60 | lo devuelve | ✘ |
| MR-EU-03 | Borrar el horario | guardado y borrado | vacío | ✘ |
| MR-EU-04 | Guardar un tipo nuevo | Densitometría | al final del catálogo | ✘ |
| MR-EU-05 | Guardar un tipo existente | TAC no disponible | sustituido en su posición | ✘ |
| MR-EU-06 | Guardar un horario null | null | `NullPointerException` | ✘ |
| MR-EU-07 | Guardar un tipo null | null | `NullPointerException` | ✘ |
| MR-EU-08 | La lista devuelta no se puede modificar | añadir a la lista | `UnsupportedOperationException` y el repositorio no cambia | ✘ |
| QR-EU-01 | Sin horario guardado | ninguna fila | vacío; parámetro id 1 | ✘ |
| QR-EU-02 | Con horario guardado | una fila 09:00, 14:00, 60 | ese horario | ✘ |
| QR-EU-03 | Guardar el horario | 09:00-14:00, 60 | parámetros 1, `Time` 09:00, `Time` 14:00 y 60 | ✘ |
| QR-EU-04 | Borrar el horario | — | `DELETE` con id 1 | ✘ |
| QR-EU-05 | Leer el catálogo | dos filas | los dos tipos en el orden de las filas | ✘ |
| QR-EU-06 | Catálogo vacío | ninguna fila | `TipoPrueba.POR_DEFECTO` (PX-2) | ✘ |
| QR-EU-07 | Guardar un tipo | Densitometría, seguimiento, disponible | parámetros nombre, true y true | ✘ |
| QR-EU-08 | Falla la lectura del horario | `SQLException("detalle interno")` | ISE sin el detalle | ✘ |
| QR-EU-09 | Falla el guardado del horario | `SQLException` | ISE | ✘ |
| QR-EU-10 | Falla el borrado | `SQLException` | ISE | ✘ |
| QR-EU-11 | Falla la lectura del catálogo | `SQLException` | ISE | ✘ |
| QR-EU-12 | Falla el guardado de un tipo | `SQLException` | ISE | ✘ |
| QR-EU-13 | Las consultas | — | `ORDER BY orden`; `ON DUPLICATE KEY UPDATE` en los dos guardados | ✘ |
| QR-EU-14 | DataSource obligatorio | null | `NullPointerException` | ✘ |
| AT-EU-01 | Tipo disponible con seguimiento | `Ecografía` | existe true; admite true | ✘ |
| AT-EU-02 | En minúsculas; sin seguimiento | `radiografía` | existe true; admite false | ✘ |
| AT-EU-03 | Con espacios | `␣TAC␣` (TAC disponible) | existe true; admite true | ✘ |
| AT-EU-04 | Tipo desactivado | `TAC` desactivado | existe false; admite false | ✘ |
| AT-EU-05 | Tipo que no existe | `Densitometría` | false; false | ✘ |
| AT-EU-06 | Nombre null | null | false; false | ✘ |
| AT-EU-07 | Sin la tilde | `Ecografia` | existe true; admite true ⚠ PX-1 | ✘ |
| AT-EU-08 | Parámetros obligatorios | null | `NullPointerException` | ✘ |
| MO-EU-01 | Horario por defecto | — | `Cita.HORA_APERTURA`, `Cita.HORA_CIERRE` y `Cita.DURACION` | ✘ |
| MO-EU-02 | `duracion()` | 30 | 30 minutos | ✘ |
| MO-EU-03 | `describir()` | por defecto | `08:00-20:00, citas de 30 minutos` | ✘ |
| MO-EU-04 | Catálogo por defecto | — | los nombres de `CatalogoPruebas.disponibles()` en orden; solo Radiografía no admite seguimiento | ✘ |
| MO-EU-05 | `normalizar(null)` | null | null | ✘ |
| MO-EU-06 | `normalizar` recorta y pasa a minúsculas | `␣TAC␣` | `tac` | ✘ |
| MO-EU-07 | `seLlama` sin distinguir mayúsculas | TAC y `tac` | true | ✘ |
| MO-EU-08 | `seLlama` sin distinguir tildes | Ecografía y `Ecografia` | true ⚠ PX-1 | ✘ |
| MO-EU-09 | `tiposDisponibles()` por defecto | `POR_DEFECTO` | los 5 nombres | ✘ |
| MO-EU-10 | `tiposDisponibles()` sin los desactivados | TAC desactivado | los otros 4 | ✘ |
| KQ-EU-01 | Consulta | horario y tipos | `(true, "Parámetros del sistema.", horario, tipos)` | ✘ |
| KQ-EU-02 | Fallo de la base de datos | ISE | ISE propagada (la ruta responde 500) | ✘ |
| KH-EU-01 | Cambio; datos sin cambios | (09:00, 14:00, 60) | `(true, "Horario actualizado: 09:00-14:00, citas de 60 minutos.")`; el servicio recibe los tres valores | ✘ |
| KH-EU-02 | Rechazo | DI | `(false, mensaje)` | ✘ |
| KH-EU-03 | Fallo de la base de datos | ISE | ISE propagada | ✘ |
| KR-EU-01 | Restablecer | — | `(true, "Horario restablecido: 08:00-20:00, citas de 30 minutos.")` | ✘ |
| KR-EU-02 | Fallo de la base de datos | ISE | ISE propagada | ✘ |
| KA-EU-01 | Alta | (Densitometría, true) | `(true, "Tipo de prueba Densitometría dado de alta.")` | ✘ |
| KA-EU-02 | Rechazo | DI | `(false, mensaje)` | ✘ |
| KA-EU-03 | Fallo de la base de datos | ISE | ISE propagada | ✘ |
| KM-EU-01 | Cambio a disponible con seguimiento | TAC, true, true | `(true, "Tipo de prueba TAC actualizado: disponible, admite seguimiento.")` | ✘ |
| KM-EU-02 | Cambio a no disponible sin seguimiento | TAC, false, false | `(true, "... no disponible, no admite seguimiento.")` | ✘ |
| KM-EU-03 | Rechazo | DI | `(false, mensaje)` | ✘ |
| KM-EU-04 | No existe | TNE | TNE propagada (la ruta responde 404) | ✘ |
| KM-EU-05 | Fallo de la base de datos | ISE | ISE propagada | ✘ |
| KK-EU-01 | Constructor correcto | servicio | objeto creado | ✘ |
| KK-EU-02 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| HG-EU-01 | Consulta correcta; ignora los campos que no usa | L1 | RES(200) con el horario 09:00-14:00/60 y los tipos | ✘ |
| HG-EU-02 | Error interno | L2 | RES(500) | ✘ |
| HG-EU-03 | Cuerpo null | L3 | EC | ✘ |
| HG-EU-04 | Cuerpo vacío | L4 | EC | ✘ |
| HG-EU-05 | No es JSON | L5 | EC | ✘ |
| HG-EU-06 | Sin conexión | L6 | EC | ✘ |
| HG-EU-07 | Hilo interrumpido | L7 | EC+INT | ✘ |
| HH-EU-01 a 07 | Cambio de horario con cada respuesta | L1 a L7 | RES(200), RES(400), RES(500), EC, EC, EC, EC+INT; `PUT /parametros/horario` con el cuerpo de 4.9 | ✘ (7 casos) |
| HR-EU-01 a 07 | Restablecer con cada respuesta | L1 a L7 | igual; `DELETE /parametros/horario` sin cuerpo | ✘ (7 casos) |
| HA-EU-01 a 07 | Alta con cada respuesta | L1 a L7 | igual; `POST /parametros/tipos-prueba` con el cuerpo de 4.9 | ✘ (7 casos) |
| VC-EU-01 | Sin tipo seleccionado | — | null | ✘ |
| VC-EU-02 | Tipo seleccionado y casillas cambiadas | TAC; disponible no; seguimiento sí | (TAC, true, false) | ✘ |
| VC-EU-03 | Al seleccionar una fila, las casillas toman sus valores | Radiografía | disponible marcado; seguimiento no | ✘ |
| VC-EU-04 | Al quitar la selección, las casillas no cambian | selección y después ninguna | conservan los valores | ✘ |
| VP-EU-01 | Mostrar un horario | 09:00-14:00, 60; dos tipos | campos `9:00`, `14:00` y 60; filas con «Sí» y «No» | ✘ |
| VP-EU-02 | Sin horario | null | campos vacíos y duración sin elegir | ✘ |
| VP-EU-03 | Sin tipos | lista vacía | tabla sin filas | ✘ |
| VB-EU-01 a 04 | Los cuatro botones | se pulsa cada uno | su acción se ejecuta una vez | ✘ (4 casos) |

En HH, HR, HA y VB cada fila resume los casos indicados (HH-EU-01 a HH-EU-07, etc.). Precondición de las unidades de la ventana: ventana recién creada. VN está en el apartado 7.5.

### 6.5 Unidades con dos variables, constructores y casos de integración

En las unidades de dos variables, pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.5 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| CR | CR-PW-01, 02, 03, 04, 07, 10 y 13 | 7 |
| HM | HM-PW-01 a 08, 15 y 22 | 10 |
| HU | HU-PW-01, 02, 03, 05, 07, 09 y 11 | 7 |
| VN | VN-PW-01, 02, 03, 05 y 07 | 5 |
| CC | CC-PW-01 a 03 | 3 |

**Casos de integración de `RutasConfiguracion` (`RutasConfiguracionTest`).** Fuera del recuento T.4 (apartado 2).

| Id | Petición | Respuesta esperada |
|---|---|---|
| RT-01 | `GET /parametros` | 200; 08:00-20:00, 30 minutos y los 5 tipos |
| RT-02 | `PUT /parametros/horario` (09:00, 14:00, 60) y `GET` | 200; el `GET` devuelve el horario nuevo |
| RT-03 | `PUT /parametros/horario` con duración 45 | 400 y el mensaje de duraciones |
| RT-04 | `PUT /parametros/horario` con `"25:00"` | 400, petición mal formada |
| RT-05 | `DELETE /parametros/horario` y `GET` | 200; vuelve el horario por defecto |
| RT-06 | `POST /parametros/tipos-prueba` (Densitometría) y `GET` | 200; el catálogo lo incluye al final |
| RT-07 | `POST` con `tac` | 400, duplicado |
| RT-08 | `PUT /parametros/tipos-prueba/Resonancia%20magn%C3%A9tica` (no disponible) | 200; el tipo queda no disponible |
| RT-09 | `PUT` de un tipo que no existe | 404 |
| RT-10 | `PUT` que desactivaría el último disponible | 400 |
| RT-11 | `PUT /parametros/horario` con el cuerpo `null` | 400, petición mal formada |
| RT-12 | Repositorio que falla: `GET` y `PUT` | 500 y los mensajes genéricos |
| RT-13 | `POST` con `Ecografia` | 400, duplicado ⚠ PX-1 |
| RT-14 | `POST` con `A/B` y `PUT /parametros/tipos-prueba/A%2FB` (no disponible) | 200 en los dos; el tipo `A/B` queda no disponible (PX-3, descartado) |
| RT-15 | `POST` de Densitometría y `GET /pruebas-disponibles` (CdU12) con las rutas de los dos | la lista del CdU12 incluye Densitometría |

---

## 7. Pairwise

**Construcción.** Algoritmo IPO, como en los casos de uso anteriores. Un programa auxiliar, que no forma parte del proyecto, ha construido las tablas y ha comprobado que no falta ningún par. **Oráculo con varios valores inválidos:** el orden de validación está fijado (apartados 4.1 a 4.3), así que el resultado es exacto.

### 7.1 SH

Orden de las variables: D (12 valores), C (8), A (7) y R (2). El mínimo es 96. Salen **96 casos** para **290 pares**, frente a 1.344. Solo 4 guardan el horario: casi todos tienen algún valor inválido que se comprueba antes, así que los caminos correctos se prueban en each use.

| Id | A | C | D | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|
| SH-PW-01 | A1 | C1 | D1 | R1 | OK | = SH-EU-01 |
| SH-PW-02 | A2 | C2 | D1 | R2 | ISE | ✘ |
| SH-PW-03 | A3 | C3 | D1 | R1 | DI(tramos) | ✘ |
| SH-PW-04 | A4 | C4 | D1 | R1 | DI(minutos) | ✘ |
| SH-PW-05 | A5 | C5 | D1 | R1 | DI(horaApertura) | ✘ |
| SH-PW-06 | A6 | C6 | D1 | R1 | DI(horaCierre) | ✘ |
| SH-PW-07 | A7 | C7 | D1 | R1 | DI(minutos) | ✘ |
| SH-PW-08 | A1 | C8 | D1 | R2 | DI(orden) | ✘ |
| SH-PW-09 | A2 | C1 | D2 | R1 | DI(duracion) | ✘ |
| SH-PW-10 | A1 | C2 | D2 | R1 | DI(duracion) | ✘ |
| SH-PW-11 | A4 | C3 | D2 | R2 | DI(duracion) | ✘ |
| SH-PW-12 | A3 | C4 | D2 | R2 | DI(duracion) | ✘ |
| SH-PW-13 | A6 | C5 | D2 | R2 | DI(duracion) | ✘ |
| SH-PW-14 | A5 | C6 | D2 | R2 | DI(horaApertura) | ✘ |
| SH-PW-15 | A1 | C7 | D2 | R2 | DI(duracion) | ✘ |
| SH-PW-16 | A7 | C8 | D2 | R1 | DI(duracion) | ✘ |
| SH-PW-17 | A3 | C1 | D3 | R2 | DI(duracion) | ✘ |
| SH-PW-18 | A4 | C2 | D3 | R1 | DI(duracion) | ✘ |
| SH-PW-19 | A1 | C3 | D3 | R1 | DI(duracion) | ✘ |
| SH-PW-20 | A2 | C4 | D3 | R1 | DI(duracion) | ✘ |
| SH-PW-21 | A7 | C5 | D3 | R2 | DI(duracion) | ✘ |
| SH-PW-22 | A1 | C6 | D3 | R1 | DI(horaCierre) | ✘ |
| SH-PW-23 | A5 | C7 | D3 | R1 | DI(horaApertura) | ✘ |
| SH-PW-24 | A6 | C8 | D3 | R1 | DI(duracion) | ✘ |
| SH-PW-25 | A4 | C1 | D4 | R1 | DI(minutos) | ✘ |
| SH-PW-26 | A3 | C2 | D4 | R2 | DI(tramos) | ✘ |
| SH-PW-27 | A2 | C3 | D4 | R1 | OK | = SH-EU-02 |
| SH-PW-28 | A1 | C4 | D4 | R1 | DI(orden) | ✘ |
| SH-PW-29 | A1 | C5 | D4 | R1 | DI(orden) | ✘ |
| SH-PW-30 | A7 | C6 | D4 | R1 | DI(horaCierre) | ✘ |
| SH-PW-31 | A6 | C7 | D4 | R1 | DI(minutos) | ✘ |
| SH-PW-32 | A5 | C8 | D4 | R1 | DI(horaApertura) | ✘ |
| SH-PW-33 | A5 | C1 | D5 | R1 | DI(horaApertura) | ✘ |
| SH-PW-34 | A6 | C2 | D5 | R2 | DI(duracion) | ✘ |
| SH-PW-35 | A7 | C3 | D5 | R1 | DI(duracion) | ✘ |
| SH-PW-36 | A1 | C4 | D5 | R1 | DI(duracion) | ✘ |
| SH-PW-37 | A2 | C5 | D5 | R1 | DI(duracion) | ✘ |
| SH-PW-38 | A3 | C6 | D5 | R1 | DI(horaCierre) | ✘ |
| SH-PW-39 | A4 | C7 | D5 | R1 | DI(duracion) | ✘ |
| SH-PW-40 | A2 | C8 | D5 | R1 | DI(duracion) | ✘ |
| SH-PW-41 | A6 | C1 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-42 | A5 | C2 | D6 | R2 | DI(horaApertura) | ✘ |
| SH-PW-43 | A1 | C3 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-44 | A7 | C4 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-45 | A3 | C5 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-46 | A2 | C6 | D6 | R1 | DI(horaCierre) | ✘ |
| SH-PW-47 | A2 | C7 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-48 | A4 | C8 | D6 | R1 | DI(duracion) | ✘ |
| SH-PW-49 | A7 | C1 | D7 | R1 | DI(orden) | ✘ |
| SH-PW-50 | A1 | C2 | D7 | R2 | DI(tramos) | ✘ |
| SH-PW-51 | A5 | C3 | D7 | R1 | DI(horaApertura) | ✘ |
| SH-PW-52 | A6 | C4 | D7 | R1 | DI(orden) | ✘ |
| SH-PW-53 | A4 | C5 | D7 | R1 | DI(minutos) | ✘ |
| SH-PW-54 | A2 | C6 | D7 | R1 | DI(horaCierre) | ✘ |
| SH-PW-55 | A3 | C7 | D7 | R1 | DI(minutos) | ✘ |
| SH-PW-56 | A3 | C8 | D7 | R1 | DI(orden) | ✘ |
| SH-PW-57 | A1 | C1 | D8 | R1 | DI(duracion) | = SH-EU-15 |
| SH-PW-58 | A7 | C2 | D8 | R2 | DI(duracion) | ✘ |
| SH-PW-59 | A6 | C3 | D8 | R1 | DI(duracion) | ✘ |
| SH-PW-60 | A5 | C4 | D8 | R1 | DI(horaApertura) | ✘ |
| SH-PW-61 | A2 | C5 | D8 | R1 | DI(duracion) | ✘ |
| SH-PW-62 | A4 | C6 | D8 | R1 | DI(horaCierre) | ✘ |
| SH-PW-63 | A3 | C7 | D8 | R1 | DI(duracion) | ✘ |
| SH-PW-64 | A1 | C8 | D8 | R1 | DI(duracion) | ✘ |
| SH-PW-65 | A1 | C1 | D9 | R1 | DI(duracionMinutos) | = SH-EU-10 |
| SH-PW-66 | A2 | C2 | D9 | R2 | DI(duracionMinutos) | ✘ |
| SH-PW-67 | A3 | C3 | D9 | R1 | DI(duracionMinutos) | ✘ |
| SH-PW-68 | A4 | C4 | D9 | R1 | DI(duracionMinutos) | ✘ |
| SH-PW-69 | A5 | C5 | D9 | R1 | DI(horaApertura) | ✘ |
| SH-PW-70 | A6 | C6 | D9 | R1 | DI(horaCierre) | ✘ |
| SH-PW-71 | A7 | C7 | D9 | R1 | DI(duracionMinutos) | ✘ |
| SH-PW-72 | A1 | C8 | D9 | R1 | DI(duracionMinutos) | ✘ |
| SH-PW-73 | A1 | C1 | D10 | R1 | OK | ✘ |
| SH-PW-74 | A2 | C2 | D10 | R2 | ISE | ✘ |
| SH-PW-75 | A3 | C3 | D10 | R1 | DI(tramos) | ✘ |
| SH-PW-76 | A4 | C4 | D10 | R1 | DI(minutos) | ✘ |
| SH-PW-77 | A5 | C5 | D10 | R1 | DI(horaApertura) | ✘ |
| SH-PW-78 | A6 | C6 | D10 | R1 | DI(horaCierre) | ✘ |
| SH-PW-79 | A7 | C7 | D10 | R1 | DI(minutos) | ✘ |
| SH-PW-80 | A1 | C8 | D10 | R1 | DI(orden) | ✘ |
| SH-PW-81 | A1 | C1 | D11 | R1 | OK | = SH-EU-05 |
| SH-PW-82 | A2 | C2 | D11 | R2 | DI(tramos) | ✘ |
| SH-PW-83 | A3 | C3 | D11 | R1 | DI(tramos) | ✘ |
| SH-PW-84 | A4 | C4 | D11 | R1 | DI(minutos) | ✘ |
| SH-PW-85 | A5 | C5 | D11 | R1 | DI(horaApertura) | ✘ |
| SH-PW-86 | A6 | C6 | D11 | R1 | DI(horaCierre) | ✘ |
| SH-PW-87 | A7 | C7 | D11 | R1 | DI(minutos) | ✘ |
| SH-PW-88 | A1 | C8 | D11 | R1 | DI(orden) | ✘ |
| SH-PW-89 | A1 | C1 | D12 | R1 | DI(duracion) | = SH-EU-16 |
| SH-PW-90 | A2 | C2 | D12 | R2 | DI(duracion) | ✘ |
| SH-PW-91 | A3 | C3 | D12 | R1 | DI(duracion) | ✘ |
| SH-PW-92 | A4 | C4 | D12 | R1 | DI(duracion) | ✘ |
| SH-PW-93 | A5 | C5 | D12 | R1 | DI(horaApertura) | ✘ |
| SH-PW-94 | A6 | C6 | D12 | R1 | DI(horaCierre) | ✘ |
| SH-PW-95 | A7 | C7 | D12 | R1 | DI(duracion) | ✘ |
| SH-PW-96 | A1 | C8 | D12 | R1 | DI(duracion) | ✘ |


### 7.2 SA y SM

SA: orden N (16 valores), S (3) y R (3); **49 casos** para **105 pares** (mínimo 48), frente a 144. SM: orden N (7), E (4), D (3) y S (3); **28 casos** para **103 pares** (mínimo 28), frente a 252.

| Id | N | S | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SA-PW-01 | N1 | S1 | R1 | OK | = SA-EU-01 |
| SA-PW-02 | N1 | S2 | R2 | ISE | ✘ |
| SA-PW-03 | N1 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-04 | N2 | S1 | R2 | ISE | ✘ |
| SA-PW-05 | N2 | S2 | R1 | OK | = SA-EU-02 |
| SA-PW-06 | N2 | S3 | R1 | DI(admiteSeguimiento) | ✘ |
| SA-PW-07 | N3 | S1 | R3 | ISE | ✘ |
| SA-PW-08 | N3 | S2 | R1 | OK | ✘ |
| SA-PW-09 | N3 | S3 | R2 | DI(admiteSeguimiento) | ✘ |
| SA-PW-10 | N4 | S1 | R1 | OK | = SA-EU-04 |
| SA-PW-11 | N4 | S2 | R3 | ISE | ✘ |
| SA-PW-12 | N4 | S3 | R2 | DI(admiteSeguimiento) | ✘ |
| SA-PW-13 | N5 | S1 | R1 | DI(longitud) | = SA-EU-07 |
| SA-PW-14 | N5 | S2 | R2 | DI(longitud) | ✘ |
| SA-PW-15 | N5 | S3 | R3 | DI(longitud) | ✘ |
| SA-PW-16 | N6 | S1 | R1 | DI(nombre) | = SA-EU-08 |
| SA-PW-17 | N6 | S2 | R2 | DI(nombre) | ✘ |
| SA-PW-18 | N6 | S3 | R3 | DI(nombre) | ✘ |
| SA-PW-19 | N7 | S1 | R1 | DI(nombre) | = SA-EU-09 |
| SA-PW-20 | N7 | S2 | R2 | DI(nombre) | ✘ |
| SA-PW-21 | N7 | S3 | R3 | DI(nombre) | ✘ |
| SA-PW-22 | N8 | S1 | R1 | DI(nombre) | = SA-EU-10 |
| SA-PW-23 | N8 | S2 | R2 | DI(nombre) | ✘ |
| SA-PW-24 | N8 | S3 | R3 | DI(nombre) | ✘ |
| SA-PW-25 | N9 | S1 | R1 | DI(nombre) | = SA-EU-11 |
| SA-PW-26 | N9 | S2 | R2 | DI(nombre) | ✘ |
| SA-PW-27 | N9 | S3 | R3 | DI(nombre) | ✘ |
| SA-PW-28 | N10 | S1 | R1 | DI(duplicado) | = SA-EU-13 |
| SA-PW-29 | N10 | S2 | R2 | ISE | ✘ |
| SA-PW-30 | N10 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-31 | N11 | S1 | R1 | DI(duplicado) | = SA-EU-14 |
| SA-PW-32 | N11 | S2 | R2 | ISE | ✘ |
| SA-PW-33 | N11 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-34 | N12 | S1 | R1 | DI(duplicado) | = SA-EU-15 |
| SA-PW-35 | N12 | S2 | R2 | ISE | ✘ |
| SA-PW-36 | N12 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-37 | N13 | S1 | R1 | DI(duplicado) ⚠ PX-1 | = SA-EU-16 |
| SA-PW-38 | N13 | S2 | R2 | ISE | ✘ |
| SA-PW-39 | N13 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-40 | N14 | S1 | R1 | OK | = SA-EU-05 |
| SA-PW-41 | N14 | S2 | R2 | ISE | ✘ |
| SA-PW-42 | N14 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-43 | N15 | S1 | R1 | OK | = SA-EU-06 |
| SA-PW-44 | N15 | S2 | R2 | ISE | ✘ |
| SA-PW-45 | N15 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-46 | N16 | S1 | R1 | OK | = SA-EU-19 |
| SA-PW-47 | N16 | S2 | R2 | ISE | ✘ |
| SA-PW-48 | N16 | S3 | R3 | DI(admiteSeguimiento) | ✘ |
| SA-PW-49 | N2 | S1 | R3 | ISE | ✘ |


| Id | N | D | S | E | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|
| SM-PW-01 | N1 | D1 | S1 | E1 | OK(true,true) | = SM-EU-01 |
| SM-PW-02 | N1 | D2 | S2 | E2 | DI(ultimo) | ✘ |
| SM-PW-03 | N1 | D3 | S3 | E3 | DI(disponible) | ✘ |
| SM-PW-04 | N1 | D1 | S2 | E4 | ISE | ✘ |
| SM-PW-05 | N2 | D2 | S3 | E1 | DI(admiteSeguimiento) | ✘ |
| SM-PW-06 | N2 | D1 | S1 | E2 | OK(true,true) | ✘ |
| SM-PW-07 | N2 | D1 | S2 | E3 | ISE | ✘ |
| SM-PW-08 | N2 | D3 | S1 | E4 | DI(disponible) | ✘ |
| SM-PW-09 | N3 | D3 | S2 | E1 | DI(disponible) | ✘ |
| SM-PW-10 | N3 | D1 | S3 | E2 | DI(admiteSeguimiento) | ✘ |
| SM-PW-11 | N3 | D2 | S1 | E3 | ISE | ✘ |
| SM-PW-12 | N3 | D2 | S3 | E4 | DI(admiteSeguimiento) | ✘ |
| SM-PW-13 | N4 | D1 | S1 | E1 | DI(nombre) | = SM-EU-05 |
| SM-PW-14 | N4 | D3 | S2 | E2 | DI(nombre) | ✘ |
| SM-PW-15 | N4 | D2 | S3 | E3 | DI(nombre) | ✘ |
| SM-PW-16 | N4 | D1 | S1 | E4 | DI(nombre) | ✘ |
| SM-PW-17 | N5 | D1 | S1 | E1 | DI(nombre) | = SM-EU-06 |
| SM-PW-18 | N5 | D2 | S2 | E2 | DI(nombre) | ✘ |
| SM-PW-19 | N5 | D3 | S3 | E3 | DI(nombre) | ✘ |
| SM-PW-20 | N5 | D1 | S1 | E4 | DI(nombre) | ✘ |
| SM-PW-21 | N6 | D1 | S1 | E1 | DI(nombre) | = SM-EU-07 |
| SM-PW-22 | N6 | D2 | S2 | E2 | DI(nombre) | ✘ |
| SM-PW-23 | N6 | D3 | S3 | E3 | DI(nombre) | ✘ |
| SM-PW-24 | N6 | D1 | S1 | E4 | DI(nombre) | ✘ |
| SM-PW-25 | N7 | D1 | S1 | E1 | OK(true,true) ⚠ PX-1 | = SM-EU-13 |
| SM-PW-26 | N7 | D2 | S2 | E2 | OK(false,false) ⚠ PX-1 | ✘ |
| SM-PW-27 | N7 | D3 | S3 | E3 | DI(disponible) | ✘ |
| SM-PW-28 | N7 | D1 | S1 | E4 | ISE ⚠ PX-1 | ✘ |


### 7.3 CH, CA, CM y VH

CH y CM: orden R (5), Q (3) y V (2); **15 casos** para **31 pares**. CA: orden V (5), R (5) y Q (3); **25 casos** para **55 pares**. VH: orden A (7), C (4) y D (2); **28 casos** para **50 pares**, frente a 56.

| Id | V | R | Q | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CH-PW-01 | V1 | R1 | Q1 | EXITO+RECARGA | = CH-EU-01 |
| CH-PW-02 | V2 | R1 | Q2 | INCOMPLETO | ✘ |
| CH-PW-03 | V1 | R1 | Q3 | EXITO+SIN_CONEXION | = CH-EU-03 |
| CH-PW-04 | V2 | R2 | Q1 | INCOMPLETO | ✘ |
| CH-PW-05 | V1 | R2 | Q2 | ERROR(servidor) | ✘ |
| CH-PW-06 | V2 | R2 | Q3 | INCOMPLETO | ✘ |
| CH-PW-07 | V1 | R3 | Q1 | SIN_CONEXION | = CH-EU-05 |
| CH-PW-08 | V2 | R3 | Q2 | INCOMPLETO | ✘ |
| CH-PW-09 | V1 | R3 | Q3 | SIN_CONEXION | ✘ |
| CH-PW-10 | V1 | R4 | Q1 | SIN_CONEXION | = CH-EU-06 |
| CH-PW-11 | V2 | R4 | Q2 | INCOMPLETO | ✘ |
| CH-PW-12 | V1 | R4 | Q3 | SIN_CONEXION | ✘ |
| CH-PW-13 | V1 | R5 | Q1 | IAE | = CH-EU-07 |
| CH-PW-14 | V2 | R5 | Q2 | INCOMPLETO | ✘ |
| CH-PW-15 | V1 | R5 | Q3 | IAE | ✘ |


| Id | V | R | Q | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CA-PW-01 | V1 | R1 | Q1 | EXITO+RECARGA | = CA-EU-01 |
| CA-PW-02 | V1 | R2 | Q2 | ERROR(servidor) | ✘ |
| CA-PW-03 | V1 | R3 | Q3 | SIN_CONEXION | ✘ |
| CA-PW-04 | V1 | R4 | Q1 | SIN_CONEXION | = CA-EU-08 |
| CA-PW-05 | V1 | R5 | Q1 | IAE | = CA-EU-09 |
| CA-PW-06 | V2 | R1 | Q2 | INCOMPLETO | ✘ |
| CA-PW-07 | V2 | R2 | Q1 | INCOMPLETO | ✘ |
| CA-PW-08 | V2 | R3 | Q1 | INCOMPLETO | ✘ |
| CA-PW-09 | V2 | R4 | Q3 | INCOMPLETO | ✘ |
| CA-PW-10 | V2 | R5 | Q2 | INCOMPLETO | ✘ |
| CA-PW-11 | V3 | R1 | Q3 | EXITO+SIN_CONEXION | ✘ |
| CA-PW-12 | V3 | R2 | Q1 | ERROR(servidor) | ✘ |
| CA-PW-13 | V3 | R3 | Q2 | SIN_CONEXION | ✘ |
| CA-PW-14 | V3 | R4 | Q2 | SIN_CONEXION | ✘ |
| CA-PW-15 | V3 | R5 | Q3 | IAE | ✘ |
| CA-PW-16 | V4 | R1 | Q1 | EXITO+RECARGA | = CA-EU-03 |
| CA-PW-17 | V4 | R2 | Q3 | ERROR(servidor) | ✘ |
| CA-PW-18 | V4 | R3 | Q2 | SIN_CONEXION | ✘ |
| CA-PW-19 | V4 | R4 | Q1 | SIN_CONEXION | ✘ |
| CA-PW-20 | V4 | R5 | Q1 | IAE | ✘ |
| CA-PW-21 | V5 | R1 | Q1 | NOMBRE_LARGO | = CA-EU-11 |
| CA-PW-22 | V5 | R2 | Q2 | NOMBRE_LARGO | ✘ |
| CA-PW-23 | V5 | R3 | Q3 | NOMBRE_LARGO | ✘ |
| CA-PW-24 | V5 | R4 | Q1 | NOMBRE_LARGO | ✘ |
| CA-PW-25 | V5 | R5 | Q1 | NOMBRE_LARGO | ✘ |


| Id | V | R | Q | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CM-PW-01 | V1 | R1 | Q1 | EXITO+RECARGA | = CM-EU-01 |
| CM-PW-02 | V2 | R1 | Q2 | SIN_SELECCION | ✘ |
| CM-PW-03 | V1 | R1 | Q3 | EXITO+SIN_CONEXION | = CM-EU-03 |
| CM-PW-04 | V2 | R2 | Q1 | SIN_SELECCION | ✘ |
| CM-PW-05 | V1 | R2 | Q2 | ERROR(servidor) | ✘ |
| CM-PW-06 | V2 | R2 | Q3 | SIN_SELECCION | ✘ |
| CM-PW-07 | V1 | R3 | Q1 | SIN_CONEXION | = CM-EU-05 |
| CM-PW-08 | V2 | R3 | Q2 | SIN_SELECCION | ✘ |
| CM-PW-09 | V1 | R3 | Q3 | SIN_CONEXION | ✘ |
| CM-PW-10 | V1 | R4 | Q1 | SIN_CONEXION | = CM-EU-06 |
| CM-PW-11 | V2 | R4 | Q2 | SIN_SELECCION | ✘ |
| CM-PW-12 | V1 | R4 | Q3 | SIN_CONEXION | ✘ |
| CM-PW-13 | V1 | R5 | Q1 | IAE | = CM-EU-07 |
| CM-PW-14 | V2 | R5 | Q2 | SIN_SELECCION | ✘ |
| CM-PW-15 | V1 | R5 | Q3 | IAE | ✘ |


| Id | A | C | D | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| VH-PW-01 | A1 | C1 | D1 | DATOS | = VH-EU-01 |
| VH-PW-02 | A1 | C2 | D2 | NULO | ✘ |
| VH-PW-03 | A1 | C3 | D1 | NULO | = VH-EU-09 |
| VH-PW-04 | A1 | C4 | D1 | DATOS | ✘ |
| VH-PW-05 | A2 | C1 | D2 | NULO | ✘ |
| VH-PW-06 | A2 | C2 | D1 | NULO | ✘ |
| VH-PW-07 | A2 | C3 | D2 | NULO | ✘ |
| VH-PW-08 | A2 | C4 | D2 | NULO | ✘ |
| VH-PW-09 | A3 | C1 | D1 | NULO | = VH-EU-04 |
| VH-PW-10 | A3 | C2 | D2 | NULO | ✘ |
| VH-PW-11 | A3 | C3 | D1 | NULO | ✘ |
| VH-PW-12 | A3 | C4 | D1 | NULO | ✘ |
| VH-PW-13 | A4 | C1 | D1 | NULO | = VH-EU-05 |
| VH-PW-14 | A4 | C2 | D2 | NULO | ✘ |
| VH-PW-15 | A4 | C3 | D1 | NULO | ✘ |
| VH-PW-16 | A4 | C4 | D1 | NULO | ✘ |
| VH-PW-17 | A5 | C1 | D1 | NULO | = VH-EU-06 |
| VH-PW-18 | A5 | C2 | D2 | NULO | ✘ |
| VH-PW-19 | A5 | C3 | D1 | NULO | ✘ |
| VH-PW-20 | A5 | C4 | D1 | NULO | ✘ |
| VH-PW-21 | A6 | C1 | D1 | NULO | = VH-EU-07 |
| VH-PW-22 | A6 | C2 | D2 | NULO | ✘ |
| VH-PW-23 | A6 | C3 | D1 | NULO | ✘ |
| VH-PW-24 | A6 | C4 | D1 | NULO | ✘ |
| VH-PW-25 | A7 | C1 | D1 | DATOS | = VH-EU-03 |
| VH-PW-26 | A7 | C2 | D2 | NULO | ✘ |
| VH-PW-27 | A7 | C3 | D1 | NULO | ✘ |
| VH-PW-28 | A7 | C4 | D1 | DATOS | ✘ |


### 7.4 Comprobación con PICT

Hay un modelo por unidad con más de dos variables: `CdU33-SH.pict.txt`, `CdU33-SA.pict.txt`, `CdU33-SM.pict.txt`, `CdU33-CH.pict.txt`, `CdU33-CA.pict.txt`, `CdU33-CM.pict.txt` y `CdU33-VH.pict.txt`, cada uno con su semilla (`CdU33-SH.semilla.txt`, etc.). `pict CdU33-SH.pict.txt /e:CdU33-SH.semilla.txt` parte de los casos de la tabla; si cubren todos los pares, PICT no añade ninguno. **Pendiente:** como en los casos de uso anteriores, PICT no está instalado en el equipo del diseño y la cobertura la ha comprobado solo el programa auxiliar.

### 7.5 Unidades con dos variables

**CR · `restablecerHorario` del cliente.**

| Id | R | Q | Resultado esperado | Test actual |
|---|---|---|---|---|
| CR-PW-01 | R1 | Q1 | EXITO+RECARGA | ✘ |
| CR-PW-02 | R1 | Q2 | EXITO+SIN_CONEXION | ✘ |
| CR-PW-03 | R1 | Q3 | EXITO+SIN_CONEXION | ✘ |
| CR-PW-04 | R2 | Q1 | ERROR(servidor) | ✘ |
| CR-PW-05 | R2 | Q2 | ERROR(servidor) | ✘ |
| CR-PW-06 | R2 | Q3 | ERROR(servidor) | ✘ |
| CR-PW-07 | R3 | Q1 | SIN_CONEXION | ✘ |
| CR-PW-08 | R3 | Q2 | SIN_CONEXION | ✘ |
| CR-PW-09 | R3 | Q3 | SIN_CONEXION | ✘ |
| CR-PW-10 | R4 | Q1 | SIN_CONEXION | ✘ |
| CR-PW-11 | R4 | Q2 | SIN_CONEXION | ✘ |
| CR-PW-12 | R4 | Q3 | SIN_CONEXION | ✘ |
| CR-PW-13 | R5 | Q1 | IAE | ✘ |
| CR-PW-14 | R5 | Q2 | IAE | ✘ |
| CR-PW-15 | R5 | Q3 | IAE | ✘ |


**HM · `modificarTipoPrueba` del cliente HTTP.** Oráculo: `PUT` a la ruta de Y con el cuerpo de 4.9 y el resultado leído; con Y4, `NullPointerException` sin enviar nada.

| Id | Y | L | Resultado esperado | Test actual |
|---|---|---|---|---|
| HM-PW-01 | Y1 | L1 | RES(200) | ✘ |
| HM-PW-02 | Y1 | L2 | RES(400) | ✘ |
| HM-PW-03 | Y1 | L3 | RES(404) | ✘ |
| HM-PW-04 | Y1 | L4 | RES(500) | ✘ |
| HM-PW-05 | Y1 | L5 | EC | ✘ |
| HM-PW-06 | Y1 | L6 | EC | ✘ |
| HM-PW-07 | Y1 | L7 | EC+INT | ✘ |
| HM-PW-08 | Y2 | L1 | RES(200) | ✘ |
| HM-PW-09 | Y2 | L2 | RES(400) | ✘ |
| HM-PW-10 | Y2 | L3 | RES(404) | ✘ |
| HM-PW-11 | Y2 | L4 | RES(500) | ✘ |
| HM-PW-12 | Y2 | L5 | EC | ✘ |
| HM-PW-13 | Y2 | L6 | EC | ✘ |
| HM-PW-14 | Y2 | L7 | EC+INT | ✘ |
| HM-PW-15 | Y3 | L1 | RES(200) | ✘ |
| HM-PW-16 | Y3 | L2 | RES(400) | ✘ |
| HM-PW-17 | Y3 | L3 | RES(404) | ✘ |
| HM-PW-18 | Y3 | L4 | RES(500) | ✘ |
| HM-PW-19 | Y3 | L5 | EC | ✘ |
| HM-PW-20 | Y3 | L6 | EC | ✘ |
| HM-PW-21 | Y3 | L7 | EC+INT | ✘ |
| HM-PW-22 | Y4 | L1 | NPE | ✘ |
| HM-PW-23 | Y4 | L2 | NPE | ✘ |
| HM-PW-24 | Y4 | L3 | NPE | ✘ |
| HM-PW-25 | Y4 | L4 | NPE | ✘ |
| HM-PW-26 | Y4 | L5 | NPE | ✘ |
| HM-PW-27 | Y4 | L6 | NPE | ✘ |
| HM-PW-28 | Y4 | L7 | NPE | ✘ |


**HU · constructores.**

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


**VN · `obtenerNuevoTipo`.** `DATOS(s)` es (`Densitometría`, s, null).

| Id | N | S | Resultado esperado | Test actual |
|---|---|---|---|---|
| VN-PW-01 | N1 | S1 | DATOS(true) | ✘ |
| VN-PW-02 | N1 | S2 | DATOS(false) | ✘ |
| VN-PW-03 | N2 | S1 | DATOS(true) | ✘ |
| VN-PW-04 | N2 | S2 | DATOS(false) | ✘ |
| VN-PW-05 | N3 | S1 | NULO | ✘ |
| VN-PW-06 | N3 | S2 | NULO | ✘ |
| VN-PW-07 | N4 | S1 | NULO | ✘ |
| VN-PW-08 | N4 | S2 | NULO | ✘ |


**CC · constructor del controlador del cliente.**

| Id | vista | cliente | Resultado esperado | Test actual |
|---|---|---|---|---|
| CC-PW-01 | V | V | objeto creado | ✘ |
| CC-PW-02 | V | N | `NullPointerException` | ✘ |
| CC-PW-03 | N | V | `NullPointerException` | ✘ |
| CC-PW-04 | N | N | `NullPointerException` | ✘ |

---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números son los del apartado 1.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-DC-01 | d1 a d7 false | A1 C1 D1 R1 | OK | = SH-EU-01 |
| SH-DC-02 | d1 true | A5 C1 D1 R1 | DI(horaApertura) | = SH-EU-08 |
| SH-DC-03 | d2 true | A1 C6 D1 R1 | DI(horaCierre) | = SH-EU-09 |
| SH-DC-04 | d3 true | A1 C1 D9 R1 | DI(duracionMinutos) | = SH-EU-10 |
| SH-DC-05 | d4 true | A1 C1 D2 R1 | DI(duracion) | = SH-EU-11 |
| SH-DC-06 | d5 true | A4 C1 D1 R1 | DI(minutos) | = SH-EU-17 |
| SH-DC-07 | d6 true | A6 C1 D1 R1 | DI(orden) | = SH-EU-19 |
| SH-DC-08 | d7 true | A3 C1 D1 R1 | DI(tramos) | = SH-EU-23 |
| SG-DC-01 | d0 true (sin horario) | — | POR_DEFECTO | = SG-EU-01 |
| SG-DC-02 | d0 false | horario guardado | el guardado | = SG-EU-02 |
| SA-DC-01 | d8 a d11 false | N1 S1 R1 | OK | = SA-EU-01 |
| SA-DC-02 | d8 true | N6 S1 R1 | DI(nombre) | = SA-EU-08 |
| SA-DC-03 | d9 true | N5 S1 R1 | DI(longitud) | = SA-EU-07 |
| SA-DC-04 | d10 true | N1 S3 R1 | DI(admiteSeguimiento) | = SA-EU-12 |
| SA-DC-05 | d11 true | N10 S1 R1 | DI(duplicado) | = SA-EU-13 |
| SM-DC-01 | d8, d12 a d15 false | N1 D1 S1 E1 | OK(true,true) | = SM-EU-01 |
| SM-DC-02 | d12 true | N1 D3 S1 E1 | DI(disponible) | = SM-EU-08 |
| SM-DC-03 | d13 true | N1 D1 S3 E1 | DI(admiteSeguimiento) | = SM-EU-09 |
| SM-DC-04 | d14 true | N3 D1 S1 E1 | TNE | = SM-EU-04 |
| SM-DC-05 | d15 true | N1 D2 S1 E2 | DI(ultimo) | = SM-EU-10 |
| MR-DC-01 | sustituye (mismo nombre) / añade | TAC / Densitometría | en su sitio / al final | = MR-EU-05 y MR-EU-04 |
| QR-DC-01 | dq1 true / false | sin fila / con fila | vacío / el horario | = QR-EU-01 y QR-EU-02 |
| QR-DC-02 | dq2 true / false | sin filas / con filas | por defecto / las filas | = QR-EU-06 y QR-EU-05 |
| AT-DC-01 | da true / false | `Ecografía` / null | true / false | = AT-EU-01 y AT-EU-06 |
| AT-DC-02 | db true / false | `Ecografía` / `radiografía` | true / false | = AT-EU-01 y AT-EU-02 |
| MO-DC-01 | `normalizar`: null / no null | null / `␣TAC␣` | null / `tac` | = MO-EU-05 y MO-EU-06 |
| MO-DC-02 | `tiposDisponibles`: filtra / no | TAC desactivado / por defecto | 4 / 5 | = MO-EU-10 y MO-EU-09 |
| CL-DC-01 | e7 true / e8 true / e8 false | C4 / C1 / C2 | SIN_CONEXION / MOSTRAR / VACIA+ERROR | = CL-EU-04, 01 y 02 |
| CH-DC-01 | e1 true / false | V2 / V1 | INCOMPLETO / EXITO+RECARGA | = CH-EU-08 y CH-EU-01 |
| CH-DC-02 | e5 true / e6 true | R4 / R2 | SIN_CONEXION / ERROR(servidor) | = CH-EU-06 y CH-EU-04 |
| CA-DC-01 | e2 true / e3 true / e3 false | V2 / V5 / V4 | INCOMPLETO / NOMBRE_LARGO / EXITO+RECARGA | = CA-EU-10, 11 y 03 |
| CM-DC-01 | e4 true / false | V2 / V1 | SIN_SELECCION / EXITO+RECARGA | = CM-EU-08 y CM-EU-01 |
| HG-DC-01 | h1 true / false | L3 / L1 | EC / RES(200) | = HG-EU-03 y HG-EU-01 |
| VH-DC-01 | v2 true / false | A3 C1 D1 / A1 C1 D1 | NULO / DATOS | = VH-EU-04 y VH-EU-01 |
| VN-DC-01 | v3 true / false | N3 S1 / N1 S1 | NULO / DATOS(true) | = VN-PW-05 y VN-PW-01 |
| VC-DC-01 | v4 true / false | sin selección / TAC | null / datos | = VC-EU-01 y VC-EU-02 |
| VC-DC-02 | v5 true / false | Radiografía / sin selección | casillas cambian / no cambian | = VC-EU-03 y VC-EU-04 |
| VP-DC-01 | v1 true / false | null / horario | vacíos / valores | = VP-EU-02 y VP-EU-01 |

Las demás unidades (SK, KQ a KK, CR, CC, HH, HR, HA, HM, HU, VB y UC) no tienen `if` propios o sus decisiones ya están arriba (`cambiar` del cliente se cubre con CH; `leer` del cliente HTTP con HG).

---

## 9. MC/DC

Para `n` condiciones bastan `n + 1` casos. En cortocircuito, las condiciones que no se evalúan se marcan «–».

### 9.1 SH · d5, `!minutoExacto(apertura) || !minutoExacto(cierre)`

| Id | Fila (A apertura con segundos, B cierre con segundos) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-MC-01 | (true, –): domina A | A4 C1 D1 R1 | DI(minutos) | = SH-EU-17 |
| SH-MC-02 | (false, true): domina B | A1 C7 D1 R1 | DI(minutos) | = SH-EU-18 |
| SH-MC-03 | (false, false) | A1 C1 D1 R1 | OK | = SH-EU-01 |

### 9.2 SH · `minutoExacto(h)`, `h.segundo == 0 && h.nano == 0`

| Id | Fila (A sin segundos, B sin nanosegundos) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-MC-04 | (false, –): domina A | apertura 08:00:30 | DI(minutos) | = SH-EU-17 |
| SH-MC-05 | (true, false): domina B | apertura 08:00:00.5 | DI(minutos) | ✘ |
| SH-MC-06 | (true, true) | apertura 08:00 | OK | = SH-EU-01 |

### 9.3 SH · d7, `apertura.minuto % d != 0 || cierre.minuto % d != 0`

| Id | Fila (A apertura fuera de tramo, B cierre fuera de tramo) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SH-MC-07 | (true, –): domina A | A3 C1 D1 R1 | DI(tramos) | = SH-EU-23 |
| SH-MC-08 | (false, true): domina B | A1 C3 D1 R1 | DI(tramos) | = SH-EU-24 |
| SH-MC-09 | (false, false) | A1 C1 D1 R1 | OK | = SH-EU-01 |

### 9.4 SA · d8, `nombre == null || nombre.trim().isBlank()`

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SA-MC-01 | (true, –) | N6 S1 R1 | DI(nombre) | = SA-EU-08 |
| SA-MC-02 | (false, true) | N8 S1 R1 | DI(nombre) | = SA-EU-10 |
| SA-MC-03 | (false, false) | N1 S1 R1 | OK | = SA-EU-01 |

### 9.5 SM · d15, `!disponible && !hayOtroDisponible`

| Id | Fila (A se desactiva, B no queda otro) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SM-MC-01 | (false, –): domina A | N1 D1 S2 E2 | OK(true,false) | = SM-EU-03 |
| SM-MC-02 | (true, false): domina B | N2 D2 S2 E1 | OK(false,false) | = SM-EU-02 |
| SM-MC-03 | (true, true) | N1 D2 S1 E2 | DI(ultimo) | = SM-EU-10 |

### 9.6 AT · da, `t != null && algún (disponible && seLlama(t))`

| Id | Fila (A no null, B lo encuentra disponible) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| AT-MC-01 | (false, –) | null | false | = AT-EU-06 |
| AT-MC-02 | (true, false) | `TAC` desactivado | false | = AT-EU-04 |
| AT-MC-03 | (true, true) | `Ecografía` | true | = AT-EU-01 |

### 9.7 VH · v2, `apertura == null || cierre == null || duracion == null`

| Id | Fila (A, B, C) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VH-MC-01 | (true, –, –) | A3 C1 D1 | NULO | = VH-EU-04 |
| VH-MC-02 | (false, true, –) | A1 C2 D1 | NULO | = VH-EU-08 |
| VH-MC-03 | (false, false, true) | A1 C1 D2 | NULO | = VH-EU-10 |
| VH-MC-04 | (false, false, false) | A1 C1 D1 | DATOS | = VH-EU-01 |

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|
| SH | 25 | 96 | 8 | 9 (3 decisiones) |
| SA / SM | 19 / 13 | 49 / 28 | 5 / 5 | 3 / 3 |
| SG / SK / MR / QR / AT / MO / UC | 6 / 2 / 8 / 14 / 8 / 10 / 13 | — | 2 / — / 1 / 2 / 2 / 2 / — | — / — / — / — / 3 / — / — |
| KQ / KH / KR / KA / KM / KK | 2 / 3 / 2 / 3 / 5 / 2 | — | — | — |
| CL / CH / CR / CA / CM / CC | 5 / 8 / 7 / 11 / 8 / 3 | — / 15 / 15 / 25 / 15 / 4 | 1 / 2 / — / 1 / 1 / — | — |
| HG / HH / HR / HA / HM / HU | 7 / 7 / 7 / 7 / 10 / 7 | — / — / — / — / 28 / 12 | 1 / — / — / — / — / — | — |
| VH / VN / VC / VP / VB | 10 / 5 / 4 / 3 / 4 | 28 / 8 / — / — / — | 1 / 1 / 2 / 1 / — | 4 / — / — / — / — |
| **Total** | **248** | **323** | **38** | **22** |

En las unidades de dos variables, los casos each use son un subconjunto de los pairwise. El documento tiene **599 identificadores** de casos T.4 (sin contar los 15 de integración, RT):

| Situación | Casos |
|---|---|
| = Repiten las entradas de otro caso | 107 |
| ✘ Sin cubrir | 492 |
| **Por implementar (✘)** | **492** |

Hay 6 filas marcadas con ⚠ sin contar las repetidas.

### Qué cobertura se alcanza

- **Each use** y **pairwise:** todos los valores y todos los pares, con los inválidos solos en each use.
- **Decisiones:** las del apartado 1 dan true y false.
- **MC/DC:** las decisiones compuestas, con `n + 1` casos.
- **Uso del valor configurado:** UC comprueba que el CdU12, el CdU13, el CdU26 y el CdU28 leen el valor cambiado en cada operación y vuelven al por defecto tras restablecer.

### Cómo ha influido la implementación

- **Valores por defecto iguales a los de antes.** Los tests del CdU12, el CdU13, el CdU26 y el CdU28 no cambian (fase 1). Lo nuevo se prueba en UC con una configuración real.
- **Validación del horario pensada para el CdU28.** La duración tiene que dividir la hora porque el CdU28 comprueba los tramos con `minuto % duración`; por eso 45 (que está entre 10 y 60) es inválido.
- **Dos almacenes con distinta idea de «mismo nombre».** El servicio compara en memoria (sin mayúsculas ni espacios, pero con tildes) y MySQL compara con su intercalación (tampoco distingue tildes): de ahí PX-1.
- **Lectura en cada operación.** Los servicios no guardan el horario: lo leen al empezar cada operación (SU-3), así que un cambio vale desde la siguiente.

---

## 11. Suposiciones del equipo

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SU-1 | Paquete | `configuracion` en los dos módulos | D-026 | Acordada |
| SU-2 | Alcance de RF-24 | Horario de citación y catálogo de tipos de prueba; protocolos, políticas de citación y prioridades fuera | D-026 | Acordada |
| SU-3 | Si los cambios son retroactivos | No: las citas y agendas existentes no se tocan; se aplican a lo que se reprograme o configure después | D-026 | Acordada |
| SU-4 | Duraciones admitidas | 10, 15, 20, 30 y 60 minutos | Dividen la hora, que es como el CdU28 reparte las agendas | Acordada |
| SU-5 | Duración de las citas que ya existen | La configurada, para todas: el modelo supone que todas duran lo mismo | D-026 | Acordada |
| SU-6 | Desactivar tipos | No se puede desactivar el último disponible; desactivar no afecta a las solicitudes existentes | D-026 | Acordada |
| SU-7 | Historial de cambios | No se guarda | D-026 | Acordada |
| SU-8 | El CdU25 y el horario | El CdU25 sigue sin comprobarlo | Fuera del alcance | Acordada |
| SU-9 | Permisos | Sin comprobación de rol; `TODO(permisos)` | Como en los demás casos de uso | Acordada |
| SU-10 | Código del alta | 200, no 201 | Para seguir la lista de códigos acordada | Acordada |
| SU-11 | Cómo se busca el tipo de la URL | Recortado y sin distinguir mayúsculas (`␣tac␣` es TAC) | Como el duplicado del alta | Acordada |
| SU-12 | Espacios internos | `Resonancia␣␣magnética` y `Resonancia magnética` son tipos distintos | Solo se recortan los extremos | Acordada |
| SU-13 | Cómo compara cada caso de uso el tipo | El CdU12, el nombre exacto recortado; el CdU13, sin mayúsculas (como antes del CdU33) | No cambiar el comportamiento de los dos | Acordada |
| SU-14 | Cliente HTTP con el nombre null | `NullPointerException` sin enviar nada | Precondición: el controlador solo envía el tipo seleccionado | Acordada |
| SU-15 | Qué se muestra si el cambio sale bien y la recarga falla | El éxito y después el error de conexión | Como en el CdU26 y el CdU30 | Acordada |
| SU-16 | Medianoche | 00:00 vale como apertura y no como cierre: el horario no puede cruzar la medianoche | Un horario es un tramo de un mismo día | Acordada |
| SU-17 | Orden de validación del horario | Presencia, duración, segundos, orden y tramos | Para que el oráculo de pairwise sea exacto | Acordada |

---

## Anexo A. Posibles fallos

Los tres se encontraron leyendo el código al diseñar la conjetura de errores. PX-1 y PX-2 se han corregido; PX-3 se ha **descartado** porque la ejecución demostró que no es un fallo. Los resultados están en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | `TipoPrueba.normalizar` no quita las tildes: `Ecografia` no es un duplicado de `Ecografía` en el servicio. En memoria se crearía un tipo nuevo; en MySQL la clave primaria no distingue tildes, así que el `ON DUPLICATE KEY UPDATE` **modificaría sin avisar** la fila de Ecografía. Lo mismo pasa al buscar el tipo de la URL (`Ecografia` da 404) y en el catálogo del CdU13 | Dos nombres que solo difieren en tildes son el mismo tipo: el alta se rechaza como duplicado, y modificar o consultar `Ecografia` actúa sobre Ecografía | Las dos implementaciones del repositorio deben comportarse igual, y un alta no puede cambiar otro tipo sin avisar | SA-EU-16, SM-EU-13, los SM-PW marcados, AT-EU-07, MO-EU-08 y RT-13. La parte MySQL no tiene caso unitario |
| PX-2 | `ParametrosRepositorioMySql.buscarTiposPrueba` devuelve el catálogo por defecto si la tabla está vacía (por ejemplo, si no se ejecutó el `INSERT IGNORE` de `schema.sql`). Al dar de alta el primer tipo, la tabla deja de estar vacía y **los 5 tipos por defecto desaparecen** del catálogo | El catálogo es siempre el que se ve: si estaba vacío, al guardar el primer tipo se guardan también los por defecto | Lo que el administrador ve antes del alta (los 5 tipos) tiene que seguir ahí después | Sin caso unitario en el diseño (depende de lo que guarda la base de datos). Al corregirlo se añadió QR-EU-15, con dobles de JDBC (anexo C) |
| PX-3 (**descartado**) | Se sospechaba que un nombre con `/` (`A/B`) se podía dar de alta pero no modificar, porque el servidor web rechazaría `%2F` en `PUT /parametros/tipos-prueba/A%2FB` | — | **No es un fallo.** En la fase 3, `RutasConfiguracionTest` demostró que Jetty acepta la barra codificada y que Javalin la descodifica en el parámetro de la ruta (`A/B`): el tipo se modifica bien (200). Por eso no se añade ninguna regla sobre «/» | SA-EU-19 (= SA-PW-46) y RT-14, que pasan a tener resultado `OK` y pierden la ⚠ |

## Anexo B. Implementación (fase 3)

- Todos los casos son ✘ y se implementan en clases nuevas terminadas en `CdU33Test`, en el mismo paquete que la clase probada; no se cambia ningún test de otros casos de uso. Los «= ID» se implementan una vez y el caso que los implementa lo indica en su nombre.
- `@Nested` `EachUse` y `Pairwise`; los ⚠ en métodos aparte (`posibleFalloPx1...`); `@DisplayName` con el id.
- Pairwise de SH, SA, SM, CH, CA, CM y VH con `@CsvFileSource`: en `servidor/src/test/resources/cdu33/` `sh-pairwise.csv` (90), `sa-pairwise.csv` (34), `sm-pairwise.csv` (21) y `sm-pairwise-px1.csv` (2); en `cliente/src/test/resources/cdu33/` `ch-pairwise.csv` (10), `ca-pairwise.csv` (20), `cm-pairwise.csv` (10) y `vh-pairwise.csv` (21). El resto con `@CsvSource`.
- **Tabla de clases de test:**

| Clase de test | Módulo | Unidades |
|---|---|---|
| `ServicioConfiguracionImplCdU33Test` | servidor | SH, SA, SM, SG, SK |
| `ParametrosRepositorioEnMemoriaCdU33Test` | servidor | MR |
| `ParametrosRepositorioMySqlCdU33Test` | servidor | QR |
| `CatalogoTiposPruebaConfigurableCdU33Test` | servidor | AT |
| `ParametrosSistemaCdU33Test` | servidor | MO |
| `ParametrosConfiguradosCdU33Test` | servidor | UC |
| `ControladorConfiguracionCdU33Test` | servidor | KQ, KH, KR, KA, KM, KK |
| `RutasConfiguracionTest` | servidor | RT (integración) |
| `ControladorConfigurarParametrosImplCdU33Test` | cliente | CL, CH, CR, CA, CM, CC |
| `ClienteConfiguracionHttpCdU33Test` | cliente | HG, HH, HR, HA, HM, HU |
| `VentanaConfigurarParametrosCdU33Test` | cliente | VH, VN, VC, VP, VB |

- Auxiliares: `CasoConfiguracion` (traduce los códigos de 4.1 a 4.3 y tiene los repositorios que fallan) y un `HttpClientFalso` en el paquete `configuracion` del cliente, copia del de `solicitud` que acepta también `DELETE`.

### JaCoCo en rutas con caracteres no ASCII

Como en los casos de uso anteriores, la cobertura se mide en una copia del proyecto en una ruta sin `º`.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Con el código tal como quedó en la fase 1, `mvn test -fae` ejecuta los dos módulos:

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 3.709 (3.410 anteriores y 299 nuevos) | 3.683 | 9 (7 fallos y 2 errores) | 17 (anteriores, de otros casos de uso) |
| cliente | 2.762 (2.553 anteriores y 209 nuevos) | 2.762 | 0 | 0 |
| **Total** | **6.471** (5.963 anteriores y **508** nuevos) | **6.445** | **9** | **17** |

Los 508 tests nuevos implementan los casos ✘ y los 15 casos de integración RT (RT-14 iba en dos tests). Los 9 que fallan son exactamente casos ⚠. No falla ningún otro caso ni ningún test anterior del proyecto:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-1 | 7: SA-EU-16 (= SA-PW-37), SM-EU-13 (= SM-PW-25), SM-PW-26, SM-PW-28, AT-EU-07, MO-EU-08 y RT-13 | Daba de alta «Ecografia» como un tipo nuevo (200); al modificar «Ecografia» lanzaba `TipoPruebaNoEncontradoException` en lugar de modificar Ecografía (o del ISE del guardado, en SM-PW-28); el catálogo del CdU13 y `seLlama` no reconocían el nombre sin tilde |
| PX-3 | 2: SA-EU-19 (= SA-PW-46) y RT-14 | Daba de alta «A/B» (200). El resultado esperado era 400, pero ver «PX-3 descartado» |

### Correcciones de los oráculos (no del código)

- **Formato de las horas en el JSON.** El diseño escribía las horas como `"08:00"`, pero Jackson (`JavaTimeModule`, formato ISO) las escribe con segundos: `"08:00:00"`. No es un fallo: el servidor y el cliente leen los dos formatos. En la primera ejecución de la fase 3 fallaron por esto RT-01, RT-02 y RT-05, y se corrigieron antes de dar los resultados de arriba: ahora comparan la hora leída (`LocalTime.parse`), no el texto. Por lo mismo, el cuerpo que envía HH (apartado 4.9) es `{"horaApertura":"09:00:00","horaCierre":"14:00:00","duracionMinutos":60}`; `ClienteConfiguracionHttpCdU33Test` compara los cuerpos como JSON con ese formato, y la respuesta de HG-EU-01 lleva una hora de cada forma.
- **PX-3 descartado.** El diseño suponía que Jetty rechazaría `%2F` en `PUT /parametros/tipos-prueba/A%2FB`. En la fase 3, `RutasConfiguracionTest` demostró lo contrario: Jetty acepta la barra codificada y Javalin la descodifica en el parámetro de la ruta, así que el tipo `A/B` se modifica bien (200). No es un fallo y no se añade ninguna regla sobre «/». SA-EU-19 (= SA-PW-46) y RT-14 pasan a tener resultado `OK` y pierden la ⚠; RT-14 hace ahora el alta y la modificación en un solo test. El código no cambia.

### Fallos corregidos

Las entradas de los tests no se han cambiado; de los oráculos, solo los dos puntos anteriores.

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PX-1 | Las dos implementaciones del repositorio se comportaban distinto (MySQL no distingue tildes en la clave), y en MySQL un alta podía modificar otro tipo sin avisar | `TipoPrueba.normalizar` recorta, descompone el nombre con `java.text.Normalizer` (NFD), quita las marcas diacríticas (`\p{M}`) y pasa a minúsculas. Como el servicio y el adaptador del CdU13 comparan con `seLlama`, «Ecografia» es el mismo tipo que «Ecografía» en el alta, en la modificación y en el catálogo del CdU13. El CdU12 sigue comparando el nombre exacto (SU-13) | SA-EU-16, SM-EU-13, SM-PW-26, SM-PW-28, AT-EU-07, MO-EU-08 y RT-13 |
| PX-2 | Lo que el administrador ve antes del primer alta (los 5 tipos por defecto) desaparecía después | `ParametrosRepositorioMySql.guardarTipoPrueba` cuenta las filas de `tipo_prueba` (`SELECT COUNT(*)`) y, si no hay ninguna, guarda antes los tipos de `TipoPrueba.POR_DEFECTO`, en su orden, con la misma sentencia (`ON DUPLICATE KEY UPDATE`). Si el tipo que se guarda es uno de ellos, se actualiza en su sitio | QR-EU-15 (caso nuevo) |

### Fallos sin corregir: tests desactivados

Ninguno. El CdU33 no tiene ningún test con `@Disabled`.

### Qué cambia la corrección en el diseño

Los apartados 1 a 10 describen el código anterior a las correcciones (salvo el resultado de SA-EU-19 y RT-14, que cambia por PX-3). Lo que cambia es esto:

**MO y todas las comparaciones de nombres (PX-1).** En 1.1, `normalizar` pasa a ser:

```
normalizar(nombre): si es null -> null; si no -> minúsculas(sin marcas diacríticas(NFD(recortar(nombre))))
```

No hay decisiones nuevas: MO-EU-08, AT-EU-07, SA-EU-16 y SM-EU-13 ya cubrían el caso.

**QR (PX-2).** En 1.2, `MySql.guardarTipoPrueba` pasa a ser:

```
MySql.guardarTipoPrueba -> dq3: si SELECT COUNT(*) FROM tipo_prueba da una fila && esa fila vale 0
                               -> guardar cada tipo de TipoPrueba.POR_DEFECTO, en orden
                           guardar el tipo (INSERT ... ON DUPLICATE KEY UPDATE)
```

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| QR-EU-15 = QR-DC-03 (true) = QR-MC-03 | PX-2: primer tipo con la tabla vacía | `COUNT(*)` = 0; Densitometría | se guardan los 5 tipos por defecto, en orden, y después Densitometría (6 `executeUpdate`) | ✔ `ParametrosRepositorioMySqlCdU33Test.primerTipoConTablaVacia` |
| QR-DC-03 (false) = QR-MC-02 | Tabla con tipos | `COUNT(*)` = 5 | solo se guarda Densitometría | ✔ `ParametrosRepositorioMySqlCdU33Test.tablaConTipos` |

MC/DC de dq3, `fila.next() && fila.getInt(1) == 0` (A hay fila, B vale 0):

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| QR-MC-01 | (false, –): domina A | ninguna fila | solo se guarda el tipo | = QR-EU-07 |
| QR-MC-02 | (true, false): domina B | `COUNT(*)` = 5 | solo se guarda el tipo | = QR-DC-03 (false) |
| QR-MC-03 | (true, true) | `COUNT(*)` = 0 | se guardan los por defecto y el tipo | = QR-EU-15 |

Con esto, el diseño suma 1 caso each use (QR-EU-15) y un test de decisiones (QR-DC-03 false); los casos de MC/DC repiten entradas.

### Surefire (segunda ejecución)

`mvn verify` en la carpeta del proyecto termina en **BUILD SUCCESS**, sin ignorar fallos de test.

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 3.710 (3.410 anteriores y 300 nuevos) | 3.693 | 0 | 17 (anteriores) |
| cliente | 2.762 (2.553 anteriores y 209 nuevos) | 2.762 | 0 | 0 |
| **Total** | **6.472** (5.963 anteriores y **509** nuevos) | **6.455** | **0** | **17** |

Los 509 nuevos son los 508 de la primera ejecución, más los 2 de PX-2 y menos 1 de RT-14, que ahora es un solo test.

| Clase nueva | Primera ejecución | Fallan | Ejecución final | Fallan |
|---|---|---|---|---|
| `ServicioConfiguracionImplCdU33Test` | 213 | 5 (4 de PX-1 y 1 de PX-3) | 213 | 0 |
| `ParametrosRepositorioEnMemoriaCdU33Test` | 8 | 0 | 8 | 0 |
| `ParametrosRepositorioMySqlCdU33Test` | 14 | 0 | 16 | 0 |
| `CatalogoTiposPruebaConfigurableCdU33Test` | 8 | 1 (PX-1) | 8 | 0 |
| `ParametrosSistemaCdU33Test` | 10 | 1 (PX-1) | 10 | 0 |
| `ParametrosConfiguradosCdU33Test` | 13 | 0 | 13 | 0 |
| `ControladorConfiguracionCdU33Test` | 17 | 0 | 17 | 0 |
| `RutasConfiguracionTest` (integración) | 16 | 2 (PX-1 y PX-3) | 15 | 0 |
| `ControladorConfigurarParametrosImplCdU33Test` | 91 | 0 | 91 | 0 |
| `ClienteConfiguracionHttpCdU33Test` | 68 | 0 | 68 | 0 |
| `VentanaConfigurarParametrosCdU33Test` | 50 | 0 | 50 | 0 |
| **Total** | **508** | **9** | **509** | **0** |

### JaCoCo (segunda ejecución, copia sin `º`)

Cobertura que dan **solo los tests del CdU33** (`-Dtest='*CdU33Test,RutasConfiguracionTest'`).

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioConfiguracionImpl` (crítica) | 52/52 (100 %) | 44/44 (100 %) |
| servidor | `TipoPrueba` | 8/8 (100 %) | 2/2 (100 %) |
| servidor | `HorarioCitacion` y `ParametrosSistema` | 5/5 y 5/5 (100 %) | sin ramas |
| servidor | `CatalogoTiposPruebaConfigurable` | 7/7 (100 %) | 18/18 (100 %) |
| servidor | `ParametrosRepositorioEnMemoria` | 13/13 (100 %) | sin ramas |
| servidor | `ParametrosRepositorioMySql` | 64/75 (85 %) | 17/24 (71 %) |
| servidor | `ControladorConfiguracion` | 21/21 (100 %) | 4/4 (100 %) |
| servidor | `RutasConfiguracion` (excluida; la cubre `RutasConfiguracionTest`) | 43/43 (100 %) | 8/10 (80 %) |
| cliente | `ControladorConfigurarParametrosImpl` | 54/54 (100 %) | 16/16 (100 %) |
| cliente | `ClienteConfiguracionHttp` | 34/36 (94 %) | 4/4 (100 %) |
| cliente | `VentanaConfigurarParametros` | 85/94 (90 %) | 26/28 (93 %) |
| ambos | records y excepciones del CdU33 | 100 % | 1/2 en los dos `ResultadoParametros` |

Lo que falta está excluido en el apartado 2:
- **`ParametrosRepositorioMySql`:** el constructor sin parámetros y la lectura de las variables de entorno (11 líneas y 4 ramas), y 3 ramas que el compilador genera para cerrar los recursos del `try` anidado de `buscarHorario`.
- **`RutasConfiguracion`:** la rama «cuerpo que no se puede leer» del `POST` del alta y del `PUT` del tipo; los casos RT la prueban solo en `PUT /parametros/horario` (RT-04 y RT-11).
- **`VentanaConfigurarParametros`:** los diálogos (`mostrarExito`, `mostrarError` y `mostrarDialogo`, 9 líneas), la rama imposible `texto == null` de la lectura de las horas, y la rama «No» de la columna «Disponible», porque VP-EU-01 solo muestra tipos disponibles.
- **`ClienteConfiguracionHttp`:** el constructor de un parámetro (2 líneas), que crea un `HttpClient` real; HU prueba el que recibe el `HttpClient`.
- **`ResultadoParametros`:** la rama de la lista null del constructor compacto (records excluidos).

Módulo completo, con todos los tests del proyecto: servidor, 81,2 % de LINE y 75,5 % de BRANCH; cliente, 85,8 % y 86,1 %. `mvn verify` en la copia termina con «All coverage checks have been met»: las reglas del `pom.xml` se cumplen.
