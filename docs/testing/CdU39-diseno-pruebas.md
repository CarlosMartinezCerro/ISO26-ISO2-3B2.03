# CdU39 · Guardar informe local: diseño de las pruebas

Requisito: RF-11, los médicos pueden crear informes. El CdU39 implementa la alternativa A5 del CdU16 (sin conexión con el servidor): el informe se guarda en un fichero del equipo del médico. Actor: médico.
Metodología: ISO II, T.4 Gestión de Testing. Diseño (fase 2) y resultados de la ejecución (fase 4, anexo C). Los apartados 1 a 10 describen el código de la fase 1, antes de cualquier corrección; lo que cambien las correcciones irá en el anexo C. Todos los datos son ficticios (RGPD).

**Estructura del código.** El CdU39 es solo de cliente (SU-1): no tiene rutas REST ni cambia el servidor ni `schema.sql`. Las clases están en los paquetes de siempre (D-028): `informe` (`AlmacenInformesLocal`, `AlmacenInformesLocalJson` y `ErrorGuardadoLocalException`), `controlador` (`ControladorGuardarInformeLocal` y su `Impl`) y `vista` (`VistaGuardarInformeLocal` y `VentanaGuardarInformeLocal`). El almacén ocupa el sitio que en los demás casos de uso tiene el cliente HTTP. El fichero es el JSON de `DatosCreacionInforme`, el mismo cuerpo que espera `POST /informes` (SU-4). El único cambio en código existente es el botón «CdU39 · Guardar informe local» de `AplicacionCliente`.

**Cómo leer las tablas**

- Cada valor de prueba tiene un código (`F1`, `D3`...) y los casos se escriben con esos códigos. Se definen en el apartado 4. Los códigos valen solo dentro de su unidad: `D1` de CG no es `D1` de AG.
- Identificador: `unidad-criterio-número`. Las unidades están en el apartado 2. Criterios: `EU` each use, `PW` pairwise, `DC` decisiones, `MC` MC/DC.
- Los posibles fallos se numeran `PX-1`, `PX-2`... y las suposiciones `SU-1`, `SU-2`... (anexo A). Ni `PX` ni `SU` son unidades. Los casos de integración se numeran `IT-1`... y no cuentan en el recuento T.4.
- Columna «Test actual»: **✘** no está cubierto; **= ID** mismas entradas que otro caso de este documento, así que se implementa una sola vez; **imposible**, la fila no se puede provocar (se explica en su apartado). El CdU39 todavía no tiene ningún test, así que no hay ✔ ni ◐.
- **⚠** caso que puede destapar un fallo (anexo A). El resultado que figura es el **correcto**, no el que da el código al diseñar los casos.
- `␣` es un espacio. `250a` es la letra `a` repetida 250 veces. `T` es la carpeta temporal de JUnit (`@TempDir`): **ninguna prueba escribe fuera de ella** (anexo B). Las fechas de los datos se escriben `aaaa-mm-dd` y las del campo de la ventana `dd/mm/aaaa`.

**Códigos de los resultados**

| Código | Significado |
|---|---|
| `EXITO` | CG: el selector recibe `informe-local-<fecha>.json`; el almacén recibe los datos **normalizados** (textos recortados, null → cadena vacía, `alta` false) y el destino elegido; la vista muestra «Informe guardado en <ruta devuelta por el almacén>» y se limpia |
| `FECHA_MAL` | `mostrarError("La fecha no tiene un formato válido (dd/mm/aaaa).")`; no se abre el selector ni se llama al almacén |
| `FALTAN(x,…)` | `mostrarError("Faltan campos obligatorios: …")` con los campos de `x` en este orden: `M` DNI del médico, `P` DNI del paciente, `E` especialidad, `A` consulta actual, `G` diagnóstico, `F` fecha. No se abre el selector |
| `CANCELA` | No se muestra nada, no se llama al almacén y no se limpia (A3, SU-7) |
| `RUTA` | `mostrarError("No se pudo guardar el informe: la ruta elegida no es válida.")`; no se llama al almacén |
| `ERROR(almacén)` / `ERROR(genérico)` | `mostrarError` con el mensaje de la `ErrorGuardadoLocalException` / con «No se pudo guardar el informe.»; no se limpia (SU-8) |
| `ISE` / `NPE` | `IllegalStateException` / `NullPointerException` que la unidad deja pasar |
| `OK(nombre)` | AG: devuelve la ruta absoluta del fichero `nombre` en la carpeta de trabajo; el fichero existe, su JSON leído es igual a los datos y la fecha va como `"aaaa-mm-dd"` |
| `ERROR(sin destino)` | `ErrorGuardadoLocalException`: «No se ha indicado dónde guardar el informe.» |
| `ERROR(carpeta)` / `ERROR(no existe)` / `ERROR(permiso)` | `ErrorGuardadoLocalException`: «No se pudo guardar el informe en <ruta>: » y «la ruta elegida es una carpeta.» / «la carpeta no existe.» / «no hay permiso para escribir en esa ruta.» |
| `ERROR(sistema)` | `ErrorGuardadoLocalException` cuyo mensaje empieza por «No se pudo guardar el informe en <ruta>: » seguido del motivo que da el sistema operativo |
| `F(aaaa-mm-dd)` | VD: `obtenerDatos().fecha()` es esa fecha |
| `NULO` / `NULO+TEXTO` | VD: la fecha es null / la fecha es null y `obtenerTextoFecha()` devuelve lo que se escribió |

**Postcondición de todos los casos de AG:** en la carpeta de trabajo no queda ningún temporal `.informe-*.tmp`; si el resultado no es `OK`, la carpeta queda como estaba (mismo contenido en el fichero anterior, si lo había).

---

## 1. Pseudocódigo

### 1.1 `ControladorGuardarInformeLocalImpl`

```
constructor(vista, almacen): si alguno es null -> NullPointerException

guardarInforme()
    datos <- normalizar(vista.obtenerDatos())
        g1: si los datos son null -> todos los textos "" y la fecha null
        g3: cada texto: si es null -> ""; si no, recortado (PX-5). alta <- false (SU-5)
    texto <- vista.obtenerTextoFecha()
    g2: si datos.fecha == null && texto != null && !texto.isBlank() -> mostrarError(MENSAJE_FECHA); fin   (A2)
    faltan <- camposQueFaltan(datos)
        g4..g8: dniMedico, dniPaciente, especialidad, consultaActual, diagnostico: si está vacío -> se añade
        g9: si fecha == null -> se añade «fecha»
    g10: si faltan no está vacía -> mostrarError(MENSAJE_FALTAN + lista + "."); fin                      (A1)
    destino <- vista.elegirDestino("informe-local-" + fecha + ".json")                                  (SU-9)
        g11: InvalidPathException -> mostrarError(MENSAJE_RUTA); fin                                      (PX-6)
    g12: si destino == null -> fin                                                                       (A3)
    try   ruta <- almacen.guardar(datos, destino); mostrarExito(MENSAJE_GUARDADO + ruta); vista.limpiar()
    g13: catch ErrorGuardadoLocalException e                                                             (A5)
        g14: si e.mensaje == null || e.mensaje.isBlank() -> mostrarError(MENSAJE_ERROR); si no, mostrarError(e.mensaje)
```

### 1.2 `AlmacenInformesLocalJson`

```
guardar(datos, destino)
    a1: datos == null -> NullPointerException
    a2: destino == null -> E("No se ha indicado dónde guardar el informe.")
    fichero <- rutaFinal(destino): ruta absoluta y normalizada
        a3: si no tiene nombre (es la raíz) -> E(carpeta)
        a4: si el nombre acaba en ".json" sin distinguir mayúsculas -> tal cual; si no, se le añade ".json"   (PX-4)
        (InvalidPathException, IOError o SecurityException -> E(ruta no válida))
    a5: si fichero es una carpeta -> E(carpeta)                                                          (PX-7)
    a6: si carpeta == null || carpeta no es una carpeta -> E(no existe)                                  (PX-7)
    contenido <- JSON con sangría, fechas "aaaa-mm-dd" (PX-1), bytes UTF-8 (PX-2)
    try   temporal <- .informe-*.tmp en la misma carpeta; escribir el contenido; mover sobre fichero    (PX-3)
              (ATOMIC_MOVE + REPLACE_EXISTING; a8: si el sistema no admite el movimiento atómico, solo REPLACE_EXISTING)
          devolver fichero
    a7: catch IOException | InvalidPathException | SecurityException -> E("No se pudo guardar el informe en " + fichero + ": " + motivo)
        a9: motivo: AccessDeniedException -> «no hay permiso para escribir en esa ruta.»;
                    FileSystemException con razón -> la razón; InvalidPathException -> «la ruta no es válida.»;
                    SecurityException -> «no hay permiso...»; otra -> su mensaje o el nombre de la clase
    finally a10: si temporal == null -> nada; si no, borrarlo sin fallar
```

### 1.3 `VentanaGuardarInformeLocal`

```
obtenerDatos()      -> los textos tal cual (sin recortar), alta false y obtenerFecha()
obtenerFecha()      -> texto <- editor recortado; v1: vacío -> null; v2: no se puede leer con dd/MM/yyyy -> null
obtenerTextoFecha() -> el texto del editor tal cual
elegirDestino(n)    -> rutaElegida(selectorDestino(n)); el selector por defecto abre el FileChooser
rutaElegida(f)      -> v3: f == null -> null; si no, f.toPath() (InvalidPathException sube al controlador)
usarSelectorDestino(s) -> s == null -> NullPointerException
limpiar()           -> textos vacíos; campoFecha.setValue(hoy); foco en el DNI del médico
ConversorFecha      -> JavaFX lo usa al confirmar el campo de fecha (al perder el foco, por ejemplo al pulsar el botón)
    fromString(t): v4: t == null || t.isBlank() -> null; si no, lee dd/MM/yyyy y, si falla, null
    toString(f):   v5: f == null -> ""; si no, dd/MM/yyyy
alPulsarGuardar(a)  -> el botón ejecuta a
```

`dd/MM/yyyy` se usa con el estilo de resolución por defecto de Java (`SMART`), que **corrige sin avisar** los días que no existen: `29/02/2026` se lee como 28/02/2026 y `31/04/2026` como 30/04/2026 (PX-8). Se ha comprobado con un programa auxiliar al diseñar la conjetura de errores, igual que PX-9 y PX-10 (anexo A).

---

## 2. Unidades de prueba

