# CdU29 · Gestionar lista de espera: diseño de las pruebas

Requisito: RF-20, el personal administrativo consulta las solicitudes pendientes y cambia su prioridad.
Metodología: ISO II, T.4 Gestión de Testing, siguiendo el formato de `CdU22-diseno-pruebas.md`.
Todos los DNI e identificadores son ficticios.

## 0. Alcance

Se prueba cada unidad ejecutable del CdU29. Las interfaces, los DTOs sin decisiones propias,
las excepciones que solo tienen constructor y el arranque común quedan fuera de las pruebas
unitarias. Las rutas HTTP se prueban por integración cuando se alcance la Fase 2.

## 1. Pseudocódigo

### 1.1 `ServicioListaEsperaImpl`

```
constructor(servicioSolicitudes, servicioSeguimientos)
    si alguno es null -> NullPointerException

cargarSolicitudPendientes()
    unir las solicitudes diagnósticas pendientes
         con las solicitudes de seguimiento pendientes
    convertir cada solicitud a ResumenSolicitud
    ordenar por prioridad, tipo e idSolicitud
    devolver la lista

setPrioridad(tipo, idSolicitud, nuevaPrioridad)
    si tipo es null -> DatosPrioridadInvalidosException
    si idSolicitud es null o está en blanco -> DatosPrioridadInvalidosException
    si nuevaPrioridad es null -> DatosPrioridadInvalidosException
    id <- idSolicitud sin espacios en los extremos
    si tipo == DIAGNOSTICA -> servicioSolicitudes.setPrioridad(id, nuevaPrioridad)
    si tipo == SEGUIMIENTO -> servicioSeguimientos.setPrioridad(id, nuevaPrioridad)
```

### 1.2 `ControladorListaEspera`

```
constructor(servicio)
    si servicio es null -> NullPointerException

cargarSolicitudPendientes()
    devolver servicio.cargarSolicitudPendientes()

setPrioridad(datos)
    si datos es null -> ResultadoSetPrioridad.error("Los datos de prioridad son obligatorios.")
    intentar
        servicio.setPrioridad(datos.tipo(), datos.idSolicitud(), datos.prioridad())
        devolver OK("Prioridad de la solicitud " + id recortado + " actualizada a " + prioridad + ".")
    si DatosPrioridadInvalidosException o SolicitudNoEncontradaException
        -> ResultadoSetPrioridad.error(mensaje)
    si IllegalStateException
        -> ResultadoSetPrioridad.error(ERROR_GUARDAR_PRIORIDAD)
```

### 1.3 `ServicioSolicitudesImpl`

```
listarSolicitudesPendientes()
    devolver solicitudes.buscarPorEstado(PENDIENTE)

setPrioridad(id, nuevaPrioridad)
    validar id y prioridad
    buscar por id
    si no existe -> SolicitudNoEncontradaException
    si la prioridad ya es la indicada -> devolver la solicitud sin guardar
    guardar(solicitud.conPrioridad(nuevaPrioridad))
    devolver la solicitud actualizada
```

### 1.4 `ServicioSolicitudSeguimientoImpl`

```
listarSolicitudesPendientes()
    filtrar solicitudes que tengan alguna repetición PENDIENTE_CITA

setPrioridad(id, nuevaPrioridad)
    validar id y prioridad
    buscar por id
    si no existe -> SolicitudNoEncontradaException
    si la prioridad ya es la indicada -> devolver sin guardar
    guardar(solicitud.conPrioridad(nuevaPrioridad))
    devolver la solicitud actualizada
```

### 1.5 `ControladorGestionarListaEsperaImpl`

```
constructor(vista, cliente)
    si alguno es null -> NullPointerException

cargarSolicitudPendientes()
    intentar vista.mostrarSolicitudes(cliente.cargarSolicitudPendientes())
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)

seleccionarSolicitud(solicitud)
    vista.mostrarPrioridad(solicitud == null ? null : solicitud.prioridad())

setPrioridad()
    solicitud <- vista.obtenerSolicitudSeleccionada()
    nueva <- vista.obtenerPrioridadSeleccionada()
    si solicitud es null O nueva es null -> mostrarError(SIN_SELECCION); fin
    si solicitud.prioridad() == nueva -> fin
    vista.establecerEnviando(true)
    intentar
        resultado <- cliente.setPrioridad(tipo, id, nueva)
        si resultado es null -> vista.mostrarError(SIN_CONEXION)
        si resultado.correcto() -> vista.mostrarExito(mensaje); cargarSolicitudPendientes()
        si no -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)
    finalmente vista.establecerEnviando(false)
```

