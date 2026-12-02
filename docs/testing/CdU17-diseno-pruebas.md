# CdU17 · Crear imagen: diseño de las pruebas

Requisito: RF-11, los médicos crean informes e imágenes de sus pacientes (Crear imagen `<<extends>>` Crear informe; otros actores HCE y RIS/PACS).
Metodología: ISO II, T.4 Gestión de Testing, tomando como referencia `CdU22-diseno-pruebas.md`. Este documento es la fase 1 (diseño); los resultados de la ejecución se añadirán en el anexo C. Todos los datos son ficticios (RGPD).

**Alcance.** El CdU19 (Consultar imagen, de Ana) amplió `ServicioImagenes`, `ImagenRepositorio`, `ControladorImagenes` y `RutasImagenes`. Aquí solo se prueba lo que usa el CdU17: crear la imagen, contarlas y guardarlas. Lo del CdU19 ya tiene sus propios tests y se excluye (apartado 2).

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`I1`, `F3`...), definido en el apartado 4. Los casos se escriben con esos códigos.
- Identificador: `unidad-criterio-número`. Unidades: `SI` servicio (`crearImagen`), `SK` sus constructores; `CI` controlador del servidor, `CK` su constructor; `MI` repositorio en memoria; `YG`, `YC` y `YK` repositorio MySQL (guardar, contar y constructor); `PS` PACS simulado; `CA` controlador del cliente, `CC` su constructor; `CH` cliente HTTP, `CU` su constructor; `VI` `obtenerDatos` de la ventana, `VL` `limpiar`, `VS` `seleccionarFichero`, `VB` `alPulsarCrear`. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC, `PF` posible fallo.
- Columna «Test actual»: **✔** cubierto por un test existente; **◐** el test existente comprueba el resultado pero no todo el oráculo (se indica qué falta); **✘** no cubierto; **= ID** mismas entradas que otro caso.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da hoy el código.
- `␣` es un espacio. Los tests actuales se citan sin el paquete: `Clase.metodo`.

---

## 1. Pseudocódigo

### 1.1 `ServicioImagenesImpl`

```
constructor(imagenes, pacs)            -> constructor(imagenes, pacs, reloj del sistema)
constructor(imagenes, pacs, reloj)
    si imagenes es null -> NullPointerException
    si pacs es null     -> NullPointerException
    si reloj es null    -> NullPointerException

crearImagen(datos)
    validar(datos)
    id <- "IMG-" + (imagenes.contar() + 1) con al menos 3 cifras
    sinArchivar <- (id, campos de datos, fecha = ahora(reloj), referencia = null)
    referencia <- pacs.archivar(sinArchivar)
    imagen <- sinArchivar con esa referencia
    imagenes.guardar(imagen)
    devolver imagen

validar(datos)
    d1: si datos es null -> DatosImagenInvalidosException
    obligatorio(idInforme, "informe"); obligatorio(dniPaciente, "paciente")
    obligatorio(idMedico, "médico"); obligatorio(tipoPrueba, "tipo de prueba")
    obligatorio(nombreFichero, "fichero")
    d3: si contenido es null O contenido.length == 0 -> DatosImagenInvalidosException("vacío")
    d4: si el nombre en minúsculas no acaba en .dcm, .png, .jpg ni .jpeg -> DatosImagenInvalidosException("Formato")

obligatorio(valor, campo)
    d2: si valor es null O valor está en blanco -> DatosImagenInvalidosException(campo)
```

### 1.2 `ControladorImagenes` (solo `crearImagen`)

```
crearImagen(datos)
    intentar
        imagen <- servicio.crearImagen(datos)
        devolver (true, "Imagen <id> creada para el informe <idInforme>.")
    si DatosImagenInvalidosException o PacsNoDisponibleException -> (false, mensaje de la excepción)
    si IllegalStateException -> (false, ERROR_INTERNO)
```

### 1.3 Repositorios y PACS

```
ImagenRepositorioEnMemoria.guardar(imagen): añade la imagen a la lista
ImagenRepositorioEnMemoria.contar():        tamaño de la lista
ImagenRepositorioMySql.guardar(imagen)
    si imagen es null -> NullPointerException
    INSERT con los 9 campos; si SQLException -> IllegalStateException
ImagenRepositorioMySql.contar()
    SELECT COUNT(*); d5: si hay fila -> su valor, si no -> 0; si SQLException -> IllegalStateException
SistemaPacsSimulado.archivar(imagen): "pacs://radiodiagnostico/<dniPaciente>/<id>"
```

### 1.4 Cliente

```
ControladorCrearImagenImpl.crearImagen()
    datos <- vista.obtenerDatos()
    d6: si datos es null -> vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS) y terminar
    intentar
        resultado <- cliente.crearImagen(datos)
        d7: si resultado.correcto -> vista.mostrarExito(mensaje); vista.limpiar()
            si no                 -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

ClienteImagenesHttp(urlServidor, http)
    si urlServidor es null -> NullPointerException
    urlImagenes <- URI(urlServidor sin barras finales + "/imagenes")  (IllegalArgumentException si no es URI)
    si http es null -> NullPointerException
ClienteImagenesHttp.crearImagen(datos)
    intentar: POST urlImagenes con los datos en JSON (contenido en Base64); devolver la respuesta como ResultadoCreacionImagen
    si IOException -> ErrorComunicacionException
    si InterruptedException -> volver a marcar la interrupción; ErrorComunicacionException

VentanaCrearImagen.obtenerDatos()
    d8: si no hay fichero seleccionado -> null
    intentar devolver (informe, paciente, médico recortados; tipo elegido; nombre del fichero; bytes del fichero)
    si IOException al leer -> null
VentanaCrearImagen.limpiar(): vacía los campos, tipo = el primero, sin fichero, foco en el informe
VentanaCrearImagen.seleccionarFichero(ruta): guarda la ruta y muestra su nombre
VentanaCrearImagen.alPulsarCrear(accion): al pulsar el botón se ejecuta accion
```

---

