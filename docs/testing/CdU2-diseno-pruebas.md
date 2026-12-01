# CdU2 · Confirmar cita: diseño de las pruebas

Requisito: RF-02, los pacientes consultan y gestionan sus citas (confirmación, cambio o cancelación). Confirmar cita es `<<include>>` de Consultar cita (CdU1).
Metodología: ISO II, T.4 Gestión de Testing, tomando como referencia `CdU22-diseno-pruebas.md`. Este documento es la fase 1 (diseño); los resultados de la ejecución se añadirán en el anexo C. Todos los datos son ficticios (RGPD).

**Cómo leer las tablas:** igual que en `CdU17-diseno-pruebas.md`. Unidades: `SC` servicio (`confirmarCita`), `SK` su constructor; `CR` controlador del servidor, `CK` su constructor; `MB` y `MA` repositorio en memoria (`buscarPorId` y `actualizar`); `YB` y `YA` repositorio MySQL (`buscarPorId` y `actualizar`); `CA` controlador del cliente, `CC` su constructor; `CH` cliente HTTP, `RT` su método `ruta`, `CU` su constructor; `VA` `obtenerDatos` de la ventana, `VB` `alPulsarConfirmar`.

---

## 1. Pseudocódigo

### 1.1 `ServicioConfirmacionCitasImpl`

```
constructor(citas)
    si citas es null -> NullPointerException

confirmarCita(idCita, dniPaciente)
    obligatorio(idCita, "cita")
    obligatorio(dniPaciente, "DNI del paciente")
    cita <- citas.buscarPorId(idCita)
    d3: si no existe O d4: su DNI no coincide (sin mayúsculas ni espacios) con dniPaciente
        -> CitaNoEncontradaException
    d5: si cita.estado != ASIGNADA -> CitaNoConfirmableException
    confirmada <- cita con estado CONFIRMADA
    citas.actualizar(confirmada)
    devolver confirmada

obligatorio(valor, campo)
    d1/d2: si valor es null O valor está en blanco -> DatosConfirmacionInvalidosException(campo)
```

### 1.2 `ControladorConfirmacionCitas`

```
confirmarCita(idCita, dniPaciente)
    intentar
        cita <- servicio.confirmarCita(idCita, dniPaciente)
        devolver (true, "Cita <id> confirmada para el <fechaHora> en <sala>.")
    si DatosConfirmacionInvalidosException, CitaNoEncontradaException o CitaNoConfirmableException
        -> (false, mensaje de la excepción)
```

### 1.3 Repositorios (métodos que añadió el CdU2)

```
CitaRepositorioEnMemoria.buscarPorId(id): la primera cita con ese id, o vacío
CitaRepositorioEnMemoria.actualizar(cita): sustituye la cita con el mismo id
CitaRepositorioMySql.buscarPorId(id)
    SELECT por id; d6: si no hay fila -> vacío; si no, la cita (estado con EstadoCita.valueOf)
    si SQLException -> IllegalStateException
CitaRepositorioMySql.actualizar(cita)
    si cita es null -> NullPointerException
    UPDATE con 7 parámetros; si SQLException -> IllegalStateException
```

### 1.4 Cliente

```
ControladorConfirmarCitaImpl.confirmarCita()
    datos <- vista.obtenerDatos()
    d7: si datos es null -> vista.mostrarError(MENSAJE_DATOS_INCOMPLETOS) y terminar
    intentar
        resultado <- cliente.confirmarCita(datos)
        d8: si resultado.correcto -> vista.mostrarExito(mensaje) si no -> vista.mostrarError(mensaje)
    si ErrorComunicacionException -> vista.mostrarError(MENSAJE_SIN_CONEXION)

ClienteConfirmacionCitasHttp(urlServidor, http)
    si urlServidor es null -> NullPointerException; se quitan las barras finales
    si http es null -> NullPointerException
ClienteConfirmacionCitasHttp.ruta(idCita): "/citas/" + idCita codificado para URL + "/confirmacion"
ClienteConfirmacionCitasHttp.confirmarCita(datos)
    intentar: POST urlServidor + ruta(datos.idCita) con los datos en JSON; devolver ResultadoConfirmacion
    si IOException -> ErrorComunicacionException
    si InterruptedException -> volver a marcar la interrupción; ErrorComunicacionException

VentanaConfirmarCita.obtenerDatos()
    d9: si el código recortado O el DNI recortado está vacío -> null
    devolver (código recortado, DNI recortado)
```

---

## 2. Unidades de prueba

