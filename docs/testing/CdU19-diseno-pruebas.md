# CdU19 · Consultar imagen: diseño de las pruebas

Requisito: Req10, el médico consulta las imágenes de las pruebas de sus pacientes.
Metodología: ISO II, T.4 Gestión de Testing, con el mismo formato que [`CdU22-diseno-pruebas.md`](CdU22-diseno-pruebas.md) y [`CdU25-diseno-pruebas.md`](CdU25-diseno-pruebas.md). Diseño (fase 1) y resultados de la ejecución (fase 2, anexo C). Los apartados 1 a 10 describen el código anterior a las correcciones; lo que estas cambian está en el anexo C. Todos los datos de pacientes son ficticios (RGPD).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`M1`, `P3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4.
- Identificador: `unidad-criterio-número`. Unidades: `SL` servicio (listar las imágenes de un paciente), `SI` servicio (consultar una imagen), `SC` sus constructores; `CL` y `CI` controlador del servidor (listar y consultar), `CK` su constructor; `MP` y `MB` repositorio en memoria (`buscarPorPaciente` y `buscarPorId`); `RD` conversión del listado a la respuesta REST; `KB` y `KV` controlador del cliente (buscar y ver), `KK` su constructor; `HL` y `HI` cliente HTTP (listado e imagen), `HU` sus constructores; `VN`, `VS`, `VL`, `VI` y `VP` ventana (DNI escrito, imagen seleccionada, mostrar listado, mostrar imagen y vista previa). Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Columna «Test actual»: **✔** el caso ya está cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que daba el código al diseñar los casos. El estado de cada uno está en el anexo C.
- `␣` es un espacio.

---

## 1. Pseudocódigo

### 1.1 `ServicioImagenesImpl` (servidor, solo lo que usa el CdU19)

```
constructor(imagenes, pacs, reloj)
    si alguno es null -> NullPointerException
constructor(imagenes, pacs)                 # usa el reloj del sistema

listarImagenesPaciente(idMedico, dniPaciente)
    obligatorio(idMedico, "médico")
    obligatorio(dniPaciente, "paciente")
    lista <- imagenes.buscarPorPaciente(dniPaciente)
    d3: quedarse con las imágenes cuyo idMedico.equals(idMedico)
    devolver la lista ordenada por fechaCreacion, de la más reciente a la más antigua

consultarImagen(idMedico, idImagen)
    obligatorio(idMedico, "médico")
    obligatorio(idImagen, "imagen")
    d4: si imagenes.buscarPorId(idImagen) no encuentra nada -> ImagenNoEncontradaException
    d5: si NO imagen.idMedico.equals(idMedico) -> AccesoDenegadoException
    devolver imagen

obligatorio(valor, campo)
    d1/d2: si valor es null O valor está en blanco -> DatosImagenInvalidosException("El campo <campo> es obligatorio.")
```

### 1.2 `ControladorImagenes` (servidor, solo lo que usa el CdU19)

```
constructor(servicio)
    si servicio es null -> NullPointerException

imagenesPaciente(idMedico, dniPaciente)
    intentar
        lista <- servicio.listarImagenesPaciente(idMedico, dniPaciente)
        d1: mensaje <- si lista está vacía: "El paciente <dni> no tiene imágenes disponibles."
                       si no: "<n> imagen(es) encontradas."
        devolver (true, mensaje, lista)
    si DatosImagenInvalidosException -> devolver (false, mensaje de la excepción, [])
    si IllegalStateException -> devolver (false, ERROR_INTERNO, [])

consultarImagen(idMedico, idImagen)
    intentar devolver (true, "Imagen recuperada.", servicio.consultarImagen(idMedico, idImagen))
    si DatosImagenInvalidos, ImagenNoEncontrada o AccesoDenegado -> devolver (false, mensaje, null)
    si IllegalStateException -> devolver (false, ERROR_INTERNO, null)
```

### 1.3 Repositorio en memoria y respuesta REST (servidor)

```
ImagenRepositorioEnMemoria.buscarPorPaciente(dni)   devolver las imágenes con dniPaciente.equalsIgnoreCase(dni), en orden de llegada
ImagenRepositorioEnMemoria.buscarPorId(id)          devolver la primera con id.equals(id)
RespuestaListadoImagenes.de(resultado)              copia correcto y mensaje; cada imagen pasa a ResumenImagen (sin contenido ni médico)
```

### 1.4 `ControladorConsultarImagenImpl` (cliente)

```
constructor(vista, cliente, idMedico)
    si alguno es null -> NullPointerException

buscarImagenes()
    dni <- vista.obtenerDniPaciente()
    d1: si dni es null O está en blanco -> vista.mostrarError(SIN_DNI); fin
    intentar
        respuesta <- cliente.obtenerImagenesPaciente(idMedico, dni)
        d2: si respuesta.correcto -> vista.mostrarImagenes(respuesta.imagenes, respuesta.mensaje)
            si no                 -> vista.mostrarError(respuesta.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)

verImagen()
    id <- vista.obtenerImagenSeleccionada()
    d3: si id es null -> vista.mostrarError(SIN_SELECCION); fin
    intentar
        respuesta <- cliente.obtenerImagen(idMedico, id)
        d4: si respuesta.correcto -> vista.mostrarImagen(respuesta.imagen)
            si no                 -> vista.mostrarError(respuesta.mensaje)
    si ErrorComunicacionException -> vista.mostrarError(SIN_CONEXION)
```

### 1.5 `ClienteConsultaImagenesHttp` (cliente)

```
constructor(urlServidor, http)
    si alguno es null -> NullPointerException
    quitar las barras finales de urlServidor

obtenerImagenesPaciente(idMedico, dni)   devolver get("/pacientes/" + segmento(dni) + "/imagenes", idMedico, RespuestaListadoImagenes)
obtenerImagen(idMedico, id)              devolver get("/imagenes/" + segmento(id), idMedico, RespuestaConsultaImagen)

get(ruta, idMedico, tipo)
    peticion <- GET urlServidor + ruta
    d1: si idMedico no es null -> cabecera X-Medico = idMedico
    respuesta <- http.send(peticion)
    devolver json.readValue(respuesta.body, tipo)            # ignora los campos desconocidos
    si IOException -> ErrorComunicacionException
    si InterruptedException -> marcar el hilo como interrumpido y ErrorComunicacionException

segmento(valor)    codificar en UTF-8 para la URL (espacio = %20)
```

### 1.6 `VentanaConsultarImagen` (cliente)

```
obtenerDniPaciente()          devolver el texto del campo DNI recortado
obtenerImagenSeleccionada()   d1: si no hay fila seleccionada -> null; si no, su id
mostrarImagenes(lista, msg)   filas <- lista; etiqueta <- msg; se borran los datos y la vista previa
mostrarImagen(imagen)         escribe los datos (fecha dd/MM/yyyy HH:mm); vista previa <- crearVistaPrevia(contenido)
                              d2: etiqueta <- si no hay vista previa: SIN_VISTA_PREVIA; si no: ""
crearVistaPrevia(contenido)
    d3: si contenido es null O está vacío -> null
    imagen <- Image(contenido)
    d4: si imagen.isError() O ancho == 0 -> null; si no, imagen
```

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (repositorio, servicio, cliente HTTP, servidor HTTP o vista falsos).

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioImagenesImpl` (**método crítico**) | `listarImagenesPaciente`, con su privado `obligatorio` | SL |
| servidor | `ServicioImagenesImpl` | `consultarImagen` / constructores | SI / SC |
| servidor | `ControladorImagenes` | `imagenesPaciente` / `consultarImagen` / constructor | CL / CI / CK |
| servidor | `ImagenRepositorioEnMemoria` | `buscarPorPaciente` / `buscarPorId` | MP / MB |
| servidor | `RespuestaListadoImagenes` y `ResumenImagen` | `de` | RD |
| cliente | `ControladorConsultarImagenImpl` | `buscarImagenes` / `verImagen` / constructor | KB / KV / KK |
| cliente | `ClienteConsultaImagenesHttp` | `obtenerImagenesPaciente` / `obtenerImagen` / constructores | HL / HI / HU |
| cliente | `VentanaConsultarImagen` | `obtenerDniPaciente` / `obtenerImagenSeleccionada` / `mostrarImagenes` / `mostrarImagen` / `crearVistaPrevia` | VN / VS / VL / VI / VP |