## 2. Unidades de prueba

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioImagenesImpl` (**método crítico**) | `crearImagen`, con sus privados `validar` y `obligatorio` | SI |
| servidor | `ServicioImagenesImpl` | constructores | SK |
| servidor | `ControladorImagenes` | `crearImagen` / constructor | CI / CK |
| servidor | `ImagenRepositorioEnMemoria` | `guardar` y `contar` | MI |
| servidor | `ImagenRepositorioMySql` | `guardar` / `contar` / constructor con `DataSource` | YG / YC / YK |
| servidor | `SistemaPacsSimulado` | `archivar` | PS |
| cliente | `ControladorCrearImagenImpl` | `crearImagen` / constructor | CA / CC |
| cliente | `ClienteImagenesHttp` | `crearImagen` / constructores | CH / CU |
| cliente | `VentanaCrearImagen` | `obtenerDatos` / `limpiar` / `seleccionarFichero` / `alPulsarCrear` | VI / VL / VS / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioImagenes`, `ImagenRepositorio`, `SistemaPacs`, `ClienteImagenes`, `ControladorCrearImagen`, `VistaCrearImagen` | Sin código. Su Javadoc es el oráculo. |
| Records `Imagen`, `DatosImagen`, `ResultadoCreacionImagen` y excepciones `DatosImagenInvalidosException`, `PacsNoDisponibleException`, `ErrorComunicacionException` | Solo datos o constructor. Son entradas y salidas de los casos. |
| `RutasImagenes` | Solo se alcanza arrancando Javalin y enviando HTTP: es integración. Ya tiene `RutasImagenesTest` (5 tests). |
| Métodos del CdU19: `listarImagenesDeInforme`, `listarImagenesPaciente`, `consultarImagen`, `imagenesPaciente`, `buscarPorId`, `buscarPorInforme`, `buscarPorPaciente` | No los usa el CdU17. Los prueban `ServicioImagenesConsultaTest`, `ControladorImagenesConsultaTest`, `ImagenRepositorioMySqlTest` y `RutasImagenesConsultaTest`. Los tests del CdU17 sí usan `buscarPorId` para comprobar postcondiciones. |
| `ImagenRepositorioMySql()` sin parámetros y `dataSourceDesdeEntorno` | Dependen de variables de entorno que un test unitario no puede fijar. |
| `VentanaCrearImagen.elegirFichero`, `mostrarExito`, `mostrarError` | Abren un diálogo del sistema o un `Alert` con `showAndWait`, que bloquean hasta que una persona los cierra. La parte con lógica de `elegirFichero` está en `seleccionarFichero`, que sí se prueba. |
| `Servidor` y `AplicacionCliente` | Arranque y conexión de objetos, comunes a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto | Estado del sistema |
|---|---|---|---|
| SI | `datos`: null, o sus campos `idInforme` (I), `dniPaciente` (P), `idMedico` (M), `tipoPrueba` (T), `nombreFichero` (F) y `contenido` (C) | repositorio, PACS y reloj inyectados | **Repositorio** (R): cuántas imágenes hay, o falla. **PACS** (A): archiva, falla o responde mal. Reloj fijo: 18/11/2026 10:00 |
| SK | `imagenes`, `pacs`, `reloj` | — | — |
| CI | `datos` (J) | servicio inyectado | respuesta del servicio (S) |
| MI | `imagen` | lista: vacía o con una imagen (E) | — |
| YG / YC | `imagen` (G) / — | `dataSource` inyectado | respuesta de la base de datos (B / Q) |
| PS | `imagen` | — | — |
| CA | — | vista y cliente inyectados | datos de la vista (V); respuesta del cliente (K) |
| CH / CU | `datos` (Y) / `urlServidor` (U), `http` | URL y `http` inyectados | respuesta del servidor o fallo de red (H) |
| VI | — | texto de informe, paciente y médico (X), tipo elegido (Q), fichero (Z) | contenido del fichero en disco |
| VL / VS / VB | — / ruta / acción | contenido del formulario (O) | — |

Si `datos` es null en SI no existen los demás campos: es un caso aparte (SI-EU-34) y no entra en las combinaciones.

---

## 4. Valores de prueba

Técnicas: **CE** clases de equivalencia; **VL** valores límite; **CJ** conjetura de errores.

**Variante de valores límite: ligera** (el límite y el valor adyacente de la clase vecina). Los únicos límites del CdU17 son longitudes mínimas (0 inválido, 1 válido) y el paso del identificador de 3 a 4 cifras (999 → 1000). Ninguna longitud tiene un máximo definido en el contrato (apartado 11), así que no hay límite superior y la variante pesada solo añadiría el valor 2, que pertenece a la misma clase que 1 sin aportar ningún comportamiento distinto.

### 4.1 SI · `ServicioImagenesImpl.crearImagen`

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idInforme | válida: texto | **I1** `INF-001` | CE |
| idInforme | válida: 1 carácter | **I2** `I` | VL (límite) |
| idInforme | inválida: vacío (longitud 0) | **I3** cadena vacía | CE, VL (adyacente) |
| idInforme | inválida: en blanco | **I4** un espacio | CE, CJ |
| idInforme | inválida: ausente | **I5** null | CE, CJ |
| dniPaciente | válida: DNI | **P1** `12345678Z` | CE |
| dniPaciente | inválida: no es un DNI | **P2** `1` ⚠ PF-4 | CJ |
| dniPaciente | inválida: vacío / en blanco / ausente | **P3** cadena vacía; **P4** un espacio; **P5** null | CE, CJ |
| idMedico | válida | **M1** `MED-001` | CE |
| idMedico | inválida: vacío / en blanco / ausente | **M2** cadena vacía; **M3** un espacio; **M4** null | CE, CJ |
| tipoPrueba | válida | **T1** `Radiografía` | CE |
| tipoPrueba | inválida: vacío / en blanco / ausente | **T2** cadena vacía; **T3** un espacio; **T4** null | CE, CJ |
| nombreFichero | válida: cada formato permitido | **F1** `torax.dcm`; **F2** `torax.png`; **F3** `torax.jpg`; **F4** `torax.jpeg` | CE |
| nombreFichero | válida: extensión en mayúsculas | **F5** `TORAX.PNG` | CE, CJ |
| nombreFichero | inválida: formato no permitido | **F6** `informe.pdf` | CE |
| nombreFichero | inválida: sin extensión | **F7** `torax` | CE, CJ |
| nombreFichero | inválida: solo la extensión, sin nombre | **F8** `.png` ⚠ PF-3 | CJ |
| nombreFichero | inválida: doble extensión | **F9** `torax.png.exe` | CJ |
| nombreFichero | inválida: extensión casi permitida | **F10** `torax.jpe` | CJ |
| nombreFichero | inválida: vacío / en blanco / ausente | **F11** cadena vacía; **F12** un espacio; **F13** null | CE, CJ |
| contenido | válida: varios bytes | **C1** `{1, 2, 3}` | CE |
| contenido | válida: 1 byte | **C2** `{7}` | VL (límite) |
| contenido | inválida: 0 bytes | **C3** vacío | CE, VL (adyacente) |
| contenido | inválida: ausente | **C4** null | CE, CJ |
| contenido | válida: fichero grande | **C5** 3 MiB | CJ |
| repositorio | hay 0 imágenes | **R1** `contar()` = 0 → `IMG-001` | CE |
| repositorio | último id de 3 cifras | **R2** `contar()` = 998 → `IMG-999` | VL (límite) |
| repositorio | primer id de 4 cifras | **R3** `contar()` = 999 → `IMG-1000` | VL (adyacente) |
| repositorio | falla al guardar | **R4** `guardar` lanza `IllegalStateException` | CJ |
| repositorio | falla al contar | **R5** `contar` lanza `IllegalStateException` | CJ |
| PACS | archiva | **A1** devuelve `pacs-test/<id>` | CE |
| PACS | no disponible | **A2** lanza `PacsNoDisponibleException("El PACS no responde.")` | CE |
| PACS | responde sin referencia | **A3** devuelve null ⚠ PF-6 | CJ |
| PACS | fallo no previsto | **A4** lanza `IllegalArgumentException` | CJ |

| Salida | Casos que la producen |
|---|---|
| `OK(id)`: devuelve la imagen y la guarda | SI-EU-01 a 05 |
| `DI(campo)`: `DatosImagenInvalidosException` cuyo mensaje nombra el campo (`informe`, `paciente`, `médico`, `tipo de prueba`, `fichero`, «vacío» para el contenido y «Formato») | SI-EU-06 a 28 y 34 |
| `PACS`: `PacsNoDisponibleException` | SI-EU-31 y 32 |
| `ISE`: `IllegalStateException` al contar o al guardar | SI-EU-29 y 30 |
| `RTE`: la excepción del PACS se propaga | SI-EU-33 |