| Módulo | Clase | Método | Código |
|---|---|---|---|
| servidor | `ServicioConfirmacionCitasImpl` (**método crítico**) | `confirmarCita`, con `obligatorio` | SC |
| servidor | `ServicioConfirmacionCitasImpl` | constructor | SK |
| servidor | `ControladorConfirmacionCitas` | `confirmarCita` / constructor | CR / CK |
| servidor | `CitaRepositorioEnMemoria` | `buscarPorId` / `actualizar` | MB / MA |
| servidor | `CitaRepositorioMySql` | `buscarPorId` / `actualizar` | YB / YA |
| cliente | `ControladorConfirmarCitaImpl` | `confirmarCita` / constructor | CA / CC |
| cliente | `ClienteConfirmacionCitasHttp` | `confirmarCita` / `ruta` / constructores | CH / RT / CU |
| cliente | `VentanaConfirmarCita` | `obtenerDatos` / `alPulsarConfirmar` | VA / VB |

### Exclusiones justificadas

| Excluido | Justificación |
|---|---|
| Interfaces `ServicioConfirmacionCitas`, `ClienteConfirmacionCitas`, `ControladorConfirmarCita`, `VistaConfirmarCita` | Sin código. Su Javadoc es el oráculo. |
| Records `Cita`, `DatosConfirmacionCita`, `ResultadoConfirmacion`, enum `EstadoCita` y las excepciones | Solo datos o constructor. |
| `RutasConfirmacionCitas` | Integración (Javalin + HTTP). Ya tiene `RutasConfirmacionCitasTest` (5 tests). |
| Resto de métodos de los repositorios de citas (`guardar`, `buscarPorSolicitud`, `existeCitaEn`, `buscarPorDniPaciente`) | Son del CdU25 y del CdU1, y tienen sus propios tests. |
| `VentanaConfirmarCita.mostrarExito` y `mostrarError` | Abren un `Alert` con `showAndWait`, que bloquea. |
| `Servidor` y `AplicacionCliente` | Arranque, común a todos los casos de uso. |

---

## 3. Variables que influyen en cada método

| Unidad | Parámetros | Estado del objeto | Estado del sistema |
|---|---|---|---|
| SC | `idCita` (I), `dniPaciente` (D) | repositorio inyectado | **Cita guardada**: su estado (E) y su fecha (H). **Repositorio** (R): funciona, falla o tiene datos corruptos |
| CR | `idCita`, `dniPaciente` (J) | servicio inyectado | respuesta del servicio (S) |
| MB / MA | `id` (Z) / `cita` (U) | lista: vacía o con la cita (E) | — |
| YB / YA | `id` (Q) / `cita` (U) | `dataSource` inyectado | respuesta de la base de datos (G / B) |
| CA | — | vista y cliente inyectados | datos de la vista (V); respuesta del cliente (K) |
| CH / RT / CU | `datos` (Y) / `idCita` / `urlServidor` (U), `http` | URL y `http` | respuesta del servidor (H) |
| VA | — | texto del código (X) y del DNI (X) | — |

El servicio **no recibe un reloj**, así que la fecha de la cita solo se puede probar con fechas claramente pasadas o futuras, no con valores límite alrededor de «ahora» (duda 2).

---

## 4. Valores de prueba

**Variante de valores límite: ligera.** Las entradas son textos sin longitud máxima ni formato fijado en el contrato; el único límite es «longitud 0 / en blanco» frente a «con texto», que se cubre con las clases inválidas. La fecha no tiene límite comprobable sin reloj (duda 2).

### 4.1 SC · `ServicioConfirmacionCitasImpl.confirmarCita`

En el repositorio hay una cita `CITA-SOL-001` del paciente `12345678Z`, en la sala `SALA-RX-1`, con el estado E y la fecha H.

| Variable | Clase de equivalencia | Valor | Técnica |
|---|---|---|---|
| idCita | válida: existe | **I1** `CITA-SOL-001` | CE |
| idCita | válida: no existe | **I2** `CITA-SOL-999` | CE |
| idCita | válida tras recortar | **I3** `␣CITA-SOL-001␣` ⚠ PF-9 | CJ |
| idCita | inválida: vacío / en blanco / ausente | **I4** cadena vacía; **I5** un espacio; **I6** null | CE, VL (adyacente), CJ |
| dni | válida: el del paciente | **D1** `12345678Z` | CE |
| dni | válida: en minúscula | **D2** `12345678z` | CE, CJ |
| dni | válida tras recortar | **D3** `␣12345678Z␣` | CE, CJ |
| dni | válida: de otro paciente | **D4** `00000000T` | CE |
| dni | inválida: vacío / en blanco / ausente | **D5** cadena vacía; **D6** un espacio; **D7** null | CE, CJ |
| estado | se puede confirmar | **E1** `ASIGNADA` | CE |
| estado | ya confirmada | **E2** `CONFIRMADA` | CE |
| fecha | futura | **H1** 01/01/2099 09:30 | CE |
| fecha | pasada | **H2** 01/01/2000 09:30 ⚠ PF-3 | CE, CJ |
| repositorio | funciona | **R1** en memoria | CE |
| repositorio | falla al buscar | **R2** `buscarPorId` lanza `IllegalStateException` | CJ |
| repositorio | falla al actualizar | **R3** `actualizar` lanza `IllegalStateException` | CJ |
| repositorio | cita guardada sin DNI | **R4** la cita tiene `dniPaciente` null ⚠ PF-10 | CJ |

