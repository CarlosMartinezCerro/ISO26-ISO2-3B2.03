# CdU13 · Solicitar prueba de seguimiento periódica: diseño de las pruebas

Requisito: RF-08, «El sistema debe permitir a los médicos prescribir pruebas de seguimiento con periodicidad y generar automáticamente la necesidad de nuevas citas.»
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes y médicos son ficticios (RGPD).

**Estructura del código.** El diseño es el de la rama `feature/CdU13-solicitar-prueba-seguimiento`: el modelo está en `prueba` (servidor y cliente), los controladores en `controlador` y las vistas en `vista`. `PrioridadSolicitud`, que el CdU13 usa en el servidor, está en `solicitud`.

**Revisión tras integrar `develop`.** El modelo ha pasado de `modelo.prueba` a `prueba`, y `PrioridadSolicitud`, de `modelo.solicitud` a `solicitud`, para seguir la estructura de `develop`. Las clases del CdU13 y sus tests solo cambian en `package` e `import`. Los CSV de `src/test/resources/cdu13` no cambian. `schema.sql` no tiene tablas del CdU13. `Servidor` y `AplicacionCliente` han cambiado, pero están excluidos. El diseño de los casos no varía.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`D1`, `F3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `D1` de SS no es `D1` de VA.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `PX` posible fallo.
- Los posibles fallos se numeran `PX-1`, `PX-2`... y no `PF-x`, como en el CdU22, porque aquí `PF` ya es la unidad `PeriodicidadSeguimiento`: `PF-1` podría leerse como un caso de esa unidad.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado actual de cada uno está en el anexo C.
- `␣` es un espacio y `\u0001` un carácter de control.
- Una fecha con el año muy grande se escribe como `+año-mes-día`.

Los tests actuales se citan sin el paquete: `ServicioSolicitudSeguimientoImplTest.rechazaDatosNulos` es la clase y el método.

---

## 1. Pseudocódigo

### 1.1 `ServicioSolicitudSeguimientoImpl`

```
constructor(solicitudes, catalogo, medicos, reloj)
    si alguno es null -> NullPointerException

solicitar(datos)
    validar(datos)
    id <- "SEG-" + identificador aleatorio
    periodicidad <- (cada, unidad)
    repeticiones <- generarRepeticiones(id, periodicidad, datos)
    solicitud <- (id, DNI en mayúsculas y recortados, textos recortados, prioridad, periodicidad,
                  fechaInicio, numeroRepeticiones, fechaLimite, repeticiones)
    solicitudes.guardar(solicitud)
    devolver solicitud

validar(datos)
    d1: si datos es null -> DatosSeguimientoInvalidosException
    validarTexto(dniMedico)
    d2: si medicos no reconoce dniMedico -> UsuarioNoMedicoException
    validarTexto(dniPaciente, tipoPrueba, indicacionClinica, justificacion)
    validarPresente(prioridad, cada, unidad, fechaInicio)
    d3: si el catálogo no tiene el tipo -> DatosSeguimientoInvalidosException
    d4: si el tipo no admite seguimiento -> TipoPruebaSinSeguimientoException
    d5: si cada <= 0 -> DatosSeguimientoInvalidosException
    d6: si fechaInicio es anterior a hoy(reloj) -> DatosSeguimientoInvalidosException
    validarFin(datos)

validarFin(datos)
    conRepeticiones <- numeroRepeticiones no es null
    conFechaLimite  <- fechaLimite no es null
    d7:  si conRepeticiones == conFechaLimite -> DatosSeguimientoInvalidosException
    d8:  si conRepeticiones Y numeroRepeticiones < 1 -> DatosSeguimientoInvalidosException
    d9:  si conRepeticiones Y numeroRepeticiones > 100 -> DatosSeguimientoInvalidosException
    d10: si conFechaLimite Y fechaLimite no es posterior a fechaInicio -> DatosSeguimientoInvalidosException

validarTexto(valor, campo)
    d11: si valor es null O valor está en blanco -> DatosSeguimientoInvalidosException(campo)

validarPresente(valor, campo)
    d12: si valor es null -> DatosSeguimientoInvalidosException(campo)

generarRepeticiones(id, periodicidad, datos)
    para indice = 0, 1, 2...
        fecha <- periodicidad.fechaRepeticion(fechaInicio, indice)
        d13: si numeroRepeticiones no es null -> terminado <- indice >= numeroRepeticiones
             si no                            -> terminado <- fecha es posterior a fechaLimite
        d14: si terminado -> devolver repeticiones
        d15: si ya hay 100 repeticiones -> DatosSeguimientoInvalidosException
        añadir (id-numero, id, numero = indice + 1, fecha, PENDIENTE_CITA)

buscarPorId(id)
    devolver solicitudes.buscarPorId(id)

buscarPorPaciente(dni)
    d16: si dni es null -> dni null ; si no -> dni recortado y en mayúsculas
    devolver solicitudes.buscarPorPaciente(dni)
```

### 1.2 `PeriodicidadSeguimiento`

```
fechaRepeticion(inicio, indice)
    salto <- cada * indice
    d1: según unidad
        DIAS    -> inicio + salto días
        SEMANAS -> inicio + salto semanas
        MESES   -> inicio + salto meses (si el día no existe en ese mes, el último del mes)
```

### 1.3 `ControladorSolicitudSeguimiento`

```
constructor(servicio)
    si servicio es null -> NullPointerException

solicitar(datos)
    intentar
        solicitud <- servicio.solicitar(datos)
        devolver (true, "Solicitud de seguimiento de <tipo> registrada con <n> solicitudes
                  pendientes de cita.", id, repeticiones)
    si DatosSeguimientoInvalidos, UsuarioNoMedico o TipoPruebaSinSeguimiento -> error(su mensaje)
    si IllegalStateException -> error(ERROR_INTERNO)
```

### 1.4 `SolicitudSeguimientoRepositorioEnMemoria`

```
guardar(solicitud)
    mapa[solicitud.id] <- solicitud
buscarPorId(id)
    devolver mapa[id], o vacío si no está
buscarPorPaciente(dni)
    devolver, en orden de llegada, las solicitudes cuyo dniPaciente sea dni (sin distinguir mayúsculas)
```

### 1.5 `CatalogoTiposPruebaSimulado` y `RegistroMedicosSimulado`

```
existe(tipo)
    d1: devolver tipo no es null Y el tipo recortado y en minúsculas está en la tabla
admiteSeguimiento(tipo)
    d2: devolver existe(tipo) Y tabla[tipo] es true

RegistroMedicosSimulado(medicos)
    copiar el conjunto (NullPointerException si es null o contiene null)
esMedico(dni)
    d1: devolver dni no es null Y el dni recortado y en mayúsculas está en el conjunto
```

### 1.6 `SolicitudSeguimiento` y `ResultadoSolicitudSeguimiento`

```
SolicitudSeguimiento(..., repeticiones)
    repeticiones <- copia inmutable (NullPointerException si es null o contiene null)

ResultadoSolicitudSeguimiento(correcto, mensaje, idSolicitud, repeticiones)   (servidor y cliente)
    d1: si repeticiones es null -> lista vacía ; si no -> copia inmutable (NullPointerException si contiene null)

error(mensaje)                                                                (servidor)
    devolver (false, mensaje, null, lista vacía)
```

### 1.7 `ControladorSolicitarSeguimientoImpl` (cliente)

```
constructor(vista, cliente)
    si vista es null   -> NullPointerException
    si cliente es null -> NullPointerException

solicitar()
    datos <- vista.obtenerDatos()
    d1: si datos es null -> vista.mostrarError(FORMATO_INCORRECTO) y terminar
    error <- validar(datos)
    d2: si error no es null -> vista.mostrarError(error) y terminar
    intentar
        resultado <- cliente.solicitar(datos)
        d3: si resultado.correcto -> vista.mostrarRepeticiones(mensaje, repeticiones)
            si no                 -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)

validar(datos)     (devuelve el primer error, o null)
    d4:  dniPaciente vacío            d5:  dniMedico vacío         d6: tipoPrueba vacío
    d7:  indicacionClinica vacía      d8:  justificacion vacía     d9: prioridad null
    d10: cada es null O unidad es null
    d11: cada <= 0
    d12: fechaInicio es null
    d13: numeroRepeticiones es null Y fechaLimite es null
    d14: numeroRepeticiones no es null Y numeroRepeticiones <= 0

vacio(texto)
    d15: devolver texto es null O texto está en blanco
```

### 1.8 `ClienteSeguimientosHttp` (cliente)

```
constructor(urlServidor, http)
    si urlServidor es null -> NullPointerException
    url <- urlServidor sin barras finales + "/seguimientos"  (IllegalArgumentException si no es una URI)
    si http es null -> NullPointerException

solicitar(datos)
    intentar
        enviar POST url con los datos en JSON
        devolver la respuesta convertida a ResultadoSolicitudSeguimiento
    si IOException          -> ErrorComunicacionException
    si InterruptedException -> volver a marcar el hilo como interrumpido; ErrorComunicacionException
```

### 1.9 `VentanaSolicitarSeguimiento` (cliente)

```
obtenerDatos()
    d1: porRepeticiones <- opción "número de repeticiones" elegida
    intentar devolver (textos recortados, valores de los desplegables, leerEntero(cada),
                       leerFecha(fechaInicio),
                       numeroRepeticiones <- porRepeticiones ? leerEntero(repeticiones) : null,
                       fechaLimite        <- porRepeticiones ? null : leerFecha(fechaLimite))
    si NumberFormatException o DateTimeParseException -> null

leerEntero(campo)   d2: texto recortado vacío -> null ; si no -> entero
leerFecha(campo)    d3: texto recortado vacío -> null ; si no -> fecha leída como dd/MM/yyyy

alPulsarSolicitar(accion)   al pulsar el botón se ejecuta accion
describir(repeticion)       "Nº <numero> · <fecha como dd/MM/yyyy>"

ConversorFecha.toString(fecha)     d4: si fecha es null -> "" ; si no -> fecha como dd/MM/yyyy
ConversorFecha.fromString(texto)
    d5: si texto es null O texto está en blanco -> null
    intentar devolver texto recortado leído como dd/MM/yyyy ; si DateTimeParseException -> null

UnidadPeriodicidad.toString()      texto de la unidad
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, catálogo, registro de médicos, servicio, `HttpClient` o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioSolicitudSeguimientoImpl` (**método crítico**) | `solicitar`, con sus privados `validar`, `validarFin`, `validarTexto`, `validarPresente`, `generarRepeticiones` y `normalizarDni` | SS |
| servidor | `ServicioSolicitudSeguimientoImpl` | `buscarPorId` / `buscarPorPaciente` / constructores | SI / SP / SC |
| servidor | `PeriodicidadSeguimiento` | `fechaRepeticion` | PF |
| servidor | `ControladorSolicitudSeguimiento` | `solicitar` / constructor | CS / CK |
| servidor | `SolicitudSeguimientoRepositorioEnMemoria` | `guardar` / `buscarPorId` / `buscarPorPaciente` | MG / MI / MP |
| servidor | `CatalogoTiposPruebaSimulado` | `existe` / `admiteSeguimiento` | KE / KA |
| servidor | `RegistroMedicosSimulado` | `esMedico` / constructores | RM / RC |
| servidor | `SolicitudSeguimiento` | constructor | SO |
| servidor | `ResultadoSolicitudSeguimiento` | constructor / `error` | RS / RE |
| cliente | `ResultadoSolicitudSeguimiento` | constructor | RL |
| cliente | `ControladorSolicitarSeguimientoImpl` | `solicitar`, con `validar` y `vacio` / constructor | CA / CC |
| cliente | `ClienteSeguimientosHttp` | `solicitar` / constructores | CH / CU |
| cliente | `VentanaSolicitarSeguimiento` | `obtenerDatos` / `alPulsarSolicitar` / `describir` | VA / VB / VD |
| cliente | `VentanaSolicitarSeguimiento.ConversorFecha` | `fromString` / `toString` | CF / CT |
| cliente | `UnidadPeriodicidad` | `toString` | UT |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa. `ConversorFecha` es una clase privada y se obtiene con `getConverter()` del campo de fecha.

`buscarPorId` y `buscarPorPaciente` se incluyen aunque `solicitar` no los usa: forman parte del contrato del CdU13, y la rama `dni == null` de `normalizarDni` solo se alcanza desde `buscarPorPaciente`.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioSolicitudSeguimiento`, `SolicitudSeguimientoRepositorio`, `CatalogoTiposPrueba`, `RegistroMedicos`, `ClienteSeguimientos`, `ControladorSolicitarSeguimiento`, `VistaSolicitarSeguimiento` y `Rutas` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `DatosSolicitudSeguimiento` y `RepeticionSeguimiento` (en los dos módulos) | Solo contienen datos, sin lógica propia. Aparecen como entradas y salidas de los casos. |
| Enumerados `PrioridadSolicitud`, `PrioridadSeguimiento`, `EstadoRepeticionSeguimiento` y `UnidadPeriodicidad` del servidor | No tienen lógica: son valores de entrada o de salida. |
| Excepciones `DatosSeguimientoInvalidosException`, `UsuarioNoMedicoException`, `TipoPruebaSinSeguimientoException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida y tiene al menos un caso que la provoca. |
| `RutasSolicitudSeguimiento` | Su método es privado y solo se alcanza arrancando Javalin y enviando HTTP: es una prueba de integración, no unitaria. Ya tiene `RutasSolicitudSeguimientoTest` (5 tests). |
| `VentanaSolicitarSeguimiento.mostrarRepeticiones`, `mostrarError`, `mostrarDialogo` y `repeticionesMostradas` | Los tres primeros abren un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. El cuarto solo lee lo que deja `mostrarRepeticiones`. |
| Maquetación de la ventana (constructor, textos y posiciones) | No tiene una salida que el requisito defina. Se ejecuta en todos los casos VA. |
| `alPulsarSolicitar(null)` y `setText(null)` en los campos; prioridad y unidad sin elegir en la ventana | Ningún usuario puede provocarlos: el único llamador pasa `controlador::solicitar`, escribir en un campo no produce null, y esos desplegables tienen un valor inicial y no ofrecen el vacío. |
| `fechaRepeticion` con `indice` negativo o `cada` menor que 1 | Ningún llamador los usa: el índice empieza en 0 y el servicio valida `cada` antes. El contrato no fija su resultado. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |
| Registro de las repeticiones en el repositorio del CdU25 (PX-8) | No es una unidad del CdU13 (apartado 11). |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SS | `datos`: null, o sus campos `dniPaciente` (D), `dniMedico` (M), `tipoPrueba` (T), `indicacionClinica` (I), `justificacion` (J), `prioridad` (P), `cada` (N), `unidad` (U), `fechaInicio` (F) y criterio de fin (E: `numeroRepeticiones` y `fechaLimite`) | repositorio, catálogo, registro y reloj inyectados | **Registro de médicos** (G). **Catálogo** (C). **Fecha de hoy** según el `Clock` (K). **Repositorio**: guarda o falla (B) |
| SC | `solicitudes` (S), `catalogo` (C), `medicos` (M), `reloj` (R) | — | — |
| SI / SP | `id` (X) / `dniPaciente` (Y) | repositorio inyectado | Respuesta del repositorio (Z / W) |
| PF | `inicio` (A), `indice` (O) | `cada` (N), `unidad` (U) | — |
| CS | `datos` (J) | servicio inyectado | Respuesta del servicio (S) |
| CK | `servicio` | — | — |
| MG | `solicitud` (N) | mapa de solicitudes (Q) | — |
| MI / MP | `id` (X) / `dniPaciente` (Y) | mapa de solicitudes (Q / L) | — |
| KE / KA | `tipoPrueba` | tabla fija (no varía) | — |
| RM | `dni` (R) | conjunto de médicos (S) | — |
| RC | `medicos` | — | — |
| SO / RS / RL | `repeticiones` (el resto se guarda tal cual) | — | — |
| RE | `mensaje` | — | — |
| CA | — | vista y cliente inyectados | Datos de la vista: null, o sus campos `dniPaciente` (A), `dniMedico` (M), `tipoPrueba` (T), `indicacionClinica` (I), `justificacion` (J), `prioridad` (P), `cada` (N), `unidad` (U), `fechaInicio` (F) y criterio de fin (E). Respuesta del cliente HTTP (C) |
| CC | `vista`, `cliente` | — | — |
| CH | `datos` (Y) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| CU | `urlServidor` (U), `http` | — | — |
| VA | — | contenido del formulario: fecha de inicio (W), DNI del paciente (D) y del médico (M), tipo (T), indicación (I), justificación (J), prioridad (P), cada (Q), unidad (U), opción de fin elegida (O), repeticiones (R) y fecha límite (Z) | — |
| VB | `accion` | — | — |
| VD | `repeticion` | — | — |
| CF / CT | `texto` / `fecha` | — | — |
| UT | — | la unidad | — |

- **El criterio de fin es una sola variable (E)**, aunque son dos campos, porque el contrato los une: «exactamente uno de los dos». Como variables separadas, casi todos los pares (`numeroRepeticiones`, `fechaLimite`) tendrían los dos campos rellenos y darían siempre el mismo error.
- Si `datos` es null en SS o en CA no existen las demás variables: es un caso aparte (SS-EU-61 y CA-EU-35) y no entra en las combinaciones.
- El reloj y los repositorios no influyen en el cliente, que no los consulta.
- El identificador aleatorio de SS no es controlable. Se comprueba su forma (`SEG-` y algo detrás) y que las repeticiones lo usan.

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite (variante pesada: límite, valor adyacente de la clase vecina y valor siguiente al límite dentro de la clase); **CJ** conjetura de errores.

### 4.1 SS · `ServicioSolicitudSeguimientoImpl.solicitar`

`H` es la fecha de referencia, 18/11/2026. «Inicio» es la fecha de inicio del caso y «3.ª fecha», la de la tercera repetición con su `cada` y su `unidad`.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dniPaciente | válida | **D1** `12345678Z` | CE |
| dniPaciente | válida tras normalizar | **D2** `␣12345678z␣` | CE, CJ |
| dniPaciente | inválida: ausente | **D3** null | CE, CJ |
| dniPaciente | inválida: vacío | **D4** cadena vacía | CE, CJ |
| dniPaciente | inválida: en blanco | **D5** dos espacios | CE, CJ |
| dniPaciente | inválida: solo caracteres de control | **D6** `\u0001` ⚠ PX-2 | CJ |
| dniPaciente | inválida: letra de control incorrecta | **D7** `12345678A` ⚠ PX-6 | CE, CJ |
| dniPaciente | inválida: no es un DNI | **D8** `abc` ⚠ PX-6 | CE, CJ |
| dniMedico | presente | **M1** `00000001R` | CE |
| dniMedico | presente, sin normalizar | **M2** `␣00000001r␣` | CE, CJ |
| dniMedico | inválida: ausente, vacío, en blanco | **M3** null, **M4** cadena vacía, **M5** dos espacios | CE, CJ |
| registro de médicos | el DNI es de un médico | **G1** responde true | CE |
| registro de médicos | el DNI no es de un médico | **G2** responde false | CE |
| registro de médicos | falla | **G3** lanza `IllegalStateException` | CJ |
| tipoPrueba | presente | **T1** `TAC` | CE |
| tipoPrueba | presente, con espacios | **T2** `␣Mamografía␣` | CE, CJ |
| tipoPrueba | inválida: ausente, vacío, en blanco | **T3** null, **T4** cadena vacía, **T5** dos espacios | CE, CJ |
| catálogo | el tipo existe y admite seguimiento | **C1** | CE |
| catálogo | el tipo no existe | **C2** | CE |
| catálogo | el tipo existe y no admite seguimiento | **C3** | CE |
| catálogo | falla | **C4** lanza `IllegalStateException` | CJ |
| indicacionClinica | válida | **I1** `Control de nódulo pulmonar (caso ficticio)` | CE |
| indicacionClinica | válida tras recortar | **I2** `␣Cribado␣` | CE, CJ |
| indicacionClinica | válida, 1 carácter | **I3** `a` | VL (límite inferior) |
| indicacionClinica | inválida: ausente | **I4** null | CE, CJ |
| indicacionClinica | inválida: vacía (longitud 0) | **I5** cadena vacía | CE, VL (adyacente), CJ |
| indicacionClinica | inválida: en blanco | **I6** dos espacios | CE, CJ |
| indicacionClinica | inválida: solo caracteres de control | **I7** `\u0001` ⚠ PX-2 | CJ |
| indicacionClinica | válida, muy larga | **I8** 10.000 veces `a` | CJ |
| justificacion | los mismos ocho valores, con `Seguimiento de evolución (caso ficticio)` como valor típico y `␣Programa␣` para recortar | **J1** a **J8** (J7 ⚠ PX-2) | CE, VL, CJ |
| prioridad | válida (cada valor del enumerado) | **P1** URGENTE, **P2** PREFERENTE, **P3** ORDINARIO | CE |
| prioridad | inválida: ausente | **P4** null | CE, CJ |
| cada | válida | **N1** 3 | CE |
| cada | válida, mínimo | **N2** 1 | VL (límite inferior) |
| cada | válida, siguiente al mínimo | **N3** 2 | VL (pesada) |
| cada | inválida: 0 | **N4** 0 | CE, VL (adyacente) |
| cada | inválida: negativa | **N5** −2 | CE |
| cada | inválida: ausente | **N6** null | CE, CJ |
| cada | válida, máximo del tipo | **N7** 2.147.483.647 (⚠ PX-5 si la fecha se desborda) | VL (límite superior), CJ |
| cada | inválida, mínimo del tipo | **N8** −2.147.483.648 | VL, CJ |
| unidad | válida (cada valor del enumerado) | **U1** DIAS, **U2** SEMANAS, **U3** MESES | CE |
| unidad | inválida: ausente | **U4** null | CE, CJ |
| fechaInicio | válida: futura | **F1** 01/12/2026 | CE |
| fechaInicio | relativa a hoy | **F2** H − 1, **F3** H, **F4** H + 1 | VL (pesada) |
| fechaInicio | inválida: ausente | **F5** null | CE, CJ |
| fechaInicio | última fecha que se puede representar | **F6** `LocalDate.MAX` ⚠ PX-5 | VL (límite superior), CJ |
| fechaInicio | válida: fin de mes | **F7** 31/01/2027 | CJ |
| hoy (`Clock`) | alrededor de la fecha de referencia | **K1** H − 1, **K2** H, **K3** H + 1 | VL (pesada) |
| fin por repeticiones | válida | **E1** 4 repeticiones | CE |
| fin por repeticiones | mínimo y siguiente | **E2** 1, **E3** 2 | VL (límite, pesada) |
| fin por repeticiones | anterior al máximo y máximo | **E4** 99, **E5** 100 | VL (pesada, límite) |
| fin por repeticiones | inválida: más de 100 | **E6** 101 | CE, VL (adyacente) |
| fin por repeticiones | inválida: 0 | **E7** 0 | CE, VL (adyacente) |
| fin por repeticiones | inválida: negativa | **E8** −3 | CE |
| fin | inválida: ningún criterio | **E9** los dos null | CE, CJ |
| fin | inválida: los dos criterios | **E10** 3 repeticiones y límite inicio + 1 año | CE, CJ |
| fin por fecha límite | mínimo y siguiente | **E11** inicio + 1 día, **E12** inicio + 2 días | VL (límite, pesada) |
| fin por fecha límite | inválida: igual al inicio | **E13** inicio | CE, VL (adyacente) |
| fin por fecha límite | inválida: anterior al inicio | **E14** inicio − 1 día | CE |
| fin por fecha límite | coincide con una repetición | **E15** 3.ª fecha | CE, VL (límite) |
| fin por fecha límite | justo antes de una repetición | **E16** 3.ª fecha − 1 día | VL (adyacente) |
| fin por fecha límite (salida: 99, 100, 100 y 101 repeticiones) | alrededor del máximo | **E17** 99.ª fecha, **E18** 100.ª, **E19** 101.ª − 1 día, **E20** 101.ª (inválida) | VL (pesada, límite, adyacente) |
| fin por fecha límite | última fecha que se puede representar | **E21** `LocalDate.MAX` | CJ |
| repositorio | guarda | **B1** | CE |
| repositorio | falla al guardar | **B2** `guardar` lanza `IllegalStateException` | CJ |

Notas:

- Una fecha de inicio es inválida si es anterior a hoy: F2 con K2 o K3, y F3 con K3. F2 con K1, F3 con K2 y F4 con K3 son «empieza hoy» y son válidas.
- M1 y M2 llegan al registro tal cual. El doble responde lo que dice G, así que se puede probar un médico no reconocido sin cambiar de DNI.
- El contrato no fija una longitud máxima para los textos y se guardan en memoria, así que I8 y J8 son válidos.
- Un `tipoPrueba` con solo caracteres de control no es un caso más: no existe en ningún catálogo, así que es C2.
- Si en un caso `cada` o `unidad` son inválidos, o la fecha de inicio es null, E se calcula con 3, MESES y 01/12/2026. Si la fecha que pide E no se puede representar, se usa `LocalDate.MAX`.

| Salida | Casos que la producen |
|---|---|
| `OK(n)`: devuelve la solicitud con `n` repeticiones y la guarda | SS-EU-01 a 13 (n = 1, 2, 3, 4, 99 y 100) |
| `DI`: `DatosSeguimientoInvalidosException` | los casos `DI(...)` (hay al menos uno por mensaje y por campo) |
| `UNM`: `UsuarioNoMedicoException` | SS-EU-23 |
| `TSS`: `TipoPruebaSinSeguimientoException` | SS-EU-29 |
| `ISE`: `IllegalStateException` del registro, del catálogo o del repositorio | SS-EU-24, 30 y 60 |

### 4.2 SC, CK y CC · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `solicitudes` (S), `catalogo` (C), `medicos` (M), `reloj` (R), `servicio`, `vista`, `cliente` (cada uno) | válida | un objeto (S1, C1, M1, R1) | CE |
| los mismos | inválida | null (S2, C2, M2, R2) | CE, CJ |

Salidas: objeto creado (casos 01) y `NullPointerException` (el resto).

### 4.3 SI y SP · búsquedas del servicio

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| id | presente / ausente | **X1** `SEG-1` / **X2** null | CE, CJ |
| repositorio (SI) | la encuentra / no la encuentra | **Z1** la solicitud `SEG-1` / **Z2** vacío | CE |
| dniPaciente | normalizado / sin normalizar / ausente | **Y1** `12345678Z` / **Y2** `␣12345678z␣` / **Y3** null | CE, CJ |
| repositorio (SP) | tiene solicitudes / no tiene | **W1** una lista con `SEG-1` / **W2** lista vacía | CE |

Salidas: la solicitud o vacío; la lista o lista vacía.

### 4.4 PF · `PeriodicidadSeguimiento.fechaRepeticion`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| inicio | normal | **A1** 01/12/2026 | CE |
| inicio | fin de mes | **A2** 31/01/2027 | CJ |
| inicio | fin de mes en año bisiesto | **A3** 31/01/2028 | CJ |
| inicio | ausente | **A4** null | CJ |
| inicio | última fecha que se puede representar | **A5** `LocalDate.MAX` | VL, CJ |
| indice | primera repetición y siguientes | **O1** 0, **O2** 1 y **O3** 2 | VL (límite y pesada), CE |
| indice | última repetición posible | **O4** 99 | VL (límite superior) |
| cada | normal / mínimo / máximo del tipo | **N1** 3 / **N2** 1 / **N3** 2.147.483.647 | CE / VL / VL, CJ |
| unidad | DIAS, SEMANAS, MESES / ausente | **U1**, **U2**, **U3** / **U4** null | CE / CJ |

Salidas: la fecha de inicio (índice 0), una fecha posterior, el último día de un mes corto, `NullPointerException` y `DateTimeException` (la fecha no se puede representar). Aquí `DateTimeException` es el resultado correcto: no hay ninguna fecha que devolver. Quien debe evitar que llegue al usuario es el servicio (PX-5).

### 4.5 CS · `ControladorSolicitudSeguimiento.solicitar`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos | presentes / ausentes | **J1** los de D1 M1 T1 I1 J1 P3 N1 U3 F3 E1 / **J2** null | CE / CE, CJ |
| servicio | registra la solicitud | **S1** devuelve `SEG-1`, TAC, con 3 repeticiones | CE |
| servicio | rechaza los datos | **S2** `DatosSeguimientoInvalidosException("El campo indicacionClinica es obligatorio.")` | CE |
| servicio | no es médico | **S3** `UsuarioNoMedicoException("Solo un médico puede solicitar una prueba de seguimiento periódica.")` | CE |
| servicio | el tipo no admite seguimiento | **S4** `TipoPruebaSinSeguimientoException("El tipo de prueba Radiografía no admite seguimiento periódico.")` | CE |
| servicio | fallo de persistencia | **S5** `IllegalStateException("detalle interno")` | CE |
| servicio | fallo no previsto | **S6** `NullPointerException` | CJ |

Salidas: resultado correcto con su mensaje (S1); error con el mensaje de la excepción (S2 a S4); error con `ERROR_INTERNO` (S5); `NullPointerException` propagada (S6).

### 4.6 MG, MI y MP · `SolicitudSeguimientoRepositorioEnMemoria`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| mapa (MG, MI) | vacío | **Q1** | CE |
| mapa (MG, MI) | contiene esa solicitud | **Q2** `SEG-1`, TAC, del paciente `12345678Z` | CE, CJ |
| mapa (MG) | contiene otra | **Q3** `SEG-2`, del paciente `12345678Z` | CE |
| solicitud | presente / ausente | **N1** `SEG-1`, Mamografía, del paciente `12345678Z` / **N2** null | CE / CJ |
| id (MI) | el de Q2 / otro / ausente | **X1** `SEG-1` / **X2** `SEG-9` / **X3** null | CE / CE / CJ |
| dniPaciente (MP) | el guardado / en minúscula / otro / ausente | **Y1** `12345678Z` / **Y2** `12345678z` / **Y3** `00000000T` / **Y4** null | CE / CJ / CE / CJ |
| mapa (MP) | sin solicitudes / una de `12345678Z` / dos de `12345678Z` y, entre ellas, una de `87654321X` | **L1** / **L2** / **L3** | CE, CJ |

Salidas: guardado, sustitución y `NullPointerException` (MG); solicitud o vacío (MI); lista vacía, con una o con dos (MP).

### 4.7 KE, KA, RM y RC · simulados

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| tipoPrueba | existe y admite | `Ecografía`, `Mamografía`, `TAC`, `Resonancia magnética` | CE (la tabla tiene una entrada por tipo) |
| tipoPrueba | existe y no admite | `Radiografía` | CE |
| tipoPrueba | existe, sin normalizar | `␣tac␣`; `RESONANCIA MAGNÉTICA` | CE, CJ |
| tipoPrueba | no existe | `Gammagrafía`; `Radiografia` (sin tilde) | CE; CJ |
| tipoPrueba | vacío / ausente | cadena vacía / null | CE, CJ |
| dni (RM) | de médico / sin normalizar / de otra persona / vacío / ausente | **R1** `00000001R` / **R2** `␣00000001r␣` / **R3** `99999999R` / **R4** cadena vacía / **R5** null | CE, CJ |
| conjunto (RM) | el de por defecto / vacío / con el DNI en minúscula | **S1** / **S2** / **S3** `{00000001r}` ⚠ PX-7 | CE / CJ / CJ |
| medicos (RC) | conjunto / null / con un null dentro | `{11111111H}` / null / `{null}` | CE / CJ / CJ |

### 4.8 SO, RS, RE y RL · records con lógica

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| repeticiones | con elementos / vacía / ausente / con un null dentro | dos repeticiones / lista vacía / null / lista con un null | CE / CE / CE, CJ / CJ |
| mensaje (RE) | presente / ausente | `Error ficticio` / null | CE / CJ |

### 4.9 CA · `ControladorSolicitarSeguimientoImpl.solicitar`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| dniPaciente | con texto / ausente / vacío / en blanco | **A1** `12345678Z` / **A2** null / **A3** cadena vacía / **A4** un espacio | CE / CE, CJ |
| dniMedico | igual, con `00000001R` | **M1** a **M4** | CE, CJ |
| tipoPrueba | igual, con `TAC` | **T1** a **T4** | CE, CJ |
| indicacionClinica | igual, con `Indicación ficticia` | **I1** a **I4** | CE, CJ |
| justificacion | igual, con `Justificación ficticia` | **J1** a **J4** | CE, CJ |
| prioridad | elegida / sin elegir | **P1** URGENTE / **P2** null | CE, CJ |
| cada | válida | **N1** 3 | CE |
| cada | mínimo y siguiente | **N2** 1, **N3** 2 | VL (límite, pesada) |
| cada | inválida: 0 / negativa / ausente | **N4** 0 / **N5** −1 / **N6** null | CE, VL (adyacente) / CE / CE, CJ |
| unidad | elegida / sin elegir | **U1** MESES / **U2** null | CE, CJ |
| fechaInicio | presente / ausente | **F1** 20/11/2026 / **F2** null | CE, CJ |
| fin | por repeticiones, válida | **E1** 4 | CE |
| fin | por repeticiones, mínimo y siguiente | **E2** 1, **E3** 2 | VL (límite, pesada) |
| fin | por repeticiones, inválida | **E4** 0, **E5** −3 | CE, VL (adyacente) / CE |
| fin | ninguno | **E6** los dos null | CE, CJ |
| fin | por fecha límite | **E7** 20/02/2027 | CE |
| fin | los dos criterios | **E8** 3 repeticiones y 20/02/2027 | CE, CJ |
| fin | los dos, con repeticiones inválidas | **E9** 0 repeticiones y 20/02/2027 | CJ |
| cliente | acepta | **C1** `(true, "Solicitud registrada.", "SEG-1", 2 repeticiones)` | CE |
| cliente | rechaza | **C2** `(false, "Solo un médico puede solicitar una prueba de seguimiento periódica.", null, null)` | CE |
| cliente | sin conexión | **C3** lanza `ErrorComunicacionException` | CE |
| cliente | respuesta nula | **C4** null ⚠ PX-3 | CJ |
| cliente | fallo no previsto | **C5** lanza `IllegalArgumentException` | CJ |

E8 se envía: el controlador solo comprueba que el formulario esté completo y que los números sean positivos («el resto de reglas las valida el servidor»).

Salidas: muestra las repeticiones (C1); error del servidor (C2); error de conexión (C3); error por respuesta nula (C4); excepción propagada (C5); un mensaje por cada campo inválido; error de formato (datos null).

### 4.10 CH y CU · `ClienteSeguimientosHttp`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos | con repeticiones | **Y1** `12345678Z`, `00000001R`, Mamografía, `Cribado (caso ficticio)`, `Programa de cribado (caso ficticio)`, PREFERENTE, 2, SEMANAS, 20/11/2026, 3, null | CE |
| datos | ausentes | **Y2** null | CJ |
| datos | con fecha límite | **Y3** `12345678Z`, `00000001R`, TAC, `Indicación ficticia`, `Justificación ficticia`, URGENTE, 1, MESES, 20/11/2026, null, 20/05/2027 | CE |
| respuesta | acepta | **H1** 201 con `SEG-1` y dos repeticiones | CE |
| respuesta | rechaza | **H2** 400, `{"correcto":false,"mensaje":"El tipo de prueba Radiografía no admite seguimiento periódico.","idSolicitud":null,"repeticiones":[]}` | CE |
| respuesta | no es JSON | **H3** 500, `Internal server error` | CE, CJ |
| respuesta | cuerpo vacío | **H4** 200, cadena vacía | CJ |
| respuesta | JSON nulo | **H5** 200, `null` ⚠ PX-3 | CJ |
| respuesta | otro JSON | **H6** 200, `{"otro":1}` | CJ |
| respuesta | fallo de red | **H7** `IOException` | CE |
| respuesta | hilo interrumpido | **H8** `InterruptedException` | CE |
| respuesta | sin lista de repeticiones | **H9** 400, `{"correcto":false,"mensaje":"Error"}` | CJ |
| urlServidor | sin barra final / con una / con varias | **U1** `http://localhost:7070` / **U2** `http://localhost:7070/` / **U3** `http://localhost:7070///` | CE / CE / CJ |
| urlServidor | ausente / no es una URI | **U4** null / **U5** `http://servidor malo` | CE, CJ |
| urlServidor | sin esquema http | **U6** `localhost:7070` (⚠ PX-4 al enviar) | CJ |
| http | presente / ausente | un `HttpClient` / null | CE, CJ |