### 4.2 SK, CK, YK y CC · constructores

Cada parámetro (`imagenes`, `pacs`, `reloj`, `servicio`, `dataSource`, `vista`, `cliente`): válida, un objeto; inválida, null (CE, CJ). Salidas: objeto creado o `NullPointerException`.

### 4.3 CI · `ControladorImagenes.crearImagen`

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| datos | presentes / ausentes | **J1** los de I1 P1 M1 T1 F1 C1; **J2** null | CE, CJ |
| servicio | crea la imagen | **S1** devuelve `IMG-001` del informe `INF-001` | CE |
| servicio | rechaza los datos | **S2** lanza `DatosImagenInvalidosException("El campo informe es obligatorio.")` | CE |
| servicio | PACS caído | **S3** lanza `PacsNoDisponibleException("El PACS no responde.")` | CE |
| servicio | fallo de persistencia | **S4** lanza `IllegalStateException("detalle interno")` | CE |
| servicio | fallo no previsto | **S5** lanza `NullPointerException` | CJ |

### 4.4 MI, YG, YC y PS

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| MI | lista | **E1** vacía; **E2** con `IMG-001` | CE |
| MI | imagen | **N1** `IMG-002`; **N2** null ⚠ PF-7 | CE, CJ |
| YG | imagen | **G1** completa; **G2** sin referencia de PACS; **G3** null | CE, CJ |
| YG | base de datos | **B1** inserta; **B2** `executeUpdate` lanza `SQLException`; **B3** `getConnection` lanza `SQLException` | CE, CJ |
| YC | base de datos | **Q1** fila con 0; **Q2** fila con 998; **Q3** sin filas; **Q4** `SQLException` | CE, VL, CJ |
| PS | imagen | **W1** `IMG-001` del paciente `12345678Z`; **W2** null | CE, CJ |

### 4.5 CA · `ControladorCrearImagenImpl.crearImagen`

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| datos de la vista | presentes / incompletos | **V1** los de I1 P1 M1 T1 F1 C1; **V2** null | CE |
| cliente | crea | **K1** `(true, "Imagen IMG-001 creada.")` | CE |
| cliente | rechaza | **K2** `(false, "Formato no permitido.")` | CE |
| cliente | sin conexión | **K3** lanza `ErrorComunicacionException` | CE |
| cliente | respuesta nula | **K4** null ⚠ PF-8 | CJ |
| cliente | fallo no previsto | **K5** lanza `IllegalArgumentException` | CJ |

### 4.6 CH y CU · `ClienteImagenesHttp`

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| datos | completos / ausentes / contenido vacío | **Y1** I1 P1 M1 T1 F1 C1; **Y2** null; **Y3** Y1 con contenido de 0 bytes | CE, CJ |
| respuesta | creada | **H1** 201, `{"correcto":true,"mensaje":"Imagen IMG-001 creada para el informe INF-001."}` | CE |
| respuesta | rechazo | **H2** 400, `{"correcto":false,"mensaje":"Formato no permitido."}` | CE |
| respuesta | no es JSON | **H3** 500, `Internal server error` | CE, CJ |
| respuesta | cuerpo vacío | **H4** 200, cadena vacía | CJ |
| respuesta | JSON nulo | **H5** 200, `null` ⚠ PF-8 | CJ |
| respuesta | otro JSON | **H6** 200, `{"otro":1}` | CJ |
| respuesta | fallo de red | **H7** `IOException` | CE |
| respuesta | hilo interrumpido | **H8** `InterruptedException` | CE |
| urlServidor | sin barra / con una / con varias | **U1** `http://localhost:7070`; **U2** `http://localhost:7070/`; **U3** `http://localhost:7070///` | CE, CJ |
| urlServidor | ausente / no es URI / sin esquema | **U4** null; **U5** `http://servidor malo`; **U6** `localhost:7070` (⚠ PF-9 al enviar) | CE, CJ |
| http | presente / ausente | un `HttpClient` / null | CE, CJ |

### 4.7 VI, VL, VS y VB · `VentanaCrearImagen`

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| informe, paciente, médico (cada uno) | con texto / vacío / con espacios | **X1** `INF-001`, `12345678Z`, `MED-001`; **X2** cadena vacía; **X3** X1 con un espacio a cada lado | CE, CJ |
| tipo de prueba | primero / último de la lista | **Q1** `Radiografía`; **Q2** `Resonancia magnética` | VL |
| fichero | ninguno | **Z1** sin seleccionar | CE |
| fichero | válido | **Z2** `torax.dcm` con 3 bytes | CE |
| fichero | vacío | **Z3** `vacio.png` con 0 bytes | CE, CJ |
| fichero | no se puede leer | **Z4** seleccionado y borrado antes de crear | CJ |
| formulario (VL) | relleno / vacío | **O1** X1, Q2 y Z2; **O2** todo vacío | CE |

La vista no valida: recorta los textos y lee el fichero. Salidas de VI: `DATOS` (textos recortados, tipo, nombre y bytes del fichero) o `NULO`.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| SI | 5 (I) × 5 (P) × 4 (M) × 4 (T) × 13 (F) × 5 (C) × 5 (R) × 4 (A) = 2.080.000, más `datos` null | 2.080.001 |
| CI | 2 × 5 | 10 |
| MI | 2 × 2 (guardar) + 2 (contar) | 6 |
| YG / YC | 3 × 3 / 4 | 9 / 4 |
| CA | 2 × 5 | 10 |
| CH / CU | 3 × 8 / 6 × 2 | 24 / 12 |
| VI | 3 × 3 × 3 × 2 × 4 | 216 |

---

## 6. Each use

Igual que en el CdU22: **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto válidos, para que un valor inválido no oculte a otro.

### 6.1 SI

- Precondiciones: repositorio y PACS como indican R y A; reloj fijo en 18/11/2026 10:00.
- Postcondiciones: **PC1**, el repositorio contiene la imagen devuelta (una más que antes); **PC2**, el repositorio queda como estaba.
- Oráculo de `OK(id)`: imagen con ese id, los campos de `datos` sin cambios, fecha 18/11/2026 10:00 y referencia `pacs-test/<id>`.
- Base de los casos inválidos: I1 P1 M1 T1 F1 C1 R1 A1.