| Salida | Significado |
|---|---|
| `OK` | devuelve la cita en `CONFIRMADA` y el repositorio la guarda así (PC1) |
| `DI(campo)` | `DatosConfirmacionInvalidosException` que nombra `cita` o `DNI del paciente` |
| `NE` | `CitaNoEncontradaException` |
| `NC` | `CitaNoConfirmableException` |
| `ISE` | `IllegalStateException` del repositorio |

En todas las salidas salvo `OK`, el repositorio queda como estaba (PC2).

### 4.2 CR · `ControladorConfirmacionCitas.confirmarCita`

| Variable | Valor | Técnica |
|---|---|---|
| parámetros | **J1** (`CITA-SOL-001`, `12345678Z`); **J2** (null, null) | CE, CJ |
| servicio | **S1** devuelve la cita confirmada (01/01/2099 09:30, `SALA-RX-1`) | CE |
| servicio | **S2** lanza `DatosConfirmacionInvalidosException("El campo cita es obligatorio.")` | CE |
| servicio | **S3** lanza `CitaNoEncontradaException("No existe la cita CITA-SOL-999 para este paciente.")` | CE |
| servicio | **S4** lanza `CitaNoConfirmableException("La cita CITA-SOL-001 no se puede confirmar porque está CONFIRMADA.")` | CE |
| servicio | **S5** lanza `IllegalStateException("detalle interno")` ⚠ PF-1 | CE |
| servicio | **S6** lanza `NullPointerException` | CJ |

### 4.3 MB, MA, YB y YA

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| MB, MA | lista | **E1** vacía; **E2** con `CITA-SOL-001` en `ASIGNADA` | CE |
| MB | id | **Z1** `CITA-SOL-001`; **Z2** `CITA-SOL-999`; **Z3** null | CE, CJ |
| MA | cita | **U1** `CITA-SOL-001` en `CONFIRMADA`; **U2** `CITA-SOL-999`; **U3** null | CE, CJ |
| YB | id | **Q1** `CITA-SOL-001`; **Q2** null | CE, CJ |
| YB | base de datos | **G1** fila en `ASIGNADA`; **G2** fila en `CONFIRMADA`; **G3** sin filas; **G4** `SQLException`; **G5** fila con un estado desconocido (`CANCELADA`) ⚠ PF-11 | CE, CJ |
| YA | cita | **U1** completa en `CONFIRMADA`; **U3** null | CE, CJ |
| YA | base de datos | **B1** actualiza 1 fila; **B2** actualiza 0 filas; **B3** `SQLException` | CE, VL, CJ |

### 4.4 CA, CH, RT, CU y VA

| Unidad | Variable | Valores | Técnica |
|---|---|---|---|
| CA | datos de la vista | **V1** (`CITA-SOL-001`, `12345678Z`); **V2** null | CE |
| CA | cliente | **K1** `(true, "Cita confirmada.")`; **K2** `(false, "La cita ya está CONFIRMADA.")`; **K3** lanza `ErrorComunicacionException`; **K4** null ⚠ PF-8; **K5** lanza `IllegalArgumentException` | CE, CJ |
| CH | datos | **Y1** V1; **Y2** null; **Y3** id con caracteres especiales `CITA/1 A` | CE, CJ |
| CH | respuesta | **H1** 200 `{"correcto":true,...}`; **H2** 400 `{"correcto":false,...}`; **H3** 500 texto; **H4** 200 vacía; **H5** 200 `null` ⚠ PF-8; **H6** 200 `{"otro":1}`; **H7** `IOException`; **H8** `InterruptedException` | CE, CJ |
| RT | idCita | `CITA-SOL-001`; `CITA/1 A`; `Ñ`; cadena vacía | CE, CJ |
| CU | urlServidor | **U1** sin barra; **U2** con una; **U3** con varias; **U4** null; **U5** `http://servidor malo` (⚠ PF-12 al enviar); **U6** `localhost:7070` (⚠ PF-12 al enviar) | CE, CJ |
| VA | código y DNI (cada uno) | **X1** con texto; **X2** vacío; **X3** con espacios en los extremos; **X4** solo espacios | CE, CJ |

---

## 5. Número máximo de casos

| Unidad | Cálculo | Casos |
|---|---|---|
| SC | 6 (I) × 7 (D) × 2 (E) × 2 (H) × 4 (R) | 672 |
| CR | 2 × 6 | 12 |
| MB / MA | 2 × 3 / 2 × 3 | 6 / 6 |
| YB / YA | 2 × 5 / 2 × 3 | 10 / 6 |
| CA | 2 × 5 | 10 |
| CH / CU | 3 × 8 / 6 × 2 | 24 / 12 |
| VA | 4 × 4 | 16 |

---

## 6. Each use

### 6.1 SC

Postcondiciones: **PC1**, la cita del repositorio queda en `CONFIRMADA`; **PC2**, la cita queda como estaba. Base de los casos inválidos: I1 D1 E1 H1 R1.

