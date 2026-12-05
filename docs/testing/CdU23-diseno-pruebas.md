# CdU23 · Modificar paciente: diseño de las pruebas

Requisito: RF-16, el personal administrativo modifica pacientes (RF-15 incluye alta, modificación y baja). Prioridad 3.
Metodología: ISO II, T.4 Gestión de Testing, con `CdU22-diseno-pruebas.md` como referencia. Todos los datos son ficticios (RGPD).

**Relación con el CdU22.** La modificación aplica las mismas reglas y mensajes que el alta (`ServicioPacientesImpl`): nombre, apellidos y fecha de nacimiento obligatorios, fecha no posterior a hoy y teléfono opcional de 9 dígitos. El DNI no se modifica: es la clave del paciente y va en la ruta.

**Cómo leer las tablas:** igual que en `CdU17-diseno-pruebas.md`. Unidades: `SM` servicio (`modificar`), `SC` servicio (`consultar`), `SK` constructores; `MA` y `YA` `actualizar` del repositorio en memoria y MySQL; `CM` controlador del servidor, `CK` su constructor; `CH` cliente HTTP, `RT` su `ruta`, `CU` su constructor; `CB` y `CG` controlador del cliente (`buscar` y `guardar`), `CC` su constructor; `VM` `obtenerDatos`, `VD` `obtenerDni`, `VP` `mostrarPaciente`, `VL` `limpiar` y `VB` botones de la ventana.

---

## 1. Pseudocódigo

### 1.1 `ServicioModificacionPacientesImpl`

```
consultar(dni)
    d1: si dni es null o está en blanco -> DatosInvalidosException("El campo dni ...")
    dni <- recortado y en mayúsculas
    d2: si no existe -> PacienteNoEncontradoException
    devolver el paciente

modificar(dni, datos)
    d1 sobre dni; dni <- recortado y en mayúsculas
    d3: si datos es null -> DatosInvalidosException
    d4: nombre y d5: apellidos obligatorios (null o en blanco) -> DatosInvalidosException(campo)
    d6: fecha null -> DatosInvalidosException; d7: fecha posterior a hoy -> DatosInvalidosException
    d8: teléfono null o en blanco -> null; si no, recortado y d9: si no son 9 dígitos -> DatosInvalidosException
    d2: si no existe -> PacienteNoEncontradoException
    paciente <- (dni, nombre y apellidos recortados, fecha, teléfono)
    repositorio.actualizar(paciente)       // MySQL: 0 filas -> PacienteNoEncontradoException
    devolver paciente
```

### 1.2 Controladores

```
ControladorModificacionPacientes.consultar / modificar
    correcto -> (true, false, mensaje, paciente)
    PacienteNoEncontradoException -> (false, true, mensaje, null)       // la ruta responde 404
    DatosInvalidosException -> (false, false, mensaje, null)              // 400
    otra RuntimeException -> (false, false, ERROR_INTERNO, null)          // 400, sin detalles

ControladorModificarPacienteImpl (cliente)
    buscar(): olvida el paciente anterior; sin DNI -> aviso; consultar; si correcto con paciente ->
              mostrarPaciente y recordar el DNI; si no -> mostrarError; sin respuesta o EC -> sin conexión
    guardar(): d10: si no se ha buscado o el DNI escrito es otro (sin distinguir mayúsculas) -> aviso;
               d11: datos null -> aviso; modificar; correcto -> mostrarExito;
               d12: no encontrado -> olvidar el paciente y mostrarError; si no -> mostrarError
```

### 1.3 Ventana

```
obtenerDni(): texto recortado, o null si está vacío
obtenerDatos(): d13: si nombre, apellidos o fecha (recortados) están vacíos -> null;
                si la fecha no es dd/mm/aaaa válida -> null; si no -> datos (teléfono recortado)
```

---