| Id | Objetivo | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SI-EU-01 | Alta normal | I1 P1 M1 T1 F1 C1 R1 A1 | OK(IMG-001) | PC1 | ✔ `ServicioImagenesImplTest.creaLaImagenYLaGuardaArchivadaEnPacs` |
| SI-EU-02 | Informe de 1 carácter, PNG, 1 byte, último id de 3 cifras | I2 P1 M1 T1 F2 C2 R2 A1 | OK(IMG-999) | PC1 | ✘ |
| SI-EU-03 | JPG, fichero grande, primer id de 4 cifras | I1 P1 M1 T1 F3 C5 R3 A1 | OK(IMG-1000) | PC1 | ✘ |
| SI-EU-04 | JPEG | I2 P1 M1 T1 F4 C1 R1 A1 | OK(IMG-001) | PC1 | ✘ |
| SI-EU-05 | Extensión en mayúsculas | I1 P1 M1 T1 F5 C2 R2 A1 | OK(IMG-999) | PC1 | ✘ |
| SI-EU-06 | Informe vacío | I3 + base | DI(informe) | PC2 | ✘ |
| SI-EU-07 | Informe en blanco | I4 + base | DI(informe) | PC2 | ◐ `ServicioImagenesImplTest.sinInformeLanzaDatosInvalidos` (falta PC2) |
| SI-EU-08 | Informe null | I5 + base | DI(informe) | PC2 | ✘ |
| SI-EU-09 | El paciente no es un DNI | P2 + base | DI(paciente) ⚠ PF-4 | PC2 | ✘ |
| SI-EU-10 | Paciente vacío | P3 + base | DI(paciente) | PC2 | ✘ |
| SI-EU-11 | Paciente en blanco | P4 + base | DI(paciente) | PC2 | ✘ |
| SI-EU-12 | Paciente null | P5 + base | DI(paciente) | PC2 | ✘ |
| SI-EU-13 | Médico vacío | M2 + base | DI(médico) | PC2 | ✘ |
| SI-EU-14 | Médico en blanco | M3 + base | DI(médico) | PC2 | ✘ |
| SI-EU-15 | Médico null | M4 + base | DI(médico) | PC2 | ✘ |
| SI-EU-16 | Tipo vacío | T2 + base | DI(tipo de prueba) | PC2 | ✘ |
| SI-EU-17 | Tipo en blanco | T3 + base | DI(tipo de prueba) | PC2 | ✘ |
| SI-EU-18 | Tipo null | T4 + base | DI(tipo de prueba) | PC2 | ✘ |
| SI-EU-19 | PDF | F6 + base | DI(formato) | PC2 | ◐ `ServicioImagenesImplTest.formatoNoPermitidoLanzaDatosInvalidos` (falta PC2) |
| SI-EU-20 | Sin extensión | F7 + base | DI(formato) | PC2 | ✘ |
| SI-EU-21 | Solo la extensión | F8 + base | DI(formato) ⚠ PF-3 | PC2 | ✘ |
| SI-EU-22 | Doble extensión | F9 + base | DI(formato) | PC2 | ✘ |
| SI-EU-23 | Extensión casi permitida | F10 + base | DI(formato) | PC2 | ✘ |
| SI-EU-24 | Nombre de fichero vacío | F11 + base | DI(fichero) | PC2 | ✘ |
| SI-EU-25 | Nombre de fichero en blanco | F12 + base | DI(fichero) | PC2 | ✘ |
| SI-EU-26 | Nombre de fichero null | F13 + base | DI(fichero) | PC2 | ✘ |
| SI-EU-27 | Contenido de 0 bytes | C3 + base | DI(contenido) | PC2 | ◐ `ServicioImagenesImplTest.ficheroVacioLanzaDatosInvalidos` (falta PC2) |
| SI-EU-28 | Contenido null | C4 + base | DI(contenido) | PC2 | ✘ |
| SI-EU-29 | El repositorio falla al guardar | R4 + base | ISE | PC2 | ✘ |
| SI-EU-30 | El repositorio falla al contar | R5 + base | ISE | PC2 | ✘ |
| SI-EU-31 | PACS no disponible | A2 + base | PACS | PC2 | ✔ `ServicioImagenesImplTest.siElPacsFallaNoSeGuardaNada` |
| SI-EU-32 | El PACS no devuelve referencia | A3 + base | PACS ⚠ PF-6 | PC2 | ✘ |
| SI-EU-33 | El PACS lanza otra excepción | A4 + base | RTE | PC2 | ✘ |
| SI-EU-34 | Datos null | `datos` null | DI | PC2 | ✔ `ServicioImagenesImplTest.sinDatosLanzaDatosInvalidos` |

`ServicioImagenesImplTest.asignaIdentificadoresConsecutivos` (IMG-002) no coincide con ningún caso: queda como prueba adicional.

### 6.2 VI

Precondición: ventana recién creada, con los campos según los códigos (orden: informe, paciente, médico, tipo, fichero).

| Id | Entradas | Resultado esperado | Test actual |
|---|---|---|---|
| VI-EU-01 | X1 X1 X1 Q1 Z2 | DATOS | ✔ `VentanaCrearImagenTest.obtenerDatosLeeLosCamposYElFichero` |
| VI-EU-02 | X2 X2 X2 Q2 Z3 | DATOS (textos vacíos, contenido de 0 bytes) | ✘ |
| VI-EU-03 | X3 X3 X3 Q1 Z1 | NULO | ◐ `VentanaCrearImagenTest.sinFicheroDevuelveNulo` (solo rellena el informe) |
| VI-EU-04 | X1 X2 X3 Q2 Z4 | NULO | ✘ |

### 6.3 Unidades con una sola variable

| Id | Entradas | Resultado esperado | Test actual |
|---|---|---|---|
| SK-EU-01 | repositorio, PACS y reloj presentes | objeto creado | ✔ `ServicioImagenesImplTest` (todos) |
| SK-EU-02 / 03 / 04 | repositorio / PACS / reloj null | `NullPointerException` | ✘ |
| CK-EU-01 / 02 | servicio presente / null | objeto / `NullPointerException` | ✔ / ✘ |
| YK-EU-01 / 02 | `DataSource` presente / null | objeto / `NullPointerException` | ✔ `ImagenRepositorioMySqlTest.guardarInsertaTodosLosCampos` / ✔ `.dataSourceNuloLanzaExcepcion` |
| YC-EU-01 | Q1 | 0 | ✘ |
| YC-EU-02 | Q2 | 998 | ◐ `ImagenRepositorioMySqlTest.contarDevuelveElNumeroDeImagenes` (otro valor) |
| YC-EU-03 | Q3 | 0 | ✔ `ImagenRepositorioMySqlTest.contarSinFilasDevuelveCero` |
| YC-EU-04 | Q4 | `IllegalStateException` | ✔ `ImagenRepositorioMySqlTest.errorAlContarLanzaIllegalState` |
| PS-EU-01 | W1 | `pacs://radiodiagnostico/12345678Z/IMG-001` | ✘ |
| PS-EU-02 | W2 | `NullPointerException` | ✘ |
| VL-EU-01 | O1, después `limpiar()` | campos vacíos, tipo Q1, sin fichero, `obtenerDatos()` null | ✔ `VentanaCrearImagenTest.limpiarVaciaElFormularioYElFichero` |
| VL-EU-02 | O2, después `limpiar()` | igual que VL-EU-01 | ✘ |
| VS-EU-01 | ruta de `torax.dcm` | la etiqueta muestra `torax.dcm` | ✘ |
| VB-EU-01 | acción; se pulsa el botón | la acción se ejecuta | ✔ `VentanaCrearImagenTest.pulsarElBotonEjecutaLaAccionDelControlador` |

### 6.4 Unidades con dos variables

Con dos variables pairwise coincide con el producto cartesiano (apartado 7.3). Subconjunto que cumple each use:

| Unidad | Casos | Número |
|---|---|---|
| CI | CI-PW-01, 03, 05, 07 y 09 | 5 |
| MI | MI-PW-01 a 04 | 4 |
| YG | YG-PW-01, 05 y 09 | 3 |
| CA | CA-PW-01, 03, 04, 05 y 07 | 5 |
| CC | CC-PW-01 a 03 | 3 |
| CH | CH-PW-01 a 08 (Y1) más CH-PW-09 y 17 | 10 |
| CU | CU-PW-01 a 06 | 6 |

