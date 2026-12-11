# CdU40 · Guardar imagen local: diseño de las pruebas

Origen: el CdU17 (Crear imagen) sin conexión con el servidor. Es el equivalente para imágenes del CdU39 (Guardar informe local).
Metodología: ISO II, T.4 Gestión de Testing, con `CdU39-diseno-pruebas.md` como referencia. Las reglas son las de la decisión D-032.
Solo afecta al cliente: no hay rutas REST ni cambios en el servidor.

**Unidades:**
- `AG`: `AlmacenImagenesLocalJson`, que escribe el fichero.
- `CG`: `ControladorGuardarImagenLocalImpl`, que valida y orquesta.
- `VG`: `VentanaGuardarImagenLocal`.

---

## 1. Pseudocódigo

```
guardarImagen()
    datos <- normalizar(vista.obtenerDatos())      (textos recortados, nunca null)
    d1: falta informe, DNI, médico, tipo de prueba o fichero -> "Faltan campos obligatorios: ..."
    d2: DNI sin 8 dígitos y letra de control correcta         -> "El DNI del paciente no es válido."
    d3: el fichero no se ha podido leer (contenido null)      -> "No se pudo leer el fichero de la imagen."
    d4: el fichero está vacío                                 -> "El fichero de la imagen está vacío."
    d5: formato no permitido (.dcm .png .jpg .jpeg, con nombre delante) -> "Formato no permitido..."
    destino <- vista.elegirDestino("imagen-local-<hoy>.json")
        d6: ruta no representable -> "No se pudo guardar la imagen: la ruta elegida no es válida."
        d7: null (cancela)        -> nada
    d8: almacen.guardar(datos, destino) falla -> su mensaje (o uno genérico); se conserva el formulario
        si no -> "Imagen guardada en <ruta>." y se limpia el formulario

AlmacenImagenesLocalJson.guardar(datos, destino)
    d9:  destino null                         -> error
    d10: la ruta elegida es una carpeta       -> error (sin crear «carpeta.json»)
    d11: falta .json                          -> se añade
    d12: la carpeta del destino no existe     -> error
    escribe el JSON en un temporal de la misma carpeta y lo mueve encima del destino
```

---

## 2. Unidades de prueba

| Unidad | Clase de prueba | Técnicas |
|---|---|---|
| AG | `AlmacenImagenesLocalJsonCdU40Test` | Each use, conjetura de errores, decisiones |
| CG | `ControladorGuardarImagenLocalImplCdU40Test` | Clases de equivalencia, valores límite, each use, pairwise, decisiones, MC/DC |
| VG | `VentanaGuardarImagenLocalCdU40Test` | Each use |

**Exclusiones justificadas:**
- Los diálogos de JavaFX (`FileChooser`, `Alert`) bloquean el hilo. En las pruebas, los selectores de ficheros se sustituyen con `usarSelectores`, y `mostrarExito`/`mostrarError` se comprueban a mano.

---

## 3. Variables y valores (CG)

| Variable | Válidos | Inválidos |
|---|---|---|
| Campos (N) | N1 completos | N2 falta uno, N3 faltan varios |
| DNI (D) | D1 `12345678Z` (también en minúscula) | D2 letra de control mal (`12345678A`), D3 formato mal (`1234Z`) |
| Fichero (F) | F1 `.png`, `.jpeg` en mayúsculas, `.dcm` | F2 no se puede leer, F3 vacío, F4 `.gif`, `.png` sin nombre, `png` sin punto |
| Destino (R) | R1 elegido | R2 cancelado, R3 ruta no representable |
| Almacén (A) | A1 guarda | A2 error al escribir |

**Valores límite del DNI:** 7, 8 y 9 dígitos; letra de control correcta e incorrecta (CG-VL-01 a CG-VL-06).

---

## 4. Número máximo de casos

| Unidad | Producto cartesiano | Pares | Casos usados |
|---|---|---|---|
| CG | 4 × 3 × 3 × 3 × 2 = 216 | 89 | 12 (pairwise, CG-PW) |

**Enmascaramiento:** el controlador valida en orden (campos, DNI, fichero, destino y almacén). Si falta un campo, el resto de variables no influye. Por eso cada valor inválido se prueba también solo, con el resto válido, en each use (CG-EU).

---

## 5. Casos de prueba

### 5.1 CG
- **CG-EU-01:** todo correcto. Se comprueba que:
  - el nombre propuesto es `imagen-local-2026-12-11.json` (reloj fijo, sin datos personales);
  - los datos se guardan recortados;
  - se muestra el mensaje de éxito y se limpia el formulario.
- **CG-EU-02 a CG-EU-06:** falta un campo cada vez (vacío, solo espacios o null).
- **CG-EU-07:** la vista no devuelve datos.
- **CG-VL-01 a CG-VL-06:** DNI.
- **CG-EU-08 a CG-EU-15:** fichero:
  - válidos: `.png`, `.JPEG`, `.dcm` de 1 byte;
  - inválidos: no legible, vacío, `.gif`, `.png` sin nombre, `png` sin punto.
- **CG-EU-16:** el médico cancela el diálogo de guardado.
- **CG-EU-17:** ruta no representable.
- **CG-EU-18, CG-EU-19:** error al escribir, con mensaje y sin él.
- **CG-EU-20:** constructores.
- **CG-PW-01 a CG-PW-12:** pairwise.