## 2. Unidades de prueba

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioModificacionPacientesImpl` (**método crítico**) | `modificar` / `consultar` / constructores | SM / SC / SK |
| servidor | `PacienteRepositorioEnMemoria`, `PacienteRepositorioMySql` | `actualizar` | MA / YA |
| servidor | `ControladorModificacionPacientes` | `consultar` y `modificar` / constructor | CM / CK |
| cliente | `ClienteModificacionPacientesHttp` | `consultar` y `modificar` / `ruta` / constructores | CH / RT / CU |
| cliente | `ControladorModificarPacienteImpl` | `buscar` / `guardar` / constructor | CB / CG / CC |
| cliente | `VentanaModificarPaciente` | `obtenerDatos` / `obtenerDni` / `mostrarPaciente` / `limpiar` / botones | VM / VD / VP / VL / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces y records (`DatosModificacionPaciente`, `DatosPaciente`, `ResultadoPaciente`, `PacienteNoEncontradoException`) | Sin lógica. |
| `RutasModificacionPacientes` | Integración (Javalin + HTTP). Tiene `RutasModificacionPacientesTest` (7 tests: consultar existente y no existente, modificar correcto, datos no válidos, no existente, JSON mal formado y cuerpo `null`). |
| `VentanaModificarPaciente.mostrarExito` y `mostrarError` | Abren un `Alert` con `showAndWait`, que bloquea. |
| `Servidor`, `AplicacionCliente` | Arranque común a todos los casos de uso. |

---

## 3. Variables

| Unidad | Parámetros | Estado |
|---|---|---|
| SM | `dni` (D), `datos`: nombre (N), apellidos (A), fecha (F), teléfono (T) | repositorio (R) con el paciente `12345678Z` (Ana Pérez Ruiz, 02/03/1985, 600000000); reloj fijo 05/12/2026 |
| SC | `dni` (D) | repositorio (R1 o R2) |
| MA / YA | paciente (existente, inexistente, sin teléfono, null) | lista / respuesta de la base de datos (B) |
| CM | operación, parámetros (J) | respuesta del servicio (S) |
| CH | operación | respuesta del servidor (H) |
| CB / CG | — | DNI y datos de la vista, paciente buscado, respuesta del cliente (K / M) |
| VM | — | texto del nombre, apellidos (X), fecha (Z) y teléfono (X) |

---

## 4. Valores de prueba

**Valores límite: variante ligera.** Los textos solo tienen el límite «vacío / con texto» (N2 de 1 carácter). El teléfono tiene longitud exacta: 9 dígitos (válido) y sus adyacentes 8 y 10. La fecha tiene el límite «hoy» (válido) y «mañana» (no válido).

### 4.1 SM y SC

| Variable | Clase | Valor | Técnica |
|---|---|---|---|
| dni | existe / en minúscula / con espacios | **D1** `12345678Z`; **D2** `12345678z`; **D3** `␣12345678Z␣` | CE, CJ |
| dni | no existe | **D4** `00000000T` | CE |
| dni | vacío / en blanco / ausente | **D5**; **D6**; **D7** null | CE, CJ |
| nombre | texto / 1 carácter / con espacios | **N1** `Lucía`; **N2** `L`; **N3** `␣Lucía␣` | CE, VL, CJ |
| nombre | vacío / en blanco / ausente | **N4**; **N5**; **N6** null | CE, CJ |
| apellidos | texto / vacío / en blanco / ausente | **A1** `García López`; **A2**; **A3**; **A4** null | CE, CJ |
| fecha | pasada / hoy / muy antigua | **F1** 10/05/1990; **F2** 05/12/2026; **F5** 01/01/1900 | CE, VL, CJ |
| fecha | mañana / ausente | **F3** 06/12/2026; **F4** null | VL, CE |
| teléfono | 9 dígitos / con espacios | **T1** `600111222`; **T8** `␣600111222␣` | CE, CJ |
| teléfono | ausente / vacío / en blanco (opcional: queda null) | **T2** null; **T3**; **T4** | CE |
| teléfono | 8 / 10 dígitos / con letra | **T5** `60011122`; **T6** `6001112223`; **T7** `60011122a` | VL, CJ |
| repositorio | normal / falla al buscar / falla al actualizar / borrado entre medias | **R1**; **R2**; **R3** `IllegalStateException`; **R4** `actualizar` lanza `PacienteNoEncontradoException` | CE, CJ |

Salidas: `OK` (paciente modificado con los datos recortados y el DNI en mayúsculas; **PC1**: el repositorio lo tiene así), `DI(campo)` (`DatosInvalidosException` cuyo mensaje empieza por «El campo <campo>»), `NE` (`PacienteNoEncontradoException`), `ISE`. Salvo en OK, **PC2**: el paciente queda como estaba.

### 4.2 MA e YA · `actualizar`

MA: existente → sustituido; inexistente → `PacienteNoEncontradoException` sin añadirlo; repositorio vacío; null → `NullPointerException`. YA: **U1** completo / **U2** sin teléfono / null × **B1** 1 fila, **B2** 0 filas (`PacienteNoEncontradoException`), **B3** `SQLException` (`IllegalStateException` con la causa).

### 4.3 CM

Operación (consultar / modificar) × **J1** parámetros / **J2** null × **S1** correcto, **S2** `DatosInvalidosException`, **S3** `PacienteNoEncontradoException`, **S4** `IllegalStateException`, **S5** `NullPointerException` (CJ): 20 casos.

### 4.4 CH, RT y CU

Operación × **H1** 200 correcto; **H2** 400 rechazo; **H3** 404 no encontrado; **H4** 500 texto; **H5** vacío; **H6** `null`; **H7** `{"otro":1}`; **H8** `IOException`; **H9** `InterruptedException`. Sin DNI o sin datos: `IllegalArgumentException` sin enviar nada. RT: `12345678Z`, con espacio, `../admin` (no puede salir de `/pacientes/`), vacío. CU: URL sin barra, con una, con varias, null, `http://servidor malo` y `localhost:7070` (error de comunicación al enviar) × `http` presente o null.

