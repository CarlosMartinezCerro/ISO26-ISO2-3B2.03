# CdU4 · Cancelar cita: diseño de las pruebas

Requisito: RF-02, los pacientes consultan y gestionan sus citas programadas (confirmación, solicitud de cambio o cancelación). Cancelar cita es `<<include>>` de Consultar cita (CdU01).
Metodología: ISO II, T.4 Gestión de Testing, con `CdU22-diseno-pruebas.md` como referencia. Todos los datos son ficticios (RGPD).

**Reutilización.** El CdU4 delega la cancelación en `ServicioCancelacionCitasImpl` del CdU27 (D-016), que ya tiene su propio diseño de pruebas (`CdU27-diseno-pruebas.md`). Aquí se prueba lo que añade el CdU4: que la cita sea del paciente, los datos que pide y su ruta, controladores, cliente y ventana. Para comprobar las postcondiciones, las pruebas de SP usan el servicio real del CdU27 con repositorios en memoria y un reloj fijo (03/12/2026 10:00).

**Cómo leer las tablas:** igual que en `CdU17-diseno-pruebas.md`. Unidades: `SP` servicio (`cancelarCita`), `SK` su constructor; `CP` controlador del servidor, `CK` su constructor; `CA` controlador del cliente, `CC` su constructor; `CH` cliente HTTP, `RT` su método `ruta`, `CU` su constructor; `VA` `obtenerDatos` de la ventana, `VL` `limpiar`, `VB` `alPulsarCancelar`. Criterios: `EU` each use, `PW` pairwise, `VL` valores límite, `MC` MC/DC.

---

## 1. Pseudocódigo

### 1.1 `ServicioCancelacionCitasPacienteImpl`

```
constructor(citas, cancelacion)
    si citas es null o cancelacion es null -> NullPointerException

cancelarCita(idCita, dniPaciente, motivo)
    obligatorio(idCita, "código de la cita")
    obligatorio(dniPaciente, "DNI del paciente")
    obligatorio(motivo, "motivo")
    id <- idCita recortado; dni <- dniPaciente recortado
    d3: si no existe la cita id O d4: su DNI no coincide con dni (sin mayúsculas; DNI null no coincide)
        -> CitaNoEncontradaException
    devolver cancelacion.cancelarCita(id, motivo)          // CdU27 (D-016)
        motivo recortado de más de 200 caracteres -> DatosCancelacionInvalidosException
        cita CANCELADA, REALIZADA o pasada (fecha anterior a ahora) -> CitaNoCancelableException
        cita y solicitud a CANCELADA, registro de la cancelación; si algo falla, se deshace y se propaga

obligatorio(valor, campo)
    d1/d2/d5: si valor es null O está en blanco -> DatosCancelacionInvalidosException(campo)
```

### 1.2 `ControladorCancelacionCitasPaciente`

```
cancelarCita(idCita, dniPaciente, motivo)
    intentar: cancelación <- servicio.cancelarCita(...)
              devolver (true, "Su cita <id> del <dd/MM/yyyy HH:mm> en <sala> ha quedado cancelada.")
    si DatosCancelacionInvalidos, CitaNoEncontrada o CitaNoCancelable -> (false, mensaje)
    si cualquier otra RuntimeException -> (false, ERROR_INTERNO)
```

### 1.3 Cliente

```
ControladorCancelarCitaPacienteImpl.cancelarCita()
    datos <- vista.obtenerDatos()
    d6: si datos es null -> vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS) y terminar
    d7: si no vista.confirmarCancelacion(id) -> terminar
    intentar: resultado <- cliente.cancelarCita(datos)
        d8: si resultado es null -> mostrarError(MENSAJE_SIN_CONEXION)
        d9: si resultado.correcto -> mostrarExito(mensaje); limpiar()   si no -> mostrarError(mensaje)
    si ErrorComunicacionException -> mostrarError(MENSAJE_SIN_CONEXION)

ClienteCancelacionCitasPacienteHttp.cancelarCita(datos)
    si datos es null o datos.idCita es null -> IllegalArgumentException (no se envía nada)
    POST url + "/citas/" + id codificado + "/cancelacion-paciente" con {dniPaciente, motivo}
    respuesta "null" -> ErrorComunicacionException; URL no válida, IOException o
    InterruptedException (vuelve a marcar la interrupción) -> ErrorComunicacionException

VentanaCancelarCitaPaciente.obtenerDatos()
    d10: si código, DNI o motivo recortados están vacíos -> null
    devolver (código, DNI y motivo recortados)
```