### 1.6 `ClienteListaEsperaHttp`

```
constructor(urlServidor, http)
    si alguno es null -> NullPointerException
    quitar barras finales de urlServidor

cargarSolicitudPendientes()
    enviar GET /solicitudes/resumenes
    aceptar 200
    cuerpo no vacío y JSON válido -> array ResumenSolicitud

setPrioridad(tipo, id, nuevaPrioridad)
    construir DatosSetPrioridad
    enviar POST /solicitudes/prioridad
    aceptar 200, 400 y 500
    cuerpo no vacío y JSON válido -> ResultadoSetPrioridad

enviar(peticion, tipo, códigosAceptados)
    si código no aceptado -> ErrorComunicacionException
    si cuerpo null o vacío -> ErrorComunicacionException
    si IOException/JSON mal formado -> ErrorComunicacionException
    si InterruptedException -> marcar hilo interrumpido y lanzar ErrorComunicacionException
```

### 1.7 `VentanaGestionarListaEspera`

```
mostrarSolicitudes(lista): asigna las filas de la tabla
obtenerSolicitudSeleccionada(): devuelve fila seleccionada o null
obtenerPrioridadSeleccionada(): devuelve valor del combo o null
mostrarPrioridad(prioridad): coloca el valor en el combo
establecerEnviando(enviando): deshabilita o habilita el botón actualizar
alPulsarActualizar(accion): engancha la acción al botón
alPulsarRecargar(accion): engancha la acción al botón
alSeleccionarSolicitud(accion): engancha el listener de selección
```

## 2. Unidades de prueba