### 4.5 CB y CG

Buscar: **K1** paciente, **K2** rechazo, **K3** no encontrado, **K4** sin conexión, **K5** null, **K6** correcto sin paciente (CJ); sin DNI. Guardar: tras buscar × **M1** correcto, **M2** rechazo, **M3** no encontrado, **M4** sin conexión, **M5** null; sin haber buscado; datos incompletos; DNI cambiado o borrado tras buscar. Conjetura de errores: DNI que solo cambia de minúscula a mayúscula, volver a buscar tras «no encontrado», búsqueda fallida que anula la anterior y guardar dos veces seguidas.

### 4.6 VM

Nombre y apellidos: **X1** texto, **X2** vacío, **X3** con espacios, **X4** solo espacios. Fecha: **Z1** `10/05/1990`, **Z2** vacía, **Z3** `1990-05-10` (otro formato), **Z4** `31/02/1990` (no existe), **Z5** con espacios. Teléfono: X1 a X4 (opcional). `DATOS` solo si nombre y apellidos son X1 o X3 y la fecha es Z1 o Z5.

---

## 5. Número máximo de casos

| Unidad | Cálculo | Casos |
|---|---|---|
| SM | 7 (D) × 6 (N) × 4 (A) × 5 (F) × 8 (T) × 4 (R) | 26.880 |
| SC | 7 × 2 | 14 |
| CM | 2 × 2 × 5 | 20 |
| CH | 2 × 9 | 18 |
| VM | 4 × 4 × 5 × 4 | 320 |

---

## 6. Each use

### 6.1 SM

| Id | Entradas | Resultado | Post. |
|---|---|---|---|
| SM-EU-01 | D1 N1 A1 F1 T1 R1 | OK | PC1 |
| SM-EU-02 | D2 N2 A1 F2 T2 R1 | OK | PC1 |
| SM-EU-03 | D3 N3 A1 F5 T3 R1 | OK | PC1 |
| SM-EU-04 | D1 N1 A1 F1 T4 R1 | OK | PC1 |
| SM-EU-05 | D2 N2 A1 F2 T8 R1 | OK | PC1 |
| SM-EU-06 | D4 + base | NE | PC2 |
| SM-EU-07 / 08 / 09 | D5 / D6 / D7 + base | DI(dni) | PC2 |
| SM-EU-10 / 11 / 12 | N4 / N5 / N6 + base | DI(nombre) | PC2 |
| SM-EU-13 / 14 / 15 | A2 / A3 / A4 + base | DI(apellidos) | PC2 |
| SM-EU-16 / 17 | F3 / F4 + base | DI(fechaNacimiento) | PC2 |
| SM-EU-18 / 19 / 20 | T5 / T6 / T7 + base | DI(telefono) | PC2 |
| SM-EU-21 / 22 | R2 / R3 + base | ISE | PC2 |
| SM-EU-23 | R4 + base | NE | PC2 |
| SM-EU-24 | `datos` null | DI | PC2 |

Base: D1 N1 A1 F1 T1 R1. Los límites de la fecha se repiten como SM-VL-01 (hoy) y SM-VL-02 (mañana).

### 6.2 SC

Producto cartesiano D1 a D7 × R1 y R2 (SC-PW-01 a 14): D1 a D3 con R1 → el paciente; D4 con R1 → NE; D5 a D7 → DI(dni) con cualquier R; D1 a D4 con R2 → ISE.

### 6.3 Cliente