| Id | Objetivo | Entradas | Resultado esperado | Post. | Test actual |
|---|---|---|---|---|---|
| SC-EU-01 | Confirmación normal | I1 D1 E1 H1 R1 | OK | PC1 | ✔ `ServicioConfirmacionCitasImplTest.confirmaLaCitaYLaGuardaComoConfirmada` |
| SC-EU-02 | DNI en minúscula | I1 D2 E1 H1 R1 | OK | PC1 | ✘ |
| SC-EU-03 | DNI con espacios | I1 D3 E1 H1 R1 | OK | PC1 | ✘ |
| SC-EU-04 | La cita no existe | I2 + base | NE | PC2 | ✔ `ServicioConfirmacionCitasImplTest.citaInexistenteLanzaNoEncontrada` |
| SC-EU-05 | Código con espacios | I3 + base | OK ⚠ PF-9 | PC1 | ✘ |
| SC-EU-06 | Código vacío | I4 + base | DI(cita) | PC2 | ✘ |
| SC-EU-07 | Código en blanco | I5 + base | DI(cita) | PC2 | ✘ |
| SC-EU-08 | Código null | I6 + base | DI(cita) | PC2 | ✘ |
| SC-EU-09 | Cita de otro paciente | D4 + base | NE | PC2 | ✔ `ServicioConfirmacionCitasImplTest.citaDeOtroPacienteSeTrataComoNoEncontrada` |
| SC-EU-10 | DNI vacío | D5 + base | DI(DNI del paciente) | PC2 | ✘ |
| SC-EU-11 | DNI en blanco | D6 + base | DI(DNI del paciente) | PC2 | ◐ `ServicioConfirmacionCitasImplTest.sinDniLanzaDatosInvalidos` (falta PC2) |
| SC-EU-12 | DNI null | D7 + base | DI(DNI del paciente) | PC2 | ✘ |
| SC-EU-13 | Ya confirmada | E2 + base | NC | PC2 | ✔ `ServicioConfirmacionCitasImplTest.noSePuedeConfirmarDosVeces` |
| SC-EU-14 | Cita pasada | H2 + base | NC ⚠ PF-3 | PC2 | ✘ |
| SC-EU-15 | Falla al buscar | R2 + base | ISE | PC2 | ✘ |
| SC-EU-16 | Falla al actualizar | R3 + base | ISE | PC2 | ✘ |
| SC-EU-17 | Cita guardada sin DNI | R4 + base | NE ⚠ PF-10 | PC2 | ✘ |

### 6.2 Unidades con una sola variable

| Id | Entradas | Resultado esperado | Test actual |
|---|---|---|---|
| SK-EU-01 / 02 | repositorio presente / null | objeto / `NullPointerException` | ✔ / ✘ |
| CK-EU-01 / 02 | servicio presente / null | objeto / `NullPointerException` | ✔ / ✘ |
| RT-EU-01 | `CITA-SOL-001` | `/citas/CITA-SOL-001/confirmacion` | ✔ `ClienteConfirmacionCitasHttpTest.enviaLaConfirmacionALaRutaDeLaCita` |
| RT-EU-02 | `CITA/1 A` | `/citas/CITA%2F1%20A/confirmacion` | ✔ `ClienteConfirmacionCitasHttpTest.codificaCaracteresEspecialesDelId` |
| RT-EU-03 | `Ñ` | `/citas/%C3%91/confirmacion` | ✘ |
| RT-EU-04 | cadena vacía | `/citas//confirmacion` (duda 5) | ✘ |
| VB-EU-01 | acción; se pulsa el botón | la acción se ejecuta | ✔ `VentanaConfirmarCitaTest.pulsarElBotonEjecutaLaAccionDelControlador` |

### 6.3 Unidades con dos variables

Pairwise coincide con el producto cartesiano (apartado 7.2). Subconjuntos each use: CR-PW-01, 08, 03, 10, 05 y 12; MB-PW-02, 04 y 06; MA-PW-02, 04 y 06; YB-PW-01 a 05; YA-PW-01, 02, 03 y 04; CA-PW-01, 03, 04, 05 y 07; CH-PW-01 a 08 más 09 y 17; CU-PW-01 a 06; VA-PW-01, 06, 11 y 16.

---

## 7. Pairwise

### 7.1 SC

Algoritmo IPO, partiendo de D × I (7 × 6 = 42 casos, el mínimo posible). Un programa auxiliar ha construido la tabla y ha comprobado los **166 pares**: salen **42 casos**, el mínimo, y no falta ninguno. Modelo: `CdU2-SC.pict.txt`; semilla: `CdU2-SC.semilla.txt`.

Oráculo con los dos parámetros inválidos: `DI(cita, DNI del paciente)` nombra alguno de los dos. **⚠** el resultado correcto no coincide con el del código actual (SC-PW-03, SC-PW-09, SC-PW-19).