Los métodos privados no se llaman directamente: sus entradas se controlan desde el método público que los usa.

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioImagenes`, `ImagenRepositorio`, `ClienteConsultaImagenes`, `ControladorConsultarImagen` y `VistaConsultarImagen` | No tienen código que ejecutar. Se prueban sus implementaciones, y su Javadoc se usa como oráculo. |
| Records `Imagen`, `ResultadoListadoImagenes`, `ResultadoConsultaImagen`, `ImagenConsultada`, `RespuestaConsultaImagen` y el `ResumenImagen` del cliente | Solo contienen datos. |
| Excepciones `ImagenNoEncontradaException`, `AccesoDenegadoException`, `DatosImagenInvalidosException` y `ErrorComunicacionException` | Solo tienen constructor. Cada una es una salida con al menos un caso. |
| `RutasImagenes` | Se alcanza arrancando Javalin y enviando HTTP: es una prueba de integración. Ya tiene `RutasImagenesConsultaTest`. |
| `ImagenRepositorioMySql` | Lo comparte con el CdU17 y ya tiene `ImagenRepositorioMySqlTest`. El CdU19 lo usa a través de la interfaz, igual que el repositorio en memoria. |
| `ServicioImagenesImpl.crearImagen` y `listarImagenesDeInforme`; `ControladorImagenes.crearImagen`; `ImagenRepositorioEnMemoria.guardar`, `buscarPorInforme` y `contar` | Pertenecen al CdU17 · Crear imagen. Los tests de este documento usan `guardar` y `contar` solo para preparar el escenario y comprobar postcondiciones. |
| `VentanaConsultarImagen.mostrarError` | Abre un diálogo con `showAndWait`, que bloquea hasta que una persona lo cierra. |
| Maquetación de la ventana (constructor, textos y posiciones) y `alPulsarBuscar` / `alPulsarVer` | No tienen decisiones. Los botones ya los prueba `VentanaConsultarImagenTest.losBotonesEjecutanLasAccionesDelControlador`. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| SL | `idMedico` (M), `dniPaciente` (P) | repositorio inyectado | **Imágenes guardadas y su orden** (O). **Fallo del repositorio** (R) |
| SI | `idMedico` (M), `idImagen` (G) | repositorio inyectado | Imágenes guardadas (las de O1). Fallo del repositorio (R) |
| SC | `imagenes`, `pacs`, `reloj` | — | — |
| CL / CI | `idMedico`, `dniPaciente` / `idImagen` | `servicio` inyectado | Respuesta del servicio (V) |
| CK | `servicio` | — | — |
| MP | `dni` | imágenes guardadas (Z) | — |
| MB | `id` | imágenes guardadas (Z) | — |
| RD | `resultado` | — | — |
| KB | — | `vista`, `cliente`, `idMedico` | DNI escrito en la vista (D); respuesta del cliente HTTP (C) |
| KV | — | `vista`, `cliente`, `idMedico` | Imagen seleccionada en la vista (S); respuesta del cliente HTTP (C) |
| KK | `vista`, `cliente`, `idMedico` | — | — |
| HL | `idMedico` (M), `dniPaciente` (P) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| HI | `idMedico` (M), `idImagen` (G) | URL y `http` inyectados | Respuesta del servidor o fallo de red (H) |
| HU | `urlServidor` (U), `http` (W) | — | — |
| VN / VS | — | texto del campo DNI / filas y selección de la tabla | — |
| VL / VI / VP | `imagenes` y `mensaje` / `imagen` / `contenido` | lo que mostraba la ventana antes | — |

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite; **CJ** conjetura de errores.

### 4.1 SL · `ServicioImagenesImpl.listarImagenesPaciente`

Imágenes guardadas (O1): IMG-001 (`12345678Z`, MED-001, 10/09/2026), IMG-002 (`12345678Z`, MED-001, 02/11/2026), IMG-003 (`12345678Z`, MED-002, 05/10/2026) e IMG-004 (`01234567L`, MED-001, 01/10/2026).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idMedico | válido: tiene imágenes del paciente | **M1** `MED-001` | CE |
| idMedico | válido: otro médico con imágenes del mismo paciente | **M2** `MED-002` | CE |
| idMedico | válido: sin imágenes | **M3** `MED-003` | CE |
| idMedico | inválido: ausente | **M4** null | CE, CJ |
| idMedico | inválido: vacío | **M5** cadena vacía | CE, VL |
| idMedico | inválido: en blanco | **M6** un espacio | CE, CJ |
| idMedico | válido tras recortar | **M7** `␣MED-001␣` ⚠ PF-1 | CE, CJ |
| idMedico | el mismo médico en minúsculas | **M8** `med-001` ⚠ PF-2 | CJ |
| dniPaciente | válido: con imágenes de varios médicos | **P1** `12345678Z` | CE |
| dniPaciente | válido: con una imagen | **P2** `01234567L` | CE, VL |
| dniPaciente | válido: sin imágenes | **P3** `87654321X` | CE, VL |
| dniPaciente | inválido: ausente | **P4** null | CE, CJ |
| dniPaciente | inválido: vacío | **P5** cadena vacía | CE, VL |
| dniPaciente | inválido: en blanco | **P6** un espacio | CE, CJ |
| dniPaciente | válido tras recortar | **P7** `␣12345678Z␣` ⚠ PF-1 | CE, CJ |
| dniPaciente | letra en minúscula | **P8** `12345678z` | CJ |
| dniPaciente | inválido: no es un DNI | **P9** `ABC` ⚠ PF-3 | CE, CJ |
| imágenes guardadas | en orden de creación | **O1** | CE |
| imágenes guardadas | en orden inverso | **O2** | CJ (el orden no debe depender del repositorio) |
| imágenes guardadas | O1 más IMG-005 (`12345678Z`, MED-001) con la misma fecha que IMG-002 | **O3** | VL, CJ (empate de fechas) |
| repositorio | funciona | **R1** | CE |
| repositorio | falla al buscar | **R2** `buscarPorPaciente` lanza `IllegalStateException` | CJ |

| Salida | Casos que la producen |
|---|---|
| `LISTA(ids)`: las imágenes del paciente creadas por el médico, de la más reciente a la más antigua | SL-EU-01 a 09 |
| `DI(campo)`: `DatosImagenInvalidosException` cuyo mensaje nombra el campo | SL-EU-10 a 16 |
| `ISE`: `IllegalStateException` del repositorio | SL-EU-17 |

### 4.2 SI · `ServicioImagenesImpl.consultarImagen`

Imágenes guardadas: las de O1. M y R como en 4.1.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idImagen | existe, del médico M1 | **G1** `IMG-002` | CE |
| idImagen | existe, de otro médico (MED-002) | **G2** `IMG-003` | CE |
| idImagen | no existe | **G3** `IMG-999` | CE |
| idImagen | inválido: ausente | **G4** null | CE, CJ |
| idImagen | inválido: vacío | **G5** cadena vacía | CE, VL |
| idImagen | inválido: en blanco | **G6** un espacio | CE, CJ |
| idImagen | válido tras recortar | **G7** `␣IMG-002␣` ⚠ PF-1 | CE, CJ |
| idImagen | no existe: otras mayúsculas | **G8** `img-002` | CJ |

| Salida | Casos que la producen |
|---|---|
| `IMAGEN(id)`: la imagen guardada, con su contenido y referencia RIS/PACS | SI-EU-01 a 03 y 08 |
| `DENEGADO`: `AccesoDenegadoException` | SI-EU-04 y 05 |
| `NOENC`: `ImagenNoEncontradaException` | SI-EU-06 y 07 |
| `DI(campo)` | SI-EU-09 a 14 |
| `ISE` | SI-EU-15 |

### 4.3 SC, CK y KK · constructores

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| `imagenes`, `pacs`, `reloj`, `servicio`, `vista`, `cliente`, `idMedico` (cada uno) | válida | un objeto (**V**) | CE |
| los mismos | inválida | null (**N**) | CE, CJ |

### 4.4 CL y CI · `ControladorImagenes`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| servicio | lista con dos imágenes | **V1** | CE |
| servicio | lista con una imagen | **V2** | VL |
| servicio | lista vacía | **V3** | VL |
| servicio | datos inválidos | **V4** `DatosImagenInvalidosException` | CE |
| servicio | falla la base de datos | **V5** `IllegalStateException` | CJ |
| servicio | fallo no previsto | **V6** `IllegalArgumentException` | CJ |
| servicio (solo CI) | la imagen no existe | **V7** `ImagenNoEncontradaException` | CE |
| servicio (solo CI) | imagen de otro médico | **V8** `AccesoDenegadoException` | CE |

En CI, V1 es «devuelve la imagen IMG-002».

### 4.5 MP y MB · `ImagenRepositorioEnMemoria`

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| MP | dni | `12345678Z`, `12345678z`, `99999999R` (sin imágenes), null | CE, CJ |
| MB | id | `IMG-002`, `IMG-999`, `img-002`, null | CE, CJ |
| MP y MB | imágenes guardadas | **Z1** ninguna; **Z2** IMG-001 e IMG-002 de `12345678Z` e IMG-003 de `01234567L` | CE, VL |

### 4.6 KB, KV, HL, HI y HU · cliente

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| KB | DNI escrito | **D1** `12345678Z`; **D2** cadena vacía; **D3** un espacio; **D4** null | CE, CJ |
| KB | respuesta del cliente HTTP | **C1** correcta con dos imágenes; **C2** correcta sin imágenes; **C3** rechazada; **C4** `ErrorComunicacionException`; **C5** null ⚠ PF-4 | CE, CJ |
| KV | imagen seleccionada | **S1** `IMG-002`; **S2** null; **S3** cadena vacía ⚠ PF-6; **S4** un espacio ⚠ PF-6 | CE, CJ |
| KV | respuesta del cliente HTTP | **C1** correcta con la imagen; **C3** rechazada; **C4** `ErrorComunicacionException`; **C5** null ⚠ PF-4 | CE, CJ |
| HL / HI | médico | **M1** `MED-001`; **M2** null (no se envía la cabecera) | CE |
| HL | DNI | **P1** `12345678Z`; **P2** `Ñ 1/2` (UTF-8, espacio y barra) | CE, CJ |
| HI | id de la imagen | **G1** `IMG-002`; **G2** `IMG ñ/2` | CE, CJ |
| HL / HI | respuesta del servidor | **H1** 200 correcta con datos; **H2** 200 lista vacía (solo HL); **H3** 400 rechazada; **H4** 500 que no es JSON; **H5** 200 `null` ⚠ PF-4; **H6** 200 sin cuerpo; **H7** servidor apagado; **H8** 200 correcta pero sin la lista o sin la imagen ⚠ PF-4; **H9** 200 con campos que el cliente no conoce | CE, CJ |
| HU | urlServidor | **U1** `http://localhost:puerto`; **U2** la misma con `///` al final; **U3** null; **U4** `localhost:puerto` (sin `http://`) ⚠ PF-5; **U5** `http://local host:puerto` (con un espacio) ⚠ PF-5 | CE, CJ |
| HU | http | **W1** un `HttpClient`; **W2** null | CE |