Salidas de `solicitar`: resultado true, resultado false, `ErrorComunicacionException` por `IOException` y por `InterruptedException`. Salidas del constructor: objeto, `NullPointerException` e `IllegalArgumentException`.

### 4.11 VA, VB, VD, CF, CT y UT · vista

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| fechaInicio | vacía / en blanco | **W1** cadena vacía / **W2** tres espacios | CE, CJ |
| fechaInicio | válida / válida tras recortar | **W3** `20/11/2026` / **W4** `␣20/11/2026␣` | CE / CE, CJ |
| fechaInicio | otro formato | **W5** `2026-11-20` | CE, CJ |
| fechaInicio | día y mes mínimos / día 0 | **W6** `01/01/2027` / **W7** `00/01/2027` | VL (límite / adyacente) |
| fechaInicio | día anterior al máximo / máximo / 32 | **W8** `30/01/2027` / **W9** `31/01/2027` / **W10** `32/01/2027` | VL (pesada / límite / adyacente) |
| fechaInicio | mes anterior al máximo / máximo / 13 / 0 | **W11** `15/11/2027` / **W12** `15/12/2027` / **W13** `15/13/2027` / **W14** `15/00/2027` | VL (pesada / límite / adyacentes) |
| fechaInicio | anterior al último día de febrero / último | **W15** `27/02/2027` / **W16** `28/02/2027` | VL (pesada / límite) |
| fechaInicio | 29 de febrero en año no bisiesto | **W17** `29/02/2027` ⚠ PX-1 | VL (adyacente), CJ |
| fechaInicio | 29 de febrero en año bisiesto | **W18** `29/02/2028` | CE |
| fechaInicio | día que no existe en ese mes | **W19** `31/02/2027` ⚠ PX-1 | CJ |
| fechaInicio | cadena muy larga | **W20** 256 veces `1` | CJ |
| dniPaciente (D), dniMedico (M), indicación (I) y justificación (J), cada uno | con texto / vacío / con espacios en los extremos / muy largo | **1** `12345678Z`, `00000001R`, `Indicación ficticia`, `Justificación ficticia` / **2** cadena vacía / **3** el 1 con un espacio a cada lado / **4** 256 veces `x` | CE / CE, CJ / CE, CJ / CJ |
| tipoPrueba | elegido / sin elegir | **T1** TAC / **T2** null | CE, CJ |
| prioridad | cada valor | **P1** URGENTE, **P2** PREFERENTE, **P3** ORDINARIO (el inicial) | CE |
| cada | entero / con espacios / vacío | **Q1** `3` / **Q2** `␣3␣` / **Q3** cadena vacía | CE, CJ |
| cada | no es un entero | **Q4** `tres`, **Q8** `3,5` | CE, CJ |
| cada | máximo del tipo, siguiente y anterior | **Q5** `2147483647`, **Q6** `2147483648`, **Q9** `2147483646` | VL (límite, adyacente, pesada) |
| cada | entero negativo (lo rechaza el controlador) | **Q7** `-1` | CE |
| unidad | cada valor | **U1** SEMANAS, **U2** DIAS, **U3** MESES (la inicial) | CE |
| opción de fin | por repeticiones / por fecha límite | **O1** (la inicial) / **O2** | CE |
| repeticiones | entero / con espacios / vacío / no es un entero | **R1** `4` / **R2** `␣4␣` / **R3** cadena vacía / **R4** `tres` | CE, CJ |
| repeticiones | máximo del tipo y siguiente | **R5** `2147483647`, **R6** `2147483648` | VL (límite, adyacente) |
| fechaLimite | vacía / válida / con espacios / otro formato | **Z1** cadena vacía / **Z2** `20/11/2027` / **Z3** `␣20/11/2027␣` / **Z4** `20-11-2027` | CE, CJ |
| fechaLimite | fecha imposible | **Z5** `31/02/2027` ⚠ PX-1, **Z6** `29/02/2027` ⚠ PX-1 | CJ, VL (adyacente) |
| fechaLimite | 29 de febrero en año bisiesto | **Z7** `29/02/2028` | CE |
| accion (VB) | presente | una acción que anota que se ha ejecutado | CE |
| repeticion (VD) | presente / ausente / sin fecha | número 2 del 04/12/2026 / null / fecha null | CE / CJ / CJ |
| texto (CF) | ausente, vacío, en blanco | null; cadena vacía; tres espacios | CE, CJ |
| texto (CF) | válido, válido tras recortar | `20/11/2026`; `␣20/11/2026␣` | CE |
| texto (CF) | mal escrito, imposible | `2026-11-20`; `31/02/2027` ⚠ PX-1 | CE, CJ |
| fecha (CT) | ausente, presente | null; 20/11/2026 | CE, CJ |
| unidad (UT) | cada valor | DIAS, SEMANAS, MESES | CE |

- Los límites de día, mes y año bisiesto se prueban enteros en `fechaInicio`. `fechaLimite` usa el mismo método, así que solo lleva los valores que pueden delatar que se lee de otra forma (MINIMAX). Por lo mismo, los límites del entero se prueban enteros en `cada`.
- Con O1 el texto de la fecha límite no se lee, y con O2 no se lee el de repeticiones: «solo con el criterio de fin elegido».
- La vista no valida los textos: los recorta y los pasa. Salidas de VA: datos por repeticiones, datos por fecha límite, datos con nulos y null.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SS | 8 (D) × 5 (M) × 3 (G) × 5 (T) × 4 (C) × 8 (I) × 8 (J) × 4 (P) × 8 (N) × 4 (U) × 7 (F) × 3 (K) × 21 (E) × 2 (B) = 17.340.825.600, más `datos` null | 17.340.825.601 |
| SC | 2 × 2 × 2 × 2 | 16 |
| SI / SP | 2 × 2 / 3 × 2 | 4 (3 posibles) / 6 (5 posibles): con null no puede haber solicitudes |
| PF | 5 × 4 × 3 × 4 | 240 |
| CS / CK | 2 × 6 / 2 | 12 / 2 |
| MG / MI / MP | 2 × 3 / 3 × 2 / 4 × 3 | 6 / 6 / 12 |
| KE / KA / RM / RC | 11 / 11 / 5 × 3 / 3, más el constructor sin parámetros | 11 / 11 / 15 / 4 |
| SO / RS / RE / RL | una variable cada uno | 4 / 4 / 2 / 4 |
| CA | 4 (A) × 4 (M) × 4 (T) × 4 (I) × 4 (J) × 2 (P) × 6 (N) × 2 (U) × 2 (F) × 9 (E) × 5 (C) = 2.211.840, más datos null | 2.211.841 |
| CC | 2 × 2 | 4 |
| CH / CU | 3 × 9 / 6 × 2 | 27 / 12 |
| VA | 20 (W) × 4 (D) × 4 (M) × 2 (T) × 4 (I) × 4 (J) × 3 (P) × 9 (Q) × 3 (U) × 2 (O) × 6 (R) × 7 (Z) | 69.672.960 |
| VB / VD / CF / CT / UT | una variable cada uno | 1 / 3 / 7 / 2 / 3 |

---

## 6. Each use

El mínimo de each use es el número de valores de la variable que más tiene (21 en SS). Con ese mínimo, varios valores inválidos irían en el mismo caso y el primero ocultaría a los demás. Por eso **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos.

### 6.1 SS

- Precondiciones: el reloj, el registro, el catálogo y el repositorio están como indican K, G, C y B. El repositorio no tiene solicitudes.
- Postcondiciones: **PC1**, el repositorio contiene solo la solicitud devuelta; **PC2**, no se guarda nada.
- Oráculo de `OK(n): primera → última`: la solicitud devuelta lleva los datos esperados, campo a campo (DNI recortados y en mayúsculas, textos recortados, y solo el criterio de fin indicado); su id empieza por `SEG-`; tiene `n` repeticiones numeradas de 1 a `n`, con id `<id>-<número>`, el id de la solicitud y estado `PENDIENTE_CITA`; la primera y la última fecha son las indicadas.
- Oráculo de `DI(campo)`: `DatosSeguimientoInvalidosException` cuyo mensaje nombra el campo. `DI(tipoPrueba)` acepta también «tipo de prueba»; `DI(fin)`, que nombre `numeroRepeticiones`, `fechaLimite` o «repeticiones»; y `DI(fechas)` acepta cualquier mensaje, porque el código no tenía ninguno para ese error.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-EU-01 | Fin por repeticiones | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | ◐ `ServicioSolicitudSeguimientoImplTest.conNumeroDeRepeticionesGeneraUnaPendientePorRepeticion` (faltan los demás campos y PC1 completa) |
| SS-EU-02 | Normaliza DNI y textos; mínimos | D2 M2 G1 T2 C1 I2 J2 P2 N2 U3 F3 K2 E2 B1 | OK(1): 18/11/2026 | PC1 | ◐ `ServicioSolicitudSeguimientoImplTest.guardaLosDatosDeLaSolicitudNormalizados` (faltan las repeticiones) |
| SS-EU-03 | Límite que coincide con la 3.ª fecha | D1 M1 G1 T1 C1 I1 J1 P3 N3 U2 F3 K2 E15 B1 | OK(3): 18/11/2026 → 16/12/2026 | PC1 | ◐ `ServicioSolicitudSeguimientoImplTest.conFechaLimiteIncluyeLaFechaLimiteSiCoincide` (faltan los demás campos y PC1) |
| SS-EU-04 | 100 repeticiones por número | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E5 B1 | OK(100): 18/11/2026 → 18/08/2051 | PC1 | ◐ `ServicioSolicitudSeguimientoImplTest.permiteExactamenteElMaximoDeRepeticiones` (solo comprueba cuántas) |
| SS-EU-05 | 100 repeticiones por fecha límite | D1 M1 G1 T1 C1 I1 J1 P3 N2 U1 F3 K2 E18 B1 | OK(100): 18/11/2026 → 25/02/2027 | PC1 | ◐ `ServicioSolicitudSeguimientoImplTest.permiteExactamenteElMaximoDeRepeticiones` (solo comprueba cuántas) |
| SS-EU-06 | Textos de 1 carácter; empieza hoy con reloj H−1 | D1 M1 G1 T1 C1 I3 J3 P1 N2 U1 F2 K1 E3 B1 | OK(2): 17/11/2026 → 18/11/2026 | PC1 | ✘ |
| SS-EU-07 | Textos muy largos; empieza hoy con reloj H+1; 99 repeticiones | D1 M1 G1 T1 C1 I8 J8 P3 N3 U2 F4 K3 E4 B1 | OK(99): 19/11/2026 → 22/08/2030 | PC1 | ✘ |
| SS-EU-08 | Fin de mes; límite justo antes de la 3.ª fecha | D1 M1 G1 T1 C1 I1 J1 P3 N2 U3 F7 K2 E16 B1 | OK(2): 31/01/2027 → 28/02/2027 | PC1 | ✘ |
| SS-EU-09 | Límite mínimo | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E11 B1 | OK(1): 18/11/2026 | PC1 | ✘ |
| SS-EU-10 | Límite siguiente al mínimo, con repeticiones diarias | D1 M1 G1 T1 C1 I1 J1 P3 N2 U1 F3 K2 E12 B1 | OK(3): 18/11/2026 → 20/11/2026 | PC1 | ✘ |
| SS-EU-11 | 99 repeticiones por fecha límite | D1 M1 G1 T1 C1 I1 J1 P3 N2 U1 F3 K2 E17 B1 | OK(99): 18/11/2026 → 24/02/2027 | PC1 | ✘ |
| SS-EU-12 | Límite justo antes de la 101.ª fecha | D1 M1 G1 T1 C1 I1 J1 P3 N2 U2 F3 K2 E19 B1 | OK(100): 18/11/2026 → 11/10/2028 | PC1 | ✘ |
| SS-EU-13 | `cada` máximo, sin desbordar | D1 M1 G1 T1 C1 I1 J1 P3 N7 U1 F3 K2 E3 B1 | OK(2): 18/11/2026 → +5881637-05-28 | PC1 | ✘ |
| SS-EU-14 | DNI del paciente null | D3 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-15 | DNI del paciente vacío | D4 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) | PC2 | ✘ |
| SS-EU-16 | DNI del paciente en blanco | D5 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioEnBlanco` (falta PC2) |
| SS-EU-17 | DNI del paciente con solo un carácter de control | D6 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) ⚠ PX-2 | PC2 | ✘ |
| SS-EU-18 | DNI del paciente con letra incorrecta | D7 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) ⚠ PX-6 | PC2 | ✘ |
| SS-EU-19 | DNI del paciente que no es un DNI | D8 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) ⚠ PX-6 | PC2 | ✘ |
| SS-EU-20 | DNI del médico null | D1 M3 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniMedico) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-21 | DNI del médico vacío | D1 M4 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniMedico) | PC2 | ✘ |
| SS-EU-22 | DNI del médico en blanco | D1 M5 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniMedico) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioEnBlanco` (falta PC2) |
| SS-EU-23 | No es médico | D1 M1 G2 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | UNM | PC2 | ✔ `ServicioSolicitudSeguimientoImplTest.rechazaUsuarioQueNoEsMedico` |
| SS-EU-24 | El registro de médicos falla | D1 M1 G3 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | ISE | PC2 | ✘ |
| SS-EU-25 | Tipo null | D1 M1 G1 T3 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(tipoPrueba) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-26 | Tipo vacío | D1 M1 G1 T4 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(tipoPrueba) | PC2 | ✘ |
| SS-EU-27 | Tipo en blanco | D1 M1 G1 T5 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(tipoPrueba) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioEnBlanco` (falta PC2) |
| SS-EU-28 | El tipo no existe | D1 M1 G1 T1 C2 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(tipoPrueba) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaTipoDePruebaQueNoExiste` (falta PC2) |
| SS-EU-29 | El tipo no admite seguimiento | D1 M1 G1 T1 C3 I1 J1 P3 N1 U3 F3 K2 E1 B1 | TSS | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaTipoDePruebaQueNoAdmiteSeguimiento` (falta PC2) |
| SS-EU-30 | El catálogo falla | D1 M1 G1 T1 C4 I1 J1 P3 N1 U3 F3 K2 E1 B1 | ISE | PC2 | ✘ |
| SS-EU-31 | Indicación null | D1 M1 G1 T1 C1 I4 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-32 | Indicación vacía | D1 M1 G1 T1 C1 I5 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) | PC2 | ✘ |
| SS-EU-33 | Indicación en blanco | D1 M1 G1 T1 C1 I6 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioEnBlanco` (falta PC2) |
| SS-EU-34 | Indicación con solo un carácter de control | D1 M1 G1 T1 C1 I7 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) ⚠ PX-2 | PC2 | ✘ |
| SS-EU-35 | Justificación null | D1 M1 G1 T1 C1 I1 J4 P3 N1 U3 F3 K2 E1 B1 | DI(justificacion) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-36 | Justificación vacía | D1 M1 G1 T1 C1 I1 J5 P3 N1 U3 F3 K2 E1 B1 | DI(justificacion) | PC2 | ✘ |
| SS-EU-37 | Justificación en blanco | D1 M1 G1 T1 C1 I1 J6 P3 N1 U3 F3 K2 E1 B1 | DI(justificacion) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioEnBlanco` (falta PC2) |
| SS-EU-38 | Justificación con solo un carácter de control | D1 M1 G1 T1 C1 I1 J7 P3 N1 U3 F3 K2 E1 B1 | DI(justificacion) ⚠ PX-2 | PC2 | ✘ |
| SS-EU-39 | Prioridad null | D1 M1 G1 T1 C1 I1 J1 P4 N1 U3 F3 K2 E1 B1 | DI(prioridad) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-40 | `cada` es 0 | D1 M1 G1 T1 C1 I1 J1 P3 N4 U1 F3 K2 E1 B1 | DI(cada) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaPeriodicidadCero` (falta PC2) |
| SS-EU-41 | `cada` negativo | D1 M1 G1 T1 C1 I1 J1 P3 N5 U2 F3 K2 E1 B1 | DI(cada) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaPeriodicidadNegativa` (falta PC2) |
| SS-EU-42 | `cada` null | D1 M1 G1 T1 C1 I1 J1 P3 N6 U3 F3 K2 E1 B1 | DI(cada) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-43 | `cada` mínimo del tipo | D1 M1 G1 T1 C1 I1 J1 P3 N8 U3 F3 K2 E1 B1 | DI(cada) | PC2 | ✘ |
| SS-EU-44 | Unidad null | D1 M1 G1 T1 C1 I1 J1 P3 N1 U4 F3 K2 E1 B1 | DI(unidad) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-45 | Fecha de inicio null | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F5 K2 E1 B1 | DI(fechaInicio) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaCampoObligatorioNulo` (falta PC2) |
| SS-EU-46 | Fecha de inicio de ayer | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F2 K2 E1 B1 | DI(fechaInicio) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaFechaDeInicioAnteriorAHoy` (falta PC2) |
| SS-EU-47 | La fecha de inicio es pasada porque el reloj está en H+1 | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K3 E1 B1 | DI(fechaInicio) | PC2 | ✘ |
| SS-EU-48 | Más de 100 repeticiones | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E6 B1 | DI(fin) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaNumeroDeRepeticionesMayorQueElMaximo` (falta PC2) |
| SS-EU-49 | 0 repeticiones | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E7 B1 | DI(fin) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaNumeroDeRepeticionesMenorQueUno` (falta PC2) |
| SS-EU-50 | Repeticiones negativas | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E8 B1 | DI(fin) | PC2 | ✘ |
| SS-EU-51 | Ningún criterio de fin | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E9 B1 | DI(fin) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaNingunCriterioDeFin` (falta PC2) |
| SS-EU-52 | Los dos criterios de fin | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E10 B1 | DI(fin) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaAmbosCriteriosDeFin` (falta PC2) |
| SS-EU-53 | Límite igual al inicio | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E13 B1 | DI(fin) | PC2 | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaFechaLimiteIgualALaDeInicio` (falta PC2) |
| SS-EU-54 | Límite anterior al inicio | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E14 B1 | DI(fin) | PC2 | ✘ |
| SS-EU-55 | Límite en la 101.ª fecha | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E20 B1 | DI(fin) | PC2 | ✘ |
| SS-EU-56 | Límite en la última fecha posible | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E21 B1 | DI(fin) | PC2 | ✘ |
| SS-EU-57 | Última fecha posible: una sola repetición, que sí existe | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F6 K2 E2 B1 | OK(1): +999999999-12-31 ⚠ PX-5 | PC1 | ✘ |
| SS-EU-58 | Última fecha posible: 4 repeticiones, que no existen | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F6 K2 E1 B1 | DI(fechas) ⚠ PX-5 | PC2 | ✘ |
| SS-EU-59 | `cada` máximo en meses: la fecha se desborda | D1 M1 G1 T1 C1 I1 J1 P3 N7 U3 F3 K2 E5 B1 | DI(fechas) ⚠ PX-5 | PC2 | ✘ |
| SS-EU-60 | El repositorio falla al guardar | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B2 | ISE | PC2 | ✘ |
| SS-EU-61 | Datos null | `datos` null | `DatosSeguimientoInvalidosException` | PC2 | ✔ `ServicioSolicitudSeguimientoImplTest.rechazaDatosNulos` (sin datos no hay nada que guardar) |