| Módulo | Clase | Métodos | Código |
|---|---|---|---|
| servidor | `ServicioListaEsperaImpl` | constructor, `cargarSolicitudPendientes`, `setPrioridad` | SL |
| servidor | `ControladorListaEspera` | constructor, `cargarSolicitudPendientes`, `setPrioridad` | CL |
| servidor | `RutasListaEspera` | registro e integración HTTP | RL |
| servidor | `ServicioSolicitudesImpl` | `listarSolicitudesPendientes`, `setPrioridad`, constructores existentes | SD |
| servidor | `ServicioSolicitudSeguimientoImpl` | `listarSolicitudesPendientes`, `setPrioridad` | SS |
| servidor | `SolicitudPrueba` | `conPrioridad` | DP |
| servidor | `SolicitudSeguimiento` | `conPrioridad` | PS |
| cliente | `ControladorGestionarListaEsperaImpl` | constructor, cargar, seleccionar y actualizar | CG |
| cliente | `ClienteListaEsperaHttp` | constructor, cargar, actualizar y envío HTTP | CH |
| cliente | `VentanaGestionarListaEspera` | mostrar/obtener datos, callbacks y estado del botón | VG |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioListaEspera`, `ClienteListaEspera`, `ControladorGestionarListaEspera`, `VistaGestionarListaEspera` | No contienen código ejecutable. Se prueba su implementación. |
| Enums `TipoSolicitud`, `PrioridadSolicitud` y records `ResumenSolicitud`, `DatosSetPrioridad`, `ResultadoSetPrioridad` | Solo contienen datos o valores. Sus valores se ejercitan como entradas y resultados. |
| Excepciones | Solo contienen constructor o mensaje. Cada excepción es salida de al menos un caso. |
| `RutasListaEspera` como prueba unitaria | El registro Javalin y el mapeo HTTP se cubren mediante integración. |
| `Servidor` y `AplicacionCliente` | Son cableado común de arranque y no contienen decisiones propias del CdU29. |
| Diálogos y maquetación JavaFX | Abren `showAndWait` o no tienen resultados funcionales definidos; se sustituyen por la vista falsa en `CG`. |

## 3. Variables que influyen

| Unidad | Variables de entrada | Estado/otras dependencias | Salidas |
|---|---|---|---|
| SL | tipo, id, prioridad; existencia de diagnósticas y seguimientos | servicios simulados | lista ordenada o excepciones |
| CL | datos nulos o válidos; respuesta del servicio | servicio simulado | `ResultadoSetPrioridad` |
| SD/SS | id, prioridad, entidad encontrada, prioridad actual | repositorio simulado | entidad, sin guardar o excepciones |
| CG | selección, prioridad, resultado del cliente | vista y cliente simulados | llamadas a la vista y recarga |
| CH | URL, estado HTTP, cuerpo, datos de entrada | `HttpClient` falso | lista/resultado o `ErrorComunicacionException` |
| VG | lista, selección, prioridad y bandera enviando | controles JavaFX | estado de tabla, combo y botón |

## 4. Valores de prueba

### 4.1 Servicio y dominio

| Variable | Código | Valor | Clase |
|---|---|---|---|
| tipo | T1 | `DIAGNOSTICA` | válida |
| tipo | T2 | `SEGUIMIENTO` | válida |
| tipo | T3 | `null` | inválida |
| id | I1 | `SOL-001` válido | válida |
| id | I2 | `SEG-001` válido | válida |
| id | I3 | `  SOL-001  ` | válida, se recorta |
| id | I4 | `null` | inválida |
| id | I5 | `""` | inválida, límite cero |
| id | I6 | `"   "` | inválida, solo espacios |
| id | I7 | `id inexistente` | no encontrada |
| prioridad | P1 | `URGENTE` | válida |
| prioridad | P2 | `PREFERENTE` | válida |
| prioridad | P3 | `ORDINARIO` | válida |
| prioridad | P4 | `null` | inválida |
| existencia | E1 | existe una prioridad distinta | válida, requiere guardar |
| existencia | E2 | existe con misma prioridad | válida, no requiere guardar |
| existencia | E3 | no existe | inválida |
| origen diagnóstica | D1 | lista vacía | válida |
| origen diagnóstica | D2 | una o varias pendientes | válida |
| origen seguimiento | S1 | lista vacía | válida |
| origen seguimiento | S2 | una o varias pendientes | válida |
| resultado repositorio | R1 | guarda correctamente | válida |
| resultado repositorio | R2 | falla con `IllegalStateException` | inválida |

Los valores límite de la prioridad son la forma ligera: las únicas fronteras son los tres valores del enum.
El límite de `id` es vacío frente a texto recortable. Se usa variante ligera por no existir longitud máxima.

### 4.2 Controlador servidor

| Variable | Código | Valor |
|---|---|---|
| datos | D1 | datos válidos |
| datos | D2 | `null` |
| respuesta | J1 | servicio devuelve `void` |
| respuesta | J2 | `DatosPrioridadInvalidosException` |
| respuesta | J3 | `SolicitudNoEncontradaException` |
| respuesta | J4 | `IllegalStateException` |

### 4.3 Controlador cliente

| Variable | Código | Valor |
|---|---|---|
| fila seleccionada | F1 | solicitud no nula |
| fila seleccionada | F2 | `null` |
| nueva prioridad | N1 | prioridad válida distinta |
| nueva prioridad | N2 | misma prioridad que la fila |
| nueva prioridad | N3 | `null` |
| resultado cliente | C1 | resultado correcto |
| resultado cliente | C2 | resultado rechazado |
| resultado cliente | C3 | resultado `null` |
| resultado cliente | C4 | `ErrorComunicacionException` |

### 4.4 Cliente HTTP

| Variable | Código | Valor |
|---|---|---|
| URL | U1 | `http://localhost:7070/` |
| URL | U2 | `http://localhost:7070` |
| URL | U3 | `localhost:7070` sin esquema |
| URL | U4 | `null` |
| código HTTP resumen | H1 | 200 con JSON válido |
| código HTTP resumen | H2 | 200 con cuerpo vacío |
| código HTTP resumen | H3 | 500 con cuerpo JSON |
| código HTTP resumen | H4 | JSON mal formado |
| código HTTP prioridad | A1 | 200 correcto |
| código HTTP prioridad | A2 | 400 rechazo |
| código HTTP prioridad | A3 | 500 interno |
| código HTTP prioridad | A4 | otro código |
| transporte | X1 | respuesta normal |
| transporte | X2 | `IOException` |
| transporte | X3 | `InterruptedException` |

En X3 se debe comprobar que el hilo queda marcado como interrumpido.

### 4.5 Ventana