### 4.7 VN, VS, VL, VI y VP · ventana

| Unidad | Valores | Técnica |
|---|---|---|
| VN | `12345678Z`, `␣␣12345678Z␣`, cadena vacía, tres espacios | CE, CJ |
| VS | sin filas; filas sin selección; segunda fila seleccionada; seleccionada y después otra búsqueda | CE, CJ |
| VL | dos imágenes; lista vacía; un listado nuevo cuando se estaba viendo una imagen | CE, VL |
| VI y VP | null; vacío; PNG de 4×4; PNG de 1×1; JPG de 4×4; DICOM (cabecera `DICM`); PNG cortado a 20 bytes | CE, VL, CJ |

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SL | 8 (M) × 9 (P) × 3 (O) × 2 (R) | 432 |
| SI | 8 (M) × 8 (G) × 2 (R) | 128 |
| SC / CK / KK | 2 × 2 (+ reloj) / 2 / 2 × 2 × 2 | 5 / 2 / 8 |
| CL / CI | 6 / 8 | 6 / 8 |
| MP / MB | 4 × 2 / 4 × 2 | 8 / 8 |
| KB / KV | 4 × 5 / 4 × 4 | 20 / 16 |
| HL / HI / HU | 2 × 2 × 9 / 2 × 2 × 8 / 5 × 2 | 36 / 32 / 10 |
| VN / VS / VL / VI / VP | una variable cada uno | 4 / 4 / 3 / 5 / 7 |

---

## 6. Each use

Como en el CdU22 y el CdU25, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos.

### 6.1 SL

- Postcondición **PC**: consultar no escribe; el repositorio tiene las mismas imágenes, sin cambios.
- Oráculo de `LISTA(ids)`: los ids en ese orden, y cada imagen es exactamente la guardada (con su contenido).
- Entradas en el orden M P O R.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SL-EU-01 | Listado normal | M1 P1 O1 R1 | LISTA(IMG-002 IMG-001) | ◐ `ServicioImagenesConsultaTest.listaSoloLasImagenesDelPacienteCreadasPorElMedico` (otros datos; falta PC) |
| SL-EU-02 | Médico sin imágenes de ese paciente; repositorio en orden inverso | M2 P2 O2 R1 | LISTA() | ✘ |
| SL-EU-03 | Paciente sin imágenes; empate de fechas | M3 P3 O3 R1 | LISTA() | ◐ `ServicioImagenesConsultaTest.pacienteSinImagenesDevuelveListaVacia` (falta PC) |
| SL-EU-04 | Médico y DNI con espacios | M7 P7 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-1 | ✘ |
| SL-EU-05 | Letra del DNI en minúscula; orden inverso | M1 P8 O2 R1 | LISTA(IMG-002 IMG-001) | ✘ |
| SL-EU-06 | Dos imágenes con la misma fecha | M1 P1 O3 R1 | LISTA(IMG-002 IMG-005 IMG-001) | ✘ |
| SL-EU-07 | Otro médico solo ve las suyas | M2 P1 O1 R1 | LISTA(IMG-003) | ◐ `ServicioImagenesConsultaTest.otroMedicoSoloVeLasSuyas` (falta PC) |
| SL-EU-08 | Paciente con una imagen | M1 P2 O1 R1 | LISTA(IMG-004) | ✘ |
| SL-EU-09 | Médico en minúsculas | M8 P1 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-2 | ✘ |
| SL-EU-10 | Médico null | M4 P1 O1 R1 | DI(médico) | ◐ `ServicioImagenesConsultaTest.listarRechazaMedicoNulo` (falta PC) |
| SL-EU-11 | Médico vacío | M5 P1 O1 R1 | DI(médico) | ✘ |
| SL-EU-12 | Médico en blanco | M6 P1 O1 R1 | DI(médico) | ✘ |
| SL-EU-13 | DNI null | M1 P4 O1 R1 | DI(paciente) | ✘ |
| SL-EU-14 | DNI vacío | M1 P5 O1 R1 | DI(paciente) | ✘ |
| SL-EU-15 | DNI en blanco | M1 P6 O1 R1 | DI(paciente) | ◐ `ServicioImagenesConsultaTest.listarRechazaPacienteVacio` (falta PC) |
| SL-EU-16 | No es un DNI | M1 P9 O1 R1 | DI(paciente) ⚠ PF-3 | ✘ |
| SL-EU-17 | Falla el repositorio | M1 P1 O1 R2 | ISE | ✘ |

### 6.2 SI