---

## 7. Pairwise

### 7.1 SI

**Construcción.** Algoritmo de crecimiento por parámetros (**IPO**, *In-Parameter-Order*), como en el CdU22:

1. Se ordenan las variables: F (13 valores), I (5), P (5), C (5), R (5), M (4), T (4) y A (4).
2. Se parte del producto F × I: 65 casos, el mínimo posible.
3. Crecimiento horizontal: se añade la variable siguiente eligiendo en cada caso el valor que cubre más pares nuevos.
4. Crecimiento vertical: los pares que quedan sin cubrir van a casos nuevos.

Un programa auxiliar, que no forma parte del proyecto, ha construido la tabla y ha comprobado los **854 pares**: no falta ninguno. Salen **73 casos**. El modelo PICT está en `CdU17-SI.pict.txt` y la tabla, como semilla, en `CdU17-SI.semilla.txt`.

- **Oráculo con varios datos inválidos:** `DI(a, b)` es `DatosImagenInvalidosException` cuyo mensaje nombra **alguno** de esos campos, porque el contrato no fija el orden de validación.
- **Postcondiciones:** PC1 si el resultado es OK; PC2 en el resto.
- **⚠** el resultado correcto no coincide con lo que hace hoy el código (SI-PW-37, SI-PW-69).
- **Test actual:** ninguno cubre estos casos.

| Id | I | P | M | T | F | C | R | A | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|
| SI-PW-01 | I1 | P1 | M1 | T1 | F1 | C1 | R1 | A1 | OK(IMG-001) | ✘ |
| SI-PW-02 | I2 | P2 | M2 | T2 | F1 | C2 | R2 | A2 | DI(paciente, médico, tipo de prueba) | ✘ |
| SI-PW-03 | I3 | P3 | M3 | T3 | F1 | C3 | R3 | A3 | DI(informe, paciente, médico, tipo de prueba, contenido) | ✘ |
| SI-PW-04 | I4 | P4 | M4 | T4 | F1 | C4 | R4 | A4 | DI(informe, paciente, médico, tipo de prueba, contenido) | ✘ |
| SI-PW-05 | I5 | P5 | M1 | T2 | F1 | C5 | R5 | A3 | DI(informe, paciente, tipo de prueba) | ✘ |
| SI-PW-06 | I1 | P2 | M2 | T1 | F2 | C3 | R4 | A3 | DI(paciente, médico, contenido) | ✘ |
| SI-PW-07 | I2 | P1 | M3 | T2 | F2 | C4 | R3 | A1 | DI(médico, tipo de prueba, contenido) | ✘ |
| SI-PW-08 | I3 | P4 | M4 | T3 | F2 | C1 | R2 | A2 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-09 | I4 | P3 | M1 | T4 | F2 | C2 | R1 | A2 | DI(informe, paciente, tipo de prueba) | ✘ |
| SI-PW-10 | I5 | P5 | M2 | T4 | F2 | C1 | R3 | A4 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-11 | I1 | P3 | M3 | T1 | F3 | C4 | R2 | A4 | DI(paciente, médico, contenido) | ✘ |
| SI-PW-12 | I2 | P4 | M4 | T2 | F3 | C3 | R1 | A3 | DI(paciente, médico, tipo de prueba, contenido) | ✘ |
| SI-PW-13 | I3 | P1 | M1 | T3 | F3 | C2 | R4 | A1 | DI(informe, tipo de prueba) | ✘ |
| SI-PW-14 | I4 | P2 | M3 | T4 | F3 | C1 | R5 | A1 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-15 | I5 | P5 | M3 | T3 | F3 | C2 | R1 | A2 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-16 | I1 | P4 | M4 | T1 | F4 | C2 | R3 | A2 | DI(paciente, médico) | ✘ |
| SI-PW-17 | I2 | P3 | M1 | T2 | F4 | C1 | R4 | A4 | DI(paciente, tipo de prueba) | ✘ |
| SI-PW-18 | I3 | P2 | M2 | T3 | F4 | C4 | R1 | A4 | DI(informe, paciente, médico, tipo de prueba, contenido) | ✘ |
| SI-PW-19 | I4 | P1 | M1 | T4 | F4 | C3 | R2 | A3 | DI(informe, tipo de prueba, contenido) | ✘ |
| SI-PW-20 | I5 | P5 | M4 | T1 | F4 | C3 | R5 | A1 | DI(informe, paciente, médico, contenido) | ✘ |
| SI-PW-21 | I1 | P5 | M1 | T3 | F5 | C4 | R5 | A2 | DI(paciente, tipo de prueba, contenido) | ✘ |
| SI-PW-22 | I2 | P2 | M4 | T1 | F5 | C5 | R3 | A1 | DI(paciente, médico) | ✘ |
| SI-PW-23 | I3 | P3 | M2 | T4 | F5 | C5 | R1 | A1 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-24 | I4 | P4 | M3 | T2 | F5 | C5 | R4 | A4 | DI(informe, paciente, médico, tipo de prueba) | ✘ |
| SI-PW-25 | I5 | P1 | M2 | T3 | F5 | C5 | R2 | A2 | DI(informe, médico, tipo de prueba) | ✘ |
| SI-PW-26 | I1 | P1 | M2 | T2 | F6 | C5 | R5 | A4 | DI(médico, tipo de prueba, formato) | ✘ |
| SI-PW-27 | I2 | P5 | M3 | T3 | F6 | C2 | R2 | A3 | DI(paciente, médico, tipo de prueba, formato) | ✘ |
| SI-PW-28 | I3 | P3 | M4 | T1 | F6 | C3 | R5 | A2 | DI(informe, paciente, médico, contenido, formato) | ✘ |
| SI-PW-29 | I4 | P4 | M1 | T1 | F6 | C4 | R3 | A1 | DI(informe, paciente, contenido, formato) | ✘ |
| SI-PW-30 | I5 | P2 | M1 | T4 | F6 | C1 | R4 | A2 | DI(informe, paciente, tipo de prueba, formato) | ✘ |
| SI-PW-31 | I1 | P1 | M4 | T4 | F7 | C1 | R1 | A3 | DI(médico, tipo de prueba, formato) | ✘ |
| SI-PW-32 | I2 | P2 | M1 | T4 | F7 | C2 | R5 | A4 | DI(paciente, tipo de prueba, formato) | ✘ |
| SI-PW-33 | I3 | P5 | M2 | T2 | F7 | C3 | R4 | A1 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-34 | I4 | P4 | M2 | T3 | F7 | C4 | R2 | A2 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-35 | I5 | P3 | M3 | T1 | F7 | C5 | R3 | A3 | DI(informe, paciente, médico, formato) | ✘ |
| SI-PW-36 | I1 | P1 | M4 | T4 | F8 | C1 | R1 | A4 | DI(médico, tipo de prueba, formato) | ✘ |
| SI-PW-37 | I2 | P2 | M1 | T1 | F8 | C2 | R2 | A1 | DI(paciente, formato) ⚠ | ✘ |
| SI-PW-38 | I3 | P3 | M2 | T2 | F8 | C3 | R3 | A2 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-39 | I4 | P5 | M3 | T3 | F8 | C4 | R4 | A3 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-40 | I5 | P4 | M4 | T4 | F8 | C5 | R5 | A4 | DI(informe, paciente, médico, tipo de prueba, formato) | ✘ |
| SI-PW-41 | I1 | P1 | M1 | T1 | F9 | C1 | R1 | A1 | DI(formato) | ✘ |
| SI-PW-42 | I2 | P2 | M2 | T2 | F9 | C2 | R2 | A2 | DI(paciente, médico, tipo de prueba, formato) | ✘ |
| SI-PW-43 | I3 | P3 | M3 | T3 | F9 | C3 | R3 | A4 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-44 | I4 | P4 | M4 | T4 | F9 | C4 | R4 | A3 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-45 | I5 | P5 | M1 | T1 | F9 | C5 | R5 | A1 | DI(informe, paciente, formato) | ✘ |
| SI-PW-46 | I1 | P1 | M2 | T2 | F10 | C1 | R1 | A2 | DI(médico, tipo de prueba, formato) | ✘ |
| SI-PW-47 | I2 | P2 | M3 | T3 | F10 | C2 | R2 | A3 | DI(paciente, médico, tipo de prueba, formato) | ✘ |
| SI-PW-48 | I3 | P3 | M4 | T4 | F10 | C3 | R3 | A4 | DI(informe, paciente, médico, tipo de prueba, contenido, formato) | ✘ |
| SI-PW-49 | I4 | P4 | M1 | T1 | F10 | C4 | R4 | A1 | DI(informe, paciente, contenido, formato) | ✘ |
| SI-PW-50 | I5 | P5 | M2 | T2 | F10 | C5 | R5 | A2 | DI(informe, paciente, médico, tipo de prueba, formato) | ✘ |
| SI-PW-51 | I1 | P1 | M3 | T3 | F11 | C1 | R1 | A3 | DI(médico, tipo de prueba, fichero) | ✘ |
| SI-PW-52 | I2 | P2 | M4 | T4 | F11 | C2 | R2 | A4 | DI(paciente, médico, tipo de prueba, fichero) | ✘ |
| SI-PW-53 | I3 | P3 | M1 | T1 | F11 | C3 | R3 | A1 | DI(informe, paciente, fichero, contenido) | ✘ |
| SI-PW-54 | I4 | P4 | M2 | T2 | F11 | C4 | R4 | A2 | DI(informe, paciente, médico, tipo de prueba, fichero, contenido) | ✘ |
| SI-PW-55 | I5 | P5 | M3 | T3 | F11 | C5 | R5 | A3 | DI(informe, paciente, médico, tipo de prueba, fichero) | ✘ |
| SI-PW-56 | I1 | P1 | M4 | T4 | F12 | C1 | R1 | A4 | DI(médico, tipo de prueba, fichero) | ✘ |
| SI-PW-57 | I2 | P2 | M1 | T1 | F12 | C2 | R2 | A1 | DI(paciente, fichero) | ✘ |
| SI-PW-58 | I3 | P3 | M2 | T2 | F12 | C3 | R3 | A2 | DI(informe, paciente, médico, tipo de prueba, fichero, contenido) | ✘ |
| SI-PW-59 | I4 | P4 | M3 | T3 | F12 | C4 | R4 | A3 | DI(informe, paciente, médico, tipo de prueba, fichero, contenido) | ✘ |
| SI-PW-60 | I5 | P5 | M4 | T4 | F12 | C5 | R5 | A4 | DI(informe, paciente, médico, tipo de prueba, fichero) | ✘ |
| SI-PW-61 | I1 | P1 | M1 | T1 | F13 | C1 | R1 | A1 | DI(fichero) | ✘ |
| SI-PW-62 | I2 | P2 | M2 | T2 | F13 | C2 | R2 | A2 | DI(paciente, médico, tipo de prueba, fichero) | ✘ |
| SI-PW-63 | I3 | P3 | M3 | T3 | F13 | C3 | R3 | A3 | DI(informe, paciente, médico, tipo de prueba, fichero, contenido) | ✘ |
| SI-PW-64 | I4 | P4 | M4 | T4 | F13 | C4 | R4 | A4 | DI(informe, paciente, médico, tipo de prueba, fichero, contenido) | ✘ |
| SI-PW-65 | I5 | P5 | M1 | T1 | F13 | C5 | R5 | A1 | DI(informe, paciente, fichero) | ✘ |
| SI-PW-66 | I1 | P1 | M2 | T2 | F2 | C5 | R5 | A2 | DI(médico, tipo de prueba) | ✘ |
| SI-PW-67 | I1 | P1 | M2 | T3 | F3 | C5 | R3 | A3 | DI(médico, tipo de prueba) | ✘ |
| SI-PW-68 | I1 | P1 | M3 | T4 | F4 | C5 | R3 | A4 | DI(médico, tipo de prueba) | ✘ |
| SI-PW-69 | I1 | P1 | M1 | T1 | F5 | C1 | R4 | A3 | PACS ⚠ | ✘ |
| SI-PW-70 | I1 | P1 | M2 | T2 | F5 | C2 | R5 | A2 | DI(médico, tipo de prueba) | ✘ |
| SI-PW-71 | I1 | P1 | M3 | T3 | F5 | C3 | R1 | A3 | DI(médico, tipo de prueba, contenido) | ✘ |
| SI-PW-72 | I5 | P1 | M4 | T4 | F1 | C4 | R2 | A4 | DI(informe, médico, tipo de prueba, contenido) | ✘ |
| SI-PW-73 | I1 | P1 | M1 | T1 | F6 | C1 | R1 | A1 | DI(formato) | ✘ |