| Variable | Código | Valor |
|---|---|---|
| selección tabla | V1 | fila seleccionada |
| selección tabla | V2 | ninguna fila |
| combo | O1 | tres prioridades disponibles |
| combo | O2 | prioridad actual |
| combo | O3 | sin selección |
| lista mostrada | L1 | lista con elementos |
| lista mostrada | L2 | lista vacía |
| enviando | E1 | `true`, botón deshabilitado |
| enviando | E2 | `false`, botón habilitado |

## 5. Clases de equivalencia

### 5.1 `ServicioListaEsperaImpl.setPrioridad`

- CE-SL-1 válida: tipo conocido, id recortable, prioridad conocida.
- CE-SL-2 inválida: tipo nulo.
- CE-SL-3 inválida: id nulo o vacío.
- CE-SL-4 inválida: prioridad nula.
- CE-SL-5 válida: id existente.
- CE-SL-6 inválida: id inexistente.
- CE-SL-7 válida: prioridad igual a la actual.
- CE-SL-8 válida: prioridad distinta.

### 5.2 `ControladorListaEspera.setPrioridad`

- CE-CL-1 válida: datos completos y servicio acepta.
- CE-CL-2 inválida: datos nulos.
- CE-CL-3 inválida: datos rechazan por datos inválidos o id inexistente.
- CE-CL-4 inválida: fallo interno.

### 5.3 `ControladorGestionarListaEsperaImpl`

- CE-CG-1 válida: selección y prioridad válidas, resultado correcto.
- CE-CG-2 inválida: falta selección o prioridad.
- CE-CG-3 válida sin envío: la prioridad no cambia.
- CE-CG-4 inválida: resultado rechazado.
- CE-CG-5 inválida: resultado nulo o error de comunicación.

### 5.4 `ClienteListaEsperaHttp`

- CE-CH-1 válida: URL válida y 200.
- CE-CH-2 inválida: URL sin esquema o nula.
- CE-CH-3 inválida: código HTTP no aceptado.
- CE-CH-4 inválida: cuerpo vacío o mal formado.
- CE-CH-5 inválida: fallo de transporte.

## 6. Valores límite

Se usa **variante ligera** en `id`, porque no existe una longitud máxima especificada:

| Unidad/variable | Por debajo | Límite | Por encima |
|---|---|---|---|
| id | `"   "` después de recortar queda vacío | `""` | id existente o inexistente no vacío |
| lista | cero elementos | — | varias solicitudes |
| prioridad | no hay valor numérico | los tres valores válidos del enum | fuera de enum, representado por `null` |
| tabla | cero filas seleccionables | una fila seleccionada | varias filas |

No se aplica variante pesada, ya que las variables no contienen rangos numéricos ni capacidades máximas
establecidas por el requisito.

## 7. Conjetura de errores

| Unidad | Entrada sospechosa | Resultado esperado |
|---|---|---|
| SL/SD/SS | tipo `null` | `DatosPrioridadInvalidosException` |
| SL/SD/SS | id `null`, `""`, `"   "` o con saltos/tabuladores | datos inválidos; el dato vacío no se envía al repositorio |
| SL/SD/SS | id inexistente | `SolicitudNoEncontradaException` |
| CL | datos `null` | resultado falso con mensaje de datos obligatorios |
| CL | id con espacios | se recorta antes del mensaje y antes de delegar |
| CG | selección `null` con prioridad válida | `MENSAJE_SIN_SELECCION` |
| CG | prioridad `null` con selección válida | `MENSAJE_SIN_SELECCION` |
| CG | resultado `null` | `MENSAJE_SIN_CONEXION` |
| CG | `ErrorComunicacionException` | `MENSAJE_SIN_CONEXION` y bandera enviando restaurada a `false` |
| CH | URL sin esquema | `ErrorComunicacionException` |
| CH | respuesta vacía | `ErrorComunicacionException` |
| CH | JSON mal formado | `ErrorComunicacionException` |
| CH | código HTTP inesperado | `ErrorComunicacionException` |
| CH | `InterruptedException` | hilo interrumpido y `ErrorComunicacionException` |
| VG | lista `null` | no se espera que la vista reciba `null`; se considera entrada no válida para el doble |
| VG | ninguna fila seleccionada | obtiene `null` |

## 8. Combinación