### 5.2 AG
- **AG-EU-01:** guarda y se lee igual (Base64, UTF-8 con tildes).
- **AG-EU-02 a AG-EU-05:** extensión (`imagen`, `imagen.json`, `imagen.JSON`, `imagen.png`).
- **AG-EU-06:** sobrescribe.
- **AG-EU-07:** destino o datos null.
- **AG-EU-08:** ruta relativa.

### 5.3 VG
- **VG-EU-01:** sin fichero.
- **VG-EU-02:** elegir la imagen y leer sus bytes.
- **VG-EU-03:** fichero borrado después de elegirlo.
- **VG-EU-04:** diálogo de guardado: nombre propuesto, ruta y cancelación.
- **VG-EU-05:** limpiar.
- **VG-EU-06:** botón Guardar.
- **VG-EU-07:** cancelar la elección de imagen.

---

## 6. Cobertura de decisiones

| Decisión | Verdadero | Falso |
|---|---|---|
| d1 faltan campos | CG-EU-02 a CG-EU-07 | CG-EU-01 |
| d2 DNI no válido | CG-PW-04, CG-PW-07 | CG-EU-01 |
| d3 no legible | CG-EU-11 | CG-EU-08 |
| d4 vacío | CG-EU-12 | CG-EU-08 |
| d5 formato | CG-EU-13 a CG-EU-15 | CG-EU-08 |
| d6 ruta no representable | CG-EU-17 | CG-EU-01 |
| d7 cancela | CG-EU-16 | CG-EU-01 |
| d8 error al guardar | CG-EU-18, CG-EU-19 | CG-EU-01 |
| d9 destino null | AG-EU-07 | AG-EU-01 |
| d10 carpeta | AG-CE-01, AG-CE-02 | AG-EU-01 |
| d11 falta `.json` | AG-EU-02, AG-EU-05 | AG-EU-03, AG-EU-04 |
| d12 carpeta inexistente | AG-CE-03 | AG-EU-01 |

---

## 7. MC/DC

**d5:** `nombre.endsWith(formato)` (A) `&& delante del formato hay algo` (B), para algún formato permitido

| Id | Nombre | A | B | Resultado |
|---|---|---|---|---|
| CG-EU-08 | `rodilla.png` | V | V | válido |
| CG-EU-14 | `.png` | V | F | no válido |
| CG-EU-13 | `torax.gif` | F | – | no válido |

**Mensaje de error del almacén:** `mensaje == null` (A) `|| mensaje en blanco` (B)

| Id | A | B | Resultado |
|---|---|---|---|
| CG-EU-18 | F | F | su mensaje |
| CG-EU-19 | F | V | mensaje genérico |

El caso A = V (mensaje null) no se puede dar con `ErrorGuardadoImagenLocalException`, porque siempre se crea con mensaje. Queda como protección.

---

## 8. Anexo A · Posibles fallos (conjetura de errores)

| Id | Fallo que se busca | Resultado |
|---|---|---|
| AG-CE-01 | Que una carpeta elegida como destino acabe en un fichero hermano «carpeta.json» | No falla |
| AG-CE-02 | Que se escriba encima de una carpeta llamada «imagen.json» | No falla |
| AG-CE-03 | Que se cree la carpeta que falta o se escriba fuera | No falla |
| AG-CE-04 | Que queden ficheros temporales | No falla |
| AG-CE-05 | Que una imagen grande (2 MB) se corte | No falla |
| AG-CE-06 a AG-CE-10 | Mensajes de error técnicos o vacíos para el médico | No falla |
| CG-EU-01 | Datos personales en el nombre propuesto (RGPD) | No falla |
| VG-EU-03 | Fichero borrado entre elegirlo y guardarlo | No falla (aviso «no se pudo leer») |

---

## 9. Anexo C · Resultados de la ejecución

| Clase | Casos | Resultado |
|---|---|---|
| `AlmacenImagenesLocalJsonCdU40Test` | 18 | Pasan |
| `ControladorGuardarImagenLocalImplCdU40Test` | 38 | Pasan |
| `VentanaGuardarImagenLocalCdU40Test` | 7 | Se ejecutan con `mvn verify` (necesitan JavaFX) |

Total: 63 casos del CdU40. Fallos encontrados: ninguno.

`mvn clean verify` → BUILD SUCCESS · cobertura de líneas del cliente: 85 %.

| Clase | Líneas | Ramas | Qué queda sin cubrir |
|---|---|---|---|
| `ControladorGuardarImagenLocalImpl` | 97 % | 97 % | El constructor con el reloj del sistema (las pruebas usan un reloj fijo) y el mensaje null del error, que no se puede dar (apartado 7) |
| `AlmacenImagenesLocalJson` | 80 % | 77 % | Errores del disco que no se pueden provocar en una prueba: que falle la escritura a mitad, que el sistema no admita mover de golpe (`ATOMIC_MOVE`), que no se pueda borrar el temporal o convertir a JSON |
| `VentanaGuardarImagenLocal` | 78 % | 60 % | Los diálogos de JavaFX (`FileChooser` y `Alert`), excluidos en el apartado 2 |
| `ErrorGuardadoImagenLocalException` | 100 % | sin ramas | — |