### 7.2 VI

Mismo algoritmo, partiendo de Z × informe (4 × 3 = 12 casos, el mínimo posible). Los **89 pares** quedan cubiertos con **12 casos**. Modelo: `CdU17-VI.pict.txt`; semilla: `CdU17-VI.semilla.txt`.

| Id | informe | paciente | médico | tipo | fichero | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|
| VI-PW-01 | X1 | X1 | X1 | Q1 | Z1 | NULO | = VI-EU-03 |
| VI-PW-02 | X2 | X2 | X2 | Q2 | Z1 | NULO | ✘ |
| VI-PW-03 | X3 | X3 | X3 | Q1 | Z1 | NULO | ✘ |
| VI-PW-04 | X1 | X2 | X3 | Q2 | Z2 | DATOS | ✘ |
| VI-PW-05 | X2 | X1 | X2 | Q1 | Z2 | DATOS | ✘ |
| VI-PW-06 | X3 | X3 | X1 | Q2 | Z2 | DATOS | ✘ |
| VI-PW-07 | X1 | X3 | X2 | Q1 | Z3 | DATOS | ✘ |
| VI-PW-08 | X2 | X2 | X1 | Q2 | Z3 | DATOS | ✘ |
| VI-PW-09 | X3 | X1 | X3 | Q2 | Z3 | DATOS | ✘ |
| VI-PW-10 | X1 | X1 | X1 | Q2 | Z4 | NULO | ✘ |
| VI-PW-11 | X2 | X3 | X3 | Q1 | Z4 | NULO | ✘ |
| VI-PW-12 | X3 | X2 | X2 | Q1 | Z4 | NULO | ✘ |

### 7.3 Unidades con dos variables (producto cartesiano)