| Id | idCita | dni | estado | fecha | repositorio | Resultado esperado | Test actual |
|---|---|---|---|---|---|---|---|
| SC-PW-01 | I1 | D1 | E1 | H1 | R1 | OK | ✘ |
| SC-PW-02 | I2 | D1 | E2 | H2 | R2 | ISE | ✘ |
| SC-PW-03 | I3 | D1 | E1 | H2 | R3 | NC ⚠ | ✘ |
| SC-PW-04 | I4 | D1 | E2 | H1 | R4 | DI(cita) | ✘ |
| SC-PW-05 | I5 | D1 | E2 | H2 | R1 | DI(cita) | ✘ |
| SC-PW-06 | I6 | D1 | E1 | H1 | R2 | DI(cita) | ✘ |
| SC-PW-07 | I1 | D2 | E2 | H1 | R3 | NC | ✘ |
| SC-PW-08 | I2 | D2 | E1 | H2 | R4 | NE | ✘ |
| SC-PW-09 | I3 | D2 | E2 | H1 | R1 | NC ⚠ | ✘ |
| SC-PW-10 | I4 | D2 | E1 | H2 | R2 | DI(cita) | ✘ |
| SC-PW-11 | I5 | D2 | E1 | H1 | R3 | DI(cita) | ✘ |
| SC-PW-12 | I6 | D2 | E2 | H2 | R4 | DI(cita) | ✘ |
| SC-PW-13 | I1 | D3 | E1 | H2 | R2 | ISE | ✘ |
| SC-PW-14 | I2 | D3 | E2 | H1 | R1 | NE | ✘ |
| SC-PW-15 | I3 | D3 | E1 | H1 | R4 | NE | ✘ |
| SC-PW-16 | I4 | D3 | E2 | H2 | R3 | DI(cita) | ✘ |
| SC-PW-17 | I5 | D3 | E1 | H1 | R2 | DI(cita) | ✘ |
| SC-PW-18 | I6 | D3 | E2 | H2 | R1 | DI(cita) | ✘ |
| SC-PW-19 | I1 | D4 | E1 | H1 | R4 | NE ⚠ | ✘ |
| SC-PW-20 | I2 | D4 | E2 | H2 | R3 | NE | ✘ |
| SC-PW-21 | I3 | D4 | E1 | H1 | R2 | ISE | ✘ |
| SC-PW-22 | I4 | D4 | E2 | H2 | R1 | DI(cita) | ✘ |
| SC-PW-23 | I5 | D4 | E1 | H1 | R4 | DI(cita) | ✘ |
| SC-PW-24 | I6 | D4 | E2 | H2 | R3 | DI(cita) | ✘ |
| SC-PW-25 | I1 | D5 | E1 | H1 | R1 | DI(DNI del paciente) | ✘ |
| SC-PW-26 | I2 | D5 | E2 | H2 | R2 | DI(DNI del paciente) | ✘ |
| SC-PW-27 | I3 | D5 | E1 | H1 | R3 | DI(DNI del paciente) | ✘ |
| SC-PW-28 | I4 | D5 | E2 | H2 | R4 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-29 | I5 | D5 | E1 | H1 | R1 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-30 | I6 | D5 | E2 | H2 | R2 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-31 | I1 | D6 | E1 | H1 | R3 | DI(DNI del paciente) | ✘ |
| SC-PW-32 | I2 | D6 | E2 | H2 | R4 | DI(DNI del paciente) | ✘ |
| SC-PW-33 | I3 | D6 | E1 | H1 | R1 | DI(DNI del paciente) | ✘ |
| SC-PW-34 | I4 | D6 | E2 | H2 | R2 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-35 | I5 | D6 | E1 | H1 | R3 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-36 | I6 | D6 | E2 | H2 | R4 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-37 | I1 | D7 | E1 | H1 | R1 | DI(DNI del paciente) | ✘ |
| SC-PW-38 | I2 | D7 | E2 | H2 | R2 | DI(DNI del paciente) | ✘ |
| SC-PW-39 | I3 | D7 | E1 | H1 | R3 | DI(DNI del paciente) | ✘ |
| SC-PW-40 | I4 | D7 | E2 | H2 | R4 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-41 | I5 | D7 | E1 | H1 | R1 | DI(cita, DNI del paciente) | ✘ |
| SC-PW-42 | I6 | D7 | E2 | H2 | R2 | DI(cita, DNI del paciente) | ✘ |

### 7.2 Unidades con dos variables (producto cartesiano)

**CR** · `ControladorConfirmacionCitas.confirmarCita`