- **Each use**: se usa en cada decisión, constructor y llamada con una sola entrada relevante.
- **Pairwise**: se usa en `SL.setPrioridad`, `CL.setPrioridad`, `CG.setPrioridad` y `CH.setPrioridad`,
  porque tienen más de dos variables.
- Los modelos PICT están en:
  - `CdU29-SP.pict.txt`
  - `CdU29-CL.pict.txt`
  - `CdU29-CG.pict.txt`
  - `CdU29-CH.pict.txt`

Las semillas correspondientes terminan `.semilla.txt` y contienen los casos base del diseño.
No se incluyen combinaciones imposibles como `tipo == SEGUIMIENTO` e id diagnóstico, salvo que
el cliente pueda enviarlas; el identificador no contiene por sí solo una regla de consistencia en el diseño.

## 9. Condiciones compuestas

### 9.1 `setPrioridad` de `ServicioListaEsperaImpl`

Sea `A = tipo == null`, `B = id == null`, `C = id.isBlank()`, `D = prioridad == null`.

| Caso | A | B | C | D | Resultado |
|---|---|---|---|---|---|
| MC1 | V | - | - | - | excepción |
| MC2 | F | V | - | - | excepción |
| MC3 | F | F | V | - | excepción |
| MC4 | F | F | F | V | excepción |
| MC5 | F | F | F | F | delegar según tipo |

### 9.2 `setPrioridad` de `ControladorGestionarListaEsperaImpl`

Sea `A = solicitud == null`, `B = nueva == null`, `C = solicitud.prioridad() == nueva`,
`D = resultado == null`, `E = resultado.correcto()`.

| Caso | A | B | C | D | E | Resultado |
|---|---|---|---|---|---|---|
| DC1 | V | - | - | - | - | error selección |
| DC2 | F | V | - | - | - | error selección |
| DC3 | F | F | V | - | - | no llamar al cliente |
| DC4 | F | F | F | V | - | error conexión |
| DC5 | F | F | F | F | V | éxito, recarga |
| DC6 | F | F | F | F | F | resultado rechazado |

Para esta unidad se aplica cobertura MC/DC a la condición compuesta de selección
`solicitud == null || nueva == null` y cobertura de decisiones al resto de ramas.

### 9.3 `RutasListaEspera.setPrioridad`

| Caso | Cuerpo válido | Resultado controlador correcto | Error guardado | Estado HTTP |
|---|---|---|---|---|
| RL1 | Sí | Sí | - | 200 |
| RL2 | Sí | No | No | 400 |
| RL3 | Sí | No | Sí | 500 |
| RL4 | No | - | - | 400 |

## 10. Tabla de casos

### 10.1 `ServicioListaEsperaImpl`

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| SL-EU-01 | Each use | constructor con dos servicios válidos | se crea | referencias retenidas |
| SL-EU-02 | Conjetura | constructor con servicio diagnóstico nulo | `NullPointerException` | no se crea |
| SL-EU-03 | Conjetura | constructor con servicio seguimiento nulo | `NullPointerException` | no se crea |
| SL-EU-04 | Each use | servicio diagnóstico vacío y seguimiento vacío | lista vacía | no existen llamadas incorrectas |
| SL-EU-05 | Pairwise | diagnósticas y seguimientos mezclados | resúmenes unidos y ordenados por prioridad, tipo e id | sin mutación de entradas |
| SL-VL-01 | Valores límite | id `""` | `DatosPrioridadInvalidosException` | ninguna llamada delegada |
| SL-CJ-01 | Conjetura | id `"   "` | `DatosPrioridadInvalidosException` | ninguna llamada delegada |
| SL-EU-06 | Each use | tipo nulo | `DatosPrioridadInvalidosException` | ninguna llamada delegada |
| SL-EU-07 | Each use | prioridad nula | `DatosPrioridadInvalidosException` | ninguna llamada delegada |
| SL-EU-08 | Pairwise | `DIAGNOSTICA`, `" SOL-001 "`, `URGENTE` | delega `SOL-001` y prioridad | id recortado |
| SL-EU-09 | Pairwise | `SEGUIMIENTO`, `SEG-001`, `PREFERENTE` | delega al servicio de seguimientos | no delega al diagnóstico |
| SL-EU-10 | Conjetura | id inexistente | excepción de dominio propagada | sin escribir |