**CI** · `ControladorImagenes.crearImagen`. Postcondición: el servicio se llama una vez con los datos recibidos.

| Id | J | S | Resultado esperado | Test actual |
|---|---|---|---|---|
| CI-PW-01 | J1 | S1 | `(true, "Imagen IMG-001 creada para el informe INF-001.")` | ✔ `ControladorImagenesTest.creacionCorrectaDevuelveResultadoCorrecto` |
| CI-PW-02 | J1 | S2 | `(false, "El campo informe es obligatorio.")` | ◐ `ControladorImagenesTest.datosInvalidosDevuelvenErrorConMensaje` (otro campo) |
| CI-PW-03 | J1 | S3 | `(false, "El PACS no responde.")` | ✔ `ControladorImagenesTest.pacsCaidoDevuelveErrorConMensaje` |
| CI-PW-04 | J1 | S4 | `(false, ERROR_INTERNO)`, sin el detalle interno | ✘ |
| CI-PW-05 | J1 | S5 | `NullPointerException` propagada | ✘ |
| CI-PW-06 a 10 | J2 | S1 a S5 | los mismos que CI-PW-01 a 05 (el controlador no mira los datos) | ✘ |

**MI** · `ImagenRepositorioEnMemoria`

| Id | E | Operación | Resultado esperado | Test actual |
|---|---|---|---|---|
| MI-PW-01 | E1 | `contar()` | 0 | ✘ |
| MI-PW-02 | E2 | `contar()` | 1 | ✘ |
| MI-PW-03 | E1 | `guardar(N1)` | `contar()` = 1 y `buscarPorId("IMG-002")` la devuelve | ✘ |
| MI-PW-04 | E2 | `guardar(N1)` | `contar()` = 2 | ✘ |
| MI-PW-05 | E1 | `guardar(N2)` | `NullPointerException`, `contar()` sigue en 0 ⚠ PF-7 | ✘ |
| MI-PW-06 | E2 | `guardar(N2)` | `NullPointerException`, `contar()` sigue en 1 ⚠ PF-7 | ✘ |

**YG** · `ImagenRepositorioMySql.guardar` (JDBC simulado con Mockito)

| Id | G | B | Resultado esperado | Test actual |
|---|---|---|---|---|
| YG-PW-01 | G1 | B1 | `INSERT` con los 9 parámetros | ✔ `ImagenRepositorioMySqlTest.guardarInsertaTodosLosCampos` |
| YG-PW-02 | G1 | B2 | `IllegalStateException` con la `SQLException` como causa | ✔ `ImagenRepositorioMySqlTest.errorAlGuardarLanzaIllegalState` |
| YG-PW-03 | G1 | B3 | `IllegalStateException` | ✘ |
| YG-PW-04 | G2 | B1 | `INSERT` con la referencia null | ✘ |
| YG-PW-05 | G2 | B2 | `IllegalStateException` | ✘ |
| YG-PW-06 | G2 | B3 | `IllegalStateException` | ✘ |
| YG-PW-07 | G3 | B1 | `NullPointerException`, sin pedir conexión | ✔ `ImagenRepositorioMySqlTest.guardarNuloLanzaExcepcion` |
| YG-PW-08 | G3 | B2 | `NullPointerException` | = YG-PW-07 |
| YG-PW-09 | G3 | B3 | `NullPointerException` | = YG-PW-07 |

**CA** · `ControladorCrearImagenImpl.crearImagen` (vista y cliente falsos)

| Id | V | K | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-PW-01 | V1 | K1 | `mostrarExito("Imagen IMG-001 creada.")` y `limpiar()` | ✔ `ControladorCrearImagenImplTest.creacionCorrectaMuestraExitoYLimpiaElFormulario` |
| CA-PW-02 | V1 | K2 | `mostrarError("Formato no permitido.")`, sin limpiar | ✔ `ControladorCrearImagenImplTest.creacionRechazadaMuestraElMensajeDelServidor` |
| CA-PW-03 | V1 | K3 | `mostrarError(MENSAJE_SIN_CONEXION)` | ✔ `ControladorCrearImagenImplTest.sinConexionMuestraError` |
| CA-PW-04 | V1 | K4 | `mostrarError(...)`, sin excepción ⚠ PF-8 | ✘ |
| CA-PW-05 | V1 | K5 | `IllegalArgumentException` propagada | ✘ |
| CA-PW-06 a 10 | V2 | K1 a K5 | `mostrarError(MENSAJE_DATOS_INCOMPLETOS)`, el cliente no se llama | CA-PW-07 ✔ `ControladorCrearImagenImplTest.sinDatosNoLlamaAlServidor`; resto = CA-PW-07 |

**CC** · constructor de `ControladorCrearImagenImpl`: CC-PW-01 vista null; CC-PW-02 cliente null; CC-PW-03 ambos null → `NullPointerException` (✘).

**CH** · `ClienteImagenesHttp.crearImagen` (con un `HttpClient` falso, como `HttpClientFalso` del CdU22). Oráculos: `CREADA`, `RECHAZO`, `EC` (`ErrorComunicacionException`). En H8 se comprueba además que el hilo queda marcado como interrumpido.

| Id | Y | H | Resultado esperado | Test actual |
|---|---|---|---|---|
| CH-PW-01 | Y1 | H1 | CREADA; se envía `POST /imagenes` con el contenido en Base64 (`AQID`) | ✔ `ClienteImagenesHttpTest.enviaLaImagenEnJsonConElContenidoEnBase64` |
| CH-PW-02 | Y1 | H2 | RECHAZO | ✔ `ClienteImagenesHttpTest.devuelveElRechazoDelServidor` |
| CH-PW-03 | Y1 | H3 | EC | ✔ `ClienteImagenesHttpTest.respuestaQueNoEsUnResultadoEsErrorDeComunicacion` |
| CH-PW-04 | Y1 | H4 | EC | ✘ |
| CH-PW-05 | Y1 | H5 | EC ⚠ PF-8 | ✘ |
| CH-PW-06 | Y1 | H6 | EC | ✘ |
| CH-PW-07 | Y1 | H7 | EC | ✔ `ClienteImagenesHttpTest.servidorParadoEsErrorDeComunicacion` |
| CH-PW-08 | Y1 | H8 | EC e hilo interrumpido | ✘ |
| CH-PW-09 a 16 | Y2 | H1 a H8 | los mismos que CH-PW-01 a 08; se envía `null` como cuerpo | ✘ |
| CH-PW-17 a 24 | Y3 | H1 a H8 | los mismos que CH-PW-01 a 08; se envía `"contenido":""` | ✘ |

**CU** · constructor de `ClienteImagenesHttp`

| Id | U | http | Resultado esperado | Test actual |
|---|---|---|---|---|
| CU-PW-01 / 02 / 03 | U1 / U2 / U3 | presente | objeto que envía a `http://localhost:7070/imagenes` | ✘ |
| CU-PW-04 | U4 | presente | `NullPointerException` | ✘ |
| CU-PW-05 | U5 | presente | `IllegalArgumentException` | ✘ |
| CU-PW-06 | U6 | presente | objeto creado (falla al enviar: CU-PF-01) | ✘ |
| CU-PW-07 a 10 | U1, U2, U3, U6 | null | `NullPointerException` | ✘ |
| CU-PW-11 | U4 | null | `NullPointerException` | ✘ |
| CU-PW-12 | U5 | null | `IllegalArgumentException` (la URL se comprueba antes) | ✘ |
| CU-PF-01 | U6 | presente, y se envía Y1 | EC ⚠ PF-9 | ✘ |