| Id | J | S | Resultado esperado | Test actual |
|---|---|---|---|---|
| CR-PW-01 | J1 | S1 | `(true, "Cita CITA-SOL-001 confirmada para el 2099-01-01T09:30 en SALA-RX-1.")` | ✔ `ControladorConfirmacionCitasTest.confirmacionCorrectaDevuelveResultadoCorrecto` |
| CR-PW-02 | J1 | S2 | `(false, "El campo cita es obligatorio.")` | ✔ `ControladorConfirmacionCitasTest.datosInvalidosDevuelvenErrorConMensaje` |
| CR-PW-03 | J1 | S3 | `(false, mensaje de S3)` | ✘ |
| CR-PW-04 | J1 | S4 | `(false, mensaje de S4)` | ✔ `ControladorConfirmacionCitasTest.citaYaConfirmadaDevuelveError` |
| CR-PW-05 | J1 | S5 | `(false, ERROR_INTERNO)` ⚠ PF-1 | ✘ |
| CR-PW-06 | J1 | S6 | `NullPointerException` propagada | ✘ |
| CR-PW-07 a 12 | J2 | S1 a S6 | los mismos que CR-PW-01 a 06 | ✘ |

**MB** · `CitaRepositorioEnMemoria.buscarPorId`: MB-PW-01 E1 Z1, 02 E1 Z2, 03 E1 Z3 → vacío; MB-PW-04 E2 Z1 → la cita; MB-PW-05 E2 Z2, 06 E2 Z3 → vacío (✘ todos).

**MA** · `CitaRepositorioEnMemoria.actualizar`

| Id | E | U | Resultado esperado | Test actual |
|---|---|---|---|---|
| MA-PW-01 | E1 | U1 | la lista sigue vacía | ✘ |
| MA-PW-02 | E2 | U1 | la cita queda en `CONFIRMADA` | ✘ |
| MA-PW-03 | E1 | U2 | la lista sigue vacía | ✘ |
| MA-PW-04 | E2 | U2 | la lista no cambia (duda 4) | ✘ |
| MA-PW-05 | E1 | U3 | `NullPointerException` ⚠ PF-13 | ✘ |
| MA-PW-06 | E2 | U3 | `NullPointerException`, la lista no cambia | ✘ |

**YB** · `CitaRepositorioMySql.buscarPorId`

| Id | Q | G | Resultado esperado | Test actual |
|---|---|---|---|---|
| YB-PW-01 | Q1 | G1 | la cita en `ASIGNADA` | ✘ |
| YB-PW-02 | Q1 | G2 | la cita en `CONFIRMADA` | ✔ `CitaRepositorioMySqlTest.buscarPorIdDevuelveLaCita` |
| YB-PW-03 | Q1 | G3 | vacío | ✔ `CitaRepositorioMySqlTest.buscarPorIdInexistenteDevuelveVacio` |
| YB-PW-04 | Q1 | G4 | `IllegalStateException` | ✘ |
| YB-PW-05 | Q1 | G5 | `IllegalStateException` ⚠ PF-11 | ✘ |
| YB-PW-06 a 10 | Q2 | G1 a G5 | los mismos que 01 a 05 (con un id null no puede haber fila: G3) | = YB-PW-03 para G3; resto ✘ |

**YA** · `CitaRepositorioMySql.actualizar`

| Id | U | B | Resultado esperado | Test actual |
|---|---|---|---|---|
| YA-PW-01 | U1 | B1 | `UPDATE` con los 7 parámetros (estado `CONFIRMADA`, id al final) | ◐ `CitaRepositorioMySqlTest.actualizarGuardaElNuevoEstadoDeLaCita` (comprueba 2 de 7) |
| YA-PW-02 | U1 | B2 | sin excepción (duda 4) | ✘ |
| YA-PW-03 | U1 | B3 | `IllegalStateException` | ✘ |
| YA-PW-04 a 06 | U3 | B1 a B3 | `NullPointerException`, sin pedir conexión | ✘ |

**CA** · `ControladorConfirmarCitaImpl.confirmarCita`

| Id | V | K | Resultado esperado | Test actual |
|---|---|---|---|---|
| CA-PW-01 | V1 | K1 | `mostrarExito("Cita confirmada.")` | ✔ `ControladorConfirmarCitaImplTest.confirmacionCorrectaMuestraExito` |
| CA-PW-02 | V1 | K2 | `mostrarError("La cita ya está CONFIRMADA.")` | ✔ `ControladorConfirmarCitaImplTest.confirmacionRechazadaMuestraElMensajeDelServidor` |
| CA-PW-03 | V1 | K3 | `mostrarError(MENSAJE_SIN_CONEXION)` | ✔ `ControladorConfirmarCitaImplTest.sinConexionMuestraError` |
| CA-PW-04 | V1 | K4 | `mostrarError(...)` sin excepción ⚠ PF-8 | ✘ |
| CA-PW-05 | V1 | K5 | `IllegalArgumentException` propagada | ✘ |
| CA-PW-06 a 10 | V2 | K1 a K5 | `mostrarError(MENSAJE_DATOS_INCOMPLETOS)`, el cliente no se llama | CA-PW-07 ✔ `ControladorConfirmarCitaImplTest.sinDatosNoLlamaAlServidor`; resto = CA-PW-07 |

**CC** · CC-PW-01 vista null; CC-PW-02 cliente null; CC-PW-03 ambos → `NullPointerException` (✘).