### 6.2 SC

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SC-EU-01 | Creación correcta | S1 C1 M1 R1 | objeto creado | ✔ `ServicioSolicitudSeguimientoImplTest.crearServicio` (lo usan todos sus tests) |
| SC-EU-02 | Repositorio obligatorio | S2 C1 M1 R1 | `NullPointerException` | ✔ `ServicioSolicitudSeguimientoImplTest.constructorRechazaDependenciasNulas` |
| SC-EU-03 | Catálogo obligatorio | S1 C2 M1 R1 | `NullPointerException` | ✔ `ServicioSolicitudSeguimientoImplTest.constructorRechazaDependenciasNulas` |
| SC-EU-04 | Registro obligatorio | S1 C1 M2 R1 | `NullPointerException` | ✔ `ServicioSolicitudSeguimientoImplTest.constructorRechazaDependenciasNulas` |
| SC-EU-05 | Reloj obligatorio | S1 C1 M1 R2 | `NullPointerException` | ✔ `ServicioSolicitudSeguimientoImplTest.constructorRechazaDependenciasNulas` |

El constructor de tres parámetros delega en este con el reloj del sistema; lo ejecuta el mismo test.

### 6.3 PF

Precondición: periodicidad con los valores N y U. Sin postcondiciones: no cambia nada.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| PF-EU-01 | Índice 0: la fecha de inicio | A1 O1 N1 U1 | 01/12/2026 | ✘ |
| PF-EU-02 | Días | A1 O4 N1 U1 | 24/09/2027 | ✘ |
| PF-EU-03 | Semanas | A1 O3 N1 U2 | 12/01/2027 | ✘ |
| PF-EU-04 | Meses, mes corto | A2 O2 N2 U3 | 28/02/2027 | ✔ `PeriodicidadSeguimientoTest.losMesesSeCalculanDesdeElInicioSinArrastrarElFinDeMes` |
| PF-EU-05 | Meses, febrero bisiesto | A3 O2 N2 U3 | 29/02/2028 | ✘ |
| PF-EU-06 | Inicio null | A4 O2 N1 U1 | `NullPointerException` | ✘ |
| PF-EU-07 | Última fecha posible, índice 0 | A5 O1 N1 U1 | +999999999-12-31 | ✘ |
| PF-EU-08 | Última fecha posible, índice 1 | A5 O2 N1 U1 | `DateTimeException` | ✘ |
| PF-EU-09 | `cada` máximo: no se desborda al multiplicar | A1 O3 N3 U1 | +11761247-12-19 | ✘ |
| PF-EU-10 | Unidad null | A1 O2 N1 U4 | `NullPointerException` | ✘ |

### 6.4 CA

Precondición: vista y cliente falsos que responden según los códigos. Oráculo:

- `REP`: muestra el mensaje y las repeticiones del servidor, y no muestra error. El cliente recibe los datos de la vista, una vez.
- `RECHAZO`: muestra el mensaje del servidor como error. `SIN_CONEXION`: muestra `MENSAJE_SIN_CONEXION`. `ERROR`: muestra un error, sin excepción. `IAE`: `IllegalArgumentException` propagada. En los cuatro, no muestra repeticiones.
- `ERR(campo)`: muestra el mensaje de ese campo y **no llama al cliente**. Los mensajes son los del apartado 1.7; `fin` es `MENSAJE_SIN_FIN` (E6) o «El número de repeticiones debe ser mayor que 0.» (E4, E5 y E9), y `periodicidad`, «Indique cada cuánto se repite la prueba.» (N6 o U2) o «La periodicidad debe ser un número mayor que 0.» (N4 o N5).

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-EU-01 | Solicitud por repeticiones | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | REP | ✔ `ControladorSolicitarSeguimientoImplTest.solicitudCorrectaConRepeticionesMuestraElMensajeYLasRepeticiones` |
| CA-EU-02 | Solicitud por fecha límite | A1 M1 T1 I1 J1 P1 N1 U1 F1 E7 C1 | REP | ◐ `ControladorSolicitarSeguimientoImplTest.solicitudCorrectaConFechaLimiteSeEnvia` (faltan el mensaje y los demás campos) |
| CA-EU-03 | El servidor la rechaza | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C2 | RECHAZO | ✔ `ControladorSolicitarSeguimientoImplTest.rechazoDelServidorMuestraSuMensajeTalCual` |
| CA-EU-04 | Sin conexión | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C3 | SIN_CONEXION | ✔ `ControladorSolicitarSeguimientoImplTest.sinConexionMuestraMensajeSinDetallesTecnicos` |
| CA-EU-05 | Respuesta nula | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C4 | ERROR ⚠ PX-3 | ✘ |
| CA-EU-06 | Fallo no previsto | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C5 | IAE | ✘ |
| CA-EU-07 | Periodicidad y repeticiones mínimas | A1 M1 T1 I1 J1 P1 N2 U1 F1 E2 C1 | REP | ✘ |
| CA-EU-08 | Periodicidad siguiente al mínimo, 4 repeticiones | A1 M1 T1 I1 J1 P1 N3 U1 F1 E1 C1 | REP | ✘ |
| CA-EU-09 | Los dos criterios: se envía y decide el servidor | A1 M1 T1 I1 J1 P1 N1 U1 F1 E8 C2 | RECHAZO | ✘ |
| CA-EU-10 | DNI del paciente null | A2 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | ✘ |
| CA-EU-11 | DNI del paciente vacío | A3 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | ✘ |
| CA-EU-12 | DNI del paciente en blanco | A4 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | ✔ `ControladorSolicitarSeguimientoImplTest.dniPacienteVacioNoLlamaAlServidor` |
| CA-EU-13 | DNI del médico null | A1 M2 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniMedico) | ✘ |
| CA-EU-14 | DNI del médico vacío | A1 M3 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniMedico) | ✔ `ControladorSolicitarSeguimientoImplTest.dniMedicoVacioNoLlamaAlServidor` |
| CA-EU-15 | DNI del médico en blanco | A1 M4 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniMedico) | ✘ |
| CA-EU-16 | Tipo null | A1 M1 T2 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(tipoPrueba) | ✔ `ControladorSolicitarSeguimientoImplTest.tipoPruebaSinSeleccionarNoLlamaAlServidor` |
| CA-EU-17 | Tipo vacío | A1 M1 T3 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(tipoPrueba) | ✘ |
| CA-EU-18 | Tipo en blanco | A1 M1 T4 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(tipoPrueba) | ✘ |
| CA-EU-19 | Indicación null | A1 M1 T1 I2 J1 P1 N1 U1 F1 E3 C1 | ERR(indicacion) | ✘ |
| CA-EU-20 | Indicación vacía | A1 M1 T1 I3 J1 P1 N1 U1 F1 E3 C1 | ERR(indicacion) | ✔ `ControladorSolicitarSeguimientoImplTest.indicacionVaciaNoLlamaAlServidor` |
| CA-EU-21 | Indicación en blanco | A1 M1 T1 I4 J1 P1 N1 U1 F1 E3 C1 | ERR(indicacion) | ✘ |
| CA-EU-22 | Justificación null | A1 M1 T1 I1 J2 P1 N1 U1 F1 E3 C1 | ERR(justificacion) | ✔ `ControladorSolicitarSeguimientoImplTest.justificacionVaciaNoLlamaAlServidor` |
| CA-EU-23 | Justificación vacía | A1 M1 T1 I1 J3 P1 N1 U1 F1 E3 C1 | ERR(justificacion) | ✘ |
| CA-EU-24 | Justificación en blanco | A1 M1 T1 I1 J4 P1 N1 U1 F1 E3 C1 | ERR(justificacion) | ✘ |
| CA-EU-25 | Prioridad sin elegir | A1 M1 T1 I1 J1 P2 N1 U1 F1 E3 C1 | ERR(prioridad) | ✔ `ControladorSolicitarSeguimientoImplTest.prioridadSinSeleccionarNoLlamaAlServidor` |
| CA-EU-26 | Periodicidad 0 | A1 M1 T1 I1 J1 P1 N4 U1 F1 E3 C1 | ERR(periodicidad) | ✔ `ControladorSolicitarSeguimientoImplTest.periodicidadCeroONegativaNoLlamaAlServidor` |
| CA-EU-27 | Periodicidad negativa | A1 M1 T1 I1 J1 P1 N5 U1 F1 E3 C1 | ERR(periodicidad) | ✔ `ControladorSolicitarSeguimientoImplTest.periodicidadCeroONegativaNoLlamaAlServidor` |
| CA-EU-28 | Periodicidad sin escribir | A1 M1 T1 I1 J1 P1 N6 U1 F1 E3 C1 | ERR(periodicidad) | ✔ `ControladorSolicitarSeguimientoImplTest.periodicidadVaciaNoLlamaAlServidor` |
| CA-EU-29 | Unidad sin elegir | A1 M1 T1 I1 J1 P1 N1 U2 F1 E3 C1 | ERR(periodicidad) | ✘ |
| CA-EU-30 | Fecha de inicio sin escribir | A1 M1 T1 I1 J1 P1 N1 U1 F2 E3 C1 | ERR(fechaInicio) | ✔ `ControladorSolicitarSeguimientoImplTest.fechaDeInicioVaciaNoLlamaAlServidor` |
| CA-EU-31 | 0 repeticiones | A1 M1 T1 I1 J1 P1 N1 U1 F1 E4 C1 | ERR(fin) | ✔ `ControladorSolicitarSeguimientoImplTest.numeroDeRepeticionesCeroNoLlamaAlServidor` |
| CA-EU-32 | Repeticiones negativas | A1 M1 T1 I1 J1 P1 N1 U1 F1 E5 C1 | ERR(fin) | ✘ |
| CA-EU-33 | Ningún criterio de fin | A1 M1 T1 I1 J1 P1 N1 U1 F1 E6 C1 | ERR(fin) | ✔ `ControladorSolicitarSeguimientoImplTest.sinCriterioDeFinNoLlamaAlServidor` |
| CA-EU-34 | Los dos criterios, con 0 repeticiones | A1 M1 T1 I1 J1 P1 N1 U1 F1 E9 C1 | ERR(fin) | ✘ |
| CA-EU-35 | Número o fecha mal escritos | datos null | muestra `MENSAJE_FORMATO_INCORRECTO`; no llama al cliente | ✔ `ControladorSolicitarSeguimientoImplTest.numeroOFechaMalEscritosNoLlamanAlServidor` |

### 6.5 VA

Precondición: ventana recién creada, con los campos rellenos según los códigos. `DATOS`: los textos recortados, los valores elegidos, los números y fechas leídos, y solo el criterio de fin elegido; los campos vacíos, null. `NULO`: devuelve null. Postcondición: los campos no cambian.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VA-EU-01 | Formulario recién abierto | W1 D2 M2 T2 I2 J2 P3 Q3 U3 O1 R3 Z1 | DATOS | ◐ `VentanaSolicitarSeguimientoTest.camposNumericosVaciosSeEnvianComoNulos` (faltan los textos y la fecha límite) |
| VA-EU-02 | Fecha en blanco y textos muy largos | W2 D4 M4 T1 I4 J4 P2 Q2 U2 O1 R1 Z1 | DATOS | ✘ |
| VA-EU-03 | Por repeticiones, aunque haya fecha límite escrita | W3 D3 M1 T1 I3 J1 P1 Q1 U1 O1 R2 Z2 | DATOS | ✔ `VentanaSolicitarSeguimientoTest.conRepeticionesSoloEnviaElNumeroDeRepeticiones` |
| VA-EU-04 | Fecha de inicio y límite con espacios | W4 D1 M3 T1 I1 J3 P1 Q1 U1 O2 R1 Z3 | DATOS | ✘ |
| VA-EU-05 | Otro formato de fecha | W5 D2 M2 T2 I2 J2 P3 Q3 U3 O1 R3 Z1 | NULO | ✔ `VentanaSolicitarSeguimientoTest.fechaMalEscritaDevuelveNulo` |
| VA-EU-06 | Día y mes mínimos; enteros máximos | W6 D1 M1 T1 I1 J1 P1 Q5 U1 O1 R5 Z1 | DATOS | ✘ |
| VA-EU-07 | Día 0 | W7 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-08 | Día anterior al máximo; entero anterior al máximo | W8 D1 M1 T1 I1 J1 P1 Q9 U1 O1 R1 Z1 | DATOS | ✘ |
| VA-EU-09 | Día máximo; entero negativo | W9 D1 M1 T1 I1 J1 P1 Q7 U1 O1 R1 Z1 | DATOS | ✘ |
| VA-EU-10 | Día 32 | W10 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-11 | Mes anterior al máximo; por fecha límite bisiesta | W11 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R1 Z7 | DATOS | ✘ |
| VA-EU-12 | Mes máximo; repeticiones mal escritas que no se leen | W12 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R4 Z2 | DATOS | ✘ |
| VA-EU-13 | Mes 13 | W13 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-14 | Mes 0 | W14 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-15 | Anterior al último de febrero; fecha límite mal escrita que no se lee | W15 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z4 | DATOS | ✘ |
| VA-EU-16 | Último de febrero; repeticiones sin escribir | W16 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R3 Z1 | DATOS | ✘ |
| VA-EU-17 | 29 de febrero en año no bisiesto | W17 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO ⚠ PX-1 | ✘ |
| VA-EU-18 | 29 de febrero en año bisiesto; por fecha límite, sin escribirla | W18 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R1 Z1 | DATOS | ✘ |
| VA-EU-19 | 31 de febrero | W19 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO ⚠ PX-1 | ✘ |
| VA-EU-20 | Fecha muy larga | W20 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-21 | `cada` no es un número | W1 D2 M2 T2 I2 J2 P3 Q4 U3 O1 R3 Z1 | NULO | ✔ `VentanaSolicitarSeguimientoTest.numeroMalEscritoDevuelveNulo` |
| VA-EU-22 | `cada` mayor que el máximo | W3 D1 M1 T1 I1 J1 P1 Q6 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-23 | `cada` con decimales | W3 D1 M1 T1 I1 J1 P1 Q8 U1 O1 R1 Z1 | NULO | ✘ |
| VA-EU-24 | Repeticiones que no son un número | W3 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R4 Z1 | NULO | ✘ |
| VA-EU-25 | Repeticiones mayores que el máximo | W3 D1 M1 T1 I1 J1 P1 Q1 U1 O1 R6 Z1 | NULO | ✘ |
| VA-EU-26 | Fecha límite con otro formato | W3 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R1 Z4 | NULO | ✘ |
| VA-EU-27 | Fecha límite 31 de febrero | W3 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R1 Z5 | NULO ⚠ PX-1 | ✘ |
| VA-EU-28 | Fecha límite 29 de febrero en año no bisiesto | W3 D1 M1 T1 I1 J1 P1 Q1 U1 O2 R1 Z6 | NULO ⚠ PX-1 | ✘ |
| VA-EU-29 | Por fecha límite, aunque haya repeticiones escritas | W3 D3 M1 T1 I3 J1 P1 Q1 U1 O2 R1 Z2 | DATOS | ◐ `VentanaSolicitarSeguimientoTest.conFechaLimiteSoloEnviaLaFechaLimite` (faltan los demás campos) |

### 6.6 Unidades con una sola variable

Con una variable, each use es el conjunto completo de valores y no hay pares.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| CK-EU-01 | Constructor correcto | servicio presente | objeto creado que usa ese servicio | — | ✔ `ControladorSolicitudSeguimientoTest.solicitudConRepeticionesDevuelveResultadoCorrecto` |
| CK-EU-02 | Servicio obligatorio | servicio null | `NullPointerException` | no se crea | ✘ |
| KE-EU-01 | Existe: Radiografía | `Radiografía` | true | — | ✘ |
| KE-EU-02 | Existe: Ecografía | `Ecografía` | true | — | ✘ |
| KE-EU-03 | Existe: Mamografía | `Mamografía` | true | — | ✘ |
| KE-EU-04 | Existe: TAC | `TAC` | true | — | ✘ |
| KE-EU-05 | Existe: Resonancia magnética | `Resonancia magnética` | true | — | ✘ |
| KE-EU-06 | Espacios y minúsculas | `␣tac␣` | true | — | ✔ `SimuladosSeguimientoTest.elCatalogoReconoceLosTiposSinDistinguirMayusculasNiEspacios` |
| KE-EU-07 | Mayúsculas con tilde | `RESONANCIA MAGNÉTICA` | true | — | ✔ `SimuladosSeguimientoTest.elCatalogoReconoceLosTiposSinDistinguirMayusculasNiEspacios` |
| KE-EU-08 | No existe | `Gammagrafía` | false | — | ✔ `SimuladosSeguimientoTest.elCatalogoReconoceLosTiposSinDistinguirMayusculasNiEspacios` |
| KE-EU-09 | Sin tilde | `Radiografia` | false | — | ✘ |
| KE-EU-10 | Vacío | cadena vacía | false | — | ✘ |
| KE-EU-11 | Null | null | false | — | ✔ `SimuladosSeguimientoTest.elCatalogoReconoceLosTiposSinDistinguirMayusculasNiEspacios` |
| KA-EU-01 | No admite: Radiografía | `Radiografía` | false | — | ✔ `SimuladosSeguimientoTest.laMamografiaAdmiteSeguimientoYLaRadiografiaNo` |
| KA-EU-02 | Admite: Ecografía | `Ecografía` | true | — | ✔ `SimuladosSeguimientoTest.laMamografiaAdmiteSeguimientoYLaRadiografiaNo` |
| KA-EU-03 | Admite: Mamografía | `Mamografía` | true | — | ✔ `SimuladosSeguimientoTest.laMamografiaAdmiteSeguimientoYLaRadiografiaNo` |
| KA-EU-04 | Admite: TAC | `TAC` | true | — | ✘ |
| KA-EU-05 | Admite: Resonancia magnética | `Resonancia magnética` | true | — | ✘ |
| KA-EU-06 | Espacios y minúsculas | `␣tac␣` | true | — | ✘ |
| KA-EU-07 | Mayúsculas con tilde | `RESONANCIA MAGNÉTICA` | true | — | ✘ |
| KA-EU-08 | No existe | `Gammagrafía` | false | — | ✔ `SimuladosSeguimientoTest.laMamografiaAdmiteSeguimientoYLaRadiografiaNo` |
| KA-EU-09 | Sin tilde | `Radiografia` | false | — | ✘ |
| KA-EU-10 | Vacío | cadena vacía | false | — | ✘ |
| KA-EU-11 | Null | null | false | — | ✘ |
| RC-EU-01 | Conjunto presente | `{11111111H}` | reconoce a ese médico y no a `00000001R` | cambiar el conjunto original no afecta | ◐ `SimuladosSeguimientoTest.elRegistroAdmiteOtrosMedicos` (faltan el otro médico y la copia) |
| RC-EU-02 | Conjunto null | null | `NullPointerException` | no se crea | ✘ |
| RC-EU-03 | Conjunto con un null | `{null}` | `NullPointerException` | no se crea | ✘ |
| RC-EU-04 | Sin parámetros | — | reconoce a `00000001R` y `00000002W` | — | ✔ `SimuladosSeguimientoTest.elRegistroReconoceLosMedicosFicticios` |
| SO-EU-01 | Lista con elementos | dos repeticiones | las mismas dos | cambiar la lista original no afecta; la del record no se puede modificar | ✘ |
| SO-EU-02 | Lista vacía | lista vacía | lista vacía | — | ✘ |
| SO-EU-03 | Lista null | null | `NullPointerException` | no se crea | ✘ |
| SO-EU-04 | Lista con un null | lista con un null | `NullPointerException` | no se crea | ✘ |
| RS-EU-01 | Lista con elementos (servidor) | dos repeticiones | las mismas dos | cambiar la lista original no afecta; la del record no se puede modificar | ✘ |
| RS-EU-02 | Lista vacía (servidor) | lista vacía | lista vacía | — | ✘ |
| RS-EU-03 | Lista null (servidor) | null | lista vacía | — | ✘ |
| RS-EU-04 | Lista con un null (servidor) | lista con un null | `NullPointerException` | no se crea | ✘ |
| RE-EU-01 | Error con mensaje | `Error ficticio` | `(false, "Error ficticio", null, lista vacía)` | — | ✘ |
| RE-EU-02 | Error sin mensaje | null | `(false, null, null, lista vacía)` | — | ✘ |
| RL-EU-01 | Lista con elementos (cliente) | dos repeticiones | las mismas dos | cambiar la lista original no afecta; la del record no se puede modificar | ✘ |
| RL-EU-02 | Lista vacía (cliente) | lista vacía | lista vacía | — | ✘ |
| RL-EU-03 | Lista null (cliente) | null | lista vacía | — | ✔ `ClienteSeguimientosHttpTest.sinListaDeRepeticionesDevuelveListaVacia` |
| RL-EU-04 | Lista con un null (cliente) | lista con un null | `NullPointerException` | no se crea | ✘ |
| VB-EU-01 | El botón ejecuta la acción | acción presente; se pulsa el botón | la acción se ejecuta | — | ✔ `VentanaSolicitarSeguimientoTest.pulsarElBotonEjecutaLaAccionDelControlador` |
| VD-EU-01 | Repetición presente | número 2, 04/12/2026 | `Nº 2 · 04/12/2026` | — | ✔ `VentanaSolicitarSeguimientoTest.describeCadaRepeticionConNumeroYFecha` |
| VD-EU-02 | Repetición null | null | `NullPointerException` | — | ✘ |
| VD-EU-03 | Repetición sin fecha | fecha null | `NullPointerException` | — | ✘ |
| CF-EU-01 | Texto null | null | null | — | ✘ |
| CF-EU-02 | Texto vacío | cadena vacía | null | — | ✘ |
| CF-EU-03 | Texto en blanco | tres espacios | null | — | ✘ |
| CF-EU-04 | Texto válido | `20/11/2026` | 20/11/2026 | — | ✘ |
| CF-EU-05 | Texto válido con espacios | `␣20/11/2026␣` | 20/11/2026 | — | ✘ |
| CF-EU-06 | Texto mal escrito | `2026-11-20` | null | — | ✘ |
| CF-EU-07 | Fecha imposible | `31/02/2027` | null ⚠ PX-1 | — | ✘ |
| CT-EU-01 | Fecha null | null | cadena vacía | — | ✘ |
| CT-EU-02 | Fecha presente | 20/11/2026 | `20/11/2026` | — | ✘ |
| UT-EU-01 | Días | DIAS | `días` | — | ✘ |
| UT-EU-02 | Semanas | SEMANAS | `semanas` | — | ✘ |
| UT-EU-03 | Meses | MESES | `meses` | — | ✘ |

Precondición de VB, CF y CT: ventana recién creada. CF y CT se comprueban en los dos campos de fecha.

### 6.7 Unidades con dos variables

En ellas cada par es una combinación completa, así que pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.7 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| SI | SI-PW-01 y 03 | 2 |
| SP | SP-PW-01, 04 y 05 | 3 |
| CS | CS-PW-01 a 06 y 08 | 7 |
| MG | MG-PW-01, 02, 03 y 04 | 4 |
| MI | MI-PW-02, 03 y 06 | 3 |
| MP | MP-PW-02, 06, 07 y 12 | 4 |
| RM | RM-PW-01, 03, 04, 07, 11 y 13 | 6 |
| CC | CC-PW-01 a 03 | 3 |
| CH | CH-PW-01, 02, 03, 05, 07, 08, 09, 13 y 24 | 9 |
| CU | CU-PW-01 a 07 | 7 |

---

## 7. Pairwise

### 7.1 SS

**Construcción.** El algoritmo usado es de crecimiento por parámetros (**IPO**, *In-Parameter-Order*): se cubren primero los pares de dos variables y después se añade una variable cada vez.

1. Se ordenan las variables por número de valores: E (21), D (8), I (8), J (8), N (8), F (7), M (5), T (5), C (4), P (4), U (4), G (3), K (3), B (2).
2. Se parte del producto E × D: 168 casos. Es el mínimo posible, porque cada par (E, D) necesita un caso distinto.
3. Crecimiento horizontal: se añade la variable siguiente y, en cada caso, se elige el valor que cubre más pares nuevos con las variables ya puestas.
4. Crecimiento vertical: los pares que queden sin cubrir se meten en casos nuevos.
5. Se repiten los pasos 3 y 4 con cada variable.

Un programa auxiliar, que no forma parte del proyecto, ha construido la tabla y ha comprobado los **3.617 pares** de dos maneras: sobre la matriz y sobre los códigos ya escritos. No falta ninguno. Salen **173 casos**. `datos` null no forma pares.

- **Objetivo común:** cubrir los pares de valores.
- **Precondiciones:** las de G, C, K y B. **Postcondiciones:** PC1 si el resultado es OK y PC2 en el resto.
- **Oráculo con varios errores:** `DI(a, b) o UNM` significa que se lanza **alguna** de esas excepciones y que, si es `DatosSeguimientoInvalidosException`, su mensaje nombra **alguno** de esos campos. El contrato no fija en qué orden se valida.
- **⚠** marca los casos en los que lo único inválido es un valor de un posible fallo.
- **Test actual:** ninguno cubre estos casos; «= ID» señala los que repiten un caso de otro apartado.