Son pruebas unitarias: la unidad es la clase o el método. Lo que una unidad necesita de otra se sustituye por un doble (vista falsa, almacén falso, selector de ficheros falso). El almacén se prueba con el sistema de ficheros real, siempre dentro de `@TempDir`.

| Módulo | Clase | Método | Código |
|---|---|---|---|
| cliente | `ControladorGuardarInformeLocalImpl` (**método crítico**) | `guardarInforme` | CG |
| cliente | `ControladorGuardarInformeLocalImpl` | `guardarInforme` con datos válidos: destino × respuesta del almacén | CD |
| cliente | `ControladorGuardarInformeLocalImpl` | constructor | CC |
| cliente | `AlmacenInformesLocalJson` (**método crítico**) | `guardar` | AG |
| cliente | `VentanaGuardarInformeLocal` | `obtenerDatos` y `obtenerTextoFecha`: la fecha / los textos | VD / VT |
| cliente | `VentanaGuardarInformeLocal` | `elegirDestino`, `usarSelectorDestino` y `rutaElegida` | VS |
| cliente | `VentanaGuardarInformeLocal` | estado inicial y `limpiar` | VR |
| cliente | `VentanaGuardarInformeLocal` | `alPulsarGuardar` | VB |

Los métodos `static` de paquete del controlador (`normalizar`, `camposQueFaltan`, `nombreSugerido`) y del almacén (`rutaFinal`) se prueban a través de `guardarInforme` y `guardar`. El `ConversorFecha` privado de la ventana se prueba en VD confirmando el campo (C2).

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `AlmacenInformesLocal`, `ControladorGuardarInformeLocal` y `VistaGuardarInformeLocal` | No tienen código que ejecutar; su Javadoc se usa como oráculo. |
| `ErrorGuardadoLocalException` | Solo tiene constructor. AG tiene varios casos que la provocan. |
| `abrirSelector` (el `FileChooser`), `mostrarExito`, `mostrarError` y `mostrarDialogo` de la ventana, y la maquetación | Abren diálogos del sistema o con `showAndWait`. Por eso el selector se puede sustituir (requisito de la fase 1). |
| a8, movimiento no atómico | NTFS y ext4 admiten el movimiento atómico dentro de una carpeta; no se puede provocar de forma portable. |
| a9, motivos `InvalidPathException`, `SecurityException` y «otra excepción» | Con un `Path` ya construido y sin gestor de seguridad no se pueden provocar. Se prueban `AccessDeniedException` y `FileSystemException` con razón. |
| Excepciones de `rutaFinal`, de `serializar` (`JsonProcessingException`) y de `borrarSinFallar` | `toAbsolutePath` no falla con rutas de `@TempDir`; un record de `String`, `Boolean` y `LocalDate` siempre se puede convertir a JSON; el borrado del temporal no falla si se acaba de crear. |
| Rutas relativas en AG | Se resolverían contra la carpeta de trabajo del proceso: escribirían fuera de `@TempDir`. La resolución a ruta absoluta se prueba con `..` (D15). |
| Carpeta de solo lectura en Windows y fichero abierto por otro programa | Windows ignora el atributo de solo lectura en las carpetas, y el bloqueo por otro proceso solo existe en Windows. E3 se prepara con lo que sí funciona en cada sistema (anexo B). |
| `AplicacionCliente` | Arranque y conexión de objetos. |
| El CdU16 y las demás ventanas con el mismo `ConversorFecha` | No se tocan (restricción de la fase 1). Tienen PX-8 y PX-10 igual que el CdU39 (anexo A). |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto (this) | Estado del sistema |
|---|---|---|---|
| CG | — | `vista` y `almacen` | Lo que devuelve la vista: fecha (F), los cinco obligatorios (M, P, E, A, G), los opcionales (O) y alta (L); destino elegido (D); respuesta del almacén (R) |
| CD | — | `vista` y `almacen` | Datos válidos fijos (los de CG-EU-01); destino (D) y respuesta del almacén (R) |
| CC | vista, almacén | — | — |
| AG | datos (I), destino (D) | `json` | Estado previo del fichero final (E) |
| VD | — | texto escrito en la fecha (T) | Si el campo se ha confirmado (C) |
| VT / VS / VR / VB | — / el nombre sugerido y el selector / — / la acción | campos de la ventana / `selectorDestino` / campos / botón | — |

---

## 4. Valores de prueba

Técnicas: **CE** clase de equivalencia, **VL** valor límite y **CJ** conjetura de errores. En cada tabla se indica la variante de valores límite: la **ligera** prueba el límite y el valor vecino del otro lado; la **pesada**, el límite y sus dos vecinos.

### 4.1 CG · `ControladorGuardarInformeLocalImpl.guardarInforme`

Vista y almacén falsos. La vista devuelve la fecha y su texto, los textos y alta según la tabla; `elegirDestino` devuelve D; el almacén responde según R.

**Límites.**
- **Textos obligatorios: variante ligera** en la longitud tras recortar: 0 caracteres (`M3` vacío y `M4` solo espacios) frente a 1 carácter (`M6`). Los cinco obligatorios pasan por el mismo código (`anadirSiVacio`), así que el valor de 1 carácter se prueba solo en M; en P, E, A y G se prueban las clases.
- **Fecha:** el controlador no lee el texto, solo mira si la fecha es null; los límites del calendario se prueban en la ventana (VD). Aquí el 29 de febrero de un bisiesto (F2) comprueba el nombre sugerido.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| fecha (F): (fecha, texto) | válida | **F1** (2026-12-10, `10/12/2026`) | CE |
| | válida: 29 de febrero de un bisiesto | **F2** (2028-02-29, `29/02/2028`) | VL |
| | vacía | **F3** (null, cadena vacía) | CE |
| | solo espacios | **F4** (null, `␣␣`) | CJ |
| | mal escrita | **F5** (null, `10-12-2026`) | CE |
| | sin texto | **F6** (null, null) | CJ |
| DNI del médico (M) | válido / válido tras recortar | **M1** `00000000T` / **M2** `␣00000000T␣` | CE / CE, CJ (PX-5) |
| | vacío / solo espacios / null | **M3** cadena vacía / **M4** `␣␣` / **M5** null | VL (ligera) / CJ (PX-5) / CJ |
| | 1 carácter | **M6** `X` | VL (ligera) |
| DNI del paciente (P) | como M1 a M5 | **P1** `11111111H` / **P2** `␣11111111H␣` / **P3** / **P4** / **P5** | CE / CE, CJ / CE / CJ / CJ |
| especialidad (E) | como M1 a M5 | **E1** `Traumatología` / **E2** `␣Traumatología␣` / **E3** / **E4** / **E5** | ídem |
| consulta actual (A) | como M1 a M5 | **A1** `Dolor de rodilla` / **A2** `␣Dolor de rodilla␣` / **A3** / **A4** / **A5** | ídem |
| diagnóstico (G) | como M1 a M5 | **G1** `Esguince leve` / **G2** `␣Esguince leve␣` / **G3** / **G4** / **G5** | ídem |
| opcionales (O): motivo, pruebas, tratamiento, anamnesis, antecedentes, historial | rellenos | **O1** `Caída en la montaña`, `Radiografía`, `Reposo`, `Sin alergias`, `Ninguno`, `Sin historial previo` | CE |
| | vacíos / null / con espacios alrededor | **O2** cadenas vacías / **O3** null / **O4** los de O1 entre `␣` | CE / CJ / CJ (PX-5) |
| alta (L) | false / true / null | **L1** / **L2** / **L3** | CE / CJ / CJ (SU-5: siempre se guarda false) |
| destino (D) | elegido / cancelado / ruta no válida | **D1** `T/informe.json` / **D2** null / **D3** `InvalidPathException` | CE / CE / CJ (PX-6) |
| almacén (R) | guarda | **R1** devuelve `T/informe.json` | CE |
| | no puede guardar | **R2** `ErrorGuardadoLocalException("No se pudo guardar el informe en T/informe.json: no hay permiso para escribir en esa ruta.")` | CE |
| | mensaje null / en blanco | **R3** / **R4** `␣` | CJ |
| | fallo no previsto | **R5** `IllegalStateException` | CJ |
| datos (V, solo each use) | la vista devuelve null | **V1** | CJ |

**Orden de validación** (SU-11): fecha mal escrita, campos que faltan, destino y guardado. Salidas: las de la tabla de códigos. Postcondición: si no es `EXITO`, no se llama a `limpiar`.

### 4.2 AG · `AlmacenInformesLocalJson.guardar`

Almacén real sobre `@TempDir`. En E3 la carpeta de trabajo es `T/bloqueada` (anexo B); en los demás casos es `T`.

**Límites.**
- **Longitud del nombre del fichero: variante pesada** alrededor de 255 caracteres, el máximo de un nombre en NTFS y en ext4, contada **con** la extensión: 254 (D10), 255 (D11) y 256 (D12). D13 da 256 solo después de añadir `.json` (CJ, PX-4).
- **Extensión: variante ligera** en las mayúsculas: `.json` (D1) frente a `.JSON` (D3), que no se cambia (SU-15); y el nombre mínimo que ya acaba en `.json` (D14, el fichero `.json`).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| datos (I) | informe completo con tildes y ñ | **I1** los de CG-EU-01 normalizados (fecha 2026-12-10) | CE (PX-2) |
| | opcionales vacíos | **I2** I1 con los seis opcionales vacíos | CE |
| | ausentes | **I3** null | CE |
| | caracteres que el JSON escapa | **I4** I1 con el diagnóstico `Dice "me duele"`, un salto de línea, una tabulación y `C:\temp` | CJ |
| | opcionales null | **I5** I1 con los seis opcionales null (se escriben como `null`) | CJ |
| | fecha con ceros | **I6** I1 con la fecha 2026-01-05 (se escribe `"2026-01-05"`) | CJ (PX-1) |
| destino (D) | con extensión | **D1** `informe.json` | CE |
| | sin extensión | **D2** `informe` → `informe.json` | CE, CJ (PX-4) |
| | extensión en mayúsculas | **D3** `informe.JSON` → sin cambios | VL (ligera), CJ |
| | otra extensión | **D4** `informe.txt` → `informe.txt.json` | CJ (SU-15) |
| | ausente | **D5** null | CE |
| | la propia carpeta de trabajo | **D6** `T` | CJ (PX-7) |
| | una carpeta que se llama `.json` | **D7** `T/sub.json`, carpeta existente | CJ (PX-7) |
| | en una carpeta que no existe | **D8** `T/no-existe/informe.json` (la carpeta no se crea) | CE (PX-7) |
| | la raíz del sistema de ficheros | **D9** `T.getRoot()` (no se escribe nada) | CJ |
| | nombre de 254 / 255 / 256 caracteres | **D10** `249a.json` / **D11** `250a.json` / **D12** `251a.json` | VL (pesada) |
| | 256 caracteres al añadir la extensión | **D13** `251a` | CJ (PX-4) |
| | nombre mínimo | **D14** `.json` | VL, CJ |
| | con `..` | **D15** `T/sub/../informe.json` (`sub` existe) → `T/informe.json` | CJ |
| estado previo del fichero final (E) | no existe | **E1** | CE |
| | existe | **E2** con el texto `contenido anterior` → se reemplaza (SU-6) | CE |
| | existe y no se puede reemplazar | **E3** (anexo B) → el contenido anterior sigue | CJ (PX-3, PX-6) |