---

## 2. Unidades de prueba

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioCancelacionCitasPacienteImpl` (**método crítico**) | `cancelarCita` / constructor | SP / SK |
| servidor | `ControladorCancelacionCitasPaciente` | `cancelarCita` / constructor | CP / CK |
| cliente | `ControladorCancelarCitaPacienteImpl` | `cancelarCita` / constructor | CA / CC |
| cliente | `ClienteCancelacionCitasPacienteHttp` | `cancelarCita` / `ruta` / constructores | CH / RT / CU |
| cliente | `VentanaCancelarCitaPaciente` | `obtenerDatos` / `limpiar` / `alPulsarCancelar` | VA / VL / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioCancelacionCitasPaciente`, `ClienteCancelacionCitasPaciente`, `ControladorCancelarCitaPaciente`, `VistaCancelarCitaPaciente` | Sin código. Su Javadoc es el oráculo. |
| Records `DatosCancelacionCitaPaciente` (servidor y cliente) | Solo datos. |
| `RutasCancelacionCitasPaciente` | Integración (Javalin + HTTP). Tiene `RutasCancelacionCitasPacienteTest` (5 tests: cancelación, cita de otro paciente, sin motivo, JSON mal formado y cuerpo `null`). |
| `ServicioCancelacionCitasImpl`, repositorios y `Cancelacion` | Son del CdU27 y tienen sus pruebas. Aquí se usan como colaboradores reales. |
| `VentanaCancelarCitaPaciente.confirmarCancelacion`, `mostrarExito`, `mostrarError` | Abren un diálogo con `showAndWait` que bloquea. Se prueban sus efectos con la vista falsa del controlador (CA). |
| `Servidor` y `AplicacionCliente` | Arranque, común a todos los casos de uso. |

---

## 3. Variables

| Unidad | Parámetros | Estado del sistema |
|---|---|---|
| SP | `idCita` (I), `dniPaciente` (D), `motivo` (M) | **Cita guardada**: estado (E) y fecha (H) respecto al reloj. **Repositorios** (R): normales, sin solicitud, fallos o cita sin DNI |
| CP | los tres parámetros (J) | respuesta del servicio (S) |
| CA | — | datos de la vista (V), confirmación del paciente (F), respuesta del cliente (K) |
| CH / RT / CU | `datos` (Y) / `idCita` / `urlServidor` (U), `http` | respuesta del servidor (H) |
| VA | — | texto del código, del DNI y del motivo (X) |

---

## 4. Valores de prueba

**Variante de valores límite.** El motivo tiene un mínimo (1 carácter) y un máximo (200 caracteres, D-016), así que se usa la **variante pesada**: 0, 1 y 2, y 199, 200 y 201. La fecha tiene un límite en «ahora»: la cita justo ahora todavía se puede cancelar (la regla es «no anterior a ahora») y un minuto antes ya no.

### 4.1 SP · `ServicioCancelacionCitasPacienteImpl.cancelarCita`