**CH** · `ClienteConfirmacionCitasHttp.confirmarCita` (`HttpClient` falso). Oráculos: `CONFIRMADA`, `RECHAZO`, `EC`.

| Id | Y | H | Resultado esperado | Test actual |
|---|---|---|---|---|
| CH-PW-01 | Y1 | H1 | CONFIRMADA; `POST /citas/CITA-SOL-001/confirmacion` | ✔ `ClienteConfirmacionCitasHttpTest.enviaLaConfirmacionALaRutaDeLaCita` |
| CH-PW-02 | Y1 | H2 | RECHAZO | ✔ `ClienteConfirmacionCitasHttpTest.devuelveElRechazoDelServidor` |
| CH-PW-03, 04, 06 | Y1 | H3, H4, H6 | EC | ✘ |
| CH-PW-05 | Y1 | H5 | EC ⚠ PF-8 | ✘ |
| CH-PW-07 | Y1 | H7 | EC | ✔ `ClienteConfirmacionCitasHttpTest.servidorParadoEsErrorDeComunicacion` |
| CH-PW-08 | Y1 | H8 | EC e hilo interrumpido | ✘ |
| CH-PW-09 a 16 | Y2 | H1 a H8 | `NullPointerException` (datos obligatorios; no se envía nada) | ✘ |
| CH-PW-17 a 24 | Y3 | H1 a H8 | los mismos que 01 a 08, a la ruta `/citas/CITA%2F1%20A/confirmacion` | ✘ |

**CU** · constructor: CU-PW-01 a 03 (U1 a U3, http presente) → objeto que envía a `http://localhost:7070/citas/...`; CU-PW-04 (U4) → `NullPointerException`; CU-PW-05 (U5) y 06 (U6) → objeto creado; CU-PW-07 a 12 (http null) → `NullPointerException`. CU-PF-01 y 02: enviar con U5 y con U6 → EC ⚠ PF-12 (✘ todos).

**VA** · `VentanaConfirmarCita.obtenerDatos`: los 16 pares de X (código) × X (DNI). Resultado `DATOS` (recortados) solo si los dos son X1 o X3; `NULO` en el resto. VA-PW-11 (X3, X3) ✔ `VentanaConfirmarCitaTest.obtenerDatosLeeLosCamposSinEspacios`; VA-PW-02 (X1, X2) ✔ `VentanaConfirmarCitaTest.sinDniDevuelveNulo`; resto ✘.

---

## 8. Cobertura de decisiones

| Decisión | Verdadera | Falsa |
|---|---|---|
| d1 `obligatorio(idCita)` | SC-EU-06 | SC-EU-01 |
| d2 `obligatorio(dniPaciente)` | SC-EU-10 | SC-EU-01 |
| d3 la cita existe | SC-EU-01 | SC-EU-04 |
| d4 el DNI coincide | SC-EU-01 | SC-EU-09 |
| d5 `estado != ASIGNADA` | SC-EU-13 | SC-EU-01 |
| d6 hay fila (YB) | YB-PW-01 | YB-PW-03 |
| d7 `datos == null` (CA) | CA-PW-07 | CA-PW-01 |
| d8 `resultado.correcto()` (CA) | CA-PW-01 | CA-PW-02 |
| d9 código o DNI vacío (VA) | VA-PW-02 | VA-PW-01 |

## 9. MC/DC

**d1 `valor == null || valor.isBlank()`** (igual en d2)

| Id | A: `null` | B: en blanco | Decisión | Caso |
|---|---|---|---|---|
| SC-MC-01 | V | — | V | = SC-EU-08 |
| SC-MC-02 | F | V | V | = SC-EU-07 |
| SC-MC-03 | F | F | F | = SC-EU-01 |

**d9 `idCita.isEmpty() || dni.isEmpty()`** (tras recortar)

| Id | A: código vacío | B: DNI vacío | Decisión | Caso |
|---|---|---|---|---|
| VA-MC-01 | V | F | V | = VA-PW-05 (X2, X1) |
| VA-MC-02 | F | V | V | = VA-PW-02 (X1, X2) |
| VA-MC-03 | F | F | F | = VA-PW-01 (X1, X1) |

---

## 10. Anexo A · Posibles fallos