Orden: a1 a a6 y después la escritura. Las salidas de D5 a D9 no dependen de los datos ni del estado previo (se comprueban antes de escribir y E2 y E3 no tienen sentido sin un fichero final), así que esos valores van solos en each use y el pairwise usa D1 a D4 (apartado 7.2).

### 4.3 VD y VT · `obtenerDatos` y `obtenerTextoFecha`

**Límites del calendario.** **Variante pesada** en el fin de mes de 31 días: 30/12 (T12), 31/12 (T13) y 32/12 (T14), más el cambio de año 01/01/2027 (T18). **Variante ligera** en el resto: fin de febrero (28/02/2026 válido, 29/02/2026 no), febrero bisiesto (29/02/2028 válido, 30/02/2028 no), mes de 30 días (30/04 válido, 31/04 no), primer día (01/12 válido, 00/12 no) y mes (12 válido, 13 no).

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| fecha escrita (T) | válida | **T1** `10/12/2026` | CE |
| | vacía | **T2** cadena vacía | CE |
| | con espacios alrededor | **T3** `␣10/12/2026␣` | CJ |
| | separador distinto | **T4** `10-12-2026` | CE |
| | día de un dígito | **T5** `1/12/2026` (SU-12) | CJ |
| | fin de febrero / día que no existe | **T6** `28/02/2026` / **T7** `29/02/2026` ⚠ PX-8 | VL (ligera) |
| | 29 de febrero de un bisiesto / día que no existe | **T8** `29/02/2028` / **T9** `30/02/2028` ⚠ PX-8 | VL (ligera) |
| | fin de un mes de 30 días / día que no existe | **T10** `30/04/2026` / **T11** `31/04/2026` ⚠ PX-8 | VL (ligera) |
| | fin de un mes de 31 días | **T12** `30/12/2026` / **T13** `31/12/2026` / **T14** `32/12/2026` | VL (pesada) |
| | primer día / día 0 | **T15** `01/12/2026` / **T16** `00/12/2026` | VL (ligera) |
| | mes 13 | **T17** `10/13/2026` | VL (ligera) |
| | cambio de año | **T18** `01/01/2027` | VL, CJ |
| confirmación (C) | escrita sin confirmar (`getEditor().setText`) | **C1** | CE |
| | confirmada (`commitValue()`, lo que hace JavaFX cuando el campo pierde el foco al pulsar el botón) | **C2** | CE, CJ (PX-10) |

**VT.** Los textos con espacios alrededor y vacíos se devuelven sin recortar (el que recorta es el controlador) y `alta` es false.

### 4.4 VS, VR y VB

- **VS:** selector falso que devuelve `T/informe.json` o null y guarda el nombre que recibe; `usarSelectorDestino(null)`.
- **VR:** ventana recién creada; ventana rellenada y `limpiar()`; fecha escrita sin confirmar y `limpiar()` (⚠ PX-9).
- **VB:** el botón con una acción y sin acción.

---

## 5. Número máximo de casos (producto cartesiano)

| Unidad | Cálculo | Casos |
|---|---|---|
| CG | 6 (F) × 6 (M) × 5 (P) × 5 (E) × 5 (A) × 5 (G) × 4 (O) × 3 (L) × 3 (D) × 5 (R) | 4.050.000 |
| CD / CC | 3 × 5 / 2 × 2 | 15 / 4 |
| AG | 6 (I) × 15 (D) × 3 (E); con destino válido, 6 × 4 × 3 | 270; 72 |
| VD | 18 (T) × 2 (C) | 36 |
| VT / VS / VR / VB | una variable o sin combinaciones | 1 / 4 / 3 / 2 |

---

## 6. Each use

Como en los casos de uso anteriores, **los valores válidos se combinan entre sí y cada valor inválido va solo**, con el resto de valores válidos.

### 6.1 CG

Precondición: vista y almacén falsos. Postcondición si no es `EXITO`: no se llama a `limpiar`; si no es `EXITO` ni un error del almacén, el almacén no se llama.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CG-EU-01 | Informe completo | F1 M1 P1 E1 A1 G1 O1 L1 D1 R1 | EXITO | ✘ |
| CG-EU-02 | Todo con espacios alrededor; opcionales vacíos; alta true; bisiesto | F2 M2 P2 E2 A2 G2 O2 L2 D1 R1 | EXITO (textos recortados, alta false, `informe-local-2028-02-29.json`) | ✘ |
| CG-EU-03 | DNI de 1 carácter; opcionales null; alta null | F1 M6 P2 E1 A2 G1 O3 L3 D1 R1 | EXITO (opcionales `""`, alta false) | ✘ |
| CG-EU-04 | Opcionales con espacios | F2 M2 P1 E2 A1 G2 O4 L1 D1 R1 | EXITO (opcionales recortados) | ✘ |
| CG-EU-05 | Fecha vacía | F3 M1 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(F) | ✘ |
| CG-EU-06 | Fecha con solo espacios | F4 … | FALTAN(F) | ✘ |
| CG-EU-07 | Fecha mal escrita | F5 … | FECHA_MAL | ✘ |
| CG-EU-08 | Fecha sin texto | F6 … | FALTAN(F) | ✘ |
| CG-EU-09 | DNI del médico vacío | M3 … | FALTAN(M) | ✘ |
| CG-EU-10 | DNI del médico con solo espacios | M4 … | FALTAN(M) | ✘ |
| CG-EU-11 | DNI del médico null | M5 … | FALTAN(M) | ✘ |
| CG-EU-12 | DNI del paciente vacío | P3 … | FALTAN(P) | ✘ |
| CG-EU-13 | DNI del paciente con solo espacios | P4 … | FALTAN(P) | ✘ |
| CG-EU-14 | DNI del paciente null | P5 … | FALTAN(P) | ✘ |
| CG-EU-15 | Especialidad vacía | E3 … | FALTAN(E) | ✘ |
| CG-EU-16 | Especialidad con solo espacios | E4 … | FALTAN(E) | ✘ |
| CG-EU-17 | Especialidad null | E5 … | FALTAN(E) | ✘ |
| CG-EU-18 | Consulta actual vacía | A3 … | FALTAN(A) | ✘ |
| CG-EU-19 | Consulta actual con solo espacios | A4 … | FALTAN(A) | ✘ |
| CG-EU-20 | Consulta actual null | A5 … | FALTAN(A) | ✘ |
| CG-EU-21 | Diagnóstico vacío | G3 … | FALTAN(G) | ✘ |
| CG-EU-22 | Diagnóstico con solo espacios | G4 … | FALTAN(G) | ✘ |
| CG-EU-23 | Diagnóstico null | G5 … | FALTAN(G) | ✘ |
| CG-EU-24 | El médico cancela el diálogo | D2 … | CANCELA | ✘ |
| CG-EU-25 | Ruta no válida | D3 … | RUTA | ✘ |
| CG-EU-26 | El almacén no puede guardar | R2 … | ERROR(almacén) | ✘ |
| CG-EU-27 | Error sin mensaje | R3 … | ERROR(genérico) | ✘ |
| CG-EU-28 | Error con mensaje en blanco | R4 … | ERROR(genérico) | ✘ |
| CG-EU-29 | Fallo no previsto del almacén | R5 … | ISE | ✘ |
| CG-EU-30 | La vista devuelve null | V1 | FALTAN(M,P,E,A,G,F) | ✘ |

En CG-EU-06 a CG-EU-29, «…» son los demás valores de CG-EU-01.

### 6.2 AG

Postcondición de todos: la del principio del documento.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| AG-EU-01 | Informe completo con tildes y ñ | I1 D1 E1 | OK(informe.json); los bytes son UTF-8 y contienen `"fecha" : "2026-12-10"` | ✘ |
| AG-EU-02 | Sin extensión, sobre un fichero existente | I2 D2 E2 | OK(informe.json); ya no contiene `contenido anterior` | ✘ |
| AG-EU-03 | Extensión en mayúsculas; caracteres escapados | I4 D3 E1 | OK(informe.JSON); el diagnóstico se lee igual | ✘ |
| AG-EU-04 | Otra extensión, sobre un fichero existente; opcionales null | I5 D4 E2 | OK(informe.txt.json); los opcionales se leen null | ✘ |
| AG-EU-05 | Fecha con ceros | I6 D1 E1 | OK(informe.json) con `"2026-01-05"` | ✘ |
| AG-EU-06 | Sin datos | I3 D1 E1 | NPE; no se crea nada | ✘ |
| AG-EU-07 | El fichero no se puede reemplazar | I1 D1 E3 | ERROR(permiso); sigue `contenido anterior` | ✘ |
| AG-EU-08 | Sin destino | I1 D5 E1 | ERROR(sin destino) | ✘ |
| AG-EU-09 | El destino es la carpeta de trabajo | I1 D6 E1 | ERROR(carpeta) | ✘ |
| AG-EU-10 | El destino es una carpeta `.json` | I1 D7 E1 | ERROR(carpeta); la carpeta sigue vacía | ✘ |
| AG-EU-11 | La carpeta no existe | I1 D8 E1 | ERROR(no existe); `T/no-existe` no se crea | ✘ |
| AG-EU-12 | La raíz | I1 D9 E1 | ERROR(carpeta) | ✘ |
| AG-EU-13 | Nombre de 254 caracteres | I1 D10 E1 | OK(249a.json) | ✘ |
| AG-EU-14 | Nombre de 255 caracteres | I1 D11 E1 | OK(250a.json) | ✘ |
| AG-EU-15 | Nombre de 256 caracteres | I1 D12 E1 | ERROR(sistema) | ✘ |
| AG-EU-16 | 256 caracteres al añadir `.json` | I1 D13 E1 | ERROR(sistema) | ✘ |
| AG-EU-17 | Nombre `.json` | I1 D14 E1 | OK(.json) | ✘ |
| AG-EU-18 | Ruta con `..` | I1 D15 E1 | OK(informe.json) en `T`, no en `T/sub` | ✘ |