### 10.2 `ControladorListaEspera`

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| CL-EU-01 | Constructor | servicio válido | se crea | referencia retenida |
| CL-CJ-01 | Conjetura | servicio nulo | `NullPointerException` | no se crea |
| CL-EU-02 | Each use | cargar con lista | devuelve exactamente la lista | sin transformar |
| CL-EU-03 | Pairwise | datos válidos y servicio acepta | resultado correcto y mensaje con id y prioridad | una llamada |
| CL-EU-04 | Conjetura | datos nulos | falso, mensaje obligatorio | ninguna llamada al servicio |
| CL-EU-05 | Pairwise | datos válidos + datos inválidos | falso con mensaje de excepción | una llamada |
| CL-EU-06 | Pairwise | datos válidos + solicitud inexistente | falso con mensaje de excepción | una llamada |
| CL-EU-07 | Pairwise | datos válidos + `IllegalStateException` | falso con `ERROR_GUARDAR_PRIORIDAD` | una llamada |

### 10.3 Servicios delegados

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| SD-EU-01 | Each use | id válido, prioridad distinta, entidad encontrada | entidad con prioridad nueva | guardar una vez |
| SD-EU-02 | Pairwise | prioridad igual | entidad original | no llamar a guardar |
| SD-EU-03 | Conjetura | id nulo/vacío/espacios | excepción propia de datos inválidos | sin buscar/guardar |
| SD-EU-04 | Conjetura | prioridad nula | excepción propia de datos inválidos | sin buscar/guardar |
| SD-EU-05 | Conjetura | entidad inexistente | `SolicitudNoEncontradaException` | sin guardar |
| SD-EU-06 | Conjetura | repositorio falla al guardar | `IllegalStateException` propagada | estado de persistencia no confirmado |
| SS-EU-01 | Each use | seguimiento pendiente con otra repetición pendiente | aparece en la lista una sola vez | sin duplicados por repetición |
| SS-EU-02 | Each use | seguimiento sin repetición pendiente | no aparece | sin resúmenes residuales |
| SS-EU-03 | Pairwise | id válido, prioridad distinta | entidad con prioridad nueva | guardar una vez |
| SS-EU-04 | Pairwise | prioridad igual | entidad original | no llamar a guardar |
| SS-EU-05 | Conjetura | id inexistente | `SolicitudNoEncontradaException` | sin guardar |

### 10.4 `ControladorGestionarListaEsperaImpl`

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| CG-EU-01 | Constructor | vista y cliente válidos | se crea | dependencias retenidas |
| CG-CJ-01 | Conjetura | vista nula | `NullPointerException` | no se crea |
| CG-CJ-02 | Conjetura | cliente nulo | `NullPointerException` | no se crea |
| CG-EU-02 | Each use | cargar con lista | vista recibe exactamente la lista | no muestra error |
| CG-EU-03 | Conjetura | cargar y cliente falla comunicación | muestra `MENSAJE_SIN_CONEXION` | sin solicitud a la vista |
| CG-EU-04 | Each use | selección nula | muestra prioridad nula | sin cambiar selección |
| CG-EU-05 | Each use | selección válida | muestra su prioridad | sin llamadas al cliente |
| CG-EU-06 | MC/DC | solicitud nula y nueva prioridad válida | muestra selección obligatoria | no habilita ni llama |
| CG-EU-07 | MC/DC | solicitud válida y prioridad nula | muestra selección obligatoria | no habilita ni llama |
| CG-EU-08 | Pairwise | prioridad igual | no llama al cliente | botones sin cambios |
| CG-EU-09 | Pairwise | prioridad distinta, resultado correcto | habilita y deshabilita envío; éxito; recarga | una llamada y bandera restaurada |
| CG-EU-10 | Pairwise | prioridad distinta, resultado rechazado | muestra mensaje | bandera restaurada |
| CG-EU-11 | Pairwise | prioridad distinta, resultado nulo | muestra conexión | bandera restaurada |
| CG-EU-12 | Conjetura | prioridad distinta y excepción de comunicación | muestra conexión | bandera restaurada |