---

## 8. Cobertura de decisiones

| Decisión | Verdadera | Falsa |
|---|---|---|
| d1 `datos == null` (SI) | SI-EU-34 | SI-EU-01 |
| d2 `obligatorio` (SI, en cada uno de los 5 campos) | SI-EU-06, 10, 13, 16, 24 | SI-EU-01 |
| d3 contenido nulo o vacío (SI) | SI-EU-27 | SI-EU-01 |
| d4 formato no permitido (SI) | SI-EU-19 | SI-EU-01 |
| d5 `contar` con fila (YC) | YC-EU-02 | YC-EU-03 |
| d6 `datos == null` (CA) | CA-PW-07 | CA-PW-01 |
| d7 `resultado.correcto()` (CA) | CA-PW-01 | CA-PW-02 |
| d8 sin fichero (VI) | VI-EU-03 | VI-EU-01 |
| Ramas `catch` de CI y CA | CI-PW-02, 03 y 04; CA-PW-03 | CI-PW-01; CA-PW-01 |

## 9. MC/DC

**d2 `valor == null || valor.isBlank()`** (se aplica igual a los cinco campos; se muestra con el informe)

| Id | A: `null` | B: en blanco | Decisión | Caso |
|---|---|---|---|---|
| SI-MC-01 | V | — | V | = SI-EU-08 |
| SI-MC-02 | F | V | V | = SI-EU-07 |
| SI-MC-03 | F | F | F | = SI-EU-01 |

A cambia la decisión entre MC-01 y MC-03; B, entre MC-02 y MC-03.

**d3 `contenido == null || contenido.length == 0`**

| Id | A: `null` | B: longitud 0 | Decisión | Caso |
|---|---|---|---|---|
| SI-MC-04 | V | — | V | = SI-EU-28 |
| SI-MC-05 | F | V | V | = SI-EU-27 |
| SI-MC-06 | F | F | F | = SI-EU-01 |

---

## 10. Anexo A · Posibles fallos

| Id | Unidad | Descripción | Casos | Estado |
|---|---|---|---|---|
| PF-3 | SI | Se acepta un fichero llamado solo `.png`, sin nombre. | SI-EU-21 y los PW con F8 | ✔ Corregido |
| PF-4 | SI | No se valida el formato del DNI del paciente, a diferencia del CdU22. | SI-EU-09 y los PW con P2 | ✔ Corregido |
| PF-5 | SI | El id sale de `contar() + 1`: dos altas a la vez pueden generar el mismo id (y en MySQL la segunda fallaría por clave duplicada). | Duda 3 (no se puede provocar en una prueba unitaria) | ⏸ Pendiente del equipo |
| PF-6 | SI | Si el PACS devuelve null, la imagen se guarda sin referencia en vez de tratarse como PACS no disponible. | SI-EU-32 y los PW con A3 | ✔ Corregido |
| PF-7 | MI | `guardar(null)` añade un null a la lista y rompe después las búsquedas. | MI-PW-05 y 06 | ✔ Corregido |
| PF-8 | CA, CH | Si el servidor responde `null`, `crearImagen` devuelve null y el controlador del cliente lanza `NullPointerException`. Es el PF-5 del CdU22. | CA-PW-04, CH-PW-05, 13 y 21 | ✔ Corregido |
| PF-9 | CU | Con una URL sin esquema, el envío lanza `IllegalArgumentException`, que no se convierte en `ErrorComunicacionException`. Es el PF-7 del CdU22. | CU-PF-01 | ✔ Corregido |

## 11. Dudas sobre el comportamiento esperado

1. ¿Hay que validar el **formato del DNI** al crear una imagen, como en el alta de paciente (PF-4)?
2. ¿Hay **tamaño máximo** de imagen? El servidor admite peticiones de hasta 30 MB (`Servidor.TAMANO_MAXIMO_PETICION`), pero el servicio no comprueba nada.
3. ¿Cómo se generan los **identificadores** sin repetirse (PF-5)? Opciones: secuencia de la base de datos o UUID.
4. ¿Debe comprobarse que **el informe y el paciente existen** antes de crear la imagen? La issue #30 lo pedía, pero el CdU16 se integró después.
5. ¿Se deben **recortar los espacios** de los identificadores en el servidor? Hoy los recorta la ventana, pero otro cliente podría no hacerlo.
6. ¿Es aceptable un nombre de fichero con **doble extensión** que termina en un formato permitido (`torax.exe.png`)?

---

## 12. Anexo C · Resultados de la ejecución

**Fase 2 (tests sin corregir el código):** fallaban exactamente los 12 casos marcados con ⚠ (PF-3, PF-4, PF-6, PF-7, PF-8 y PF-9); el resto pasaba.

**Fase 3 (correcciones):** el equipo decidió corregir todos los fallos con caso de prueba.

| Id | Corrección |
|---|---|
| PF-3 | `ServicioImagenesImpl`: el nombre del fichero debe tener algo delante de la extensión. |
| PF-4 | `ServicioImagenesImpl`: se valida el DNI (8 dígitos y letra de control), igual que en el CdU22. |
| PF-6 | `ServicioImagenesImpl`: una referencia nula o vacía del PACS se trata como `PacsNoDisponibleException` y no se guarda nada. |
| PF-7 | `ImagenRepositorioEnMemoria.guardar(null)` lanza `NullPointerException`. |
| PF-8 | `ClienteImagenesHttp`: la respuesta `null` es `ErrorComunicacionException`; `ControladorCrearImagenImpl` muestra el error de conexión si recibe null. |
| PF-9 | `ClienteImagenesHttp`: una URL no válida al enviar es `ErrorComunicacionException` y no se envía nada. |

PF-5 (identificadores repetidos con altas simultáneas) no se puede provocar en una prueba unitaria: queda pendiente del equipo (duda 3).

Al validar el DNI (PF-4) se cambiaron los datos de prueba `FICTICIO-001` por `12345678Z` (y `FICTICIO-002` por `00000000T`) en los tests que crean imágenes: `ServicioImagenesImplTest`, `ControladorImagenesTest`, `RutasImagenesTest` y, del CdU19, `ServicioImagenesConsultaTest`, `ControladorImagenesConsultaTest` y `RutasImagenesConsultaTest`.

**Casos ejecutados por clase**

| Módulo | Clase | Casos |
|---|---|---|
| servidor | `ServicioImagenesImplCdU17Test` | 107 |
| servidor | `ImagenRepositorioEnMemoriaCdU17Test` | 6 |
| servidor | `ImagenRepositorioMySqlCdU17Test` | 8 |
| servidor | `SistemaPacsSimuladoCdU17Test` | 2 |
| servidor | `ControladorImagenesCdU17Test` | 9 |
| cliente | `ControladorCrearImagenImplCdU17Test` | 9 |
| cliente | `ClienteImagenesHttpCdU17Test` | 33 |
| cliente | `VentanaCrearImagenCdU17Test` | 17 |
| | **Total** | **191** |

**Resultado:** `mvn verify` → BUILD SUCCESS en servidor y cliente (0.13.5-SNAPSHOT), 0 fallos y 0 errores.