### 6.3 Ventana

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VT-EU-01 | Los textos se devuelven tal cual | DNI `␣00000000T␣`, especialidad vacía, diagnóstico `Esguince leve`, el resto vacíos | los mismos textos, sin recortar; alta false | ✘ |
| VS-EU-01 | Ruta elegida | selector que devuelve `T/informe.json` | `elegirDestino` devuelve ese `Path` | ✘ |
| VS-EU-02 | Diálogo cancelado | selector que devuelve null | null | ✘ |
| VS-EU-03 | El selector recibe el nombre sugerido | `elegirDestino("informe-local-2026-12-10.json")` | el selector recibe ese nombre sin cambios | ✘ |
| VS-EU-04 | Selector obligatorio | `usarSelectorDestino(null)` | `NullPointerException` | ✘ |
| VR-EU-01 | Estado inicial | ventana recién creada | textos vacíos; la fecha de hoy en `dd/mm/aaaa`; botón «Guardar en fichero…» por defecto; `TITULO` es «Radiodiagnóstico - CdU39: Guardar informe local» | ✘ |
| VR-EU-02 | Limpiar tras rellenar | todos los campos y la fecha `29/02/2028` confirmada; `limpiar()` | textos vacíos y la fecha de hoy | ✘ |
| VR-EU-03 | Limpiar con la fecha sin confirmar | `29/02/2028` escrita sin confirmar; `limpiar()` | la fecha de hoy ⚠ PX-9 | ✘ |
| VB-EU-01 | El botón ejecuta la acción | `alPulsarGuardar(a)` y pulsar | `a` se ejecuta una vez | ✘ |
| VB-EU-02 | Botón sin acción | pulsar sin `alPulsarGuardar` | no pasa nada (sin excepción) | ✘ |

Precondición de las unidades de la ventana: ventana recién creada y mostrada en un `Stage`, como en el CdU16 y el CdU33.

### 6.4 Unidades con dos variables y casos de integración

En las unidades de dos variables, pairwise coincide con el producto cartesiano. Los casos están en el apartado 7.4 y este es el subconjunto que cumple each use:

| Unidad | Casos que forman each use | Número |
|---|---|---|
| VD | VD-PW-01, 02 y los impares de 03 a 35 (cada T con C1, y C2 con T1) | 19 |
| CC | CC-PW-01 a 03 | 3 |

CD no tiene each use propio: sus valores son los de CG y sus casos each use ya son CG-EU-01 y CG-EU-24 a 29.

**Casos de integración** (controlador real + almacén real + vista falsa, sobre `@TempDir`). Fuera del recuento T.4.

| Id | Situación | Resultado esperado |
|---|---|---|
| IT-01 | Datos de CG-EU-02; destino `T/informe` | se crea `T/informe.json`; éxito con esa ruta; el JSON leído son los datos recortados con alta false; se limpia |
| IT-02 | `T/informe.json` ya existe | se reemplaza (SU-6) |
| IT-03 | Destino `T/no-existe/informe.json` | error con la ruta y «la carpeta no existe.»; no se limpia; no se crea nada |
| IT-04 | Los bytes del fichero de IT-01 | UTF-8 con `Traumatología`, `"fecha" : "2028-02-29"` y `"alta" : false` (PX-1, PX-2) |
| IT-05 | El fichero de IT-01 leído con `FAIL_ON_UNKNOWN_PROPERTIES` | se lee como `DatosCreacionInforme` sin campos de más ni de menos (SU-4) |

---

## 7. Pairwise

**Construcción.** Algoritmo IPO, como en los casos de uso anteriores. Un programa auxiliar, que no forma parte del proyecto, ha construido las tablas y ha comprobado que no falta ningún par. **Oráculo con varios valores inválidos:** el orden de validación está fijado (SU-11), así que el resultado es exacto.

### 7.1 CG

Orden de las variables: F (6), M (6), P (5), E (5), A (5), G (5), R (5), O (4), L (3) y D (3). El mínimo es 36. Salen **49 casos** para **989 pares**, frente a 4.050.000. Como en el CdU33, casi todos tienen algún valor inválido que se comprueba antes, así que los pares destino × almacén quedan tapados: por eso se añade CD (apartado 7.4), y los caminos correctos se prueban en each use.

| Id | F | M | P | E | A | G | O | L | D | R | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| CG-PW-01 | F1 | M1 | P1 | E1 | A1 | G1 | O1 | L1 | D1 | R1 | EXITO | = CG-EU-01 |
| CG-PW-02 | F1 | M2 | P2 | E2 | A2 | G2 | O2 | L2 | D2 | R2 | CANCELA | ✘ |
| CG-PW-03 | F1 | M3 | P3 | E3 | A3 | G3 | O3 | L3 | D3 | R3 | FALTAN(M,P,E,A,G) | ✘ |
| CG-PW-04 | F1 | M4 | P4 | E4 | A4 | G4 | O4 | L1 | D2 | R4 | FALTAN(M,P,E,A,G) | ✘ |
| CG-PW-05 | F1 | M5 | P5 | E5 | A5 | G5 | O1 | L2 | D3 | R5 | FALTAN(M,P,E,A,G) | ✘ |
| CG-PW-06 | F1 | M6 | P1 | E2 | A3 | G4 | O2 | L3 | D1 | R5 | FALTAN(A,G) | ✘ |
| CG-PW-07 | F2 | M1 | P2 | E3 | A4 | G5 | O2 | L3 | D2 | R1 | FALTAN(E,A,G) | ✘ |
| CG-PW-08 | F2 | M2 | P1 | E4 | A5 | G3 | O3 | L1 | D1 | R2 | FALTAN(E,A,G) | ✘ |
| CG-PW-09 | F2 | M3 | P4 | E1 | A2 | G1 | O4 | L2 | D3 | R5 | FALTAN(M,P) | ✘ |
| CG-PW-10 | F2 | M4 | P3 | E2 | A1 | G2 | O1 | L1 | D3 | R3 | FALTAN(M,P) | ✘ |
| CG-PW-11 | F2 | M5 | P1 | E3 | A2 | G4 | O1 | L2 | D1 | R4 | FALTAN(M,E,G) | ✘ |
| CG-PW-12 | F2 | M6 | P5 | E1 | A3 | G2 | O3 | L3 | D2 | R4 | FALTAN(P,A) | ✘ |
| CG-PW-13 | F3 | M1 | P3 | E4 | A2 | G5 | O4 | L2 | D1 | R3 | FALTAN(P,E,G,F) | ✘ |
| CG-PW-14 | F3 | M2 | P4 | E3 | A1 | G1 | O1 | L3 | D2 | R2 | FALTAN(P,E,F) | ✘ |
| CG-PW-15 | F3 | M3 | P1 | E5 | A4 | G2 | O3 | L1 | D1 | R1 | FALTAN(M,E,A,F) | ✘ |
| CG-PW-16 | F3 | M4 | P2 | E1 | A5 | G3 | O2 | L1 | D3 | R4 | FALTAN(M,A,G,F) | ✘ |
| CG-PW-17 | F3 | M5 | P2 | E2 | A3 | G1 | O4 | L1 | D1 | R1 | FALTAN(M,A,F) | ✘ |
| CG-PW-18 | F3 | M6 | P2 | E4 | A1 | G4 | O3 | L2 | D3 | R5 | FALTAN(E,G,F) | ✘ |
| CG-PW-19 | F4 | M1 | P4 | E2 | A5 | G2 | O3 | L2 | D3 | R1 | FALTAN(P,A,F) | ✘ |
| CG-PW-20 | F4 | M2 | P3 | E1 | A4 | G4 | O4 | L3 | D3 | R2 | FALTAN(P,A,G,F) | ✘ |
| CG-PW-21 | F4 | M3 | P2 | E4 | A1 | G5 | O1 | L1 | D2 | R4 | FALTAN(M,E,G,F) | ✘ |
| CG-PW-22 | F4 | M4 | P1 | E3 | A2 | G1 | O2 | L1 | D1 | R3 | FALTAN(M,E,F) | ✘ |
| CG-PW-23 | F4 | M5 | P3 | E5 | A1 | G3 | O2 | L3 | D2 | R5 | FALTAN(M,P,E,G,F) | ✘ |
| CG-PW-24 | F4 | M6 | P3 | E3 | A5 | G1 | O4 | L1 | D2 | R1 | FALTAN(P,E,A,F) | ✘ |
| CG-PW-25 | F5 | M1 | P5 | E2 | A4 | G3 | O1 | L2 | D1 | R1 | FECHA_MAL | ✘ |
| CG-PW-26 | F5 | M2 | P1 | E5 | A3 | G5 | O4 | L1 | D2 | R2 | FECHA_MAL | ✘ |
| CG-PW-27 | F5 | M3 | P2 | E1 | A5 | G4 | O2 | L3 | D2 | R3 | FECHA_MAL | ✘ |
| CG-PW-28 | F5 | M4 | P3 | E3 | A1 | G2 | O3 | L1 | D3 | R5 | FECHA_MAL | ✘ |
| CG-PW-29 | F5 | M5 | P4 | E4 | A3 | G1 | O2 | L2 | D1 | R3 | FECHA_MAL | ✘ |
| CG-PW-30 | F5 | M6 | P4 | E5 | A2 | G3 | O1 | L3 | D1 | R3 | FECHA_MAL | ✘ |
| CG-PW-31 | F6 | M1 | P1 | E5 | A3 | G4 | O1 | L1 | D3 | R4 | FALTAN(E,A,G,F) | ✘ |
| CG-PW-32 | F6 | M2 | P5 | E3 | A1 | G1 | O4 | L1 | D1 | R3 | FALTAN(P,E,F) | ✘ |
| CG-PW-33 | F6 | M3 | P2 | E2 | A2 | G5 | O3 | L2 | D2 | R1 | FALTAN(M,G,F) | ✘ |
| CG-PW-34 | F6 | M4 | P3 | E1 | A3 | G5 | O2 | L3 | D1 | R2 | FALTAN(M,P,A,G,F) | ✘ |
| CG-PW-35 | F6 | M5 | P4 | E1 | A4 | G2 | O3 | L1 | D1 | R5 | FALTAN(M,P,A,F) | ✘ |
| CG-PW-36 | F6 | M6 | P1 | E4 | A4 | G1 | O3 | L3 | D1 | R1 | FALTAN(E,A,F) | ✘ |
| CG-PW-37 | F3 | M3 | P5 | E4 | A2 | G2 | O2 | L1 | D1 | R2 | FALTAN(M,P,E,F) | ✘ |
| CG-PW-38 | F4 | M4 | P5 | E5 | A3 | G1 | O1 | L2 | D1 | R1 | FALTAN(M,P,E,A,F) | ✘ |
| CG-PW-39 | F2 | M2 | P2 | E5 | A1 | G1 | O1 | L1 | D1 | R4 | FALTAN(E) | ✘ |
| CG-PW-40 | F6 | M2 | P1 | E1 | A5 | G3 | O4 | L1 | D1 | R1 | FALTAN(A,G,F) | ✘ |
| CG-PW-41 | F1 | M6 | P4 | E1 | A1 | G5 | O1 | L1 | D1 | R2 | FALTAN(P,G) | ✘ |
| CG-PW-42 | F1 | M1 | P5 | E1 | A1 | G4 | O1 | L1 | D1 | R1 | FALTAN(P,G) | ✘ |
| CG-PW-43 | F5 | M1 | P3 | E2 | A1 | G1 | O1 | L1 | D1 | R4 | FECHA_MAL | ✘ |
| CG-PW-44 | F1 | M1 | P1 | E1 | A1 | G1 | O1 | L1 | D1 | R2 | ERROR(almacén) | = CG-EU-26 |
| CG-PW-45 | F1 | M1 | P1 | E1 | A1 | G1 | O1 | L1 | D1 | R5 | ISE | = CG-EU-29 |
| CG-PW-46 | F1 | M2 | P1 | E1 | A1 | G1 | O1 | L1 | D1 | R5 | ISE | ✘ |
| CG-PW-47 | F1 | M5 | P1 | E1 | A1 | G1 | O1 | L1 | D1 | R2 | FALTAN(M) | ✘ |
| CG-PW-48 | F1 | M1 | P1 | E1 | A4 | G1 | O1 | L1 | D1 | R3 | FALTAN(A) | ✘ |
| CG-PW-49 | F1 | M1 | P1 | E1 | A1 | G2 | O4 | L1 | D1 | R1 | EXITO | ✘ |