### 10.5 `ClienteListaEsperaHttp`

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| CH-EU-01 | Constructor | URL válida con barra final y `HttpClient` válido | URL normalizada | cliente creado |
| CH-CJ-01 | Conjetura | URL nula | `NullPointerException` | no se crea |
| CH-CJ-02 | Conjetura | `HttpClient` nulo | `NullPointerException` | no se crea |
| CH-EU-02 | Each use | GET, 200 y array válido | devuelve lista exacta | sin mutación |
| CH-EU-03 | Conjetura | GET con cuerpo vacío | `ErrorComunicacionException` | sin respuesta útil |
| CH-EU-04 | Conjetura | GET con JSON mal formado | `ErrorComunicacionException` | sin respuesta útil |
| CH-EU-05 | Pairwise | POST, 200, resultado válido | devuelve resultado correcto | una petición |
| CH-EU-06 | Pairwise | POST, 400, resultado válido | devuelve resultado rechazado | una petición |
| CH-EU-07 | Pairwise | POST, 500, resultado válido | devuelve resultado interno | una petición |
| CH-EU-08 | Pairwise | POST, código inesperado | `ErrorComunicacionException` | sin leer como éxito |
| CH-EU-09 | Conjetura | URL sin esquema | `ErrorComunicacionException` | no se envía |
| CH-EU-10 | Conjetura | `IOException` | `ErrorComunicacionException` | sin respuesta |
| CH-EU-11 | Conjetura | `InterruptedException` | `ErrorComunicacionException` e hilo interrumpido | sin respuesta |

### 10.6 `VentanaGestionarListaEspera`

| ID | Técnica | Entradas | Resultado esperado/oráculo | Postcondición |
|---|---|---|---|---|
| VG-EU-01 | Constructor | entorno JavaFX activo | tabla, combo y botones inicializados | tres prioridades en el combo |
| VG-EU-02 | Each use | lista con elementos | tabla contiene las filas | tamaño coincide |
| VG-EU-03 | Valores límite | lista vacía | tabla vacía | sin selección |
| VG-EU-04 | Each use | selección válida | `obtenerSolicitudSeleccionada` devuelve la fila | combo externo actualizado por controlador |
| VG-EU-05 | Conjetura | ninguna selección | devuelve `null` | sin fila |
| VG-EU-06 | Each use | prioridad válida | muestra esa prioridad en combo | valor coincide |
| VG-EU-07 | Conjetura | prioridad nula | muestra `null` | combo sin selección |
| VG-EU-08 | Decisión | `establecerEnviando(true)` | botón actualizar deshabilitado | envío visualmente bloqueado |
| VG-EU-09 | Decisión | `establecerEnviando(false)` | botón actualizar habilitado | envío visible |
| VG-EU-10 | Each use | callback de actualizar | botón ejecuta la acción | una ejecución |
| VG-EU-11 | Each use | callback de recargar | botón ejecuta la acción | una ejecución |
| VG-EU-12 | Each use | selección cambia | listener ejecuta el consumidor | consumidor recibe la fila |

## 11. Dudas sobre el comportamiento esperado

1. ¿Debe excluirse una solicitud diagnóstica cuyo estado haya cambiado entre la consulta y la actualización?
   Actualmente el requisito delega a `ServicioSolicitudesImpl`, que busca por id sin comprobar de nuevo PENDIENTE.
2. ¿Debe excluirse una solicitud de seguimiento si ninguna repetición sigue `PENDIENTE_CITA` al actualizar?
   El filtro se aplica al listar, pero no se vuelve a comprobar al cambiar la prioridad.
3. Si dos solicitudes tienen exactamente la misma prioridad, tipo e id, ¿qué orden debe aplicarse?
   Los datos no deberían permitir ids iguales dentro del mismo tipo, pero el requisito no lo declara.
4. ¿Qué comportamiento debe tener `mostrarSolicitudes(null)` si el cliente devuelve una lista nula?
   El HTTP devuelve siempre `List.of(...)` o excepción; el controlador puede recibir una implementación falsa con `null`.
5. ¿Debe aceptarse un id que contenga caracteres internos raros o solo se exige que no esté vacío?
   La especificación solo exige id obligatorio y recorte de extremos.
6. ¿Puede cambiarse a una prioridad ya actual desde el servidor directamente?
   El cliente evita la petición, y el dominio evita la escritura; ambas decisiones están especificadas, pero no su mensaje.
7. ¿Qué estado HTTP corresponde a un cuerpo JSON mal formado en el POST de prioridad?
   Las rutas pueden devolver 400; el cliente debe convertir el fallo de JSON en `ErrorComunicacionException`.