CB-PW-01 a 06 (K1 a K6), CB-EU-07 (sin DNI); CG-PW-01 a 05 (M1 a M5), CG-EU-06 a 08; CG-CJ-01 a 05.

---

## 7. Pairwise

### 7.1 SM

Algoritmo **IPO**, partiendo de T × D (8 × 7 = 56 casos, el mínimo posible). Un programa auxiliar ha construido la tabla y ha comprobado los **475 pares**: **56 casos**, sin que falte ninguno. Modelo PICT: `CdU23-SM.pict.txt`; semilla: `CdU23-SM.semilla.txt`. Como los datos se validan antes de buscar al paciente, casi todos los casos acaban en DI; por eso each use (6.1) prueba cada valor inválido por separado.

| Id | D | N | A | F | T | R | Resultado esperado |
|---|---|---|---|---|---|---|---|
| SM-PW-01 | D1 | N1 | A1 | F1 | T1 | R1 | OK |
| SM-PW-02 | D2 | N2 | A2 | F2 | T1 | R2 | DI(apellidos) |
| SM-PW-03 | D3 | N3 | A3 | F3 | T1 | R3 | DI(apellidos, fechaNacimiento) |
| SM-PW-04 | D4 | N4 | A4 | F4 | T1 | R4 | DI(nombre, apellidos, fechaNacimiento) |
| SM-PW-05 | D5 | N5 | A1 | F5 | T1 | R2 | DI(dni, nombre) |
| SM-PW-06 | D6 | N6 | A2 | F1 | T1 | R3 | DI(dni, nombre, apellidos) |
| SM-PW-07 | D7 | N1 | A3 | F2 | T1 | R4 | DI(dni, apellidos) |
| SM-PW-08 | D1 | N2 | A4 | F3 | T2 | R4 | DI(apellidos, fechaNacimiento) |
| SM-PW-09 | D2 | N3 | A1 | F4 | T2 | R1 | DI(fechaNacimiento) |
| SM-PW-10 | D3 | N4 | A2 | F5 | T2 | R1 | DI(nombre, apellidos) |
| SM-PW-11 | D4 | N5 | A3 | F1 | T2 | R2 | DI(nombre, apellidos) |
| SM-PW-12 | D5 | N6 | A4 | F2 | T2 | R1 | DI(dni, nombre, apellidos) |
| SM-PW-13 | D6 | N1 | A1 | F3 | T2 | R2 | DI(dni, fechaNacimiento) |
| SM-PW-14 | D7 | N2 | A2 | F4 | T2 | R3 | DI(dni, apellidos, fechaNacimiento) |
| SM-PW-15 | D1 | N3 | A3 | F5 | T3 | R3 | DI(apellidos) |
| SM-PW-16 | D2 | N4 | A4 | F1 | T3 | R4 | DI(nombre, apellidos) |
| SM-PW-17 | D3 | N5 | A1 | F2 | T3 | R3 | DI(nombre) |
| SM-PW-18 | D4 | N6 | A2 | F3 | T3 | R1 | DI(nombre, apellidos, fechaNacimiento) |
| SM-PW-19 | D5 | N1 | A3 | F4 | T3 | R3 | DI(dni, apellidos, fechaNacimiento) |
| SM-PW-20 | D6 | N2 | A4 | F5 | T3 | R4 | DI(dni, apellidos) |
| SM-PW-21 | D7 | N3 | A4 | F1 | T3 | R2 | DI(dni, apellidos) |
| SM-PW-22 | D1 | N4 | A2 | F2 | T4 | R2 | DI(nombre, apellidos) |
| SM-PW-23 | D2 | N5 | A3 | F3 | T4 | R1 | DI(nombre, apellidos, fechaNacimiento) |
| SM-PW-24 | D3 | N6 | A4 | F4 | T4 | R4 | DI(nombre, apellidos, fechaNacimiento) |
| SM-PW-25 | D4 | N1 | A1 | F5 | T4 | R3 | NE |
| SM-PW-26 | D5 | N2 | A2 | F1 | T4 | R4 | DI(dni, apellidos) |
| SM-PW-27 | D6 | N3 | A3 | F2 | T4 | R1 | DI(dni, apellidos) |
| SM-PW-28 | D7 | N4 | A1 | F3 | T4 | R4 | DI(dni, nombre, fechaNacimiento) |
| SM-PW-29 | D1 | N5 | A2 | F4 | T5 | R2 | DI(nombre, apellidos, fechaNacimiento, telefono) |
| SM-PW-30 | D2 | N6 | A1 | F5 | T5 | R3 | DI(nombre, telefono) |
| SM-PW-31 | D3 | N1 | A4 | F1 | T5 | R3 | DI(apellidos, telefono) |
| SM-PW-32 | D4 | N2 | A3 | F2 | T5 | R1 | DI(apellidos, telefono) |
| SM-PW-33 | D5 | N3 | A2 | F3 | T5 | R4 | DI(dni, apellidos, fechaNacimiento, telefono) |
| SM-PW-34 | D6 | N4 | A3 | F4 | T5 | R3 | DI(dni, nombre, apellidos, fechaNacimiento, telefono) |
| SM-PW-35 | D7 | N5 | A4 | F5 | T5 | R1 | DI(dni, nombre, apellidos, telefono) |
| SM-PW-36 | D1 | N6 | A3 | F1 | T6 | R2 | DI(nombre, apellidos, telefono) |
| SM-PW-37 | D2 | N1 | A2 | F2 | T6 | R1 | DI(apellidos, telefono) |
| SM-PW-38 | D3 | N2 | A1 | F3 | T6 | R2 | DI(fechaNacimiento, telefono) |
| SM-PW-39 | D4 | N3 | A4 | F4 | T6 | R3 | DI(apellidos, fechaNacimiento, telefono) |
| SM-PW-40 | D5 | N4 | A4 | F5 | T6 | R4 | DI(dni, nombre, apellidos, telefono) |
| SM-PW-41 | D6 | N5 | A1 | F1 | T6 | R4 | DI(dni, nombre, telefono) |
| SM-PW-42 | D7 | N6 | A2 | F2 | T6 | R2 | DI(dni, nombre, apellidos, telefono) |
| SM-PW-43 | D1 | N1 | A3 | F3 | T7 | R3 | DI(apellidos, fechaNacimiento, telefono) |
| SM-PW-44 | D2 | N2 | A4 | F4 | T7 | R4 | DI(apellidos, fechaNacimiento, telefono) |
| SM-PW-45 | D3 | N3 | A1 | F5 | T7 | R1 | DI(telefono) |
| SM-PW-46 | D4 | N4 | A2 | F1 | T7 | R2 | DI(nombre, apellidos, telefono) |
| SM-PW-47 | D5 | N5 | A3 | F2 | T7 | R3 | DI(dni, nombre, apellidos, telefono) |
| SM-PW-48 | D6 | N6 | A4 | F3 | T7 | R4 | DI(dni, nombre, apellidos, fechaNacimiento, telefono) |
| SM-PW-49 | D7 | N1 | A1 | F4 | T7 | R1 | DI(dni, fechaNacimiento, telefono) |
| SM-PW-50 | D1 | N2 | A2 | F5 | T8 | R2 | DI(apellidos) |
| SM-PW-51 | D2 | N3 | A3 | F1 | T8 | R3 | DI(apellidos) |
| SM-PW-52 | D3 | N4 | A4 | F2 | T8 | R4 | DI(nombre, apellidos) |
| SM-PW-53 | D4 | N5 | A1 | F3 | T8 | R1 | DI(nombre, fechaNacimiento) |
| SM-PW-54 | D5 | N6 | A2 | F4 | T8 | R2 | DI(dni, nombre, apellidos, fechaNacimiento) |
| SM-PW-55 | D6 | N1 | A3 | F5 | T8 | R3 | DI(dni, apellidos) |
| SM-PW-56 | D7 | N2 | A4 | F1 | T8 | R4 | DI(dni, apellidos) |