### 7.2 AG

Orden: I (6), D (4, solo D1 a D4) y E (3). **24 casos** para **54 pares**, que es el mínimo (6 × 4). Con E3, el fichero que no se puede reemplazar es el nombre final (en D2, `informe.json`).

| Id | I | D | E | Resultado esperado | Test actual |
|---|---|---|---|---|---|
| AG-PW-01 | I1 | D1 | E1 | OK(informe.json) | = AG-EU-01 |
| AG-PW-02 | I1 | D2 | E2 | OK(informe.json) | ✘ |
| AG-PW-03 | I1 | D3 | E3 | ERROR(permiso) | ✘ |
| AG-PW-04 | I1 | D4 | E1 | OK(informe.txt.json) | ✘ |
| AG-PW-05 | I2 | D1 | E2 | OK(informe.json) | ✘ |
| AG-PW-06 | I2 | D2 | E1 | OK(informe.json) | ✘ |
| AG-PW-07 | I2 | D3 | E1 | OK(informe.JSON) | ✘ |
| AG-PW-08 | I2 | D4 | E3 | ERROR(permiso) | ✘ |
| AG-PW-09 | I3 | D1 | E3 | NPE | ✘ |
| AG-PW-10 | I3 | D2 | E1 | NPE | ✘ |
| AG-PW-11 | I3 | D3 | E2 | NPE | ✘ |
| AG-PW-12 | I3 | D4 | E2 | NPE | ✘ |
| AG-PW-13 | I4 | D1 | E1 | OK(informe.json) | ✘ |
| AG-PW-14 | I4 | D2 | E3 | ERROR(permiso) | ✘ |
| AG-PW-15 | I4 | D3 | E2 | OK(informe.JSON) | ✘ |
| AG-PW-16 | I4 | D4 | E1 | OK(informe.txt.json) | ✘ |
| AG-PW-17 | I5 | D1 | E1 | OK(informe.json) | ✘ |
| AG-PW-18 | I5 | D2 | E2 | OK(informe.json) | ✘ |
| AG-PW-19 | I5 | D3 | E3 | ERROR(permiso) | ✘ |
| AG-PW-20 | I5 | D4 | E1 | OK(informe.txt.json) | ✘ |
| AG-PW-21 | I6 | D1 | E1 | OK(informe.json) | = AG-EU-05 |
| AG-PW-22 | I6 | D2 | E2 | OK(informe.json) | ✘ |
| AG-PW-23 | I6 | D3 | E3 | ERROR(permiso) | ✘ |
| AG-PW-24 | I6 | D4 | E1 | OK(informe.txt.json) | ✘ |

### 7.3 Comprobación con PICT

Hay un modelo por unidad con más de dos variables: `CdU39-CG.pict.txt` y `CdU39-AG.pict.txt`, cada uno con su semilla (`CdU39-CG.semilla.txt` y `CdU39-AG.semilla.txt`). `pict CdU39-CG.pict.txt /e:CdU39-CG.semilla.txt` parte de los casos de la tabla; si cubren todos los pares, PICT no añade ninguno. **Pendiente:** como en los casos de uso anteriores, PICT no está instalado en el equipo del diseño y la cobertura la ha comprobado solo el programa auxiliar.

### 7.4 Unidades con dos variables

**CD · `guardarInforme` con datos válidos.** Los demás valores son los de CG-EU-01.

| Id | D | R | Resultado esperado | Test actual |
|---|---|---|---|---|
| CD-PW-01 | D1 | R1 | EXITO | = CG-EU-01 |
| CD-PW-02 | D1 | R2 | ERROR(almacén) | = CG-EU-26 |
| CD-PW-03 | D1 | R3 | ERROR(genérico) | = CG-EU-27 |
| CD-PW-04 | D1 | R4 | ERROR(genérico) | = CG-EU-28 |
| CD-PW-05 | D1 | R5 | ISE | = CG-EU-29 |
| CD-PW-06 | D2 | R1 | CANCELA | = CG-EU-24 |
| CD-PW-07 | D2 | R2 | CANCELA | ✘ |
| CD-PW-08 | D2 | R3 | CANCELA | ✘ |
| CD-PW-09 | D2 | R4 | CANCELA | ✘ |
| CD-PW-10 | D2 | R5 | CANCELA | ✘ |
| CD-PW-11 | D3 | R1 | RUTA | = CG-EU-25 |
| CD-PW-12 | D3 | R2 | RUTA | ✘ |
| CD-PW-13 | D3 | R3 | RUTA | ✘ |
| CD-PW-14 | D3 | R4 | RUTA | ✘ |
| CD-PW-15 | D3 | R5 | RUTA | ✘ |

**CC · constructor del controlador.**

| Id | vista | almacen | Resultado esperado | Test actual |
|---|---|---|---|---|
| CC-PW-01 | V | V | objeto creado | ✘ |
| CC-PW-02 | V | N | `NullPointerException` | ✘ |
| CC-PW-03 | N | V | `NullPointerException` | ✘ |
| CC-PW-04 | N | N | `NullPointerException` | ✘ |

**VD · la fecha de la ventana.** En `NULO+TEXTO`, `obtenerTextoFecha()` devuelve lo escrito tal cual. En los casos válidos con C2, el campo muestra la fecha con el formato `dd/mm/aaaa` (T3 pierde los espacios).

| Id | T | C | Resultado esperado | Test actual |
|---|---|---|---|---|
| VD-PW-01 | T1 | C1 | F(2026-12-10) | ✘ |
| VD-PW-02 | T1 | C2 | F(2026-12-10) | ✘ |
| VD-PW-03 | T2 | C1 | NULO | ✘ |
| VD-PW-04 | T2 | C2 | NULO | ✘ |
| VD-PW-05 | T3 | C1 | F(2026-12-10) | ✘ |
| VD-PW-06 | T3 | C2 | F(2026-12-10) | ✘ |
| VD-PW-07 | T4 | C1 | NULO+TEXTO | ✘ |
| VD-PW-08 | T4 | C2 | NULO+TEXTO ⚠ PX-10 | ✘ |
| VD-PW-09 | T5 | C1 | NULO+TEXTO | ✘ |
| VD-PW-10 | T5 | C2 | NULO+TEXTO ⚠ PX-10 | ✘ |
| VD-PW-11 | T6 | C1 | F(2026-02-28) | ✘ |
| VD-PW-12 | T6 | C2 | F(2026-02-28) | ✘ |
| VD-PW-13 | T7 | C1 | NULO+TEXTO ⚠ PX-8 | ✘ |
| VD-PW-14 | T7 | C2 | NULO+TEXTO ⚠ PX-8, PX-10 | ✘ |
| VD-PW-15 | T8 | C1 | F(2028-02-29) | ✘ |
| VD-PW-16 | T8 | C2 | F(2028-02-29) | ✘ |
| VD-PW-17 | T9 | C1 | NULO+TEXTO ⚠ PX-8 | ✘ |
| VD-PW-18 | T9 | C2 | NULO+TEXTO ⚠ PX-8, PX-10 | ✘ |
| VD-PW-19 | T10 | C1 | F(2026-04-30) | ✘ |
| VD-PW-20 | T10 | C2 | F(2026-04-30) | ✘ |
| VD-PW-21 | T11 | C1 | NULO+TEXTO ⚠ PX-8 | ✘ |
| VD-PW-22 | T11 | C2 | NULO+TEXTO ⚠ PX-8, PX-10 | ✘ |
| VD-PW-23 | T12 | C1 | F(2026-12-30) | ✘ |
| VD-PW-24 | T12 | C2 | F(2026-12-30) | ✘ |
| VD-PW-25 | T13 | C1 | F(2026-12-31) | ✘ |
| VD-PW-26 | T13 | C2 | F(2026-12-31) | ✘ |
| VD-PW-27 | T14 | C1 | NULO+TEXTO | ✘ |
| VD-PW-28 | T14 | C2 | NULO+TEXTO ⚠ PX-10 | ✘ |
| VD-PW-29 | T15 | C1 | F(2026-12-01) | ✘ |
| VD-PW-30 | T15 | C2 | F(2026-12-01) | ✘ |
| VD-PW-31 | T16 | C1 | NULO+TEXTO | ✘ |
| VD-PW-32 | T16 | C2 | NULO+TEXTO ⚠ PX-10 | ✘ |
| VD-PW-33 | T17 | C1 | NULO+TEXTO | ✘ |
| VD-PW-34 | T17 | C2 | NULO+TEXTO ⚠ PX-10 | ✘ |
| VD-PW-35 | T18 | C1 | F(2027-01-01) | ✘ |
| VD-PW-36 | T18 | C2 | F(2027-01-01) | ✘ |