| Id | Unidad | Descripción | Casos | Estado |
|---|---|---|---|---|
| PF-1 | CR | Si el repositorio falla (`IllegalStateException`), el controlador no lo captura y el cliente recibe un error 500. `ControladorImagenes` sí lo hace. | CR-PW-05 y 11 | ✔ Corregido |
| PF-2 | `RutasConfirmacionCitas` | Con el cuerpo `null`, `datos.dniPaciente()` lanza `NullPointerException` (error 500 en vez de 400). Está fuera de las unidades: se propone añadir el caso a `RutasConfirmacionCitasTest`. | — | ⏸ Pendiente del equipo |
| PF-3 | SC | Se puede confirmar una cita cuya fecha ya ha pasado. | SC-EU-14 y los PW con H2 | ✔ Corregido |
| PF-8 | CA, CH | Respuesta `null` del servidor: `NullPointerException` en el controlador del cliente. | CA-PW-04, CH-PW-05 y 21 | ✔ Corregido |
| PF-9 | SC | El código de la cita no se recorta (el DNI sí): `␣CITA-SOL-001␣` no se encuentra. | SC-EU-05 y los PW con I3 | ✔ Corregido |
| PF-10 | SC | Si la cita guardada no tiene DNI, `equalsIgnoreCase` lanza `NullPointerException`. | SC-EU-17 y los PW con R4 | ✔ Corregido |
| PF-11 | YB | Un estado desconocido en la base de datos lanza `IllegalArgumentException` en vez de `IllegalStateException`. Pasará en cuanto el CdU4 añada `CANCELADA` si el enum no se actualiza a la vez. | YB-PW-05 y 10 | ✔ Corregido |
| PF-12 | CU | Con una URL que no es URI o sin esquema, el envío lanza `IllegalArgumentException` y no `ErrorComunicacionException`. | CU-PF-01 y 02 | ✔ Corregido |
| PF-13 | MA | `actualizar(null)` solo falla si la lista tiene alguna cita. | MA-PW-05 | ✔ Corregido |

## 11. Dudas sobre el comportamiento esperado

1. ¿Se puede confirmar una **cita pasada** (PF-3)? Lo lógico es que no.
2. Para probar la fecha con valores límite (ayer, ahora, mañana) el servicio necesitaría un **`Clock` inyectado**, como `ServicioImagenesImpl`. ¿Se añade?
3. ¿Se deben **recortar los espacios del código de la cita** igual que los del DNI (PF-9)?
4. ¿Qué debe pasar al **actualizar una cita que no existe** (memoria y MySQL con 0 filas)? Hoy no se avisa.
5. ¿Es válida la ruta con un **código vacío** (`/citas//confirmacion`)? El cliente nunca lo envía porque la ventana lo impide, pero `ruta` lo acepta.
6. El mensaje de éxito muestra la fecha en formato ISO (`2099-01-01T09:30`). ¿Se cambia a `01/01/2099 09:30`?

---

## 12. Anexo C · Resultados de la ejecución

**Fase 2 (tests sin corregir el código):** fallaban exactamente los 16 casos marcados con ⚠ (PF-1, PF-3, PF-8 a PF-13); el resto pasaba.

**Fase 3 (correcciones):** el equipo decidió corregir todos los fallos con caso de prueba.

| Id | Corrección |
|---|---|
| PF-1 | `ControladorConfirmacionCitas` captura `IllegalStateException` y devuelve `ERROR_INTERNO`, sin el detalle. |
| PF-3 | `ServicioConfirmacionCitasImpl` recibe un `Clock` (nuevo constructor) y no confirma citas pasadas (duda 2 resuelta). |
| PF-8 | `ClienteConfirmacionCitasHttp`: la respuesta `null` es `ErrorComunicacionException`; `ControladorConfirmarCitaImpl` muestra el error de conexión si recibe null. |
| PF-9 | `ServicioConfirmacionCitasImpl` recorta el código de la cita. |
| PF-10 | La comparación del DNI admite una cita guardada sin DNI (se trata como no encontrada). |
| PF-11 | `CitaRepositorioMySql`: un estado desconocido es `IllegalStateException`. |
| PF-12 | `ClienteConfirmacionCitasHttp`: una URL no válida al enviar es `ErrorComunicacionException` y no se envía nada. |
| PF-13 | `CitaRepositorioEnMemoria.actualizar(null)` lanza `NullPointerException`. |

PF-2 (cuerpo `null` en `RutasConfirmacionCitas`) está fuera de las unidades probadas: queda pendiente del equipo.

Como ya no se confirman citas pasadas, las fechas de noviembre de 2026 de `ServicioConfirmacionCitasImplTest`, `ControladorConfirmacionCitasTest` y `RutasConfirmacionCitasTest` se cambiaron a 2099.

**Casos ejecutados por clase**

| Módulo | Clase | Casos |
|---|---|---|
| servidor | `ServicioConfirmacionCitasImplCdU2Test` | 57 |
| servidor | `CitaRepositorioEnMemoriaCdU2Test` | 12 |
| servidor | `CitaRepositorioMySqlCdU2Test` | 14 |
| servidor | `ControladorConfirmacionCitasCdU2Test` | 10 |
| cliente | `ControladorConfirmarCitaImplCdU2Test` | 9 |
| cliente | `ClienteConfirmacionCitasHttpCdU2Test` | 37 |
| cliente | `VentanaConfirmarCitaCdU2Test` | 14 |
| | **Total** | **153** |

**Resultado:** `mvn verify` → BUILD SUCCESS en servidor y cliente (0.13.5-SNAPSHOT), 0 fallos y 0 errores.