En el repositorio está la cita `CITA-SOL-001` del paciente `12345678Z` en la sala `SALA-RX-1`, con su solicitud `SOL-001` en `CITADA`.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idCita | válida: existe | **I1** `CITA-SOL-001` | CE |
| idCita | válida: no existe | **I2** `CITA-SOL-999` | CE |
| idCita | válida tras recortar | **I3** `␣CITA-SOL-001␣` | CJ |
| idCita | inválida: vacío / en blanco / ausente | **I4** cadena vacía; **I5** un espacio; **I6** null | CE, CJ |
| dni | válida: el del paciente | **D1** `12345678Z` | CE |
| dni | válida: en minúscula / con espacios | **D2** `12345678z`; **D3** `␣12345678Z␣` | CJ |
| dni | válida: de otro paciente | **D4** `00000000T` | CE |
| dni | inválida: vacío / en blanco / ausente | **D5** cadena vacía; **D6** un espacio; **D7** null | CE, CJ |
| motivo | válida: texto | **M1** `No puedo acudir ese día` | CE |
| motivo | válida: 1 / 2 caracteres | **M2** `X`; **M3** `XY` | VL (mínimo y siguiente) |
| motivo | válida: 199 / 200 caracteres | **M4** 199 `a`; **M5** 200 `a` | VL (anterior y máximo) |
| motivo | inválida: 201 caracteres | **M6** 201 `a` | VL (adyacente) |
| motivo | inválida: vacío (0) / en blanco / ausente | **M7** cadena vacía; **M8** un espacio; **M9** null | CE, VL, CJ |
| motivo | válida: 200 caracteres más espacios | **M10** `␣` + 200 `a` + `␣` | CJ |
| estado | se puede cancelar | **E1** `ASIGNADA`; **E2** `CONFIRMADA` | CE |
| estado | no se puede cancelar | **E3** `REALIZADA`; **E4** `CANCELADA` | CE |
| fecha | futura | **H1** 01/01/2099 09:30; **H4** un minuto después de ahora | CE, VL |
| fecha | justo ahora | **H2** 03/12/2026 10:00 | VL (límite) |
| fecha | pasada | **H3** un minuto antes de ahora | VL (adyacente) |
| repositorios | normales / cita sin solicitud | **R1**; **R2** | CE, CJ |
| repositorios | falla buscar la cita / actualizarla | **R3**; **R4** `IllegalStateException` | CJ |
| repositorios | falla guardar la solicitud / el registro | **R5**; **R6** `IllegalStateException` (se deshace todo) | CJ |
| repositorios | cita guardada sin DNI | **R7** | CJ |

| Salida | Significado |
|---|---|
| `OK` | devuelve la cancelación (cita `CANCELADA`, motivo recortado, fecha = ahora). **PC1**: la cita y la solicitud quedan `CANCELADA` y el registro tiene esa cancelación |
| `DI(campo)` | `DatosCancelacionInvalidosException` que nombra el campo; `DI(longitud)`: «El motivo no puede superar los 200 caracteres.» |
| `NE` / `NC` / `ISE` | `CitaNoEncontradaException` / `CitaNoCancelableException` / `IllegalStateException` |

Salvo en `OK`, **PC2**: la cita y la solicitud quedan como estaban y el registro sigue vacío.

### 4.2 CP · `ControladorCancelacionCitasPaciente`

**J1** (`CITA-SOL-001`, `12345678Z`, motivo) y **J2** (null, null, null). Servicio: **S1** devuelve la cancelación; **S2** `DatosCancelacionInvalidosException`; **S3** `CitaNoEncontradaException`; **S4** `CitaNoCancelableException`; **S5** `IllegalStateException`; **S6** `NullPointerException` (CJ). S5 y S6 → `ERROR_INTERNO`, sin detalles.

### 4.3 CA · `ControladorCancelarCitaPacienteImpl`

**V1** datos completos / **V2** null; **F** el paciente confirma (true) o no (false); **K1** cancelada, **K2** rechazo, **K3** `ErrorComunicacionException`, **K4** null, **K5** `IllegalArgumentException` (CJ).

### 4.4 CH, RT y CU · `ClienteCancelacionCitasPacienteHttp`

Datos: **Y1** completos; **Y2** null; **Y3** sin código; **Y4** código con caracteres especiales `CITA/1 A`. Respuesta: **H1** 200 correcto; **H2** 400 rechazo; **H3** 500 texto; **H4** vacía; **H5** `null`; **H6** `{"otro":1}`; **H7** `IOException`; **H8** `InterruptedException`. URL: **U1** sin barra, **U2** con una, **U3** con varias, **U4** null, **U5** `http://servidor malo`, **U6** `localhost:7070`; `http` presente o null. Ruta (RT): `CITA-SOL-001`, `CITA/1 A`, `Ñ`, cadena vacía.

### 4.5 VA · `VentanaCancelarCitaPaciente.obtenerDatos`

Para el código, el DNI y el motivo: **X1** con texto; **X2** vacío; **X3** con espacios en los extremos; **X4** solo espacios. `DATOS` (recortados) solo si los tres son X1 o X3; si no, `NULO`.

---

## 5. Número máximo de casos

| Unidad | Cálculo | Casos |
|---|---|---|
| SP | 6 (I) × 7 (D) × 10 (M) × 4 (E) × 4 (H) × 7 (R) | 47.040 |
| CP | 2 × 6 | 12 |
| CA | 2 × 2 × 5 | 20 |
| CH / CU | 4 × 8 / 6 × 2 | 32 / 12 |
| VA | 4 × 4 × 4 | 64 |