| Id | D | M | G | T | C | I | J | P | N | U | F | K | E | B | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| SS-PW-001 | D1 | M1 | G1 | T1 | C1 | I1 | J1 | P1 | N1 | U1 | F1 | K1 | E1 | B1 | OK(4): 01/12/2026 → 10/12/2026 | ✘ |
| SS-PW-002 | D2 | M2 | G2 | T2 | C2 | I2 | J2 | P2 | N2 | U2 | F2 | K2 | E1 | B2 | DI(tipoPrueba, fechaInicio) o UNM | ✘ |
| SS-PW-003 | D3 | M3 | G3 | T3 | C3 | I3 | J3 | P3 | N3 | U3 | F3 | K3 | E1 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, fechaInicio) o TSS o ISE | ✘ |
| SS-PW-004 | D4 | M4 | G1 | T4 | C4 | I4 | J4 | P4 | N4 | U4 | F4 | K2 | E1 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-005 | D5 | M5 | G2 | T5 | C1 | I5 | J5 | P2 | N5 | U3 | F5 | K1 | E1 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o UNM | ✘ |
| SS-PW-006 | D6 | M1 | G3 | T2 | C3 | I6 | J6 | P4 | N6 | U1 | F6 | K3 | E1 | B2 | DI(dniPaciente, indicacionClinica, justificacion, prioridad, cada, fechas) o TSS o ISE | ✘ |
| SS-PW-007 | D7 | M2 | G3 | T1 | C4 | I7 | J7 | P3 | N7 | U2 | F7 | K1 | E1 | B1 | DI(dniPaciente, indicacionClinica, justificacion) o ISE | ✘ |
| SS-PW-008 | D8 | M3 | G2 | T4 | C2 | I8 | J8 | P1 | N8 | U4 | F1 | K3 | E1 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, cada, unidad) o UNM | ✘ |
| SS-PW-009 | D1 | M4 | G3 | T3 | C2 | I2 | J3 | P1 | N4 | U1 | F5 | K2 | E2 | B1 | DI(dniMedico, tipoPrueba, cada, fechaInicio) o ISE | ✘ |
| SS-PW-010 | D2 | M5 | G1 | T5 | C4 | I1 | J4 | P3 | N3 | U4 | F6 | K3 | E2 | B1 | DI(dniMedico, tipoPrueba, justificacion, unidad) o ISE | ✘ |
| SS-PW-011 | D3 | M1 | G2 | T4 | C1 | I4 | J1 | P2 | N2 | U2 | F7 | K3 | E2 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica) o UNM | ✘ |
| SS-PW-012 | D4 | M3 | G1 | T1 | C3 | I3 | J2 | P4 | N1 | U3 | F2 | K1 | E2 | B2 | DI(dniMedico, dniPaciente, prioridad) o TSS | ✘ |
| SS-PW-013 | D5 | M2 | G1 | T2 | C1 | I6 | J7 | P1 | N8 | U4 | F3 | K2 | E2 | B2 | DI(dniPaciente, indicacionClinica, justificacion, cada, unidad) | ✘ |
| SS-PW-014 | D6 | M4 | G1 | T3 | C1 | I5 | J8 | P2 | N7 | U2 | F4 | K1 | E2 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica) | ✘ |
| SS-PW-015 | D7 | M4 | G2 | T5 | C3 | I8 | J5 | P3 | N6 | U2 | F1 | K2 | E2 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, cada) o UNM o TSS | ✘ |
| SS-PW-016 | D8 | M4 | G2 | T3 | C4 | I7 | J6 | P1 | N5 | U3 | F2 | K2 | E2 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o UNM o ISE | ✘ |
| SS-PW-017 | D1 | M5 | G2 | T1 | C2 | I3 | J4 | P4 | N2 | U2 | F3 | K1 | E3 | B1 | DI(dniMedico, tipoPrueba, justificacion, prioridad) o UNM | ✘ |
| SS-PW-018 | D2 | M2 | G3 | T5 | C3 | I4 | J3 | P1 | N1 | U1 | F4 | K3 | E3 | B2 | DI(tipoPrueba, indicacionClinica) o TSS o ISE | ✘ |
| SS-PW-019 | D3 | M1 | G1 | T2 | C4 | I1 | J2 | P3 | N4 | U3 | F5 | K2 | E3 | B1 | DI(dniPaciente, cada, fechaInicio) o ISE | ✘ |
| SS-PW-020 | D4 | M3 | G3 | T4 | C1 | I2 | J1 | P2 | N3 | U1 | F6 | K1 | E3 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, fechas) o ISE | ✘ |
| SS-PW-021 | D5 | M5 | G3 | T3 | C3 | I7 | J8 | P4 | N6 | U4 | F7 | K2 | E3 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, prioridad, cada, unidad) o TSS o ISE | ✘ |
| SS-PW-022 | D6 | M2 | G1 | T4 | C2 | I8 | J7 | P4 | N5 | U3 | F1 | K3 | E3 | B1 | DI(dniPaciente, tipoPrueba, justificacion, prioridad, cada) | ✘ |
| SS-PW-023 | D7 | M1 | G3 | T5 | C2 | I5 | J6 | P3 | N8 | U1 | F2 | K3 | E3 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o ISE | ✘ |
| SS-PW-024 | D8 | M1 | G2 | T4 | C4 | I6 | J5 | P2 | N7 | U1 | F3 | K1 | E3 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion) o UNM o ISE | ✘ |
| SS-PW-025 | D1 | M3 | G2 | T2 | C2 | I4 | J2 | P3 | N3 | U3 | F4 | K1 | E4 | B1 | DI(dniMedico, tipoPrueba, indicacionClinica) o UNM | ✘ |
| SS-PW-026 | D2 | M2 | G1 | T1 | C1 | I3 | J1 | P4 | N4 | U4 | F5 | K2 | E4 | B2 | DI(prioridad, cada, unidad, fechaInicio) | ✘ |
| SS-PW-027 | D3 | M5 | G3 | T2 | C3 | I2 | J4 | P1 | N1 | U1 | F7 | K3 | E4 | B1 | DI(dniMedico, dniPaciente, justificacion) o TSS o ISE | ✘ |
| SS-PW-028 | D4 | M4 | G2 | T3 | C4 | I1 | J3 | P2 | N2 | U2 | F1 | K3 | E4 | B2 | DI(dniMedico, dniPaciente, tipoPrueba) o UNM o ISE | ✘ |
| SS-PW-029 | D5 | M3 | G1 | T1 | C2 | I8 | J6 | P2 | N7 | U2 | F6 | K2 | E4 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, fechas) | ✘ |
| SS-PW-030 | D6 | M5 | G1 | T4 | C1 | I7 | J5 | P3 | N8 | U4 | F2 | K1 | E4 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, unidad) | ✘ |
| SS-PW-031 | D7 | M1 | G3 | T5 | C3 | I6 | J8 | P3 | N5 | U3 | F3 | K1 | E4 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, cada) o TSS o ISE | ✘ |
| SS-PW-032 | D8 | M2 | G1 | T1 | C3 | I5 | J7 | P2 | N6 | U4 | F4 | K2 | E4 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada, unidad) o TSS | ✘ |
| SS-PW-033 | D1 | M3 | G2 | T2 | C4 | I5 | J1 | P1 | N5 | U2 | F6 | K3 | E5 | B2 | DI(dniMedico, indicacionClinica, cada, fechas) o UNM o ISE | ✘ |
| SS-PW-034 | D2 | M4 | G3 | T3 | C2 | I6 | J2 | P1 | N6 | U3 | F7 | K1 | E5 | B1 | DI(dniMedico, tipoPrueba, indicacionClinica, cada) o ISE | ✘ |
| SS-PW-035 | D3 | M5 | G1 | T5 | C1 | I7 | J3 | P4 | N7 | U4 | F1 | K3 | E5 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, prioridad, unidad, fechas) | ✘ |
| SS-PW-036 | D4 | M1 | G3 | T3 | C3 | I8 | J4 | P2 | N8 | U1 | F5 | K2 | E5 | B1 | DI(dniPaciente, tipoPrueba, justificacion, cada, fechaInicio) o TSS o ISE | ✘ |
| SS-PW-037 | D5 | M2 | G3 | T4 | C2 | I1 | J5 | P3 | N1 | U1 | F4 | K3 | E5 | B2 | DI(dniPaciente, tipoPrueba, justificacion) o ISE | ✘ |
| SS-PW-038 | D6 | M3 | G1 | T5 | C4 | I2 | J6 | P1 | N2 | U4 | F3 | K1 | E5 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, unidad) o ISE | ✘ |
| SS-PW-039 | D7 | M4 | G2 | T1 | C1 | I3 | J7 | P1 | N3 | U1 | F2 | K2 | E5 | B2 | DI(dniMedico, dniPaciente, justificacion, fechaInicio) o UNM | ✘ |
| SS-PW-040 | D8 | M5 | G2 | T2 | C4 | I4 | J8 | P4 | N4 | U2 | F6 | K1 | E5 | B2 | DI(dniMedico, dniPaciente, indicacionClinica, prioridad, cada, fechas) o UNM o ISE | ✘ |
| SS-PW-041 | D1 | M3 | G2 | T4 | C3 | I6 | J1 | P2 | N6 | U3 | F2 | K2 | E6 | B1 | DI(dniMedico, tipoPrueba, indicacionClinica, cada, fechaInicio, fin) o UNM o TSS | ✘ |
| SS-PW-042 | D2 | M1 | G3 | T4 | C1 | I5 | J2 | P4 | N5 | U4 | F1 | K3 | E6 | B2 | DI(tipoPrueba, indicacionClinica, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-043 | D3 | M4 | G1 | T1 | C4 | I8 | J3 | P3 | N8 | U2 | F7 | K1 | E6 | B1 | DI(dniMedico, dniPaciente, cada, fin) o ISE | ✘ |
| SS-PW-044 | D4 | M2 | G2 | T2 | C2 | I7 | J4 | P1 | N7 | U3 | F5 | K3 | E6 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, fechaInicio, fin) o UNM | ✘ |
| SS-PW-045 | D5 | M1 | G3 | T3 | C3 | I2 | J5 | P4 | N2 | U1 | F4 | K2 | E6 | B1 | DI(dniPaciente, tipoPrueba, justificacion, prioridad, fin) o TSS o ISE | ✘ |
| SS-PW-046 | D6 | M5 | G2 | T5 | C1 | I1 | J6 | P2 | N1 | U2 | F3 | K2 | E6 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, fin) o UNM | ✘ |
| SS-PW-047 | D7 | M3 | G1 | T3 | C3 | I4 | J7 | P2 | N4 | U4 | F5 | K3 | E6 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, unidad, fechaInicio, fin) o TSS | ✘ |
| SS-PW-048 | D8 | M2 | G3 | T5 | C4 | I3 | J8 | P3 | N3 | U1 | F7 | K1 | E6 | B2 | DI(dniPaciente, tipoPrueba, fin) o ISE | ✘ |
| SS-PW-049 | D1 | M4 | G1 | T5 | C2 | I7 | J1 | P3 | N7 | U4 | F3 | K1 | E7 | B1 | DI(dniMedico, tipoPrueba, indicacionClinica, unidad, fin) | ✘ |
| SS-PW-050 | D2 | M5 | G2 | T2 | C1 | I8 | J2 | P4 | N8 | U3 | F6 | K2 | E7 | B2 | DI(dniMedico, prioridad, cada, fin) o UNM | ✘ |
| SS-PW-051 | D3 | M1 | G3 | T1 | C2 | I5 | J3 | P1 | N5 | U1 | F2 | K3 | E7 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, cada, fechaInicio, fin) o ISE | ✘ |
| SS-PW-052 | D4 | M3 | G1 | T1 | C4 | I6 | J4 | P2 | N6 | U2 | F1 | K1 | E7 | B2 | DI(dniMedico, dniPaciente, indicacionClinica, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-053 | D5 | M1 | G2 | T2 | C3 | I3 | J5 | P4 | N3 | U2 | F1 | K2 | E7 | B1 | DI(dniPaciente, justificacion, prioridad, fin) o UNM o TSS | ✘ |
| SS-PW-054 | D6 | M2 | G3 | T3 | C1 | I4 | J6 | P1 | N4 | U3 | F7 | K3 | E7 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-055 | D7 | M4 | G1 | T4 | C4 | I1 | J7 | P4 | N1 | U4 | F6 | K1 | E7 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, prioridad, unidad, fin) o ISE | ✘ |
| SS-PW-056 | D8 | M5 | G2 | T1 | C1 | I2 | J8 | P3 | N2 | U3 | F5 | K2 | E7 | B2 | DI(dniMedico, dniPaciente, fechaInicio, fin) o UNM | ✘ |
| SS-PW-057 | D1 | M5 | G3 | T3 | C2 | I8 | J1 | P1 | N8 | U1 | F4 | K3 | E8 | B1 | DI(dniMedico, tipoPrueba, cada, fin) o ISE | ✘ |
| SS-PW-058 | D2 | M3 | G1 | T5 | C3 | I7 | J2 | P2 | N7 | U1 | F3 | K1 | E8 | B2 | DI(dniMedico, tipoPrueba, indicacionClinica, fin) o TSS | ✘ |
| SS-PW-059 | D3 | M2 | G2 | T4 | C1 | I6 | J3 | P3 | N6 | U2 | F5 | K2 | E8 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, cada, fechaInicio, fin) o UNM | ✘ |
| SS-PW-060 | D4 | M4 | G3 | T2 | C4 | I5 | J4 | P4 | N5 | U3 | F7 | K3 | E8 | B2 | DI(dniMedico, dniPaciente, indicacionClinica, justificacion, prioridad, cada, fin) o ISE | ✘ |
| SS-PW-061 | D5 | M1 | G1 | T1 | C4 | I4 | J5 | P1 | N4 | U4 | F2 | K1 | E8 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada, unidad, fin) o ISE | ✘ |
| SS-PW-062 | D6 | M2 | G2 | T4 | C2 | I3 | J6 | P2 | N3 | U2 | F5 | K2 | E8 | B2 | DI(dniPaciente, tipoPrueba, justificacion, fechaInicio, fin) o UNM | ✘ |
| SS-PW-063 | D7 | M5 | G3 | T2 | C2 | I2 | J7 | P3 | N2 | U3 | F6 | K3 | E8 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, fin) o ISE | ✘ |
| SS-PW-064 | D8 | M3 | G1 | T3 | C3 | I1 | J8 | P4 | N1 | U4 | F2 | K1 | E8 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, unidad, fin) o TSS | ✘ |
| SS-PW-065 | D1 | M3 | G2 | T5 | C1 | I1 | J5 | P1 | N5 | U1 | F7 | K2 | E9 | B1 | DI(dniMedico, tipoPrueba, justificacion, cada, fin) o UNM | ✘ |
| SS-PW-066 | D2 | M4 | G3 | T1 | C2 | I2 | J6 | P2 | N6 | U2 | F1 | K3 | E9 | B2 | DI(dniMedico, tipoPrueba, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-067 | D3 | M1 | G1 | T2 | C3 | I3 | J7 | P3 | N7 | U3 | F4 | K1 | E9 | B1 | DI(dniPaciente, justificacion, fin) o TSS | ✘ |
| SS-PW-068 | D4 | M5 | G2 | T3 | C4 | I4 | J8 | P4 | N8 | U4 | F3 | K2 | E9 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, prioridad, cada, unidad, fin) o UNM o ISE | ✘ |
| SS-PW-069 | D5 | M2 | G3 | T4 | C1 | I5 | J1 | P1 | N1 | U1 | F5 | K3 | E9 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, fechaInicio, fin) o ISE | ✘ |
| SS-PW-070 | D6 | M5 | G1 | T1 | C2 | I6 | J2 | P2 | N2 | U2 | F4 | K1 | E9 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, fin) | ✘ |
| SS-PW-071 | D7 | M1 | G2 | T2 | C3 | I7 | J3 | P3 | N3 | U3 | F6 | K2 | E9 | B1 | DI(dniPaciente, indicacionClinica, fin) o UNM o TSS | ✘ |
| SS-PW-072 | D8 | M4 | G3 | T5 | C1 | I8 | J4 | P4 | N4 | U4 | F2 | K3 | E9 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, prioridad, cada, unidad, fechaInicio, fin) o ISE | ✘ |
| SS-PW-073 | D1 | M2 | G1 | T3 | C4 | I1 | J6 | P1 | N6 | U1 | F3 | K1 | E10 | B1 | DI(tipoPrueba, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-074 | D2 | M3 | G2 | T4 | C2 | I2 | J5 | P2 | N5 | U2 | F4 | K2 | E10 | B2 | DI(dniMedico, tipoPrueba, justificacion, cada, fin) o UNM | ✘ |
| SS-PW-075 | D3 | M4 | G3 | T5 | C3 | I3 | J8 | P3 | N8 | U3 | F6 | K3 | E10 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, cada, fin) o TSS o ISE | ✘ |
| SS-PW-076 | D4 | M1 | G1 | T5 | C1 | I4 | J7 | P4 | N7 | U4 | F1 | K1 | E10 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, unidad, fin) | ✘ |
| SS-PW-077 | D5 | M4 | G2 | T1 | C4 | I5 | J2 | P1 | N2 | U1 | F7 | K2 | E10 | B1 | DI(dniMedico, dniPaciente, indicacionClinica, fin) o UNM o ISE | ✘ |
| SS-PW-078 | D6 | M5 | G3 | T2 | C2 | I6 | J1 | P2 | N1 | U2 | F2 | K3 | E10 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, fechaInicio, fin) o ISE | ✘ |
| SS-PW-079 | D7 | M2 | G1 | T3 | C3 | I7 | J4 | P3 | N4 | U3 | F4 | K1 | E10 | B1 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o TSS | ✘ |
| SS-PW-080 | D8 | M3 | G2 | T4 | C4 | I8 | J3 | P4 | N3 | U4 | F3 | K2 | E10 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, unidad, fin) o UNM o ISE | ✘ |
| SS-PW-081 | D1 | M1 | G3 | T1 | C1 | I1 | J7 | P1 | N7 | U1 | F2 | K3 | E11 | B1 | DI(justificacion, fechaInicio) o ISE | ✘ |
| SS-PW-082 | D2 | M2 | G1 | T2 | C2 | I2 | J8 | P2 | N8 | U2 | F1 | K1 | E11 | B2 | DI(tipoPrueba, cada) | ✘ |
| SS-PW-083 | D3 | M3 | G2 | T3 | C3 | I3 | J5 | P3 | N5 | U3 | F6 | K2 | E11 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, justificacion, cada, fin) o UNM o TSS | ✘ |
| SS-PW-084 | D4 | M4 | G3 | T4 | C4 | I4 | J6 | P4 | N6 | U4 | F4 | K3 | E11 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-085 | D5 | M5 | G1 | T5 | C1 | I5 | J3 | P1 | N3 | U1 | F3 | K1 | E11 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica) | ✘ |
| SS-PW-086 | D6 | M1 | G2 | T1 | C2 | I6 | J4 | P2 | N4 | U2 | F5 | K2 | E11 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o UNM | ✘ |
| SS-PW-087 | D7 | M2 | G3 | T2 | C3 | I7 | J1 | P3 | N1 | U3 | F7 | K3 | E11 | B1 | DI(dniPaciente, indicacionClinica) o TSS o ISE | ✘ |
| SS-PW-088 | D8 | M3 | G1 | T3 | C4 | I8 | J2 | P4 | N2 | U4 | F1 | K1 | E11 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, unidad) o ISE | ✘ |
| SS-PW-089 | D1 | M4 | G2 | T4 | C1 | I1 | J8 | P1 | N8 | U1 | F5 | K2 | E12 | B1 | DI(dniMedico, tipoPrueba, cada, fechaInicio) o UNM | ✘ |
| SS-PW-090 | D2 | M2 | G3 | T5 | C2 | I2 | J7 | P2 | N7 | U2 | F6 | K3 | E12 | B2 | DI(tipoPrueba, justificacion, fin) o ISE | ✘ |
| SS-PW-091 | D3 | M5 | G1 | T1 | C3 | I3 | J6 | P3 | N6 | U3 | F7 | K1 | E12 | B1 | DI(dniMedico, dniPaciente, justificacion, cada) o TSS | ✘ |
| SS-PW-092 | D4 | M1 | G2 | T2 | C4 | I4 | J5 | P4 | N5 | U4 | F1 | K2 | E12 | B2 | DI(dniPaciente, indicacionClinica, justificacion, prioridad, cada, unidad) o UNM o ISE | ✘ |
| SS-PW-093 | D5 | M3 | G3 | T3 | C1 | I5 | J4 | P1 | N4 | U1 | F3 | K3 | E12 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o ISE | ✘ |
| SS-PW-094 | D6 | M4 | G1 | T4 | C2 | I6 | J3 | P2 | N3 | U2 | F2 | K1 | E12 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica) | ✘ |
| SS-PW-095 | D7 | M5 | G2 | T5 | C3 | I7 | J2 | P3 | N2 | U3 | F4 | K2 | E12 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica) o UNM o TSS | ✘ |
| SS-PW-096 | D8 | M1 | G3 | T1 | C4 | I8 | J1 | P4 | N1 | U4 | F5 | K3 | E12 | B2 | DI(dniPaciente, prioridad, unidad, fechaInicio) o ISE | ✘ |
| SS-PW-097 | D1 | M2 | G1 | T2 | C1 | I1 | J1 | P1 | N1 | U1 | F6 | K1 | E13 | B1 | DI(fin) | ✘ |
| SS-PW-098 | D2 | M3 | G2 | T3 | C2 | I2 | J2 | P2 | N2 | U2 | F7 | K2 | E13 | B2 | DI(dniMedico, tipoPrueba, fin) o UNM | ✘ |
| SS-PW-099 | D3 | M4 | G3 | T4 | C3 | I3 | J3 | P3 | N3 | U3 | F1 | K3 | E13 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, fin) o TSS o ISE | ✘ |
| SS-PW-100 | D4 | M5 | G1 | T5 | C4 | I4 | J4 | P4 | N4 | U4 | F2 | K1 | E13 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-101 | D5 | M1 | G2 | T1 | C1 | I5 | J5 | P1 | N5 | U1 | F3 | K2 | E13 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada, fin) o UNM | ✘ |
| SS-PW-102 | D6 | M2 | G3 | T2 | C2 | I6 | J6 | P2 | N6 | U2 | F4 | K3 | E13 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-103 | D7 | M3 | G1 | T3 | C3 | I7 | J7 | P3 | N7 | U3 | F5 | K1 | E13 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, fechaInicio, fin) o TSS | ✘ |
| SS-PW-104 | D8 | M4 | G2 | T4 | C4 | I8 | J8 | P4 | N8 | U4 | F6 | K2 | E13 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad, fin) o UNM o ISE | ✘ |
| SS-PW-105 | D1 | M5 | G3 | T5 | C1 | I1 | J1 | P1 | N1 | U1 | F7 | K3 | E14 | B1 | DI(dniMedico, tipoPrueba, fin) o ISE | ✘ |
| SS-PW-106 | D2 | M1 | G1 | T1 | C2 | I2 | J2 | P2 | N2 | U2 | F1 | K1 | E14 | B2 | DI(tipoPrueba, fin) | ✘ |
| SS-PW-107 | D3 | M2 | G2 | T2 | C3 | I3 | J3 | P3 | N3 | U3 | F2 | K2 | E14 | B1 | DI(dniPaciente, fechaInicio, fin) o UNM o TSS | ✘ |
| SS-PW-108 | D4 | M3 | G3 | T3 | C4 | I4 | J4 | P4 | N4 | U4 | F3 | K3 | E14 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad, fechaInicio, fin) o ISE | ✘ |
| SS-PW-109 | D5 | M4 | G1 | T4 | C1 | I5 | J5 | P1 | N5 | U1 | F4 | K1 | E14 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) | ✘ |
| SS-PW-110 | D6 | M5 | G2 | T5 | C2 | I6 | J6 | P2 | N6 | U2 | F5 | K2 | E14 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio, fin) o UNM | ✘ |
| SS-PW-111 | D7 | M1 | G3 | T1 | C3 | I7 | J7 | P3 | N7 | U3 | F6 | K3 | E14 | B1 | DI(dniPaciente, indicacionClinica, justificacion, fin) o TSS o ISE | ✘ |
| SS-PW-112 | D8 | M2 | G1 | T2 | C4 | I8 | J8 | P4 | N8 | U4 | F7 | K1 | E14 | B2 | DI(dniPaciente, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-113 | D1 | M3 | G2 | T3 | C1 | I1 | J1 | P1 | N1 | U1 | F1 | K2 | E15 | B1 | DI(dniMedico, tipoPrueba) o UNM | ✘ |
| SS-PW-114 | D2 | M4 | G3 | T4 | C2 | I2 | J2 | P2 | N2 | U2 | F2 | K3 | E15 | B2 | DI(dniMedico, tipoPrueba, fechaInicio) o ISE | ✘ |
| SS-PW-115 | D3 | M5 | G1 | T5 | C3 | I3 | J3 | P3 | N3 | U3 | F3 | K1 | E15 | B1 | DI(dniMedico, dniPaciente, tipoPrueba) o TSS | ✘ |
| SS-PW-116 | D4 | M1 | G2 | T1 | C4 | I4 | J4 | P4 | N4 | U4 | F4 | K2 | E15 | B2 | DI(dniPaciente, indicacionClinica, justificacion, prioridad, cada, unidad) o UNM o ISE | ✘ |
| SS-PW-117 | D5 | M2 | G3 | T2 | C1 | I5 | J5 | P1 | N5 | U1 | F5 | K3 | E15 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada, fechaInicio) o ISE | ✘ |
| SS-PW-118 | D6 | M3 | G1 | T3 | C2 | I6 | J6 | P2 | N6 | U2 | F6 | K1 | E15 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) | ✘ |
| SS-PW-119 | D7 | M4 | G2 | T4 | C3 | I7 | J7 | P3 | N7 | U3 | F7 | K2 | E15 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion) o UNM o TSS | ✘ |
| SS-PW-120 | D8 | M5 | G3 | T5 | C4 | I8 | J8 | P4 | N8 | U4 | F1 | K3 | E15 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-121 | D1 | M1 | G1 | T1 | C1 | I1 | J1 | P1 | N1 | U1 | F2 | K1 | E16 | B1 | OK(2): 17/11/2026 → 20/11/2026 | ✘ |
| SS-PW-122 | D2 | M2 | G2 | T2 | C2 | I2 | J2 | P2 | N2 | U2 | F3 | K2 | E16 | B2 | DI(tipoPrueba) o UNM | ✘ |
| SS-PW-123 | D3 | M3 | G3 | T3 | C3 | I3 | J3 | P3 | N3 | U3 | F4 | K3 | E16 | B1 | DI(dniMedico, dniPaciente, tipoPrueba) o TSS o ISE | ✘ |
| SS-PW-124 | D4 | M4 | G1 | T4 | C4 | I4 | J4 | P4 | N4 | U4 | F1 | K1 | E16 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-125 | D5 | M5 | G2 | T5 | C1 | I5 | J5 | P1 | N5 | U1 | F5 | K2 | E16 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o UNM | ✘ |
| SS-PW-126 | D6 | M1 | G3 | T1 | C2 | I6 | J6 | P2 | N6 | U2 | F6 | K3 | E16 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-127 | D7 | M2 | G1 | T2 | C3 | I7 | J7 | P3 | N7 | U3 | F7 | K1 | E16 | B1 | DI(dniPaciente, indicacionClinica, justificacion) o TSS | ✘ |
| SS-PW-128 | D8 | M3 | G2 | T3 | C4 | I8 | J8 | P4 | N8 | U4 | F2 | K2 | E16 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad, fechaInicio) o UNM o ISE | ✘ |
| SS-PW-129 | D1 | M4 | G3 | T4 | C1 | I1 | J1 | P1 | N1 | U1 | F3 | K3 | E17 | B1 | DI(dniMedico, tipoPrueba, fechaInicio) o ISE | ✘ |
| SS-PW-130 | D2 | M5 | G1 | T5 | C2 | I2 | J2 | P2 | N2 | U2 | F4 | K1 | E17 | B2 | DI(dniMedico, tipoPrueba) | ✘ |
| SS-PW-131 | D3 | M1 | G2 | T1 | C3 | I3 | J3 | P3 | N3 | U3 | F5 | K2 | E17 | B1 | DI(dniPaciente, fechaInicio) o UNM o TSS | ✘ |
| SS-PW-132 | D4 | M2 | G3 | T2 | C4 | I4 | J4 | P4 | N4 | U4 | F6 | K3 | E17 | B2 | DI(dniPaciente, indicacionClinica, justificacion, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-133 | D5 | M3 | G1 | T3 | C1 | I5 | J5 | P1 | N5 | U1 | F7 | K1 | E17 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada) | ✘ |
| SS-PW-134 | D6 | M4 | G2 | T4 | C2 | I6 | J6 | P2 | N6 | U2 | F1 | K2 | E17 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada) o UNM | ✘ |
| SS-PW-135 | D7 | M5 | G3 | T5 | C3 | I7 | J7 | P3 | N7 | U3 | F2 | K3 | E17 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, fechaInicio) o TSS o ISE | ✘ |
| SS-PW-136 | D8 | M1 | G1 | T1 | C4 | I8 | J8 | P4 | N8 | U4 | F3 | K1 | E17 | B2 | DI(dniPaciente, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-137 | D1 | M2 | G2 | T2 | C1 | I1 | J1 | P1 | N1 | U1 | F4 | K2 | E18 | B1 | UNM | ✘ |
| SS-PW-138 | D2 | M3 | G3 | T3 | C2 | I2 | J2 | P2 | N2 | U2 | F5 | K3 | E18 | B2 | DI(dniMedico, tipoPrueba, fechaInicio) o ISE | ✘ |
| SS-PW-139 | D3 | M4 | G1 | T4 | C3 | I3 | J3 | P3 | N3 | U3 | F6 | K1 | E18 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, fin) o TSS | ✘ |
| SS-PW-140 | D4 | M5 | G2 | T5 | C4 | I4 | J4 | P4 | N4 | U4 | F7 | K2 | E18 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad) o UNM o ISE | ✘ |
| SS-PW-141 | D5 | M1 | G3 | T1 | C1 | I5 | J5 | P1 | N5 | U1 | F1 | K3 | E18 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada) o ISE | ✘ |
| SS-PW-142 | D6 | M2 | G1 | T2 | C2 | I6 | J6 | P2 | N6 | U2 | F2 | K1 | E18 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada) | ✘ |
| SS-PW-143 | D7 | M3 | G2 | T3 | C3 | I7 | J7 | P3 | N7 | U3 | F3 | K2 | E18 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion) o UNM o TSS | ✘ |
| SS-PW-144 | D8 | M4 | G3 | T4 | C4 | I8 | J8 | P4 | N8 | U4 | F4 | K3 | E18 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-145 | D1 | M5 | G1 | T5 | C1 | I1 | J1 | P1 | N1 | U1 | F5 | K1 | E19 | B1 | DI(dniMedico, tipoPrueba, fechaInicio) | ✘ |
| SS-PW-146 | D2 | M1 | G2 | T1 | C2 | I2 | J2 | P2 | N2 | U2 | F6 | K2 | E19 | B2 | DI(tipoPrueba, fin) o UNM | ✘ |
| SS-PW-147 | D3 | M2 | G3 | T2 | C3 | I3 | J3 | P3 | N3 | U3 | F7 | K3 | E19 | B1 | DI(dniPaciente) o TSS o ISE | ✘ |
| SS-PW-148 | D4 | M3 | G1 | T3 | C4 | I4 | J4 | P4 | N4 | U4 | F1 | K1 | E19 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad) o ISE | ✘ |
| SS-PW-149 | D5 | M4 | G2 | T4 | C1 | I5 | J5 | P1 | N5 | U1 | F2 | K2 | E19 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o UNM | ✘ |
| SS-PW-150 | D6 | M5 | G3 | T5 | C2 | I6 | J6 | P2 | N6 | U2 | F3 | K3 | E19 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio) o ISE | ✘ |
| SS-PW-151 | D7 | M1 | G1 | T1 | C3 | I7 | J7 | P3 | N7 | U3 | F4 | K1 | E19 | B1 | DI(dniPaciente, indicacionClinica, justificacion) o TSS | ✘ |
| SS-PW-152 | D8 | M2 | G2 | T2 | C4 | I8 | J8 | P4 | N8 | U4 | F5 | K2 | E19 | B2 | DI(dniPaciente, prioridad, cada, unidad, fechaInicio) o UNM o ISE | ✘ |
| SS-PW-153 | D1 | M3 | G3 | T3 | C1 | I1 | J1 | P1 | N1 | U1 | F6 | K3 | E20 | B1 | DI(dniMedico, tipoPrueba, fin) o ISE | ✘ |
| SS-PW-154 | D2 | M4 | G1 | T4 | C2 | I2 | J2 | P2 | N2 | U2 | F7 | K1 | E20 | B2 | DI(dniMedico, tipoPrueba, fin) | ✘ |
| SS-PW-155 | D3 | M5 | G2 | T5 | C3 | I3 | J3 | P3 | N3 | U3 | F1 | K2 | E20 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, fin) o UNM o TSS | ✘ |
| SS-PW-156 | D4 | M1 | G3 | T1 | C4 | I4 | J4 | P4 | N4 | U4 | F2 | K3 | E20 | B2 | DI(dniPaciente, indicacionClinica, justificacion, prioridad, cada, unidad, fechaInicio, fin) o ISE | ✘ |
| SS-PW-157 | D5 | M2 | G1 | T2 | C1 | I5 | J5 | P1 | N5 | U1 | F3 | K1 | E20 | B1 | DI(dniPaciente, indicacionClinica, justificacion, cada, fin) | ✘ |
| SS-PW-158 | D6 | M3 | G2 | T3 | C2 | I6 | J6 | P2 | N6 | U2 | F4 | K2 | E20 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o UNM | ✘ |
| SS-PW-159 | D7 | M4 | G3 | T4 | C3 | I7 | J7 | P3 | N7 | U3 | F5 | K3 | E20 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, fechaInicio) o TSS o ISE | ✘ |
| SS-PW-160 | D8 | M5 | G1 | T5 | C4 | I8 | J8 | P4 | N8 | U4 | F6 | K1 | E20 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-161 | D1 | M1 | G2 | T1 | C1 | I1 | J1 | P1 | N1 | U1 | F7 | K2 | E21 | B1 | DI(fin) o UNM | ✘ |
| SS-PW-162 | D2 | M2 | G3 | T2 | C2 | I2 | J2 | P2 | N2 | U2 | F1 | K3 | E21 | B2 | DI(tipoPrueba, fin) o ISE | ✘ |
| SS-PW-163 | D3 | M3 | G1 | T3 | C3 | I3 | J3 | P3 | N3 | U3 | F2 | K1 | E21 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, fin) o TSS | ✘ |
| SS-PW-164 | D4 | M4 | G2 | T4 | C4 | I4 | J4 | P4 | N4 | U4 | F3 | K2 | E21 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, prioridad, cada, unidad, fin) o UNM o ISE | ✘ |
| SS-PW-165 | D5 | M5 | G3 | T5 | C1 | I5 | J5 | P1 | N5 | U1 | F4 | K3 | E21 | B1 | DI(dniMedico, dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fin) o ISE | ✘ |
| SS-PW-166 | D6 | M1 | G1 | T1 | C2 | I6 | J6 | P2 | N6 | U2 | F5 | K1 | E21 | B2 | DI(dniPaciente, tipoPrueba, indicacionClinica, justificacion, cada, fechaInicio, fin) | ✘ |
| SS-PW-167 | D7 | M2 | G2 | T2 | C3 | I7 | J7 | P3 | N7 | U3 | F6 | K2 | E21 | B1 | DI(dniPaciente, indicacionClinica, justificacion, fin) o UNM o TSS | ✘ |
| SS-PW-168 | D8 | M3 | G3 | T3 | C4 | I8 | J8 | P4 | N8 | U4 | F7 | K3 | E21 | B2 | DI(dniMedico, dniPaciente, tipoPrueba, prioridad, cada, unidad, fin) o ISE | ✘ |
| SS-PW-169 | D1 | M4 | G1 | T4 | C1 | I1 | J1 | P1 | N1 | U1 | F6 | K1 | E6 | B1 | DI(dniMedico, tipoPrueba, fin) | ✘ |
| SS-PW-170 | D1 | M5 | G2 | T5 | C2 | I1 | J1 | P2 | N1 | U2 | F4 | K2 | E7 | B2 | DI(dniMedico, tipoPrueba, fin) o UNM | ✘ |
| SS-PW-171 | D4 | M1 | G3 | T1 | C3 | I1 | J1 | P3 | N1 | U3 | F1 | K3 | E8 | B1 | DI(dniPaciente, fin) o TSS o ISE | ✘ |
| SS-PW-172 | D1 | M2 | G1 | T2 | C4 | I1 | J1 | P4 | N1 | U4 | F5 | K1 | E10 | B2 | DI(prioridad, unidad, fechaInicio, fin) o ISE | ✘ |
| SS-PW-173 | D1 | M4 | G2 | T3 | C1 | I1 | J1 | P1 | N1 | U1 | F1 | K2 | E3 | B1 | DI(dniMedico, tipoPrueba) o UNM | ✘ |