Postcondición PC como en 6.1. Entradas en el orden M G R.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SI-EU-01 | Consulta normal | M1 G1 R1 | IMAGEN(IMG-002) | ◐ `ServicioImagenesConsultaTest.consultaUnaImagenDelMedico` (falta el contenido y PC) |
| SI-EU-02 | Otro médico, su imagen | M2 G2 R1 | IMAGEN(IMG-003) | ✘ |
| SI-EU-03 | Médico e id con espacios | M7 G7 R1 | IMAGEN(IMG-002) ⚠ PF-1 | ✘ |
| SI-EU-04 | Médico sin imágenes pide una ajena | M3 G1 R1 | DENEGADO | ✘ |
| SI-EU-05 | Imagen de otro médico | M1 G2 R1 | DENEGADO | ◐ `ServicioImagenesConsultaTest.consultarRechazaImagenDeOtroMedico` (falta PC) |
| SI-EU-06 | La imagen no existe | M1 G3 R1 | NOENC | ◐ `ServicioImagenesConsultaTest.consultarRechazaImagenInexistente` (falta PC) |
| SI-EU-07 | Id en minúsculas | M1 G8 R1 | NOENC | ✘ |
| SI-EU-08 | Médico en minúsculas | M8 G1 R1 | IMAGEN(IMG-002) ⚠ PF-2 | ✘ |
| SI-EU-09 | Médico null | M4 G1 R1 | DI(médico) | ✘ |
| SI-EU-10 | Médico vacío | M5 G1 R1 | DI(médico) | ✘ |
| SI-EU-11 | Médico en blanco | M6 G1 R1 | DI(médico) | ◐ `ServicioImagenesConsultaTest.consultarRechazaMedicoVacio` (falta PC) |
| SI-EU-12 | Id null | M1 G4 R1 | DI(imagen) | ✘ |
| SI-EU-13 | Id vacío | M1 G5 R1 | DI(imagen) | ◐ `ServicioImagenesConsultaTest.consultarRechazaImagenVacia` (falta PC) |
| SI-EU-14 | Id en blanco | M1 G6 R1 | DI(imagen) | ✘ |
| SI-EU-15 | Falla el repositorio | M1 G1 R2 | ISE | ✘ |

### 6.3 Unidades con una sola variable

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SC-EU-01 a 03 | Cada dependencia null | repositorio, PACS o reloj null | `NullPointerException` | ✘ |
| CL-EU-01 | Dos imágenes | V1 | `(true, "2 imagen(es) encontradas.", [IMG-002, IMG-001])`, mismo orden que el servicio | ◐ `ControladorImagenesConsultaTest.listadoCorrectoIndicaCuantasHay` (no comprueba lo que recibe el servicio) |
| CL-EU-02 | Una imagen | V2 | `(true, "1 imagen(es) encontradas.", [IMG-001])` | ✘ |
| CL-EU-03 | Ninguna | V3 | `(true, "El paciente 12345678Z no tiene imágenes disponibles.", [])` | ◐ `ControladorImagenesConsultaTest.listadoVacioAvisaDeQueNoHayImagenes` |
| CL-EU-04 | Datos inválidos | V4 | `(false, mensaje de la excepción, [])` | ◐ `ControladorImagenesConsultaTest.listadoSinPacienteDevuelveError` |
| CL-EU-05 | Falla la base de datos | V5 | `(false, ERROR_INTERNO, [])` | ◐ `ControladorImagenesConsultaTest.siFallaLaBaseDeDatosElListadoDevuelveUnMensaje` |
| CL-EU-06 | Fallo no previsto | V6 | se propaga (`RutasImagenes` responde 500) | ✘ |
| CI-EU-01 | Imagen recuperada | V1 | `(true, "Imagen recuperada.", IMG-002)` | ◐ `ControladorImagenesConsultaTest.consultaCorrectaDevuelveLaImagen` |
| CI-EU-02 | Datos inválidos | V4 | `(false, mensaje, null)` | ◐ `ControladorImagenesConsultaTest.consultaSinImagenDevuelveError` |
| CI-EU-03 | No existe | V7 | `(false, "No existe la imagen IMG-999.", null)` | ◐ `ControladorImagenesConsultaTest.consultaDeImagenInexistenteDevuelveError` |
| CI-EU-04 | De otro médico | V8 | `(false, mensaje, null)` | ◐ `ControladorImagenesConsultaTest.consultaDeImagenAjenaDevuelveError` |
| CI-EU-05 | Falla la base de datos | V5 | `(false, ERROR_INTERNO, null)` | ◐ `ControladorImagenesConsultaTest.siFallaLaBaseDeDatosLaConsultaDevuelveUnMensaje` |
| CI-EU-06 | Fallo no previsto | V6 | se propaga | ✘ |
| CK-EU-01 | Servicio obligatorio | null | `NullPointerException` | ✘ |
| MB-EU-01 a 05 | Buscar por id | `IMG-002`, `IMG-999`, `img-002` y null con Z2; `IMG-002` con Z1 | la imagen; vacío en el resto | ✘ |
| RD-EU-01 | Listado con una imagen | `(true, msg, [imagen])` | el resumen sin contenido ni médico | ✘ |
| RD-EU-02 | Rechazo | `(false, msg, [])` | `(false, msg, [])` | ✘ |
| HL-EU-01 | Hilo interrumpido en el listado | — | `ErrorComunicacionException` y el hilo sigue interrumpido | ✘ (existe para `obtenerImagen`) |
| HU-EU-01 / 02 | Constructor con el `HttpClient` por defecto | U1 / U3 | funciona / `NullPointerException` | ✘ |
| VN-EU-01 a 04 | DNI escrito | los cuatro valores de 4.7 | el texto recortado | VN-EU-02 ✔ `VentanaConsultarImagenTest.devuelveElDniSinEspacios`; el resto ✘ |
| VS-EU-01 a 04 | Imagen seleccionada | los cuatro estados de 4.7 | null, null, `IMG-001`, null | VS-EU-02 y 03 ✔ `VentanaConsultarImagenTest.devuelveLaImagenSeleccionadaONulo`; el resto ✘ |
| VL-EU-01 | Dos imágenes | dos | cada columna muestra su dato, fecha `dd/MM/yyyy HH:mm`, y el mensaje | ◐ `VentanaConsultarImagenTest.muestraLasImagenesYElMensaje` (solo cuenta las filas) |
| VL-EU-02 | Lista vacía | vacía | tabla vacía y el mensaje | ✘ |
| VL-EU-03 | Listado nuevo | se estaba viendo una imagen | se borran los datos, la vista previa y su etiqueta | ◐ `VentanaConsultarImagenTest.unaBusquedaNuevaBorraLaImagenAnterior` (no comprueba la etiqueta) |
| VI-EU-01 a 05 | Mostrar imagen | PNG, JPG, DICOM, vacío y PNG cortado | el texto completo de los datos; vista previa solo con PNG y JPG; si no, `SIN_VISTA_PREVIA` | VI-EU-01 ◐ `VentanaConsultarImagenTest.muestraLosDatosYLaVistaPreviaDeUnPng` (comprueba partes del texto); VI-EU-03 ◐ `.unDicomNoTieneVistaPrevia` (bytes que no son DICOM); el resto ✘ |
| VP-EU-01 a 07 | Vista previa | null, vacío, PNG 4×4, PNG 1×1, JPG, DICOM, PNG cortado | null, null, 4, 1, 4, null, null (ancho de la imagen) | VP-EU-01 y 02 ✔ `VentanaConsultarImagenTest.sinContenidoNoHayVistaPrevia`; el resto ✘ |

### 6.4 Unidades con dos o tres variables

En ellas pairwise coincide con el producto cartesiano, o casi. Los casos están en el apartado 7.3 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| MP | MP-PW-01 a 05 | 5 |
| KB | KB-PW-01 a 06, 11 y 16 | 8 |
| KV | KV-PW-01 a 05, 09 y 13 | 7 |
| KK | KK-PW-01 a 04 | 4 |
| HL | HL-PW-01, 02, 03, 05, 07, 09, 11, 13, 15 y 17 | 10 |
| HI | HI-PW-01, 02, 03, 05, 07, 09, 11, 13 y 15 | 9 |
| HU | HU-PW-01, 02, 03, 05, 07 y 09 | 6 |

---

## 7. Pairwise

### 7.1 SL

**Construcción.** Algoritmo de crecimiento por parámetros (**IPO**, *In-Parameter-Order*), como en el CdU22 y el CdU25:

1. Se ordenan las variables: P (9 valores), M (8), O (3) y R (2).
2. Se parte del producto P × M: 72 casos. Es el mínimo posible, porque cada par (P, M) necesita un caso distinto.
3. Crecimiento horizontal: se añade la variable siguiente y, en cada caso, se elige el valor que cubre más pares nuevos.
4. Crecimiento vertical: los pares que quedan sin cubrir se meten en casos nuevos. Aquí no ha hecho falta ninguno.