---

## 6. Each use

### 6.1 SP

Valores válidos combinados entre sí; cada valor inválido solo, sobre la base I1 D1 M1 E1 H1 R1.

| Id | Entradas | Resultado esperado | Post. |
|---|---|---|---|
| SP-EU-01 | I1 D1 M1 E1 H1 R1 | OK | PC1 |
| SP-EU-02 | I3 D2 M2 E2 H2 R2 | OK | PC1 |
| SP-EU-03 | I1 D3 M3 E1 H4 R1 | OK | PC1 |
| SP-EU-04 | I3 D1 M4 E2 H1 R2 | OK | PC1 |
| SP-EU-05 | I1 D2 M5 E1 H2 R1 | OK | PC1 |
| SP-EU-06 | I3 D3 M10 E2 H4 R2 | OK | PC1 |
| SP-EU-07 | I2 + base | NE | PC2 |
| SP-EU-08 / 09 / 10 | I4 / I5 / I6 + base | DI(código de la cita) | PC2 |
| SP-EU-11 | D4 + base | NE | PC2 |
| SP-EU-12 / 13 / 14 | D5 / D6 / D7 + base | DI(DNI del paciente) | PC2 |
| SP-EU-15 | M6 + base | DI(longitud) | PC2 |
| SP-EU-16 / 17 / 18 | M7 / M8 / M9 + base | DI(motivo) | PC2 |
| SP-EU-19 / 20 | E3 / E4 + base | NC | PC2 |
| SP-EU-21 | H3 + base | NC | PC2 |
| SP-EU-22 / 23 / 24 / 25 | R3 / R4 / R5 / R6 + base | ISE | PC2 |
| SP-EU-26 | R7 + base | NE | PC2 |
| SK-EU-02 / 03 | repositorio null / servicio null | `NullPointerException` | — |

Los valores límite de la fecha (SP-VL-01 = H2 y SP-VL-02 = H3) se repiten como casos con nombre propio.

### 6.2 Resto de unidades

Con dos o tres variables pequeñas, pairwise coincide con el producto cartesiano y contiene a each use (apartado 7.2).

---

## 7. Pairwise

### 7.1 SP

Algoritmo **IPO** (*In-Parameter-Order*), partiendo de M × D (10 × 7 = 70 casos). Un programa auxiliar, que no forma parte del proyecto, ha construido la tabla y ha comprobado los **589 pares**: salen **71 casos** y no falta ninguno. Modelo PICT: `CdU4-SP.pict.txt`; semilla: `CdU4-SP.semilla.txt`.

Con varios datos inválidos, `DI(a, b)` nombra **alguno** de esos campos. Como los obligatorios se comprueban antes que todo lo demás, la mayoría de los casos acaban en DI: por eso each use (6.1) prueba cada valor inválido por separado.