### 7.2 Producto cartesiano

MA (4 casos), YA (U1, U2 y null × B1, B2 y B3: YA-PW-01 a 08), CM (20 casos) y CH (18 casos más los 3 sin DNI o sin datos).

### 7.3 VM

IPO partiendo de fecha × nombre (5 × 4 = 20 casos, el mínimo). Los **108 pares** quedan cubiertos con **20 casos**. Semilla: `CdU23-VM.semilla.txt`.

| Id | nombre | apellidos | fecha | teléfono | Resultado esperado |
|---|---|---|---|---|---|
| VM-PW-01 | X1 | X1 | Z1 | X1 | DATOS |
| VM-PW-02 | X2 | X2 | Z1 | X2 | NULO |
| VM-PW-03 | X3 | X3 | Z1 | X3 | DATOS |
| VM-PW-04 | X4 | X4 | Z1 | X4 | NULO |
| VM-PW-05 | X1 | X2 | Z2 | X3 | NULO |
| VM-PW-06 | X2 | X1 | Z2 | X4 | NULO |
| VM-PW-07 | X3 | X4 | Z2 | X1 | NULO |
| VM-PW-08 | X4 | X3 | Z2 | X2 | NULO |
| VM-PW-09 | X1 | X3 | Z3 | X4 | NULO |
| VM-PW-10 | X2 | X4 | Z3 | X3 | NULO |
| VM-PW-11 | X3 | X1 | Z3 | X2 | NULO |
| VM-PW-12 | X4 | X2 | Z3 | X1 | NULO |
| VM-PW-13 | X1 | X4 | Z4 | X2 | NULO |
| VM-PW-14 | X2 | X3 | Z4 | X1 | NULO |
| VM-PW-15 | X3 | X2 | Z4 | X4 | NULO |
| VM-PW-16 | X4 | X1 | Z4 | X3 | NULO |
| VM-PW-17 | X1 | X1 | Z5 | X1 | DATOS |
| VM-PW-18 | X2 | X2 | Z5 | X2 | NULO |
| VM-PW-19 | X3 | X3 | Z5 | X3 | DATOS |
| VM-PW-20 | X4 | X4 | Z5 | X4 | NULO |