Un programa auxiliar, que no forma parte del proyecto, ha construido la tabla y ha comprobado los **163 pares**: no falta ninguno. Salen **72 casos**, frente a 432 del producto cartesiano.

- **Postcondición:** PC en todos.
- Los casos marcados «pendiente» van en `sl-pairwise-pendientes.csv`, desactivados (apartado 11).

| Id | Entradas | Resultado esperado |
|---|---|---|
| SL-PW-01 | M1 P1 O1 R1 | LISTA(IMG-002 IMG-001) |
| SL-PW-02 | M1 P2 O2 R1 | LISTA(IMG-004) |
| SL-PW-03 | M1 P3 O3 R2 | ISE |
| SL-PW-04 | M1 P4 O1 R1 | DI(paciente) |
| SL-PW-05 | M1 P5 O1 R1 | DI(paciente) |
| SL-PW-06 | M1 P6 O1 R1 | DI(paciente) |
| SL-PW-07 | M1 P7 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-1 |
| SL-PW-08 | M1 P8 O1 R1 | LISTA(IMG-002 IMG-001) |
| SL-PW-09 | M1 P9 O1 R1 | DI(paciente) ⚠ PF-3 (pendiente) |
| SL-PW-10 | M2 P1 O2 R2 | ISE |
| SL-PW-11 | M2 P2 O1 R1 | LISTA() |
| SL-PW-12 | M2 P3 O1 R1 | LISTA() |
| SL-PW-13 | M2 P4 O3 R2 | DI(paciente) |
| SL-PW-14 | M2 P5 O2 R2 | DI(paciente) |
| SL-PW-15 | M2 P6 O2 R2 | DI(paciente) |
| SL-PW-16 | M2 P7 O2 R2 | ISE |
| SL-PW-17 | M2 P8 O2 R2 | ISE |
| SL-PW-18 | M2 P9 O2 R2 | DI(paciente) ⚠ PF-3 (pendiente) |
| SL-PW-19 | M3 P1 O3 R1 | LISTA() |
| SL-PW-20 | M3 P2 O1 R2 | ISE |
| SL-PW-21 | M3 P3 O2 R1 | LISTA() |
| SL-PW-22 | M3 P4 O2 R1 | DI(paciente) |
| SL-PW-23 | M3 P5 O3 R1 | DI(paciente) |
| SL-PW-24 | M3 P6 O3 R1 | DI(paciente) |
| SL-PW-25 | M3 P7 O3 R1 | LISTA() |
| SL-PW-26 | M3 P8 O3 R1 | LISTA() |
| SL-PW-27 | M3 P9 O3 R1 | DI(paciente) ⚠ PF-3 (pendiente) |
| SL-PW-28 | M4 P1 O1 R2 | DI(médico) |
| SL-PW-29 | M4 P2 O3 R1 | DI(médico) |
| SL-PW-30 | M4 P3 O2 R1 | DI(médico) |
| SL-PW-31 | M4 P4 O1 R1 | DI(médico) |
| SL-PW-32 | M4 P5 O1 R1 | DI(médico) |
| SL-PW-33 | M4 P6 O1 R1 | DI(médico) |
| SL-PW-34 | M4 P7 O1 R1 | DI(médico) |
| SL-PW-35 | M4 P8 O1 R1 | DI(médico) |
| SL-PW-36 | M4 P9 O1 R1 | DI(médico) |
| SL-PW-37 | M5 P1 O1 R1 | DI(médico) |
| SL-PW-38 | M5 P2 O2 R2 | DI(médico) |
| SL-PW-39 | M5 P3 O3 R1 | DI(médico) |
| SL-PW-40 | M5 P4 O1 R1 | DI(médico) |
| SL-PW-41 | M5 P5 O1 R1 | DI(médico) |
| SL-PW-42 | M5 P6 O1 R1 | DI(médico) |
| SL-PW-43 | M5 P7 O1 R1 | DI(médico) |
| SL-PW-44 | M5 P8 O1 R1 | DI(médico) |
| SL-PW-45 | M5 P9 O1 R1 | DI(médico) |
| SL-PW-46 | M6 P1 O1 R1 | DI(médico) |
| SL-PW-47 | M6 P2 O2 R2 | DI(médico) |
| SL-PW-48 | M6 P3 O3 R1 | DI(médico) |
| SL-PW-49 | M6 P4 O1 R1 | DI(médico) |
| SL-PW-50 | M6 P5 O1 R1 | DI(médico) |
| SL-PW-51 | M6 P6 O1 R1 | DI(médico) |
| SL-PW-52 | M6 P7 O1 R1 | DI(médico) |
| SL-PW-53 | M6 P8 O1 R1 | DI(médico) |
| SL-PW-54 | M6 P9 O1 R1 | DI(médico) |
| SL-PW-55 | M7 P1 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-1 |
| SL-PW-56 | M7 P2 O2 R2 | ISE |
| SL-PW-57 | M7 P3 O3 R1 | LISTA() |
| SL-PW-58 | M7 P4 O1 R1 | DI(paciente) |
| SL-PW-59 | M7 P5 O1 R1 | DI(paciente) |
| SL-PW-60 | M7 P6 O1 R1 | DI(paciente) |
| SL-PW-61 | M7 P7 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-1 |
| SL-PW-62 | M7 P8 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-1 |
| SL-PW-63 | M7 P9 O1 R1 | DI(paciente) ⚠ PF-3 (pendiente) |
| SL-PW-64 | M8 P1 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-2 (pendiente) |
| SL-PW-65 | M8 P2 O2 R2 | ISE |
| SL-PW-66 | M8 P3 O3 R1 | LISTA() |
| SL-PW-67 | M8 P4 O1 R1 | DI(paciente) |
| SL-PW-68 | M8 P5 O1 R1 | DI(paciente) |
| SL-PW-69 | M8 P6 O1 R1 | DI(paciente) |
| SL-PW-70 | M8 P7 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-2 (pendiente) |
| SL-PW-71 | M8 P8 O1 R1 | LISTA(IMG-002 IMG-001) ⚠ PF-2 (pendiente) |
| SL-PW-72 | M8 P9 O1 R1 | DI(paciente) ⚠ PF-2 / PF-3 (pendiente) |

### 7.2 SI

Mismo método. Variables ordenadas: G (8), M (8) y R (2). Producto G × M = 64 casos, que cubren los **96 pares**. Frente a 128 del producto cartesiano.