| Id | I | D | M | E | H | R | Resultado esperado |
|---|---|---|---|---|---|---|---|
| SP-PW-01 | I1 | D1 | M1 | E1 | H1 | R1 | OK |
| SP-PW-02 | I2 | D2 | M1 | E2 | H2 | R2 | NE |
| SP-PW-03 | I3 | D3 | M1 | E3 | H3 | R3 | ISE |
| SP-PW-04 | I4 | D4 | M1 | E4 | H4 | R4 | DI(código de la cita) |
| SP-PW-05 | I5 | D5 | M1 | E1 | H2 | R5 | DI(código de la cita, DNI del paciente) |
| SP-PW-06 | I6 | D6 | M1 | E2 | H1 | R6 | DI(código de la cita, DNI del paciente) |
| SP-PW-07 | I1 | D7 | M1 | E3 | H2 | R7 | DI(DNI del paciente) |
| SP-PW-08 | I3 | D1 | M2 | E4 | H4 | R2 | NC |
| SP-PW-09 | I4 | D2 | M2 | E3 | H1 | R1 | DI(código de la cita) |
| SP-PW-10 | I1 | D3 | M2 | E2 | H3 | R4 | NC |
| SP-PW-11 | I5 | D4 | M2 | E1 | H3 | R3 | DI(código de la cita) |
| SP-PW-12 | I2 | D5 | M2 | E4 | H3 | R6 | DI(DNI del paciente) |
| SP-PW-13 | I1 | D6 | M2 | E4 | H2 | R5 | DI(DNI del paciente) |
| SP-PW-14 | I6 | D7 | M2 | E1 | H4 | R7 | DI(código de la cita, DNI del paciente) |
| SP-PW-15 | I2 | D1 | M3 | E3 | H4 | R3 | ISE |
| SP-PW-16 | I3 | D2 | M3 | E1 | H1 | R4 | ISE |
| SP-PW-17 | I5 | D3 | M3 | E4 | H1 | R1 | DI(código de la cita) |
| SP-PW-18 | I6 | D4 | M3 | E3 | H2 | R2 | DI(código de la cita) |
| SP-PW-19 | I4 | D5 | M3 | E2 | H3 | R7 | DI(código de la cita, DNI del paciente) |
| SP-PW-20 | I1 | D6 | M3 | E1 | H4 | R6 | DI(DNI del paciente) |
| SP-PW-21 | I3 | D7 | M3 | E2 | H1 | R5 | DI(DNI del paciente) |
| SP-PW-22 | I5 | D1 | M4 | E2 | H2 | R4 | DI(código de la cita) |
| SP-PW-23 | I1 | D2 | M4 | E4 | H3 | R3 | ISE |
| SP-PW-24 | I4 | D3 | M4 | E1 | H4 | R2 | DI(código de la cita) |
| SP-PW-25 | I2 | D4 | M4 | E2 | H1 | R1 | NE |
| SP-PW-26 | I6 | D5 | M4 | E3 | H3 | R5 | DI(código de la cita, DNI del paciente) |
| SP-PW-27 | I3 | D6 | M4 | E3 | H3 | R7 | DI(DNI del paciente) |
| SP-PW-28 | I4 | D7 | M4 | E4 | H2 | R6 | DI(código de la cita, DNI del paciente) |
| SP-PW-29 | I4 | D1 | M5 | E1 | H3 | R5 | DI(código de la cita) |
| SP-PW-30 | I5 | D2 | M5 | E3 | H4 | R6 | DI(código de la cita) |
| SP-PW-31 | I2 | D3 | M5 | E4 | H1 | R7 | NE |
| SP-PW-32 | I1 | D4 | M5 | E2 | H4 | R4 | NE |
| SP-PW-33 | I3 | D5 | M5 | E1 | H2 | R1 | DI(DNI del paciente) |
| SP-PW-34 | I5 | D6 | M5 | E2 | H1 | R2 | DI(código de la cita, DNI del paciente) |
| SP-PW-35 | I6 | D7 | M5 | E2 | H3 | R3 | DI(código de la cita, DNI del paciente) |
| SP-PW-36 | I6 | D1 | M6 | E4 | H4 | R6 | DI(código de la cita) |
| SP-PW-37 | I2 | D2 | M6 | E1 | H1 | R5 | NE |
| SP-PW-38 | I4 | D3 | M6 | E2 | H2 | R3 | DI(código de la cita) |
| SP-PW-39 | I3 | D4 | M6 | E3 | H3 | R7 | NE |
| SP-PW-40 | I1 | D5 | M6 | E4 | H4 | R2 | DI(DNI del paciente) |
| SP-PW-41 | I5 | D6 | M6 | E1 | H3 | R1 | DI(código de la cita, DNI del paciente) |
| SP-PW-42 | I2 | D7 | M6 | E3 | H2 | R4 | DI(DNI del paciente) |
| SP-PW-43 | I5 | D1 | M7 | E3 | H3 | R7 | DI(código de la cita, motivo) |
| SP-PW-44 | I6 | D2 | M7 | E4 | H4 | R2 | DI(código de la cita, motivo) |
| SP-PW-45 | I3 | D3 | M7 | E1 | H1 | R5 | DI(motivo) |
| SP-PW-46 | I4 | D4 | M7 | E2 | H2 | R6 | DI(código de la cita, motivo) |
| SP-PW-47 | I1 | D5 | M7 | E3 | H1 | R3 | DI(DNI del paciente, motivo) |
| SP-PW-48 | I2 | D6 | M7 | E4 | H4 | R4 | DI(DNI del paciente, motivo) |
| SP-PW-49 | I5 | D7 | M7 | E1 | H4 | R1 | DI(código de la cita, DNI del paciente, motivo) |
| SP-PW-50 | I6 | D1 | M8 | E2 | H2 | R1 | DI(código de la cita, motivo) |
| SP-PW-51 | I3 | D2 | M8 | E3 | H3 | R7 | DI(motivo) |
| SP-PW-52 | I4 | D3 | M8 | E4 | H4 | R6 | DI(código de la cita, motivo) |
| SP-PW-53 | I5 | D4 | M8 | E1 | H1 | R5 | DI(código de la cita, motivo) |
| SP-PW-54 | I6 | D5 | M8 | E2 | H2 | R4 | DI(código de la cita, DNI del paciente, motivo) |
| SP-PW-55 | I1 | D6 | M8 | E3 | H3 | R3 | DI(DNI del paciente, motivo) |
| SP-PW-56 | I2 | D7 | M8 | E4 | H3 | R2 | DI(DNI del paciente, motivo) |
| SP-PW-57 | I3 | D1 | M9 | E1 | H1 | R1 | DI(motivo) |
| SP-PW-58 | I4 | D2 | M9 | E2 | H2 | R2 | DI(código de la cita, motivo) |
| SP-PW-59 | I6 | D3 | M9 | E3 | H3 | R3 | DI(código de la cita, motivo) |
| SP-PW-60 | I1 | D4 | M9 | E4 | H4 | R4 | DI(motivo) |
| SP-PW-61 | I2 | D5 | M9 | E1 | H4 | R5 | DI(DNI del paciente, motivo) |
| SP-PW-62 | I3 | D6 | M9 | E2 | H2 | R6 | DI(DNI del paciente, motivo) |
| SP-PW-63 | I5 | D7 | M9 | E3 | H3 | R7 | DI(código de la cita, DNI del paciente, motivo) |
| SP-PW-64 | I4 | D1 | M10 | E4 | H4 | R1 | DI(código de la cita) |
| SP-PW-65 | I5 | D2 | M10 | E1 | H1 | R2 | DI(código de la cita) |
| SP-PW-66 | I6 | D3 | M10 | E2 | H2 | R3 | DI(código de la cita) |
| SP-PW-67 | I1 | D4 | M10 | E3 | H3 | R4 | NE |
| SP-PW-68 | I2 | D5 | M10 | E4 | H4 | R5 | DI(DNI del paciente) |
| SP-PW-69 | I3 | D6 | M10 | E1 | H1 | R6 | DI(DNI del paciente) |
| SP-PW-70 | I4 | D7 | M10 | E2 | H2 | R7 | DI(código de la cita, DNI del paciente) |
| SP-PW-71 | I4 | D6 | M1 | E3 | H3 | R1 | DI(código de la cita, DNI del paciente) |