---

## 8. Cobertura de decisiones

Cada decisión da true y false al menos una vez. Los números son los del apartado 1.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CG-DC-01 | g1 true / false | V1 / CG-EU-01 | FALTAN(M,P,E,A,G,F) / EXITO | = CG-EU-30 y CG-EU-01 |
| CG-DC-02 | g2 true / false | F5 / F1 | FECHA_MAL / EXITO | = CG-EU-07 y CG-EU-01 |
| CG-DC-03 | g3 true / false (texto null) | O3 / O1 | EXITO con `""` / EXITO | = CG-EU-03 y CG-EU-01 |
| CG-DC-04 | g4 a g8 true / false | M3, P3, E3, A3, G3 / CG-EU-01 | FALTAN(M) … FALTAN(G) / EXITO | = CG-EU-09, 12, 15, 18, 21 y CG-EU-01 |
| CG-DC-05 | g9 true / false | F3 / F1 | FALTAN(F) / EXITO | = CG-EU-05 y CG-EU-01 |
| CG-DC-06 | g10 true / false | M3 / CG-EU-01 | FALTAN(M) / EXITO | = CG-EU-09 y CG-EU-01 |
| CG-DC-07 | g11 true / false | D3 / D1 | RUTA / EXITO | = CG-EU-25 y CG-EU-01 |
| CG-DC-08 | g12 true / false | D2 / D1 | CANCELA / EXITO | = CG-EU-24 y CG-EU-01 |
| CG-DC-09 | g13 true / false | R2 / R1 | ERROR(almacén) / EXITO | = CG-EU-26 y CG-EU-01 |
| CG-DC-10 | g14 true / false | R3 / R2 | ERROR(genérico) / ERROR(almacén) | = CG-EU-27 y CG-EU-26 |
| AG-DC-01 | a1 true / false | I3 / I1 | NPE / OK | = AG-EU-06 y AG-EU-01 |
| AG-DC-02 | a2 true / false | D5 / D1 | ERROR(sin destino) / OK | = AG-EU-08 y AG-EU-01 |
| AG-DC-03 | a3 true / false | D9 / D1 | ERROR(carpeta) / OK | = AG-EU-12 y AG-EU-01 |
| AG-DC-04 | a4 true / false | D1 / D2 | OK(informe.json) sin añadir / añadiendo `.json` | = AG-EU-01 y AG-EU-02 |
| AG-DC-05 | a5 true / false | D6 / D1 | ERROR(carpeta) / OK | = AG-EU-09 y AG-EU-01 |
| AG-DC-06 | a6 true / false | D8 / D1 | ERROR(no existe) / OK | = AG-EU-11 y AG-EU-01 |
| AG-DC-07 | a7 true / false | E3 / E1 | ERROR(permiso) / OK | = AG-EU-07 y AG-EU-01 |
| AG-DC-08 | a9: `AccessDeniedException` sí / no (`FileSystemException` con razón) | E3 / D12 | ERROR(permiso) / ERROR(sistema) | = AG-EU-07 y AG-EU-15 |
| AG-DC-09 | a10 true / false | E3 en POSIX / E1 | el temporal no llega a crearse / se crea y se mueve | = AG-EU-07 y AG-EU-01 |
| VD-DC-01 | v1 true / false | T2 C1 / T1 C1 | NULO / F(2026-12-10) | = VD-PW-03 y VD-PW-01 |
| VD-DC-02 | v2 true / false | T4 C1 / T1 C1 | NULO+TEXTO / F(2026-12-10) | = VD-PW-07 y VD-PW-01 |
| VD-DC-03 | `fromString`: en blanco / se lee / no se lee | T2 C2 / T1 C2 / T4 C2 | NULO / F(2026-12-10) / NULO+TEXTO | = VD-PW-04, 02 y 08 |
| VD-DC-04 | v5 true / false | T2 C2 / T1 C2 | campo vacío / `10/12/2026` | = VD-PW-04 y VD-PW-02 |
| VS-DC-01 | v3 true / false | selector null / `T/informe.json` | null / la ruta | = VS-EU-02 y VS-EU-01 |
| VS-DC-02 | `usarSelectorDestino`: null / no null | null / selector | NPE / se usa | = VS-EU-04 y VS-EU-01 |

En Windows, AG-EU-07 da a10 false (el temporal se crea y falla el movimiento sobre el fichero de solo lectura); a10 true solo se alcanza en POSIX (anexo B). CC, VR y VB no tienen `if` propios.

---

## 9. MC/DC

Para `n` condiciones bastan `n + 1` casos. En cortocircuito, las condiciones que no se evalúan se marcan «–».

### 9.1 CG · g2, `fecha == null && texto != null && !texto.isBlank()`

| Id | Fila (A fecha null, B texto no null, C texto con algo) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CG-MC-01 | (false, –, –): domina A | F1 | EXITO | = CG-EU-01 |
| CG-MC-02 | (true, false, –): domina B | F6 | FALTAN(F) | = CG-EU-08 |
| CG-MC-03 | (true, true, false): domina C | F3 | FALTAN(F) | = CG-EU-05 |
| CG-MC-04 | (true, true, true) | F5 | FECHA_MAL | = CG-EU-07 |

### 9.2 CG · g14, `mensaje == null || mensaje.isBlank()`

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| CG-MC-05 | (true, –) | R3 | ERROR(genérico) | = CG-EU-27 |
| CG-MC-06 | (false, true) | R4 | ERROR(genérico) | = CG-EU-28 |
| CG-MC-07 | (false, false) | R2 | ERROR(almacén) | = CG-EU-26 |

### 9.3 AG · a6, `carpeta == null || !Files.isDirectory(carpeta)`

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| AG-MC-01 | (true, –) | — | ERROR(no existe) | imposible |
| AG-MC-02 | (false, true) | I1 D8 E1 | ERROR(no existe) | = AG-EU-11 |
| AG-MC-03 | (false, false) | I1 D1 E1 | OK(informe.json) | = AG-EU-01 |

AG-MC-01 es imposible: una ruta absoluta con nombre siempre tiene carpeta, y la que no tiene nombre (la raíz) ya se rechaza en a3. La condición es defensiva.

### 9.4 VD · v4, `texto == null || texto.isBlank()` en `ConversorFecha.fromString`

| Id | Fila | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VD-MC-01 | (true, –) | — | null | imposible |
| VD-MC-02 | (false, true) | T2 C2 | NULO | = VD-PW-04 |
| VD-MC-03 | (false, false) | T1 C2 | F(2026-12-10) | = VD-PW-02 |

VD-MC-01 es imposible: JavaFX nunca pasa null al confirmar, porque el texto del editor no puede ser null.

---

## 10. Comentario final

### Cuántos casos salen

| Unidad | Each use | Pairwise | Decisiones | MC/DC |
|---|---|---|---|---|
| CG / CD / CC | 30 / — / 3 | 49 / 15 / 4 | 10 / — / — | 7 (2 decisiones) / — / — |
| AG | 18 | 24 | 9 | 3 (1 imposible) |
| VD / VT / VS / VR / VB | 19 / 1 / 4 / 3 / 2 | 36 / — / — / — / — | 4 / — / 2 / — / — | 3 (1 imposible) / — / — / — / — |
| **Total** | **80** | **128** | **25** | **13** |

En las unidades de dos variables (VD y CC), los casos each use son un subconjunto de los pairwise. El documento tiene **224 identificadores** de casos T.4 (sin contar los 5 de integración, IT):

| Situación | Casos |
|---|---|
| = Repiten las entradas de otro caso | 48 |
| Imposibles | 2 |
| ✘ Sin cubrir | 174 |
| **Por implementar (✘)** | **174** |

Hay 12 filas marcadas con ⚠ sin contar las repetidas (11 en VD y 1 en VR).

### Qué cobertura se alcanza

- **Each use** y **pairwise:** todos los valores y todos los pares, con los inválidos solos en each use. En AG, los destinos D5 a D15 solo en each use (apartado 4.2).
- **Decisiones:** las del apartado 1 dan true y false, salvo las excluidas en el apartado 2 (a8, parte de a9, las excepciones que no se pueden provocar).
- **MC/DC:** las cuatro decisiones compuestas, con `n + 1` casos; una fila de a6 y otra de `fromString` son imposibles.
- El criterio de cobertura que se espera de JaCoCo está en el anexo A.3.

### Cómo ha influido la implementación

- **El almacén es un sistema de ficheros real.** No se ha puesto un doble del disco: las pruebas escriben de verdad, pero siempre en `@TempDir`. Por eso los fallos que dependen del sistema operativo (permisos, longitud del nombre) se preparan de forma distinta en Windows y en POSIX (anexo B) y algunas ramas quedan excluidas.
- **El selector se puede sustituir.** La ventana se prueba sin abrir el `FileChooser`, como pedía la fase 1.
- **La fecha tiene dos caminos.** El controlador lee el texto y la fecha que le da la vista, pero en la ventana real JavaFX confirma el campo antes de que se ejecute el botón. Por eso VD prueba los dos estados (C1 y C2), y así han salido PX-8, PX-9 y PX-10.

---

## 11. Suposiciones del equipo

Están en el anexo A.2, junto con los posibles fallos y el criterio de cobertura, como se pidió para este caso de uso.

---

## Anexo A. Posibles fallos, suposiciones y criterio de cobertura

### A.1 Posibles fallos

PX-1 a PX-7 son los riesgos de la fase 0; la fase 1 los tuvo en cuenta, así que sus casos deberían pasar y no llevan ⚠. PX-8, PX-9 y PX-10 se encontraron al diseñar la conjetura de errores y se comprobaron con un programa auxiliar (fuera del proyecto) con `DateTimeFormatter` y un `DatePicker` de JavaFX 21.