| Id | Entradas | Resultado esperado |
|---|---|---|
| SI-PW-01 | M1 G1 R1 | IMAGEN(IMG-002) |
| SI-PW-02 | M1 G2 R2 | ISE |
| SI-PW-03 | M1 G3 R1 | NOENC |
| SI-PW-04 | M1 G4 R1 | DI(imagen) |
| SI-PW-05 | M1 G5 R1 | DI(imagen) |
| SI-PW-06 | M1 G6 R1 | DI(imagen) |
| SI-PW-07 | M1 G7 R1 | IMAGEN(IMG-002) ⚠ PF-1 |
| SI-PW-08 | M1 G8 R1 | NOENC |
| SI-PW-09 | M2 G1 R2 | ISE |
| SI-PW-10 | M2 G2 R1 | IMAGEN(IMG-003) |
| SI-PW-11 | M2 G3 R2 | ISE |
| SI-PW-12 | M2 G4 R2 | DI(imagen) |
| SI-PW-13 | M2 G5 R2 | DI(imagen) |
| SI-PW-14 | M2 G6 R2 | DI(imagen) |
| SI-PW-15 | M2 G7 R2 | ISE |
| SI-PW-16 | M2 G8 R2 | ISE |
| SI-PW-17 | M3 G1 R1 | DENEGADO |
| SI-PW-18 | M3 G2 R2 | ISE |
| SI-PW-19 | M3 G3 R1 | NOENC |
| SI-PW-20 | M3 G4 R1 | DI(imagen) |
| SI-PW-21 | M3 G5 R1 | DI(imagen) |
| SI-PW-22 | M3 G6 R1 | DI(imagen) |
| SI-PW-23 | M3 G7 R1 | DENEGADO ⚠ PF-1 |
| SI-PW-24 | M3 G8 R1 | NOENC |
| SI-PW-25 | M4 G1 R1 | DI(médico) |
| SI-PW-26 | M4 G2 R2 | DI(médico) |
| SI-PW-27 | M4 G3 R1 | DI(médico) |
| SI-PW-28 | M4 G4 R1 | DI(médico) |
| SI-PW-29 | M4 G5 R1 | DI(médico) |
| SI-PW-30 | M4 G6 R1 | DI(médico) |
| SI-PW-31 | M4 G7 R1 | DI(médico) |
| SI-PW-32 | M4 G8 R1 | DI(médico) |
| SI-PW-33 | M5 G1 R1 | DI(médico) |
| SI-PW-34 | M5 G2 R2 | DI(médico) |
| SI-PW-35 | M5 G3 R1 | DI(médico) |
| SI-PW-36 | M5 G4 R1 | DI(médico) |
| SI-PW-37 | M5 G5 R1 | DI(médico) |
| SI-PW-38 | M5 G6 R1 | DI(médico) |
| SI-PW-39 | M5 G7 R1 | DI(médico) |
| SI-PW-40 | M5 G8 R1 | DI(médico) |
| SI-PW-41 | M6 G1 R1 | DI(médico) |
| SI-PW-42 | M6 G2 R2 | DI(médico) |
| SI-PW-43 | M6 G3 R1 | DI(médico) |
| SI-PW-44 | M6 G4 R1 | DI(médico) |
| SI-PW-45 | M6 G5 R1 | DI(médico) |
| SI-PW-46 | M6 G6 R1 | DI(médico) |
| SI-PW-47 | M6 G7 R1 | DI(médico) |
| SI-PW-48 | M6 G8 R1 | DI(médico) |
| SI-PW-49 | M7 G1 R1 | IMAGEN(IMG-002) ⚠ PF-1 |
| SI-PW-50 | M7 G2 R2 | ISE |
| SI-PW-51 | M7 G3 R1 | NOENC |
| SI-PW-52 | M7 G4 R1 | DI(imagen) |
| SI-PW-53 | M7 G5 R1 | DI(imagen) |
| SI-PW-54 | M7 G6 R1 | DI(imagen) |
| SI-PW-55 | M7 G7 R1 | IMAGEN(IMG-002) ⚠ PF-1 |
| SI-PW-56 | M7 G8 R1 | NOENC |
| SI-PW-57 | M8 G1 R1 | IMAGEN(IMG-002) ⚠ PF-2 (pendiente) |
| SI-PW-58 | M8 G2 R2 | ISE |
| SI-PW-59 | M8 G3 R1 | NOENC |
| SI-PW-60 | M8 G4 R1 | DI(imagen) |
| SI-PW-61 | M8 G5 R1 | DI(imagen) |
| SI-PW-62 | M8 G6 R1 | DI(imagen) |
| SI-PW-63 | M8 G7 R1 | IMAGEN(IMG-002) ⚠ PF-2 (pendiente) |
| SI-PW-64 | M8 G8 R1 | NOENC |

### 7.3 Unidades con dos o tres variables

| Unidad | Casos | Entradas y resultado esperado |
|---|---|---|
| MP | MP-PW-01 a 08 | 4 DNI × Z1 y Z2. Con Z2: `12345678Z` y `12345678z` → `[IMG-001, IMG-002]`; el resto → lista vacía. Con Z1, siempre vacía |
| KB | KB-PW-01 a 20 | D1 a D4 × C1 a C5. D1 C1: muestra las dos imágenes y el mensaje; C2: lista vacía y el mensaje del servidor; C3: error con el mensaje del servidor; C4 y C5: error de conexión (C5 ⚠ PF-4). D2 a D4: error «Introduzca el DNI del paciente.» sin llamar al servidor. Además, con D1 el servidor recibe el médico y el DNI |
| KV | KV-PW-01 a 16 | S1 a S4 × C1, C3, C4 y C5. S1 C1: muestra la imagen; C3: error del servidor; C4 y C5: error de conexión (C5 ⚠ PF-4). S2 a S4: error «Seleccione una imagen de la lista.» sin llamar al servidor (S3 y S4 ⚠ PF-6) |
| KK | KK-PW-01 a 04 | `V V V` objeto creado (y funciona); `V N N`, `N V N` y `N N V` `NullPointerException` (matriz ortogonal L4) |
| HL | HL-PW-01 a 18 | Cada H con dos casos, (M1, P1) y (M2, P2), o (M1, P2) y (M2, P1), alternando: cubre los pares M-P, M-H y P-H. H1 y H9: la lista; H2: lista vacía; H3: el rechazo; H4 a H8: `ErrorComunicacionException` (H5 y H8 ⚠ PF-4). Además: `GET`, ruta con el DNI codificado y cabecera `X-Medico` solo con M1 |
| HI | HI-PW-01 a 16 | Igual con G y las respuestas de una imagen: H1 y H9: la imagen con el contenido decodificado de Base64; H3: el rechazo; H4 a H8: `ErrorComunicacionException` (H5 y H8 ⚠ PF-4) |
| HU | HU-PW-01 a 10 | U1 a U5 × W1 y W2. W2 o U3: `NullPointerException`; U1 y U2 con W1: funciona y la ruta no tiene barras repetidas; U4 y U5 con W1: `ErrorComunicacionException` al llamar ⚠ PF-5 |

### 7.4 Comprobación con PICT

`docs/testing/CdU19-SL.pict.txt` y `CdU19-SI.pict.txt` son los modelos para la herramienta PICT de Microsoft, y los ficheros `.semilla.txt`, los 72 y 64 casos de las tablas. Con `pict CdU19-SL.pict.txt /e:CdU19-SL.semilla.txt`, PICT no debe añadir ningún caso.

---

## 8. Cobertura de decisiones

### 8.1 SL y SI

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| SL-DC-01 | d1, d2 false; d3 true y false en la misma ejecución (IMG-003 se descarta) | M1 P1 O1 R1 | LISTA(IMG-002 IMG-001) | = SL-EU-01 |
| SL-DC-02 | d1 true | M4 P1 O1 R1 | DI(médico) | = SL-EU-10 |
| SL-DC-03 | d2 true | M1 P4 O1 R1 | DI(paciente) | = SL-EU-13 |
| SL-DC-04 | d3: solo true para la imagen de otro médico | M2 P1 O1 R1 | LISTA(IMG-003) | = SL-EU-07 |
| SI-DC-01 | Todas a false | M1 G1 R1 | IMAGEN(IMG-002) | = SI-EU-01 |
| SI-DC-02 | d1 true | M4 G1 R1 | DI(médico) | = SI-EU-09 |
| SI-DC-03 | d2 true | M1 G4 R1 | DI(imagen) | = SI-EU-12 |
| SI-DC-04 | d4 true | M1 G3 R1 | NOENC | = SI-EU-06 |
| SI-DC-05 | d5 true | M1 G2 R1 | DENEGADO | = SI-EU-05 |

### 8.2 Resto de unidades

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CL-DC-01 / 02 | d1 «lista vacía» true / false | V3 / V1 | mensaje de lista vacía / «2 imagen(es)…» | = CL-EU-03 / CL-EU-01 |
| MP-DC-01 / 02 | `equalsIgnoreCase` true / false | `12345678Z` / `99999999R` con Z2 | la lista / vacía | = MP-PW-01 / MP-PW-03 |
| KB-DC-01 | d1 true | D2 C1 | error de DNI | = KB-PW-06 |
| KB-DC-03 / 04 | d1 false; d2 true / false | D1 C1 / D1 C3 | lista / error del servidor | = KB-PW-01 / KB-PW-03 |
| KV-DC-01 | d3 true | S2 C1 | error de selección | = KV-PW-05 |
| KV-DC-03 / 04 | d3 false; d4 true / false | S1 C1 / S1 C3 | imagen / error del servidor | = KV-PW-01 / KV-PW-02 |
| HL-DC (d1) | cabecera con y sin médico | M1 / M2 | se envía / no se envía | = HL-PW-01 / HL-PW-02 |
| VS-DC | d1 con y sin selección | VS-EU-03 / VS-EU-02 | id / null | ✔ (test existente) |
| VI-DC | d2 con y sin vista previa | VI-EU-01 / VI-EU-03 | `""` / `SIN_VISTA_PREVIA` | = VI-EU-01 / VI-EU-03 |
| VP-DC-01 a 03 | d3 true (null); d4 true (DICOM); d3 y d4 false (PNG) | VP-EU-01 / 06 / 03 | null / null / la imagen | = VP-EU-01, 06 y 03 |