### 7.2 SC

Mismo algoritmo. Los **24 pares** quedan cubiertos con **6 casos**. Postcondición: si hay excepción, no se crea el objeto.

| Id | S | C | M | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|
| SC-PW-01 | S1 | C1 | M1 | R1 | objeto creado | = SC-EU-01 (✔) |
| SC-PW-02 | S1 | C2 | M2 | R2 | `NullPointerException` | ✘ |
| SC-PW-03 | S2 | C1 | M2 | R1 | `NullPointerException` | ✘ |
| SC-PW-04 | S2 | C2 | M1 | R2 | `NullPointerException` | ✘ |
| SC-PW-05 | S1 | C1 | M1 | R2 | `NullPointerException` | = SC-EU-05 (✔) |
| SC-PW-06 | S1 | C2 | M1 | R1 | `NullPointerException` | = SC-EU-03 (✔) |

### 7.3 PF

Mismo algoritmo, partiendo de A × O (20 casos, el mínimo posible). Los **95 pares** quedan cubiertos con **21 casos**.

| Id | A | O | N | U | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|
| PF-PW-01 | A1 | O1 | N1 | U1 | 01/12/2026 | = PF-EU-01 |
| PF-PW-02 | A1 | O2 | N2 | U2 | 08/12/2026 | ✘ |
| PF-PW-03 | A1 | O3 | N3 | U3 | +357915968-02-01 | ✘ |
| PF-PW-04 | A1 | O4 | N1 | U4 | `NullPointerException` | ✘ |
| PF-PW-05 | A2 | O1 | N3 | U2 | 31/01/2027 | ✘ |
| PF-PW-06 | A2 | O2 | N2 | U1 | 01/02/2027 | ✘ |
| PF-PW-07 | A2 | O3 | N1 | U4 | `NullPointerException` | ✘ |
| PF-PW-08 | A2 | O4 | N2 | U3 | 30/04/2035 | ✘ |
| PF-PW-09 | A3 | O1 | N1 | U3 | 31/01/2028 | ✘ |
| PF-PW-10 | A3 | O2 | N3 | U4 | `NullPointerException` | ✘ |
| PF-PW-11 | A3 | O3 | N2 | U1 | 02/02/2028 | ✘ |
| PF-PW-12 | A3 | O4 | N3 | U2 | `DateTimeException` | ✘ |
| PF-PW-13 | A4 | O1 | N2 | U4 | `NullPointerException` | ✘ |
| PF-PW-14 | A4 | O2 | N1 | U3 | `NullPointerException` | ✘ |
| PF-PW-15 | A4 | O3 | N3 | U2 | `NullPointerException` | ✘ |
| PF-PW-16 | A4 | O4 | N3 | U1 | `NullPointerException` | ✘ |
| PF-PW-17 | A5 | O1 | N1 | U1 | +999999999-12-31 | = PF-EU-07 |
| PF-PW-18 | A5 | O2 | N2 | U2 | `DateTimeException` | ✘ |
| PF-PW-19 | A5 | O3 | N3 | U3 | `DateTimeException` | ✘ |
| PF-PW-20 | A5 | O4 | N1 | U4 | `NullPointerException` | ✘ |
| PF-PW-21 | A1 | O1 | N1 | U2 | 01/12/2026 | ✘ |

### 7.4 CA

Mismo algoritmo, partiendo de E × N (54 casos, el mínimo posible). Los **941 pares** quedan cubiertos con **55 casos**. `ERR(a, b)` significa que se muestra el mensaje de **alguno** de esos campos. Precondición, oráculo y postcondición: los del apartado 6.4.

| Id | A | M | T | I | J | P | N | U | F | E | C | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| CA-PW-01 | A1 | M1 | T1 | I1 | J1 | P1 | N1 | U1 | F1 | E1 | C1 | REP | ✘ |
| CA-PW-02 | A2 | M2 | T2 | I2 | J2 | P2 | N2 | U2 | F2 | E1 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-03 | A3 | M3 | T3 | I3 | J3 | P1 | N3 | U2 | F1 | E1 | C3 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, periodicidad) | ✘ |
| CA-PW-04 | A4 | M4 | T4 | I4 | J4 | P2 | N4 | U1 | F2 | E1 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-05 | A1 | M2 | T3 | I4 | J1 | P2 | N5 | U2 | F1 | E1 | C5 | ERR(dniMedico, tipoPrueba, indicacion, prioridad, periodicidad) | ✘ |
| CA-PW-06 | A2 | M3 | T4 | I1 | J2 | P1 | N6 | U1 | F2 | E1 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, justificacion, periodicidad, fechaInicio) | ✘ |
| CA-PW-07 | A3 | M4 | T1 | I2 | J3 | P2 | N1 | U1 | F2 | E2 | C2 | ERR(dniPaciente, dniMedico, indicacion, justificacion, prioridad, fechaInicio) | ✘ |
| CA-PW-08 | A4 | M1 | T2 | I3 | J4 | P1 | N2 | U2 | F1 | E2 | C3 | ERR(dniPaciente, tipoPrueba, indicacion, justificacion, periodicidad) | ✘ |
| CA-PW-09 | A1 | M2 | T4 | I1 | J3 | P1 | N3 | U2 | F1 | E2 | C4 | ERR(dniMedico, tipoPrueba, justificacion, periodicidad) | ✘ |
| CA-PW-10 | A2 | M1 | T3 | I2 | J2 | P1 | N4 | U1 | F1 | E2 | C5 | ERR(dniPaciente, tipoPrueba, indicacion, justificacion, periodicidad) | ✘ |
| CA-PW-11 | A3 | M3 | T2 | I4 | J1 | P2 | N5 | U1 | F2 | E2 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-12 | A4 | M1 | T3 | I1 | J4 | P2 | N6 | U2 | F2 | E2 | C2 | ERR(dniPaciente, tipoPrueba, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-13 | A2 | M4 | T1 | I3 | J2 | P2 | N1 | U2 | F2 | E3 | C3 | ERR(dniPaciente, dniMedico, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-14 | A3 | M3 | T1 | I2 | J4 | P1 | N2 | U1 | F1 | E3 | C4 | ERR(dniPaciente, dniMedico, indicacion, justificacion) | ✘ |
| CA-PW-15 | A4 | M2 | T1 | I4 | J3 | P1 | N3 | U1 | F2 | E3 | C5 | ERR(dniPaciente, dniMedico, indicacion, justificacion, fechaInicio) | ✘ |
| CA-PW-16 | A1 | M4 | T2 | I1 | J1 | P1 | N4 | U2 | F1 | E3 | C1 | ERR(dniMedico, tipoPrueba, periodicidad) | ✘ |
| CA-PW-17 | A1 | M1 | T4 | I3 | J1 | P1 | N5 | U1 | F1 | E3 | C2 | ERR(tipoPrueba, indicacion, periodicidad) | ✘ |
| CA-PW-18 | A1 | M2 | T2 | I2 | J1 | P2 | N6 | U1 | F2 | E3 | C3 | ERR(dniMedico, tipoPrueba, indicacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-19 | A2 | M3 | T3 | I4 | J2 | P2 | N1 | U2 | F1 | E4 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fin) | ✘ |
| CA-PW-20 | A3 | M4 | T4 | I1 | J3 | P1 | N2 | U1 | F2 | E4 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, justificacion, fechaInicio, fin) | ✘ |
| CA-PW-21 | A4 | M1 | T2 | I2 | J4 | P2 | N3 | U2 | F1 | E4 | C1 | ERR(dniPaciente, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fin) | ✘ |
| CA-PW-22 | A3 | M2 | T1 | I3 | J2 | P2 | N4 | U2 | F2 | E4 | C2 | ERR(dniPaciente, dniMedico, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-23 | A2 | M4 | T3 | I1 | J3 | P1 | N5 | U1 | F1 | E4 | C3 | ERR(dniPaciente, dniMedico, tipoPrueba, justificacion, periodicidad, fin) | ✘ |
| CA-PW-24 | A1 | M3 | T1 | I3 | J1 | P2 | N6 | U2 | F1 | E4 | C4 | ERR(dniMedico, indicacion, prioridad, periodicidad, fin) | ✘ |
| CA-PW-25 | A4 | M3 | T2 | I3 | J4 | P1 | N1 | U1 | F2 | E5 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, fechaInicio, fin) | ✘ |
| CA-PW-26 | A1 | M2 | T3 | I4 | J2 | P2 | N2 | U2 | F1 | E5 | C1 | ERR(dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fin) | ✘ |
| CA-PW-27 | A2 | M4 | T4 | I2 | J1 | P1 | N3 | U1 | F2 | E5 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, fechaInicio, fin) | ✘ |
| CA-PW-28 | A3 | M1 | T4 | I4 | J3 | P2 | N4 | U2 | F2 | E5 | C3 | ERR(dniPaciente, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-29 | A4 | M1 | T1 | I1 | J2 | P1 | N5 | U1 | F1 | E5 | C4 | ERR(dniPaciente, justificacion, periodicidad, fin) | ✘ |
| CA-PW-30 | A3 | M4 | T2 | I4 | J3 | P2 | N6 | U2 | F2 | E5 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-31 | A2 | M2 | T4 | I3 | J4 | P1 | N1 | U1 | F1 | E6 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, fin) | ✘ |
| CA-PW-32 | A4 | M3 | T3 | I4 | J1 | P2 | N2 | U2 | F2 | E6 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-33 | A1 | M1 | T1 | I2 | J2 | P1 | N3 | U1 | F1 | E6 | C3 | ERR(indicacion, justificacion, fin) | ✘ |
| CA-PW-34 | A3 | M3 | T2 | I1 | J3 | P2 | N4 | U2 | F2 | E6 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-35 | A2 | M4 | T3 | I2 | J4 | P1 | N5 | U1 | F1 | E6 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, periodicidad, fin) | ✘ |
| CA-PW-36 | A4 | M2 | T4 | I3 | J3 | P2 | N6 | U2 | F2 | E6 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-37 | A1 | M1 | T1 | I1 | J4 | P1 | N1 | U1 | F1 | E7 | C2 | ERR(justificacion) | ✘ |
| CA-PW-38 | A2 | M2 | T2 | I2 | J1 | P2 | N2 | U2 | F2 | E7 | C3 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-39 | A3 | M3 | T3 | I3 | J2 | P1 | N3 | U1 | F1 | E7 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion) | ✘ |
| CA-PW-40 | A4 | M4 | T4 | I4 | J3 | P2 | N4 | U2 | F2 | E7 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-41 | A1 | M1 | T1 | I1 | J4 | P1 | N5 | U1 | F1 | E7 | C1 | ERR(justificacion, periodicidad) | ✘ |
| CA-PW-42 | A2 | M2 | T2 | I2 | J1 | P2 | N6 | U2 | F2 | E7 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-43 | A3 | M3 | T3 | I3 | J2 | P1 | N1 | U1 | F1 | E8 | C3 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion) | ✘ |
| CA-PW-44 | A4 | M4 | T4 | I4 | J4 | P2 | N2 | U2 | F2 | E8 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-45 | A1 | M1 | T1 | I1 | J1 | P1 | N3 | U1 | F1 | E8 | C5 | IAE | ✘ |
| CA-PW-46 | A2 | M2 | T2 | I2 | J3 | P2 | N4 | U2 | F2 | E8 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-47 | A3 | M3 | T3 | I3 | J2 | P1 | N5 | U1 | F1 | E8 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, periodicidad) | ✘ |
| CA-PW-48 | A4 | M4 | T4 | I4 | J4 | P2 | N6 | U2 | F2 | E8 | C3 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio) | ✘ |
| CA-PW-49 | A1 | M1 | T1 | I1 | J1 | P1 | N1 | U1 | F1 | E9 | C4 | ERR(fin) | ✘ |
| CA-PW-50 | A2 | M2 | T2 | I2 | J2 | P2 | N2 | U2 | F2 | E9 | C5 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-51 | A3 | M3 | T3 | I3 | J3 | P1 | N3 | U1 | F1 | E9 | C1 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, fin) | ✘ |
| CA-PW-52 | A4 | M4 | T4 | I4 | J4 | P2 | N4 | U2 | F2 | E9 | C2 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-53 | A1 | M1 | T1 | I1 | J1 | P1 | N5 | U1 | F1 | E9 | C3 | ERR(periodicidad, fin) | ✘ |
| CA-PW-54 | A2 | M2 | T2 | I2 | J2 | P2 | N6 | U2 | F2 | E9 | C4 | ERR(dniPaciente, dniMedico, tipoPrueba, indicacion, justificacion, prioridad, periodicidad, fechaInicio, fin) | ✘ |
| CA-PW-55 | A1 | M1 | T3 | I3 | J3 | P1 | N1 | U1 | F1 | E3 | C1 | ERR(tipoPrueba, indicacion, justificacion) | ✘ |

### 7.5 VA

Mismo algoritmo, partiendo de W × Q (180 casos, el mínimo posible). Los **1.984 pares** quedan cubiertos con **182 casos**. Precondición, oráculo y postcondición: los del apartado 6.5.