| Código | Posible fallo | Resultado correcto | Por qué es el correcto | Casos |
|---|---|---|---|---|
| PX-1 | La fecha se escribe como `[2026,12,10]` si no se desactiva `WRITE_DATES_AS_TIMESTAMPS` | `"fecha" : "aaaa-mm-dd"` | Es lo que espera `POST /informes` (SU-4) | AG-EU-01, AG-EU-05, IT-04 |
| PX-2 | Tildes y ñ estropeadas si se usa la codificación por defecto de Windows | Bytes UTF-8 | El JSON es UTF-8 por definición | AG-EU-01, IT-04 |
| PX-3 | Si la escritura falla a medias, el fichero anterior queda destruido | El fichero anterior sigue igual y no quedan temporales | Guardar no puede perder un informe guardado antes | AG-EU-07 y los AG-PW con E3 |
| PX-4 | Se guarda un fichero sin `.json` | Se añade `.json` (y si con ella el nombre no cabe, error controlado) | Se reconoce como informe y el filtro del diálogo lo muestra | AG-EU-02, 03, 04, 16 |
| PX-5 | Un campo con solo espacios cuenta como relleno | Se recorta antes de validar y de guardar | Regla del CdU16 | CG-EU-02, 04, 10, 13, 16, 19, 22 |
| PX-6 | Una `IOException` o `InvalidPathException` llega sin capturar al hilo de JavaFX | Mensaje de error y el formulario se conserva | A5 de la fase 0 | CG-EU-25, AG-EU-07, 15, 16 |
| PX-7 | El destino es una carpeta o su carpeta no existe | Error con la ruta, sin crear nada | A5 de la fase 0 | AG-EU-09 a 12 |
| PX-8 | `dd/MM/yyyy` con el estilo `SMART` **corrige sin avisar** los días que no existen: `29/02/2026` → 28/02/2026, `30/02/2028` → 29/02/2028 y `31/04/2026` → 30/04/2026. Pasa en `obtenerFecha` y en `ConversorFecha` | La fecha es null y se avisa de que no tiene un formato válido | Un informe clínico no puede cambiar de fecha sin que el médico lo vea | VD-PW-13, 14, 17, 18, 21 y 22 |
| PX-9 | `limpiar()` hace `setValue(hoy)`; si el valor ya era hoy y el texto se escribió sin confirmar, JavaFX no repinta el campo y la fecha escrita sigue ahí | Tras limpiar, el campo muestra la fecha de hoy | Es el contrato de `limpiar` (SU-8). **Fallo latente:** en la ventana real no se ve, porque el botón confirma la fecha al quitarle el foco; sí lo ve cualquier uso de la vista que no pase por el foco | VR-EU-03 |
| PX-10 | Al confirmar una fecha mal escrita (lo que hace JavaFX al pulsar el botón), `ConversorFecha` devuelve null y el campo **se vacía**: el controlador dice «Faltan campos obligatorios: fecha» en lugar del aviso A2, y el médico pierde lo que escribió | Se conserva el texto escrito y se muestra el aviso de formato (A2) | A2 de la fase 0; con el fallo, A2 no se puede alcanzar desde la ventana real | VD-PW-08, 10, 14, 18, 22, 28, 32 y 34 |
| PX-11 | **Encontrado en la fase 3, no en el diseño.** `rutaFinal` añade `.json` **antes** de comprobar si el destino es una carpeta: una carpeta `informes` acaba en un fichero hermano `informes.json` y el almacén devuelve éxito. Con la propia carpeta de trabajo como destino, el fichero se escribiría fuera de ella | `ERROR(carpeta)` sin escribir nada | PX-7: el destino no puede ser una carpeta, tenga la extensión que tenga | AG-EU-09 (fase 3, con `T/carpeta`) y AG-EU-19 (fase 4) |

Los once se han corregido o prevenido; los resultados están en el anexo C.

PX-8 y PX-10 también están en `VentanaCrearInforme` (CdU16), que usa el mismo `ConversorFecha`. No se tocan; se avisa para que lo decida el responsable del CdU16.

### A.2 Suposiciones

| Código | Qué no fija el contrato | Resultado propuesto | Motivo | Estado |
|---|---|---|---|---|
| SU-1 | Alcance | Solo cliente: sin rutas REST, servidor ni base de datos | Funciona precisamente sin servidor | Acordada |
| SU-2 | Actor | El médico, sin autenticación; el DNI se escribe a mano | Como el CdU16 | Acordada |
| SU-3 | Dónde se ofrece | Ventana propia en el menú; el A5 del CdU16 no se toca | No modificar otros casos de uso | Acordada |
| SU-4 | Formato | JSON con los campos de `DatosCreacionInforme`; cargar o reenviar queda fuera | Se puede enviar tal cual a `POST /informes` | Acordada |
| SU-5 | Obligatorios y alta | Los del CdU16, validados en el controlador; `alta` siempre false | Como el CdU16 | Acordada |
| SU-6 | Fichero que ya existe | Lo confirma el diálogo del sistema; el almacén lo reemplaza | Sin preguntar dos veces | Acordada |
| SU-7 | Cancelar | No se escribe nada y no hay mensaje | Es una decisión del médico | Acordada |
| SU-8 | Formulario tras guardar | Se limpia si sale bien; si falla, se conserva | Como el CdU16 | Acordada |
| SU-9 | Nombre y carpeta propuestos | `informe-local-<aaaa-mm-dd>.json` en la carpeta personal | Sin datos personales en el nombre (RGPD) | Acordada |
| SU-10 | Formato del DNI | No se valida: solo que no esté vacío | Como el CdU16 | Acordada |
| SU-11 | Orden de validación | Fecha mal escrita, campos que faltan (en el orden del formulario), destino y guardado | Para que el oráculo de pairwise sea exacto | Acordada |
| SU-12 | Formato de la fecha | `dd/mm/aaaa` con dos cifras en el día y el mes (`1/12/2026` no vale) y sin límites de rango | Como el CdU16 | Acordada |
| SU-13 | Permisos del fichero | Los del temporal: en POSIX solo el usuario puede leerlo, y si se reemplaza un fichero no se conservan sus permisos | Es un informe clínico (RGPD) | Acordada |
| SU-14 | Saltos de línea del JSON | Los del sistema (los pone Jackson); las pruebas leen el JSON, no comparan el texto | El fichero es válido en los dos sistemas | Acordada |
| SU-15 | Otras extensiones | `.json` sin distinguir mayúsculas se respeta; cualquier otra se conserva y se añade `.json` (`informe.txt.json`) | No adivinar qué quería el usuario | Acordada |

### A.3 Criterio de cobertura que se espera

Medido con JaCoCo en una copia del proyecto en una ruta sin `º` (como en los casos de uso anteriores), solo sobre las clases del CdU39:

| Clase | Instrucciones | Ramas | Lo que queda sin cubrir y por qué |
|---|---|---|---|
| `ControladorGuardarInformeLocalImpl` | 100 % | 100 % | — |
| `AlmacenInformesLocalJson` | ≥ 90 % | ≥ 85 % | a8 (movimiento no atómico), los motivos de a9 que no se pueden provocar, los `catch` de `rutaFinal`, `serializar` y `borrarSinFallar`, y la fila imposible de a6. En Windows, además, a10 true (anexo B) |
| `VentanaGuardarInformeLocal` | ≥ 85 % | ≥ 90 % | `abrirSelector` y `mostrarDialogo` (diálogos), y la fila imposible de `fromString` |
| `ErrorGuardadoLocalException` | 100 % | — | — |

Además, los 12 casos ⚠ (PX-8, PX-9 y PX-10) **deben fallar en la primera ejecución** de la fase 3, y todos los demás deben pasar.

---

## Anexo B. Implementación (fase 3)

- Todos los casos son ✘ y se implementan en clases nuevas terminadas en `CdU39Test`, en el mismo paquete que la clase probada; no se cambia ningún test de otros casos de uso. Los «= ID» se implementan una vez y el caso que los implementa lo indica en su nombre.
- `@Nested` `EachUse`, `Pairwise` e `Integracion`; los ⚠ en métodos aparte (`posibleFalloPx8...`, `posibleFalloPx9...`, `posibleFalloPx10...`); `@DisplayName` con el id.
- Pairwise de CG y AG con `@CsvFileSource` en `cliente/src/test/resources/cdu39/` (`cg-pairwise.csv` y `ag-pairwise.csv`, sin los casos «=»); CD, CC y VD con `@CsvSource`.
- **`@TempDir` en todas las pruebas que tocan el disco.** Los destinos se construyen siempre con `T.resolve(...)`; ninguna ruta es relativa. D9 usa `T.getRoot()`, que se rechaza antes de escribir.
- **E3 según el sistema operativo** (con `Assumptions`): en Windows, el fichero final con el atributo de solo lectura; en POSIX, la carpeta `T/bloqueada` sin permiso de escritura, y se omite si el usuario es root (los permisos no le afectan). Al terminar se devuelven los permisos para que JUnit pueda borrar `T`.
- **Tabla de clases de test:**

| Clase de test | Módulo | Unidades |
|---|---|---|
| `ControladorGuardarInformeLocalImplCdU39Test` | cliente | CG, CD, CC, IT (integración) |
| `AlmacenInformesLocalJsonCdU39Test` | cliente | AG |
| `VentanaGuardarInformeLocalCdU39Test` | cliente | VD, VT, VS, VR, VB |

- Auxiliares: una vista falsa y un almacén falso dentro de la clase de test del controlador; la ventana con `JavaFxEnTests` y un `Stage`, como `VentanaCrearInformeCdU16Test`.

### JaCoCo en rutas con caracteres no ASCII

Como en los casos de uso anteriores, la cobertura se mide en una copia del proyecto en una ruta sin `º`.

---

## Anexo C. Resultados de la ejecución

### Primera ejecución: fallos encontrados

Con el código tal como quedó en la fase 1, `mvn -pl cliente test -Dtest='*CdU39Test'` (fase 3):

| Clase de test | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| `ControladorGuardarInformeLocalImplCdU39Test` | 93 (88 T.4 y 5 IT) | 93 | 0 | 0 |
| `AlmacenInformesLocalJsonCdU39Test` | 40 | 39 | 1 | 0 |
| `VentanaGuardarInformeLocalCdU39Test` | 46 | 33 | 13 | 0 |
| **Total** | **179** (174 casos ✘ y 5 IT) | **165** | **14** | **0** |

E3 se ejecutó con el fichero de solo lectura (Windows) y no se omitió. Fallaron los 12 casos ⚠ y dos más que el diseño no esperaba:

| Código | Casos que fallaron | Qué hacía el código |
|---|---|---|
| PX-8 | 6: VD-PW-13, 14, 17, 18, 21 y 22 | Devolvía 2026-02-28 para `29/02/2026`, 2028-02-29 para `30/02/2028` y 2026-04-30 para `31/04/2026`; al confirmar, el campo pasaba a mostrar la fecha corregida |
| PX-10 | 5: VD-PW-08, 10, 28, 32 y 34 (y 14, 18 y 22, que ya fallaban por PX-8) | Al confirmar, el campo quedaba vacío (`""`) en lugar de conservar lo escrito |
| PX-9 | 1: VR-EU-03 | Tras `limpiar()`, el campo seguía mostrando `29/02/2028` |
| PX-11 (nuevo) | 1: AG-EU-09 | Con la carpeta `T/carpeta` como destino, escribió `T/carpeta.json` y devolvió éxito, sin `ErrorGuardadoLocalException` |
| — (oráculo) | 1: VD-PW-06 | Ver «Correcciones de los oráculos» |

### Correcciones de los oráculos (no del código)

- **VD-PW-06 dependía del día de la ejecución.** El diseño (apartado 7.4) decía que, al confirmar ` 10/12/2026 `, el campo pierde los espacios. JavaFX solo repinta el campo cuando el valor cambia, y el campo empieza con la fecha de hoy: la fase 3 se ejecutó el 10/12/2026, así que el valor no cambió y el texto se quedó con los espacios. El código no tiene fallo (la fecha devuelta, 2026-12-10, era correcta). Se mantiene la comprobación del texto, pero ahora **todos los casos VD ponen antes el campo a 01/01/2020** (`setValue`), de modo que confirmar siempre cambia el valor y el resultado no depende del día.
- **D6 en la fase 3.** El diseño dice que D6 es la propia carpeta de trabajo `T`. Al implementar AG-EU-09 se vio que, si el almacén le añadía la extensión (PX-11), escribiría `T.json` **fuera** de `@TempDir`; por eso en la fase 3 D6 fue la subcarpeta `T/carpeta`. Con PX-11 corregido, D6 vuelve a ser `T`, como en el diseño, y no se escribe nada.

### Fallos corregidos

Solo se ha cambiado código de las clases del CdU39 (`VentanaGuardarInformeLocal` y `AlmacenInformesLocalJson`). El CdU16 no se toca.

| Código | Por qué se corrige | Corrección | Casos que ahora pasan |
|---|---|---|---|
| PX-8 | Un informe clínico no puede cambiar de fecha sin que el médico lo vea | `FORMATO_FECHA` pasa a `dd/MM/uuuu` con `ResolverStyle.STRICT` (con `yyyy`, STRICT exigiría la era). Lo usan `obtenerFecha` y `ConversorFecha` | VD-PW-13, 14, 17, 18, 21 y 22 |
| PX-10 | El aviso A2 no se podía alcanzar desde la ventana real y el médico perdía lo escrito | `ConversorFecha.fromString` recuerda el texto no válido durante el evento que lo confirma (se olvida con `Platform.runLater`), y un listener del texto del editor lo repone si el skin de JavaFX vacía el campo con el valor null. Se probaron antes dos alternativas: devolver el texto desde `toString(null)` no sirve (el skin pone `""` siempre que el valor es null, sin consultar el conversor) y lanzar la excepción desde `fromString` conserva el texto pero deja una excepción sin capturar en el hilo de JavaFX al perder el foco | VD-PW-08, 10, 14, 18, 22, 28, 32 y 34 |
| PX-9 | `limpiar` debe dejar la fecha de hoy | Además de `setValue(hoy)`, escribe la fecha de hoy en el editor | VR-EU-03 |
| PX-11 | Un destino que es una carpeta no se puede convertir en otro fichero | `rutaFinal` rechaza el destino si es una carpeta **antes** de añadir `.json` | AG-EU-09 (con `T`) y AG-EU-19 (caso nuevo) |

### Fallos sin corregir: tests desactivados

Ninguno. El CdU39 no tiene ningún test con `@Disabled`.

### Qué cambia la corrección en el diseño

Los apartados 1 a 10 describen el código de la fase 1. Lo que cambia es esto:

**AG (PX-11).** En 1.2, a3 pasa a ser `nombre == null || Files.isDirectory(absoluta)`: se rechaza la raíz o una carpeta antes de añadir la extensión. a5 sigue existiendo, pero ahora solo es true si el destino no es una carpeta y el nombre con `.json` sí lo es; para eso se añade D16 (`T/sub`, con `T/sub.json` carpeta). AG-EU-09 y AG-EU-10 dan ahora true en a3, no en a5.

| Id | Objetivo | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| AG-EU-19 = AG-DC-05 (true) | PX-11: el nombre con `.json` es una carpeta | I1 D16 E1 | ERROR(carpeta) | ✔ `AlmacenInformesLocalJsonCdU39Test.destinos` |

MC/DC de a3, `nombre == null || Files.isDirectory(absoluta)` (A sin nombre, B es carpeta):

| Id | Fila (A, B) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| AG-MC-04 | (true, –): domina A | I1 D9 E1 | ERROR(carpeta) | = AG-EU-12 |
| AG-MC-05 | (false, true): domina B | I1 D6 E1 | ERROR(carpeta) | = AG-EU-09 |
| AG-MC-06 | (false, false) | I1 D1 E1 | OK(informe.json) | = AG-EU-01 |

**VD (PX-8, PX-9 y PX-10).** En 1.3, el formato es `dd/MM/uuuu` estricto; `limpiar` escribe también la fecha de hoy en el editor; y hay una decisión nueva en el listener del editor, v6: `ahora.isEmpty() && textoNoValido != null && valor == null` → reponer el texto.

| Id | Fila (A texto vacío, B hay texto no válido, C valor null) | Entradas | Resultado esperado | Test actual |
|---|---|---|---|---|
| VD-MC-04 | (false, –, –): domina A | T1 C1 (se escribe texto) | F(2026-12-10) | = VD-PW-01 |
| VD-MC-05 | (true, false, –): domina B | T2 C2 | NULO, campo vacío | = VD-PW-04 |
| VD-MC-06 | (true, true, false): domina C | — | — | imposible |
| VD-MC-07 | (true, true, true) | T4 C2 | NULO+TEXTO | = VD-PW-08 |

VD-MC-06 es imposible: el texto no válido solo se recuerda cuando `fromString` devuelve null, y ese null es el valor que JavaFX pone a continuación.

Con esto, el diseño gana un caso de each use (AG-EU-19); los casos de MC/DC repiten entradas o son imposibles.

### Surefire (segunda ejecución)

Pruebas del CdU39 (`mvn -pl cliente test -Dtest='*CdU39Test'`): **180 ejecutadas, 180 pasan, 0 fallan, 0 omitidas**.

| Clase de test | Primera ejecución | Fallan | Ejecución final | Fallan |
|---|---|---|---|---|
| `ControladorGuardarInformeLocalImplCdU39Test` | 93 | 0 | 93 | 0 |
| `AlmacenInformesLocalJsonCdU39Test` | 40 | 1 (PX-11) | 41 | 0 |
| `VentanaGuardarInformeLocalCdU39Test` | 46 | 13 (12 ⚠ y VD-PW-06) | 46 | 0 |
| **Total** | **179** | **14** | **180** | **0** |

`mvn test` completo (los dos módulos), para comprobar que no se ha roto nada de otros CdU:

| Módulo | Ejecutados | Pasan | Fallan | Omitidos |
|---|---|---|---|---|
| servidor | 3939 | 3922 | 0 | 17 |
| cliente | 3073 | 3073 | 0 | 0 |

Los 17 omitidos son del servidor y son tests de otros CdU desactivados con `@Disabled` en sus anexos C; ninguno es del CdU39. Resultado: BUILD SUCCESS.

### JaCoCo (segunda ejecución, copia sin `º`)

Cobertura que dan **solo los tests del CdU39** (`mvn -pl cliente clean test jacoco:report -Dtest='*CdU39Test'`).

| Clase | Instrucciones | LINE | BRANCH | Criterio A.3 (instrucciones / ramas) |
|---|---|---|---|---|
| `ControladorGuardarInformeLocalImpl` (crítica) | 218/218 (100 %) | 58/58 (100 %) | 22/22 (100 %) | 100 % / 100 %: **se cumple** |
| `AlmacenInformesLocalJson` (crítica) | 193/248 (77,8 %) | 46/60 (76,7 %) | 18/30 (60,0 %) | ≥ 90 % / ≥ 85 %: **no se cumple** |
| `VentanaGuardarInformeLocal` (con `ConversorFecha`) | 524/602 (87,0 %) | 128/145 (88,3 %) | 14/20 (70,0 %) | ≥ 85 % / ≥ 90 %: instrucciones sí, **ramas no** |
| `ErrorGuardadoLocalException` | 5/5 (100 %) | 2/2 (100 %) | sin ramas | 100 %: **se cumple** |

Todo lo que falta está excluido en el apartado 2 o es una fila imposible; no queda sin cubrir ninguna decisión que se pueda provocar:

- **`AlmacenInformesLocalJson`** (14 líneas y 12 ramas): el `catch` de `rutaFinal` y el de `serializar`; el movimiento no atómico (a8); en `motivo`, las ramas de `InvalidPathException`, `SecurityException`, «otra excepción» y `FileSystemException` sin razón (6 líneas, 10 ramas); el `catch` de `borrarSinFallar`; la rama imposible `carpeta == null` de a6; y a10 true, que en Windows no se alcanza (E3 falla al mover, con el temporal ya creado; en POSIX falla al crearlo).
- **`VentanaGuardarInformeLocal`** (17 líneas y 6 ramas): `abrirSelector` (el `FileChooser`, 9 líneas y 4 ramas), `mostrarExito`, `mostrarError` y `mostrarDialogo` (8 líneas), y las dos filas imposibles (VD-MC-01 en `fromString` y VD-MC-06 en el listener).

**Comparación con el anexo A.3.** El criterio del controlador se cumple. En el almacén y en las ramas de la ventana la estimación del diseño fue optimista: no contó cuántas instrucciones y ramas tienen el método `motivo` y `abrirSelector`, que ya estaban excluidos. Llegar al criterio obligaría a provocar excepciones que no se pueden provocar con el sistema de ficheros real (haría falta un doble del disco o del `FileChooser`), así que se propone dejar el criterio como cumplido «salvo exclusiones» y no añadir código solo para las pruebas.