---

## 9. MC/DC

Hay tres decisiones con dos condiciones. Para dos condiciones bastan 3 casos. Java evalúa en cortocircuito, así que en la fila en la que domina la primera condición la segunda no se evalúa («–»).

### 9.1 SL y SI · `obligatorio`, `valor == null || valor.isBlank()` (con el médico, el DNI y el id)

| Fila | A (null) | B (en blanco) | A o B | Domina | Médico | DNI (SL) | Id (SI) |
|---|---|---|---|---|---|---|---|
| 1 | true | – | true | A | SL-MC-01 (M4) = SL-EU-10; SI-MC-01 = SI-EU-09 | SL-MC-04 (P4) = SL-EU-13 | SI-MC-04 (G4) = SI-EU-12 |
| 2 | false | true | true | B | SL-MC-02 (M6) = SL-EU-12; SI-MC-02 = SI-EU-11 | SL-MC-05 (P6) = SL-EU-15 | SI-MC-05 (G6) = SI-EU-14 |
| 3 | false | false | false | A y B | SL-MC-03 = SL-EU-01; SI-MC-03 = SI-EU-01 | = SL-EU-01 | = SI-EU-01 |

### 9.2 KB · d1, `dni == null || dni.isBlank()`

| Fila | A (null) | B (en blanco) | Resultado | Domina | Caso |
|---|---|---|---|---|---|
| 1 | true | – | error de DNI | A | KB-MC-01 = KB-PW-16 (D4) |
| 2 | false | true | error de DNI | B | KB-MC-02 = KB-PW-11 (D3) |
| 3 | false | false | se llama al servidor | A y B | KB-MC-03 = KB-PW-01 |

### 9.3 VP · d3 y d4

`contenido == null || contenido.length == 0`: VP-EU-01 (A), VP-EU-02 (B), VP-EU-03 (ninguna). `imagen.isError() || ancho == 0`: VP-EU-06 (A) y VP-EU-03 (ninguna); la fila «B domina» no se puede provocar, porque JavaFX nunca carga sin error una imagen de ancho 0. Queda como cobertura de decisiones (apartado 10).

Tras corregir PF-6, la d3 de KV pasa a tener dos condiciones; su MC/DC está en el anexo C.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Cartesiano | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|---|
| SL | 432 | 17 | 72 | 4 | 6 |
| SI | 128 | 15 | 64 | 5 | 6 |
| SC / CK / KK | 5 / 2 / 8 | 3 / 1 / 4 | — / — / 4 | — | — |
| CL / CI | 6 / 8 | 6 / 6 | — | 2 | — |
| MP / MB / RD | 8 / 8 / 2 | 5 / 5 / 2 | 8 / — / — | 2 | — |
| KB / KV | 20 / 16 | 8 / 7 | 20 / 16 | 3 / 3 | 3 / — |
| HL / HI / HU | 36 / 32 / 10 | 10 / 9 / 6 | 18 / 16 / 10 | 2 | — |
| VN / VS / VL / VI / VP | 4 / 4 / 3 / 5 / 7 | 4 / 4 / 3 / 5 / 7 | — | — / 2 / — / 2 / 3 | — / — / — / — / 3 |

### Qué cobertura se alcanza

- **Each use:** todos los valores del apartado 4 aparecen al menos una vez, y los inválidos van solos.
- **Pairwise:** todos los pares posibles: 163 en SL (72 casos) y 96 en SI (64 casos).
- **Decisiones:** todas las de SL, SI, CL, MP, KB, KV, HL, VS, VI y VP dan true y false, salvo la condición «ancho 0» de VP (9.3).
- **MC/DC:** las decisiones compuestas de `obligatorio` (con los tres campos), la d1 de KB y la d3 de VP.
- **Salidas:** cada tipo de salida y cada excepción tiene al menos un caso.

### Cómo ha influido la implementación

- **Orden de validación.** El servicio comprueba primero el médico y después el DNI o el id. En el pairwise, muchos casos tienen dos valores inválidos y solo se comprueba el primero; por eso each use prueba cada valor inválido solo.
- **El filtro por médico se hace en Java, no en la base de datos.** Por eso la comparación distingue mayúsculas también con MySQL (PF-2), mientras que el DNI no las distingue (MP).
- **La vista recorta el DNI y el servidor no.** El cliente siempre envía el DNI recortado, así que PF-1 no se ve desde la aplicación, pero el servidor no puede fiarse de que todos los clientes lo hagan.
- **El cliente HTTP confía en que el JSON esté completo.** Al pensar «¿y si el servidor responde `null` o le falta un campo?» (H5 y H8) apareció PF-4.
- **Las comprobaciones del controlador no son iguales.** `buscarImagenes` rechaza el DNI en blanco, pero `verImagen` solo comprueba null: de ahí PF-6.

---

## 11. Suposiciones del equipo

El contrato (Javadoc de `ServicioImagenes`, `ClienteConsultaImagenes` y `VistaConsultarImagen`) y Req10 no fijan el resultado de estos casos. En las tablas figura el resultado propuesto. **PF-2 y PF-3 están pendientes de decisión del equipo**: sus tests están desactivados con `@Disabled` y el código no se ha cambiado para ellos.

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| S-1 | El orden de dos imágenes con la misma fecha | El orden en que están guardadas | Es lo que hace una ordenación estable y no hay otro criterio en el requisito | Aceptada |
| S-2 | El orden entre excepciones distintas cuando hay varias causas | El del pseudocódigo (1.1): médico, después DNI o id, después la base de datos | Primero se validan los datos sin tocar la base de datos | Aceptada |
| PF-1 | Si el servidor recorta los espacios del médico, el DNI y el id | Se recortan | Es lo que se hace en el resto de casos de uso (CdU22, CdU25) | Aceptada y corregida |
| PF-2 | Si `med-001` y `MED-001` son el mismo médico | Son el mismo | Hoy el DNI no distingue mayúsculas pero el médico sí | Pendiente |
| PF-3 | Si un DNI mal escrito se rechaza | Se rechaza con `DatosImagenInvalidosException` | Hoy responde «El paciente ABC no tiene imágenes disponibles», que puede confundir al médico | Pendiente |
| PF-4 (controlador) | Qué hace el controlador si el cliente HTTP devuelve null | Muestra el error de conexión | El médico debe saber que no se ha podido consultar. La parte del cliente HTTP sí la fija su contrato | Aceptada y corregida |

---

## Anexo A. Posibles fallos

Se encontraron leyendo el código, antes de ejecutarlo. El resultado de la ejecución está en el anexo C.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PF-1 | El servidor no recorta el médico, el DNI ni el id: `␣MED-001␣` no ve sus imágenes y `␣IMG-002␣` «no existe» | Se recortan | Suposición aceptada (apartado 11) | SL-EU-04, SI-EU-03; SL-PW-07, 55, 61 y 62; SI-PW-07, 23, 49 y 55 |
| PF-2 | `med-001` no ve las imágenes de `MED-001` | Las ve | Suposición pendiente | SL-EU-09, SI-EU-08; SL-PW-64, 70, 71 y 72; SI-PW-57 y 63 |
| PF-3 | `ABC` se acepta como DNI y devuelve una lista vacía | `DatosImagenInvalidosException` | Suposición pendiente | SL-EU-16; SL-PW-09, 18, 27, 63 y 72 |
| PF-4 | Si el servidor responde `null`, o «correcto» sin la lista o sin la imagen, el cliente HTTP lo devuelve tal cual y el controlador (o la ventana) lanza `NullPointerException` | `ErrorComunicacionException`, y el controlador muestra el error de conexión | `ClienteConsultaImagenes`: la respuesta es del servidor; en el controlador, suposición aceptada | HL-PW-09, 10, 15 y 16; HI-PW-07, 08, 13 y 14; KB-PW-05; KV-PW-04 |
| PF-5 | Con una URL sin `http://` o con espacios, se lanza `IllegalArgumentException`, que el controlador no captura | `ErrorComunicacionException` | Es un fallo de comunicación con el servidor | HU-PW-07 y 09 |
| PF-6 | `verImagen` con un id vacío o en blanco llama al servidor (`GET /imagenes/`) | Error «Seleccione una imagen de la lista.» sin llamar al servidor | Igual que `buscarImagenes` con el DNI | KV-PW-09 a 16 |