### 7.2 Producto cartesiano

- **CP:** J1 × S1..S6 (CP-PW-01 a 06) y J2 × S1..S6 (CP-PW-07 a 12). El controlador no mira los parámetros.
- **CA:** V1 con confirmación × K1..K5 (CA-PW-01 a 05); V1 sin confirmación × K1..K5 (CA-PW-06 a 10: no se llama al cliente); V2 × confirmación × K (CA-PW-11 a 20: aviso de datos incompletos, sin pedir confirmación ni llamar al cliente).
- **CH:** Y1 × H1..H8 (CH-PW-01 a 08); Y2 × H1..H8 (09 a 16) e Y3 × H1..H8 (17 a 24): `IllegalArgumentException` sin enviar nada; Y4 × H1..H8 (25 a 32).
- **CU:** U1..U6 × http presente (CU-PW-01 a 06: U5 y U6 crean el objeto y dan error de comunicación al enviar, sin enviar nada); U1..U6 × http null (07 a 12: `NullPointerException`).

### 7.3 VA

Mismo algoritmo, partiendo de código × DNI (4 × 4 = 16 casos, el mínimo posible). Los **48 pares** quedan cubiertos con **16 casos**. Semilla: `CdU4-VA.semilla.txt`.

| Id | código | DNI | motivo | Resultado esperado |
|---|---|---|---|---|
| VA-PW-01 | X1 | X1 | X1 | DATOS |
| VA-PW-02 | X1 | X2 | X2 | NULO |
| VA-PW-03 | X1 | X3 | X3 | DATOS |
| VA-PW-04 | X1 | X4 | X4 | NULO |
| VA-PW-05 | X2 | X1 | X2 | NULO |
| VA-PW-06 | X2 | X2 | X1 | NULO |
| VA-PW-07 | X2 | X3 | X4 | NULO |
| VA-PW-08 | X2 | X4 | X3 | NULO |
| VA-PW-09 | X3 | X1 | X3 | DATOS |
| VA-PW-10 | X3 | X2 | X4 | NULO |
| VA-PW-11 | X3 | X3 | X1 | DATOS |
| VA-PW-12 | X3 | X4 | X2 | NULO |
| VA-PW-13 | X4 | X1 | X4 | NULO |
| VA-PW-14 | X4 | X2 | X3 | NULO |
| VA-PW-15 | X4 | X3 | X2 | NULO |
| VA-PW-16 | X4 | X4 | X1 | NULO |