| Id | W | D | M | T | I | J | P | Q | U | O | R | Z | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| VA-PW-001 | W1 | D1 | M1 | T1 | I1 | J1 | P1 | Q1 | U1 | O1 | R1 | Z1 | DATOS | ✘ |
| VA-PW-002 | W1 | D2 | M2 | T2 | I2 | J2 | P2 | Q2 | U2 | O2 | R2 | Z2 | DATOS | ✘ |
| VA-PW-003 | W1 | D3 | M3 | T1 | I3 | J3 | P3 | Q3 | U3 | O2 | R3 | Z3 | DATOS | ✘ |
| VA-PW-004 | W1 | D4 | M4 | T2 | I4 | J4 | P1 | Q4 | U2 | O1 | R4 | Z4 | NULO | ✘ |
| VA-PW-005 | W1 | D1 | M2 | T1 | I3 | J4 | P2 | Q5 | U1 | O1 | R5 | Z5 | DATOS | ✘ |
| VA-PW-006 | W1 | D2 | M1 | T2 | I4 | J3 | P3 | Q6 | U1 | O2 | R6 | Z6 | NULO | ✘ |
| VA-PW-007 | W1 | D3 | M4 | T2 | I2 | J1 | P2 | Q7 | U3 | O1 | R1 | Z7 | DATOS | ✘ |
| VA-PW-008 | W1 | D4 | M3 | T1 | I1 | J2 | P3 | Q8 | U3 | O1 | R2 | Z1 | NULO | ✘ |
| VA-PW-009 | W1 | D1 | M4 | T1 | I1 | J3 | P1 | Q9 | U2 | O2 | R3 | Z2 | DATOS | ✘ |
| VA-PW-010 | W2 | D2 | M2 | T2 | I1 | J1 | P2 | Q1 | U3 | O2 | R4 | Z3 | DATOS | ✘ |
| VA-PW-011 | W2 | D3 | M1 | T1 | I2 | J2 | P1 | Q2 | U1 | O1 | R5 | Z4 | DATOS | ✘ |
| VA-PW-012 | W2 | D4 | M4 | T2 | I3 | J1 | P3 | Q3 | U2 | O2 | R6 | Z5 | NULO ⚠ PX-1 | ✘ |
| VA-PW-013 | W2 | D1 | M3 | T1 | I4 | J2 | P2 | Q4 | U3 | O2 | R1 | Z6 | NULO | ✘ |
| VA-PW-014 | W2 | D2 | M1 | T1 | I3 | J4 | P1 | Q5 | U3 | O2 | R2 | Z7 | DATOS | ✘ |
| VA-PW-015 | W2 | D3 | M2 | T2 | I4 | J4 | P2 | Q6 | U2 | O1 | R3 | Z1 | NULO | ✘ |
| VA-PW-016 | W2 | D4 | M1 | T1 | I3 | J3 | P3 | Q7 | U1 | O1 | R4 | Z2 | NULO | ✘ |
| VA-PW-017 | W2 | D1 | M4 | T2 | I2 | J3 | P3 | Q8 | U1 | O2 | R5 | Z3 | NULO | ✘ |
| VA-PW-018 | W2 | D2 | M3 | T2 | I2 | J4 | P2 | Q9 | U3 | O1 | R6 | Z4 | NULO | ✘ |
| VA-PW-019 | W3 | D3 | M3 | T1 | I4 | J1 | P1 | Q1 | U2 | O1 | R2 | Z5 | DATOS | ✘ |
| VA-PW-020 | W3 | D4 | M2 | T2 | I2 | J1 | P3 | Q2 | U1 | O2 | R3 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-021 | W3 | D1 | M1 | T1 | I1 | J2 | P2 | Q3 | U2 | O1 | R4 | Z7 | NULO | ✘ |
| VA-PW-022 | W3 | D2 | M4 | T2 | I3 | J3 | P3 | Q4 | U3 | O2 | R5 | Z1 | NULO | ✘ |
| VA-PW-023 | W3 | D3 | M3 | T2 | I1 | J4 | P3 | Q5 | U2 | O1 | R1 | Z2 | DATOS | ✘ |
| VA-PW-024 | W3 | D4 | M2 | T1 | I1 | J2 | P1 | Q6 | U2 | O1 | R6 | Z3 | NULO | ✘ |
| VA-PW-025 | W3 | D1 | M2 | T1 | I1 | J3 | P1 | Q7 | U1 | O2 | R2 | Z4 | NULO | ✘ |
| VA-PW-026 | W3 | D2 | M1 | T2 | I3 | J2 | P1 | Q8 | U3 | O2 | R1 | Z5 | NULO | ✘ |
| VA-PW-027 | W3 | D3 | M3 | T1 | I3 | J1 | P1 | Q9 | U1 | O1 | R4 | Z6 | NULO | ✘ |
| VA-PW-028 | W4 | D4 | M4 | T2 | I4 | J2 | P3 | Q1 | U1 | O2 | R3 | Z7 | DATOS | ✘ |
| VA-PW-029 | W4 | D1 | M3 | T1 | I2 | J4 | P2 | Q2 | U3 | O1 | R6 | Z1 | NULO | ✘ |
| VA-PW-030 | W4 | D2 | M2 | T2 | I4 | J1 | P1 | Q3 | U2 | O2 | R5 | Z2 | DATOS | ✘ |
| VA-PW-031 | W4 | D3 | M1 | T1 | I1 | J3 | P2 | Q4 | U1 | O1 | R2 | Z3 | NULO | ✘ |
| VA-PW-032 | W4 | D4 | M4 | T2 | I3 | J1 | P2 | Q5 | U2 | O2 | R1 | Z4 | NULO | ✘ |
| VA-PW-033 | W4 | D1 | M3 | T1 | I2 | J3 | P3 | Q6 | U3 | O1 | R4 | Z5 | NULO | ✘ |
| VA-PW-034 | W4 | D2 | M3 | T2 | I1 | J4 | P1 | Q7 | U2 | O2 | R5 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-035 | W4 | D3 | M2 | T1 | I4 | J4 | P2 | Q8 | U2 | O1 | R6 | Z7 | NULO | ✘ |
| VA-PW-036 | W4 | D4 | M2 | T2 | I4 | J2 | P3 | Q9 | U1 | O2 | R1 | Z1 | DATOS | ✘ |
| VA-PW-037 | W5 | D1 | M1 | T1 | I2 | J3 | P1 | Q1 | U3 | O1 | R6 | Z2 | NULO | ✘ |
| VA-PW-038 | W5 | D2 | M4 | T2 | I4 | J4 | P2 | Q2 | U1 | O2 | R1 | Z3 | NULO | ✘ |
| VA-PW-039 | W5 | D3 | M1 | T1 | I2 | J1 | P3 | Q3 | U1 | O1 | R3 | Z4 | NULO | ✘ |
| VA-PW-040 | W5 | D4 | M2 | T2 | I1 | J2 | P1 | Q4 | U2 | O2 | R3 | Z5 | NULO | ✘ |
| VA-PW-041 | W5 | D1 | M4 | T1 | I3 | J2 | P2 | Q5 | U3 | O1 | R2 | Z6 | NULO | ✘ |
| VA-PW-042 | W5 | D4 | M3 | T2 | I3 | J1 | P3 | Q6 | U3 | O2 | R5 | Z7 | NULO | ✘ |
| VA-PW-043 | W5 | D2 | M1 | T1 | I4 | J2 | P1 | Q7 | U1 | O1 | R4 | Z1 | NULO | ✘ |
| VA-PW-044 | W5 | D2 | M4 | T2 | I2 | J1 | P2 | Q8 | U2 | O2 | R3 | Z2 | NULO | ✘ |
| VA-PW-045 | W5 | D3 | M1 | T1 | I1 | J3 | P3 | Q9 | U3 | O1 | R2 | Z3 | NULO | ✘ |
| VA-PW-046 | W6 | D1 | M2 | T2 | I3 | J4 | P1 | Q1 | U1 | O2 | R5 | Z4 | NULO | ✘ |
| VA-PW-047 | W6 | D3 | M3 | T1 | I1 | J3 | P2 | Q2 | U2 | O1 | R4 | Z5 | NULO | ✘ |
| VA-PW-048 | W6 | D4 | M4 | T2 | I2 | J4 | P3 | Q3 | U3 | O2 | R1 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-049 | W6 | D2 | M1 | T1 | I4 | J1 | P1 | Q4 | U1 | O1 | R6 | Z7 | NULO | ✘ |
| VA-PW-050 | W6 | D1 | M2 | T2 | I2 | J2 | P2 | Q5 | U2 | O2 | R3 | Z1 | DATOS | ✘ |
| VA-PW-051 | W6 | D3 | M4 | T1 | I3 | J3 | P3 | Q6 | U3 | O1 | R2 | Z2 | NULO | ✘ |
| VA-PW-052 | W6 | D4 | M3 | T2 | I4 | J4 | P1 | Q7 | U1 | O2 | R6 | Z3 | DATOS | ✘ |
| VA-PW-053 | W6 | D1 | M1 | T1 | I1 | J1 | P2 | Q8 | U2 | O1 | R4 | Z4 | NULO | ✘ |
| VA-PW-054 | W6 | D2 | M2 | T2 | I2 | J2 | P3 | Q9 | U3 | O2 | R5 | Z5 | NULO ⚠ PX-1 | ✘ |
| VA-PW-055 | W7 | D3 | M3 | T1 | I3 | J3 | P1 | Q1 | U1 | O1 | R1 | Z6 | NULO | ✘ |
| VA-PW-056 | W7 | D4 | M4 | T2 | I4 | J4 | P2 | Q2 | U2 | O2 | R2 | Z7 | NULO | ✘ |
| VA-PW-057 | W7 | D1 | M1 | T1 | I1 | J1 | P3 | Q3 | U3 | O1 | R3 | Z1 | NULO | ✘ |
| VA-PW-058 | W7 | D2 | M2 | T2 | I2 | J2 | P1 | Q4 | U1 | O2 | R4 | Z2 | NULO | ✘ |
| VA-PW-059 | W7 | D3 | M3 | T1 | I4 | J3 | P2 | Q5 | U2 | O1 | R6 | Z3 | NULO | ✘ |
| VA-PW-060 | W7 | D4 | M4 | T2 | I3 | J4 | P3 | Q6 | U3 | O2 | R5 | Z4 | NULO | ✘ |
| VA-PW-061 | W7 | D1 | M1 | T1 | I1 | J1 | P1 | Q7 | U1 | O1 | R3 | Z5 | NULO | ✘ |
| VA-PW-062 | W7 | D2 | M2 | T2 | I2 | J2 | P2 | Q8 | U2 | O2 | R1 | Z6 | NULO | ✘ |
| VA-PW-063 | W7 | D3 | M3 | T1 | I3 | J3 | P3 | Q9 | U3 | O1 | R2 | Z7 | NULO | ✘ |
| VA-PW-064 | W8 | D4 | M4 | T2 | I4 | J4 | P1 | Q1 | U1 | O2 | R4 | Z1 | DATOS | ✘ |
| VA-PW-065 | W8 | D1 | M1 | T1 | I3 | J1 | P2 | Q2 | U2 | O1 | R5 | Z2 | DATOS | ✘ |
| VA-PW-066 | W8 | D2 | M2 | T2 | I1 | J2 | P3 | Q3 | U3 | O2 | R2 | Z3 | DATOS | ✘ |
| VA-PW-067 | W8 | D3 | M3 | T1 | I2 | J3 | P1 | Q4 | U1 | O1 | R6 | Z4 | NULO | ✘ |
| VA-PW-068 | W8 | D4 | M4 | T2 | I4 | J4 | P2 | Q5 | U2 | O2 | R1 | Z5 | NULO ⚠ PX-1 | ✘ |
| VA-PW-069 | W8 | D1 | M1 | T1 | I1 | J1 | P3 | Q6 | U3 | O1 | R3 | Z6 | NULO | ✘ |
| VA-PW-070 | W8 | D2 | M2 | T2 | I2 | J2 | P1 | Q7 | U1 | O2 | R4 | Z7 | DATOS | ✘ |
| VA-PW-071 | W8 | D3 | M3 | T1 | I3 | J3 | P2 | Q8 | U2 | O1 | R5 | Z1 | NULO | ✘ |
| VA-PW-072 | W8 | D4 | M4 | T2 | I4 | J4 | P3 | Q9 | U3 | O2 | R6 | Z2 | DATOS | ✘ |
| VA-PW-073 | W9 | D1 | M1 | T1 | I1 | J1 | P1 | Q1 | U1 | O1 | R1 | Z3 | DATOS | ✘ |
| VA-PW-074 | W9 | D2 | M2 | T2 | I2 | J2 | P2 | Q2 | U2 | O2 | R2 | Z4 | NULO | ✘ |
| VA-PW-075 | W9 | D3 | M3 | T1 | I3 | J3 | P3 | Q3 | U3 | O1 | R3 | Z5 | DATOS | ✘ |
| VA-PW-076 | W9 | D4 | M4 | T2 | I4 | J4 | P1 | Q4 | U1 | O2 | R4 | Z6 | NULO | ✘ |
| VA-PW-077 | W9 | D1 | M1 | T1 | I1 | J1 | P2 | Q5 | U2 | O1 | R5 | Z7 | DATOS | ✘ |
| VA-PW-078 | W9 | D2 | M2 | T2 | I2 | J2 | P3 | Q6 | U3 | O2 | R6 | Z1 | NULO | ✘ |
| VA-PW-079 | W9 | D3 | M3 | T1 | I3 | J3 | P1 | Q7 | U1 | O1 | R1 | Z2 | DATOS | ✘ |
| VA-PW-080 | W9 | D4 | M4 | T2 | I4 | J4 | P2 | Q8 | U2 | O2 | R2 | Z3 | NULO | ✘ |
| VA-PW-081 | W9 | D1 | M1 | T1 | I1 | J1 | P3 | Q9 | U3 | O1 | R3 | Z4 | DATOS | ✘ |
| VA-PW-082 | W10 | D2 | M2 | T2 | I2 | J2 | P1 | Q1 | U1 | O2 | R4 | Z5 | NULO | ✘ |
| VA-PW-083 | W10 | D3 | M3 | T1 | I3 | J3 | P2 | Q2 | U2 | O1 | R5 | Z6 | NULO | ✘ |
| VA-PW-084 | W10 | D4 | M4 | T2 | I4 | J4 | P3 | Q3 | U3 | O2 | R6 | Z7 | NULO | ✘ |
| VA-PW-085 | W10 | D1 | M1 | T1 | I1 | J1 | P1 | Q4 | U1 | O1 | R1 | Z1 | NULO | ✘ |
| VA-PW-086 | W10 | D2 | M2 | T2 | I2 | J2 | P2 | Q5 | U2 | O2 | R2 | Z2 | NULO | ✘ |
| VA-PW-087 | W10 | D3 | M3 | T1 | I3 | J3 | P3 | Q6 | U3 | O1 | R3 | Z3 | NULO | ✘ |
| VA-PW-088 | W10 | D4 | M4 | T2 | I4 | J4 | P1 | Q7 | U1 | O2 | R4 | Z4 | NULO | ✘ |
| VA-PW-089 | W10 | D1 | M1 | T1 | I1 | J1 | P2 | Q8 | U2 | O1 | R5 | Z5 | NULO | ✘ |
| VA-PW-090 | W10 | D2 | M2 | T2 | I2 | J2 | P3 | Q9 | U3 | O2 | R6 | Z6 | NULO | ✘ |
| VA-PW-091 | W11 | D3 | M3 | T1 | I3 | J3 | P1 | Q1 | U1 | O1 | R1 | Z7 | DATOS | ✘ |
| VA-PW-092 | W11 | D4 | M4 | T2 | I4 | J4 | P2 | Q2 | U2 | O2 | R2 | Z1 | DATOS | ✘ |
| VA-PW-093 | W11 | D1 | M1 | T1 | I1 | J1 | P3 | Q3 | U3 | O1 | R3 | Z2 | DATOS | ✘ |
| VA-PW-094 | W11 | D2 | M2 | T2 | I2 | J2 | P1 | Q4 | U1 | O2 | R4 | Z3 | NULO | ✘ |
| VA-PW-095 | W11 | D3 | M3 | T1 | I3 | J3 | P2 | Q5 | U2 | O1 | R5 | Z4 | DATOS | ✘ |
| VA-PW-096 | W11 | D4 | M4 | T2 | I4 | J4 | P3 | Q6 | U3 | O2 | R6 | Z5 | NULO | ✘ |
| VA-PW-097 | W11 | D1 | M1 | T1 | I1 | J1 | P1 | Q7 | U1 | O1 | R1 | Z6 | DATOS | ✘ |
| VA-PW-098 | W11 | D2 | M2 | T2 | I2 | J2 | P2 | Q8 | U2 | O2 | R2 | Z7 | NULO | ✘ |
| VA-PW-099 | W11 | D3 | M3 | T1 | I3 | J3 | P3 | Q9 | U3 | O1 | R3 | Z1 | DATOS | ✘ |
| VA-PW-100 | W12 | D4 | M4 | T2 | I4 | J4 | P1 | Q1 | U1 | O2 | R4 | Z2 | DATOS | ✘ |
| VA-PW-101 | W12 | D1 | M1 | T1 | I1 | J1 | P2 | Q2 | U2 | O1 | R5 | Z3 | DATOS | ✘ |
| VA-PW-102 | W12 | D2 | M2 | T2 | I2 | J2 | P3 | Q3 | U3 | O2 | R6 | Z4 | NULO | ✘ |
| VA-PW-103 | W12 | D3 | M3 | T1 | I3 | J3 | P1 | Q4 | U1 | O1 | R1 | Z5 | NULO | ✘ |
| VA-PW-104 | W12 | D4 | M4 | T2 | I4 | J4 | P2 | Q5 | U2 | O2 | R2 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-105 | W12 | D1 | M1 | T1 | I1 | J1 | P3 | Q6 | U3 | O1 | R3 | Z7 | NULO | ✘ |
| VA-PW-106 | W12 | D2 | M2 | T2 | I2 | J2 | P1 | Q7 | U1 | O2 | R4 | Z1 | DATOS | ✘ |
| VA-PW-107 | W12 | D3 | M3 | T1 | I3 | J3 | P2 | Q8 | U2 | O1 | R5 | Z2 | NULO | ✘ |
| VA-PW-108 | W12 | D4 | M4 | T2 | I4 | J4 | P3 | Q9 | U3 | O2 | R6 | Z3 | DATOS | ✘ |
| VA-PW-109 | W13 | D1 | M1 | T1 | I1 | J1 | P1 | Q1 | U1 | O1 | R1 | Z4 | NULO | ✘ |
| VA-PW-110 | W13 | D2 | M2 | T2 | I2 | J2 | P2 | Q2 | U2 | O2 | R2 | Z5 | NULO | ✘ |
| VA-PW-111 | W13 | D3 | M3 | T1 | I3 | J3 | P3 | Q3 | U3 | O1 | R3 | Z6 | NULO | ✘ |
| VA-PW-112 | W13 | D4 | M4 | T2 | I4 | J4 | P1 | Q4 | U1 | O2 | R4 | Z7 | NULO | ✘ |
| VA-PW-113 | W13 | D1 | M1 | T1 | I1 | J1 | P2 | Q5 | U2 | O1 | R5 | Z1 | NULO | ✘ |
| VA-PW-114 | W13 | D2 | M2 | T2 | I2 | J2 | P3 | Q6 | U3 | O2 | R6 | Z2 | NULO | ✘ |
| VA-PW-115 | W13 | D3 | M3 | T1 | I3 | J3 | P1 | Q7 | U1 | O1 | R1 | Z3 | NULO | ✘ |
| VA-PW-116 | W13 | D4 | M4 | T2 | I4 | J4 | P2 | Q8 | U2 | O2 | R2 | Z4 | NULO | ✘ |
| VA-PW-117 | W13 | D1 | M1 | T1 | I1 | J1 | P3 | Q9 | U3 | O1 | R3 | Z5 | NULO | ✘ |
| VA-PW-118 | W14 | D2 | M2 | T2 | I2 | J2 | P1 | Q1 | U1 | O2 | R4 | Z6 | NULO | ✘ |
| VA-PW-119 | W14 | D3 | M3 | T1 | I3 | J3 | P2 | Q2 | U2 | O1 | R5 | Z7 | NULO | ✘ |
| VA-PW-120 | W14 | D4 | M4 | T2 | I4 | J4 | P3 | Q3 | U3 | O2 | R6 | Z1 | NULO | ✘ |
| VA-PW-121 | W14 | D1 | M1 | T1 | I1 | J1 | P1 | Q4 | U1 | O1 | R1 | Z2 | NULO | ✘ |
| VA-PW-122 | W14 | D2 | M2 | T2 | I2 | J2 | P2 | Q5 | U2 | O2 | R2 | Z3 | NULO | ✘ |
| VA-PW-123 | W14 | D3 | M3 | T1 | I3 | J3 | P3 | Q6 | U3 | O1 | R3 | Z4 | NULO | ✘ |
| VA-PW-124 | W14 | D4 | M4 | T2 | I4 | J4 | P1 | Q7 | U1 | O2 | R4 | Z5 | NULO | ✘ |
| VA-PW-125 | W14 | D1 | M1 | T1 | I1 | J1 | P2 | Q8 | U2 | O1 | R5 | Z6 | NULO | ✘ |
| VA-PW-126 | W14 | D2 | M2 | T2 | I2 | J2 | P3 | Q9 | U3 | O2 | R6 | Z7 | NULO | ✘ |
| VA-PW-127 | W15 | D3 | M3 | T1 | I3 | J3 | P1 | Q1 | U1 | O1 | R1 | Z1 | DATOS | ✘ |
| VA-PW-128 | W15 | D4 | M4 | T2 | I4 | J4 | P2 | Q2 | U2 | O2 | R2 | Z2 | DATOS | ✘ |
| VA-PW-129 | W15 | D1 | M1 | T1 | I1 | J1 | P3 | Q3 | U3 | O1 | R3 | Z3 | DATOS | ✘ |
| VA-PW-130 | W15 | D2 | M2 | T2 | I2 | J2 | P1 | Q4 | U1 | O2 | R4 | Z4 | NULO | ✘ |
| VA-PW-131 | W15 | D3 | M3 | T1 | I3 | J3 | P2 | Q5 | U2 | O1 | R5 | Z5 | DATOS | ✘ |
| VA-PW-132 | W15 | D4 | M4 | T2 | I4 | J4 | P3 | Q6 | U3 | O2 | R6 | Z6 | NULO | ✘ |
| VA-PW-133 | W15 | D1 | M1 | T1 | I1 | J1 | P1 | Q7 | U1 | O1 | R1 | Z7 | DATOS | ✘ |
| VA-PW-134 | W15 | D2 | M2 | T2 | I2 | J2 | P2 | Q8 | U2 | O2 | R2 | Z1 | NULO | ✘ |
| VA-PW-135 | W15 | D3 | M3 | T1 | I3 | J3 | P3 | Q9 | U3 | O1 | R3 | Z2 | DATOS | ✘ |
| VA-PW-136 | W16 | D4 | M4 | T2 | I4 | J4 | P1 | Q1 | U1 | O2 | R4 | Z3 | DATOS | ✘ |
| VA-PW-137 | W16 | D1 | M1 | T1 | I1 | J1 | P2 | Q2 | U2 | O1 | R5 | Z4 | DATOS | ✘ |
| VA-PW-138 | W16 | D2 | M2 | T2 | I2 | J2 | P3 | Q3 | U3 | O2 | R6 | Z5 | NULO ⚠ PX-1 | ✘ |
| VA-PW-139 | W16 | D3 | M3 | T1 | I3 | J3 | P1 | Q4 | U1 | O1 | R1 | Z6 | NULO | ✘ |
| VA-PW-140 | W16 | D4 | M4 | T2 | I4 | J4 | P2 | Q5 | U2 | O2 | R2 | Z7 | DATOS | ✘ |
| VA-PW-141 | W16 | D1 | M1 | T1 | I1 | J1 | P3 | Q6 | U3 | O1 | R3 | Z1 | NULO | ✘ |
| VA-PW-142 | W16 | D2 | M2 | T2 | I2 | J2 | P1 | Q7 | U1 | O2 | R4 | Z2 | DATOS | ✘ |
| VA-PW-143 | W16 | D3 | M3 | T1 | I3 | J3 | P2 | Q8 | U2 | O1 | R5 | Z3 | NULO | ✘ |
| VA-PW-144 | W16 | D4 | M4 | T2 | I4 | J4 | P3 | Q9 | U3 | O2 | R6 | Z4 | NULO | ✘ |
| VA-PW-145 | W17 | D1 | M1 | T1 | I1 | J1 | P1 | Q1 | U1 | O1 | R1 | Z5 | NULO ⚠ PX-1 | ✘ |
| VA-PW-146 | W17 | D2 | M2 | T2 | I2 | J2 | P2 | Q2 | U2 | O2 | R2 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-147 | W17 | D3 | M3 | T1 | I3 | J3 | P3 | Q3 | U3 | O1 | R3 | Z7 | NULO ⚠ PX-1 | ✘ |
| VA-PW-148 | W17 | D4 | M4 | T2 | I4 | J4 | P1 | Q4 | U1 | O2 | R4 | Z1 | NULO | ✘ |
| VA-PW-149 | W17 | D1 | M1 | T1 | I1 | J1 | P2 | Q5 | U2 | O1 | R5 | Z2 | NULO ⚠ PX-1 | ✘ |
| VA-PW-150 | W17 | D2 | M2 | T2 | I2 | J2 | P3 | Q6 | U3 | O2 | R6 | Z3 | NULO | ✘ |
| VA-PW-151 | W17 | D3 | M3 | T1 | I3 | J3 | P1 | Q7 | U1 | O1 | R1 | Z4 | NULO ⚠ PX-1 | ✘ |
| VA-PW-152 | W17 | D4 | M4 | T2 | I4 | J4 | P2 | Q8 | U2 | O2 | R2 | Z5 | NULO | ✘ |
| VA-PW-153 | W17 | D1 | M1 | T1 | I1 | J1 | P3 | Q9 | U3 | O1 | R3 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-154 | W18 | D2 | M2 | T2 | I2 | J2 | P1 | Q1 | U1 | O2 | R4 | Z7 | DATOS | ✘ |
| VA-PW-155 | W18 | D3 | M3 | T1 | I3 | J3 | P2 | Q2 | U2 | O1 | R5 | Z1 | DATOS | ✘ |
| VA-PW-156 | W18 | D4 | M4 | T2 | I4 | J4 | P3 | Q3 | U3 | O2 | R6 | Z2 | DATOS | ✘ |
| VA-PW-157 | W18 | D1 | M1 | T1 | I1 | J1 | P1 | Q4 | U1 | O1 | R1 | Z3 | NULO | ✘ |
| VA-PW-158 | W18 | D2 | M2 | T2 | I2 | J2 | P2 | Q5 | U2 | O2 | R2 | Z4 | NULO | ✘ |
| VA-PW-159 | W18 | D3 | M3 | T1 | I3 | J3 | P3 | Q6 | U3 | O1 | R3 | Z5 | NULO | ✘ |
| VA-PW-160 | W18 | D4 | M4 | T2 | I4 | J4 | P1 | Q7 | U1 | O2 | R4 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-161 | W18 | D1 | M1 | T1 | I1 | J1 | P2 | Q8 | U2 | O1 | R5 | Z7 | NULO | ✘ |
| VA-PW-162 | W18 | D2 | M2 | T2 | I2 | J2 | P3 | Q9 | U3 | O2 | R6 | Z1 | DATOS | ✘ |
| VA-PW-163 | W19 | D3 | M3 | T1 | I3 | J3 | P1 | Q1 | U1 | O1 | R1 | Z2 | NULO ⚠ PX-1 | ✘ |
| VA-PW-164 | W19 | D4 | M4 | T2 | I4 | J4 | P2 | Q2 | U2 | O2 | R2 | Z3 | NULO ⚠ PX-1 | ✘ |
| VA-PW-165 | W19 | D1 | M1 | T1 | I1 | J1 | P3 | Q3 | U3 | O1 | R3 | Z4 | NULO ⚠ PX-1 | ✘ |
| VA-PW-166 | W19 | D2 | M2 | T2 | I2 | J2 | P1 | Q4 | U1 | O2 | R4 | Z5 | NULO | ✘ |
| VA-PW-167 | W19 | D3 | M3 | T1 | I3 | J3 | P2 | Q5 | U2 | O1 | R5 | Z6 | NULO ⚠ PX-1 | ✘ |
| VA-PW-168 | W19 | D4 | M4 | T2 | I4 | J4 | P3 | Q6 | U3 | O2 | R6 | Z7 | NULO | ✘ |
| VA-PW-169 | W19 | D1 | M1 | T1 | I1 | J1 | P1 | Q7 | U1 | O1 | R1 | Z1 | NULO ⚠ PX-1 | ✘ |
| VA-PW-170 | W19 | D2 | M2 | T2 | I2 | J2 | P2 | Q8 | U2 | O2 | R2 | Z2 | NULO | ✘ |
| VA-PW-171 | W19 | D3 | M3 | T1 | I3 | J3 | P3 | Q9 | U3 | O1 | R3 | Z3 | NULO ⚠ PX-1 | ✘ |
| VA-PW-172 | W20 | D4 | M4 | T2 | I4 | J4 | P1 | Q1 | U1 | O2 | R4 | Z4 | NULO | ✘ |
| VA-PW-173 | W20 | D1 | M1 | T1 | I1 | J1 | P2 | Q2 | U2 | O1 | R5 | Z5 | NULO | ✘ |
| VA-PW-174 | W20 | D2 | M2 | T2 | I2 | J2 | P3 | Q3 | U3 | O2 | R6 | Z6 | NULO | ✘ |
| VA-PW-175 | W20 | D3 | M3 | T1 | I3 | J3 | P1 | Q4 | U1 | O1 | R1 | Z7 | NULO | ✘ |
| VA-PW-176 | W20 | D4 | M4 | T2 | I4 | J4 | P2 | Q5 | U2 | O2 | R2 | Z1 | NULO | ✘ |
| VA-PW-177 | W20 | D1 | M1 | T1 | I1 | J1 | P3 | Q6 | U3 | O1 | R3 | Z2 | NULO | ✘ |
| VA-PW-178 | W20 | D2 | M2 | T2 | I2 | J2 | P1 | Q7 | U1 | O2 | R4 | Z3 | NULO | ✘ |
| VA-PW-179 | W20 | D3 | M3 | T1 | I3 | J3 | P2 | Q8 | U2 | O1 | R5 | Z4 | NULO | ✘ |
| VA-PW-180 | W20 | D4 | M4 | T2 | I4 | J4 | P3 | Q9 | U3 | O2 | R6 | Z5 | NULO | ✘ |
| VA-PW-181 | W1 | D1 | M1 | T1 | I1 | J1 | P1 | Q5 | U1 | O1 | R4 | Z1 | NULO | ✘ |
| VA-PW-182 | W1 | D2 | M2 | T2 | I2 | J2 | P2 | Q6 | U2 | O2 | R1 | Z1 | NULO | ✘ |

### 7.6 Comprobación con PICT

En esta carpeta hay un modelo por unidad con más de dos variables (`CdU13-SS.pict.txt`, y lo mismo con SC, PF, CA y VA), porque un fichero de PICT describe un solo modelo. Con cada uno va una semilla con los casos de las tablas anteriores (`CdU13-SS.semilla.txt`, etc.).

- `pict CdU13-SS.pict.txt` genera un conjunto propio de PICT, para comparar el número de casos.
- `pict CdU13-SS.pict.txt /e:CdU13-SS.semilla.txt` parte de los casos de la tabla. Si ya cubren todos los pares, PICT no tiene que añadir ninguno.

PICT puede dar otro número de casos, porque usa otro algoritmo; lo que hay que comparar es la cobertura de los pares. Los modelos no usan `~`, porque aquí también cuentan los pares de dos valores inválidos. PICT no está instalado en el equipo en que se hizo el diseño, así que esta comprobación no se ha ejecutado.

### 7.7 Unidades con dos variables

**SI · `ServicioSolicitudSeguimientoImpl.buscarPorId`**

Precondición: repositorio falso que responde según Z. Postcondición: el repositorio recibe el id tal cual, una vez.

| Id | Objetivo | X | Z | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SI-PW-01 | La encuentra | X1 | Z1 | la solicitud | ◐ `ServicioSolicitudSeguimientoImplTest.conNumeroDeRepeticionesGeneraUnaPendientePorRepeticion` (falta la postcondición) |
| SI-PW-02 | No la encuentra | X1 | Z2 | vacío | ✘ |
| SI-PW-03 | Id null | X2 | Z2 | vacío | ✘ |