---

## 8. Cobertura de decisiones

| Decisión | Verdadera | Falsa |
|---|---|---|
| d1 DNI vacío | SM-EU-07 | SM-EU-01 |
| d2 no existe | SM-EU-06 | SM-EU-01 |
| d3 datos null | SM-EU-24 | SM-EU-01 |
| d4 / d5 nombre / apellidos vacíos | SM-EU-10 / 13 | SM-EU-01 |
| d6 / d7 fecha null / futura | SM-EU-17 / 16 | SM-EU-01 |
| d8 teléfono vacío | SM-EU-02 | SM-EU-01 |
| d9 teléfono no válido | SM-EU-18 | SM-EU-01 |
| d10 sin buscar o DNI cambiado | CG-EU-06 y 08 | CG-PW-01 |
| d11 datos null (cliente) | CG-EU-07 | CG-PW-01 |
| d12 no encontrado al guardar | CG-PW-03 | CG-PW-02 |
| d13 campo obligatorio vacío (ventana) | VM-EU-02 | VM-EU-01 |

## 9. MC/DC

**d4 `nombre == null || nombre.isBlank()`** (igual en d1 y d5): SM-MC-01 (A=V) = SM-EU-12; SM-MC-02 (A=F, B=V) = SM-EU-11; SM-MC-03 (F, F) = SM-EU-01.

**d13 `nombre vacío || apellidos vacíos || fecha vacía`**: VM-MC-01 (V, F, F), VM-MC-02 (F, V, F), VM-MC-03 (F, F, V) y VM-MC-04 = VM-EU-01 (F, F, F). Cada condición cambia la decisión entre su caso y VM-MC-04.

---

## 10. Anexo A · Posibles fallos

No se ha encontrado ningún fallo. Con conjetura de errores se comprobó expresamente:
- que un paciente borrado mientras se modifica da «no encontrado» y no se crea de nuevo (SM-EU-23, MA-PW-02 e YA-PW-02);
- que un DNI con `../` no puede salir de `/pacientes/` en la URL (RT-EU-03);
- que no se pueden guardar los datos de un paciente distinto al buscado (CG-EU-08 y CG-CJ-05).

## 11. Dudas sobre el comportamiento esperado

1. ¿Debería poder corregirse el DNI si se escribió mal en el alta? Ahora mismo hay que dar de baja (CdU24) y volver a dar de alta.
2. El alta (CdU22) valida el formato del DNI; la modificación no lo hace, porque solo busca un paciente que ya existe. Con un DNI mal escrito, la respuesta es «no encontrado».

## 12. Anexo C · Resultados de la ejecución

| Módulo | Clase | Casos |
|---|---|---|
| servidor | `ServicioModificacionPacientesImplCdU23Test` | 98 |
| servidor | `PacienteRepositorioCdU23Test` | 12 |
| servidor | `ControladorModificacionPacientesCdU23Test` | 21 |
| cliente | `ClienteModificacionPacientesHttpCdU23Test` | 37 |
| cliente | `ControladorModificarPacienteImplCdU23Test` | 22 |
| cliente | `VentanaModificarPacienteCdU23Test` | 39 |
| | **Total** | **229** |

Además, `RutasModificacionPacientesTest` (7 tests de integración).

**Resultado:** `mvn verify` → ___ (completar con la ejecución).