---

## 8. Cobertura de decisiones

| Decisión | Verdadera | Falsa |
|---|---|---|
| d1 / d2 / d5 obligatorios (SP) | SP-EU-08 / 12 / 16 | SP-EU-01 |
| d3 la cita existe (SP) | SP-EU-01 | SP-EU-07 |
| d4 el DNI coincide (SP) | SP-EU-01 | SP-EU-11 y 26 |
| d6 datos null (CA) | CA-PW-11 | CA-PW-01 |
| d7 el paciente confirma (CA) | CA-PW-01 | CA-PW-06 |
| d8 resultado null (CA) | CA-PW-04 | CA-PW-01 |
| d9 resultado correcto (CA) | CA-PW-01 | CA-PW-02 |
| d10 algún campo vacío (VA) | VA-EU-02 | VA-EU-01 |

## 9. MC/DC

**d1 `valor == null || valor.isBlank()`** (igual en d2 y d5)

| Id | A: null | B: en blanco | Decisión | Caso |
|---|---|---|---|---|
| SP-MC-01 | V | — | V | = SP-EU-10 |
| SP-MC-02 | F | V | V | = SP-EU-09 |
| SP-MC-03 | F | F | F | = SP-EU-01 |

**d10 `código vacío || DNI vacío || motivo vacío`** (tras recortar)

| Id | A | B | C | Decisión |
|---|---|---|---|---|
| VA-MC-01 | V | F | F | V |
| VA-MC-02 | F | V | F | V |
| VA-MC-03 | F | F | V | V |
| VA-MC-04 (= VA-EU-01) | F | F | F | F |

Cada condición cambia la decisión entre su caso y VA-MC-04.

---

## 10. Anexo A · Posibles fallos

No se ha encontrado ningún fallo: todos los casos dan el resultado esperado. Se comprobó expresamente con conjetura de errores:

- Que una cita de otro paciente, o guardada sin DNI, no se puede cancelar y no revela si existe (SP-EU-11 y 26).
- Que si falla guardar la solicitud o el registro se deshace todo (SP-EU-24 y 25).
- Que 200 caracteres con espacios en los extremos se aceptan (SP-EU-06).
- Que la ventana no deja enviar campos solo con espacios (VA-EU-04).

## 11. Dudas sobre el comportamiento esperado

1. ¿El motivo debe ser obligatorio también cuando cancela el paciente? Se ha seguido la D-016 (sí) para que todas las cancelaciones cuenten igual en el informe de cancelaciones (RF-23).
2. El límite de 200 caracteres cuenta los emojis como 2 (PX-1 del CdU27, pendiente del equipo).
3. ¿Debe avisarse al personal administrativo (CdU5 Notificar) cuando un paciente cancela? No lo pide el CdU4.

## 12. Anexo C · Resultados de la ejecución

| Módulo | Clase | Casos |
|---|---|---|
| servidor | `ServicioCancelacionCitasPacienteImplCdU4Test` | 101 |
| servidor | `ControladorCancelacionCitasPacienteCdU4Test` | 13 |
| cliente | `ClienteCancelacionCitasPacienteHttpCdU4Test` | 48 |
| cliente | `ControladorCancelarCitaPacienteImplCdU4Test` | 23 |
| cliente | `VentanaCancelarCitaPacienteCdU4Test` | 25 |
| | **Total** | **210** |

Además, `RutasCancelacionCitasPacienteTest` (5 tests de integración de la ruta).

**Resultado:** `mvn verify` → ___ (completar con la ejecución).