**SP · `ServicioSolicitudSeguimientoImpl.buscarPorPaciente`**

Precondición: repositorio falso que responde según W. Postcondición: el repositorio recibe `12345678Z` (Y1 e Y2) o null (Y3), una vez.

| Id | Objetivo | Y | W | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| SP-PW-01 | Tiene solicitudes | Y1 | W1 | la lista | ✘ |
| SP-PW-02 | No tiene | Y1 | W2 | lista vacía | ✘ |
| SP-PW-03 | DNI sin normalizar, tiene | Y2 | W1 | la lista | ◐ `ServicioSolicitudSeguimientoImplTest.guardaLosDatosDeLaSolicitudNormalizados` (solo minúscula; falta la postcondición) |
| SP-PW-04 | DNI sin normalizar, no tiene | Y2 | W2 | lista vacía | ✘ |
| SP-PW-05 | DNI null | Y3 | W2 | lista vacía | ✘ |

**CS · `ControladorSolicitudSeguimiento.solicitar`**

Precondición: servicio falso que responde según S. Postcondición: el servicio recibe los datos una vez y sin cambios.

| Id | Objetivo | J | S | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CS-PW-01 | Registrada | J1 | S1 | `(true, "Solicitud de seguimiento de TAC registrada con 3 solicitudes pendientes de cita.", "SEG-1", las 3)` | ◐ `ControladorSolicitudSeguimientoTest.solicitudConRepeticionesDevuelveResultadoCorrecto` (faltan las repeticiones y la postcondición) |
| CS-PW-02 | Datos rechazados | J1 | S2 | error con su mensaje | ◐ `ControladorSolicitudSeguimientoTest.campoObligatorioVacioDevuelveError` (falta la postcondición) |
| CS-PW-03 | No es médico | J1 | S3 | error con su mensaje | ◐ `ControladorSolicitudSeguimientoTest.usuarioNoMedicoDevuelveErrorConMensaje` (falta la postcondición) |
| CS-PW-04 | El tipo no admite seguimiento | J1 | S4 | error con su mensaje | ◐ `ControladorSolicitudSeguimientoTest.tipoSinSeguimientoDevuelveErrorConMensaje` (falta la postcondición) |
| CS-PW-05 | Fallo de persistencia | J1 | S5 | error con `ERROR_INTERNO`, sin `detalle interno` | ◐ `ControladorSolicitudSeguimientoTest.falloDePersistenciaDevuelveMensajeGenerico` (falta la postcondición) |
| CS-PW-06 | Fallo no previsto | J1 | S6 | `NullPointerException` | ✘ |
| CS-PW-07 | Datos null, registrada | J2 | S1 | como CS-PW-01 | ✘ |
| CS-PW-08 | Datos null, rechazados | J2 | S2 | error con su mensaje | ◐ `ControladorSolicitudSeguimientoTest.datosNulosDevuelvenError` (faltan el mensaje y la postcondición) |
| CS-PW-09 | Datos null, no es médico | J2 | S3 | error con su mensaje | ✘ |
| CS-PW-10 | Datos null, el tipo no admite | J2 | S4 | error con su mensaje | ✘ |
| CS-PW-11 | Datos null, fallo de persistencia | J2 | S5 | error con `ERROR_INTERNO` | ✘ |
| CS-PW-12 | Datos null, fallo no previsto | J2 | S6 | `NullPointerException` | ✘ |

**MG · `SolicitudSeguimientoRepositorioEnMemoria.guardar`**

| Id | Objetivo | N | Q | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|---|
| MG-PW-01 | Guardar en vacío | N1 | Q1 | sin excepción | está N1 | ◐ `ServicioSolicitudSeguimientoImplTest.conNumeroDeRepeticionesGeneraUnaPendientePorRepeticion` (a través del servicio) |
| MG-PW-02 | Sustituir la del mismo id | N1 | Q2 | sin excepción | está N1 y no la anterior; una sola del paciente | ✘ |
| MG-PW-03 | Guardar junto a otra | N1 | Q3 | sin excepción | están las dos | ✘ |
| MG-PW-04 | Null en vacío | N2 | Q1 | `NullPointerException` | sigue vacío | ✘ |
| MG-PW-05 | Null con la misma | N2 | Q2 | `NullPointerException` | sin cambios | ✘ |
| MG-PW-06 | Null con otra | N2 | Q3 | `NullPointerException` | sin cambios | ✘ |

**MI · `SolicitudSeguimientoRepositorioEnMemoria.buscarPorId`** (postcondición: el mapa no cambia)

| Id | Objetivo | X | Q | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| MI-PW-01 | Buscar en vacío | X1 | Q1 | vacío | ✘ |
| MI-PW-02 | Buscar la que está | X1 | Q2 | la solicitud | ✘ |
| MI-PW-03 | Buscar otra en vacío | X2 | Q1 | vacío | ✘ |
| MI-PW-04 | Buscar otra | X2 | Q2 | vacío | ✘ |
| MI-PW-05 | Null en vacío | X3 | Q1 | vacío | ✘ |
| MI-PW-06 | Null | X3 | Q2 | vacío | ✘ |

**MP · `SolicitudSeguimientoRepositorioEnMemoria.buscarPorPaciente`** (postcondición: el mapa no cambia)

| Id | Objetivo | Y | L | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| MP-PW-01 | En vacío | Y1 | L1 | lista vacía | ◐ `ServicioSolicitudSeguimientoImplTest.rechazaUsuarioQueNoEsMedico` (a través del servicio) |
| MP-PW-02 | Una | Y1 | L2 | esa | ✘ |
| MP-PW-03 | Dos, con otra de otro paciente | Y1 | L3 | las dos, en orden de llegada | ✘ |
| MP-PW-04 | Minúscula, en vacío | Y2 | L1 | lista vacía | ✘ |
| MP-PW-05 | Minúscula, una | Y2 | L2 | esa | ✘ |
| MP-PW-06 | Minúscula, dos | Y2 | L3 | las dos, en orden de llegada | ✘ |
| MP-PW-07 | Otro, en vacío | Y3 | L1 | lista vacía | ✘ |
| MP-PW-08 | Otro, una | Y3 | L2 | lista vacía | ✘ |
| MP-PW-09 | Otro, dos | Y3 | L3 | lista vacía | ✘ |
| MP-PW-10 | Null, en vacío | Y4 | L1 | lista vacía | ✘ |
| MP-PW-11 | Null, una | Y4 | L2 | lista vacía | ✘ |
| MP-PW-12 | Null, dos | Y4 | L3 | lista vacía | ✘ |

**RM · `RegistroMedicosSimulado.esMedico`**

| Id | Objetivo | R | S | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| RM-PW-01 | Médico | R1 | S1 | true | ✔ `SimuladosSeguimientoTest.elRegistroReconoceLosMedicosFicticios` |
| RM-PW-02 | Médico, registro vacío | R1 | S2 | false | ✘ |
| RM-PW-03 | Médico, registrado en minúscula | R1 | S3 | true ⚠ PX-7 | ✘ |
| RM-PW-04 | Sin normalizar | R2 | S1 | true | ✔ `SimuladosSeguimientoTest.elRegistroReconoceLosMedicosFicticios` (con `␣00000002w␣`) |
| RM-PW-05 | Sin normalizar, registro vacío | R2 | S2 | false | ✘ |
| RM-PW-06 | Sin normalizar, registrado en minúscula | R2 | S3 | true ⚠ PX-7 | ✘ |
| RM-PW-07 | Otra persona | R3 | S1 | false | ✔ `SimuladosSeguimientoTest.elRegistroReconoceLosMedicosFicticios` |
| RM-PW-08 | Otra persona, registro vacío | R3 | S2 | false | ✘ |
| RM-PW-09 | Otra persona, registro en minúscula | R3 | S3 | false | ✘ |
| RM-PW-10 | Vacío | R4 | S1 | false | ✘ |
| RM-PW-11 | Vacío, registro vacío | R4 | S2 | false | ✘ |
| RM-PW-12 | Vacío, registro en minúscula | R4 | S3 | false | ✘ |
| RM-PW-13 | Null | R5 | S1 | false | ✔ `SimuladosSeguimientoTest.elRegistroReconoceLosMedicosFicticios` |
| RM-PW-14 | Null, registro vacío | R5 | S2 | false | ✘ |
| RM-PW-15 | Null, registro en minúscula | R5 | S3 | false | ✘ |

**CC · constructor de `ControladorSolicitarSeguimientoImpl`**

| Id | Objetivo | vista | cliente | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|---|
| CC-PW-01 | Creación correcta | objeto | objeto | objeto creado que usa ambos | — | ✔ `ControladorSolicitarSeguimientoImplTest.solicitudCorrectaConRepeticionesMuestraElMensajeYLasRepeticiones` |
| CC-PW-02 | Vista obligatoria | null | objeto | `NullPointerException` | no se crea | ✔ `ControladorSolicitarSeguimientoImplTest.constructorRechazaDependenciasNulas` |
| CC-PW-03 | Cliente obligatorio | objeto | null | `NullPointerException` | no se crea | ✔ `ControladorSolicitarSeguimientoImplTest.constructorRechazaDependenciasNulas` |
| CC-PW-04 | Ambos obligatorios | null | null | `NullPointerException` | no se crea | ✘ |

**CH · `ClienteSeguimientosHttp.solicitar`**

Precondición: `HttpClient` falso que responde según H. Postcondición: se envía una sola petición, `POST http://localhost:7070/seguimientos`, con los datos en JSON (fechas `aaaa-mm-dd`, campos nulos como `null`). `EC` es `ErrorComunicacionException`.

| Id | Objetivo | Y | H | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| CH-PW-01 | Aceptada | Y1 | H1 | `(true, mensaje, "SEG-1", las 2)` | ◐ `ClienteSeguimientosHttpTest.convierteLaRespuestaCorrectaConSusRepeticiones` y `.enviaLosDatosEnJsonConElFormatoDelServidor` (faltan el mensaje y dos campos del JSON) |
| CH-PW-02 | Rechazada | Y1 | H2 | `(false, mensaje, null, vacía)` | ◐ `ClienteSeguimientosHttpTest.devuelveElRechazoDelServidor` (falta la petición) |
| CH-PW-03 | No es JSON | Y1 | H3 | EC | ◐ `ClienteSeguimientosHttpTest.respuestaQueNoEsUnResultadoEsErrorDeComunicacion` (falta la petición) |
| CH-PW-04 | Cuerpo vacío | Y1 | H4 | EC | ✘ |
| CH-PW-05 | JSON nulo | Y1 | H5 | EC ⚠ PX-3 | ✘ |
| CH-PW-06 | Otro JSON | Y1 | H6 | EC | ✘ |
| CH-PW-07 | Fallo de red | Y1 | H7 | EC con la causa | ◐ `ClienteSeguimientosHttpTest.servidorParadoEsErrorDeComunicacion` (falta la causa) |
| CH-PW-08 | Interrumpido | Y1 | H8 | EC, hilo marcado como interrumpido | ✘ |
| CH-PW-09 | Sin lista | Y1 | H9 | `(false, "Error", null, vacía)` | ◐ `ClienteSeguimientosHttpTest.sinListaDeRepeticionesDevuelveListaVacia` (faltan los demás campos y la petición) |
| CH-PW-10 | Datos null, aceptada | Y2 | H1 | `(true, mensaje, "SEG-1", las 2)` | ✘ |
| CH-PW-11 | Datos null, rechazada | Y2 | H2 | `(false, mensaje, null, vacía)` | ✘ |
| CH-PW-12 | Datos null, no es JSON | Y2 | H3 | EC | ✘ |
| CH-PW-13 | Datos null, cuerpo vacío | Y2 | H4 | EC | ✘ |
| CH-PW-14 | Datos null, JSON nulo | Y2 | H5 | EC ⚠ PX-3 | ✘ |
| CH-PW-15 | Datos null, otro JSON | Y2 | H6 | EC | ✘ |
| CH-PW-16 | Datos null, fallo de red | Y2 | H7 | EC con la causa | ✘ |
| CH-PW-17 | Datos null, interrumpido | Y2 | H8 | EC, hilo marcado como interrumpido | ✘ |
| CH-PW-18 | Datos null, sin lista | Y2 | H9 | `(false, "Error", null, vacía)` | ✘ |
| CH-PW-19 | Fecha límite, aceptada | Y3 | H1 | `(true, mensaje, "SEG-1", las 2)` | ◐ `ClienteSeguimientosHttpTest.enviaLaFechaLimiteComoAaaaMmDd` (faltan el resultado y los demás campos) |
| CH-PW-20 | Fecha límite, rechazada | Y3 | H2 | `(false, mensaje, null, vacía)` | ✘ |
| CH-PW-21 | Fecha límite, no es JSON | Y3 | H3 | EC | ✘ |
| CH-PW-22 | Fecha límite, cuerpo vacío | Y3 | H4 | EC | ✘ |
| CH-PW-23 | Fecha límite, JSON nulo | Y3 | H5 | EC ⚠ PX-3 | ✘ |
| CH-PW-24 | Fecha límite, otro JSON | Y3 | H6 | EC | ✘ |
| CH-PW-25 | Fecha límite, fallo de red | Y3 | H7 | EC con la causa | ✘ |
| CH-PW-26 | Fecha límite, interrumpido | Y3 | H8 | EC, hilo marcado como interrumpido | ✘ |
| CH-PW-27 | Fecha límite, sin lista | Y3 | H9 | `(false, "Error", null, vacía)` | ✘ |

**CU · constructor de `ClienteSeguimientosHttp`**

| Id | Objetivo | U | http | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|---|
| CU-PW-01 | Sin barra final | U1 | objeto | objeto creado | envía a `http://localhost:7070/seguimientos` | ✘ |
| CU-PW-02 | Con una barra | U2 | objeto | objeto creado | envía a `http://localhost:7070/seguimientos` | ✔ `ClienteSeguimientosHttpTest.cliente` (lo usan sus tests, que reciben la petición en `/seguimientos`) |
| CU-PW-03 | Con varias barras | U3 | objeto | objeto creado | envía a `http://localhost:7070/seguimientos` | ✘ |
| CU-PW-04 | URL obligatoria | U4 | objeto | `NullPointerException` | no se crea | ✘ |
| CU-PW-05 | No es una URI | U5 | objeto | `IllegalArgumentException` | no se crea | ✘ |
| CU-PW-06 | Sin esquema | U6 | objeto | objeto creado | — | ✘ |
| CU-PW-07 | http obligatorio | U1 | null | `NullPointerException` | no se crea | ✘ |
| CU-PW-08 | http null, una barra | U2 | null | `NullPointerException` | no se crea | ✘ |
| CU-PW-09 | http null, varias barras | U3 | null | `NullPointerException` | no se crea | ✘ |
| CU-PW-10 | Ambos null | U4 | null | `NullPointerException` | no se crea | ✘ |
| CU-PW-11 | http null y no es una URI | U5 | null | `IllegalArgumentException` o `NullPointerException` (el contrato no fija el orden) | no se crea | ✘ |
| CU-PW-12 | http null, sin esquema | U6 | null | `NullPointerException` | no se crea | ✘ |
| CU-PX-01 | Enviar con una URL sin esquema | U6, datos Y1 | objeto | `ErrorComunicacionException` ⚠ PX-4 | no se envía nada | ✘ |

El constructor de un parámetro delega en este con un `HttpClient` real; lo ejecutan los tests actuales.

---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números de decisión son los del apartado 1. Las precondiciones y postcondiciones son las del caso al que remite cada fila.

### 8.1 SS (d1 a d15)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-DC-01 | d1 a d12 y d15 false; d13 true; d14 true y false | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | = SS-EU-01 |
| SS-DC-02 | d1 true | `datos` null | `DatosSeguimientoInvalidosException` | PC2 | = SS-EU-61 (✔) |
| SS-DC-03 | d11 true | D3 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(dniPaciente) | PC2 | = SS-EU-14 |
| SS-DC-04 | d2 true | D1 M1 G2 T1 C1 I1 J1 P3 N1 U3 F3 K2 E1 B1 | UNM | PC2 | = SS-EU-23 (✔) |
| SS-DC-05 | d12 true | D1 M1 G1 T1 C1 I1 J1 P4 N1 U3 F3 K2 E1 B1 | DI(prioridad) | PC2 | = SS-EU-39 |
| SS-DC-06 | d3 true | D1 M1 G1 T1 C2 I1 J1 P3 N1 U3 F3 K2 E1 B1 | DI(tipoPrueba) | PC2 | = SS-EU-28 |
| SS-DC-07 | d4 true | D1 M1 G1 T1 C3 I1 J1 P3 N1 U3 F3 K2 E1 B1 | TSS | PC2 | = SS-EU-29 |
| SS-DC-08 | d5 true | D1 M1 G1 T1 C1 I1 J1 P3 N4 U1 F3 K2 E1 B1 | DI(cada) | PC2 | = SS-EU-40 |
| SS-DC-09 | d6 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F2 K2 E1 B1 | DI(fechaInicio) | PC2 | = SS-EU-46 |
| SS-DC-10 | d7 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E9 B1 | DI(fin) | PC2 | = SS-EU-51 |
| SS-DC-11 | d8 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E7 B1 | DI(fin) | PC2 | = SS-EU-49 |
| SS-DC-12 | d9 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E6 B1 | DI(fin) | PC2 | = SS-EU-48 |
| SS-DC-13 | d10 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E13 B1 | DI(fin) | PC2 | = SS-EU-53 |
| SS-DC-14 | d13 false y d15 true | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E20 B1 | DI(fin) | PC2 | = SS-EU-55 |

| Decisión | true | false |
|---|---|---|
| d1 `datos == null` | SS-DC-02 | SS-DC-01 |
| d2 no es médico | SS-DC-04 | SS-DC-01 |
| d3 el tipo no existe | SS-DC-06 | SS-DC-01 |
| d4 el tipo no admite seguimiento | SS-DC-07 | SS-DC-01 |
| d5 `cada <= 0` | SS-DC-08 | SS-DC-01 |
| d6 inicio anterior a hoy | SS-DC-09 | SS-DC-01 |
| d7 `conRepeticiones == conFechaLimite` | SS-DC-10 | SS-DC-01 |
| d8 `conRepeticiones && numeroRepeticiones < 1` | SS-DC-11 | SS-DC-01 |
| d9 `conRepeticiones && numeroRepeticiones > 100` | SS-DC-12 | SS-DC-01 |
| d10 `conFechaLimite && !fechaLimite.isAfter(fechaInicio)` | SS-DC-13 | SS-DC-01 |
| d11 `valor == null \|\| valor.isBlank()` | SS-DC-03 | SS-DC-01 |
| d12 `valor == null` | SS-DC-05 | SS-DC-01 |
| d13 `numeroRepeticiones != null` | SS-DC-01 | SS-DC-14 |
| d14 `terminado` | SS-DC-01 | SS-DC-01 |
| d15 ya hay 100 repeticiones | SS-DC-14 | SS-DC-01 |

Catorce casos es el mínimo: d1 a d12 acaban cada una en una excepción y necesitan un caso cada una, d15 otro (que sirve también para d13 false) y hace falta uno que llegue al final.

### 8.2 CA (d1 a d15)

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-DC-01 | d1, d2 y d4 a d15 false; d3 true | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | REP | = CA-EU-01 (✔) |
| CA-DC-02 | d3 false | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C2 | RECHAZO | = CA-EU-03 (✔) |
| CA-DC-03 | d1 true | datos null | muestra `MENSAJE_FORMATO_INCORRECTO`; no llama al cliente | = CA-EU-35 (✔) |
| CA-DC-04 | d2, d4 y d15 true | A4 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | = CA-EU-12 (✔) |
| CA-DC-05 | d5 true | A1 M3 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniMedico) | = CA-EU-14 (✔) |
| CA-DC-06 | d6 true | A1 M1 T2 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(tipoPrueba) | = CA-EU-16 (✔) |
| CA-DC-07 | d7 true | A1 M1 T1 I3 J1 P1 N1 U1 F1 E3 C1 | ERR(indicacion) | = CA-EU-20 (✔) |
| CA-DC-08 | d8 true | A1 M1 T1 I1 J2 P1 N1 U1 F1 E3 C1 | ERR(justificacion) | = CA-EU-22 (✔) |
| CA-DC-09 | d9 true | A1 M1 T1 I1 J1 P2 N1 U1 F1 E3 C1 | ERR(prioridad) | = CA-EU-25 (✔) |
| CA-DC-10 | d10 true | A1 M1 T1 I1 J1 P1 N6 U1 F1 E3 C1 | ERR(periodicidad) | = CA-EU-28 (✔) |
| CA-DC-11 | d11 true | A1 M1 T1 I1 J1 P1 N4 U1 F1 E3 C1 | ERR(periodicidad) | = CA-EU-26 (✔) |
| CA-DC-12 | d12 true | A1 M1 T1 I1 J1 P1 N1 U1 F2 E3 C1 | ERR(fechaInicio) | = CA-EU-30 (✔) |
| CA-DC-13 | d13 true | A1 M1 T1 I1 J1 P1 N1 U1 F1 E6 C1 | ERR(fin) | = CA-EU-33 (✔) |
| CA-DC-14 | d14 true | A1 M1 T1 I1 J1 P1 N1 U1 F1 E4 C1 | ERR(fin) | = CA-EU-31 (✔) |

Cada decisión de d4 a d14 da true en el caso indicado y false en CA-DC-01. d2 es false en CA-DC-01.

### 8.3 Resto de unidades

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| SP-DC-01 | d16 «dni null» true | Y3 W2 | lista vacía | = SP-PW-05 |
| SP-DC-02 | d16 false | Y1 W1 | la lista | = SP-PW-01 |
| PF-DC-01 | d1 rama DIAS | A1 O4 N1 U1 | 24/09/2027 | = PF-EU-02 |
| PF-DC-02 | d1 rama SEMANAS | A1 O3 N1 U2 | 12/01/2027 | = PF-EU-03 |
| PF-DC-03 | d1 rama MESES | A2 O2 N2 U3 | 28/02/2027 | = PF-EU-04 (✔) |
| KE-DC-01 | d1 true | `␣tac␣` | true | = KE-EU-06 (✔) |
| KE-DC-02 | d1 false | null | false | = KE-EU-11 (✔) |
| KA-DC-01 | d2 true | `Ecografía` | true | = KA-EU-02 (✔) |
| KA-DC-02 | d2 false | `Radiografía` | false | = KA-EU-01 (✔) |
| RM-DC-01 | d1 true | R1 S1 | true | = RM-PW-01 (✔) |
| RM-DC-02 | d1 false | R3 S1 | false | = RM-PW-07 (✔) |
| RS-DC-01 | d1 «lista null» true (servidor) | null | lista vacía | = RS-EU-03 |
| RS-DC-02 | d1 false (servidor) | dos repeticiones | las mismas dos | = RS-EU-01 |
| RL-DC-01 | d1 «lista null» true (cliente) | null | lista vacía | = RL-EU-03 (✔) |
| RL-DC-02 | d1 false (cliente) | dos repeticiones | las mismas dos | = RL-EU-01 |
| CT-DC-01 | d4 «fecha null» true | null | cadena vacía | = CT-EU-01 |
| CT-DC-02 | d4 false | 20/11/2026 | `20/11/2026` | = CT-EU-02 |
| CF-DC-01 | d5 true | null | null | = CF-EU-01 |
| CF-DC-02 | d5 false | `20/11/2026` | 20/11/2026 | = CF-EU-04 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| VA-DC-01 | d1 true; d2 y d3 true (vacíos) | W1 D2 M2 T2 I2 J2 P3 Q3 U3 O1 R3 Z1 | DATOS | = VA-EU-01 |
| VA-DC-02 | d1 false; d2 y d3 false | W3 D3 M1 T1 I3 J1 P1 Q1 U1 O2 R1 Z2 | DATOS | = VA-EU-29 |

SI, SC, CS, CK, MG, MI, MP, RC, SO, RE, CC, CH, CU, VB, VD y UT no tienen decisiones propias. El filtro de `buscarPorPaciente` (MP) da true y false en MP-PW-03. Los caminos de excepción se cubren como salidas en el apartado 4. El valor null de `unidad` (PF-EU-10) no es una rama del `switch`: lanza `NullPointerException` antes de elegirla.

---

## 9. MC/DC

Hay trece decisiones con más de una condición. Todas tienen dos, así que bastan 3 casos por decisión (número de condiciones + 1). Java evalúa en cortocircuito: en `A || B`, si A es true no se evalúa B; en `A && B`, si A es false no se evalúa B. En esas filas se pone «–» en B.

### 9.1 SS · d7, `conRepeticiones == conFechaLimite`

A es «hay número de repeticiones» y B es «hay fecha límite». Con `==` no hay cortocircuito y las dos condiciones siempre influyen.

| Fila | A | B | A == B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | SS-MC-01 |
| 2 | true | false | false | A y B | SS-MC-02 |
| 3 | false | true | false | A y B | SS-MC-03 |
| 4 | false | false | true | A y B | no hace falta |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 1 y 2.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-01 | Dominan A y B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E10 B1 | DI(fin) | PC2 | = SS-EU-52 |
| SS-MC-02 | Domina B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | = SS-EU-01 |
| SS-MC-03 | Domina A | D1 M1 G1 T1 C1 I1 J1 P3 N3 U2 F3 K2 E15 B1 | OK(3): 18/11/2026 → 16/12/2026 | PC1 | = SS-EU-03 |

### 9.2 SS · d8, `conRepeticiones && numeroRepeticiones < 1`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | SS-MC-04 |
| 2 | true | false | false | B | SS-MC-05 |
| 3 | false | – | false | A | SS-MC-06 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 1 y 2.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-04 | Dominan A y B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E7 B1 | DI(fin) | PC2 | = SS-EU-49 |
| SS-MC-05 | Domina B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | = SS-EU-01 |
| SS-MC-06 | Domina A | D1 M1 G1 T1 C1 I1 J1 P3 N3 U2 F3 K2 E15 B1 | OK(3): 18/11/2026 → 16/12/2026 | PC1 | = SS-EU-03 |

### 9.3 SS · d9, `conRepeticiones && numeroRepeticiones > 100`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | SS-MC-07 |
| 2 | true | false | false | B | SS-MC-08 |
| 3 | false | – | false | A | SS-MC-09 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 1 y 2.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-07 | Dominan A y B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E6 B1 | DI(fin) | PC2 | = SS-EU-48 |
| SS-MC-08 | Domina B (el límite) | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E5 B1 | OK(100): 18/11/2026 → 18/08/2051 | PC1 | = SS-EU-04 |
| SS-MC-09 | Domina A | D1 M1 G1 T1 C1 I1 J1 P3 N3 U2 F3 K2 E15 B1 | OK(3): 18/11/2026 → 16/12/2026 | PC1 | = SS-EU-03 |

### 9.4 SS · d10, `conFechaLimite && !fechaLimite.isAfter(fechaInicio)`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | SS-MC-10 |
| 2 | true | false | false | B | SS-MC-11 |
| 3 | false | – | false | A | SS-MC-12 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 1 y 2.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-10 | Dominan A y B (el límite) | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E13 B1 | DI(fin) | PC2 | = SS-EU-53 |
| SS-MC-11 | Domina B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F3 K2 E11 B1 | OK(1): 18/11/2026 | PC1 | = SS-EU-09 |
| SS-MC-12 | Domina A | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | = SS-EU-01 |