---

## Anexo B. Implementación (fase 2)

- Los casos ✔ no se implementan. Los ✘ y los ◐ están en clases nuevas terminadas en `CdU19Test`; los ◐, con el oráculo completo. Los tests anteriores no se han tocado. Los «= ID» se implementan una sola vez. Las tablas de pairwise de las unidades pequeñas (KB, KV, HL, HI, HU) se implementan enteras, aunque algún caso coincida con un test anterior, para que se lean de una vez.
- Los casos se agrupan por criterio con `@Nested`. Los pairwise de SL y SI se leen de `servidor/src/test/resources/cdu19/`, generados a partir de las tablas del apartado 7. Los ⚠ pendientes van en métodos o ficheros aparte con `@Disabled`.
- Cada clase tiene un intérprete (`comprobarListado`, `comprobarConsulta`...) que prepara el escenario a partir de los códigos, ejecuta el caso y comprueba el resultado y la postcondición.
- Clases: `ServicioImagenesImplCdU19Test`, `ControladorImagenesCdU19Test`, `ImagenRepositorioEnMemoriaCdU19Test` y `RespuestaListadoImagenesCdU19Test` (servidor); `ControladorConsultarImagenImplCdU19Test`, `ClienteConsultaImagenesHttpCdU19Test` y `VentanaConsultarImagenCdU19Test` (cliente).
- El `pom` padre no cambia (solo en las releases). Los módulos `servidor` y `cliente` quedan en `0.13.8-SNAPSHOT`.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Los tests nuevos se ejecutaron contra el código de `develop` sin corregir.

| Módulo | Tests nuevos | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 187 | 174 | 10 | 3 |
| cliente | 104 | 84 | 20 | 0 |

Todos los fallos son casos ⚠, y **todos los posibles fallos corregibles se confirmaron**:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PF-1 | SL-EU-04, SI-EU-03; SL-PW-07, 55, 61 y 62; SI-PW-07, 23, 49 y 55 | `␣MED-001␣` recibía una lista vacía y `␣IMG-002␣` daba «No existe la imagen» |
| PF-4 | HL-PW-09, 10, 15 y 16; HI-PW-07, 08, 13 y 14; KB-PW-05; KV-PW-04 | El cliente HTTP devolvía null o una respuesta sin datos; el controlador lanzaba `NullPointerException` |
| PF-5 | HU-PW-07 y 09 | Lanzaba `IllegalArgumentException` |
| PF-6 | KV-PW-09 a 16 | Llamaba al servidor con el id vacío y mostraba su respuesta, o lanzaba `NullPointerException` con C5 |

### Fallos corregidos

Las entradas y los oráculos de los tests no se han cambiado.

| Código | Corrección | Casos que ahora pasan |
|---|---|---|
| PF-1 | `ServicioImagenesImpl.listarImagenesPaciente` y `consultarImagen` recortan el médico, el DNI y el id después de validarlos | Los 10 de PF-1 |
| PF-4 | `ClienteConsultaImagenesHttp` lanza `ErrorComunicacionException` si la respuesta es `null` o le faltan los datos; `ControladorConsultarImagenImpl` muestra el error de conexión si recibe null | Los 10 de PF-4 |
| PF-5 | `ClienteConsultaImagenesHttp` convierte la `IllegalArgumentException` de una URL inválida en `ErrorComunicacionException` | HU-PW-07 y 09 |
| PF-6 | `ControladorConsultarImagenImpl.verImagen` trata un id en blanco como «sin selección» | Los 8 de PF-6 |

### Fallos sin corregir: tests desactivados

Llevan `@Disabled("PF-x: pendiente de decisión del equipo, ver apartado 11")`.

| Código | Casos desactivados | Por qué |
|---|---|---|
| PF-2 | SL-EU-09, SI-EU-08; SL-PW-64, 70, 71 y 72; SI-PW-57 y 63 | El contrato no dice si el médico distingue mayúsculas |
| PF-3 | SL-EU-16; SL-PW-09, 18, 27 y 63 | El contrato no dice si se valida el formato del DNI |

Son 13 casos: 3 métodos `@Test` y 2 parametrizados (8 filas de SL y 2 de SI). La consola de JUnit cuenta 3 tests y 2 contenedores omitidos.

### Qué cambian las correcciones en el diseño

| Unidad | Decisión | true | false |
|---|---|---|---|
| KB / KV | nueva: respuesta null | KB-PW-05 / KV-PW-04 | KB-PW-01 / KV-PW-01 |
| KV | d3 pasa a `id == null \|\| id.isBlank()` | KV-PW-05 (A), KV-PW-09 y 13 (B) | KV-PW-01 |
| HL / HI | nueva: cuerpo `null` | HL-PW-09 / HI-PW-07 | HL-PW-01 / HI-PW-01 |
| HL / HI | nueva: correcta sin datos (`correcto && datos == null`) | HL-PW-15 / HI-PW-13 | HL-PW-01 (correcto con datos), HL-PW-05 (no correcto) |

La nueva d3 de KV cumple MC/DC con KV-PW-05, KV-PW-13 y KV-PW-01.

### Segunda ejecución (con las correcciones)

| Clase nueva | Ejecutados | Fallan | Omitidos |
|---|---|---|---|
| `ServicioImagenesImplCdU19Test` | 159, más los 2 parametrizados desactivados | 0 | 3 (PF-2 y PF-3) |
| `ControladorImagenesCdU19Test` | 13 | 0 | 0 |
| `ImagenRepositorioEnMemoriaCdU19Test` | 13 | 0 | 0 |
| `RespuestaListadoImagenesCdU19Test` | 2 | 0 | 0 |
| `ControladorConsultarImagenImplCdU19Test` | 40 | 0 | 0 |
| `ClienteConsultaImagenesHttpCdU19Test` | 46 | 0 | 0 |
| `VentanaConsultarImagenCdU19Test` | 18 | 0 | 0 |

En total, 187 tests nuevos en el servidor (3 omitidos) y 104 en el cliente, todos sin fallos. El resto de tests de los dos módulos sigue pasando. Los tests de la ventana se ejecutaron con el sistema en español y en inglés, con el mismo resultado.

### JaCoCo (segunda ejecución)

| Módulo | Clase o método | LINE | BRANCH |
|---|---|---|---|
| servidor | `ServicioImagenesImpl.listarImagenesPaciente` (crítico) y `consultarImagen` | 17/17 (100 %) | 2/2 (100 %) |
| servidor | `ServicioImagenesImpl` (clase entera, con el CdU17) | 54/54 (100 %) | 13/14 (93 %) |
| servidor | `ControladorImagenes` | 25/25 (100 %) | 2/2 (100 %) |
| servidor | `RutasImagenes` | 24/24 (100 %) | 6/6 (100 %) |
| servidor | `ImagenRepositorioEnMemoria` | 14/14 (100 %) | sin ramas |
| servidor | `RespuestaListadoImagenes`, `ResumenImagen` y excepciones del CdU19 | 100 % | sin ramas |
| cliente | `ControladorConsultarImagenImpl` | 33/33 (100 %) | 16/16 (100 %) |
| cliente | `ClienteConsultaImagenesHttp` | 40/40 (100 %) | 12/12 (100 %) |
| cliente | `VentanaConsultarImagen` | 77/82 (94 %) | 11/12 (92 %) |
| cliente | records del CdU19 | 100 % | sin ramas |

Lo que falta no se puede alcanzar con una prueba unitaria del CdU19: en `ServicioImagenesImpl`, una rama de `validar`, que es del CdU17; en `VentanaConsultarImagen`, `mostrarError` (abre un diálogo, apartado 2) y la condición «ancho 0» de `crearVistaPrevia` (9.3). La regla del equipo (75 % de LINE) se cumple en todas.