### 9.5 SS · d11, `valor == null || valor.isBlank()` (con la indicación clínica)

| Fila | A | B | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | SS-MC-13 |
| 2 | false | true | true | B | SS-MC-14 |
| 3 | false | false | false | A y B | SS-MC-15 |

A se demuestra comparando las filas 1 y 3; B, comparando las filas 2 y 3.

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SS-MC-13 | Domina A | D1 M1 G1 T1 C1 I4 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) | PC2 | = SS-EU-31 |
| SS-MC-14 | Domina B | D1 M1 G1 T1 C1 I6 J1 P3 N1 U3 F3 K2 E1 B1 | DI(indicacionClinica) | PC2 | = SS-EU-33 |
| SS-MC-15 | Dominan A y B | D1 M1 G1 T1 C1 I1 J1 P3 N1 U3 F1 K2 E1 B1 | OK(4): 01/12/2026 → 01/09/2027 | PC1 | = SS-EU-01 |

### 9.6 KE · d1, `tipoPrueba != null && está en la tabla`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | KE-MC-01 |
| 2 | true | false | false | B | KE-MC-02 |
| 3 | false | – | false | A | KE-MC-03 |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| KE-MC-01 | Dominan A y B | `␣tac␣` | true | = KE-EU-06 (✔) |
| KE-MC-02 | Domina B | `Gammagrafía` | false | = KE-EU-08 (✔) |
| KE-MC-03 | Domina A | null | false | = KE-EU-11 (✔) |

### 9.7 KA · d2, `existe(tipoPrueba) && la tabla dice que admite`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | KA-MC-01 |
| 2 | true | false | false | B | KA-MC-02 |
| 3 | false | – | false | A | KA-MC-03 |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| KA-MC-01 | Dominan A y B | `Ecografía` | true | = KA-EU-02 (✔) |
| KA-MC-02 | Domina B | `Radiografía` | false | = KA-EU-01 (✔) |
| KA-MC-03 | Domina A | `Gammagrafía` | false | = KA-EU-08 (✔) |

### 9.8 RM · d1, `dni != null && está en el conjunto`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | RM-MC-01 |
| 2 | true | false | false | B | RM-MC-02 |
| 3 | false | – | false | A | RM-MC-03 |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| RM-MC-01 | Dominan A y B | R1 S1 | true | = RM-PW-01 (✔) |
| RM-MC-02 | Domina B | R3 S1 | false | = RM-PW-07 (✔) |
| RM-MC-03 | Domina A | R5 S1 | false | = RM-PW-13 (✔) |

En 9.6 a 9.8, A se demuestra comparando las filas 1 y 3, y B, comparando las filas 1 y 2.

### 9.9 CA · d10, `cada == null || unidad == null`

| Fila | A | B | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | CA-MC-01 |
| 2 | false | true | true | B | CA-MC-02 |
| 3 | false | false | false | A y B | CA-MC-03 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-MC-01 | Domina A | A1 M1 T1 I1 J1 P1 N6 U1 F1 E3 C1 | ERR(periodicidad) | = CA-EU-28 (✔) |
| CA-MC-02 | Domina B | A1 M1 T1 I1 J1 P1 N1 U2 F1 E3 C1 | ERR(periodicidad) | = CA-EU-29 |
| CA-MC-03 | Dominan A y B | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | REP | = CA-EU-01 (✔) |

### 9.10 CA · d13, `numeroRepeticiones == null && fechaLimite == null`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | CA-MC-04 |
| 2 | true | false | false | B | CA-MC-05 |
| 3 | false | – | false | A | CA-MC-06 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-MC-04 | Dominan A y B | A1 M1 T1 I1 J1 P1 N1 U1 F1 E6 C1 | ERR(fin) | = CA-EU-33 (✔) |
| CA-MC-05 | Domina B | A1 M1 T1 I1 J1 P1 N1 U1 F1 E7 C1 | REP | = CA-EU-02 |
| CA-MC-06 | Domina A | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | REP | = CA-EU-01 (✔) |

### 9.11 CA · d14, `numeroRepeticiones != null && numeroRepeticiones <= 0`

| Fila | A | B | A y B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | true | true | A y B | CA-MC-07 |
| 2 | true | false | false | B | CA-MC-08 |
| 3 | false | – | false | A | CA-MC-09 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-MC-07 | Dominan A y B (el límite) | A1 M1 T1 I1 J1 P1 N1 U1 F1 E4 C1 | ERR(fin) | = CA-EU-31 (✔) |
| CA-MC-08 | Domina B | A1 M1 T1 I1 J1 P1 N2 U1 F1 E2 C1 | REP | = CA-EU-07 |
| CA-MC-09 | Domina A | A1 M1 T1 I1 J1 P1 N1 U1 F1 E7 C1 | REP | = CA-EU-02 |

### 9.12 CA · d15, `texto == null || texto.isBlank()` (con el DNI del paciente)

| Fila | A | B | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | CA-MC-10 |
| 2 | false | true | true | B | CA-MC-11 |
| 3 | false | false | false | A y B | CA-MC-12 |

| Id | Objetivo | Entradas y precondiciones | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-MC-10 | Domina A | A2 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | = CA-EU-10 |
| CA-MC-11 | Domina B | A4 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | ERR(dniPaciente) | = CA-EU-12 (✔) |
| CA-MC-12 | Dominan A y B | A1 M1 T1 I1 J1 P1 N1 U1 F1 E3 C1 | REP | = CA-EU-01 (✔) |

### 9.13 CF · d5, `texto == null || texto.isBlank()`

| Fila | A | B | A o B | Condición dominante | Caso |
|---|---|---|---|---|---|
| 1 | true | – | true | A | CF-MC-01 |
| 2 | false | true | true | B | CF-MC-02 |
| 3 | false | false | false | A y B | CF-MC-03 |

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CF-MC-01 | Domina A | null | null | = CF-EU-01 |
| CF-MC-02 | Domina B | tres espacios | null | = CF-EU-03 |
| CF-MC-03 | Dominan A y B | `20/11/2026` | 20/11/2026 | = CF-EU-04 |

En las decisiones con `||` (9.9, 9.12 y 9.13), A se demuestra comparando las filas 1 y 3, y B, comparando las filas 2 y 3. En las de `&&` (9.10 y 9.11), A con las filas 1 y 3, y B con las filas 1 y 2.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SS | 17.340.825.601 | 61 | 173 | 14 | 15 (5 decisiones) |
| SC | 16 | 5 | 6 | — | — |
| SI | 4 (3 posibles) | 2 | 3 | — | — |
| SP | 6 (5 posibles) | 3 | 5 | 2 | — |
| PF | 240 | 10 | 21 | 3 | — |
| CS | 12 | 7 | 12 | — | — |
| MG / MI / MP | 6 / 6 / 12 | 4 / 3 / 4 | 6 / 6 / 12 | — | — |
| KE / KA | 11 / 11 | 11 / 11 | — | 2 / 2 | 3 / 3 |
| RM | 15 | 6 | 15 | 2 | 3 |
| CK / RC / SO / RE | 2 / 4 / 4 / 2 | 2 / 4 / 4 / 2 | — | — | — |
| RS / RL | 4 / 4 | 4 / 4 | — | 2 / 2 | — |
| CA | 2.211.841 | 35 | 55 | 14 | 12 (4 decisiones) |
| CC | 4 | 3 | 4 | — | — |
| CH | 27 | 9 | 27 | — | — |
| CU | 12 | 7 | 12 | — | — |
| VA | 69.672.960 | 29 | 182 | 2 | — |
| VB / VD / UT | 1 / 3 / 3 | 1 / 3 / 3 | — | — | — |
| CF | 7 | 7 | — | 2 | 3 |
| CT | 2 | 2 | — | 2 | — |
| **Total** | | **246** | **539** | **49** | **39** |

En las unidades de dos variables, los casos each use son un subconjunto de los pairwise. Contando además CU-PX-01, el documento tiene **826 identificadores**:

| Situación | Casos |
|---|---|
| ✔ Ya cubiertos por los tests actuales | 48 |
| ◐ Cubiertos en parte | 49 |
| = Repiten las entradas de otro caso | 93 |
| ✘ Sin cubrir | 636 |
| **Por implementar en la fase 2 (◐ y ✘)** | **685** |

Hay 41 casos marcados con ⚠, ninguno repetido.

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos (comprobado por programa en SS, SC, PF, CA y VA). Solo queda por probar lo excluido en el apartado 2.
- **Pairwise:** todos los pares posibles: 3.617 en SS, 24 en SC, 95 en PF, 941 en CA y 1.984 en VA. En SI y SP hay un par imposible en cada una.
- **Decisiones:** todas las de las unidades incluidas dan true y false, y el `switch` de PF pasa por sus tres ramas.
- **MC/DC:** las 13 decisiones compuestas, con 3 casos cada una. En las de una sola condición, la cobertura de decisiones ya equivale a MC/DC.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Pairwise rinde poco en SS y en CA.** Tienen muchas variables y casi todas con más valores inválidos que válidos. De los 173 casos pairwise de SS, 169 tienen dos errores o más y solo 2 llegan a crear la solicitud; en CA, 51 de 55 tienen varios errores. Como el código se detiene en el primer error, la mayoría comprueba lo mismo varias veces. Los fallos los encuentran sobre todo each use, con cada inválido solo, y MC/DC. Según MINIMAX, si hubiera que recortar, se recortaría ahí.
- **Oráculo independiente del orden.** El contrato no dice qué se valida antes, así que con varios errores se acepta cualquiera de ellos. Un cambio en el orden no rompería los tests.
- **Criterio de fin como una sola variable.** El contrato une los dos campos; separarlos llenaría pairwise de combinaciones con los dos rellenos.
- **Límites sobre la salida.** El máximo de 100 se comprueba en dos sitios distintos: `numeroRepeticiones` se compara directamente (d9) y la fecha límite, mientras se generan (d15). Por eso hay límites 99, 100 y 101 por los dos caminos.
- **El bucle calcula una fecha de más.** Necesita la fecha siguiente a la última para saber que ha terminado, incluso cuando el fin es por número. De ahí sale parte de PX-5: una única repetición en la última fecha posible fallaría al calcular la segunda.
- **Reloj, catálogo y registro inyectados.** Permiten tratarlos como variables más, incluidos sus fallos (G3 y C4).
- **`trim()` e `isBlank()`.** No consideran espacio lo mismo: `trim()` quita también los caracteres de control. De ahí sale PX-2.
- **Validación repartida.** La fecha se interpreta en la vista y se valida en el servidor, así que PX-1 solo se puede detectar probando la vista.
- **Cortocircuito.** Deja sin caso posible una fila de cada tabla de verdad con `||` o `&&`.

---

## 11. Suposiciones del equipo

El contrato (Javadoc de las interfaces) y RF-08 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. PX-3 y PX-5 están aceptados. **PX-6 y PX-7 están pendientes de decisión del equipo**, igual que PF-3, PF-4 y PF-6 en el CdU22: sus tests están desactivados con `@Disabled`.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| PX-3 (controlador) | Qué hace el controlador del cliente si recibe una respuesta nula | Muestra un error | El médico debe saber que la solicitud no se ha confirmado. La parte del cliente HTTP sí la fija el contrato (devuelve una respuesta o lanza `ErrorComunicacionException`) | Aceptado (igual que PF-5 en el CdU22) |
| PX-5 (repeticiones que no existen) | Qué excepción se lanza cuando una fecha prevista no se puede representar | `DatosSeguimientoInvalidosException` | El contrato no declara `DateTimeException`, y es la única de sus excepciones que encaja con unos datos que no permiten generar las repeticiones | Aceptado |
| PX-6 | El formato del DNI del paciente (solo exige que no falte) | Un DNI con formato o letra incorrectos se rechaza con `DatosSeguimientoInvalidosException` | El CdU22 no permite dar de alta un paciente con ese DNI, así que el seguimiento quedaría asociado a alguien que no puede existir | Pendiente (`@Disabled`) |
| PX-7 | Si los DNI con los que se crea `RegistroMedicosSimulado` deben normalizarse | Se reconoce al médico aunque se haya registrado en minúscula | `esMedico` ya ignora mayúsculas y espacios en el DNI que se busca. Con el conjunto en minúscula, ningún DNI coincide nunca | Pendiente (`@Disabled`) |
| PX-8 | Cómo se generan las nuevas citas. RF-08 pide «generar automáticamente la necesidad de nuevas citas» y el Javadoc, repeticiones en estado `PENDIENTE_CITA` | **Sin caso de prueba.** Se considera cumplido por las repeticiones `PENDIENTE_CITA` que comprueban los casos `OK` de SS | Las repeticiones no llegan al `SolicitudRepositorio` del CdU25, así que admisión no las ve (hay un `TODO` en `solicitar`). `solicitar` no recibe ese repositorio, así que ninguna prueba unitaria puede detectarlo: se comprobaría con una **prueba de integración** entre el CdU13 y el CdU25 (solicitar un seguimiento y ver sus repeticiones en `ServicioCitas.listarSolicitudesPendientes`) | Pendiente de la unificación CdU12/CdU25 |

---

## Anexo A. Posibles fallos

Se encontraron leyendo el código, antes de ejecutarlo. El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | `31/02/2027` o `29/02/2027` se aceptarían cambiando el día al último del mes, en las dos fechas y en el conversor | `obtenerDatos` devuelve null y el conversor, null | `VistaSolicitarSeguimiento`: «null si un número o una fecha están mal escritos» | VA-EU-17, VA-EU-19, VA-EU-27, VA-EU-28, CF-EU-07, VA-PW-012, VA-PW-020, VA-PW-034, VA-PW-048, VA-PW-054, VA-PW-068, VA-PW-104, VA-PW-138, VA-PW-145, VA-PW-146, VA-PW-147, VA-PW-149, VA-PW-151, VA-PW-153, VA-PW-160, VA-PW-163, VA-PW-164, VA-PW-165, VA-PW-167, VA-PW-169, VA-PW-171 |
| PX-2 | Un DNI del paciente, una indicación o una justificación con solo caracteres de control pasan la validación y se guardan vacíos | `DatosSeguimientoInvalidosException` | `ServicioSolicitudSeguimiento`: «si falta algún dato obligatorio» | SS-EU-17, SS-EU-34, SS-EU-38 |
| PX-3 | Si el servidor responde `null`, el cliente HTTP devuelve null y el controlador lanza `NullPointerException` | El cliente HTTP lanza `ErrorComunicacionException` y el controlador muestra un error | `ClienteSeguimientos` siempre devuelve una respuesta o lanza esa excepción. En el controlador, suposición aceptada (apartado 11) | CA-EU-05, CH-PW-05, CH-PW-14, CH-PW-23 |
| PX-4 | Con una URL sin `http://`, `solicitar` lanza `IllegalArgumentException`, que el controlador no captura | `ErrorComunicacionException` | `ClienteSeguimientos`: «si no se puede contactar con el servidor» | CU-PX-01 |
| PX-5 | Con un `cada` enorme o una fecha de inicio extrema, la fecha se desborda y sale `DateTimeException`, que el controlador del servidor no captura | `OK` si todas las repeticiones pedidas existen; si no, `DatosSeguimientoInvalidosException` | `ServicioSolicitudSeguimiento` genera «una repetición por cada fecha prevista» y no declara `DateTimeException`. La excepción concreta es una suposición aceptada (apartado 11) | SS-EU-57, SS-EU-58, SS-EU-59 |
| PX-6 | Se acepta cualquier texto como DNI del paciente | `DatosSeguimientoInvalidosException` | Suposición pendiente (apartado 11) | SS-EU-18, SS-EU-19 |
| PX-7 | Un médico registrado en minúscula no se reconoce nunca | true | Suposición pendiente (apartado 11) | RM-PW-03, RM-PW-06 |

PX-8 no tiene casos (apartado 11).

## Anexo B. Implementación (fase 2)

- Los casos ✔ no se implementan. Los ✘ y los ◐ están en clases nuevas terminadas en `CdU13Test`; los ◐, con el oráculo completo. Los «= ID» se implementan una sola vez, y por eso no hay grupos de decisiones ni de MC/DC: todos sus casos repiten uno de each use o de pairwise. No se han tocado los tests anteriores. Las correcciones del código están en el anexo C.
- Los casos se agrupan por criterio con `@Nested`, con nombres de método distintos en cada uno. Los pairwise de SS, PF, CA y VA se leen de `src/test/resources/cdu13/`, generados a partir de las tablas del apartado 7. Las fechas esperadas y las fechas límite van escritas en los datos: los tests no las calculan con las reglas del código que se prueba.
- Los ⚠ van en métodos aparte (`posibleFallo...`), uno por cada PX. Los de PX-6 y PX-7 llevan `@Disabled("PX-x: pendiente de decisión del equipo, ver apartado 11")`.
- Clases del servidor: `ServicioSolicitudSeguimientoImplCdU13Test`, `PeriodicidadSeguimientoCdU13Test`, `SolicitudSeguimientoRepositorioEnMemoriaCdU13Test`, `CatalogoTiposPruebaSimuladoCdU13Test`, `RegistroMedicosSimuladoCdU13Test`, `SolicitudSeguimientoCdU13Test`, `ResultadoSolicitudSeguimientoCdU13Test` y `ControladorSolicitudSeguimientoCdU13Test`. Auxiliar: `CasoSeguimiento`.
- Clases del cliente: `ControladorSolicitarSeguimientoImplCdU13Test`, `ClienteSeguimientosHttpCdU13Test`, `ResultadoSolicitudSeguimientoCdU13Test`, `UnidadPeriodicidadCdU13Test` y `VentanaSolicitarSeguimientoCdU13Test`. Auxiliar: `HttpClientFalso`.

### Cobertura con JaCoCo

La cobertura se mide solo con el informe de JaCoCo (`target/site/jacoco` de cada módulo): LINE y BRANCH por clase, donde BRANCH equivale a la cobertura de decisiones. El CdU13 no tiene una regla propia que detenga el build.

Los tests de `VentanaSolicitarSeguimiento` se omiten donde no hay pantalla, como en GitHub Actions, así que su cobertura se mira en el informe local.

### JaCoCo en rutas con caracteres no ASCII

En la carpeta de trabajo local, cuya ruta contiene `3º`, JaCoCo no mide nada y no genera el informe, sin dar error (anexo B del CdU22). Los resultados del anexo C son de una copia en una ruta sin `º` ni tildes.

---

## Anexo C. Resultados de la ejecución

Hubo dos ejecuciones de `mvn clean verify`, las dos en una copia en una ruta sin `º` (anexo B). La primera, sobre el código sin corregir, destapó los fallos. La segunda es posterior a las correcciones y termina en **BUILD SUCCESS** sin ignorar fallos de test.

### Primera ejecución: fallos encontrados

1.096 tests, de los que 684 eran nuevos: pasaron 1.056, fallaron 37 y se omitieron 3. Los 37 eran exactamente los casos ⚠ activos, así que **los cinco posibles fallos ejecutados se confirmaron**.

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-1 | 26: VA-EU-17, 19, 27 y 28, CF-EU-07 y los 21 VA-PW del anexo A | Leía `31/02/2027` y `29/02/2027` como 28/02/2027, en las dos fechas y en el conversor |
| PX-2 | 3: SS-EU-17, 34 y 38 | Creaba la solicitud con el DNI del paciente, la indicación o la justificación vacíos |
| PX-3 | 4: CH-PW-05, 14 y 23, CA-EU-05 | El cliente HTTP devolvía null y el controlador lanzaba `NullPointerException` |
| PX-4 | 1: CU-PX-01 | Lanzaba `IllegalArgumentException` |
| PX-5 | 3: SS-EU-57, 58 y 59 | Lanzaba `DateTimeException`, también cuando la única repetición pedida existía (SS-EU-57) |

Pairwise solo añadió repeticiones de PX-1 y PX-3: **todos los PX activos se encontraron ya con each use**, salvo PX-4, que tiene su caso propio (CU-PX-01).

### Fallos corregidos

No se ha cambiado ningún test.

| Código | Por qué se corrige | Corrección |
|---|---|---|
| PX-1 | Incumple el contrato de `VistaSolicitarSeguimiento` | En `VentanaSolicitarSeguimiento`, el formato de fecha usa `ResolverStyle.STRICT`. Como así `yyyy` necesita una era, se fija la actual; con `uuuu` se habría pasado a aceptar el año 0 |
| PX-2 | Incumple el contrato de `ServicioSolicitudSeguimiento` | En `ServicioSolicitudSeguimientoImpl.validarTexto`, `valor.isBlank()` pasa a `valor.trim().isBlank()`: se valida el mismo texto que se guarda |
| PX-3 | La parte del cliente HTTP incumple el contrato de `ClienteSeguimientos`; la del controlador es la suposición aceptada del apartado 11 | `ClienteSeguimientosHttp` lanza `ErrorComunicacionException` si la respuesta es null. `ControladorSolicitarSeguimientoImpl` muestra el error de conexión si recibe null |
| PX-4 | Incumple el contrato de `ClienteSeguimientos` | `ClienteSeguimientosHttp.solicitar` convierte también `IllegalArgumentException` en `ErrorComunicacionException` |
| PX-5 | Incumple el contrato de `ServicioSolicitudSeguimiento`; la excepción concreta es la suposición aceptada del apartado 11 | En `ServicioSolicitudSeguimientoImpl.generarRepeticiones`, si el fin es por número ya no se calcula la fecha siguiente a la última. Si una fecha no se puede representar: con fin por número, `DatosSeguimientoInvalidosException`; con fecha límite, se termina, porque esa fecha es posterior al límite |

### Fallos sin corregir: tests desactivados

Llevan `@Disabled("PX-x: pendiente de decisión del equipo, ver apartado 11")` y no se ha cambiado el código para ellos. No han llegado a ejecutarse.

| Código | Casos desactivados | Por qué |
|---|---|---|
| PX-6 | SS-EU-18 y 19 | El contrato no fija el formato del DNI del paciente |
| PX-7 | RM-PW-03 y 06 | El contrato no dice si el conjunto de médicos se normaliza |

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| SS | d11 pasa a `valor == null \|\| valor.trim().isBlank()` | SS-DC-03 | SS-DC-01 |
| SS | d13 y d14 pasan a `porNumero && indice >= numeroRepeticiones` | SS-DC-01 | SS-DC-01 |
| SS | y a `!porNumero && fecha es posterior a fechaLimite` | SS-EU-03 | SS-DC-01 |
| SS | nueva, si la fecha no se puede representar: `!porNumero` | **sin caso** | SS-EU-58 |
| CA | nueva: respuesta null | CA-EU-05 | CA-EU-01 |
| CH | nueva: respuesta null | CH-PW-05 | CH-PW-01 |

Las dos decisiones compuestas nuevas de SS tienen MC/DC con casos que ya existen: SS-EU-01 da las filas (true, true) y (true, false) de la primera y (false, –) de la segunda; SS-EU-03, (false, –) de la primera y (true, true) y (true, false) de la segunda.

La decisión sin caso es la de un `cada` enorme con una fecha límite aún más lejana (N7 U3 E21). El diseño prueba N7 y E21, pero no juntos en un caso sin más errores. Se ha comprobado aparte, sin añadir un test: devuelve las 6 repeticiones que existen.

### Surefire (segunda ejecución)

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 565 (220 anteriores y 345 nuevos) | 562 | 0 | 3 |
| cliente | 531 (192 anteriores y 339 nuevos) | 531 | 0 | 0 |
| **Total** | **1.096** (412 anteriores y **684** nuevos) | **1.093** | **0** | **3** |

| Clase nueva | Ejecutados | Fallan | Omitidos |
|---|---|---|---|
| `ServicioSolicitudSeguimientoImplCdU13Test` | 242 | 0 | 1 (PX-6) |
| `PeriodicidadSeguimientoCdU13Test` | 28 | 0 | 0 |
| `SolicitudSeguimientoRepositorioEnMemoriaCdU13Test` | 24 | 0 | 0 |
| `CatalogoTiposPruebaSimuladoCdU13Test` | 14 | 0 | 0 |
| `RegistroMedicosSimuladoCdU13Test` | 14 | 0 | 2 (PX-7) |
| `SolicitudSeguimientoCdU13Test` | 4 | 0 | 0 |
| `ResultadoSolicitudSeguimientoCdU13Test` (servidor) | 6 | 0 | 0 |
| `ControladorSolicitudSeguimientoCdU13Test` | 13 | 0 | 0 |
| `ControladorSolicitarSeguimientoImplCdU13Test` | 75 | 0 | 0 |
| `ClienteSeguimientosHttpCdU13Test` | 39 | 0 | 0 |
| `ResultadoSolicitudSeguimientoCdU13Test` (cliente) | 3 | 0 | 0 |
| `UnidadPeriodicidadCdU13Test` | 3 | 0 | 0 |
| `VentanaSolicitarSeguimientoCdU13Test` | 219 | 0 | 0 |

«Ejecutados» incluye los omitidos, como en Surefire. Los 685 casos por implementar son 684 ejecuciones porque los dos de PX-6 están en un test parametrizado desactivado, que cuenta como uno.

### JaCoCo (segunda ejecución)

| Módulo | Clase | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioSolicitudSeguimientoImpl` (crítica) | 78/81 (96 %) | 51/52 (98 %) |
| servidor | `PeriodicidadSeguimiento` | 6/6 (100 %) | 3/3 (100 %) |
| servidor | `SolicitudSeguimientoRepositorioEnMemoria` | 8/8 (100 %) | sin ramas |
| servidor | `CatalogoTiposPruebaSimulado` | 10/10 (100 %) | 8/8 (100 %) |
| servidor | `RegistroMedicosSimulado` | 7/7 (100 %) | 4/4 (100 %) |
| servidor | `SolicitudSeguimiento` | 3/3 (100 %) | sin ramas |
| servidor | `ResultadoSolicitudSeguimiento` | 4/4 (100 %) | 2/2 (100 %) |
| servidor | `ControladorSolicitudSeguimiento` | 11/11 (100 %) | sin ramas |
| servidor | `RutasSolicitudSeguimiento` | 14/14 (100 %) | 2/2 (100 %) |
| cliente | `ControladorSolicitarSeguimientoImpl` | 46/46 (100 %) | 40/40 (100 %) |
| cliente | `ClienteSeguimientosHttp` | 27/27 (100 %) | 2/2 (100 %) |
| cliente | `ResultadoSolicitudSeguimiento` | 3/3 (100 %) | 2/2 (100 %) |
| cliente | `UnidadPeriodicidad` | 8/8 (100 %) | sin ramas |
| cliente | `VentanaSolicitarSeguimiento` | 102/116 (88 %) | 8/8 (100 %) |
| cliente | `VentanaSolicitarSeguimiento.ConversorFecha` | 6/6 (100 %) | 6/6 (100 %) |
| ambos | resto de records, enumerados y excepciones | 100 % | sin ramas |

De las tres líneas sin cubrir del servicio, dos son las del constructor de tres parámetros: el test que lo usa le pasa nulos, así que acaba en excepción y JaCoCo no las cuenta. La tercera, y la única rama sin cubrir, es la de la decisión sin caso.

Módulo completo, con el código de todos los casos de uso: servidor, 82,7 % de LINE y 72,8 % de BRANCH; cliente, 74,5 % y 80,2 %. La regla del equipo (75 % de LINE, sin detener el build) avisa en el cliente.
